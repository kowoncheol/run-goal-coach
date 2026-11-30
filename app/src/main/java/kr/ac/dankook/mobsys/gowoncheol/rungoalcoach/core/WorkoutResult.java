package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;

/**
 * 하루 훈련 결과. 결과가 없는 날은 "미입력"으로 보며 실패로 판단하지 않는다.
 */
public final class WorkoutResult {

    private final LocalDate date;
    private final boolean completed;
    private final double distanceKm;
    private final double durationSec;
    private final Difficulty difficulty;
    private final MissReason missReason;

    private WorkoutResult(LocalDate date, boolean completed, double distanceKm, double durationSec,
                          Difficulty difficulty, MissReason missReason) {
        this.date = date;
        this.completed = completed;
        this.distanceKm = distanceKm;
        this.durationSec = durationSec;
        this.difficulty = difficulty;
        this.missReason = missReason;
    }

    /** 완료한 훈련. 체감 난이도를 기록하지 않았으면 difficulty는 null. */
    public static WorkoutResult completed(LocalDate date, double distanceKm, double durationSec,
                                          Difficulty difficulty) {
        return new WorkoutResult(date, true, distanceKm, durationSec, difficulty, null);
    }

    public static WorkoutResult missed(LocalDate date, MissReason reason) {
        return new WorkoutResult(date, false, 0, 0, null, reason);
    }

    public LocalDate date() {
        return date;
    }

    public boolean isCompleted() {
        return completed;
    }

    public double distanceKm() {
        return distanceKm;
    }

    public double durationSec() {
        return durationSec;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public MissReason missReason() {
        return missReason;
    }
}
