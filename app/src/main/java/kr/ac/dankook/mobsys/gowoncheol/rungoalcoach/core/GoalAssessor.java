package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 목표 현실성 판정 (docs/training-rules.md 2.3절, 8장). */
public final class GoalAssessor {

    private GoalAssessor() {
    }

    public static GoalAssessment assess(GoalInput in) {
        Vdot current = Vdot.fromRace(in.pbMeters, in.pbSeconds);
        Vdot goal = Vdot.fromRace(in.raceDistance.meters(), in.goalSeconds);

        boolean beginner = in.usualWeeklyKm < Rules.BEGINNER_WEEKLY_KM;
        double realistic = beginner ? Rules.GOAL_REALISTIC_RATE * Rules.BEGINNER_RELAXATION
                : Rules.GOAL_REALISTIC_RATE;
        double challenging = beginner ? Rules.GOAL_CHALLENGING_RATE * Rules.BEGINNER_RELAXATION
                : Rules.GOAL_CHALLENGING_RATE;

        double periods = in.weeksRemaining / 4.0;
        double ratePerFourWeeks = (goal.value() / current.value() - 1) / periods;

        GoalGrade grade;
        if (ratePerFourWeeks <= realistic) {
            grade = GoalGrade.REALISTIC;
        } else if (ratePerFourWeeks <= challenging) {
            grade = GoalGrade.CHALLENGING;
        } else {
            grade = GoalGrade.TOO_AGGRESSIVE;
        }

        double recommended = Vdot.of(current.value() * (1 + challenging * periods))
                .predictSeconds(in.raceDistance.meters());

        boolean caution = in.raceDistance == RaceDistance.HALF
                && in.pbMeters <= 5000
                && beginner;
        if (caution) {
            recommended *= 1 + Rules.HALF_PREDICTION_SLOWDOWN;
        }
        return new GoalAssessment(grade, recommended, caution);
    }
}
