package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Embedded;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 한 주 계획의 머리 정보. 하루별 처방은 WorkoutEntity에 있다. */
@Entity(tableName = "weekly_plan")
public class PlanEntity {

    @PrimaryKey
    public long weekStartEpochDay;

    /** Phase 이름. */
    public String phase;
    public double baseVolumeKm;
    public boolean partialWeek;

    /** 이 계획을 만들 때 쓴 지난 기록 요약. 첫 주면 null. */
    @Embedded(prefix = "in_")
    public HistoryColumns inputHistory;
}
