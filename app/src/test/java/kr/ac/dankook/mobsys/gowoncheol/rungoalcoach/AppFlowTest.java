package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;

/**
 * 에뮬레이터 없이 실제 화면을 띄워 사용자 흐름을 처음부터 끝까지 따라가 본다 (Robolectric).
 * Room 싱글턴을 공유하므로 한 테스트 안에서 순서대로 확인한다.
 */
@RunWith(AndroidJUnit4.class)
@Config(sdk = 35)
public class AppFlowTest {

    private final Context context = ApplicationProvider.getApplicationContext();
    private final CoachRepository repo = new CoachRepository(context);
    private final LocalDate today = LocalDate.now();

    /** 백그라운드 스레드 작업과 메인 스레드 메시지가 끝날 때까지 기다린다. */
    private static void waitUntil(String what, BooleanSupplier condition) {
        long end = System.currentTimeMillis() + 15000;
        while (!condition.getAsBoolean()) {
            shadowOf(Looper.getMainLooper()).idle();
            if (System.currentTimeMillis() > end) {
                fail("기다리다 시간 초과: " + what);
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** Room은 메인 스레드에서 쓸 수 없으므로 별도 스레드에서 실행하고 결과를 받는다. */
    private static <T> T background(Callable<T> work) {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Exception> error = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try {
                result.set(work.call());
            } catch (Exception e) {
                error.set(e);
            }
        });
        t.start();
        try {
            t.join();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        if (error.get() != null) {
            throw new RuntimeException(error.get());
        }
        return result.get();
    }

    private static String text(android.app.Activity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private GoalEntity sampleGoal() {
        GoalEntity g = new GoalEntity();
        g.raceDistance = RaceDistance.TEN_K.name();
        g.raceDateEpochDay = today.plusWeeks(10).toEpochDay();
        g.goalSeconds = 49 * 60 + 59;
        g.pbMeters = 10000;
        g.pbSeconds = 60 * 60;
        g.pbDateEpochDay = today.minusDays(30).toEpochDay();
        g.usualWeeklyKm = 15;
        g.longestRecentKm = 6;
        g.availableDaysMask = CoachRepository.maskFromDays(EnumSet.allOf(DayOfWeek.class));
        return g;
    }

    @Test
    public void wholeUserFlowWorksWithoutCrashing() {
        background(() -> {
            repo.resetAll();
            return true;
        });

        // 1. 처음 실행: 앱 소개
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> waitUntil("앱 소개 표시",
                    () -> a.findViewById(R.id.groupIntro).getVisibility() == View.VISIBLE));
            s.onActivity(a -> assertEquals(View.GONE, a.findViewById(R.id.btnMore).getVisibility()));
        }

        // 2. 목표 설정: 숫자 자동 정리와 빈 칸 검사
        try (ActivityScenario<GoalActivity> s = ActivityScenario.launch(GoalActivity.class)) {
            s.onActivity(a -> {
                EditText goal = a.findViewById(R.id.etGoalTime);
                goal.setText("4959");
                assertEquals("49:59", goal.getText().toString());
                EditText pb = a.findViewById(R.id.etPbTime);
                pb.setText("15500");
                assertEquals("1:55:00", pb.getText().toString());
                a.findViewById(R.id.btnNext).performClick();
                TextView issues = a.findViewById(R.id.tvIssues);
                assertEquals(View.VISIBLE, issues.getVisibility());
                assertEquals(a.getString(R.string.goal_input_missing), issues.getText().toString());

                // 날짜도 숫자만 입력하면 점이 들어가고, 없는 날짜는 막는다.
                EditText raceDate = a.findViewById(R.id.etRaceDate);
                raceDate.setText("20270230");
                assertEquals("2027.02.30", raceDate.getText().toString());
                ((EditText) a.findViewById(R.id.etPbDate)).setText("20260901");
                ((EditText) a.findViewById(R.id.etWeeklyKm)).setText("20");
                ((EditText) a.findViewById(R.id.etLongestKm)).setText("8");
                a.findViewById(R.id.btnNext).performClick();
                assertEquals(a.getString(R.string.goal_date_format_error), issues.getText().toString());
            });
        }

        // 3. 시즌 개요: 판정과 그래프, 시작하면 목표 저장
        GoalEntity goal = sampleGoal();
        Intent seasonIntent = new Intent(context, SeasonActivity.class);
        goal.putInto(seasonIntent);
        try (ActivityScenario<SeasonActivity> s = ActivityScenario.launch(seasonIntent)) {
            s.onActivity(a -> {
                waitUntil("목표 판정 표시", () -> !text(a, R.id.tvGrade).isEmpty());
                assertTrue(text(a, R.id.tvWeeks).contains("Weeks"));
                assertTrue(text(a, R.id.tvGoal).contains("49:59"));
                a.findViewById(R.id.btnStart).performClick();
            });
            waitUntil("목표 저장", () -> background(repo::goal) != null);
        }

        // 4. 이번 주 계획: 요일 7개, 화면 회전
        try (ActivityScenario<PlanActivity> s = ActivityScenario.launch(PlanActivity.class)) {
            s.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.dayList);
                waitUntil("요일 목록", () -> list.getAdapter() != null && list.getAdapter().getItemCount() == 7);
                assertTrue(text(a, R.id.tvTitle).toUpperCase().startsWith("WEEK 01"));
                assertTrue(text(a, R.id.tvDday).startsWith("D-"));
            });
            s.recreate();
            s.onActivity(a -> {
                RecyclerView list = a.findViewById(R.id.dayList);
                waitUntil("회전 뒤 요일 목록", () -> list.getAdapter().getItemCount() == 7);
            });
        }

        // 5. 결과 입력: 이번 주 오늘 이후 첫 훈련일
        WeeklyPlan plan = background(() -> repo.planForWeek(CoachRepository.monday(today), today));
        assertNotNull(plan);
        LocalDate trainingDay = null;
        for (PlannedWorkout w : plan.workouts()) {
            boolean training = w.type() != WorkoutType.REST && w.type() != WorkoutType.RACE;
            if (training && !w.date().isBefore(today)) {
                trainingDay = w.date();
                break;
            }
        }
        assertNotNull("이번 주에 남은 훈련일이 있어야 한다", trainingDay);
        LocalDate day = trainingDay;
        try (ActivityScenario<ResultActivity> s = ActivityScenario.launch(ResultActivity.intent(context, day))) {
            s.onActivity(a -> {
                waitUntil("처방 표시", () -> !text(a, R.id.tvBig).isEmpty());
                a.findViewById(R.id.btnDone).performClick();
                assertEquals(View.VISIBLE, a.findViewById(R.id.groupDone).getVisibility());
                ((EditText) a.findViewById(R.id.etDistance)).setText("5.0");
                EditText time = a.findViewById(R.id.etTime);
                time.setText("3000");
                assertEquals("30:00", time.getText().toString());
                a.findViewById(R.id.btnModerate).performClick();
                a.findViewById(R.id.btnSave).performClick();
            });
            waitUntil("결과 저장", () -> background(() -> repo.result(day)) != null);
        }
        WorkoutResult saved = background(() -> repo.result(day));
        assertTrue(saved.isCompleted());
        assertEquals(5.0, saved.distanceKm(), 1e-9);
        assertEquals(30 * 60, saved.durationSec(), 1e-9);

        // 6. 주간 피드백
        try (ActivityScenario<FeedbackActivity> s = ActivityScenario.launch(
                FeedbackActivity.intent(context, CoachRepository.monday(today)))) {
            s.onActivity(a -> {
                waitUntil("판정 제목", () -> !text(a, R.id.tvHeadline).isEmpty());
                assertFalse(text(a, R.id.tvVerdict).isEmpty());
                assertTrue(text(a, R.id.tvDone).startsWith("1 /"));
            });
        }

        // 7. 지난 훈련 기록 (첫 주라 비어 있음)
        try (ActivityScenario<HistoryActivity> s = ActivityScenario.launch(HistoryActivity.class)) {
            s.onActivity(a -> waitUntil("기록 요약",
                    () -> !text(a, R.id.tvTotalRuns).isEmpty()));
            s.onActivity(a -> assertEquals(View.VISIBLE, a.findViewById(R.id.tvEmpty).getVisibility()));
        }

        // 8. 홈 대시보드
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                waitUntil("대시보드", () -> a.findViewById(R.id.groupDashboard).getVisibility() == View.VISIBLE);
                assertTrue(text(a, R.id.tvDday).startsWith("D-"));
                assertEquals(View.VISIBLE, a.findViewById(R.id.btnMore).getVisibility());
            });
        }

        // 9. CSV 내보내기
        File csv = background(() -> repo.exportCsv(today));
        assertTrue(csv.exists());
        assertTrue(csv.length() > 0);

        // 10. 처음부터 다시 시작
        background(() -> {
            repo.resetAll();
            return true;
        });
        assertNull(background(repo::goal));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> waitUntil("다시 앱 소개",
                    () -> a.findViewById(R.id.groupIntro).getVisibility() == View.VISIBLE));
        }
    }
}
