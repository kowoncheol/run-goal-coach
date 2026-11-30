package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Basis;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Phase;

/** 지난 훈련 기록 목록의 한 주 요약. */
public final class WeekSummary {

    public final LocalDate weekStart;
    public final int weekNo;
    public final Phase phase;
    public final int planned;
    public final int completed;
    public final double plannedKm;
    public final double doneKm;
    /** 주간 판정 근거. 판정 전이면 null. */
    public final Basis basis;

    WeekSummary(LocalDate weekStart, int weekNo, Phase phase, int planned, int completed,
                double plannedKm, double doneKm, Basis basis) {
        this.weekStart = weekStart;
        this.weekNo = weekNo;
        this.phase = phase;
        this.planned = planned;
        this.completed = completed;
        this.plannedKm = plannedKm;
        this.doneKm = doneKm;
        this.basis = basis;
    }
}
