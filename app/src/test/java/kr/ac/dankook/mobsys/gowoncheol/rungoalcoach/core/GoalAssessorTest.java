package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * 기댓값은 docs/training-rules.md 8장 예시
 * (현재 10km 60분, 16주 남음, 목표 50분)에서 가져왔다.
 */
public class GoalAssessorTest {

    private static final double SIXTY_MIN = 60 * 60;
    private static final double FIFTY_MIN = 50 * 60;

    private GoalAssessment assess(double goalSec, double weeks, double weeklyKm) {
        return GoalAssessor.assess(new GoalInput(
                RaceDistance.TEN_K, goalSec,
                RaceDistance.TEN_K.meters(), SIXTY_MIN,
                weeks, weeklyKm));
    }

    @Test
    public void fiftyMinutesInSixteenWeeksIsTooAggressiveForRegularRunner() {
        GoalAssessment result = assess(FIFTY_MIN, 16, 25);
        assertEquals(GoalGrade.TOO_AGGRESSIVE, result.grade());
        assertEquals(52 * 60 + 54, result.recommendedSeconds(), 5);
    }

    @Test
    public void beginnerThresholdIsRelaxedSoFiftyMinutesIsChallenging() {
        GoalAssessment result = assess(FIFTY_MIN, 16, 15);
        assertEquals(GoalGrade.CHALLENGING, result.grade());
        assertEquals(49 * 60 + 59, result.recommendedSeconds(), 5);
    }

    @Test
    public void smallImprovementIsRealistic() {
        assertEquals(GoalGrade.REALISTIC, assess(58 * 60, 16, 25).grade());
    }

    @Test
    public void halfGoalFromFiveKmPbForLowMileageRunnerGetsCautionAndSlowerRecommendation() {
        double fiveKPb = 28 * 60 + 52;
        GoalInput fromFiveK = new GoalInput(RaceDistance.HALF, 2 * 3600, 5000, fiveKPb, 16, 15);
        GoalInput fromTenK = new GoalInput(RaceDistance.HALF, 2 * 3600,
                RaceDistance.TEN_K.meters(), Vdot.of(Vdot.fromRace(5000, fiveKPb).value())
                        .predictSeconds(RaceDistance.TEN_K.meters()), 16, 15);

        GoalAssessment caution = GoalAssessor.assess(fromFiveK);
        GoalAssessment normal = GoalAssessor.assess(fromTenK);

        assertTrue(caution.halfPredictionCaution());
        assertFalse(normal.halfPredictionCaution());
        assertEquals(normal.recommendedSeconds() * 1.03, caution.recommendedSeconds(), 1);
    }
}
