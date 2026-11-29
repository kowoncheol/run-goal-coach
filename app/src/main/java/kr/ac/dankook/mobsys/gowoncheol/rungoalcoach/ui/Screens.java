package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.app.Activity;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 모든 화면이 함께 쓰는 도우미. */
public final class Screens {

    /** DB 작업용 백그라운드 스레드. 하나만 써서 작업 순서를 지킨다. */
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private Screens() {
    }

    /** setContentView 전에 부른다. */
    public static void enableEdgeToEdge(ComponentActivity activity) {
        EdgeToEdge.enable(activity);
    }

    /** setContentView 뒤에 부른다. 상태 표시줄·내비게이션 바만큼 root에 여백을 준다. */
    public static void applySystemBarPadding(Activity activity, int rootId) {
        View root = activity.findViewById(rootId);
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
    }
}
