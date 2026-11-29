package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.junit.Test;

/**
 * 계획과 피드백을 다음 주 계획 입력으로 넘기는 연결부.
 * 기본 사용자는 WeeklyPlannerTest와 같고, 2027-01-11 주는 강화기다.
 */
public class TrainingHistoryTest {

    private static final LocalDate BUILD_WEEK = LocalDate.of(2027, 1, 11);
    private static final EnumSet<DayOfWeek> FIVE_DAYS = EnumSet.of(DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY);

    private static PlanRequest.Builder request(LocalDate week, TrainingHistory h) {
        return WeeklyPlannerTest.baseRequest()
                .planDate(week).availableDays(FIVE_DAYS).longestRecentKm(12).history(h);
    }

    private static WeeklyPlan buildWeekPlan() {
        TrainingHistory h = TrainingHistory.builder()
                .lastWeekStart(BUILD_WEEK.minusWeeks(1)).lastBaseVolumeKm(30)
                .lastQualityType(WorkoutType.TEMPO)
                .lastInterval(1, 4, Difficulty.MODERATE)
                .paceOffsetSec(5)
                .build();
        return WeeklyPlanner.plan(request(BUILD_WEEK, h).build());
    }

    private static PlannedWorkout first(WeeklyPlan plan, WorkoutType type) {
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == type) {
                return w;
            }
        }
        throw new AssertionError("no " + type);
    }

    private static List<WorkoutResult> allDone(WeeklyPlan plan, Difficulty d) {
        List<WorkoutResult> results = new ArrayList<>();
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() != WorkoutType.REST) {
                results.add(WorkoutResult.completed(w.date(), w.distanceKm(), 1800, d));
            }
        }
        return results;
    }

    @Test
    public void carriesWeekBaseAndJudgment() {
        WeeklyPlan plan = buildWeekPlan();
        WeeklyFeedback f = FeedbackJudge.judge(plan, allDone(plan, Difficulty.MODERATE), null);

        TrainingHistory next = TrainingHistory.next(plan, f, null);

        assertEquals(BUILD_WEEK, next.lastWeekStart);
        assertEquals(plan.baseVolumeKm(), next.lastBaseVolumeKm, 1e-9);
        assertEquals(Adjustment.INCREASE, next.lastAdjustment);
    }

    @Test
    public void completedIntervalRecordsStageRepsAndDifficulty() {
        WeeklyPlan plan = buildWeekPlan();
        PlannedWorkout interval = first(plan, WorkoutType.INTERVAL);
        WeeklyFeedback f = FeedbackJudge.judge(plan, allDone(plan, Difficulty.HARD), null);

        TrainingHistory next = TrainingHistory.next(plan, f, null);

        assertEquals(interval.intervalStage(), next.intervalStage);
        assertEquals(interval.intervalReps(), next.intervalReps);
        assertEquals(Difficulty.HARD, next.lastIntervalDifficulty);
    }

    @Test
    public void missedIntervalKeepsPreviousIntervalProgress() {
        WeeklyPlan plan = buildWeekPlan();
        PlannedWorkout interval = first(plan, WorkoutType.INTERVAL);
        List<WorkoutResult> results = new ArrayList<>();
        for (WorkoutResult r : allDone(plan, Difficulty.EASY)) {
            results.add(r.date().equals(interval.date())
                    ? WorkoutResult.missed(r.date(), MissReason.SCHEDULE) : r);
        }
        TrainingHistory previous = TrainingHistory.builder()
                .lastWeekStart(BUILD_WEEK.minusWeeks(1)).lastBaseVolumeKm(30)
                .lastInterval(1, 4, Difficulty.MODERATE).build();
        WeeklyFeedback f = FeedbackJudge.judge(plan, results, null);

        TrainingHistory next = TrainingHistory.next(plan, f, previous);

        assertEquals(1, next.intervalStage);
        assertEquals(4, next.intervalReps);
        assertEquals(Difficulty.MODERATE, next.lastIntervalDifficulty);
    }

    @Test
    public void rememberedQualityTypeIsTheFirstQualitySessionOfTheWeek() {
        WeeklyPlan plan = buildWeekPlan();
        PlannedWorkout firstQuality = null;
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type().isQuality()) {
                firstQuality = w;
                break;
            }
        }
        WeeklyFeedback f = FeedbackJudge.judge(plan, allDone(plan, Difficulty.MODERATE), null);

        assertEquals(firstQuality.type(), TrainingHistory.next(plan, f, null).lastQualityType);
    }

    @Test
    public void paceOffsetAccumulates() {
        WeeklyPlan plan = buildWeekPlan();
        TrainingHistory previous = TrainingHistory.builder()
                .lastWeekStart(BUILD_WEEK.minusWeeks(1)).lastBaseVolumeKm(30)
                .paceOffsetSec(5).build();
        WeeklyFeedback easyWeek = FeedbackJudge.judge(plan, allDone(plan, Difficulty.EASY), null);
        WeeklyFeedback easyAgain = FeedbackJudge.judge(plan, allDone(plan, Difficulty.EASY), easyWeek);

        TrainingHistory next = TrainingHistory.next(plan, easyAgain, previous);

        assertEquals(0.0, next.paceOffsetSec, 1e-9);
    }

    @Test
    public void unrecordedWeekStillMovesForward() {
        WeeklyPlan plan = buildWeekPlan();
        WeeklyFeedback f = FeedbackJudge.judge(plan, Collections.<WorkoutResult>emptyList(), null);

        TrainingHistory next = TrainingHistory.next(plan, f, null);

        assertEquals(Adjustment.MAINTAIN, next.lastAdjustment);
        assertEquals(0, next.intervalReps);
        assertNull(next.lastIntervalDifficulty);
    }

    @Test
    public void comfortableWeekLeadsToTenPercentMoreNextWeek() {
        WeeklyPlan plan = buildWeekPlan();
        WeeklyFeedback f = FeedbackJudge.judge(plan, allDone(plan, Difficulty.MODERATE), null);
        TrainingHistory next = TrainingHistory.next(plan, f, null);

        WeeklyPlan following = WeeklyPlanner.plan(request(BUILD_WEEK.plusWeeks(1), next).build());

        assertEquals(plan.baseVolumeKm() * 1.1, following.baseVolumeKm(), 0.5);
    }
}
