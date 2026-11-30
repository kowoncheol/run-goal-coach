package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 코칭 대상 대회 거리. */
public enum RaceDistance {
    TEN_K(10000.0),
    HALF(21097.5);

    private final double meters;

    RaceDistance(double meters) {
        this.meters = meters;
    }

    public double meters() {
        return meters;
    }
}
