package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/** 월요일부터 일요일까지 7일의 계획. */
public final class WeeklyPlan {

    private final LocalDate weekStart;
    private final Phase phase;
    private final double baseVolumeKm;
    private final List<PlannedWorkout> workouts;
    private final boolean partialWeek;

    WeeklyPlan(LocalDate weekStart, Phase phase, double baseVolumeKm, List<PlannedWorkout> workouts,
               boolean partialWeek) {
        this.partialWeek = partialWeek;
        this.weekStart = weekStart;
        this.phase = phase;
        this.baseVolumeKm = baseVolumeKm;
        this.workouts = Collections.unmodifiableList(workouts);
    }

    /** DB에 저장한 값으로 다시 만든다. workouts는 월요일부터 일요일까지 7개. */
    public static WeeklyPlan restore(LocalDate weekStart, Phase phase, double baseVolumeKm,
                                     List<PlannedWorkout> workouts, boolean partialWeek) {
        return new WeeklyPlan(weekStart, phase, baseVolumeKm, workouts, partialWeek);
    }

    public LocalDate weekStart() {
        return weekStart;
    }

    public Phase phase() {
        return phase;
    }

    /**
     * 테이퍼·주 중간 시작 보정 전의 훈련량 기준(km).
     * 다음 주 계획의 TrainingHistory에 그대로 넘긴다.
     */
    public double baseVolumeKm() {
        return baseVolumeKm;
    }

    /** 주 중간에 시작해서 남은 날만 계획한 주인지 (6.3절). */
    public boolean isPartialWeek() {
        return partialWeek;
    }

    /** 월요일부터 일요일까지 순서대로 7개. 훈련이 없는 날은 REST. */
    public List<PlannedWorkout> workouts() {
        return workouts;
    }

    public PlannedWorkout workoutOn(LocalDate date) {
        for (PlannedWorkout w : workouts) {
            if (w.date().equals(date)) {
                return w;
            }
        }
        throw new IllegalArgumentException("이 주에 없는 날짜: " + date);
    }

    /** 대회를 뺀 훈련 거리 합계(km). */
    public double totalKm() {
        double sum = 0;
        for (PlannedWorkout w : workouts) {
            if (w.type() != WorkoutType.RACE) {
                sum += w.distanceKm();
            }
        }
        return sum;
    }
}
