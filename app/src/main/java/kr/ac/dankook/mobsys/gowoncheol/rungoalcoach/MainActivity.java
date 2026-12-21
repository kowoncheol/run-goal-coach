package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Prefs;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/**
 * 홈 화면. 목표가 없으면 앱 소개와 목표 설정 버튼을,
 * 있으면 대회까지 남은 날, 오늘 훈련, 이번 주 진행을 보여준다.
 */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_EDIT_GOAL = 1;
    private static final int MENU_RESET = 2;

    private CoachRepository repo;

    private View groupIntro;
    private View groupDashboard;
    private Button btnPrimary;
    private Button btnSecondary;

    /** 백그라운드에서 읽은 화면 값. */
    private static final class Screen {
        GoalEntity goal;
        WeeklyPlan plan;
        WorkoutResult todayResult;
        int completed;
        int planned;
        double doneKm;
        PlannedWorkout next;
        /** 바로 지난주에 계획이 있었으면 그 주 월요일. */
        LocalDate lastWeek;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_home);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);

        groupIntro = findViewById(R.id.groupIntro);
        groupDashboard = findViewById(R.id.groupDashboard);
        btnPrimary = findViewById(R.id.btnPrimary);
        btnSecondary = findViewById(R.id.btnSecondary);
        View rowHistory = findViewById(R.id.rowHistory);
        rowHistory.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        View rowLastWeek = findViewById(R.id.rowLastWeek);
        View btnMore = findViewById(R.id.btnMore);
        btnMore.setOnClickListener(this::showMenu);
        Motion.pressable(btnPrimary, btnSecondary, findViewById(R.id.cardToday), rowHistory,
                rowLastWeek, btnMore);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 다른 화면에서 돌아오면 오늘 상태를 다시 읽는다.
        reload();
    }

    private void reload() {
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> load(today), s -> render(s, today));
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(Menu.NONE, MENU_EDIT_GOAL, Menu.NONE, R.string.menu_edit_goal);
        menu.getMenu().add(Menu.NONE, MENU_RESET, Menu.NONE, R.string.menu_reset);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_EDIT_GOAL) {
                startActivity(new Intent(this, GoalActivity.class));
                return true;
            }
            if (item.getItemId() == MENU_RESET) {
                confirmReset();
                return true;
            }
            return false;
        });
        menu.show();
    }

    /** 되돌릴 수 없으므로 한 번 더 확인한 뒤 모두 지운다. */
    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setPositiveButton(R.string.reset_confirm, (d, w) -> BackgroundTask.start(() -> {
                    repo.resetAll();
                    return true;
                }, done -> {
                    Prefs.clear(this);
                    Toast.makeText(this, R.string.reset_done, Toast.LENGTH_SHORT).show();
                    reload();
                }))
                .setNegativeButton(R.string.reset_cancel, null)
                .show();
    }

    private Screen load(LocalDate today) {
        Screen s = new Screen();
        s.goal = repo.goal();
        if (s.goal == null) {
            return s;
        }
        s.lastWeek = repo.lastFinishedWeek(today);
        s.plan = repo.planForWeek(CoachRepository.monday(today), today);
        if (s.plan == null) {
            return s;
        }
        s.todayResult = repo.result(today);
        for (PlannedWorkout w : s.plan.workouts()) {
            if (w.type() == WorkoutType.REST || w.type() == WorkoutType.RACE) {
                continue;
            }
            s.planned++;
            WorkoutResult r = repo.result(w.date());
            if (r != null && r.isCompleted()) {
                s.completed++;
                s.doneKm += r.distanceKm();
            }
            if (s.next == null && w.date().isAfter(today)) {
                s.next = w;
            }
        }
        return s;
    }

    private void render(Screen s, LocalDate today) {
        findViewById(R.id.btnMore).setVisibility(s.goal == null ? View.GONE : View.VISIBLE);
        if (s.goal == null) {
            groupIntro.setVisibility(View.VISIBLE);
            groupDashboard.setVisibility(View.GONE);
            btnSecondary.setVisibility(View.GONE);
            btnPrimary.setText(R.string.btn_set_goal);
            btnPrimary.setOnClickListener(v -> startActivity(new Intent(this, GoalActivity.class)));
            return;
        }
        groupIntro.setVisibility(View.GONE);
        groupDashboard.setVisibility(View.VISIBLE);

        // 한 주가 끝난 뒤에도 지난주 판정과 기록을 홈에서 바로 볼 수 있게 한다.
        View rowLastWeek = findViewById(R.id.rowLastWeek);
        rowLastWeek.setVisibility(s.lastWeek != null ? View.VISIBLE : View.GONE);
        if (s.lastWeek != null) {
            LocalDate lastWeek = s.lastWeek;
            rowLastWeek.setOnClickListener(v ->
                    startActivity(FeedbackActivity.intent(this, lastWeek)));
        }

        long days = CoachRepository.daysToRace(s.goal, today);
        ((TextView) findViewById(R.id.tvDday)).setText(days > 0 ? getString(R.string.dday, days)
                : days == 0 ? getString(R.string.dday_today) : getString(R.string.dday_past));
        RaceDistance race = RaceDistance.valueOf(s.goal.raceDistance);
        ((TextView) findViewById(R.id.tvRaceLine)).setText(getString(R.string.race_line,
                getString(race == RaceDistance.HALF ? R.string.race_half : R.string.race_10k),
                TimeText.formatDuration(s.goal.goalSeconds),
                Labels.dateDot(this, LocalDate.ofEpochDay(s.goal.raceDateEpochDay))));
        ((TextView) findViewById(R.id.tvTodayLabel)).setText(
                getString(R.string.label_today, Labels.dayDate(this, today)));

        if (days < 0) {
            showToday(getString(R.string.home_race_over), "", "", "");
            setWeekVisible(false);
            btnPrimary.setText(R.string.btn_set_goal);
            btnPrimary.setOnClickListener(v -> startActivity(new Intent(this, GoalActivity.class)));
            btnSecondary.setVisibility(View.GONE);
            return;
        }

        btnPrimary.setText(R.string.btn_this_week);
        btnPrimary.setOnClickListener(v -> startActivity(new Intent(this, PlanActivity.class)));
        btnSecondary.setVisibility(View.VISIBLE);
        btnSecondary.setOnClickListener(v -> startActivity(
                FeedbackActivity.intent(this, CoachRepository.monday(today))));

        if (s.plan == null) {
            showToday(getString(R.string.home_no_plan), "", "", "");
            setWeekVisible(false);
            return;
        }
        setWeekVisible(true);
        int weekNo = CoachRepository.weekNumber(s.goal, s.plan.weekStart());
        ((TextView) findViewById(R.id.tvWeekLabel)).setText(
                getString(R.string.home_week_label, weekNo, Labels.phase(this, s.plan.phase())));
        ((TextView) findViewById(R.id.tvWeekDone)).setText(
                getString(R.string.value_done, s.completed, s.planned));
        ((TextView) findViewById(R.id.tvWeekKm)).setText(getString(R.string.value_actual,
                Labels.km(s.doneKm), Labels.km(s.plan.totalKm())));

        PlannedWorkout w = s.plan.workoutOn(today);
        View card = findViewById(R.id.cardToday);
        boolean training = w.type() != WorkoutType.REST && w.type() != WorkoutType.RACE;
        if (training) {
            String status = s.todayResult == null ? getString(R.string.status_unrecorded)
                    : Labels.status(this, s.todayResult);
            showToday(Labels.type(this, w.type()), Labels.big(this, w), Labels.rowDetail(this, w), status);
            card.setOnClickListener(v -> startActivity(ResultActivity.intent(this, today)));
        } else if (w.type() == WorkoutType.RACE) {
            showToday(Labels.type(this, w.type()), Labels.big(this, w), "", "");
            card.setOnClickListener(null);
        } else {
            String next = s.next == null ? "" : getString(R.string.today_next,
                    Labels.dayDate(this, s.next.date()), Labels.type(this, s.next.type()));
            showToday(getString(R.string.today_rest), "", next, "");
            card.setOnClickListener(null);
        }
    }

    private void showToday(String type, String big, String detail, String status) {
        setText(R.id.tvTodayType, type);
        setText(R.id.tvTodayBig, big);
        setText(R.id.tvTodayDetail, detail);
        setText(R.id.tvTodayStatus, status);
    }

    private void setText(int id, String text) {
        TextView view = findViewById(id);
        view.setText(text);
        view.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void setWeekVisible(boolean visible) {
        int v = visible ? View.VISIBLE : View.GONE;
        findViewById(R.id.tvWeekLabel).setVisibility(v);
        findViewById(R.id.rowWeek).setVisibility(v);
    }
}
