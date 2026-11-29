package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;

import org.junit.Test;

/**
 * 주간 거리 조정(5.3절, 10.3절), 테이퍼(4.2절), 요일 배치(6장) 규칙.
 * 기본 사용자는 WeeklyPlannerTest와 같다.
 * 2027-01-04 주가 강화기 첫 주(단계 전환), 2027-03-08 주가 테이퍼 1주차, 2027-03-15 주가 대회 주다.
 * 판정 비율을 확인하는 테스트는 한도에 걸리지 않도록 주 5일(월·화·목·금·일)로 계획한다.
 */
public class WeeklyVolumeAndScheduleTest {

    private static final LocalDate TRANSITION_WEEK = LocalDate.of(2027, 1, 4);
    private static final LocalDate BUILD_WEEK = LocalDate.of(2027, 1, 11);
    private static final LocalDate TAPER_WEEK = LocalDate.of(2027, 3, 8);
    private static final LocalDate RACE_WEEK = LocalDate.of(2027, 3, 15);

    private static TrainingHistory history(LocalDate lastWeek, double base, Adjustment adj) {
        return TrainingHistory.builder()
                .lastWeekStart(lastWeek)
                .lastBaseVolumeKm(base)
                .lastAdjustment(adj)
                .lastQualityType(WorkoutType.INTERVAL)
                .build();
    }

    private static final EnumSet<DayOfWeek> FIVE_DAYS = EnumSet.of(DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY);

    private static WeeklyPlan planFor(LocalDate week, TrainingHistory h) {
        return WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(week).longestRecentKm(12).availableDays(FIVE_DAYS).history(h).build());
    }

    private static WeeklyPlan threeDayPlanFor(LocalDate week, TrainingHistory h) {
        return WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(week).longestRecentKm(12).history(h).build());
    }

    private static PlannedWorkout firstOfType(WeeklyPlan plan, WorkoutType type) {
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == type) {
                return w;
            }
        }
        throw new AssertionError("no " + type);
    }

    private static boolean hasType(WeeklyPlan plan, WorkoutType type) {
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == type) {
                return true;
            }
        }
        return false;
    }

    // ---- 피드백 판정 반영 ----

    @Test
    public void increaseAddsTenPercent() {
        WeeklyPlan plan = planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(1), 30, Adjustment.INCREASE));
        assertEquals(33.0, plan.baseVolumeKm(), 0.01);
    }

    @Test
    public void decreaseRemovesTenPercent() {
        WeeklyPlan plan = planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(1), 30, Adjustment.DECREASE));
        assertEquals(27.0, plan.baseVolumeKm(), 0.01);
    }

    @Test
    public void recoverRemovesTwentyPercentAndReplacesQualityWithEasy() {
        WeeklyPlan plan = planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(1), 30, Adjustment.RECOVER));

        assertEquals(24.0, plan.baseVolumeKm(), 0.01);
        assertFalse(hasType(plan, WorkoutType.TEMPO));
        assertFalse(hasType(plan, WorkoutType.INTERVAL));
    }

    @Test
    public void firstWeekOfBuildPhaseDoesNotIncrease() {
        WeeklyPlan plan = planFor(TRANSITION_WEEK,
                history(TRANSITION_WEEK.minusWeeks(1), 30, Adjustment.INCREASE));
        assertEquals(30.0, plan.baseVolumeKm(), 0.01);
    }

    @Test
    public void baseVolumeFollowsWhatTheWeekCouldActuallyHold() {
        // 주 3일이면 긴 거리 한도 때문에 47km를 다 채울 수 없다.
        // 다음 주 기준은 실제 계획 거리여야 한다 (10.4절).
        WeeklyPlan plan = threeDayPlanFor(BUILD_WEEK,
                history(BUILD_WEEK.minusWeeks(1), 47, Adjustment.MAINTAIN));

        assertEquals(plan.totalKm(), plan.baseVolumeKm(), 0.01);
    }

    // ---- 공백 ----

    @Test
    public void oneWeekGapKeepsLastVolumeAndIgnoresJudgment() {
        WeeklyPlan plan = planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(2), 30, Adjustment.INCREASE));
        assertEquals(30.0, plan.baseVolumeKm(), 0.01);
    }

    @Test
    public void twoWeekGapRestartsAtEightyPercent() {
        WeeklyPlan plan = planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(3), 30, Adjustment.INCREASE));
        assertEquals(24.0, plan.baseVolumeKm(), 0.01);
    }

    // ---- 테이퍼 ----

    @Test
    public void taperWeekStillHasQualitySessions() {
        WeeklyPlan plan = threeDayPlanFor(TAPER_WEEK,
                history(TAPER_WEEK.minusWeeks(1), 16, Adjustment.MAINTAIN));

        assertTrue(hasType(plan, WorkoutType.TEMPO) || hasType(plan, WorkoutType.INTERVAL));
    }

    @Test
    public void taperWeekKeepsBaseButRunsSixtyPercent() {
        WeeklyPlan plan = planFor(TAPER_WEEK, history(TAPER_WEEK.minusWeeks(1), 30, Adjustment.INCREASE));

        assertEquals(Phase.TAPER, plan.phase());
        assertEquals(30.0, plan.baseVolumeKm(), 0.01);
        assertEquals(18.0, plan.totalKm(), 1.0);
    }

    @Test
    public void raceWeekRunsFortyPercentAndMarksRaceDay() {
        WeeklyPlan plan = planFor(RACE_WEEK, history(RACE_WEEK.minusWeeks(1), 30, Adjustment.MAINTAIN));

        assertEquals(Phase.RACE_WEEK, plan.phase());
        assertEquals(WorkoutType.RACE, plan.workoutOn(WeeklyPlannerTest.RACE).type());
        assertEquals(10.0, plan.workoutOn(WeeklyPlannerTest.RACE).distanceKm(), 0.01);
        assertFalse(hasType(plan, WorkoutType.LONG));
        // 대회 주는 짧게 고정하므로 −60%(12km)보다 더 줄 수 있다.
        assertTrue(String.valueOf(plan.totalKm()), plan.totalKm() <= 12.0);
    }

    @Test
    public void raceWeekRestsTheDayBeforeKeepsEasyShortAndHasOneMinimalQualitySession() {
        TrainingHistory h = TrainingHistory.builder()
                .lastWeekStart(RACE_WEEK.minusWeeks(1)).lastBaseVolumeKm(30)
                .lastQualityType(WorkoutType.TEMPO)
                .lastInterval(2, 5, Difficulty.MODERATE).build();
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(RACE_WEEK).longestRecentKm(12)
                .availableDays(EnumSet.allOf(DayOfWeek.class)).history(h).build());

        assertEquals(WorkoutType.REST, plan.workoutOn(WeeklyPlannerTest.RACE.minusDays(1)).type());
        int quality = 0;
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == WorkoutType.EASY) {
                assertTrue(w.date() + " " + w.durationMin(), w.durationMin() <= 30);
            }
            if (w.type().isQuality()) {
                quality++;
                assertEquals(WorkoutType.INTERVAL, w.type());
                assertEquals(2, w.intervalStage());
                assertEquals(3, w.intervalReps());
            }
        }
        assertEquals(1, quality);
    }

    // ---- 가벼운 달리기 상한 ----

    @Test
    public void easyRunIsAtMostThreeQuartersOfTheLongRun() {
        WeeklyPlan plan = threeDayPlanFor(BUILD_WEEK,
                history(BUILD_WEEK.minusWeeks(1), 47, Adjustment.MAINTAIN));
        double longKm = plan.workoutOn(BUILD_WEEK.plusDays(6)).distanceKm();

        PlannedWorkout tuesday = plan.workoutOn(BUILD_WEEK.plusDays(1));
        assertEquals(WorkoutType.EASY, tuesday.type());
        assertTrue(tuesday.distanceKm() + " vs long " + longKm, tuesday.distanceKm() <= longKm * 0.75 + 1e-9);
    }

    // ---- 주 중간 시작 ----

    @Test
    public void midWeekStartSchedulesFromTodayWithProratedVolume() {
        LocalDate wednesday = WeeklyPlannerTest.START.plusDays(2);
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(wednesday).availableDays(EnumSet.allOf(DayOfWeek.class))
                .usualWeeklyKm(30).build());

        assertEquals(WorkoutType.REST, plan.workoutOn(wednesday.minusDays(1)).type());
        assertEquals(30.0, plan.baseVolumeKm(), 0.01);
        assertEquals(30.0 * 5 / 7, plan.totalKm(), 0.7);
    }

    // ---- 요일 배치 ----

    @Test
    public void atMostFiveTrainingDaysEvenWhenAllDaysAreAvailable() {
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .availableDays(EnumSet.allOf(DayOfWeek.class)).usualWeeklyKm(30).build());

        int trainingDays = 0;
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() != WorkoutType.REST) {
                trainingDays++;
            }
        }
        assertEquals(5, trainingDays);
    }

    @Test
    public void easyRunsAreAtLeastTwentyMinutes() {
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .availableDays(EnumSet.allOf(DayOfWeek.class)).usualWeeklyKm(8).build());

        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == WorkoutType.EASY) {
                assertTrue(w.date() + " " + w.durationMin(), w.durationMin() >= 20);
            }
        }
    }

    @Test
    public void qualityNextToLongRunBecomesEasy() {
        WeeklyPlan plan = planFor(BUILD_WEEK, null);
        WeeklyPlan weekend = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .planDate(BUILD_WEEK)
                .availableDays(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
                .build());

        assertEquals(Phase.BUILD, plan.phase());
        assertEquals(WorkoutType.EASY, weekend.workoutOn(BUILD_WEEK.plusDays(5)).type());
        assertEquals(WorkoutType.LONG, weekend.workoutOn(BUILD_WEEK.plusDays(6)).type());
    }

    // ---- 긴 거리 달리기 최대치 (5.1절) ----

    @Test
    public void halfMarathonLongRunIsCappedAtEighteenKm() {
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .raceDistance(RaceDistance.HALF).usualWeeklyKm(70).longestRecentKm(25).build());

        assertEquals(18.0, plan.workoutOn(WeeklyPlannerTest.START.plusDays(6)).distanceKm(), 0.01);
    }

    @Test
    public void tenKmLongRunIsCappedAtNinetyMinutes() {
        WeeklyPlan plan = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .usualWeeklyKm(50).longestRecentKm(20).build());
        PlannedWorkout longRun = plan.workoutOn(WeeklyPlannerTest.START.plusDays(6));
        double easyMidPace = (longRun.paceFastSecPerKm() + longRun.paceSlowSecPerKm()) / 2;

        assertEquals(90.0, longRun.distanceKm() * easyMidPace / 60, 1.0);
    }

    // ---- 페이스 미세 조정 (10.5절) ----

    @Test
    public void paceOffsetFromHistorySlowsPaces() {
        TrainingHistory slower = TrainingHistory.builder()
                .lastWeekStart(BUILD_WEEK.minusWeeks(1)).lastBaseVolumeKm(20)
                .lastQualityType(WorkoutType.INTERVAL).paceOffsetSec(5).build();
        PlannedWorkout normal = firstOfType(planFor(BUILD_WEEK, history(BUILD_WEEK.minusWeeks(1), 20,
                Adjustment.MAINTAIN)), WorkoutType.TEMPO);
        PlannedWorkout adjusted = firstOfType(planFor(BUILD_WEEK, slower), WorkoutType.TEMPO);

        assertEquals(normal.paceFastSecPerKm() + 5, adjusted.paceFastSecPerKm(), 0.01);
    }
}
