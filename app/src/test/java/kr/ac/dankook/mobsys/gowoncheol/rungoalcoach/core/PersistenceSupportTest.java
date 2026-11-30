package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** DB에 저장했다가 다시 읽은 값으로 같은 결과가 나오는지. */
public class PersistenceSupportTest {

    @Test
    public void restoredPlanJudgesExactlyLikeTheOriginal() {
        WeeklyPlan original = FeedbackJudgeTest.PLAN;
        List<PlannedWorkout> copied = new ArrayList<>();
        for (PlannedWorkout w : original.workouts()) {
            copied.add(PlannedWorkout.restore(w.date(), w.type(), w.distanceKm(), w.durationMin(),
                    w.paceFastSecPerKm(), w.paceSlowSecPerKm(), w.warmupMin(), w.tempoKm(),
                    w.cruiseRepKm(), w.intervalStage(), w.intervalRepMeters(), w.intervalReps(),
                    w.recoveryMeters(), w.recoverySec()));
        }
        WeeklyPlan restored = WeeklyPlan.restore(original.weekStart(), original.phase(),
                original.baseVolumeKm(), copied, original.isPartialWeek());
        List<WorkoutResult> results = Arrays.asList(
                FeedbackJudgeTest.done(FeedbackJudgeTest.TUE, Difficulty.MODERATE),
                FeedbackJudgeTest.done(FeedbackJudgeTest.THU, Difficulty.HARD),
                FeedbackJudgeTest.missed(FeedbackJudgeTest.SUN, MissReason.SCHEDULE));

        WeeklyFeedback a = FeedbackJudge.judge(original, results, null);
        WeeklyFeedback b = FeedbackJudge.judgeWithPreviousSignal(restored, results, null);

        assertEquals(original.totalKm(), restored.totalKm(), 1e-9);
        assertEquals(a.adjustment(), b.adjustment());
        assertEquals(a.basis(), b.basis());
        assertEquals(a.completionRate(), b.completionRate(), 1e-9);
    }

    @Test
    public void judgingWithPreviousSignalMatchesJudgingWithPreviousFeedback() {
        WeeklyPlan plan = FeedbackJudgeTest.PLAN;
        List<WorkoutResult> easy = Arrays.asList(
                FeedbackJudgeTest.done(FeedbackJudgeTest.TUE, Difficulty.EASY),
                FeedbackJudgeTest.done(FeedbackJudgeTest.THU, Difficulty.EASY),
                FeedbackJudgeTest.done(FeedbackJudgeTest.SUN, Difficulty.VERY_EASY));
        WeeklyFeedback first = FeedbackJudge.judge(plan, easy, null);

        WeeklyFeedback viaFeedback = FeedbackJudge.judge(plan, easy, first);
        WeeklyFeedback viaSignal = FeedbackJudge.judgeWithPreviousSignal(plan, easy, first.signal());

        assertEquals(viaFeedback.paceOffsetChangeSec(), viaSignal.paceOffsetChangeSec(), 0);
    }

    @Test
    public void historyValuesAreReadableForStorage() {
        TrainingHistory h = TrainingHistory.builder()
                .lastWeekStart(FeedbackJudgeTest.TUE.minusDays(1)).lastBaseVolumeKm(20)
                .lastAdjustment(Adjustment.DECREASE).lastQualityType(WorkoutType.TEMPO)
                .lastInterval(2, 4, Difficulty.HARD).paceOffsetSec(-5).build();

        assertEquals(FeedbackJudgeTest.TUE.minusDays(1), h.lastWeekStart());
        assertEquals(20, h.lastBaseVolumeKm(), 0);
        assertEquals(Adjustment.DECREASE, h.lastAdjustment());
        assertEquals(WorkoutType.TEMPO, h.lastQualityType());
        assertEquals(2, h.intervalStage());
        assertEquals(4, h.intervalReps());
        assertEquals(Difficulty.HARD, h.lastIntervalDifficulty());
        assertEquals(-5, h.paceOffsetSec(), 0);
    }
}
