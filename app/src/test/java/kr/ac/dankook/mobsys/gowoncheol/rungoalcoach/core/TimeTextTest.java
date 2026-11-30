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

    // ---- 숫자만 입력하면 시간 형식으로 정리 ----

    @Test
    public void digitsAreGroupedFromTheRightAsSecondsMinutesHours() {
        assertEquals("4", TimeText.formatDigits("4"));
        assertEquals("45", TimeText.formatDigits("45"));
        assertEquals("4:52", TimeText.formatDigits("452"));
        assertEquals("45:23", TimeText.formatDigits("4523"));
        assertEquals("1:55:00", TimeText.formatDigits("15500"));
        assertEquals("12:00:00", TimeText.formatDigits("120000"));
    }

    @Test
    public void nonDigitsAreIgnoredAndLengthIsCapped() {
        assertEquals("45:23", TimeText.formatDigits("45:23"));
        assertEquals("1:55:00", TimeText.formatDigits("1:55:00"));
        assertEquals("12:34:56", TimeText.formatDigits("1234567"));
        assertEquals("", TimeText.formatDigits("::"));
    }

    @Test
    public void formattedTextParsesBack() {
        assertEquals(45 * 60 + 23, TimeText.parseSeconds(TimeText.formatDigits("4523")));
        assertEquals(3600 + 55 * 60, TimeText.parseSeconds(TimeText.formatDigits("15500")));
    }
}
