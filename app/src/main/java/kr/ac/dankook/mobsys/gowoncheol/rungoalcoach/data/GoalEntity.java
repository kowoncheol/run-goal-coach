package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import android.content.Intent;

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

    // ---- 화면 사이에 Intent로 넘기기 ----

    private static final String X = "goal.";

    public void putInto(Intent intent) {
        intent.putExtra(X + "raceDistance", raceDistance);
        intent.putExtra(X + "raceDate", raceDateEpochDay);
        intent.putExtra(X + "goalSeconds", goalSeconds);
        intent.putExtra(X + "pbMeters", pbMeters);
        intent.putExtra(X + "pbSeconds", pbSeconds);
        intent.putExtra(X + "pbDate", pbDateEpochDay);
        intent.putExtra(X + "weeklyKm", usualWeeklyKm);
        intent.putExtra(X + "longestKm", longestRecentKm);
        intent.putExtra(X + "days", availableDaysMask);
        intent.putExtra(X + "programStart", programStartEpochDay);
    }

    public static GoalEntity from(Intent intent) {
        GoalEntity g = new GoalEntity();
        g.raceDistance = intent.getStringExtra(X + "raceDistance");
        g.raceDateEpochDay = intent.getLongExtra(X + "raceDate", 0);
        g.goalSeconds = intent.getDoubleExtra(X + "goalSeconds", 0);
        g.pbMeters = intent.getDoubleExtra(X + "pbMeters", 0);
        g.pbSeconds = intent.getDoubleExtra(X + "pbSeconds", 0);
        g.pbDateEpochDay = intent.getLongExtra(X + "pbDate", 0);
        g.usualWeeklyKm = intent.getDoubleExtra(X + "weeklyKm", 0);
        g.longestRecentKm = intent.getDoubleExtra(X + "longestKm", 0);
        g.availableDaysMask = intent.getIntExtra(X + "days", 0);
        g.programStartEpochDay = intent.getLongExtra(X + "programStart", 0);
        return g;
    }
}
