package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;

/** 화면 움직임 모음. 시스템의 "애니메이션 끄기" 설정을 따르도록 기본 animator만 쓴다. */
public final class Motion {

    /** Material 표준 곡선: 천천히 시작해서 천천히 끝난다 (슬로우 인·슬로우 아웃). */
    public static Interpolator standard() {
        return new PathInterpolator(0.4f, 0f, 0.2f, 1f);
    }

    private static final float PRESSED_SCALE = 0.96f;
    private static final View.OnTouchListener PRESS = new PressFeedback();

    private Motion() {
    }

    /** 누르면 살짝 작아지고(예비동작) 놓으면 튀어 오르듯 돌아온다(따라오는 동작). */
    public static void pressable(View... views) {
        for (View v : views) {
            if (v != null) {
                v.setOnTouchListener(PRESS);
            }
        }
    }

    /** 토글 그룹처럼 여러 버튼이 들어 있는 묶음의 모든 자식에 적용한다. */
    public static void pressableChildren(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            pressable(group.getChildAt(i));
        }
    }

    private static final class PressFeedback implements View.OnTouchListener {
        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(PRESSED_SCALE).scaleY(PRESSED_SCALE)
                            .setDuration(90).setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(280).setInterpolator(new OvershootInterpolator(2.5f)).start();
                    break;
                default:
                    break;
            }
            // 클릭 처리는 원래대로 진행되게 이벤트를 소비하지 않는다.
            return false;
        }
    }
}
