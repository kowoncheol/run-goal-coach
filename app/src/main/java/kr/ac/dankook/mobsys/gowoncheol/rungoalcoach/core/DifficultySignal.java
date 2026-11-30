package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 한 주의 체감 난이도 경향. 2주 연속이면 페이스를 조정한다 (10.5절). */
public enum DifficultySignal {
    /** 완료한 훈련이 모두 쉬움 이하. */
    ALL_EASY,
    /** 완료한 훈련의 절반 넘게 어려움 이상. */
    MOSTLY_HARD,
    NEUTRAL
}
