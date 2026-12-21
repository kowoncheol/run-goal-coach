package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.MissReason;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackNote;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/**
 * 주가 바뀌는 상황을 날짜를 넘겨 가며 확인한다. 테스트마다 빈 메모리 DB를 쓴다.
 * 1주차 월요일은 2027-01-04로 고정한다.
 */
@RunWith(AndroidJUnit4.class)
@Config(sdk = 35)
public class WeekTransitionTest {

    private static final LocalDate W1 = LocalDate.of(2027, 1, 4);
    private static final LocalDate W2 = W1.plusWeeks(1);
    private static final LocalDate W3 = W1.plusWeeks(2);

    private AppDatabase db;
    private CoachRepository repo;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries().build();
        AppDatabase.replaceForTests(db);
        repo = new CoachRepository(context);
    }

    @After
    public void tearDown() {
        AppDatabase.replaceForTests(null);
    }

    private GoalEntity goal(LocalDate raceDate, LocalDate today) {
        GoalEntity g = new GoalEntity();
        g.raceDistance = RaceDistance.TEN_K.name();
        g.raceDateEpochDay = raceDate.toEpochDay();
        g.goalSeconds = 54 * 60;
        g.pbMeters = 10000;
        g.pbSeconds = 58 * 60;
        g.pbDateEpochDay = today.minusDays(20).toEpochDay();
        g.usualWeeklyKm = 20;
        g.longestRecentKm = 8;
        g.availableDaysMask = CoachRepository.maskFromDays(EnumSet.of(
                DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        return g;
    }

    private static boolean training(PlannedWorkout w) {
        return w.type() != WorkoutType.REST && w.type() != WorkoutType.RACE;
    }

    /** 그 주 훈련을 처방대로 모두 완료했다고 기록한다. */
    private void completeWeek(WeeklyPlan plan, Difficulty difficulty, LocalDate today) {
        for (PlannedWorkout w : plan.workouts()) {
            if (training(w)) {
                repo.saveResult(w.date(), WorkoutResult.completed(w.date(), w.distanceKm(),
                        (int) (w.distanceKm() * 360), difficulty), today);
            }
        }
    }

    private static LocalDate lastTrainingDay(WeeklyPlan plan) {
        LocalDate last = null;
        for (PlannedWorkout w : plan.workouts()) {
            if (training(w)) {
                last = w.date();
            }
        }
        return last;
    }

    @Test
    public void finishedWeekStaysVisibleAfterWeekChanges() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        assertNotNull(week1);
        completeWeek(week1, Difficulty.MODERATE, W1.plusDays(6));

        // 다음 주 월요일: 지난주 계획과 기록이 그대로 보인다.
        WeeklyPlan again = repo.planForWeek(W1, W2);
        assertNotNull(again);
        assertEquals(week1.totalKm(), again.totalKm(), 1e-9);
        for (PlannedWorkout w : again.workouts()) {
            if (training(w)) {
                assertNotNull("기록이 남아 있어야 한다: " + w.date(), repo.result(w.date()));
            }
        }
        List<WeekSummary> past = repo.pastWeeks(W2);
        assertEquals(1, past.size());
        WeekSummary s = past.get(0);
        assertEquals(W1, s.weekStart);
        assertEquals(1, s.weekNo);
        assertEquals(s.planned, s.completed);
        assertEquals(week1.totalKm(), s.doneKm, 1e-6);
        assertNotNull(s.basis);
    }

    @Test
    public void lastWeekFeedbackIsAvailableOnMonday() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        completeWeek(week1, Difficulty.MODERATE, W1.plusDays(6));

        assertEquals(W1, repo.lastFinishedWeek(W2));
        assertNull("첫 주에는 지난주가 없다", repo.lastFinishedWeek(W1.plusDays(3)));
        // 한 주를 건너뛰면 홈에서 보여 줄 지난주 계획이 없다.
        assertNull(repo.lastFinishedWeek(W3));
    }

    /** 마지막 훈련일만 빼고 쉽게 완료했다고 기록한다. */
    private LocalDate completeAllButLast(WeeklyPlan plan, LocalDate today) {
        LocalDate last = lastTrainingDay(plan);
        for (PlannedWorkout w : plan.workouts()) {
            if (training(w) && !w.date().equals(last)) {
                repo.saveResult(w.date(), WorkoutResult.completed(w.date(), w.distanceKm(),
                        (int) (w.distanceKm() * 360), Difficulty.EASY), today);
            }
        }
        return last;
    }

    @Test
    public void sundayResultEnteredOnMondayUpdatesThisWeeksPlan() {
        // 기준: 일요일에 통증으로 쉬었다고 그날 기록한 뒤 월요일에 새 주를 연다.
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        LocalDate sunday = completeAllButLast(week1, W1.plusDays(5));
        repo.saveResult(sunday, WorkoutResult.missed(sunday, MissReason.PAIN), sunday);
        WeeklyPlan expected = repo.planForWeek(W2, W2);

        // 같은 상황인데 월요일에 앱을 먼저 열고 나서 일요일 기록을 넣는다.
        AppDatabase.replaceForTests(null);
        setUp();
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        week1 = repo.planForWeek(W1, W1);
        completeAllButLast(week1, W1.plusDays(5));
        WeeklyPlan before = repo.planForWeek(W2, W2);
        repo.saveResult(sunday, WorkoutResult.missed(sunday, MissReason.PAIN), W2.plusDays(1));
        WeeklyPlan actual = repo.planForWeek(W2, W2.plusDays(1));

        assertTrue("통증 기록이 이번 주 계획을 바꿔야 한다", before.totalKm() != expected.totalKm());
        assertEquals(expected.totalKm(), actual.totalKm(), 1e-9);
        assertEquals(expected.isPartialWeek(), actual.isPartialWeek());
        for (int i = 0; i < 7; i++) {
            assertEquals(expected.workouts().get(i).type(), actual.workouts().get(i).type());
        }
    }

    @Test
    public void thisWeeksPlanIsKeptOnceThisWeekHasResults() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        WeeklyPlan week2 = repo.planForWeek(W2, W2);
        LocalDate firstRun = null;
        for (PlannedWorkout w : week2.workouts()) {
            if (training(w)) {
                firstRun = w.date();
                break;
            }
        }
        repo.saveResult(firstRun, WorkoutResult.missed(firstRun, MissReason.EXTERNAL), firstRun);
        // 이번 주를 이미 시작했으면 지난주 기록을 고쳐도 이번 주 계획은 그대로 둔다.
        LocalDate day = lastTrainingDay(week1);
        repo.saveResult(day, WorkoutResult.completed(day, 5, 1800, Difficulty.EASY), firstRun);
        assertEquals(week2.totalKm(), repo.planForWeek(W2, firstRun).totalKm(), 1e-9);
    }

    @Test
    public void pastWeeksJudgesOlderWeeksFirst() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        completeWeek(week1, Difficulty.HARD, W1.plusDays(6));
        WeeklyPlan week2 = repo.planForWeek(W2, W2);
        completeWeek(week2, Difficulty.HARD, W2.plusDays(6));

        // 3주차에 1주차 기록을 고치면 1, 2주차 판정이 지워지고 다시 판정해야 한다.
        LocalDate day = lastTrainingDay(week1);
        PlannedWorkout w = week1.workoutOn(day);
        repo.saveResult(day, WorkoutResult.completed(day, w.distanceKm(),
                (int) (w.distanceKm() * 360), Difficulty.HARD), W3);
        List<WeekSummary> past = repo.pastWeeks(W3);
        assertEquals(2, past.size());
        assertEquals(W2, past.get(0).weekStart);

        // 두 주 연속 대부분 힘들었으므로 2주차 판정에 페이스를 늦추라는 안내가 있어야 한다.
        FeedbackEntity stored = db.dao().feedback(W2.toEpochDay());
        assertNotNull(stored);
        assertTrue(stored.notes, stored.notes.contains(FeedbackNote.PACE_SLOWER.name()));
    }

    @Test
    public void skippedWeekDoesNotBreakNextWeek() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        completeWeek(week1, Difficulty.MODERATE, W1.plusDays(6));

        // 2주차에 앱을 한 번도 열지 않고 3주차에 연다.
        WeeklyPlan week3 = repo.planForWeek(W3, W3);
        assertNotNull(week3);
        assertNull("지난 주는 새로 만들지 않는다", repo.planForWeek(W2, W3));
        assertEquals(1, repo.pastWeeks(W3).size());
        assertEquals(3, CoachRepository.weekNumber(repo.goal(), W3));
    }

    @Test
    public void startingMidWeekMakesPartialFirstWeek() {
        LocalDate thursday = W1.plusDays(3);
        repo.saveGoal(goal(W1.plusWeeks(12), thursday), thursday);
        WeeklyPlan week1 = repo.planForWeek(W1, thursday);
        assertTrue(week1.isPartialWeek());
        for (PlannedWorkout w : week1.workouts()) {
            if (w.date().isBefore(thursday)) {
                assertEquals(WorkoutType.REST, w.type());
            }
        }
        // 다음 주는 온전한 한 주이고 1주차 다음인 2주차다.
        WeeklyPlan week2 = repo.planForWeek(W2, W2);
        assertTrue(!week2.isPartialWeek());
        assertEquals(2, CoachRepository.weekNumber(repo.goal(), W2));
    }

    @Test
    public void afterRaceThereIsNoPlanButHistoryRemains() {
        LocalDate race = W2.plusDays(6); // 2주차 일요일
        repo.saveGoal(goal(race, W1), W1);
        repo.planForWeek(W1, W1);
        WeeklyPlan raceWeek = repo.planForWeek(W2, W2);
        assertEquals(WorkoutType.RACE, raceWeek.workoutOn(race).type());

        assertNull(repo.planForWeek(W3, W3));
        assertEquals(2, repo.pastWeeks(W3).size());
    }

    @Test
    public void newRaceKeepsOldWeeksInHistory() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        WeeklyPlan week1 = repo.planForWeek(W1, W1);
        completeWeek(week1, Difficulty.MODERATE, W1.plusDays(6));

        // 2주차 월요일에 다른 대회로 목표를 바꾼다.
        repo.saveGoal(goal(W2.plusWeeks(10), W2), W2);
        assertEquals(1, CoachRepository.weekNumber(repo.goal(), W2));
        assertNotNull(repo.planForWeek(W2, W2));
        List<WeekSummary> past = repo.pastWeeks(W2);
        assertEquals(1, past.size());
        assertEquals(past.get(0).planned, past.get(0).completed);
    }

    @Test
    public void resetRemovesEverything() {
        repo.saveGoal(goal(W1.plusWeeks(12), W1), W1);
        completeWeek(repo.planForWeek(W1, W1), Difficulty.EASY, W1.plusDays(6));
        repo.resetAll();
        assertNull(repo.goal());
        assertTrue(repo.pastWeeks(W2).isEmpty());
        assertNull(repo.planForWeek(W2, W2));
    }
}
