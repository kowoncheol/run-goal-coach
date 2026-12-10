package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 매주 계획을 모두 편안하게 완료한다고 가정하고 대회까지의 주간 거리를 미리 계산한다.
 * 실제 계획은 피드백에 따라 달라지므로 화면에는 "예상"으로 표시한다.
 */
public final class SeasonProjection {

    private SeasonProjection() {
    }

    /** @param first 첫 주 계획 요청. history는 무시하고 처음부터 계산한다. */
    public static List<WeekProjection> project(PlanRequest first) {
        List<WeekProjection> weeks = new ArrayList<>();
        LocalDate raceWeek = WeeklyPlanner.monday(first.raceDate);
        TrainingHistory history = null;
        double longest = first.longestRecentKm;
        LocalDate planDate = first.planDate;

        for (LocalDate week = WeeklyPlanner.monday(first.planDate);
             !week.isAfter(raceWeek); week = week.plusWeeks(1)) {
            WeeklyPlan plan = WeeklyPlanner.plan(PlanRequest.builder()
                    .raceDistance(first.raceDistance)
                    .raceDate(first.raceDate)
                    .programStart(first.programStart)
                    .planDate(planDate)
                    .availableDays(first.availableDays)
                    .vdot(first.vdot)
                    .usualWeeklyKm(first.usualWeeklyKm)
                    .longestRecentKm(longest)
                    .history(history)
                    .build());
            weeks.add(new WeekProjection(week, plan.phase(), plan.totalKm()));

            TrainingHistory.Builder next = TrainingHistory.builder()
                    .lastWeekStart(week)
                    .lastBaseVolumeKm(plan.baseVolumeKm())
                    .lastAdjustment(Adjustment.INCREASE);
            if (history != null) {
                next.lastQualityType(history.lastQualityType)
                        .lastInterval(history.intervalStage, history.intervalReps,
                                history.lastIntervalDifficulty);
            }
            for (PlannedWorkout w : plan.workouts()) {
                if (w.type().isQuality()) {
                    next.lastQualityType(w.type());
                    break;
                }
            }
            for (PlannedWorkout w : plan.workouts()) {
                if (w.type() == WorkoutType.INTERVAL) {
                    next.lastInterval(w.intervalStage(), w.intervalReps(), Difficulty.MODERATE);
                }
                if (w.type() != WorkoutType.RACE) {
                    longest = Math.max(longest, w.distanceKm());
                }
            }
            history = next.build();
            planDate = week.plusWeeks(1);
        }
        return weeks;
    }

    /** 테이퍼 전 마지막 몇 주를 보고 주간 거리가 멈췄는지 판단한다. */
    private static final int PLATEAU_WEEKS = 3;
    private static final double PLATEAU_SPREAD = 0.03;

    /**
     * 테이퍼 전 마지막 3주의 거리 차이가 최댓값의 3% 이내면, 1회 훈련 한도 때문에
     * 주간 거리가 더 늘지 않는 것으로 보고 그 최댓값을 돌려준다. 아니면 NaN.
     */
    public static double plateauKm(List<WeekProjection> weeks) {
        List<Double> before = new ArrayList<>();
        for (WeekProjection w : weeks) {
            if (w.phase() == Phase.BASE || w.phase() == Phase.BUILD) {
                before.add(w.totalKm());
            }
        }
        if (before.size() < PLATEAU_WEEKS) {
            return Double.NaN;
        }
        double min = Double.MAX_VALUE;
        double max = 0;
        for (double km : before.subList(before.size() - PLATEAU_WEEKS, before.size())) {
            min = Math.min(min, km);
            max = Math.max(max, km);
        }
        return max - min <= max * PLATEAU_SPREAD ? max : Double.NaN;
    }
}
