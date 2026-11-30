package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Adjustment;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TrainingHistory;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/**
 * TrainingHistory를 저장하는 열. 다른 엔티티에 @Embedded로 넣는다.
 * 모든 값이 null이면 Room이 이 객체를 null로 읽는다.
 */
public class HistoryColumns {

    public Long lastWeekStartEpochDay;
    public Double lastBaseVolumeKm;
    public String lastAdjustment;
    public String lastQualityType;
    public Integer intervalStage;
    public Integer intervalReps;
    public String lastIntervalDifficulty;
    public Double paceOffsetSec;

    static HistoryColumns from(TrainingHistory h) {
        if (h == null) {
            return null;
        }
        HistoryColumns c = new HistoryColumns();
        c.lastWeekStartEpochDay = h.lastWeekStart().toEpochDay();
        c.lastBaseVolumeKm = h.lastBaseVolumeKm();
        c.lastAdjustment = h.lastAdjustment().name();
        c.lastQualityType = h.lastQualityType() != null ? h.lastQualityType().name() : null;
        c.intervalStage = h.intervalStage();
        c.intervalReps = h.intervalReps();
        c.lastIntervalDifficulty = h.lastIntervalDifficulty() != null
                ? h.lastIntervalDifficulty().name() : null;
        c.paceOffsetSec = h.paceOffsetSec();
        return c;
    }

    TrainingHistory toHistory() {
        TrainingHistory.Builder b = TrainingHistory.builder()
                .lastWeekStart(LocalDate.ofEpochDay(lastWeekStartEpochDay))
                .lastBaseVolumeKm(lastBaseVolumeKm)
                .lastAdjustment(Adjustment.valueOf(lastAdjustment))
                .lastInterval(
                        intervalStage != null ? intervalStage : 0,
                        intervalReps != null ? intervalReps : 0,
                        lastIntervalDifficulty != null ? Difficulty.valueOf(lastIntervalDifficulty) : null)
                .paceOffsetSec(paceOffsetSec != null ? paceOffsetSec : 0);
        if (lastQualityType != null) {
            b.lastQualityType(WorkoutType.valueOf(lastQualityType));
        }
        return b.build();
    }
}
