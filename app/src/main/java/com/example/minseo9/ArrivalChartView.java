package com.example.minseo9;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** 가로축 날짜(최근 한 달), 세로축 도착 시각(5:55~6:20)의 점 그래프. */
public class ArrivalChartView extends View {
    private static final int DAY_SPAN = ArrivalRecordStore.RETENTION_DAYS;
    private static final int GRID_STEP_SECONDS = 5 * 60;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();

    private List<ArrivalRecordStore.Record> records = Collections.emptyList();
    private Calendar today = Calendar.getInstance();

    public ArrivalChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        gridPaint.setColor(ContextCompat.getColor(context, R.color.border));
        gridPaint.setStrokeWidth(dp(1));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_muted));
        labelPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 13, getResources().getDisplayMetrics()));
        Typeface typeface = ResourcesCompat.getFont(context, R.font.pretendard_medium);
        if (typeface != null) {
            labelPaint.setTypeface(typeface);
        }

        linePaint.setColor(ContextCompat.getColor(context, R.color.accent_tint));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2));
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        pointPaint.setColor(ContextCompat.getColor(context, R.color.accent));
    }

    void setRecords(List<ArrivalRecordStore.Record> records, Calendar today) {
        this.records = records;
        this.today = today;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = getPaddingLeft() + dp(48);
        float right = getWidth() - getPaddingRight() - dp(16);
        float top = getPaddingTop() + dp(16);
        float bottom = getHeight() - getPaddingBottom() - dp(32);
        float labelCenterOffset = -(labelPaint.ascent() + labelPaint.descent()) / 2;

        labelPaint.setTextAlign(Paint.Align.RIGHT);
        for (int seconds = ArrivalRecordSchedule.WINDOW_START_SECONDS;
             seconds <= ArrivalRecordSchedule.WINDOW_END_SECONDS;
             seconds += GRID_STEP_SECONDS) {
            float y = yFor(seconds, top, bottom);
            canvas.drawLine(left, y, right, y, gridPaint);
            canvas.drawText(ArrivalRecordStore.formatTime(seconds), left - dp(8), y + labelCenterOffset, labelPaint);
        }

        labelPaint.setTextAlign(Paint.Align.CENTER);
        float dateBaseline = bottom + dp(8) - labelPaint.ascent();
        for (int dayIndex : new int[]{0, (DAY_SPAN - 1) / 2, DAY_SPAN - 1}) {
            Calendar day = (Calendar) today.clone();
            day.add(Calendar.DAY_OF_MONTH, dayIndex - (DAY_SPAN - 1));
            String label = String.format(Locale.KOREA, "%d/%d",
                    day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH));
            canvas.drawText(label, xFor(dayIndex, left, right), dateBaseline, labelPaint);
        }

        String cutoff = ArrivalRecordStore.cutoffDate(today);
        linePath.reset();
        boolean pathStarted = false;
        for (ArrivalRecordStore.Record record : records) {
            if (!record.arrived() || record.date.compareTo(cutoff) < 0) {
                continue;
            }
            float x = xFor(dayIndexOf(record.date), left, right);
            float y = yFor(record.secondsOfDay, top, bottom);
            if (pathStarted) {
                linePath.lineTo(x, y);
            } else {
                linePath.moveTo(x, y);
                pathStarted = true;
            }
        }
        canvas.drawPath(linePath, linePaint);
        for (ArrivalRecordStore.Record record : records) {
            if (!record.arrived() || record.date.compareTo(cutoff) < 0) {
                continue;
            }
            canvas.drawCircle(
                    xFor(dayIndexOf(record.date), left, right),
                    yFor(record.secondsOfDay, top, bottom),
                    dp(4), pointPaint);
        }
    }

    private int dayIndexOf(String date) {
        String[] parts = date.split("-");
        Calendar day = (Calendar) today.clone();
        day.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
        long daysAgo = Math.round(
                (today.getTimeInMillis() - day.getTimeInMillis()) / (double) TimeUnit.DAYS.toMillis(1));
        return DAY_SPAN - 1 - (int) daysAgo;
    }

    private float xFor(int dayIndex, float left, float right) {
        return left + (right - left) * dayIndex / (DAY_SPAN - 1);
    }

    private float yFor(int secondsOfDay, float top, float bottom) {
        int clamped = Math.max(ArrivalRecordSchedule.WINDOW_START_SECONDS,
                Math.min(ArrivalRecordSchedule.WINDOW_END_SECONDS, secondsOfDay));
        float fraction = (clamped - ArrivalRecordSchedule.WINDOW_START_SECONDS)
                / (float) (ArrivalRecordSchedule.WINDOW_END_SECONDS - ArrivalRecordSchedule.WINDOW_START_SECONDS);
        return bottom - (bottom - top) * fraction;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
