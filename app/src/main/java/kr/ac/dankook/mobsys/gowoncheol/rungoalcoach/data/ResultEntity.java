package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 하루 훈련 결과. 날짜별로 하나만 저장한다. 결과가 없으면 미입력이다. */
@Entity(tableName = "workout_result")
public class ResultEntity {

    @PrimaryKey
    public long dateEpochDay;

    public boolean completed;
    public double distanceKm;
    public double durationSec;
    /** Difficulty 이름. 기록하지 않았으면 null. */
    public String difficulty;
    /** MissReason 이름. 완료했으면 null. */
    public String missReason;
}
