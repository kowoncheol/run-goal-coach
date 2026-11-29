package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * T·I 기댓값은 Daniels VDOT 표(VDOT 50: T 4:15/km, I 3:55/km)에서 가져왔다.
 */
public class TrainingPacesTest {

    private final TrainingPaces vdot50 = TrainingPaces.of(Vdot.of(50), 0);

    @Test
    public void thresholdPaceMatchesDanielsTable() {
        assertEquals(4 * 60 + 15, vdot50.thresholdSecPerKm(), 3);
    }

    @Test
    public void intervalPaceMatchesDanielsTable() {
        assertEquals(3 * 60 + 55, vdot50.intervalSecPerKm(), 3);
    }

    @Test
    public void easyRangeIsSlowerThanThreshold() {
        assertTrue(vdot50.easyFastSecPerKm() > vdot50.thresholdSecPerKm());
        assertTrue(vdot50.easySlowSecPerKm() > vdot50.easyFastSecPerKm());
    }

    @Test
    public void fiveKPaceSitsBetweenThresholdAndInterval() {
        assertTrue(vdot50.fiveKSecPerKm() < vdot50.thresholdSecPerKm());
        assertTrue(vdot50.fiveKSecPerKm() > vdot50.intervalSecPerKm());
    }

    @Test
    public void positiveOffsetSlowsEveryPace() {
        TrainingPaces slower = TrainingPaces.of(Vdot.of(50), 5);
        assertEquals(vdot50.thresholdSecPerKm() + 5, slower.thresholdSecPerKm(), 0.001);
        assertEquals(vdot50.easyFastSecPerKm() + 5, slower.easyFastSecPerKm(), 0.001);
    }
}
