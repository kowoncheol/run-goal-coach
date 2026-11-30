package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

/** 기록 문자열 읽기와 시간·페이스 표시. */
public final class TimeText {

    private TimeText() {
    }

    /**
     * "45:30"(분:초), "1:52:10"(시:분:초), "50"(분)을 초로 바꾼다.
     * 형식이 틀리면 -1.
     */
    public static int parseSeconds(String text) {
        if (text == null) {
            return -1;
        }
        String[] parts = text.trim().split(":");
        if (parts.length == 0 || parts.length > 3) {
            return -1;
        }
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.isEmpty() || p.length() > 3) {
                return -1;
            }
            for (int c = 0; c < p.length(); c++) {
                if (!Character.isDigit(p.charAt(c))) {
                    return -1;
                }
            }
            values[i] = Integer.parseInt(p);
            if (i > 0 && values[i] >= 60) {
                return -1;
            }
        }
        switch (values.length) {
            case 1:
                return values[0] * 60;
            case 2:
                return values[0] * 60 + values[1];
            default:
                return values[0] * 3600 + values[1] * 60 + values[2];
        }
    }

    /** 시간 입력 칸에 넣을 수 있는 최대 숫자 개수 (99:59:59). */
    public static final int MAX_DIGITS = 6;

    /**
     * 숫자만 입력해도 시간 형식이 되도록 오른쪽부터 초, 분, 시간으로 나눈다.
     * 예: "4523" → "45:23", "15500" → "1:55:00". 숫자가 아닌 글자는 무시하고 앞의 6자리만 쓴다.
     */
    public static String formatDigits(String text) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < text.length() && digits.length() < MAX_DIGITS; i++) {
            char c = text.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        int n = digits.length();
        if (n <= 2) {
            return digits.toString();
        }
        if (n <= 4) {
            return digits.substring(0, n - 2) + ":" + digits.substring(n - 2);
        }
        return digits.substring(0, n - 4) + ":" + digits.substring(n - 4, n - 2)
                + ":" + digits.substring(n - 2);
    }

    /** 초를 "52:54" 또는 "1:52:10"으로. */
    public static String formatDuration(double seconds) {
        long s = Math.round(seconds);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        if (h > 0) {
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, sec);
        }
        return String.format(java.util.Locale.ROOT, "%d:%02d", m, sec);
    }

    /** 초/km 페이스를 "5:46"으로. */
    public static String formatPace(double secPerKm) {
        return formatDuration(secPerKm);
    }
}
