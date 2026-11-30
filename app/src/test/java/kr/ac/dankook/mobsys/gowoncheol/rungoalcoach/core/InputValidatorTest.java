package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.Test;

/** 입력 검사 범위 (docs/training-rules.md 11장). */
public class InputValidatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private static GoalForm.Builder valid() {
        return GoalForm.builder()
                .raceDistance(RaceDistance.TEN_K)
                .raceDate(LocalDate.of(2027, 3, 21))
                .goalSeconds(50 * 60)
                .pb(10000, 60 * 60, LocalDate.of(2026, 10, 1))
                .usualWeeklyKm(15)
                .longestRecentKm(6)
                .availableDayCount(3);
    }

    private static Set<GoalIssue> issues(GoalForm.Builder b) {
        return GoalValidator.validate(b.build(), TODAY);
    }

    @Test
    public void validFormHasNoIssues() {
        assertTrue(issues(valid()).isEmpty());
    }

    @Test
    public void tenKmNeedsFourWeeksAndHalfNeedsSix() {
        assertTrue(issues(valid().raceDate(TODAY.plusWeeks(3))).contains(GoalIssue.RACE_TOO_SOON));
        assertTrue(issues(valid().raceDistance(RaceDistance.HALF).goalSeconds(2 * 3600)
                .raceDate(TODAY.plusWeeks(5))).contains(GoalIssue.RACE_TOO_SOON));
        assertTrue(issues(valid().raceDate(TODAY.plusDays(366))).contains(GoalIssue.RACE_TOO_FAR));
    }

    @Test
    public void goalMustBeInRangeAndFasterThanCurrent() {
        assertTrue(issues(valid().goalSeconds(25 * 60)).contains(GoalIssue.GOAL_OUT_OF_RANGE));
        assertTrue(issues(valid().goalSeconds(61 * 60)).contains(GoalIssue.GOAL_NOT_FASTER));
    }

    @Test
    public void pbChecks() {
        assertTrue(issues(valid().pb(5000, 10 * 60, LocalDate.of(2026, 10, 1)))
                .contains(GoalIssue.PB_OUT_OF_RANGE));
        assertTrue(issues(valid().pb(10000, 3600, TODAY.plusDays(1)))
                .contains(GoalIssue.PB_DATE_IN_FUTURE));
        assertTrue(issues(valid().pb(10000, 3600, TODAY.minusMonths(7)))
                .contains(GoalIssue.WARN_PB_OLD));
    }

    @Test
    public void distanceAndDayChecks() {
        assertTrue(issues(valid().usualWeeklyKm(120)).contains(GoalIssue.WEEKLY_OUT_OF_RANGE));
        assertTrue(issues(valid().longestRecentKm(20)).contains(GoalIssue.LONGEST_OVER_WEEKLY));
        assertTrue(issues(valid().availableDayCount(1)).contains(GoalIssue.TOO_FEW_DAYS));
    }

    @Test
    public void halfWarnings() {
        Set<GoalIssue> half = issues(valid().raceDistance(RaceDistance.HALF).goalSeconds(2 * 3600)
                .availableDayCount(2).usualWeeklyKm(10).longestRecentKm(5));
        assertTrue(half.contains(GoalIssue.WARN_HALF_TWO_DAYS));
        assertTrue(half.contains(GoalIssue.WARN_HALF_LOW_MILEAGE));
        assertTrue(GoalIssue.WARN_HALF_TWO_DAYS.isWarning());
    }

    @Test
    public void resultChecks() {
        List<ResultIssue> ok = ResultValidator.validate(5.0, 30 * 60);
        assertTrue(ok.isEmpty());
        assertTrue(ResultValidator.validate(0.05, 60).contains(ResultIssue.DISTANCE_OUT_OF_RANGE));
        assertTrue(ResultValidator.validate(5, 30).contains(ResultIssue.TIME_OUT_OF_RANGE));
        assertTrue(ResultValidator.validate(10, 20 * 60).contains(ResultIssue.PACE_OUT_OF_RANGE));
    }
}
