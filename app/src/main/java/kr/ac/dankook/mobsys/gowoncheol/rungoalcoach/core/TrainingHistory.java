package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;

/**
 * 다음 주 계획에 반영할 지난 계획과 피드백의 요약.
 * 저장된 지난 계획(WeeklyPlan)과 피드백 판정에서 만들어 넘긴다.
 */
public final class TrainingHistory {

    final LocalDate lastWeekStart;
    final double lastBaseVolumeKm;
    final Adjustment lastAdjustment;
    final WorkoutType lastQualityType;
    final int intervalStage;
    final int intervalReps;
    final Difficulty lastIntervalDifficulty;
    final double paceOffsetSec;

    private TrainingHistory(Builder b) {
        lastWeekStart = b.lastWeekStart;
        lastBaseVolumeKm = b.lastBaseVolumeKm;
        lastAdjustment = b.lastAdjustment;
        lastQualityType = b.lastQualityType;
        intervalStage = b.intervalStage;
        intervalReps = b.intervalReps;
        lastIntervalDifficulty = b.lastIntervalDifficulty;
        paceOffsetSec = b.paceOffsetSec;
    }

    /**
     * 이번 주 계획과 피드백으로 다음 주 계획에 넘길 요약을 만든다.
     *
     * @param previous 이번 주 계획을 만들 때 쓴 요약. 첫 주면 null.
     */
    public static TrainingHistory next(WeeklyPlan plan, WeeklyFeedback feedback,
                                       TrainingHistory previous) {
        Builder b = builder()
                .lastWeekStart(plan.weekStart())
                .lastBaseVolumeKm(plan.baseVolumeKm())
                .lastAdjustment(feedback.adjustment())
                .paceOffsetSec((previous != null ? previous.paceOffsetSec : 0)
                        + feedback.paceOffsetChangeSec());
        if (previous != null) {
            b.lastQualityType(previous.lastQualityType)
                    .lastInterval(previous.intervalStage, previous.intervalReps,
                            previous.lastIntervalDifficulty);
        }
        for (PlannedWorkout w : plan.workouts()) {
            if (w.type().isQuality()) {
                b.lastQualityType(w.type());
                break;
            }
        }
        for (PlannedWorkout w : plan.workouts()) {
            WorkoutResult r = feedback.resultOn(w.date());
            // 실제로 완료한 인터벌만 진행 단계에 반영한다.
            if (w.type() == WorkoutType.INTERVAL && r != null && r.isCompleted()) {
                b.lastInterval(w.intervalStage(), w.intervalReps(), r.difficulty());
            }
        }
        return b.build();
    }

    public LocalDate lastWeekStart() {
        return lastWeekStart;
    }

    public double lastBaseVolumeKm() {
        return lastBaseVolumeKm;
    }

    public Adjustment lastAdjustment() {
        return lastAdjustment;
    }

    public WorkoutType lastQualityType() {
        return lastQualityType;
    }

    public int intervalStage() {
        return intervalStage;
    }

    public int intervalReps() {
        return intervalReps;
    }

    public Difficulty lastIntervalDifficulty() {
        return lastIntervalDifficulty;
    }

    public double paceOffsetSec() {
        return paceOffsetSec;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private LocalDate lastWeekStart;
        private double lastBaseVolumeKm;
        private Adjustment lastAdjustment = Adjustment.MAINTAIN;
        private WorkoutType lastQualityType;
        private int intervalStage;
        private int intervalReps;
        private Difficulty lastIntervalDifficulty;
        private double paceOffsetSec;

        /** 가장 최근 계획 주의 월요일. */
        public Builder lastWeekStart(LocalDate v) {
            lastWeekStart = v;
            return this;
        }

        /** 가장 최근 계획의 WeeklyPlan.baseVolumeKm(). */
        public Builder lastBaseVolumeKm(double v) {
            lastBaseVolumeKm = v;
            return this;
        }

        /** 가장 최근 주의 피드백 판정. */
        public Builder lastAdjustment(Adjustment v) {
            lastAdjustment = v;
            return this;
        }

        /** 가장 최근 강화기 주에 배치된 질 훈련 유형(TEMPO 또는 INTERVAL). */
        public Builder lastQualityType(WorkoutType v) {
            lastQualityType = v;
            return this;
        }

        /** 가장 최근 인터벌의 단계·횟수와 그때 기록한 체감 난이도(미입력이면 null). */
        public Builder lastInterval(int stage, int reps, Difficulty difficulty) {
            intervalStage = stage;
            intervalReps = reps;
            lastIntervalDifficulty = difficulty;
            return this;
        }

        /** 체감 난이도에 따른 누적 페이스 보정(초/km). 양수면 느리게 (10.5절). */
        public Builder paceOffsetSec(double v) {
            paceOffsetSec = v;
            return this;
        }

        public TrainingHistory build() {
            return new TrainingHistory(this);
        }
    }
}
