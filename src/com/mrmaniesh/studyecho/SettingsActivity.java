package com.mrmaniesh.studyecho;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.mrmaniesh.studyecho.data.AppPrefs;
import com.mrmaniesh.studyecho.data.BackupManager;
import com.mrmaniesh.studyecho.data.TrackerRepository;
import com.mrmaniesh.studyecho.logic.DateUtil;
import com.mrmaniesh.studyecho.logic.StudyMethod;
import com.mrmaniesh.studyecho.ui.IconManager;
import com.mrmaniesh.studyecho.ui.ThemeManager;
import com.mrmaniesh.studyecho.ui.UiHelper;
import com.mrmaniesh.studyecho.widget.TodayWidgetProvider;

import java.util.List;

/**
 * Material 3 Expressive Settings page for Theme Mode, Dynamic Colors, and Accent Palettes.
 */
public class SettingsActivity extends Activity {

    private View rootView;
    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private LinearLayout contentContainer;
    private TrackerRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        repo = new TrackerRepository(this);

        rootView = findViewById(R.id.settings_root);
        btnBack = findViewById(R.id.btn_settings_back);
        tvTitle = findViewById(R.id.tv_settings_title);
        tvSubtitle = findViewById(R.id.tv_settings_subtitle);
        contentContainer = findViewById(R.id.settings_content);

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        renderSettings();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        BackupManager.handleActivityResult(this, requestCode, resultCode, data, repo, new Runnable() {
            @Override
            public void run() {
                renderSettings();
            }
        });
    }

    private void renderSettings() {
        final ThemeManager.ThemePalette p = ThemeManager.getPalette(this);
        ThemeManager.applyActivityChrome(this, p);
        TodayWidgetProvider.requestUpdateAll(this);

        rootView.setBackgroundColor(p.bgWindow);
        btnBack.setBackground(ThemeManager.rippleRoundRect(p.bgSurface, p.rippleColor, UiHelper.dp(this, 20)));
        btnBack.setColorFilter(p.textPrimary);
        tvTitle.setTextColor(p.textPrimary);
        tvSubtitle.setTextColor(p.textMuted);

        contentContainer.removeAllViews();

        // 1. Hero Summary Card (28dp vibrant pastel card)
        contentContainer.addView(buildHeroSummaryCard(p));

        // 2. Section Header: Appearance & Expressive with circular tinted icon badge
        contentContainer.addView(buildSectionHeaderWithBadge(
                p, R.drawable.ic_palette, "Appearance & Expressive"));

        // 3. Appearance & Expressive Main Card
        contentContainer.addView(buildAppearanceCard(p));

        // 4. Section Header: Data & Backup
        contentContainer.addView(buildSectionHeaderWithBadge(
                p, R.drawable.ic_backup, "Data & Backup"));
        contentContainer.addView(buildBackupCard(p));

        // 5. Section Header: Study Setup & Info
        contentContainer.addView(buildSectionHeaderWithBadge(
                p, R.drawable.ic_books, "Study Method & App"));
        contentContainer.addView(buildStudyMethodInfoCard(p));
        contentContainer.addView(buildAboutCard(p));
    }

    private View buildBackupCard(ThemeManager.ThemePalette p) {
        LinearLayout card = UiHelper.createCard(this);
        String lastBackup = AppPrefs.getLastBackupAt(this);
        String lastStr = lastBackup != null
                ? "Last backup: " + DateUtil.formatShortDate(lastBackup)
                : "Last backup: Never";

        TextView tvDesc = new TextView(this);
        tvDesc.setText("Export books, study sessions, revisions, exam date, and theme settings as JSON, or Replace / Merge from a backup.\n" + lastStr);
        tvDesc.setTextColor(p.textSecondary);
        tvDesc.setTextSize(12.5f);
        card.addView(tvDesc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = UiHelper.dp(this, 12);
        row.setLayoutParams(rLp);

        TextView btnExport = UiHelper.createChip(this, "Export JSON", true);
        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                BackupManager.startExportBackup(SettingsActivity.this);
            }
        });
        TextView btnRestore = UiHelper.createChip(this, "Restore JSON", false);
        btnRestore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                BackupManager.startRestoreBackup(SettingsActivity.this);
            }
        });
        row.addView(btnExport);
        row.addView(btnRestore);

        if (BackupManager.hasPreRestoreSnapshot(this)) {
            TextView btnUndo = UiHelper.createChip(this, "Options", false);
            btnUndo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    BackupManager.showBackupRestoreDialog(SettingsActivity.this, repo, new Runnable() {
                        @Override
                        public void run() {
                            renderSettings();
                        }
                    });
                }
            });
            row.addView(btnUndo);
        }

        card.addView(row);
        return card;
    }

    private View buildHeroSummaryCard(ThemeManager.ThemePalette p) {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(ThemeManager.roundRect(p.heroBg, UiHelper.dp(this, 28)));
        int pad = UiHelper.dp(this, 20);
        hero.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.bottomMargin = UiHelper.dp(this, 18);
        hero.setLayoutParams(heroLp);

        // Top Row: Active themed App Logo top-left + White pill badge top-right
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        IconManager.LogoSpec logoSpec = IconManager.getEffectiveLogoSpec(this);
        ImageView ivHeroLogo = new ImageView(this);
        int iconSize = UiHelper.dp(this, 50);
        LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(iconSize, iconSize);
        ivHeroLogo.setLayoutParams(ibLp);
        ivHeroLogo.setImageResource(logoSpec.previewDrawableRes);
        topRow.addView(ivHeroLogo);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        topRow.addView(spacer);

        TextView themePill = new TextView(this);
        themePill.setText(p.accentName);
        themePill.setTextColor(p.heroBadgeText);
        themePill.setTextSize(12f);
        themePill.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        themePill.setBackground(ThemeManager.roundRect(p.heroBadgeBg, UiHelper.dp(this, 100)));
        themePill.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 7), UiHelper.dp(this, 14), UiHelper.dp(this, 7));
        topRow.addView(themePill);
        hero.addView(topRow);

        // Bold Title + Short Description
        TextView tvHeroTitle = new TextView(this);
        tvHeroTitle.setText("Material 3 Expressive");
        tvHeroTitle.setTextColor(p.heroTitleColor);
        tvHeroTitle.setTextSize(21f);
        tvHeroTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        htLp.topMargin = UiHelper.dp(this, 16);
        tvHeroTitle.setLayoutParams(htLp);
        hero.addView(tvHeroTitle);

        String modeLabel = AppPrefs.THEME_LIGHT.equals(p.themeMode)
                ? "Light surface mode"
                : (AppPrefs.THEME_DARK.equals(p.themeMode)
                        ? "Dark surface mode"
                        : "Follows system (" + (p.dark ? "Dark" : "Light") + ")");
        TextView tvHeroDesc = new TextView(this);
        tvHeroDesc.setText("Soft tinted surfaces, pill highlights, and calm focus colors • " + modeLabel);
        tvHeroDesc.setTextColor(p.heroSubColor);
        tvHeroDesc.setTextSize(13f);
        LinearLayout.LayoutParams hdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hdLp.topMargin = UiHelper.dp(this, 5);
        tvHeroDesc.setLayoutParams(hdLp);
        hero.addView(tvHeroDesc);

        // Active Palette row with 4 color dots
        LinearLayout dotsRow = new LinearLayout(this);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams drLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        drLp.topMargin = UiHelper.dp(this, 16);
        dotsRow.setLayoutParams(drLp);
        dotsRow.setBackground(ThemeManager.roundRect(
                ThemeManager.withAlpha(p.heroBadgeBg, p.dark ? 110 : 145), UiHelper.dp(this, 18)));
        dotsRow.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 10), UiHelper.dp(this, 14), UiHelper.dp(this, 10));

        TextView tvActivePal = new TextView(this);
        tvActivePal.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvActivePal.setText("Active Palette");
        tvActivePal.setTextColor(p.heroTitleColor);
        tvActivePal.setTextSize(13f);
        tvActivePal.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        dotsRow.addView(tvActivePal);

        int[] dots = p.previewDots;
        for (int i = 0; i < dots.length; i++) {
            View dot = new View(this);
            int dSize = UiHelper.dp(this, 16);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dSize, dSize);
            if (i > 0) {
                dlp.leftMargin = UiHelper.dp(this, 8);
            }
            dot.setLayoutParams(dlp);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(dots[i]);
            gd.setStroke(UiHelper.dp(this, 1), ThemeManager.withAlpha(p.heroTitleColor, 55));
            dot.setBackground(gd);
            dotsRow.addView(dot);
        }

        hero.addView(dotsRow);
        return hero;
    }

    private View buildSectionHeaderWithBadge(ThemeManager.ThemePalette p, int iconRes, String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiHelper.dp(this, 4);
        lp.bottomMargin = UiHelper.dp(this, 10);
        lp.leftMargin = UiHelper.dp(this, 4);
        row.setLayoutParams(lp);

        FrameLayout badge = new FrameLayout(this);
        int bSize = UiHelper.dp(this, 32);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(bSize, bSize);
        bLp.rightMargin = UiHelper.dp(this, 10);
        badge.setLayoutParams(bLp);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(p.primaryContainer);
        badge.setBackground(circle);

        ImageView iv = new ImageView(this);
        iv.setImageResource(iconRes);
        iv.setColorFilter(p.onPrimaryContainer);
        int iSize = UiHelper.dp(this, 17);
        badge.addView(iv, new FrameLayout.LayoutParams(iSize, iSize, Gravity.CENTER));
        row.addView(badge);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(p.textPrimary);
        tv.setTextSize(16f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        row.addView(tv);

        return row;
    }

    private View buildAppearanceCard(ThemeManager.ThemePalette p) {
        LinearLayout card = UiHelper.createTonalCard(this, p.bgSurface, 26);

        // --- A. Theme Mode (Full-width pill 3-segment toggle: System, Light, Dark) ---
        TextView tvThemeLbl = new TextView(this);
        tvThemeLbl.setText("Theme Mode");
        tvThemeLbl.setTextColor(p.textPrimary);
        tvThemeLbl.setTextSize(14.5f);
        tvThemeLbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        card.addView(tvThemeLbl);

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, UiHelper.dp(this, 26)));
        int tPad = UiHelper.dp(this, 4);
        track.setPadding(tPad, tPad, tPad, tPad);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 50));
        tLp.topMargin = UiHelper.dp(this, 10);
        track.setLayoutParams(tLp);

        String[] modes = {AppPrefs.THEME_SYSTEM, AppPrefs.THEME_LIGHT, AppPrefs.THEME_DARK};
        String[] modeLabels = {"System", "Light", "Dark"};
        int[] modeIcons = {R.drawable.ic_system_mode, R.drawable.ic_light_mode, R.drawable.ic_dark_mode};

        for (int i = 0; i < modes.length; i++) {
            final String m = modes[i];
            boolean selected = m.equals(p.themeMode);

            LinearLayout seg = new LinearLayout(this);
            seg.setOrientation(LinearLayout.HORIZONTAL);
            seg.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            seg.setLayoutParams(sLp);
            if (selected) {
                seg.setBackground(ThemeManager.roundRect(p.primaryContainer, UiHelper.dp(this, 22)));
            } else {
                seg.setBackground(ThemeManager.rippleRoundRect(Color.TRANSPARENT, p.rippleColor, UiHelper.dp(this, 22)));
            }

            ImageView iv = new ImageView(this);
            iv.setImageResource(modeIcons[i]);
            iv.setColorFilter(selected ? p.onPrimaryContainer : p.textSecondary);
            int icPx = UiHelper.dp(this, 17);
            LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icPx, icPx);
            icLp.rightMargin = UiHelper.dp(this, 6);
            iv.setLayoutParams(icLp);
            seg.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(modeLabels[i]);
            tv.setTextSize(13f);
            tv.setTextColor(selected ? p.onPrimaryContainer : p.textSecondary);
            tv.setTypeface(Typeface.create("sans-serif-medium", selected ? Typeface.BOLD : Typeface.NORMAL));
            seg.addView(tv);

            seg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!m.equals(AppPrefs.getThemeMode(SettingsActivity.this))) {
                        AppPrefs.setThemeMode(SettingsActivity.this, m);
                        renderSettings();
                    }
                }
            });
            track.addView(seg);
        }
        card.addView(track);

        // Soft Divider
        card.addView(createSoftDivider(p));

        // --- B. Dynamic Colors Toggle Row ---
        final boolean dynamicChecked = AppPrefs.isDynamicColors(this);
        LinearLayout dynRow = new LinearLayout(this);
        dynRow.setOrientation(LinearLayout.HORIZONTAL);
        dynRow.setGravity(Gravity.CENTER_VERTICAL);
        dynRow.setBackground(ThemeManager.rippleRoundRect(Color.TRANSPARENT, p.rippleColor, UiHelper.dp(this, 16)));
        dynRow.setPadding(UiHelper.dp(this, 4), UiHelper.dp(this, 8), UiHelper.dp(this, 4), UiHelper.dp(this, 8));

        FrameLayout dynBadge = new FrameLayout(this);
        int dbSize = UiHelper.dp(this, 40);
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(dbSize, dbSize);
        dbLp.rightMargin = UiHelper.dp(this, 12);
        dynBadge.setLayoutParams(dbLp);
        dynBadge.setBackground(ThemeManager.roundRect(p.bgSurfaceAlt, UiHelper.dp(this, 14)));
        ImageView ivDyn = new ImageView(this);
        ivDyn.setImageResource(R.drawable.ic_dynamic_color);
        ivDyn.setColorFilter(p.primary);
        dynBadge.addView(ivDyn, new FrameLayout.LayoutParams(
                UiHelper.dp(this, 20), UiHelper.dp(this, 20), Gravity.CENTER));
        dynRow.addView(dynBadge);

        LinearLayout dynTextCol = new LinearLayout(this);
        dynTextCol.setOrientation(LinearLayout.VERTICAL);
        dynTextCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvDynTitle = new TextView(this);
        tvDynTitle.setText("Dynamic Colors");
        tvDynTitle.setTextColor(p.textPrimary);
        tvDynTitle.setTextSize(14.5f);
        tvDynTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        dynTextCol.addView(tvDynTitle);

        TextView tvDynSub = new TextView(this);
        String dynSub = Build.VERSION.SDK_INT >= 31
                ? (dynamicChecked ? "Matching Android wallpaper palette" : "Adapt theme colors from wallpaper")
                : "Requires Android 12+ (uses selected preset)";
        tvDynSub.setText(dynSub);
        tvDynSub.setTextColor(p.textMuted);
        tvDynSub.setTextSize(12f);
        dynTextCol.addView(tvDynSub);
        dynRow.addView(dynTextCol);

        final Switch swDynamic = new Switch(this);
        swDynamic.setChecked(dynamicChecked);
        styleM3Switch(swDynamic, p);
        swDynamic.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                AppPrefs.setDynamicColors(SettingsActivity.this, isChecked);
                if (isChecked && Build.VERSION.SDK_INT < 31) {
                    Toast.makeText(SettingsActivity.this,
                            "Dynamic Wallpaper Colors require Android 12+. Keeping preset palette.",
                            Toast.LENGTH_SHORT).show();
                }
                renderSettings();
            }
        });
        dynRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                swDynamic.setChecked(!swDynamic.isChecked());
            }
        });
        dynRow.addView(swDynamic);
        card.addView(dynRow);

        // Soft Divider
        card.addView(createSoftDivider(p));

        // --- C. Expressive Accent Palette (4-column selector: Indigo, Ocean, Forest, Terracotta) ---
        TextView tvAccentLbl = new TextView(this);
        tvAccentLbl.setText("Expressive Accent Palette");
        tvAccentLbl.setTextColor(p.textPrimary);
        tvAccentLbl.setTextSize(14.5f);
        tvAccentLbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        card.addView(tvAccentLbl);

        TextView tvAccentSub = new TextView(this);
        tvAccentSub.setText(p.dynamicActive
                ? "Dynamic Colors active — tap any swatch to switch preset"
                : "Choose an expressive palette applied across all screens");
        tvAccentSub.setTextColor(p.textMuted);
        tvAccentSub.setTextSize(12f);
        LinearLayout.LayoutParams asLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        asLp.topMargin = UiHelper.dp(this, 2);
        asLp.bottomMargin = UiHelper.dp(this, 12);
        tvAccentSub.setLayoutParams(asLp);
        card.addView(tvAccentSub);

        LinearLayout gridRow = new LinearLayout(this);
        gridRow.setOrientation(LinearLayout.HORIZONTAL);
        List<ThemeManager.AccentSpec> specs = ThemeManager.getAccentSpecs();

        for (int i = 0; i < specs.size(); i++) {
            final ThemeManager.AccentSpec spec = specs.get(i);
            final boolean isSelected = !p.dynamicActive && spec.id.equals(p.accentId);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < specs.size() - 1) {
                cLp.rightMargin = UiHelper.dp(this, 10);
            }
            col.setLayoutParams(cLp);

            // Large rounded-square color swatch
            FrameLayout swatchCard = new FrameLayout(this);
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 70));
            swatchCard.setLayoutParams(swLp);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(UiHelper.dp(this, 20));
            bg.setColor(p.dark ? spec.swatchMain : spec.swatchPastel);
            if (isSelected) {
                int outlineColor = p.dark ? Color.parseColor("#E9EFEA") : Color.parseColor("#161D18");
                bg.setStroke(UiHelper.dp(this, 3), outlineColor);
            } else {
                bg.setStroke(UiHelper.dp(this, 1), ThemeManager.withAlpha(p.textPrimary, 28));
            }
            swatchCard.setBackground(bg);

            // Inner rich primary accent circle to show both tones cleanly
            View toneOrb = new View(this);
            int orbPx = UiHelper.dp(this, 30);
            FrameLayout.LayoutParams orbLp = new FrameLayout.LayoutParams(orbPx, orbPx, Gravity.CENTER);
            GradientDrawable orbBg = new GradientDrawable();
            orbBg.setShape(GradientDrawable.OVAL);
            orbBg.setColor(p.dark ? spec.swatchPastel : spec.swatchMain);
            toneOrb.setBackground(orbBg);
            swatchCard.addView(toneOrb, orbLp);

            // Checkmark badge on selected swatch
            if (isSelected) {
                addCheckBadge(swatchCard, p);
            }

            col.addView(swatchCard);

            TextView tvName = new TextView(this);
            tvName.setText(spec.shortLabel);
            tvName.setTextSize(12.5f);
            tvName.setGravity(Gravity.CENTER);
            tvName.setTextColor(isSelected ? p.textPrimary : p.textSecondary);
            tvName.setTypeface(Typeface.create("sans-serif-medium", isSelected ? Typeface.BOLD : Typeface.NORMAL));
            LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nLp.topMargin = UiHelper.dp(this, 7);
            tvName.setLayoutParams(nLp);
            col.addView(tvName);

            col.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    AppPrefs.setDynamicColors(SettingsActivity.this, false);
                    AppPrefs.setAccentPalette(SettingsActivity.this, spec.id);
                    IconManager.syncLauncherIcon(SettingsActivity.this);
                    renderSettings();
                }
            });

            gridRow.addView(col);
        }
        card.addView(gridRow);

        // Soft Divider
        card.addView(createSoftDivider(p));

        // --- D. App Logo Picker (Auto-match Accent or Manual Selection) ---
        final String logoChoice = AppPrefs.getLogoChoice(this);
        final boolean isAutoLogo = AppPrefs.LOGO_AUTO.equals(logoChoice);
        final IconManager.LogoSpec effectiveLogo = IconManager.getEffectiveLogoSpec(this);

        LinearLayout logoHdrRow = new LinearLayout(this);
        logoHdrRow.setOrientation(LinearLayout.HORIZONTAL);
        logoHdrRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout logoTitleCol = new LinearLayout(this);
        logoTitleCol.setOrientation(LinearLayout.VERTICAL);
        logoTitleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvLogoLbl = new TextView(this);
        tvLogoLbl.setText("App Logo");
        tvLogoLbl.setTextColor(p.textPrimary);
        tvLogoLbl.setTextSize(14.5f);
        tvLogoLbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        logoTitleCol.addView(tvLogoLbl);

        TextView tvLogoSub = new TextView(this);
        tvLogoSub.setText(isAutoLogo
                ? "Auto-matching theme (" + effectiveLogo.label + ")"
                : "Manual logo: " + effectiveLogo.label + " (home & in-app)");
        tvLogoSub.setTextColor(p.textMuted);
        tvLogoSub.setTextSize(12f);
        logoTitleCol.addView(tvLogoSub);
        logoHdrRow.addView(logoTitleCol);

        TextView chipAuto = UiHelper.createChip(this, "Auto", isAutoLogo);
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        acLp.leftMargin = UiHelper.dp(this, 8);
        chipAuto.setLayoutParams(acLp);
        chipAuto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppPrefs.setLogoChoice(SettingsActivity.this, AppPrefs.LOGO_AUTO);
                boolean switched = IconManager.syncLauncherIcon(SettingsActivity.this);
                renderSettings();
                IconManager.LogoSpec now = IconManager.getEffectiveLogoSpec(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this,
                        "App logo set to Auto (" + now.label + ")" + (switched ? " • Home icon updated" : ""),
                        Toast.LENGTH_SHORT).show();
            }
        });
        logoHdrRow.addView(chipAuto);
        card.addView(logoHdrRow);

        List<IconManager.LogoSpec> allLogos = IconManager.getAllLogos();
        for (int rowIdx = 0; rowIdx < allLogos.size(); rowIdx += 3) {
            LinearLayout lRow = new LinearLayout(this);
            lRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lrLp.topMargin = UiHelper.dp(this, rowIdx == 0 ? 12 : 10);
            lRow.setLayoutParams(lrLp);

            for (int colIdx = 0; colIdx < 3; colIdx++) {
                int idx = rowIdx + colIdx;
                if (idx >= allLogos.size()) {
                    View empty = new View(this);
                    empty.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                    lRow.addView(empty);
                    continue;
                }
                final IconManager.LogoSpec lSpec = allLogos.get(idx);
                final boolean selectedLogo = lSpec.id.equals(effectiveLogo.id);

                LinearLayout lCol = new LinearLayout(this);
                lCol.setOrientation(LinearLayout.VERTICAL);
                lCol.setGravity(Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams lcLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (colIdx < 2) {
                    lcLp.rightMargin = UiHelper.dp(this, 10);
                }
                lCol.setLayoutParams(lcLp);

                FrameLayout tile = new FrameLayout(this);
                tile.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 76)));
                GradientDrawable tileBg = new GradientDrawable();
                tileBg.setShape(GradientDrawable.RECTANGLE);
                tileBg.setCornerRadius(UiHelper.dp(this, 20));
                tileBg.setColor(selectedLogo ? p.primaryContainer : p.bgSurfaceAlt);
                if (selectedLogo) {
                    int outlineColor = p.dark ? Color.parseColor("#E9EFEA") : Color.parseColor("#161D18");
                    tileBg.setStroke(UiHelper.dp(this, 3), outlineColor);
                } else {
                    tileBg.setStroke(UiHelper.dp(this, 1), ThemeManager.withAlpha(p.textPrimary, 24));
                }
                tile.setBackground(tileBg);

                ImageView ivLogo = new ImageView(this);
                ivLogo.setImageResource(lSpec.previewDrawableRes);
                int lSize = UiHelper.dp(this, 48);
                tile.addView(ivLogo, new FrameLayout.LayoutParams(lSize, lSize, Gravity.CENTER));

                if (selectedLogo) {
                    addCheckBadge(tile, p);
                }
                lCol.addView(tile);

                TextView tvLName = new TextView(this);
                tvLName.setText(lSpec.label);
                tvLName.setTextSize(12f);
                tvLName.setGravity(Gravity.CENTER);
                tvLName.setTextColor(selectedLogo ? p.textPrimary : p.textSecondary);
                tvLName.setTypeface(Typeface.create("sans-serif-medium", selectedLogo ? Typeface.BOLD : Typeface.NORMAL));
                LinearLayout.LayoutParams lnLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lnLp.topMargin = UiHelper.dp(this, 6);
                tvLName.setLayoutParams(lnLp);
                lCol.addView(tvLName);

                lCol.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        AppPrefs.setLogoChoice(SettingsActivity.this, lSpec.id);
                        boolean switched = IconManager.syncLauncherIcon(SettingsActivity.this);
                        renderSettings();
                        Toast.makeText(SettingsActivity.this,
                                "Logo changed to " + lSpec.label + (switched ? " • Home icon updated" : ""),
                                Toast.LENGTH_SHORT).show();
                    }
                });
                lRow.addView(lCol);
            }
            card.addView(lRow);
        }

        return card;
    }

    private void addCheckBadge(FrameLayout container, ThemeManager.ThemePalette p) {
        FrameLayout checkBadge = new FrameLayout(this);
        int cbPx = UiHelper.dp(this, 22);
        FrameLayout.LayoutParams cbLp = new FrameLayout.LayoutParams(cbPx, cbPx, Gravity.TOP | Gravity.END);
        int margin = UiHelper.dp(this, 6);
        cbLp.setMargins(0, margin, margin, 0);
        GradientDrawable cbBg = new GradientDrawable();
        cbBg.setShape(GradientDrawable.OVAL);
        cbBg.setColor(p.dark ? Color.parseColor("#E9EFEA") : Color.parseColor("#161D18"));
        checkBadge.setBackground(cbBg);

        ImageView ivCheck = new ImageView(this);
        ivCheck.setImageResource(R.drawable.ic_check);
        ivCheck.setColorFilter(p.dark ? Color.parseColor("#161D18") : Color.WHITE);
        checkBadge.addView(ivCheck, new FrameLayout.LayoutParams(
                UiHelper.dp(this, 14), UiHelper.dp(this, 14), Gravity.CENTER));
        container.addView(checkBadge, cbLp);
    }

    private View buildStudyMethodInfoCard(ThemeManager.ThemePalette p) {
        LinearLayout card = UiHelper.createCard(this);
        StudyMethod.Preset activeMethod = StudyMethod.findById(AppPrefs.getDefaultMethodId(this));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvTitle.setText(activeMethod.title);
        tvTitle.setTextColor(p.textPrimary);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        top.addView(tvTitle);

        TextView lockPill = UiHelper.createPill(this, "Locked", p.primaryContainer, p.onPrimaryContainer);
        top.addView(lockPill);
        card.addView(top);

        TextView tvDesc = new TextView(this);
        tvDesc.setText("Best used for: " + activeMethod.bestUsedFor
                + "\nLocked from initial setup. Reinstall the app to choose a different method.");
        tvDesc.setTextColor(p.textSecondary);
        tvDesc.setTextSize(12.5f);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = UiHelper.dp(this, 6);
        tvDesc.setLayoutParams(dLp);
        card.addView(tvDesc);

        String examDate = AppPrefs.getExamDate(this);
        if (examDate != null) {
            TextView tvExam = new TextView(this);
            tvExam.setText("Target Exam Date: " + DateUtil.formatShortDate(examDate));
            tvExam.setTextColor(p.accentRevision);
            tvExam.setTextSize(12.5f);
            tvExam.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            eLp.topMargin = UiHelper.dp(this, 8);
            tvExam.setLayoutParams(eLp);
            card.addView(tvExam);
        }
        return card;
    }

    private View buildAboutCard(ThemeManager.ThemePalette p) {
        return UiHelper.createAboutCard(this, getAppVersionName(), AppPrefs.getDefaultMethodId(this));
    }

    private View createSoftDivider(ThemeManager.ThemePalette p) {
        View div = new View(this);
        div.setBackgroundColor(ThemeManager.withAlpha(p.textPrimary, p.dark ? 22 : 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 1));
        lp.topMargin = UiHelper.dp(this, 16);
        lp.bottomMargin = UiHelper.dp(this, 14);
        div.setLayoutParams(lp);
        return div;
    }

    private void styleM3Switch(Switch sw, ThemeManager.ThemePalette p) {
        int[][] states = new int[][] {
                new int[] {android.R.attr.state_checked},
                new int[] {}
        };
        int[] thumbColors = new int[] {
                p.onPrimary,
                p.textMuted
        };
        int[] trackColors = new int[] {
                p.primary,
                p.bgSurfaceAlt
        };
        sw.setThumbTintList(new ColorStateList(states, thumbColors));
        sw.setTrackTintList(new ColorStateList(states, trackColors));
    }

    private String getAppVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ex) {
            return "1.13";
        }
    }
}
