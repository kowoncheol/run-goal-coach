package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

/** 목표 입력 검사 (docs/training-rules.md 11장). */
public final class GoalValidator {

    private GoalValidator() {
    }

    public static Set<GoalIssue> validate(GoalForm f, LocalDate today) {
        Set<GoalIssue> issues = EnumSet.noneOf(GoalIssue.class);
        boolean half = f.raceDistance == RaceDistance.HALF;

        int minWeeks = half ? Rules.HALF_MIN_WEEKS : Rules.TEN_K_MIN_WEEKS;
        if (f.raceDate.isBefore(today.plusWeeks(minWeeks))) {
            issues.add(GoalIssue.RACE_TOO_SOON);
        }
        if (f.raceDate.isAfter(today.plusYears(1))) {
            issues.add(GoalIssue.RACE_TOO_FAR);
        }

        double goalMin = f.goalSeconds / 60;
        boolean goalInRange = half ? goalMin >= 60 && goalMin <= 240 : goalMin >= 30 && goalMin <= 120;
        if (!goalInRange) {
            issues.add(GoalIssue.GOAL_OUT_OF_RANGE);
        }

        double pbMin = f.pbSeconds / 60;
        boolean pbInRange;
        if (f.pbMeters <= 5000) {
            pbInRange = pbMin >= 13 && pbMin <= 60;
        } else if (f.pbMeters <= 10000) {
            pbInRange = pbMin >= 26 && pbMin <= 120;
        } else {
            pbInRange = pbMin >= 58 && pbMin <= 240;
        }
        if (!pbInRange) {
            issues.add(GoalIssue.PB_OUT_OF_RANGE);
        } else if (goalInRange) {
            double current = Vdot.fromRace(f.pbMeters, f.pbSeconds)
                    .predictSeconds(f.raceDistance.meters());
            if (f.goalSeconds >= current) {
                issues.add(GoalIssue.GOAL_NOT_FASTER);
            }
        }
        if (f.pbDate.isAfter(today)) {
            issues.add(GoalIssue.PB_DATE_IN_FUTURE);
        } else if (f.pbDate.isBefore(today.minusMonths(6))) {
            issues.add(GoalIssue.WARN_PB_OLD);
        }

        if (f.usualWeeklyKm < 0 || f.usualWeeklyKm > 100) {
            issues.add(GoalIssue.WEEKLY_OUT_OF_RANGE);
        }
        if (f.longestRecentKm < 0 || f.longestRecentKm > 42) {
            issues.add(GoalIssue.LONGEST_OUT_OF_RANGE);
        } else if (f.longestRecentKm > f.usualWeeklyKm) {
            issues.add(GoalIssue.LONGEST_OVER_WEEKLY);
        }

        if (f.availableDayCount < 2) {
            issues.add(GoalIssue.TOO_FEW_DAYS);
        } else if (half && f.availableDayCount == 2) {
            issues.add(GoalIssue.WARN_HALF_TWO_DAYS);
        }
        if (half && f.usualWeeklyKm < Rules.HALF_LOW_MILEAGE_KM) {
            issues.add(GoalIssue.WARN_HALF_LOW_MILEAGE);
        }
        return issues;
    }
}
