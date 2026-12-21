package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import java.util.Arrays;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.R;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Phase;

/**
 * 시작부터 대회까지 주간 거리 곡선. 고도 그래프처럼 아래를 채우고,
 * 단계 구분선, 지금 위치, START·RACE 표시를 그린다.
 */
public class SeasonChartView extends View {

    private double[] km = new double[0];
    private Phase[] phases = new Phase[0];
    private int currentIndex = -1;
    private String currentLabel = "";
    private String startSub = "";
    private String raceSub = "";
    /** 곡선이 왼쪽에서 오른쪽으로 그려지는 진행도 0~1. */
    private float progress = 1f;
    private ValueAnimator animator;

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    // 그릴 때마다 새로 만들지 않도록 미리 만들어 두고 재사용한다.
    private final Path path = new Path();
    private final Path fillPath = new Path();
    private final DashPathEffect maxLineDash;
    private float[] xs = new float[0];
    private float[] ys = new float[0];
    private final float dp;
    private final float sp;

    private final int colorText1;
    private final int colorText2;
    private final int colorText3;
    private final int colorAccent;

    public SeasonChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        sp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1, getResources().getDisplayMetrics());
        colorText1 = ContextCompat.getColor(context, R.color.text_1);
        colorText2 = ContextCompat.getColor(context, R.color.text_2);
        colorText3 = ContextCompat.getColor(context, R.color.text_3);
        colorAccent = ContextCompat.getColor(context, R.color.accent);

        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(1.6f * dp);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(colorAccent);
        area.setStyle(Paint.Style.FILL);
        maxLineDash = new DashPathEffect(new float[] {2 * dp, 4 * dp}, 0);
        hair.setStrokeWidth(dp);
        hair.setColor(ContextCompat.getColor(context, R.color.hair));
        Typeface face = isInEditMode() ? null
                : ResourcesCompat.getFont(context, R.font.barlow_condensed_medium);
        if (face != null) {
            text.setTypeface(face);
        }
        text.setLetterSpacing(0.06f);
    }

    /**
     * @param weeklyKm     주별 예상 거리
     * @param weekPhases   주별 단계
     * @param currentIndex 지금 주의 위치. 시작 전이면 -1
     * @param currentLabel 지금 위치 표시 (WEEK 06 · 16.8 KM)
     * @param startSub     START 아래 작은 글자 (11.30 · 15 KM)
     * @param raceSub      RACE 아래 작은 글자 (03.21 · 10 KM)
     */
    public void setData(double[] weeklyKm, Phase[] weekPhases, int currentIndex,
                        String currentLabel, String startSub, String raceSub) {
        boolean changed = !Arrays.equals(km, weeklyKm);
        this.km = weeklyKm.clone();
        this.xs = new float[km.length];
        this.ys = new float[km.length];
        this.phases = weekPhases.clone();
        this.currentIndex = currentIndex;
        this.currentLabel = currentLabel;
        this.startSub = startSub;
        this.raceSub = raceSub;
        if (changed) {
            animateIn();
        } else {
            invalidate();
        }
    }

    /** 곡선을 시작부터 대회까지 천천히 시작해 천천히 끝나게 그린다. */
    private void animateIn() {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1200);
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

    /** 곡선이 다 그려질 무렵 표시들이 나타나는 정도 0~1. */
    private int markAlpha() {
        return (int) (255 * Math.max(0f, Math.min(1f, (progress - 0.8f) / 0.2f)));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // 채운 영역의 그라데이션은 높이가 바뀔 때만 다시 만든다.
        area.setShader(new LinearGradient(0, 40 * dp, 0, h - 52 * dp,
                (colorAccent & 0x00FFFFFF) | 0x8C000000, colorAccent & 0x00FFFFFF, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = km.length;
        if (n < 2) {
            return;
        }
        float left = 24 * dp;
        float right = getWidth() - 24 * dp;
        float top = 40 * dp;
        float base = getHeight() - 52 * dp;
        double max = 1;
        for (double v : km) {
            max = Math.max(max, v);
        }

        for (int i = 0; i < n; i++) {
            xs[i] = left + (right - left) * i / (n - 1f);
            ys[i] = base - (float) (km[i] / max) * (base - top);
        }

        // 최댓값 기준선
        hair.setPathEffect(maxLineDash);
        hair.setAlpha(110);
        canvas.drawLine(left, top, right, top, hair);
        hair.setPathEffect(null);
        hair.setAlpha(255);
        text.setTextSize(10 * sp);
        text.setColor(colorText3);
        text.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(Labels.km(max) + " KM", right, top - 6 * dp, text);

        // 단계 구분선과 이름
        text.setColor(colorText2);
        text.setTextSize(11 * sp);
        text.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < n; i++) {
            boolean starts = i == 0 || phases[i] != phases[i - 1];
            boolean raceWeek = phases[i] == Phase.RACE_WEEK;
            if (!starts || raceWeek) {
                continue;
            }
            float x = i == 0 ? left : (xs[i - 1] + xs[i]) / 2;
            if (i > 0) {
                hair.setAlpha(90);
                canvas.drawLine(x, 16 * dp, x, base, hair);
                hair.setAlpha(255);
            }
            canvas.drawText(Labels.phase(getContext(), phases[i]), x + 4 * dp, 26 * dp, text);
        }

        // 채운 영역과 곡선
        path.reset();
        path.moveTo(xs[0], ys[0]);
        for (int i = 1; i < n; i++) {
            path.lineTo(xs[i], ys[i]);
        }
        fillPath.set(path);
        fillPath.lineTo(xs[n - 1], base);
        fillPath.lineTo(xs[0], base);
        fillPath.close();
        canvas.save();
        canvas.clipRect(0, 0, left + (right - left) * progress + 2 * dp, getHeight());
        canvas.drawPath(fillPath, area);
        canvas.drawPath(path, line);
        canvas.restore();
        canvas.drawLine(left, base, right, base, hair);

        int alpha = markAlpha();
        dot.setAlpha(alpha);

        // 지금 위치
        if (currentIndex >= 0 && currentIndex < n) {
            float x = xs[currentIndex];
            dot.setColor(colorText1);
            dot.setAlpha(alpha);
            hair.setColor(colorText1);
            hair.setAlpha(alpha);
            canvas.drawLine(x, ys[currentIndex], x, base, hair);
            hair.setColor(ContextCompat.getColor(getContext(), R.color.hair));
            canvas.drawCircle(x, ys[currentIndex], 4 * dp, dot);
            text.setColor(colorText1);
            text.setAlpha(alpha);
            text.setTextSize(11 * sp);
            boolean rightSide = x < (left + right) / 2;
            text.setTextAlign(rightSide ? Paint.Align.LEFT : Paint.Align.RIGHT);
            canvas.drawText(currentLabel, x + (rightSide ? 6 : -6) * dp, ys[currentIndex] + 18 * dp, text);
        }

        // START, RACE
        text.setAlpha(255);
        dot.setColor(colorText1);
        canvas.drawCircle(xs[0], ys[0], 3.5f * dp, dot);
        dot.setColor(colorAccent);
        dot.setAlpha(alpha);
        canvas.drawCircle(xs[n - 1], ys[n - 1], 3.5f * dp, dot);

        float labelY = base + 20 * dp;
        float subY = base + 36 * dp;
        text.setTextSize(12 * sp);
        text.setTextAlign(Paint.Align.LEFT);
        text.setColor(colorText1);
        canvas.drawText(getContext().getString(R.string.chart_start), left, labelY, text);
        text.setTextAlign(Paint.Align.RIGHT);
        text.setColor(colorAccent);
        text.setAlpha(alpha);
        canvas.drawText(getContext().getString(R.string.chart_race), right, labelY, text);
        text.setAlpha(255);
        text.setTextSize(10 * sp);
        text.setColor(colorText3);
        text.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(startSub, left, subY, text);
        text.setTextAlign(Paint.Align.RIGHT);
        text.setAlpha(alpha);
        canvas.drawText(raceSub, right, subY, text);
        text.setAlpha(255);
    }
}
