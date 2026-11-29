package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.MissReason;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.ResultIssue;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.ResultValidator;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 훈련 결과 입력 화면. EXTRA_DATE(epochDay)의 훈련을 기록한다. */
public class ResultActivity extends AppCompatActivity {

    private static final String EXTRA_DATE = "date";

    private CoachRepository repo;
    private LocalDate date;

    private TextView tvWorkoutTitle;
    private TextView tvWorkoutDetail;
    private RadioGroup rgStatus;
    private RadioGroup rgDifficulty;
    private RadioGroup rgReason;
    private View groupDone;
    private View groupMissed;
    private EditText etDistance;
    private EditText etTime;
    private TextView tvIssues;

    public static Intent intent(Context context, LocalDate date) {
        Intent intent = new Intent(context, ResultActivity.class);
        intent.putExtra(EXTRA_DATE, date.toEpochDay());
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_result);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);
        date = LocalDate.ofEpochDay(getIntent().getLongExtra(EXTRA_DATE, LocalDate.now().toEpochDay()));

        tvWorkoutTitle = findViewById(R.id.tvWorkoutTitle);
        tvWorkoutDetail = findViewById(R.id.tvWorkoutDetail);
        rgStatus = findViewById(R.id.rgStatus);
        rgDifficulty = findViewById(R.id.rgDifficulty);
        rgReason = findViewById(R.id.rgReason);
        groupDone = findViewById(R.id.groupDone);
        groupMissed = findViewById(R.id.groupMissed);
        etDistance = findViewById(R.id.etDistance);
        etTime = findViewById(R.id.etTime);
        tvIssues = findViewById(R.id.tvIssues);

        rgStatus.setOnCheckedChangeListener((group, checkedId) -> {
            groupDone.setVisibility(checkedId == R.id.rbDone ? View.VISIBLE : View.GONE);
            groupMissed.setVisibility(checkedId == R.id.rbMissed ? View.VISIBLE : View.GONE);
        });
        findViewById(R.id.btnSave).setOnClickListener(v -> onSave());
        findViewById(R.id.btnClear).setOnClickListener(v -> save(null));

        LocalDate today = LocalDate.now();
        Screens.IO.execute(() -> {
            WeeklyPlan plan = repo.planForWeek(CoachRepository.monday(date), today);
            WorkoutResult result = repo.result(date);
            runOnUiThread(() -> fill(plan != null ? plan.workoutOn(date) : null, result));
        });
    }

    private void fill(PlannedWorkout w, WorkoutResult r) {
        String day = Labels.day(this, date.getDayOfWeek());
        if (w != null) {
            tvWorkoutTitle.setText(getString(R.string.day_line, day, date.getMonthValue(),
                    date.getDayOfMonth(), Labels.type(this, w.type())));
            tvWorkoutDetail.setText(Labels.detail(this, w));
            etDistance.setText(String.format(Locale.ROOT, "%.1f", w.distanceKm()));
        }
        if (r == null) {
            return;
        }
        if (r.isCompleted()) {
            rgStatus.check(R.id.rbDone);
            etDistance.setText(String.format(Locale.ROOT, "%.1f", r.distanceKm()));
            etTime.setText(TimeText.formatDuration(r.durationSec()));
            if (r.difficulty() != null) {
                rgDifficulty.check(difficultyId(r.difficulty()));
            }
        } else {
            rgStatus.check(R.id.rbMissed);
            rgReason.check(reasonId(r.missReason()));
        }
    }

    private void showIssues(String text) {
        tvIssues.setText(text);
        tvIssues.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onSave() {
        int status = rgStatus.getCheckedRadioButtonId();
        if (status == R.id.rbMissed) {
            MissReason reason = reasonOf(rgReason.getCheckedRadioButtonId());
            if (reason == null) {
                showIssues(getString(R.string.result_pick_reason));
                return;
            }
            save(WorkoutResult.missed(date, reason));
            return;
        }
        if (status != R.id.rbDone) {
            showIssues(getString(R.string.result_pick_status));
            return;
        }
        double km;
        try {
            km = Double.parseDouble(etDistance.getText().toString().trim());
        } catch (NumberFormatException e) {
            km = -1;
        }
        int seconds = TimeText.parseSeconds(etTime.getText().toString());
        List<ResultIssue> issues = ResultValidator.validate(km, seconds);
        if (!issues.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ResultIssue issue : issues) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append("• ").append(Labels.resultIssue(this, issue));
            }
            showIssues(sb.toString());
            return;
        }
        // 체감 난이도는 고르지 않아도 저장할 수 있다. 이때는 증가 판정을 하지 않는다.
        Difficulty difficulty = difficultyOf(rgDifficulty.getCheckedRadioButtonId());
        save(WorkoutResult.completed(date, km, seconds, difficulty));
    }

    private void save(WorkoutResult result) {
        LocalDate today = LocalDate.now();
        Screens.IO.execute(() -> {
            repo.saveResult(date, result, today);
            runOnUiThread(this::finish);
        });
    }

    private static int difficultyId(Difficulty d) {
        switch (d) {
            case VERY_EASY:
                return R.id.rbVeryEasy;
            case EASY:
                return R.id.rbEasy;
            case MODERATE:
                return R.id.rbModerate;
            case HARD:
                return R.id.rbHard;
            default:
                return R.id.rbVeryHard;
        }
    }

    private static Difficulty difficultyOf(int id) {
        if (id == R.id.rbVeryEasy) {
            return Difficulty.VERY_EASY;
        } else if (id == R.id.rbEasy) {
            return Difficulty.EASY;
        } else if (id == R.id.rbModerate) {
            return Difficulty.MODERATE;
        } else if (id == R.id.rbHard) {
            return Difficulty.HARD;
        } else if (id == R.id.rbVeryHard) {
            return Difficulty.VERY_HARD;
        }
        return null;
    }

    private static int reasonId(MissReason r) {
        switch (r) {
            case SCHEDULE:
                return R.id.rbSchedule;
            case BURDEN:
                return R.id.rbBurden;
            case PAIN:
                return R.id.rbPain;
            default:
                return R.id.rbExternal;
        }
    }

    private static MissReason reasonOf(int id) {
        if (id == R.id.rbSchedule) {
            return MissReason.SCHEDULE;
        } else if (id == R.id.rbBurden) {
            return MissReason.BURDEN;
        } else if (id == R.id.rbPain) {
            return MissReason.PAIN;
        } else if (id == R.id.rbExternal) {
            return MissReason.EXTERNAL;
        }
        return null;
    }
}
