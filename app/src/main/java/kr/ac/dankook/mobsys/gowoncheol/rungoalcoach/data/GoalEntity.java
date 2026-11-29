package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 대회 목표와 시작 시점의 상태. 한 줄(id = 1)만 저장한다. */
@Entity(tableName = "goal")
public class GoalEntity {

    @PrimaryKey
    public int id = 1;

    /** RaceDistance 이름 (TEN_K, HALF). */
    public String raceDistance;
    public long raceDateEpochDay;
    public double goalSeconds;
    public double pbMeters;
    public double pbSeconds;
    public long pbDateEpochDay;
    public double usualWeeklyKm;
    public double longestRecentKm;
    /** 가능 요일. 월요일이 1, 일요일이 1 << 6. */
    public int availableDaysMask;
    /** 이 목표로 훈련을 시작한 날. 단계 비율 계산의 기준. */
    public long programStartEpochDay;
}
