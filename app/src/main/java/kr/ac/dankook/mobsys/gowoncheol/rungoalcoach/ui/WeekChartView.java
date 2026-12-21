package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import java.time.DayOfWeek;
import java.util.Arrays;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.R;

/**
 * 이번 주 요일별 계획 거리 막대 그래프.
 * 계획은 점선, 완료는 강조색으로 채움, 미완료는 호박색 점선, 오늘은 강조색 점선이다.
 */
public class WeekChartView extends View {

    public static final int STATE_NONE = 0;
    public static final int STATE_PLANNED = 1;
    public static final int STATE_DONE = 2;
    public static final int STATE_MISSED = 3;

    private final double[] km = new double[7];
    private final int[] state = new int[7];
    private int todayIndex = -1;
    /** 막대가 올라오는 진행도 0~1. */
    private float progress = 1f;
    private ValueAnimator animator;

    private final Paint axis = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect dash;
    private final float dp;

    private final int colorText1;
    private final int colorText2;
    private final int colorText3;
    private final int colorAccent;
    private final int colorWarn;

    public WeekChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        colorText1 = ContextCompat.getColor(context, R.color.text_1);
        colorText2 = ContextCompat.getColor(context, R.color.text_2);
        colorText3 = ContextCompat.getColor(context, R.color.text_3);
        colorAccent = ContextCompat.getColor(context, R.color.accent);
        colorWarn = ContextCompat.getColor(context, R.color.warn);

        axis.setColor(ContextCompat.getColor(context, R.color.hair));
        axis.setStrokeWidth(dp);
        dashed.setStyle(Paint.Style.STROKE);
        dashed.setStrokeWidth(1.2f * dp);
        dash = new DashPathEffect(new float[] {3 * dp, 3 * dp}, 0);
        dashed.setPathEffect(dash);
        fill.setStyle(Paint.Style.FILL);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(10 * TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1, getResources().getDisplayMetrics()));
        Typeface face = isInEditMode() ? null
                : ResourcesCompat.getFont(context, R.font.barlow_condensed_medium);
        if (face != null) {
            text.setTypeface(face);
        }
        text.setLetterSpacing(0.06f);
    }

    /**
     * @param plannedKm  월~일 계획 거리 (휴식은 0)
     * @param states     월~일 STATE_*
     * @param todayIndex 오늘의 요일 위치(월 = 0). 이번 주가 아니면 -1
     */
    public void setData(double[] plannedKm, int[] states, int todayIndex) {
        boolean changed = !Arrays.equals(km, plannedKm) || !Arrays.equals(state, states);
        System.arraycopy(plannedKm, 0, km, 0, 7);
        System.arraycopy(states, 0, state, 0, 7);
        this.todayIndex = todayIndex;
        if (changed) {
            animateIn();
        } else {
            invalidate();
        }
    }

    /** 막대가 바닥에서 하나씩 차례로 올라온다. 전체는 천천히 시작해 천천히 끝난다. */
    private void animateIn() {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(Motion.standard());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }

    /** i번째 막대의 진행도. 앞 요일부터 조금씩 늦게 시작한다. */
    private float barProgress(int i) {
        float t = (progress - i * 0.07f) / 0.58f;
        return Math.max(0f, Math.min(1f, t));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = 24 * dp;
        float right = getWidth() - 24 * dp;
        float labelY = getHeight() - 6 * dp;
        float base = getHeight() - 24 * dp;
        float top = 20 * dp;
        float col = (right - left) / 7f;

        double max = 1;
        for (double v : km) {
            max = Math.max(max, v);
        }
        canvas.drawLine(left, base, right, base, axis);

        DayOfWeek[] days = DayOfWeek.values();
        for (int i = 0; i < 7; i++) {
            float cx = left + col * (i + 0.5f);
            boolean today = i == todayIndex;

            text.setColor(today ? colorAccent : state[i] == STATE_NONE ? colorText3 : colorText1);
            canvas.drawText(Labels.dayShort(days[i]), cx, labelY, text);

            if (state[i] == STATE_NONE || km[i] <= 0) {
                continue;
            }
            float grow = barProgress(i);
            if (grow <= 0f) {
                continue;
            }
            float h = (float) (km[i] / max) * (base - top) * grow;
            float x0 = left + col * i + 8 * dp;
            float x1 = left + col * (i + 1) - 8 * dp;
            float y = base - h;

            if (state[i] == STATE_DONE) {
                fill.setColor(colorAccent);
                fill.setAlpha(56);
                canvas.drawRect(x0, y, x1, base, fill);
                dashed.setPathEffect(null);
                dashed.setColor(colorAccent);
                canvas.drawRect(x0, y, x1, base, dashed);
                dashed.setPathEffect(dash);
            } else {
                dashed.setColor(state[i] == STATE_MISSED ? colorWarn : today ? colorAccent : colorText2);
                canvas.drawRect(x0, y, x1, base, dashed);
            }
            text.setColor(state[i] == STATE_DONE || today ? colorAccent : colorText2);
            text.setAlpha((int) (255 * grow));
            canvas.drawText(Labels.km(km[i]), cx, y - 6 * dp, text);
            text.setAlpha(255);
        }
    }
}
