package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;

/**
 * 날짜 입력 칸의 글자. 숫자만 입력해도 점이 들어간다.
 * 예: 20270321 → 2027.03.21
 */
public final class DateText {

    private DateText() {
    }

    /** 숫자만 골라 yyyy.MM.dd 모양으로 점을 넣는다. 8자리를 넘는 숫자는 버린다. */
    public static String formatDigits(String text) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < text.length() && digits.length() < 8; i++) {
            char ch = text.charAt(i);
            if (ch >= '0' && ch <= '9') {
                digits.append(ch);
            }
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i == 4 || i == 6) {
                out.append('.');
            }
            out.append(digits.charAt(i));
        }
        return out.toString();
    }

    /** 8자리 날짜를 읽는다. 덜 입력했거나 없는 날짜(2월 30일 등)면 null. */
    public static LocalDate parse(String text) {
        String f = formatDigits(text);
        if (f.length() != 10) {
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(f.substring(0, 4)),
                    Integer.parseInt(f.substring(5, 7)), Integer.parseInt(f.substring(8, 10)));
        } catch (DateTimeException e) {
            return null;
        }
    }

    public static String format(LocalDate date) {
        return String.format(Locale.ROOT, "%04d.%02d.%02d",
                date.getYear(), date.getMonthValue(), date.getDayOfMonth());
    }
}
