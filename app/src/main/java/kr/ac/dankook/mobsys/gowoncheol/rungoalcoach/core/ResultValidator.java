package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.util.ArrayList;
import java.util.List;

/** 완료한 훈련 결과 검사 (docs/training-rules.md 11장). */
public final class ResultValidator {

    private ResultValidator() {
    }

    public static List<ResultIssue> validate(double distanceKm, double durationSec) {
        List<ResultIssue> issues = new ArrayList<>();
        boolean distanceOk = distanceKm >= 0.1 && distanceKm <= 50;
        boolean timeOk = durationSec >= 60 && durationSec <= 6 * 3600;
        if (!distanceOk) {
            issues.add(ResultIssue.DISTANCE_OUT_OF_RANGE);
        }
        if (!timeOk) {
            issues.add(ResultIssue.TIME_OUT_OF_RANGE);
        }
        if (distanceOk && timeOk) {
            double pace = durationSec / distanceKm;
            if (pace < 3 * 60 || pace > 12 * 60) {
                issues.add(ResultIssue.PACE_OUT_OF_RANGE);
            }
        }
        return issues;
    }
}
