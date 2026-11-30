package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 훈련 유형 (docs/training-rules.md 3장). */
public enum WorkoutType {
    EASY,
    /** 질 훈련·긴 거리 다음 날의 짧고 느린 가벼운 달리기. */
    RECOVERY,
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
