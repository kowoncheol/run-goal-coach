package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 목표 현실성 판정 결과. */
public final class GoalAssessment {

    private final GoalGrade grade;
    private final double recommendedSeconds;
    private final boolean halfPredictionCaution;

    GoalAssessment(GoalGrade grade, double recommendedSeconds, boolean halfPredictionCaution) {
        this.grade = grade;
        this.recommendedSeconds = recommendedSeconds;
        this.halfPredictionCaution = halfPredictionCaution;
    }

    public GoalGrade grade() {
        return grade;
    }

    /** "도전적" 상한으로 계산한 추천 목표 기록(초). */
    public double recommendedSeconds() {
        return recommendedSeconds;
    }

    /** 짧은 거리 기록으로 하프를 예측해서 실제보다 빠르게 나올 수 있음을 안내해야 하는지. */
    public boolean halfPredictionCaution() {
        return halfPredictionCaution;
    }
}
