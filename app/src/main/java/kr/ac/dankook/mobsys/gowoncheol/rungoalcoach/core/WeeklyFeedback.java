package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 한 주의 피드백 결과. 문장은 화면에서 strings.xml로 조합한다. */
public final class WeeklyFeedback {

    final int plannedCount;
    final int completedCount;
    final int missedCount;
    final int unrecordedCount;
    final double completionRate;
    final double plannedKm;
    final double actualKm;
    final Adjustment adjustment;
    final Basis basis;
    final Set<FeedbackNote> notes;
    final DifficultySignal signal;
    final double paceOffsetChangeSec;
    final List<WorkoutResult> notable;
    final Map<LocalDate, WorkoutResult> resultsByDate;

    WeeklyFeedback(int plannedCount, int completedCount, int missedCount, int unrecordedCount,
                   double completionRate, double plannedKm, double actualKm,
                   Adjustment adjustment, Basis basis, Set<FeedbackNote> notes,
                   DifficultySignal signal, double paceOffsetChangeSec, List<WorkoutResult> notable,
                   Map<LocalDate, WorkoutResult> resultsByDate) {
        this.plannedCount = plannedCount;
        this.completedCount = completedCount;
        this.missedCount = missedCount;
        this.unrecordedCount = unrecordedCount;
        this.completionRate = completionRate;
        this.plannedKm = plannedKm;
        this.actualKm = actualKm;
        this.adjustment = adjustment;
        this.basis = basis;
        this.notes = Collections.unmodifiableSet(notes);
        this.signal = signal;
        this.paceOffsetChangeSec = paceOffsetChangeSec;
        this.notable = Collections.unmodifiableList(notable);
        this.resultsByDate = Collections.unmodifiableMap(resultsByDate);
    }

    /** 대회를 뺀 계획 훈련 수. */
    public int plannedCount() {
        return plannedCount;
    }

    public int completedCount() {
        return completedCount;
    }

    /** 외부 요인을 포함한 미완료 수. */
    public int missedCount() {
        return missedCount;
    }

    public int unrecordedCount() {
        return unrecordedCount;
    }

    /** 완료 / (완료 + 외부 요인을 뺀 미완료). 분모가 0이면 NaN. */
    public double completionRate() {
        return completionRate;
    }

    public double plannedKm() {
        return plannedKm;
    }

    public double actualKm() {
        return actualKm;
    }

    public Adjustment adjustment() {
        return adjustment;
    }

    public Basis basis() {
        return basis;
    }

    public Set<FeedbackNote> notes() {
        return notes;
    }

    public DifficultySignal signal() {
        return signal;
    }

    /** 이번 주 판정으로 바뀌는 페이스 보정(초/km). 음수면 빨라진다. */
    public double paceOffsetChangeSec() {
        return paceOffsetChangeSec;
    }

    /** 훈련별 메모에 쓸 결과: 어려움 이상이었거나 미완료한 훈련. */
    public List<WorkoutResult> notable() {
        return notable;
    }

    /** 그날 입력된 결과. 미입력이면 null. */
    public WorkoutResult resultOn(LocalDate date) {
        return resultsByDate.get(date);
    }
}
