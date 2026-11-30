package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;

import org.junit.Test;

/**
 * 질 훈련·긴 거리 다음 날은 짧은 회복 달리기, 가벼운 달리기 페이스 폭은 좁게.
 * 화~토 5일 기초기: 화 지속주, 수·목·금 가벼운 달리기, 토 긴 거리 (사용자 화면과 같은 배치).
 */
public class RecoveryRunTest {

    private static final LocalDate START = WeeklyPlannerTest.START;

    private static WeeklyPlan fiveDayBaseWeek() {
        return WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .availableDays(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY))
                .usualWeeklyKm(35).longestRecentKm(13)
                .build());
    }

    @Test
    public void dayAfterTempoIsAShorterRecoveryRun() {
        WeeklyPlan plan = fiveDayBaseWeek();
        PlannedWorkout tue = plan.workoutOn(START.plusDays(1));
        PlannedWorkout wed = plan.workoutOn(START.plusDays(2));
        PlannedWorkout thu = plan.workoutOn(START.plusDays(3));

        assertEquals(WorkoutType.TEMPO, tue.type());
        assertEquals(WorkoutType.RECOVERY, wed.type());
        assertEquals(WorkoutType.EASY, thu.type());
        assertTrue(wed.durationMin() + " vs " + thu.durationMin(), wed.durationMin() < thu.durationMin());
        assertEquals(thu.durationMin() * 0.7, wed.durationMin(), 3);
    }

    @Test
    public void weeklyVolumeIsKept() {
        WeeklyPlan plan = fiveDayBaseWeek();
        assertEquals(35.0, plan.totalKm(), 1.0);
    }

    @Test
    public void recoveryRunIsNotAHardDayAndIsAtLeastTwentyMinutes() {
        assertTrue(!WorkoutType.RECOVERY.isHard());
        WeeklyPlan small = WeeklyPlanner.plan(WeeklyPlannerTest.baseRequest()
                .availableDays(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY))
                .usualWeeklyKm(14).build());
        for (PlannedWorkout w : small.workouts()) {
            if (w.type() == WorkoutType.RECOVERY || w.type() == WorkoutType.EASY) {
                assertTrue(w.date() + " " + w.durationMin(), w.durationMin() >= 20);
            }
        }
    }

    @Test
    public void easyPaceWindowIsTwentySecondsAndRecoveryIsSlower() {
        WeeklyPlan plan = fiveDayBaseWeek();
        PlannedWorkout easy = plan.workoutOn(START.plusDays(3));
        PlannedWorkout recovery = plan.workoutOn(START.plusDays(2));

        assertEquals(20.0, easy.paceSlowSecPerKm() - easy.paceFastSecPerKm(), 0.5);
        assertEquals(15.0, recovery.paceSlowSecPerKm() - recovery.paceFastSecPerKm(), 0.5);
        assertTrue(recovery.paceFastSecPerKm() > easy.paceFastSecPerKm());
    }
}
