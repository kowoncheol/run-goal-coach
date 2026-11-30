package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.DayAdapter;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Prefs;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.WeekChartView;

/** 이번 주 계획 화면. 다른 주는 EXTRA_WEEK_START(epochDay)로 연다. */
public class PlanActivity extends AppCompatActivity {

    public static final String EXTRA_WEEK_START = "weekStart";

    private static final int MENU_EDIT_GOAL = 1;
    private static final int MENU_EXPORT = 2;

    private CoachRepository repo;
    private LocalDate weekStart;

    private TextView tvTitle;
    private TextView tvPlanKm;
    private TextView tvDday;
    private TextView tvEmpty;
    private WeekChartView weekChart;
    private DayAdapter adapter;

    /** 백그라운드에서 읽은 화면 값. */
    private static final class Screen {
        GoalEntity goal;
        WeeklyPlan plan;
        Map<LocalDate, WorkoutResult> results = new HashMap<>();
    }

    public static Intent intent(Context context, LocalDate weekStart) {
        Intent intent = new Intent(context, PlanActivity.class);
        intent.putExtra(EXTRA_WEEK_START, weekStart.toEpochDay());
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_plan);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);

        long extra = getIntent().getLongExtra(EXTRA_WEEK_START, Long.MIN_VALUE);
        weekStart = extra != Long.MIN_VALUE
                ? LocalDate.ofEpochDay(extra) : CoachRepository.monday(LocalDate.now());

        tvTitle = findViewById(R.id.tvTitle);
        tvPlanKm = findViewById(R.id.tvPlanKm);
        tvDday = findViewById(R.id.tvDday);
        tvEmpty = findViewById(R.id.tvEmpty);
        weekChart = findViewById(R.id.weekChart);

        adapter = new DayAdapter(date -> startActivity(ResultActivity.intent(this, date)));
        RecyclerView dayList = findViewById(R.id.dayList);
        dayList.setAdapter(adapter);

        findViewById(R.id.btnPrevWeek).setOnClickListener(v -> moveWeek(-1));
        findViewById(R.id.btnNextWeek).setOnClickListener(v -> moveWeek(1));
        findViewById(R.id.btnMore).setOnClickListener(this::showMenu);
        findViewById(R.id.btnFeedback).setOnClickListener(v ->
                startActivity(FeedbackActivity.intent(this, weekStart)));
        Motion.pressable(findViewById(R.id.btnFeedback), findViewById(R.id.btnPrevWeek),
                findViewById(R.id.btnNextWeek), findViewById(R.id.btnMore));

        if (!Prefs.introShown(this)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.intro_title)
                    .setMessage(R.string.intro_message)
                    .setPositiveButton(R.string.intro_ok, (d, w) -> Prefs.markIntroShown(this))
                    .setCancelable(false)
                    .show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 결과 입력 화면에서 돌아오면 상태를 다시 읽는다.
        load();
    }

    private void moveWeek(int delta) {
        weekStart = weekStart.plusWeeks(delta);
        load();
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(Menu.NONE, MENU_EDIT_GOAL, Menu.NONE, R.string.menu_edit_goal);
        menu.getMenu().add(Menu.NONE, MENU_EXPORT, Menu.NONE, R.string.menu_export);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_EDIT_GOAL) {
                startActivity(new Intent(this, GoalActivity.class));
                return true;
            }
            if (item.getItemId() == MENU_EXPORT) {
                exportCsv();
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void exportCsv() {
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            try {
                return repo.exportCsv(today);
            } catch (IOException e) {
                return (File) null;
            }
        }, file -> Toast.makeText(this,
                file != null ? getString(R.string.export_done, file.getAbsolutePath())
                        : getString(R.string.export_fail),
                Toast.LENGTH_LONG).show());
    }

    private void load() {
        LocalDate today = LocalDate.now();
        LocalDate week = weekStart;
        BackgroundTask.start(() -> {
            Screen s = new Screen();
            s.goal = repo.goal();
            s.plan = repo.planForWeek(week, today);
            if (s.plan != null) {
                for (PlannedWorkout w : s.plan.workouts()) {
                    WorkoutResult r = repo.result(w.date());
                    if (r != null) {
                        s.results.put(w.date(), r);
                    }
                }
            }
            return s;
        }, s -> {
            if (week.equals(weekStart)) {
                render(s, today);
            }
        });
    }

    private void render(Screen s, LocalDate today) {
        int weekNo = s.goal != null ? CoachRepository.weekNumber(s.goal, weekStart) : 0;
        if (s.plan == null) {
            tvTitle.setText(Labels.weekRange(this, weekStart));
            tvPlanKm.setText("-");
            tvDday.setText("");
            tvEmpty.setVisibility(View.VISIBLE);
            weekChart.setVisibility(View.GONE);
            adapter.submit(new ArrayList<>());
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        weekChart.setVisibility(View.VISIBLE);
        tvTitle.setText(getString(R.string.plan_title, weekNo, Labels.phase(this, s.plan.phase())));
        tvPlanKm.setText(Labels.withUnit(this, Labels.km(s.plan.totalKm()), getString(R.string.unit_km)));
        long days = CoachRepository.daysToRace(s.goal, today);
        tvDday.setText(days > 0 ? getString(R.string.dday, days)
                : days == 0 ? getString(R.string.dday_today) : getString(R.string.dday_past));

        double[] km = new double[7];
        int[] states = new int[7];
        int todayIndex = -1;
        List<DayAdapter.DayRow> rows = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            PlannedWorkout w = s.plan.workouts().get(i);
            WorkoutResult r = s.results.get(w.date());
            boolean isToday = w.date().equals(today);
            if (isToday) {
                todayIndex = i;
            }
            boolean training = w.type() != WorkoutType.REST && w.type() != WorkoutType.RACE;
            km[i] = training ? w.distanceKm() : 0;
            if (!training) {
                states[i] = WeekChartView.STATE_NONE;
            } else if (r == null) {
                states[i] = WeekChartView.STATE_PLANNED;
            } else {
                states[i] = r.isCompleted() ? WeekChartView.STATE_DONE : WeekChartView.STATE_MISSED;
            }
            rows.add(new DayAdapter.DayRow(w, r, isToday));
        }
        weekChart.setData(km, states, todayIndex);
        adapter.submit(rows);
    }
}
