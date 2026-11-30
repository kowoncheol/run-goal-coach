package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 주간 피드백 판정 결과 (docs/training-rules.md 10.2절). */
public enum Adjustment {
    /** 거리 최대 +10%. */
    INCREASE,
    /** 거리와 강도 그대로. 판정 보류(기록 부족)도 여기에 해당한다. */
    MAINTAIN,
    /** 거리 −10%, 강도 유지. */
    DECREASE,
    /** 거리 −20%, 질 훈련을 가벼운 달리기로 바꿈 (통증). */
    RECOVER
}
