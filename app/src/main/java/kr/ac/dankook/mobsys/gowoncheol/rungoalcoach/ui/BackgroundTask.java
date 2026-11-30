package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;

/**
 * DB처럼 오래 걸리는 일은 백그라운드 스레드에서 하고,
 * 결과는 메인(UI) 스레드의 Handler로 메시지를 보내 화면에 반영한다. (6주차 Thread·Handler)
 */
public final class BackgroundTask<T> extends Thread {

    /** 백그라운드 스레드에서 할 일. */
    public interface Work<T> {
        T run();
    }

    /** 메인 스레드에서 결과를 받는 곳. */
    public interface Done<T> {
        void onDone(T result);
    }

    private static final int MSG_DONE = 1;

    private final Work<T> work;
    private final Handler uiHandler;

    private BackgroundTask(Work<T> work, Handler uiHandler) {
        this.work = work;
        this.uiHandler = uiHandler;
    }

    @Override
    public void run() {
        T result = work.run();
        Message msg = uiHandler.obtainMessage(MSG_DONE, result);
        uiHandler.sendMessage(msg);
    }

    /** work를 백그라운드 스레드에서 실행하고, 끝나면 메인 스레드에서 done을 부른다. */
    public static <T> void start(Work<T> work, Done<T> done) {
        Handler uiHandler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(Message msg) {
                if (msg.what == MSG_DONE) {
                    @SuppressWarnings("unchecked")
                    T result = (T) msg.obj;
                    done.onDone(result);
                }
            }
        };
        new BackgroundTask<>(work, uiHandler).start();
    }
}
