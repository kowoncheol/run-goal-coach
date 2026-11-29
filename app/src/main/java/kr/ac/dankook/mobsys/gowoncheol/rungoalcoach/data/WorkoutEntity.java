package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** 하루 훈련 처방. 계획 한 주에 7개(월~일)가 있다. */
@Entity(tableName = "planned_workout", indices = {@Index("weekStartEpochDay")})
public class WorkoutEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long weekStartEpochDay;
    public long dateEpochDay;
    /** WorkoutType 이름. */
    public String type;
    public double distanceKm;
    public int durationMin;
    public double paceFastSecPerKm;
    public double paceSlowSecPerKm;
    public int warmupMin;
    public double tempoKm;
    public double cruiseRepKm;
    public int intervalStage;
    public int intervalRepMeters;
    public int intervalReps;
    public int recoveryMeters;
    public double recoverySec;
}
