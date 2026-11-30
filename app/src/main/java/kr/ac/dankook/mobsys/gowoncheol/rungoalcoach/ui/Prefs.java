package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.content.Context;
import android.content.SharedPreferences;

/** 작은 설정 값 저장 (5주차 SharedPreferences). */
public final class Prefs {

    private static final String FILE = "kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.PREFS";
    private static final String KEY_INTRO_SHOWN = "intro_shown";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 처음 실행 안내를 이미 보여줬는지. */
    public static boolean introShown(Context context) {
        return prefs(context).getBoolean(KEY_INTRO_SHOWN, false);
    }

    public static void markIntroShown(Context context) {
        prefs(context).edit().putBoolean(KEY_INTRO_SHOWN, true).apply();
    }

    /** 처음부터 다시 시작할 때 설정도 모두 지운다. */
    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
