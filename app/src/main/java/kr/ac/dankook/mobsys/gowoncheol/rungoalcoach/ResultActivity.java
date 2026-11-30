package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;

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
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.TimeInputWatcher;

/** 훈련 결과 입력 화면. EXTRA_DATE(epochDay)의 훈련을 기록한다. */
public class ResultActivity extends AppCompatActivity {

    private static final String EXTRA_DATE = "date";

    private CoachRepository repo;
    private LocalDate date;

    private MaterialButtonToggleGroup tgStatus;
    private MaterialButtonToggleGroup tgDifficulty;
    private MaterialButtonToggleGroup tgReason;
    private View groupDone;
    private View groupMissed;
    private EditText etDistance;
    private EditText etTime;
    private TextView tvIssues;

    /** 백그라운드에서 읽은 화면 값. */
    private static final class Screen {
        PlannedWorkout workout;
        WorkoutResult result;
    }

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

        tgStatus = findViewById(R.id.tgStatus);
        tgDifficulty = findViewById(R.id.tgDifficulty);
        tgReason = findViewById(R.id.tgReason);
        groupDone = findViewById(R.id.groupDone);
        groupMissed = findViewById(R.id.groupMissed);
        etDistance = findViewById(R.id.etDistance);
        etTime = findViewById(R.id.etTime);
        tvIssues = findViewById(R.id.tvIssues);

        ((TextView) findViewById(R.id.tvDate)).setText(Labels.dayDate(this, date));
        tgStatus.addOnButtonCheckedListener((group, checkedId, isChecked) -> showGroups());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> onSave());
        findViewById(R.id.btnClear).setOnClickListener(v -> save(null));

        TimeInputWatcher.attach(etTime);
        Motion.pressable(findViewById(R.id.btnSave), findViewById(R.id.btnClear),
                findViewById(R.id.btnBack));
        Motion.pressableChildren(tgStatus);
        Motion.pressableChildren(tgDifficulty);
        Motion.pressableChildren(tgReason);

        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            Screen s = new Screen();
            WeeklyPlan plan = repo.planForWeek(CoachRepository.monday(date), today);
            s.workout = plan != null ? plan.workoutOn(date) : null;
            s.result = repo.result(date);
            return s;
        }, s -> {
            if (s.workout != null) {
                showPrescription(s.workout);
            }
            fill(s.result);
        });
    }

    private void showGroups() {
        int checked = tgStatus.getCheckedButtonId();
        groupDone.setVisibility(checked == R.id.btnDone ? View.VISIBLE : View.GONE);
        groupMissed.setVisibility(checked == R.id.btnMissed ? View.VISIBLE : View.GONE);
    }

    /** 위쪽 처방: 큰 글자와 항목 세 개. */
    private void showPrescription(PlannedWorkout w) {
        ((TextView) findViewById(R.id.tvType)).setText(Labels.type(this, w.type()));
        ((TextView) findViewById(R.id.tvBig)).setText(Labels.big(this, w));
        String pace = Labels.pace(w.paceFastSecPerKm());
        String paceRange = Labels.paceRange(this, w.paceFastSecPerKm(), w.paceSlowSecPerKm());
        String km = getString(R.string.unit_km);
        String note = getString(R.string.rx_note_quality, w.warmupMin(), Labels.km(w.distanceKm()));
        switch (w.type()) {
            case EASY:
            case RECOVERY:
                setPair(1, R.string.label_pace, paceRange);
                setPair(2, R.string.label_distance, Labels.km(w.distanceKm()) + " " + km);
                setPair(3, 0, null);
                note = getString(w.type() == WorkoutType.RECOVERY
                        ? R.string.rx_note_recovery : R.string.rx_note_easy);
                break;
            case LONG:
                setPair(1, R.string.label_pace, paceRange);
                setPair(2, R.string.label_time, TimeText.formatDuration(
                        w.distanceKm() * (w.paceFastSecPerKm() + w.paceSlowSecPerKm()) / 2));
                setPair(3, 0, null);
                note = getString(R.string.rx_note_easy);
                break;
            case TEMPO:
                setPair(1, R.string.label_pace, pace);
                if (w.cruiseRepKm() > 0) {
                    setPair(2, R.string.label_distance, String.format(Locale.ROOT, "%s KM × %d",
                            Labels.km(w.cruiseRepKm()), Labels.cruiseReps(w)));
                    setPair(3, R.string.label_rest_between, getString(R.string.rest_one_minute));
                } else {
                    setPair(2, R.string.label_distance, Labels.km(w.tempoKm()) + " " + km);
                    setPair(3, 0, null);
                }
                break;
            case INTERVAL:
                setPair(1, R.string.label_pace, pace);
                setPair(2, R.string.label_rep, TimeText.formatDuration(
                        w.paceFastSecPerKm() * w.intervalRepMeters() / 1000.0));
                setPair(3, R.string.label_jog, w.recoveryMeters() + " M");
                break;
            default:
                setPair(1, 0, null);
                setPair(2, 0, null);
                setPair(3, 0, null);
                note = "";
                break;
        }
        ((TextView) findViewById(R.id.tvRxNote)).setText(note);
        etDistance.setText(String.format(Locale.ROOT, "%.1f", w.distanceKm()));
    }

    private void setPair(int index, int labelRes, String value) {
        int keyId = index == 1 ? R.id.tvK1 : index == 2 ? R.id.tvK2 : R.id.tvK3;
        int valueId = index == 1 ? R.id.tvV1 : index == 2 ? R.id.tvV2 : R.id.tvV3;
        TextView key = findViewById(keyId);
        TextView val = findViewById(valueId);
        int visibility = value == null ? View.INVISIBLE : View.VISIBLE;
        key.setVisibility(visibility);
        val.setVisibility(visibility);
        if (value != null) {
            key.setText(labelRes);
            val.setText(value);
        }
    }

    private void fill(WorkoutResult r) {
        if (r == null) {
            return;
        }
        if (r.isCompleted()) {
            tgStatus.check(R.id.btnDone);
            etDistance.setText(String.format(Locale.ROOT, "%.1f", r.distanceKm()));
            etTime.setText(TimeText.formatDuration(r.durationSec()));
            if (r.difficulty() != null) {
                tgDifficulty.check(difficultyId(r.difficulty()));
            }
        } else {
            tgStatus.check(R.id.btnMissed);
            tgReason.check(reasonId(r.missReason()));
        }
        showGroups();
    }

    private void showIssues(String text) {
        tvIssues.setText(text);
        tvIssues.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onSave() {
        int status = tgStatus.getCheckedButtonId();
        if (status == R.id.btnMissed) {
            MissReason reason = reasonOf(tgReason.getCheckedButtonId());
            if (reason == null) {
                showIssues(getString(R.string.result_pick_reason));
                return;
            }
            save(WorkoutResult.missed(date, reason));
            return;
        }
        if (status != R.id.btnDone) {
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
                sb.append(Labels.resultIssue(this, issue));
            }
            showIssues(sb.toString());
            return;
        }
        // 체감 난이도는 고르지 않아도 저장할 수 있다. 이때는 증가 판정을 하지 않는다.
        Difficulty difficulty = difficultyOf(tgDifficulty.getCheckedButtonId());
        save(WorkoutResult.completed(date, km, seconds, difficulty));
    }

    private void save(WorkoutResult result) {
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            repo.saveResult(date, result, today);
            return true;
        }, done -> finish());
    }

    private static int difficultyId(Difficulty d) {
        switch (d) {
            case VERY_EASY:
                return R.id.btnVeryEasy;
            case EASY:
                return R.id.btnEasy;
            case MODERATE:
                return R.id.btnModerate;
            case HARD:
                return R.id.btnHard;
            default:
                return R.id.btnVeryHard;
        }
    }

    private static Difficulty difficultyOf(int id) {
        if (id == R.id.btnVeryEasy) {
            return Difficulty.VERY_EASY;
        } else if (id == R.id.btnEasy) {
            return Difficulty.EASY;
        } else if (id == R.id.btnModerate) {
            return Difficulty.MODERATE;
        } else if (id == R.id.btnHard) {
            return Difficulty.HARD;
        } else if (id == R.id.btnVeryHard) {
            return Difficulty.VERY_HARD;
        }
        return null;
    }

    private static int reasonId(MissReason r) {
        switch (r) {
            case SCHEDULE:
                return R.id.btnSchedule;
            case BURDEN:
                return R.id.btnBurden;
            case PAIN:
                return R.id.btnPain;
            default:
                return R.id.btnExternal;
        }
    }

    private static MissReason reasonOf(int id) {
        if (id == R.id.btnSchedule) {
            return MissReason.SCHEDULE;
        } else if (id == R.id.btnBurden) {
            return MissReason.BURDEN;
        } else if (id == R.id.btnPain) {
            return MissReason.PAIN;
        } else if (id == R.id.btnExternal) {
            return MissReason.EXTERNAL;
        }
        return null;
    }
}
