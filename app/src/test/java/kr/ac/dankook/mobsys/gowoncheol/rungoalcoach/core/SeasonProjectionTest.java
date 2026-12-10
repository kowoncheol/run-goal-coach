package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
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

    // ---- 주간 거리가 더 늘지 않는 구간 ----

    private static List<WeekProjection> weeks(Phase[] phases, double... km) {
        List<WeekProjection> list = new ArrayList<>();
        LocalDate d = LocalDate.of(2026, 11, 30);
        for (int i = 0; i < km.length; i++) {
            list.add(new WeekProjection(d.plusWeeks(i), phases[i], km[i]));
        }
        return list;
    }

    private static final Phase B = Phase.BUILD;
    private static final Phase T = Phase.TAPER;
    private static final Phase R = Phase.RACE_WEEK;

    @Test
    public void flatLastThreeWeeksBeforeTaperIsAPlateau() {
        List<WeekProjection> w = weeks(new Phase[] {B, B, B, T, R}, 35.0, 35.2, 35.0, 21.0, 0.0);
        assertEquals(35.2, SeasonProjection.plateauKm(w), 1e-9);
    }

    @Test
    public void stillGrowingIsNotAPlateau() {
        List<WeekProjection> w = weeks(new Phase[] {B, B, B, B, T, R}, 35.0, 38.4, 42.0, 44.2, 26.5, 0.0);
        assertTrue(Double.isNaN(SeasonProjection.plateauKm(w)));
    }

    @Test
    public void tooFewWeeksBeforeTaperIsNotJudged() {
        List<WeekProjection> w = weeks(new Phase[] {B, B, T, R}, 35.0, 35.0, 21.0, 0.0);
        assertTrue(Double.isNaN(SeasonProjection.plateauKm(w)));
    }
}
