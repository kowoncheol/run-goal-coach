package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 이번 주 계획 화면. 다른 주는 EXTRA_WEEK_START(epochDay)로 연다. */
public class PlanActivity extends AppCompatActivity {

    public static final String EXTRA_WEEK_START = "weekStart";

    private CoachRepository repo;
    private LocalDate weekStart;

    private TextView tvWeekRange;
    private TextView tvSummary;
    private LinearLayout dayList;

    public static Intent intent(android.content.Context context, LocalDate weekStart) {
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

        tvWeekRange = findViewById(R.id.tvWeekRange);
        tvSummary = findViewById(R.id.tvSummary);
        dayList = findViewById(R.id.dayList);

        findViewById(R.id.btnPrevWeek).setOnClickListener(v ->
                startActivity(intent(this, weekStart.minusWeeks(1))));
        findViewById(R.id.btnNextWeek).setOnClickListener(v ->
                startActivity(intent(this, weekStart.plusWeeks(1))));
        findViewById(R.id.btnFeedback).setOnClickListener(v ->
                startActivity(FeedbackActivity.intent(this, weekStart)));
        findViewById(R.id.btnEditGoal).setOnClickListener(v ->
                startActivity(new Intent(this, GoalActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 결과 입력 화면에서 돌아오면 상태를 다시 읽는다.
        load();
    }

    private void load() {
        tvWeekRange.setText(Labels.weekRange(this, weekStart));
        LocalDate today = LocalDate.now();
        Screens.IO.execute(() -> {
            WeeklyPlan plan = repo.planForWeek(weekStart, today);
            Map<LocalDate, WorkoutResult> results = new HashMap<>();
            if (plan != null) {
                for (PlannedWorkout w : plan.workouts()) {
                    WorkoutResult r = repo.result(w.date());
                    if (r != null) {
                        results.put(w.date(), r);
                    }
                }
            }
            runOnUiThread(() -> render(plan, results));
        });
    }

    private void render(WeeklyPlan plan, Map<LocalDate, WorkoutResult> results) {
        dayList.removeAllViews();
        if (plan == null) {
            tvSummary.setText(R.string.plan_none);
            return;
        }
        tvSummary.setText(Labels.phase(this, plan.phase()) + " · "
                + getString(R.string.plan_total, plan.totalKm()));

        LayoutInflater inflater = LayoutInflater.from(this);
        for (PlannedWorkout w : plan.workouts()) {
            View row = inflater.inflate(R.layout.item_day, dayList, false);
            TextView title = row.findViewById(R.id.tvDayTitle);
            TextView detail = row.findViewById(R.id.tvDayDetail);
            TextView status = row.findViewById(R.id.tvDayStatus);

            title.setText(getString(R.string.day_line, Labels.day(this, w.date().getDayOfWeek()),
                    w.date().getMonthValue(), w.date().getDayOfMonth(), Labels.type(this, w.type())));
            String detailText = Labels.detail(this, w);
            detail.setText(detailText);
            detail.setVisibility(detailText.isEmpty() ? View.GONE : View.VISIBLE);

            boolean recordable = w.type() != WorkoutType.REST && w.type() != WorkoutType.RACE;
            if (recordable) {
                status.setText(Labels.status(this, results.get(w.date())));
                row.setOnClickListener(v ->
                        startActivity(ResultActivity.intent(this, w.date())));
            } else {
                status.setVisibility(View.GONE);
            }
            dayList.addView(row);
        }
    }
}
