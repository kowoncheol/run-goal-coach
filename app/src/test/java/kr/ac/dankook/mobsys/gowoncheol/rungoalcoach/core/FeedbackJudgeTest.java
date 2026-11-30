package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * 주간 피드백 판정 (docs/training-rules.md 10장).
 * 기준 계획: WeeklyPlannerTest 기본 사용자의 첫 주 (화 가벼운 달리기, 목 지속주, 일 긴 거리).
 */
public class FeedbackJudgeTest {

    static final LocalDate TUE = WeeklyPlannerTest.START.plusDays(1);
    static final LocalDate THU = WeeklyPlannerTest.START.plusDays(3);
    static final LocalDate SUN = WeeklyPlannerTest.START.plusDays(6);

    static final WeeklyPlan PLAN = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest().build());

    static WorkoutResult done(LocalDate date, Difficulty difficulty) {
        PlannedWorkout w = PLAN.workoutOn(date);
        return WorkoutResult.completed(date, w.distanceKm(), w.distanceKm() * 7 * 60, difficulty);
    }

    static WorkoutResult missed(LocalDate date, MissReason reason) {
        return WorkoutResult.missed(date, reason);
    }

    static WeeklyFeedback judge(WorkoutResult... results) {
        return FeedbackJudge.judge(PLAN, Arrays.asList(results), null);
    }

    @Test
    public void slideExampleKeepsLevelAndAsksToCheckDays() {
        // 화 완료, 목 지속주 어려움, 일 시간 부족으로 미완료 → 완료율 67%, 5번 규칙
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.MODERATE),
                done(THU, Difficulty.HARD),
                missed(SUN, MissReason.SCHEDULE));

        assertEquals(2.0 / 3, f.completionRate(), 1e-9);
        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.LOW_COMPLETION, f.basis());
        assertTrue(f.notes().contains(FeedbackNote.CHECK_AVAILABLE_DAYS));
    }

    @Test
    public void painAlwaysLeadsToRecoveryWithAdvice() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                missed(THU, MissReason.PAIN));

        assertEquals(Adjustment.RECOVER, f.adjustment());
        assertEquals(Basis.PAIN, f.basis());
        assertTrue(f.notes().contains(FeedbackNote.PAIN_ADVICE));
    }

    @Test
    public void veryHardPlusBurdenMissCountTogetherTowardDecrease() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.MODERATE),
                done(THU, Difficulty.VERY_HARD),
                missed(SUN, MissReason.BURDEN));

        assertEquals(Adjustment.DECREASE, f.adjustment());
        assertEquals(Basis.STRAIN, f.basis());
    }

    @Test
    public void singleVeryHardOnlyHoldsTheLevel() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                done(THU, Difficulty.VERY_HARD),
                done(SUN, Difficulty.MODERATE));

        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.HARD_SIGNAL, f.basis());
    }

    @Test
    public void hardSessionWithHighCompletionHoldsTheLevel() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                done(THU, Difficulty.HARD),
                done(SUN, Difficulty.MODERATE));

        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.HARD_SIGNAL, f.basis());
    }

    @Test
    public void everythingDoneAtModerateOrEasierIncreases() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                done(THU, Difficulty.MODERATE),
                done(SUN, Difficulty.MODERATE));

        assertEquals(Adjustment.INCREASE, f.adjustment());
        assertEquals(Basis.ALL_COMFORTABLE, f.basis());
    }

    @Test
    public void missingDifficultyBlocksIncreaseAndAsksToRecordIt() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                done(THU, null),
                done(SUN, Difficulty.MODERATE));

        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.DIFFICULTY_MISSING, f.basis());
        assertTrue(f.notes().contains(FeedbackNote.RECORD_DIFFICULTY));
    }

    @Test
    public void externalMissIsLeftOutOfCompletionRate() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.EASY),
                done(THU, Difficulty.MODERATE),
                missed(SUN, MissReason.EXTERNAL));

        assertEquals(1.0, f.completionRate(), 1e-9);
        assertEquals(Adjustment.INCREASE, f.adjustment());
    }

    @Test
    public void halfOrMoreUnrecordedSkipsJudgment() {
        WeeklyFeedback f = judge(done(TUE, Difficulty.EASY));

        assertEquals(2, f.unrecordedCount());
        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.INSUFFICIENT_RECORDS, f.basis());
    }

    @Test
    public void runningTwentyPercentMoreThanPlannedAddsCaution() {
        List<WorkoutResult> results = new ArrayList<>();
        for (LocalDate d : new LocalDate[] {TUE, THU, SUN}) {
            double km = PLAN.workoutOn(d).distanceKm() * 1.3;
            results.add(WorkoutResult.completed(d, km, km * 7 * 60, Difficulty.MODERATE));
        }
        WeeklyFeedback f = FeedbackJudge.judge(PLAN, results, null);

        assertTrue(f.notes().contains(FeedbackNote.RAN_MORE_THAN_PLANNED));
    }

    @Test
    public void taperWeekIsNotJudgedByTheTable() {
        LocalDate taperWeek = LocalDate.of(2027, 3, 8);
        WeeklyPlan taper = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest().planDate(taperWeek)
                .history(TrainingHistory.builder().lastWeekStart(taperWeek.minusWeeks(1))
                        .lastBaseVolumeKm(20).build())
                .build());
        List<WorkoutResult> results = new ArrayList<>();
        for (PlannedWorkout w : taper.workouts()) {
            if (w.type() != WorkoutType.REST) {
                results.add(WorkoutResult.completed(w.date(), w.distanceKm(), 1800, Difficulty.EASY));
            }
        }

        WeeklyFeedback f = FeedbackJudge.judge(taper, results, null);

        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.TAPER, f.basis());
    }

    @Test
    public void partialFirstWeekDoesNotIncrease() {
        WeeklyPlan partial = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(WeeklyPlannerTest.START.plusDays(2)).build());
        List<WorkoutResult> results = new ArrayList<>();
        for (PlannedWorkout w : partial.workouts()) {
            if (w.type() != WorkoutType.REST) {
                results.add(WorkoutResult.completed(w.date(), w.distanceKm(), 1800, Difficulty.EASY));
            }
        }

        WeeklyFeedback f = FeedbackJudge.judge(partial, results, null);

        assertEquals(1.0, f.completionRate(), 1e-9);
        assertEquals(Adjustment.MAINTAIN, f.adjustment());
        assertEquals(Basis.PARTIAL_WEEK, f.basis());
    }

    // ---- 페이스 미세 조정 (10.5절) ----

    @Test
    public void twoEasyWeeksInARowSpeedUpPaceByFiveSeconds() {
        WeeklyFeedback first = judge(
                done(TUE, Difficulty.VERY_EASY), done(THU, Difficulty.EASY), done(SUN, Difficulty.EASY));
        WeeklyFeedback second = FeedbackJudge.judge(PLAN, Arrays.asList(
                done(TUE, Difficulty.EASY), done(THU, Difficulty.EASY), done(SUN, Difficulty.VERY_EASY)),
                first);

        assertEquals(0.0, first.paceOffsetChangeSec(), 0);
        assertEquals(-5.0, second.paceOffsetChangeSec(), 0);
        assertTrue(second.notes().contains(FeedbackNote.PACE_FASTER_TRY_TIME_TRIAL));
    }

    @Test
    public void twoMostlyHardWeeksInARowSlowPaceByFiveSeconds() {
        WeeklyFeedback first = judge(
                done(TUE, Difficulty.HARD), done(THU, Difficulty.VERY_HARD), done(SUN, Difficulty.MODERATE));
        WeeklyFeedback second = FeedbackJudge.judge(PLAN, Arrays.asList(
                done(TUE, Difficulty.HARD), done(THU, Difficulty.HARD), done(SUN, Difficulty.EASY)),
                first);

        assertEquals(5.0, second.paceOffsetChangeSec(), 0);
        assertTrue(second.notes().contains(FeedbackNote.PACE_SLOWER));
    }

    @Test
    public void mixedWeekDoesNotChangePace() {
        WeeklyFeedback first = judge(
                done(TUE, Difficulty.EASY), done(THU, Difficulty.EASY), done(SUN, Difficulty.EASY));
        WeeklyFeedback second = FeedbackJudge.judge(PLAN, Arrays.asList(
                done(TUE, Difficulty.EASY), done(THU, Difficulty.MODERATE), done(SUN, Difficulty.EASY)),
                first);

        assertEquals(0.0, second.paceOffsetChangeSec(), 0);
        assertFalse(second.notes().contains(FeedbackNote.PACE_FASTER_TRY_TIME_TRIAL));
    }

    @Test
    public void summaryCountsAndDistances() {
        WeeklyFeedback f = judge(
                done(TUE, Difficulty.MODERATE),
                done(THU, Difficulty.HARD),
                missed(SUN, MissReason.SCHEDULE));

        assertEquals(3, f.plannedCount());
        assertEquals(2, f.completedCount());
        assertEquals(1, f.missedCount());
        assertEquals(PLAN.totalKm(), f.plannedKm(), 1e-9);
        assertEquals(PLAN.workoutOn(TUE).distanceKm() + PLAN.workoutOn(THU).distanceKm(),
                f.actualKm(), 1e-9);
    }
}
