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
