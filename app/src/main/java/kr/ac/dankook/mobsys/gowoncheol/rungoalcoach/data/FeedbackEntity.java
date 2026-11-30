package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Embedded;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 한 주의 피드백 판정 결과와 다음 주 계획에 넘길 요약. */
@Entity(tableName = "weekly_feedback")
public class FeedbackEntity {

    @PrimaryKey
    public long weekStartEpochDay;

    public String adjustment;
    public String basis;
    /** FeedbackNote 이름을 쉼표로 이은 값. */
    public String notes;
    /** DifficultySignal 이름. 다음 주 판정의 페이스 조정에 쓴다. */
    public String signal;
    public double completionRate;
    public double plannedKm;
    public double actualKm;

    /** 다음 주 계획을 만들 때 넘길 요약. */
    @Embedded(prefix = "next_")
    public HistoryColumns nextHistory;
}
