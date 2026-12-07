package com.antigem.rajexamtracker.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.antigem.rajexamtracker.R;

/**
 * Shared programmatic UI building helpers for cards, chips, pills, and progress bars.
 */
public final class UiHelper {

    public static final String[] BOOK_COLORS = {
        "#D97706", // Saffron/Amber
        "#2563EB", // Royal Blue
        "#059669", // Emerald
        "#DC2626", // Crimson
        "#7C3AED", // Violet
        "#0891B2", // Teal
        "#DB2777"  // Rose
    };

    private UiHelper() {}

    public static int dp(Context ctx, int dpValue) {
        return Math.round(dpValue * ctx.getResources().getDisplayMetrics().density);
    }

    public static int parseColorSafe(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) {
            return fallback;
        }
        try {
            return Color.parseColor(hex);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public static LinearLayout createCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int p = dp(ctx, 14);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView createSectionTitle(Context ctx, String title) {
        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(ctx.getColor(R.color.text_secondary));
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        tv.setLayoutParams(lp);
        return tv;
    }

    public static TextView createPill(Context ctx, String text, int bgColor, int textColor) {
        TextView pill = new TextView(ctx);
        pill.setText(text);
        pill.setTextColor(textColor);
        pill.setTextSize(11f);
        pill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pill.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(ctx, 12));
        pill.setBackground(gd);
        pill.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        return pill;
    }

    public static TextView createChip(Context ctx, String label, boolean active) {
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextSize(12f);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setGravity(Gravity.CENTER);
        chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        chip.setTextColor(ctx.getColor(active ? R.color.accent_primary_text : R.color.text_secondary));
        chip.setPadding(dp(ctx, 12), dp(ctx, 7), dp(ctx, 12), dp(ctx, 7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, 8);
        chip.setLayoutParams(lp);
        return chip;
    }

    public static View createColorDot(Context ctx, int color, int sizeDp) {
        View dot = new View(ctx);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        dot.setBackground(gd);
        int px = dp(ctx, sizeDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px, px);
        dot.setLayoutParams(lp);
        return dot;
    }

    public static View createProgressBar(Context ctx, int progressMinutes, int goalMinutes, int fillColor) {
        LinearLayout track = new LinearLayout(ctx);
        track.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(ctx.getColor(R.color.bg_surface_alt));
        trackBg.setCornerRadius(dp(ctx, 4));
        track.setBackground(trackBg);
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 7));
        trackLp.topMargin = dp(ctx, 8);
        track.setLayoutParams(trackLp);

        float ratio = goalMinutes <= 0 ? 0f : Math.min(1f, progressMinutes / (float) goalMinutes);
        if (ratio > 0f) {
            View fill = new View(ctx);
            GradientDrawable fillBg = new GradientDrawable();
            fillBg.setColor(fillColor);
            fillBg.setCornerRadius(dp(ctx, 4));
            fill.setBackground(fillBg);
            LinearLayout.LayoutParams fillLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, ratio);
            fill.setLayoutParams(fillLp);
            track.addView(fill);
        }
        float remaining = Math.max(0f, 1f - ratio);
        if (remaining > 0f) {
            View spacer = new View(ctx);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, remaining));
            track.addView(spacer);
        }
        return track;
    }

    public static int softColor(int baseColor) {
        return Color.argb(38, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor));
    }
}
