package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;

/** 목표 설정 화면 입력값. */
public final class GoalForm {

    final RaceDistance raceDistance;
    final LocalDate raceDate;
    final double goalSeconds;
    final double pbMeters;
    final double pbSeconds;
    final LocalDate pbDate;
    final double usualWeeklyKm;
    final double longestRecentKm;
    final int availableDayCount;

    private GoalForm(Builder b) {
        raceDistance = b.raceDistance;
        raceDate = b.raceDate;
        goalSeconds = b.goalSeconds;
        pbMeters = b.pbMeters;
        pbSeconds = b.pbSeconds;
        pbDate = b.pbDate;
        usualWeeklyKm = b.usualWeeklyKm;
        longestRecentKm = b.longestRecentKm;
        availableDayCount = b.availableDayCount;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private RaceDistance raceDistance;
        private LocalDate raceDate;
        private double goalSeconds;
        private double pbMeters;
        private double pbSeconds;
        private LocalDate pbDate;
        private double usualWeeklyKm;
        private double longestRecentKm;
        private int availableDayCount;

        public Builder raceDistance(RaceDistance v) {
            raceDistance = v;
            return this;
        }

        public Builder raceDate(LocalDate v) {
            raceDate = v;
            return this;
        }

        public Builder goalSeconds(double v) {
            goalSeconds = v;
            return this;
        }

        public Builder pb(double meters, double seconds, LocalDate date) {
            pbMeters = meters;
            pbSeconds = seconds;
            pbDate = date;
            return this;
        }

        public Builder usualWeeklyKm(double v) {
            usualWeeklyKm = v;
            return this;
        }

        public Builder longestRecentKm(double v) {
            longestRecentKm = v;
            return this;
        }

        public Builder availableDayCount(int v) {
            availableDayCount = v;
            return this;
        }

        public GoalForm build() {
            return new GoalForm(this);
        }
    }
}
