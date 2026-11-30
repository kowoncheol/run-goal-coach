package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;

/** 시즌 예상의 한 주. */
public final class WeekProjection {

    private final LocalDate weekStart;
    private final Phase phase;
    private final double totalKm;

    WeekProjection(LocalDate weekStart, Phase phase, double totalKm) {
        this.weekStart = weekStart;
        this.phase = phase;
        this.totalKm = totalKm;
    }

    public LocalDate weekStart() {
        return weekStart;
    }

    public Phase phase() {
        return phase;
    }

    public double totalKm() {
        return totalKm;
    }
}
