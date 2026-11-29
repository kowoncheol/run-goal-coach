package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalAssessment;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalAssessor;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalForm;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalInput;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalIssue;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalValidator;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 목표 설정 화면. */
public class GoalActivity extends AppCompatActivity {

    private CoachRepository repo;

    private RadioGroup rgRace;
    private RadioGroup rgPb;
    private Button btnRaceDate;
    private Button btnPbDate;
    private EditText etGoalTime;
    private EditText etPbTime;
    private EditText etWeeklyKm;
    private EditText etLongestKm;
    private TextView tvIssues;
    private final CheckBox[] dayBoxes = new CheckBox[7];

    private LocalDate raceDate;
    private LocalDate pbDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_goal);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);

        rgRace = findViewById(R.id.rgRace);
        rgPb = findViewById(R.id.rgPb);
        btnRaceDate = findViewById(R.id.btnRaceDate);
        btnPbDate = findViewById(R.id.btnPbDate);
        etGoalTime = findViewById(R.id.etGoalTime);
        etPbTime = findViewById(R.id.etPbTime);
        etWeeklyKm = findViewById(R.id.etWeeklyKm);
        etLongestKm = findViewById(R.id.etLongestKm);
        tvIssues = findViewById(R.id.tvIssues);

        LinearLayout dayRow = findViewById(R.id.dayBoxes);
        for (DayOfWeek d : DayOfWeek.values()) {
            CheckBox box = new CheckBox(this);
            box.setText(Labels.day(this, d));
            box.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            dayBoxes[d.getValue() - 1] = box;
            dayRow.addView(box);
        }

        btnRaceDate.setOnClickListener(v -> pickDate(raceDate, date -> {
            raceDate = date;
            btnRaceDate.setText(Labels.date(this, date));
        }));
        btnPbDate.setOnClickListener(v -> pickDate(pbDate, date -> {
            pbDate = date;
            btnPbDate.setText(Labels.date(this, date));
        }));
        findViewById(R.id.btnSave).setOnClickListener(v -> onSave());

        Screens.IO.execute(() -> {
            GoalEntity goal = repo.goal();
            if (goal != null) {
                runOnUiThread(() -> fill(goal));
            }
        });
    }

    private interface DateCallback {
        void onDate(LocalDate date);
    }

    private void pickDate(LocalDate initial, DateCallback callback) {
        LocalDate d = initial != null ? initial : LocalDate.now();
        new DatePickerDialog(this,
                (view, year, month, day) -> callback.onDate(LocalDate.of(year, month + 1, day)),
                d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
    }

    /** 저장된 목표로 입력 칸을 채운다. */
    private void fill(GoalEntity g) {
        rgRace.check(RaceDistance.valueOf(g.raceDistance) == RaceDistance.HALF
                ? R.id.rbRaceHalf : R.id.rbRace10k);
        raceDate = LocalDate.ofEpochDay(g.raceDateEpochDay);
        btnRaceDate.setText(Labels.date(this, raceDate));
        etGoalTime.setText(TimeText.formatDuration(g.goalSeconds));
        if (g.pbMeters <= 5000) {
            rgPb.check(R.id.rbPb5k);
        } else if (g.pbMeters <= 10000) {
            rgPb.check(R.id.rbPb10k);
        } else {
            rgPb.check(R.id.rbPbHalf);
        }
        etPbTime.setText(TimeText.formatDuration(g.pbSeconds));
        pbDate = LocalDate.ofEpochDay(g.pbDateEpochDay);
        btnPbDate.setText(Labels.date(this, pbDate));
        etWeeklyKm.setText(number(g.usualWeeklyKm));
        etLongestKm.setText(number(g.longestRecentKm));
        Set<DayOfWeek> days = CoachRepository.daysFromMask(g.availableDaysMask);
        for (DayOfWeek d : DayOfWeek.values()) {
            dayBoxes[d.getValue() - 1].setChecked(days.contains(d));
        }
    }

    private static String number(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private void showIssues(String text) {
        tvIssues.setText(text);
        tvIssues.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onSave() {
        int goalSec = TimeText.parseSeconds(etGoalTime.getText().toString());
        int pbSec = TimeText.parseSeconds(etPbTime.getText().toString());
        String weeklyText = etWeeklyKm.getText().toString().trim();
        String longestText = etLongestKm.getText().toString().trim();
        if (raceDate == null || pbDate == null || weeklyText.isEmpty() || longestText.isEmpty()) {
            showIssues(getString(R.string.goal_input_missing));
            return;
        }
        if (goalSec <= 0 || pbSec <= 0) {
            showIssues(getString(R.string.goal_time_format_error));
            return;
        }
        double weeklyKm;
        double longestKm;
        try {
            weeklyKm = Double.parseDouble(weeklyText);
            longestKm = Double.parseDouble(longestText);
        } catch (NumberFormatException e) {
            showIssues(getString(R.string.goal_input_missing));
            return;
        }

        RaceDistance race = rgRace.getCheckedRadioButtonId() == R.id.rbRaceHalf
                ? RaceDistance.HALF : RaceDistance.TEN_K;
        int pbId = rgPb.getCheckedRadioButtonId();
        double pbMeters = pbId == R.id.rbPb5k ? 5000
                : pbId == R.id.rbPbHalf ? RaceDistance.HALF.meters() : RaceDistance.TEN_K.meters();
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek d : DayOfWeek.values()) {
            if (dayBoxes[d.getValue() - 1].isChecked()) {
                days.add(d);
            }
        }

        LocalDate today = LocalDate.now();
        GoalForm form = GoalForm.builder()
                .raceDistance(race).raceDate(raceDate).goalSeconds(goalSec)
                .pb(pbMeters, pbSec, pbDate)
                .usualWeeklyKm(weeklyKm).longestRecentKm(longestKm)
                .availableDayCount(days.size())
                .build();
        Set<GoalIssue> issues = GoalValidator.validate(form, today);

        StringBuilder errors = new StringBuilder();
        StringBuilder warnings = new StringBuilder();
        for (GoalIssue issue : issues) {
            StringBuilder target = issue.isWarning() ? warnings : errors;
            if (target.length() > 0) {
                target.append('\n');
            }
            target.append("• ").append(Labels.goalIssue(this, issue));
        }
        if (errors.length() > 0) {
            showIssues(errors.toString());
            return;
        }
        showIssues("");

        double weeks = ChronoUnit.DAYS.between(today, raceDate) / 7.0;
        GoalAssessment assessment = GoalAssessor.assess(
                new GoalInput(race, goalSec, pbMeters, pbSec, weeks, weeklyKm));
        StringBuilder message = new StringBuilder(Labels.grade(this, assessment.grade()));
        message.append('\n').append(getString(R.string.goal_recommended,
                TimeText.formatDuration(assessment.recommendedSeconds())));
        if (assessment.halfPredictionCaution()) {
            message.append('\n').append(getString(R.string.goal_half_caution));
        }
        if (warnings.length() > 0) {
            message.append("\n\n").append(warnings);
        }
        message.append("\n\n").append(getString(R.string.disclaimer));

        GoalEntity goal = new GoalEntity();
        goal.raceDistance = race.name();
        goal.raceDateEpochDay = raceDate.toEpochDay();
        goal.goalSeconds = goalSec;
        goal.pbMeters = pbMeters;
        goal.pbSeconds = pbSec;
        goal.pbDateEpochDay = pbDate.toEpochDay();
        goal.usualWeeklyKm = weeklyKm;
        goal.longestRecentKm = longestKm;
        goal.availableDaysMask = CoachRepository.maskFromDays(days);

        new AlertDialog.Builder(this)
                .setTitle(R.string.goal_check_title)
                .setMessage(message.toString())
                .setPositiveButton(R.string.goal_start, (dialog, which) -> save(goal, today))
                .setNegativeButton(R.string.goal_edit, null)
                .show();
    }

    private void save(GoalEntity goal, LocalDate today) {
        Screens.IO.execute(() -> {
            repo.saveGoal(goal, today);
            runOnUiThread(() -> {
                Intent intent = new Intent(this, PlanActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }
}
