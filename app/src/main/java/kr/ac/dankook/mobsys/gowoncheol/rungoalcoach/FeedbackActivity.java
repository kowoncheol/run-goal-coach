package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackNote;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyFeedback;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 주간 피드백 화면. EXTRA_WEEK_START(epochDay) 주를 지금까지의 기록으로 판정한다. */
public class FeedbackActivity extends AppCompatActivity {

    private static final String EXTRA_WEEK_START = "weekStart";

    private CoachRepository repo;
    private LocalDate weekStart;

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

        ((TextView) findViewById(R.id.tvWeekRange)).setText(Labels.weekRange(this, weekStart));
        findViewById(R.id.btnNextPlan).setOnClickListener(v ->
                startActivity(PlanActivity.intent(this, weekStart.plusWeeks(1))));

        LocalDate today = LocalDate.now();
        Screens.IO.execute(() -> {
            WeeklyPlan plan = repo.planForWeek(weekStart, today);
            WeeklyFeedback feedback = plan != null ? repo.judgeWeek(weekStart) : null;
            runOnUiThread(() -> render(plan, feedback));
        });
    }

    private void render(WeeklyPlan plan, WeeklyFeedback f) {
        TextView tvRate = findViewById(R.id.tvRate);
        TextView tvCount = findViewById(R.id.tvCount);
        TextView tvDistance = findViewById(R.id.tvDistance);
        TextView tvMemos = findViewById(R.id.tvMemos);
        TextView tvVerdict = findViewById(R.id.tvVerdict);
        TextView tvNotes = findViewById(R.id.tvNotes);

        if (f == null) {
            tvRate.setText(R.string.feedback_rate_none);
            tvVerdict.setText(R.string.feedback_none);
            return;
        }

        tvRate.setText(Double.isNaN(f.completionRate())
                ? getString(R.string.feedback_rate_none)
                : getString(R.string.feedback_rate, (int) Math.round(f.completionRate() * 100)));
        String count = getString(R.string.feedback_count, f.plannedCount(), f.completedCount());
        if (f.unrecordedCount() > 0) {
            count += " · " + getString(R.string.feedback_unrecorded, f.unrecordedCount());
        }
        tvCount.setText(count);
        tvDistance.setText(getString(R.string.feedback_distance, f.actualKm(), f.plannedKm()));

        StringBuilder memos = new StringBuilder();
        for (WorkoutResult r : f.notable()) {
            String day = Labels.day(this, r.date().getDayOfWeek());
            String type = Labels.type(this, plan.workoutOn(r.date()).type());
            if (memos.length() > 0) {
                memos.append('\n');
            }
            if (r.isCompleted()) {
                Difficulty d = r.difficulty();
                memos.append(getString(R.string.memo_hard, day, type, Labels.difficulty(this, d)));
            } else {
                memos.append(getString(R.string.memo_missed, day, type,
                        Labels.reason(this, r.missReason())));
            }
        }
        tvMemos.setText(memos.length() > 0 ? memos.toString() : getString(R.string.feedback_memo_none));

        tvVerdict.setText(Labels.basis(this, f.basis()));
        StringBuilder notes = new StringBuilder();
        for (FeedbackNote n : f.notes()) {
            if (notes.length() > 0) {
                notes.append('\n');
            }
            notes.append("• ").append(Labels.note(this, n));
        }
        tvNotes.setText(notes.toString());
    }
}
