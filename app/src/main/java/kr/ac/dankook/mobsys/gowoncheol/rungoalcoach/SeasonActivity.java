package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalAssessment;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalAssessor;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalInput;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Phase;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.SeasonProjection;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TrainingPaces;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Vdot;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeekProjection;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.SeasonChartView;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 시즌 개요 화면. 목표 판정과 대회까지의 예상 훈련량을 보여주고, 확인하면 목표를 저장한다. */
public class SeasonActivity extends AppCompatActivity {

    public static final String EXTRA_WARNINGS = "warnings";

    private CoachRepository repo;
    private GoalEntity goal;

    /** 백그라운드에서 계산한 화면 값. */
    private static final class Season {
        GoalAssessment assessment;
        List<WeekProjection> weeks;
        int currentIndex;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_season);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);
        goal = GoalEntity.from(getIntent());

        String warnings = getIntent().getStringExtra(EXTRA_WARNINGS);
        TextView tvWarnings = findViewById(R.id.tvWarnings);
        if (warnings != null && !warnings.isEmpty()) {
            tvWarnings.setText(warnings);
            tvWarnings.setVisibility(View.VISIBLE);
        }

        RaceDistance race = RaceDistance.valueOf(goal.raceDistance);
        ((TextView) findViewById(R.id.tvTitle)).setText(getString(R.string.season_title,
                getString(race == RaceDistance.HALF ? R.string.race_half : R.string.race_10k)));
        ((TextView) findViewById(R.id.tvGoal)).setText(
                getString(R.string.goal_big, TimeText.formatDuration(goal.goalSeconds)));

        Vdot vdot = Vdot.fromRace(goal.pbMeters, goal.pbSeconds);
        TrainingPaces paces = TrainingPaces.of(vdot, 0);
        ((TextView) findViewById(R.id.tvCurrent)).setText(
                TimeText.formatDuration(vdot.predictSeconds(race.meters())));
        ((TextView) findViewById(R.id.tvEasyPace)).setText(
                Labels.paceRange(this, paces.easyFastSecPerKm(), paces.easySlowSecPerKm()));
        ((TextView) findViewById(R.id.tvIntervalPace)).setText(
                Labels.pace(paces.intervalSecPerKm()));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> finish());
        findViewById(R.id.btnStart).setOnClickListener(v -> start());
        Motion.pressable(findViewById(R.id.btnStart), findViewById(R.id.btnEdit),
                findViewById(R.id.btnBack));

        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> compute(today), this::render);
    }

    private Season compute(LocalDate today) {
        goal.programStartEpochDay = repo.programStartFor(goal, today);
        LocalDate programStart = LocalDate.ofEpochDay(goal.programStartEpochDay);
        LocalDate raceDate = LocalDate.ofEpochDay(goal.raceDateEpochDay);

        Season s = new Season();
        double weeksLeft = ChronoUnit.DAYS.between(today, raceDate) / 7.0;
        s.assessment = GoalAssessor.assess(new GoalInput(RaceDistance.valueOf(goal.raceDistance),
                goal.goalSeconds, goal.pbMeters, goal.pbSeconds, weeksLeft, goal.usualWeeklyKm));
        s.weeks = SeasonProjection.project(
                CoachRepository.requestBuilder(goal, programStart).build());
        s.currentIndex = (int) ChronoUnit.WEEKS.between(
                CoachRepository.monday(programStart), CoachRepository.monday(today));
        return s;
    }

    private void render(Season s) {
        GoalAssessment a = s.assessment;
        String grade = getString(R.string.grade_line, Labels.grade(this, a.grade()),
                TimeText.formatDuration(a.recommendedSeconds()));
        if (a.halfPredictionCaution()) {
            grade += "\n" + getString(R.string.goal_half_caution);
        }
        ((TextView) findViewById(R.id.tvGrade)).setText(grade);
        ((TextView) findViewById(R.id.tvWeeks)).setText(getString(R.string.season_weeks, s.weeks.size()));

        int n = s.weeks.size();
        double[] km = new double[n];
        Phase[] phases = new Phase[n];
        double peak = 0;
        for (int i = 0; i < n; i++) {
            km[i] = s.weeks.get(i).totalKm();
            phases[i] = s.weeks.get(i).phase();
            peak = Math.max(peak, km[i]);
        }
        ((TextView) findViewById(R.id.tvPeak)).setText(
                Labels.withUnit(this, Labels.km(peak), getString(R.string.unit_km)));

        if (n == 0) {
            return;
        }
        int current = Math.min(Math.max(s.currentIndex, 0), n - 1);
        LocalDate start = s.weeks.get(0).weekStart();
        LocalDate race = LocalDate.ofEpochDay(goal.raceDateEpochDay);
        String raceName = getString(RaceDistance.valueOf(goal.raceDistance) == RaceDistance.HALF
                ? R.string.race_name_half : R.string.race_name_10k);
        String startSub = getString(R.string.chart_start_sub, start.getMonthValue(),
                start.getDayOfMonth(), Labels.km(km[0]));
        // RACE 아래에는 그 주 훈련량이 아니라 대회 자체를 적는다.
        String raceSub = getString(R.string.chart_race_sub, race.getMonthValue(),
                race.getDayOfMonth(), raceName);
        SeasonChartView chart = findViewById(R.id.seasonChart);
        chart.setData(km, phases, current,
                getString(R.string.chart_now, current + 1, Labels.km(km[current])), startSub, raceSub);

        // 주간 거리가 한도 때문에 멈춰 있으면 이유를 알려 준다.
        double plateau = SeasonProjection.plateauKm(s.weeks);
        TextView tvPlateau = findViewById(R.id.tvPlateau);
        if (!Double.isNaN(plateau)) {
            tvPlateau.setText(getString(R.string.season_plateau, Labels.km(plateau)));
            tvPlateau.setVisibility(View.VISIBLE);
        } else {
            tvPlateau.setVisibility(View.GONE);
        }
    }

    private void start() {
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            repo.saveGoal(goal, today);
            return true;
        }, done -> {
            // 홈을 새로 시작하고 그 위에 이번 주 계획을 연다. 뒤로 가면 홈이 나온다.
            Intent home = new Intent(this, MainActivity.class);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivities(new Intent[] {home, new Intent(this, PlanActivity.class)});
            finish();
        });
    }
}
