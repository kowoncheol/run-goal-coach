package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/**
 * Jack Daniels와 Jimmy Gilbert의 VDOT 실력 지수 (docs/training-rules.md 2장).
 */
public final class Vdot {

    private final double value;

    private Vdot(double value) {
        this.value = value;
    }

    public static Vdot of(double value) {
        return new Vdot(value);
    }

    /** 거리(m)를 시간(초)에 달린 기록으로 VDOT를 계산한다. */
    public static Vdot fromRace(double meters, double seconds) {
        return new Vdot(compute(meters, seconds / 60.0));
    }

    public double value() {
        return value;
    }

    /** 이 VDOT로 주어진 거리(m)를 달릴 때의 예상 기록(초). */
    public double predictSeconds(double meters) {
        double lo = 1.0;
        double hi = 600.0;
        for (int i = 0; i < 100; i++) {
            double mid = (lo + hi) / 2;
            if (compute(meters, mid) > value) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) / 2 * 60.0;
    }

    /** VDOT 대비 강도 비율(예: 0.88)에 해당하는 페이스(초/km). */
    public double paceSecPerKm(double fraction) {
        double c = 4.60 + fraction * value;
        double a = 0.000104;
        double b = 0.182258;
        double metersPerMin = (-b + Math.sqrt(b * b + 4 * a * c)) / (2 * a);
        return 1000.0 / metersPerMin * 60.0;
    }

    private static double compute(double meters, double minutes) {
        double v = meters / minutes;
        return oxygenCost(v) / sustainableFraction(minutes);
    }

    private static double oxygenCost(double metersPerMin) {
        return -4.60 + 0.182258 * metersPerMin + 0.000104 * metersPerMin * metersPerMin;
    }

    private static double sustainableFraction(double minutes) {
        return 0.8
                + 0.1894393 * Math.exp(-0.012778 * minutes)
                + 0.2989558 * Math.exp(-0.1932605 * minutes);
    }
}
