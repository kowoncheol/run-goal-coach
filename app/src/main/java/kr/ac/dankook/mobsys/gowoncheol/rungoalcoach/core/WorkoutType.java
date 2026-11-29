package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 훈련 유형 (docs/training-rules.md 3장). */
public enum WorkoutType {
    EASY,
    LONG,
    TEMPO,
    INTERVAL,
    REST,
    RACE;

    public boolean isQuality() {
        return this == TEMPO || this == INTERVAL;
    }

    public boolean isHard() {
        return isQuality() || this == LONG;
    }
}
