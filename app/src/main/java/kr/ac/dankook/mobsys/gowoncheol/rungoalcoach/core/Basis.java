package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 판정 근거. 화면에서 판정 문장을 고를 때 쓴다 (docs/training-rules.md 10장). */
public enum Basis {
    /** 판정표 1번: 통증. */
    PAIN,
    /** 판정표 2번: 매우 어려움 + 부담 미완료 2회 이상. */
    STRAIN,
    /** 판정표 3번: 힘들었던 신호 1회, 또는 완료율 80% 이상에 어려움 있음. */
    HARD_SIGNAL,
    /** 판정표 4번: 완료율 80% 이상, 모두 적당 이하. */
    ALL_COMFORTABLE,
    /** 판정표 5번: 완료율 80% 미만. */
    LOW_COMPLETION,
    /** 계획의 절반 이상이 미입력이라 판정 보류. */
    INSUFFICIENT_RECORDS,
    /** 4번 조건이지만 완료한 훈련 중 난이도 미기록이 있어 증가하지 않음. */
    DIFFICULTY_MISSING,
    /** 테이퍼 주라 판정표를 쓰지 않음. */
    TAPER,
    /** 주 중간에 시작한 첫 주라 증가하지 않음. */
    PARTIAL_WEEK
}
