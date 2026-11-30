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
}
