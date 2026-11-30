package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalForm;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalIssue;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalValidator;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.GoalEntity;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.TimeInputWatcher;

/** 목표 설정 화면. 입력을 검사한 뒤 시즌 개요 화면으로 넘긴다. */
public class GoalActivity extends AppCompatActivity {

    private MaterialButtonToggleGroup tgRace;
    private MaterialButtonToggleGroup tgPb;
    private TextView tvRaceDate;
    private TextView tvPbDate;
    private EditText etGoalTime;
    private EditText etPbTime;
    private EditText etWeeklyKm;
    private EditText etLongestKm;
    private TextView tvIssues;
    private CheckBox[] dayBoxes;

    private LocalDate raceDate;
    private LocalDate pbDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_goal);
        Screens.applySystemBarPadding(this, R.id.main);

        tgRace = findViewById(R.id.tgRace);
        tgPb = findViewById(R.id.tgPb);
        tvRaceDate = findViewById(R.id.tvRaceDate);
        tvPbDate = findViewById(R.id.tvPbDate);
        etGoalTime = findViewById(R.id.etGoalTime);
        etPbTime = findViewById(R.id.etPbTime);
        etWeeklyKm = findViewById(R.id.etWeeklyKm);
        etLongestKm = findViewById(R.id.etLongestKm);
        tvIssues = findViewById(R.id.tvIssues);
        // 월요일부터 일요일 순서
        dayBoxes = new CheckBox[] {
                findViewById(R.id.cbMon), findViewById(R.id.cbTue), findViewById(R.id.cbWed),
                findViewById(R.id.cbThu), findViewById(R.id.cbFri), findViewById(R.id.cbSat),
                findViewById(R.id.cbSun)};

        tvRaceDate.setOnClickListener(v -> pickDate(raceDate, date -> {
            raceDate = date;
            tvRaceDate.setText(Labels.dateDot(this, date));
        }));
        tvPbDate.setOnClickListener(v -> pickDate(pbDate, date -> {
            pbDate = date;
            tvPbDate.setText(Labels.dateDot(this, date));
        }));
        findViewById(R.id.btnNext).setOnClickListener(v -> onNext());

        // 숫자만 입력해도 45:23, 1:55:00처럼 콜론이 들어간다.
        TimeInputWatcher.attach(etGoalTime, etPbTime);
        Motion.pressable(findViewById(R.id.btnNext), tvRaceDate, tvPbDate);
        Motion.pressableChildren(tgRace);
        Motion.pressableChildren(tgPb);
        Motion.pressable(dayBoxes);

        CoachRepository repo = new CoachRepository(this);
        BackgroundTask.start(repo::goal, goal -> {
            if (goal != null) {
                fill(goal);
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
        tgRace.check(RaceDistance.valueOf(g.raceDistance) == RaceDistance.HALF
                ? R.id.btnRaceHalf : R.id.btnRace10k);
        raceDate = LocalDate.ofEpochDay(g.raceDateEpochDay);
        tvRaceDate.setText(Labels.dateDot(this, raceDate));
        etGoalTime.setText(TimeText.formatDuration(g.goalSeconds));
        if (g.pbMeters <= 5000) {
            tgPb.check(R.id.btnPb5k);
        } else if (g.pbMeters <= 10000) {
            tgPb.check(R.id.btnPb10k);
        } else {
            tgPb.check(R.id.btnPbHalf);
        }
        etPbTime.setText(TimeText.formatDuration(g.pbSeconds));
        pbDate = LocalDate.ofEpochDay(g.pbDateEpochDay);
        tvPbDate.setText(Labels.dateDot(this, pbDate));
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

    private void onNext() {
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

        RaceDistance race = tgRace.getCheckedButtonId() == R.id.btnRaceHalf
                ? RaceDistance.HALF : RaceDistance.TEN_K;
        int pbId = tgPb.getCheckedButtonId();
        double pbMeters = pbId == R.id.btnPb5k ? 5000
                : pbId == R.id.btnPbHalf ? RaceDistance.HALF.meters() : RaceDistance.TEN_K.meters();
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek d : DayOfWeek.values()) {
            if (dayBoxes[d.getValue() - 1].isChecked()) {
                days.add(d);
            }
        }

        GoalForm form = GoalForm.builder()
                .raceDistance(race).raceDate(raceDate).goalSeconds(goalSec)
                .pb(pbMeters, pbSec, pbDate)
                .usualWeeklyKm(weeklyKm).longestRecentKm(longestKm)
                .availableDayCount(days.size())
                .build();
        Set<GoalIssue> issues = GoalValidator.validate(form, LocalDate.now());

        StringBuilder errors = new StringBuilder();
        StringBuilder warnings = new StringBuilder();
        for (GoalIssue issue : issues) {
            StringBuilder target = issue.isWarning() ? warnings : errors;
            if (target.length() > 0) {
                target.append('\n');
            }
            target.append(Labels.goalIssue(this, issue));
        }
        if (errors.length() > 0) {
            showIssues(errors.toString());
            return;
        }
        showIssues("");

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

        Intent intent = new Intent(this, SeasonActivity.class);
        goal.putInto(intent);
        intent.putExtra(SeasonActivity.EXTRA_WARNINGS, warnings.toString());
        startActivity(intent);
    }
}
