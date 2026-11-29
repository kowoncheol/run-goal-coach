package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 목표 입력 검사 결과. WARN_으로 시작하는 항목은 저장을 막지 않는 경고다. */
public enum GoalIssue {
    RACE_TOO_SOON,
    RACE_TOO_FAR,
    GOAL_OUT_OF_RANGE,
    GOAL_NOT_FASTER,
    PB_OUT_OF_RANGE,
    PB_DATE_IN_FUTURE,
    WEEKLY_OUT_OF_RANGE,
    LONGEST_OUT_OF_RANGE,
    LONGEST_OVER_WEEKLY,
    TOO_FEW_DAYS,
    WARN_PB_OLD,
    WARN_HALF_TWO_DAYS,
    WARN_HALF_LOW_MILEAGE;

    public boolean isWarning() {
        return name().startsWith("WARN_");
    }
}
