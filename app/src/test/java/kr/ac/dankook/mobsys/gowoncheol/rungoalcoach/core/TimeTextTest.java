package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeTextTest {

    @Test
    public void parsesMinutesAndSeconds() {
        assertEquals(45 * 60 + 30, TimeText.parseSeconds("45:30"));
    }

    @Test
    public void parsesHoursMinutesSeconds() {
        assertEquals(3600 + 52 * 60 + 10, TimeText.parseSeconds("1:52:10"));
    }

    @Test
    public void plainNumberIsMinutes() {
        assertEquals(50 * 60, TimeText.parseSeconds("50"));
    }

    @Test
    public void invalidTextIsMinusOne() {
        assertEquals(-1, TimeText.parseSeconds("4a:10"));
        assertEquals(-1, TimeText.parseSeconds("45:75"));
        assertEquals(-1, TimeText.parseSeconds(""));
    }

    @Test
    public void formatsDurationsAndPaces() {
        assertEquals("52:54", TimeText.formatDuration(52 * 60 + 54));
        assertEquals("1:52:10", TimeText.formatDuration(3600 + 52 * 60 + 10));
        assertEquals("5:46", TimeText.formatPace(345.6));
    }
}
