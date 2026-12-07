package com.antigem.rajexamtracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.antigem.rajexamtracker.R;
import com.antigem.rajexamtracker.logic.DateUtil;
import com.antigem.rajexamtracker.logic.FormatUtil;
import com.antigem.rajexamtracker.model.DayTotal;

import java.util.Collections;
import java.util.List;

/**
 * Custom Canvas view rendering a 7-day paired bar chart (Study vs Revision minutes).
 */
public class StudyBarChartView extends View {

    private List<DayTotal> days = Collections.emptyList();

    private final Paint studyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint revPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final float density;

    public StudyBarChartView(Context context) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;

        studyPaint.setColor(context.getColor(R.color.accent_primary));
        revPaint.setColor(context.getColor(R.color.accent_revision));
        gridPaint.setColor(context.getColor(R.color.border_subtle));
        gridPaint.setStrokeWidth(1f * density);

        labelPaint.setColor(context.getColor(R.color.text_muted));
        labelPaint.setTextSize(11f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(context.getColor(R.color.text_secondary));
        valuePaint.setTextSize(9.5f * density);
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<DayTotal> dayTotals) {
        this.days = dayTotals == null ? Collections.<DayTotal>emptyList() : dayTotals;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredHeight = Math.round(170f * density);
        int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, desiredHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (days.isEmpty()) {
            return;
        }

        float w = getWidth();
        float h = getHeight();
        float topPad = 20f * density;
        float bottomPad = 26f * density;
        float sidePad = 8f * density;
        float chartH = h - topPad - bottomPad;
        float chartW = w - sidePad * 2f;

        int maxMinutes = 60;
        for (DayTotal d : days) {
            maxMinutes = Math.max(maxMinutes, Math.max(d.studyMinutes, d.revisionMinutes));
        }

        // Baseline and midpoint grid lines
        float baseY = topPad + chartH;
        canvas.drawLine(sidePad, baseY, w - sidePad, baseY, gridPaint);
        canvas.drawLine(sidePad, topPad + chartH * 0.5f, w - sidePad, topPad + chartH * 0.5f, gridPaint);

        int n = days.size();
        float slotW = chartW / n;
        float barW = Math.min(14f * density, slotW * 0.28f);
        float gap = 3f * density;
        float corner = 4f * density;

        for (int i = 0; i < n; i++) {
            DayTotal dt = days.get(i);
            float cx = sidePad + slotW * (i + 0.5f);

            // Study bar (left)
            if (dt.studyMinutes > 0) {
                float bh = Math.max(4f * density, (dt.studyMinutes / (float) maxMinutes) * chartH);
                barRect.set(cx - gap * 0.5f - barW, baseY - bh, cx - gap * 0.5f, baseY);
                canvas.drawRoundRect(barRect, corner, corner, studyPaint);
            }

            // Revision bar (right)
            if (dt.revisionMinutes > 0) {
                float rh = Math.max(4f * density, (dt.revisionMinutes / (float) maxMinutes) * chartH);
                barRect.set(cx + gap * 0.5f, baseY - rh, cx + gap * 0.5f + barW, baseY);
                canvas.drawRoundRect(barRect, corner, corner, revPaint);
            }

            // Total label above tallest bar
            int total = dt.studyMinutes + dt.revisionMinutes;
            if (total > 0) {
                int taller = Math.max(dt.studyMinutes, dt.revisionMinutes);
                float th = Math.max(4f * density, (taller / (float) maxMinutes) * chartH);
                canvas.drawText(FormatUtil.formatHoursCompact(total), cx, baseY - th - 5f * density, valuePaint);
            }

            // Day of week label
            String dayLabel = DateUtil.getDayOfWeekShort(dt.dateIso);
            canvas.drawText(dayLabel, cx, h - 6f * density, labelPaint);
        }
    }
}
