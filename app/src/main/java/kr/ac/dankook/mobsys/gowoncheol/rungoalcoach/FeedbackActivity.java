package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackNote;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyFeedback;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 주간 피드백 화면. EXTRA_WEEK_START(epochDay) 주를 지금까지의 기록으로 판정한다. */
public class FeedbackActivity extends AppCompatActivity {

    private static final String EXTRA_WEEK_START = "weekStart";

    private CoachRepository repo;
    private LocalDate weekStart;

    /** 백그라운드에서 계산한 화면 값. */
    private static final class Screen {
        WeeklyPlan plan;
        WeeklyFeedback feedback;
        int weekNo;
    }

    public static Intent intent(Context context, LocalDate weekStart) {
        Intent intent = new Intent(context, FeedbackActivity.class);
        intent.putExtra(EXTRA_WEEK_START, weekStart.toEpochDay());
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_feedback);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);
        weekStart = LocalDate.ofEpochDay(getIntent().getLongExtra(EXTRA_WEEK_START,
                CoachRepository.monday(LocalDate.now()).toEpochDay()));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnNextPlan).setOnClickListener(v -> {
            startActivity(PlanActivity.intent(this, weekStart.plusWeeks(1)));
            finish();
        });

        Motion.pressable(findViewById(R.id.btnNextPlan), findViewById(R.id.btnBack));

        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            Screen s = new Screen();
            s.plan = repo.planForWeek(weekStart, today);
            s.feedback = s.plan != null ? repo.judgeWeek(weekStart) : null;
            if (repo.goal() != null) {
                s.weekNo = CoachRepository.weekNumber(repo.goal(), weekStart);
            }
            return s;
        }, this::render);
    }

    private void render(Screen s) {
        TextView tvWeek = findViewById(R.id.tvWeek);
        TextView tvRate = findViewById(R.id.tvRate);
        TextView tvDone = findViewById(R.id.tvDone);
        TextView tvActual = findViewById(R.id.tvActual);
        TextView tvHard = findViewById(R.id.tvHard);
        TextView tvMissed = findViewById(R.id.tvMissed);
        TextView tvHeadline = findViewById(R.id.tvHeadline);
        TextView tvVerdict = findViewById(R.id.tvVerdict);
        TextView tvNotes = findViewById(R.id.tvNotes);

        String range = Labels.weekRange(this, weekStart);
        tvWeek.setText(s.weekNo > 0 ? String.format(java.util.Locale.ROOT, "WEEK %02d · %s", s.weekNo, range)
                : range);

        WeeklyFeedback f = s.feedback;
        if (f == null) {
            tvRate.setText(R.string.rate_none);
            tvVerdict.setText(R.string.feedback_none);
            return;
        }

        tvRate.setText(Double.isNaN(f.completionRate())
                ? getString(R.string.rate_none)
                : getString(R.string.rate_value, (int) Math.round(f.completionRate() * 100)));
        tvDone.setText(getString(R.string.value_done, f.completedCount(), f.plannedCount()));
        tvActual.setText(getString(R.string.value_actual, Labels.km(f.actualKm()), Labels.km(f.plannedKm())));

        StringBuilder hard = new StringBuilder();
        StringBuilder missed = new StringBuilder();
        for (WorkoutResult r : f.notable()) {
            String item = getString(R.string.memo_item, Labels.day(this, r.date().getDayOfWeek()),
                    r.isCompleted() ? Labels.type(this, s.plan.workoutOn(r.date()).type())
                            : Labels.reason(this, r.missReason()));
            StringBuilder target = r.isCompleted() ? hard : missed;
            if (target.length() > 0) {
                target.append('\n');
            }
            target.append(item);
        }
        tvHard.setText(hard.length() > 0 ? hard : getString(R.string.none));
        tvMissed.setText(missed.length() > 0 ? missed : getString(R.string.none));
        tvMissed.setTextColor(ContextCompat.getColor(this,
                missed.length() > 0 ? R.color.warn : R.color.text_1));

        tvHeadline.setText(Labels.head(this, f.basis()));
        tvVerdict.setText(Labels.basis(this, f.basis()));
        StringBuilder notes = new StringBuilder();
        for (FeedbackNote n : f.notes()) {
            if (notes.length() > 0) {
                notes.append('\n');
            }
            notes.append(Labels.note(this, n));
        }
        tvNotes.setText(notes.length() > 0 ? notes : getString(R.string.notes_none));
    }
}
