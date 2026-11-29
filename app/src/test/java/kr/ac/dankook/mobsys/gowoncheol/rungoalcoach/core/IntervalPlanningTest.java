package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;

import org.junit.Test;

/**
 * 강화기 인터벌 처방 (docs/training-rules.md 7.2~7.3절).
 * 기본 사용자는 WeeklyPlannerTest와 같고, 계획 주는 강화기인 2027-01-04 주다.
 * 목요일이 질 훈련 날이다.
 */
public class IntervalPlanningTest {

    private static final LocalDate BUILD_WEEK = LocalDate.of(2027, 1, 4);
    private static final LocalDate THURSDAY = BUILD_WEEK.plusDays(3);

    private static TrainingHistory.Builder lastWeek(double baseKm) {
        return TrainingHistory.builder()
                .lastWeekStart(BUILD_WEEK.minusWeeks(1))
                .lastBaseVolumeKm(baseKm)
                .lastAdjustment(Adjustment.MAINTAIN)
                .lastQualityType(WorkoutType.TEMPO);
    }

    private static PlannedWorkout thursday(TrainingHistory history) {
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(BUILD_WEEK)
                .longestRecentKm(12)
                .history(history)
                .build());
        assertEquals(Phase.BUILD, plan.phase());
        return plan.workoutOn(THURSDAY);
    }

    @Test
    public void firstIntervalIsStageOneThreeTimes400mWith200mJogAtFiveKPace() {
        PlannedWorkout w = thursday(lastWeek(20).build());

        assertEquals(WorkoutType.INTERVAL, w.type());
        assertEquals(1, w.intervalStage());
        assertEquals(400, w.intervalRepMeters());
        assertEquals(3, w.intervalReps());
        assertEquals(200, w.recoveryMeters());
        // 10km 60분 러너의 5km 예상 기록 28:52 → 5:46/km
        assertEquals(5 * 60 + 46, w.paceFastSecPerKm(), 2);
    }

    @Test
    public void qualityAlternatesBackToTempoAfterIntervalWeek() {
        PlannedWorkout w = thursday(lastWeek(20).lastQualityType(WorkoutType.INTERVAL).build());

        assertEquals(WorkoutType.TEMPO, w.type());
    }

    @Test
    public void repsGrowByOneWhenLastIntervalWasNotHard() {
        PlannedWorkout w = thursday(lastWeek(30).lastInterval(1, 4, Difficulty.MODERATE).build());

        assertEquals(1, w.intervalStage());
        assertEquals(5, w.intervalReps());
    }

    @Test
    public void repsStayWhenLastIntervalWasHard() {
        PlannedWorkout w = thursday(lastWeek(30).lastInterval(1, 4, Difficulty.HARD).build());

        assertEquals(4, w.intervalReps());
    }

    @Test
    public void repsStayWhenLastIntervalDifficultyWasNotRecorded() {
        PlannedWorkout w = thursday(lastWeek(30).lastInterval(1, 4, null).build());

        assertEquals(4, w.intervalReps());
    }

    @Test
    public void repsDropByOneWhenLastIntervalWasVeryHard() {
        PlannedWorkout w = thursday(lastWeek(30).lastInterval(1, 4, Difficulty.VERY_HARD).build());

        assertEquals(3, w.intervalReps());
    }

    @Test
    public void repsAreCappedByEightPercentOfWeeklyVolume() {
        // 주 20km → 인터벌 총량 1.6km → 400m는 최대 4회
        PlannedWorkout w = thursday(lastWeek(20).lastInterval(1, 6, Difficulty.EASY).build());

        assertEquals(4, w.intervalReps());
    }

    @Test
    public void afterStageOneMaximumMovesToStageTwo800mWith400mJogAtIntervalPace() {
        PlannedWorkout w = thursday(lastWeek(40).lastInterval(1, 8, Difficulty.MODERATE).build());

        assertEquals(2, w.intervalStage());
        assertEquals(800, w.intervalRepMeters());
        assertEquals(3, w.intervalReps());
        assertEquals(400, w.recoveryMeters());
        // VDOT 32.3의 I 페이스 5:34/km
        assertEquals(5 * 60 + 34, w.paceFastSecPerKm(), 2);
    }

    @Test
    public void stageThreeIsSkippedWhenOneKmRepWouldTakeOverFiveMinutes() {
        // I 페이스 5:34/km → 1000m에 5분 34초 → 3단계 불가, 2단계 최대 6회 유지
        PlannedWorkout w = thursday(lastWeek(80).lastInterval(2, 6, Difficulty.EASY).build());

        assertEquals(2, w.intervalStage());
        assertEquals(6, w.intervalReps());
    }

    @Test
    public void tooSmallIntervalVolumeFallsBackToTempo() {
        // 주 14km → 인터벌 총량 1.12km < 400m × 3회
        PlannedWorkout w = thursday(lastWeek(14).build());

        assertEquals(WorkoutType.TEMPO, w.type());
    }
}
