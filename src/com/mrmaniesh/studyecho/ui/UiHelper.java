package com.mrmaniesh.studyecho.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.mrmaniesh.studyecho.R;

/**
 * Shared programmatic UI building helpers for Material 3 Expressive borderless cards, chips, pills, and progress bars.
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
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeManager.roundRect(p.bgSurface, dp(ctx, 24)));
        int pad = dp(ctx, 16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        return card;
    }

    public static LinearLayout createTonalCard(Context ctx, int bgColor, int radiusDp) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ThemeManager.roundRect(bgColor, dp(ctx, radiusDp)));
        int pad = dp(ctx, 18);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 14);
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView createSectionTitle(Context ctx, String title) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(p.textSecondary);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 10);
        lp.bottomMargin = dp(ctx, 8);
        lp.leftMargin = dp(ctx, 4);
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
        pill.setBackground(ThemeManager.roundRect(bgColor, dp(ctx, 100)));
        pill.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        return pill;
    }

    public static TextView createChip(Context ctx, String label, boolean active) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextSize(12.5f);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setGravity(Gravity.CENTER);
        int bg = active ? p.primary : p.bgSurfaceAlt;
        int fg = active ? p.onPrimary : p.textSecondary;
        chip.setBackground(ThemeManager.rippleRoundRect(bg, p.rippleColor, dp(ctx, 20)));
        chip.setTextColor(fg);
        chip.setPadding(dp(ctx, 14), dp(ctx, 8), dp(ctx, 14), dp(ctx, 8));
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
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        LinearLayout track = new LinearLayout(ctx);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, dp(ctx, 6)));
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 8));
        trackLp.topMargin = dp(ctx, 10);
        track.setLayoutParams(trackLp);

        float ratio = goalMinutes <= 0 ? 0f : Math.min(1f, progressMinutes / (float) goalMinutes);
        if (ratio > 0f) {
            View fill = new View(ctx);
            fill.setBackground(ThemeManager.roundRect(fillColor, dp(ctx, 6)));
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

    /**
     * Applies dynamic ThemePalette colors to inflated dialog views (inputs, spinners, labels).
     */
    public static void themeDialogHierarchy(Context ctx, View root) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        themeViewRecursive(ctx, root, p);
    }

    private static void themeViewRecursive(Context ctx, View v, ThemeManager.ThemePalette p) {
        if (v instanceof EditText) {
            EditText et = (EditText) v;
            et.setTextColor(p.textPrimary);
            et.setHintTextColor(p.textMuted);
            et.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, dp(ctx, 16)));
        } else if (v instanceof Spinner) {
            v.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, dp(ctx, 16)));
        } else if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (tv.getBackground() != null) {
                tv.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, dp(ctx, 16)));
                tv.setTextColor(p.textPrimary);
            } else {
                float scaledSp = tv.getTextSize() / ctx.getResources().getDisplayMetrics().scaledDensity;
                tv.setTextColor(scaledSp >= 14f ? p.textPrimary : p.textSecondary);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                themeViewRecursive(ctx, vg.getChildAt(i), p);
            }
        }
    }

    /**
     * Restyles AlertDialog window background and action buttons to match Expressive palette.
     */
    public static void styleAlertDialog(Context ctx, AlertDialog dialog) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(ThemeManager.roundRect(p.bgSurface, dp(ctx, 28)));
        }
        int[] btnIds = {
            AlertDialog.BUTTON_POSITIVE,
            AlertDialog.BUTTON_NEGATIVE,
            AlertDialog.BUTTON_NEUTRAL
        };
        for (int id : btnIds) {
            Button btn = dialog.getButton(id);
            if (btn != null) {
                btn.setTextColor(id == AlertDialog.BUTTON_POSITIVE ? p.primary : p.textSecondary);
                btn.setAllCaps(false);
                btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            }
        }
    }

    /**
     * Builds the shared About StudyEcho card with active themed logo, author credit, Feedback & GitHub buttons.
     */
    public static LinearLayout createAboutCard(Context ctx, String versionName, String methodId) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);
        LinearLayout card = createCard(ctx);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        IconManager.LogoSpec logoSpec = IconManager.getEffectiveLogoSpec(ctx);
        ImageView ivAboutLogo = new ImageView(ctx);
        int aPx = dp(ctx, 36);
        LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(aPx, aPx);
        alLp.rightMargin = dp(ctx, 10);
        ivAboutLogo.setLayoutParams(alLp);
        ivAboutLogo.setImageResource(logoSpec.previewDrawableRes);
        hdr.addView(ivAboutLogo);

        LinearLayout infoCol = new LinearLayout(ctx);
        infoCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(ctx.getString(R.string.app_name) + " v" + versionName + "  •  Open Source");
        tvTitle.setTextColor(p.textPrimary);
        tvTitle.setTextSize(14.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        infoCol.addView(tvTitle);

        TextView tvCredit = new TextView(ctx);
        tvCredit.setText(ctx.getString(R.string.author_credit));
        tvCredit.setTextColor(p.textSecondary);
        tvCredit.setTextSize(12.5f);
        infoCol.addView(tvCredit);

        hdr.addView(infoCol);
        card.addView(hdr);

        addAboutActionButtons(ctx, card, versionName, methodId);
        return card;
    }

    /**
     * Adds shared Feedback, Check for Updates, and GitHub action chips inside About cards.
     */
    public static void addAboutActionButtons(final Context ctx,
                                             LinearLayout card,
                                             final String versionName,
                                             final String methodId) {
        ThemeManager.ThemePalette p = ThemeManager.getPalette(ctx);

        LinearLayout row1 = new LinearLayout(ctx);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r1Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r1Lp.topMargin = dp(ctx, 12);
        row1.setLayoutParams(r1Lp);

        TextView btnFeedback = createChip(ctx, "Feedback & Suggestions ↗", true);
        btnFeedback.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openFeedbackPortal(ctx, versionName, methodId);
            }
        });
        row1.addView(btnFeedback);
        card.addView(row1);

        LinearLayout row2 = new LinearLayout(ctx);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = dp(ctx, 8);
        row2.setLayoutParams(r2Lp);

        TextView btnUpdate = createChip(ctx, "Check for Updates ↗", false);
        btnUpdate.setTextColor(p.primary);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(ctx, ctx.getString(R.string.releases_url));
            }
        });
        row2.addView(btnUpdate);

        TextView btnGithub = createChip(ctx, "GitHub ↗", false);
        btnGithub.setTextColor(p.primary);
        btnGithub.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(ctx, ctx.getString(R.string.github_url));
            }
        });
        row2.addView(btnGithub);

        card.addView(row2);
    }

    public static void openFeedbackPortal(Context ctx, String versionName, String methodId) {
        Uri uri = Uri.parse(ctx.getString(R.string.feedback_url)).buildUpon()
                .appendQueryParameter("v", versionName)
                .appendQueryParameter("sdk", String.valueOf(Build.VERSION.SDK_INT))
                .appendQueryParameter("m", methodId)
                .build();
        openUrl(ctx, uri.toString());
    }

    public static void openUrl(Context ctx, String url) {
        try {
            ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ex) {
            Toast.makeText(ctx, url, Toast.LENGTH_SHORT).show();
        }
    }
}
