package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;

public class DateTextTest {

    @Test
    public void digitsGetDotsWhileTyping() {
        assertEquals("", DateText.formatDigits(""));
        assertEquals("202", DateText.formatDigits("202"));
        assertEquals("2027", DateText.formatDigits("2027"));
        assertEquals("2027.0", DateText.formatDigits("20270"));
        assertEquals("2027.03", DateText.formatDigits("202703"));
        assertEquals("2027.03.2", DateText.formatDigits("2027032"));
        assertEquals("2027.03.21", DateText.formatDigits("20270321"));
    }

    @Test
    public void formattingIgnoresSeparatorsAndExtraDigits() {
        assertEquals("2027.03.21", DateText.formatDigits("2027.03.21"));
        assertEquals("2027.03.21", DateText.formatDigits("2027-03-21"));
        assertEquals("2027.03.21", DateText.formatDigits("202703219"));
        // 지울 때 점만 남지 않는다.
        assertEquals("2027", DateText.formatDigits("2027."));
    }

    @Test
    public void parsesCompleteValidDates() {
        assertEquals(LocalDate.of(2027, 3, 21), DateText.parse("2027.03.21"));
        assertEquals(LocalDate.of(2028, 2, 29), DateText.parse("20280229"));
    }

    @Test
    public void rejectsIncompleteOrImpossibleDates() {
        assertNull(DateText.parse(""));
        assertNull(DateText.parse("2027.03"));
        assertNull(DateText.parse("2027.02.30"));
        assertNull(DateText.parse("2027.13.01"));
        assertNull(DateText.parse("2027.00.10"));
        assertNull(DateText.parse("2027.02.29"));
    }

    @Test
    public void formatsDateForField() {
        assertEquals("2027.03.01", DateText.format(LocalDate.of(2027, 3, 1)));
        assertEquals(LocalDate.of(2027, 3, 1), DateText.parse(DateText.format(LocalDate.of(2027, 3, 1))));
    }
}
