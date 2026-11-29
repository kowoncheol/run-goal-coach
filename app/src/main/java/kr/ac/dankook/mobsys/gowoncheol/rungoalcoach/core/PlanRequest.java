package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

/** 한 주 계획을 만드는 데 필요한 입력. */
public final class PlanRequest {

    final RaceDistance raceDistance;
    final LocalDate raceDate;
    final LocalDate programStart;
    final LocalDate planDate;
    final Set<DayOfWeek> availableDays;
    final Vdot vdot;
    final double usualWeeklyKm;
    final double longestRecentKm;
    final TrainingHistory history;

    private PlanRequest(Builder b) {
        this.raceDistance = b.raceDistance;
        this.raceDate = b.raceDate;
        this.programStart = b.programStart;
        this.planDate = b.planDate;
        this.availableDays = EnumSet.copyOf(b.availableDays);
        this.vdot = b.vdot;
        this.usualWeeklyKm = b.usualWeeklyKm;
        this.longestRecentKm = b.longestRecentKm;
        this.history = b.history;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private RaceDistance raceDistance;
        private LocalDate raceDate;
        private LocalDate programStart;
        private LocalDate planDate;
        private Set<DayOfWeek> availableDays = EnumSet.noneOf(DayOfWeek.class);
        private Vdot vdot;
        private double usualWeeklyKm;
        private double longestRecentKm;
        private TrainingHistory history;

        public Builder raceDistance(RaceDistance v) {
            raceDistance = v;
            return this;
        }

        public Builder raceDate(LocalDate v) {
            raceDate = v;
            return this;
        }

        /** 목표를 설정해 훈련을 시작한 날. 단계(기초기·강화기) 비율 계산의 기준이다. */
        public Builder programStart(LocalDate v) {
            programStart = v;
            return this;
        }

        /** 계획을 만드는 날. 이날부터 그 주 일요일까지 배치한다. */
        public Builder planDate(LocalDate v) {
            planDate = v;
            return this;
        }

        public Builder availableDays(Set<DayOfWeek> v) {
            availableDays = v;
            return this;
        }

        public Builder vdot(Vdot v) {
            vdot = v;
            return this;
        }

        public Builder usualWeeklyKm(double v) {
            usualWeeklyKm = v;
            return this;
        }

        /** 최근 30일 동안 가장 길게 뛴 거리(km). 급증 방지 규칙에 쓴다. */
        public Builder longestRecentKm(double v) {
            longestRecentKm = v;
            return this;
        }

        /** 지난 계획과 피드백 요약. 첫 계획이면 지정하지 않는다. */
        public Builder history(TrainingHistory v) {
            history = v;
            return this;
        }

        public PlanRequest build() {
            return new PlanRequest(this);
        }
    }
}
