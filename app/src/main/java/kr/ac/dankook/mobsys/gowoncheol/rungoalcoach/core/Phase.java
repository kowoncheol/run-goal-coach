package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 훈련 단계 (docs/training-rules.md 4.1절). */
public enum Phase {
    BASE,
    BUILD,
    /** 테이퍼 1주차 (대회 전주). */
    TAPER,
    /** 테이퍼 2주차 (대회 주). */
    RACE_WEEK
}
