package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 목표 현실성 판정에 필요한 입력. */
public final class GoalInput {

    final RaceDistance raceDistance;
    final double goalSeconds;
    final double pbMeters;
    final double pbSeconds;
    final double weeksRemaining;
    final double usualWeeklyKm;

    public GoalInput(RaceDistance raceDistance, double goalSeconds,
                     double pbMeters, double pbSeconds,
                     double weeksRemaining, double usualWeeklyKm) {
        this.raceDistance = raceDistance;
        this.goalSeconds = goalSeconds;
        this.pbMeters = pbMeters;
        this.pbSeconds = pbSeconds;
        this.weeksRemaining = weeksRemaining;
        this.usualWeeklyKm = usualWeeklyKm;
    }
}
