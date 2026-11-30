package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 미완료 이유 분류 (docs/training-rules.md 9장). */
public enum MissReason {
    /** 시간 부족 / 일정. 강도 유지, 가능 요일 다시 확인. */
    SCHEDULE,
    /** 너무 힘듦 / 피로. */
    BURDEN,
    /** 통증 / 부상 의심. */
    PAIN,
    /** 날씨 / 기타. 판정에 반영하지 않는다. */
    EXTERNAL
}
