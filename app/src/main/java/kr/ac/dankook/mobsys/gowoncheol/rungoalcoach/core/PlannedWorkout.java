package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;

/** 하루 훈련 처방. 거리는 준비운동·정리운동을 포함한 총 거리다. */
public final class PlannedWorkout {

    private final LocalDate date;
    private final WorkoutType type;
    private final double distanceKm;
    private final int durationMin;
    private final double paceFastSecPerKm;
    private final double paceSlowSecPerKm;
    private final int warmupMin;
    private final double tempoKm;
    private final double cruiseRepKm;
    private final int intervalStage;
    private final int intervalRepMeters;
    private final int intervalReps;
    private final int recoveryMeters;
    private final double recoverySec;

    private PlannedWorkout(Builder b) {
        date = b.date;
        type = b.type;
        distanceKm = b.distanceKm;
        durationMin = b.durationMin;
        paceFastSecPerKm = b.paceFast;
        paceSlowSecPerKm = b.paceSlow;
        warmupMin = b.warmupMin;
        tempoKm = b.tempoKm;
        cruiseRepKm = b.cruiseRepKm;
        intervalStage = b.intervalStage;
        intervalRepMeters = b.intervalRepMeters;
        intervalReps = b.intervalReps;
        recoveryMeters = b.recoveryMeters;
        recoverySec = b.recoverySec;
    }

    /** DB에 저장한 값으로 다시 만든다. */
    public static PlannedWorkout restore(LocalDate date, WorkoutType type, double distanceKm,
                                         int durationMin, double paceFast, double paceSlow,
                                         int warmupMin, double tempoKm, double cruiseRepKm,
                                         int intervalStage, int intervalRepMeters, int intervalReps,
                                         int recoveryMeters, double recoverySec) {
        return on(date, type)
                .distanceKm(distanceKm)
                .durationMin(durationMin)
                .pace(paceFast, paceSlow)
                .warmupMin(warmupMin)
                .tempo(tempoKm, cruiseRepKm)
                .interval(intervalStage, intervalRepMeters, intervalReps, recoveryMeters, recoverySec)
                .build();
    }

    static Builder on(LocalDate date, WorkoutType type) {
        Builder b = new Builder();
        b.date = date;
        b.type = type;
        return b;
    }

    public LocalDate date() {
        return date;
    }

    public WorkoutType type() {
        return type;
    }

    public double distanceKm() {
        return distanceKm;
    }

    /** 가벼운 달리기의 처방 시간(분). 다른 유형은 0. */
    public int durationMin() {
        return durationMin;
    }

    /** 본 훈련 구간 페이스 범위(초/km). 단일 페이스면 두 값이 같다. */
    public double paceFastSecPerKm() {
        return paceFastSecPerKm;
    }

    public double paceSlowSecPerKm() {
        return paceSlowSecPerKm;
    }

    /** 질 훈련 앞뒤 준비운동·정리운동 시간(분, 각각). */
    public int warmupMin() {
        return warmupMin;
    }

    /** 지속주 본 구간 거리(km). */
    public double tempoKm() {
        return tempoKm;
    }

    /** 크루즈 인터벌로 나눌 때 한 구간 거리(km). 연속주면 0. */
    public double cruiseRepKm() {
        return cruiseRepKm;
    }

    public int intervalStage() {
        return intervalStage;
    }

    public int intervalRepMeters() {
        return intervalRepMeters;
    }

    public int intervalReps() {
        return intervalReps;
    }

    public int recoveryMeters() {
        return recoveryMeters;
    }

    /** 회복 조깅 예상 시간(초, E 가운데 페이스 기준). */
    public double recoverySec() {
        return recoverySec;
    }

    static final class Builder {
        private LocalDate date;
        private WorkoutType type;
        private double distanceKm;
        private int durationMin;
        private double paceFast;
        private double paceSlow;
        private int warmupMin;
        private double tempoKm;
        private double cruiseRepKm;
        private int intervalStage;
        private int intervalRepMeters;
        private int intervalReps;
        private int recoveryMeters;
        private double recoverySec;

        Builder distanceKm(double v) {
            distanceKm = Math.round(v * 10) / 10.0;
            return this;
        }

        Builder durationMin(int v) {
            durationMin = v;
            return this;
        }

        Builder pace(double fast, double slow) {
            paceFast = fast;
            paceSlow = slow;
            return this;
        }

        Builder warmupMin(int v) {
            warmupMin = v;
            return this;
        }

        Builder tempo(double km, double cruiseRep) {
            tempoKm = Math.round(km * 10) / 10.0;
            cruiseRepKm = cruiseRep;
            return this;
        }

        Builder interval(int stage, int repMeters, int reps, int recMeters, double recSec) {
            intervalStage = stage;
            intervalRepMeters = repMeters;
            intervalReps = reps;
            recoveryMeters = recMeters;
            recoverySec = recSec;
            return this;
        }

        PlannedWorkout build() {
            return new PlannedWorkout(this);
        }
    }
}
