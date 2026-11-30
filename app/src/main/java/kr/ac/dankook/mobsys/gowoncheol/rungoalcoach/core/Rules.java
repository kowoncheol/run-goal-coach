package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/**
 * docs/training-rules.md 12장의 조정 가능한 상수.
 * [가정]으로 표시된 값은 근거가 약하므로 이곳에서만 바꾼다.
 */
final class Rules {

    private Rules() {
    }

    // 3장 페이스 강도 (VDOT 대비) [코칭]
    static final double EASY_SLOW_FRACTION = 0.65;
    static final double EASY_FAST_FRACTION = 0.74;
    static final double THRESHOLD_FRACTION = 0.88;
    static final double INTERVAL_FRACTION = 0.975;

    // 화면에 보여줄 페이스 폭(초) [가정]
    // 가벼운 달리기: E 구간 가운데 ±10초, 회복 달리기: E 구간 가장 느린 쪽 15초
    static final double EASY_WINDOW_SEC = 20;
    static final double RECOVERY_WINDOW_SEC = 15;

    // 8장 목표 현실성 판정 (4주당 VDOT 상승률) [가정]
    static final double GOAL_REALISTIC_RATE = 0.02;
    static final double GOAL_CHALLENGING_RATE = 0.04;
    static final double BEGINNER_WEEKLY_KM = 20;
    static final double BEGINNER_RELAXATION = 1.5;

    // 2.3절 5km PB로 하프를 예측할 때 추천 목표 보정 [가정]
    static final double HALF_PREDICTION_SLOWDOWN = 0.03;

    // 4장 기간 구성
    static final int TAPER_WEEKS = 2;
    static final int MIN_WEEKS_FOR_BASE = 4;
    static final double BASE_SHARE = 0.4; // [가정]

    // 5장 훈련량
    static final double MIN_WEEKLY_KM = 8; // 평소 주간 거리가 0일 때 첫 주 [가정]
    static final double LONG_SHARE_FREQUENT = 0.30; // 주 4일 이상 [코칭]
    static final double LONG_SHARE_INFREQUENT = 0.40; // 주 2~3일 [가정]
    static final double TEMPO_SHARE = 0.10; // [확인 필요]

    // 6장 주간 구성
    static final int MAX_TRAINING_DAYS = 5;
    static final int WARMUP_MIN = 10;

    // 5.2절 급증 방지: 최근 30일 최장 거리 대비 배율 [연구]
    static final double SPIKE_FACTOR = 1.1;
    static final double MIN_EASY_MIN = 20;
    static final double MIN_TEMPO_KM = 1.0; // 지속주 본 구간 최소 거리 [가정]

    // 7장 인터벌
    static final double INTERVAL_SHARE = 0.08; // [코칭]
    static final double INTERVAL_MAX_KM = 10; // [코칭]
    static final double MAX_INTERVAL_REP_SEC = 300; // [확인 필요]

    // 4.2절 테이퍼 [연구]
    static final double TAPER_FIRST_CUT = 0.40;
    static final double TAPER_RACE_WEEK_CUT = 0.60;

    // 5.1절 긴 거리 달리기 최대치 [코칭]
    static final double HALF_LONG_MAX_KM = 18;
    static final double TEN_K_LONG_MAX_MIN = 90;

    // 5.3절, 10장 주간 거리 조정 [가정]
    static final double WEEKLY_INCREASE = 0.10;
    static final double DECREASE_CUT = 0.10;
    static final double RECOVER_CUT = 0.20;
    static final double GAP_RESTART_FACTOR = 0.80;
    static final double BASE_SHORTFALL_TOLERANCE_KM = 0.5;

    // 가벼운 달리기 상한 [가정]
    static final double EASY_TO_LONG_RATIO = 0.75;
    static final double RACE_WEEK_EASY_MAX_MIN = 30;

    // 10장 피드백 판정 [가정]
    static final double COMPLETION_THRESHOLD = 0.80;
    static final int STRAIN_DECREASE_COUNT = 2;
    static final double OVERRUN_RATIO = 1.20;
    static final double PACE_ADJUST_SEC = 5;

    // 4.3절 최소 준비 기간, 6.1절 하프 경고
    static final int TEN_K_MIN_WEEKS = 4;
    static final int HALF_MIN_WEEKS = 6;
    static final double HALF_LOW_MILEAGE_KM = 15;

    // 6.2절 회복 달리기: 다른 가벼운 달리기 대비 길이 비율 [가정]
    static final double RECOVERY_SHARE = 0.7;
}
