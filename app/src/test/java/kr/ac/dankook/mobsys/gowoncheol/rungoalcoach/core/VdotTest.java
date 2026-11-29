package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * 기댓값은 Daniels' Running Formula의 VDOT 표에 실린 기록이다.
 */
public class VdotTest {

    private static double minSec(int min, int sec) {
        return min * 60 + sec;
    }

    @Test
    public void tenKmIn50m03sIsVdot40() {
        Vdot vdot = Vdot.fromRace(RaceDistance.TEN_K.meters(), minSec(50, 3));
        assertEquals(40.0, vdot.value(), 0.1);
    }

    @Test
    public void tenKmIn41m21sIsVdot50() {
        Vdot vdot = Vdot.fromRace(RaceDistance.TEN_K.meters(), minSec(41, 21));
        assertEquals(50.0, vdot.value(), 0.1);
    }

    @Test
    public void vdot40PredictsFiveKmIn24m08s() {
        Vdot vdot = Vdot.fromRace(RaceDistance.TEN_K.meters(), minSec(50, 3));
        assertEquals(minSec(24, 8), vdot.predictSeconds(5000), 5);
    }

    @Test
    public void fiveKmPbPredictsTenKm() {
        Vdot vdot = Vdot.fromRace(5000, minSec(19, 57));
        assertEquals(minSec(41, 21), vdot.predictSeconds(RaceDistance.TEN_K.meters()), 5);
    }
}
