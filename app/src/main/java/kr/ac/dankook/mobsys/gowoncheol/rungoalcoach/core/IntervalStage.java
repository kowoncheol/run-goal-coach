package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 인터벌 단계 (docs/training-rules.md 7.2절). */
enum IntervalStage {
    ONE(1, 400, 3, 8, 200, true),
    TWO(2, 800, 3, 6, 400, false),
    THREE(3, 1000, 3, 5, 400, false);

    final int number;
    final int repMeters;
    final int minReps;
    final int maxReps;
    final int recoveryMeters;
    /** true면 5km 예상 페이스, false면 I 페이스. */
    final boolean fiveKPace;

    IntervalStage(int number, int repMeters, int minReps, int maxReps,
                  int recoveryMeters, boolean fiveKPace) {
        this.number = number;
        this.repMeters = repMeters;
        this.minReps = minReps;
        this.maxReps = maxReps;
        this.recoveryMeters = recoveryMeters;
        this.fiveKPace = fiveKPace;
    }

    static IntervalStage of(int number) {
        for (IntervalStage s : values()) {
            if (s.number == number) {
                return s;
            }
        }
        return ONE;
    }

    IntervalStage next() {
        return this == ONE ? TWO : THREE;
    }

    IntervalStage previous() {
        return this == THREE ? TWO : ONE;
    }

    double paceSecPerKm(TrainingPaces paces) {
        return fiveKPace ? paces.fiveKSecPerKm() : paces.intervalSecPerKm();
    }

    /** 반복 1회가 5분 이내인지 (7.3절). */
    boolean fitsRepTimeLimit(TrainingPaces paces) {
        return paceSecPerKm(paces) * repMeters / 1000.0 <= Rules.MAX_INTERVAL_REP_SEC;
    }
}
