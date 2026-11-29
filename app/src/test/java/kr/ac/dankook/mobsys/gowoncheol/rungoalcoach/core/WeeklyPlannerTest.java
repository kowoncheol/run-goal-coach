package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.EnumSet;

import org.junit.Test;

/**
 * 기본 사용자: 10km 60분(VDOT 약 32.3), 평소 주간 15km, 최근 30일 최장 6km,
 * 화·목·일 가능, 2026-11-30(월) 시작, 2027-03-21(일) 대회.
 * 대회 주까지 15주 → 테이퍼 2주를 뺀 13주 중 앞 5주가 기초기.
 */
public class WeeklyPlannerTest {

    static final LocalDate START = LocalDate.of(2026, 11, 30);
    static final LocalDate RACE = LocalDate.of(2027, 3, 21);

    static PlanRequest.Builder baseRequest() {
        return PlanRequest.builder()
                .raceDistance(RaceDistance.TEN_K)
                .raceDate(RACE)
                .programStart(START)
                .planDate(START)
                .availableDays(EnumSet.of(TUESDAY, THURSDAY, SUNDAY))
                .vdot(Vdot.fromRace(10000, 60 * 60))
                .usualWeeklyKm(15)
                .longestRecentKm(6);
    }

    static WorkoutType typeOn(WeeklyPlan plan, LocalDate date) {
        return plan.workoutOn(date).type();
    }

    @Test
    public void firstBaseWeekPlacesEasyTempoLongOnAvailableDays() {
        WeeklyPlan plan = WeeklyPlanner.plan(baseRequest().build());

        assertEquals(Phase.BASE, plan.phase());
        assertEquals(7, plan.workouts().size());
        assertEquals(WorkoutType.REST, typeOn(plan, START));
        assertEquals(WorkoutType.EASY, typeOn(plan, START.plusDays(1)));
        assertEquals(WorkoutType.TEMPO, typeOn(plan, START.plusDays(3)));
        assertEquals(WorkoutType.LONG, typeOn(plan, START.plusDays(6)));
        assertEquals(15.0, plan.totalKm(), 0.5);
    }

    @Test
    public void noWorkoutExceedsLongestRecentRunByMoreThanTenPercent() {
        WeeklyPlan plan = WeeklyPlanner.plan(baseRequest().longestRecentKm(3).build());

        for (PlannedWorkout w : plan.workouts()) {
            assertTrue(w.date() + " " + w.type() + " " + w.distanceKm(), w.distanceKm() <= 3.3 + 1e-9);
        }
    }

    @Test
    public void tempoThatNoLongerFitsUnderSpikeLimitBecomesEasyRun() {
        WeeklyPlan plan = WeeklyPlanner.plan(baseRequest().longestRecentKm(3).build());

        assertEquals(WorkoutType.EASY, typeOn(plan, START.plusDays(3)));
    }
}
