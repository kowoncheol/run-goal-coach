package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/**
 * VDOT에서 계산한 훈련 페이스(초/km) (docs/training-rules.md 3장).
 * offsetSec은 체감 난이도에 따른 미세 조정값으로, 양수면 모든 페이스가 느려진다.
 */
public final class TrainingPaces {

    private final double easyFast;
    private final double easySlow;
    private final double easyMid;
    private final double recoveryFast;
    private final double recoverySlow;
    private final double threshold;
    private final double interval;
    private final double fiveK;

    private TrainingPaces(Vdot vdot, double offsetSec) {
        double zoneFast = vdot.paceSecPerKm(Rules.EASY_FAST_FRACTION) + offsetSec;
        double zoneSlow = vdot.paceSecPerKm(Rules.EASY_SLOW_FRACTION) + offsetSec;
        // E 구간(65~74%) 전체는 폭이 넓어 따라 뛰기 어려우므로 가운데만 보여준다.
        this.easyMid = (zoneFast + zoneSlow) / 2;
        this.easyFast = easyMid - Rules.EASY_WINDOW_SEC / 2;
        this.easySlow = easyMid + Rules.EASY_WINDOW_SEC / 2;
        this.recoverySlow = zoneSlow;
        this.recoveryFast = zoneSlow - Rules.RECOVERY_WINDOW_SEC;
        this.threshold = vdot.paceSecPerKm(Rules.THRESHOLD_FRACTION) + offsetSec;
        this.interval = vdot.paceSecPerKm(Rules.INTERVAL_FRACTION) + offsetSec;
        this.fiveK = vdot.predictSeconds(5000) / 5.0 + offsetSec;
    }

    public static TrainingPaces of(Vdot vdot, double offsetSec) {
        return new TrainingPaces(vdot, offsetSec);
    }

    public double easyFastSecPerKm() {
        return easyFast;
    }

    public double easySlowSecPerKm() {
        return easySlow;
    }

    /** 거리와 시간을 서로 바꿀 때 쓰는 E 구간 가운데 페이스. */
    public double easyMidSecPerKm() {
        return easyMid;
    }

    /** 회복 달리기 페이스 범위: E 구간에서 가장 느린 쪽. */
    public double recoveryFastSecPerKm() {
        return recoveryFast;
    }

    public double recoverySlowSecPerKm() {
        return recoverySlow;
    }

    public double thresholdSecPerKm() {
        return threshold;
    }

    public double intervalSecPerKm() {
        return interval;
    }

    public double fiveKSecPerKm() {
        return fiveK;
    }

    /** E 가운데 페이스로 minutes분 동안 달린 거리(km). */
    public double easyKmForMinutes(double minutes) {
        return minutes * 60.0 / easyMidSecPerKm();
    }

    /** E 가운데 페이스로 km를 달리는 데 걸리는 시간(분). */
    public double easyMinutesForKm(double km) {
        return km * easyMidSecPerKm() / 60.0;
    }
}
