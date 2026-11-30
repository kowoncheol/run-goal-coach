package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

/** 시즌 개요 그래프용 예상 (매주 계획대로 진행한다고 가정). */
public class SeasonProjectionTest {

    private final List<WeekProjection> season =
            SeasonProjection.project(WeeklyPlannerTest.baseRequest().build());

    @Test
    public void coversEveryWeekFromStartToRaceWeek() {
        // 2026-11-30 주부터 2027-03-15 주(대회 주)까지 16주
        assertEquals(16, season.size());
        assertEquals(WeeklyPlannerTest.START, season.get(0).weekStart());
        assertEquals(Phase.RACE_WEEK, season.get(15).phase());
        assertEquals(Phase.TAPER, season.get(14).phase());
        assertEquals(Phase.BASE, season.get(0).phase());
        assertEquals(Phase.BUILD, season.get(5).phase());
    }

    @Test
    public void firstWeekMatchesTheRealFirstPlan() {
        WeeklyPlan first = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest().build());
        assertEquals(first.totalKm(), season.get(0).totalKm(), 1e-9);
    }

    @Test
    public void volumeGrowsThenTapers() {
        double peak = 0;
        for (WeekProjection w : season) {
            if (w.phase() == Phase.BUILD) {
                peak = Math.max(peak, w.totalKm());
            }
        }
        assertTrue(peak > season.get(0).totalKm());
        assertTrue(season.get(14).totalKm() < peak);
        assertTrue(season.get(15).totalKm() < season.get(14).totalKm());
    }
}
