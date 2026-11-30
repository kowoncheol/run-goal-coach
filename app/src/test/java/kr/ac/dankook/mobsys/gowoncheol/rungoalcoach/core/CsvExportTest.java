package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class CsvExportTest {

    @Test
    public void writesHeaderAndOneLinePerTrainingDay() {
        WeeklyPlan plan = FeedbackJudgeTest.PLAN;
        Map<java.time.LocalDate, WorkoutResult> results = new HashMap<>();
        results.put(FeedbackJudgeTest.TUE, WorkoutResult.completed(FeedbackJudgeTest.TUE, 5.0, 35 * 60 + 5,
                Difficulty.MODERATE));
        results.put(FeedbackJudgeTest.SUN, WorkoutResult.missed(FeedbackJudgeTest.SUN, MissReason.SCHEDULE));

        String csv = CsvExport.build(Arrays.asList(plan), results);
        String[] lines = csv.split("\n");

        assertEquals("date,type,planned_km,status,actual_km,actual_time,difficulty,miss_reason", lines[0]);
        assertEquals(4, lines.length);
        assertEquals("2026-12-01,EASY," + plan.workoutOn(FeedbackJudgeTest.TUE).distanceKm()
                + ",COMPLETED,5.0,35:05,MODERATE,", lines[1]);
        assertEquals("2026-12-03,TEMPO," + plan.workoutOn(FeedbackJudgeTest.THU).distanceKm()
                + ",UNRECORDED,,,,", lines[2]);
        assertEquals("2026-12-06,LONG," + plan.workoutOn(FeedbackJudgeTest.SUN).distanceKm()
                + ",MISSED,,,,SCHEDULE", lines[3]);
    }
}
