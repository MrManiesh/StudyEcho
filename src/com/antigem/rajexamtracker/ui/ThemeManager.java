package com.antigem.rajexamtracker.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.View;
import android.view.Window;

import com.antigem.rajexamtracker.data.AppPrefs;

import java.util.ArrayList;
import java.util.List;

/**
 * Material 3 Expressive theme, Light/Dark/System mode, Dynamic Colors, and Accent Palette manager.
 */
public final class ThemeManager {

    private ThemeManager() {}

    public static final class AccentSpec {
        public final String id;
        public final String shortLabel;
        public final String fullName;
        public final int swatchMain;
        public final int swatchPastel;

        public AccentSpec(String id, String shortLabel, String fullName, int swatchMain, int swatchPastel) {
            this.id = id;
            this.shortLabel = shortLabel;
            this.fullName = fullName;
            this.swatchMain = swatchMain;
            this.swatchPastel = swatchPastel;
        }
    }

    public static final class ThemePalette {
        public boolean dark;
        public boolean dynamicActive;
        public String themeMode;
        public String accentId;
        public String accentName;

        public int bgWindow;
        public int bgSurface;
        public int bgSurfaceAlt;
        public int bgNav;
        public int borderSubtle;

        public int textPrimary;
        public int textSecondary;
        public int textMuted;

        public int primary;
        public int onPrimary;
        public int primaryContainer;
        public int onPrimaryContainer;

        public int heroBg;
        public int heroIconBg;
        public int heroIconTint;
        public int heroBadgeBg;
        public int heroBadgeText;
        public int heroTitleColor;
        public int heroSubColor;

        public int accentRevision;
        public int accentRevisionSoft;
        public int accentSuccess;
        public int accentSuccessSoft;
        public int accentDanger;
        public int accentDangerSoft;
        public int navInactive;
        public int rippleColor;

        public int[] previewDots;
    }

    public static List<AccentSpec> getAccentSpecs() {
        List<AccentSpec> list = new ArrayList<>();
        list.add(new AccentSpec(
                AppPrefs.ACCENT_INDIGO,
                "Indigo",
                "Indigo Violet",
                Color.parseColor("#3F4E9E"),
                Color.parseColor("#DCE0FF")));
        list.add(new AccentSpec(
                AppPrefs.ACCENT_OCEAN,
                "Ocean",
                "Ocean Teal",
                Color.parseColor("#0E6178"),
                Color.parseColor("#B6EAFA")));
        list.add(new AccentSpec(
                AppPrefs.ACCENT_FOREST,
                "Forest",
                "Forest Emerald",
                Color.parseColor("#2D5A3C"),
                Color.parseColor("#A8E6B8")));
        list.add(new AccentSpec(
                AppPrefs.ACCENT_TERRACOTTA,
                "Terracotta",
                "Warm Terracotta",
                Color.parseColor("#98482B"),
                Color.parseColor("#FFDACE")));
        return list;
    }

    public static boolean isDarkMode(Context ctx) {
        String mode = AppPrefs.getThemeMode(ctx);
        if (AppPrefs.THEME_DARK.equals(mode)) {
            return true;
        }
        if (AppPrefs.THEME_LIGHT.equals(mode)) {
            return false;
        }
        int nightMask = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightMask == Configuration.UI_MODE_NIGHT_YES;
    }

    public static ThemePalette getPalette(Context ctx) {
        boolean dark = isDarkMode(ctx);
        String mode = AppPrefs.getThemeMode(ctx);
        String accentId = AppPrefs.getAccentPalette(ctx);
        boolean wantsDynamic = AppPrefs.isDynamicColors(ctx);

        if (wantsDynamic && Build.VERSION.SDK_INT >= 31) {
            ThemePalette dyn = tryBuildDynamicPalette(ctx, dark, mode, accentId);
            if (dyn != null) {
                return dyn;
            }
        }
        return buildPresetPalette(dark, mode, accentId);
    }

    private static ThemePalette buildPresetPalette(boolean dark, String mode, String accentId) {
        ThemePalette p = new ThemePalette();
        p.dark = dark;
        p.dynamicActive = false;
        p.themeMode = mode;
        p.accentId = accentId;

        if (!dark) {
            p.bgWindow = Color.parseColor("#F4F7F4");
            p.bgSurface = Color.parseColor("#EBF0EC");
            p.bgSurfaceAlt = Color.parseColor("#DFEAE1");
            p.bgNav = Color.parseColor("#FFFFFF");
            p.borderSubtle = Color.parseColor("#D5E0D7");

            p.textPrimary = Color.parseColor("#161D18");
            p.textSecondary = Color.parseColor("#414C44");
            p.textMuted = Color.parseColor("#6A766D");
            p.navInactive = Color.parseColor("#5D6960");

            p.accentRevision = Color.parseColor("#B45309");
            p.accentRevisionSoft = Color.parseColor("#FDE6C4");
            p.accentSuccess = Color.parseColor("#1B6D3D");
            p.accentSuccessSoft = Color.parseColor("#C6F0D2");
            p.accentDanger = Color.parseColor("#BA1A1A");
            p.accentDangerSoft = Color.parseColor("#FFDAD6");

            if (AppPrefs.ACCENT_INDIGO.equals(accentId)) {
                p.accentName = "Indigo Violet";
                p.bgWindow = Color.parseColor("#F4F5FA");
                p.bgSurface = Color.parseColor("#ECEEF6");
                p.bgSurfaceAlt = Color.parseColor("#E0E4F2");
                p.borderSubtle = Color.parseColor("#D5DAEC");
                p.textPrimary = Color.parseColor("#181B26");
                p.textSecondary = Color.parseColor("#434759");
                p.textMuted = Color.parseColor("#6C7185");
                p.primary = Color.parseColor("#3F4E9E");
                p.onPrimary = Color.parseColor("#FFFFFF");
                p.primaryContainer = Color.parseColor("#DCE0FF");
                p.onPrimaryContainer = Color.parseColor("#121D59");
                p.heroBg = Color.parseColor("#DCE0FF");
                p.heroIconBg = Color.parseColor("#3F4E9E");
                p.heroIconTint = Color.parseColor("#FFFFFF");
                p.heroBadgeBg = Color.parseColor("#FFFFFF");
                p.heroBadgeText = Color.parseColor("#2A367A");
                p.heroTitleColor = Color.parseColor("#121D59");
                p.heroSubColor = Color.parseColor("#313B74");
                p.previewDots = new int[] {
                        Color.parseColor("#3F4E9E"),
                        Color.parseColor("#6777D1"),
                        Color.parseColor("#9DA7F0"),
                        Color.parseColor("#FFFFFF")
                };
            } else if (AppPrefs.ACCENT_OCEAN.equals(accentId)) {
                p.accentName = "Ocean Teal";
                p.bgWindow = Color.parseColor("#F2F7F9");
                p.bgSurface = Color.parseColor("#E9F1F4");
                p.bgSurfaceAlt = Color.parseColor("#DBE7EC");
                p.borderSubtle = Color.parseColor("#CFDDE4");
                p.textPrimary = Color.parseColor("#141E22");
                p.textSecondary = Color.parseColor("#3D4B52");
                p.textMuted = Color.parseColor("#66767E");
                p.primary = Color.parseColor("#0E6178");
                p.onPrimary = Color.parseColor("#FFFFFF");
                p.primaryContainer = Color.parseColor("#B6EAFA");
                p.onPrimaryContainer = Color.parseColor("#002D3A");
                p.heroBg = Color.parseColor("#C2EEFC");
                p.heroIconBg = Color.parseColor("#0E6178");
                p.heroIconTint = Color.parseColor("#FFFFFF");
                p.heroBadgeBg = Color.parseColor("#FFFFFF");
                p.heroBadgeText = Color.parseColor("#094B5E");
                p.heroTitleColor = Color.parseColor("#002A36");
                p.heroSubColor = Color.parseColor("#1C4E5E");
                p.previewDots = new int[] {
                        Color.parseColor("#0E6178"),
                        Color.parseColor("#2988A3"),
                        Color.parseColor("#79CDE4"),
                        Color.parseColor("#FFFFFF")
                };
            } else if (AppPrefs.ACCENT_TERRACOTTA.equals(accentId)) {
                p.accentName = "Warm Terracotta";
                p.bgWindow = Color.parseColor("#F9F5F3");
                p.bgSurface = Color.parseColor("#F2EBE8");
                p.bgSurfaceAlt = Color.parseColor("#E8DDD8");
                p.borderSubtle = Color.parseColor("#DFD0CA");
                p.textPrimary = Color.parseColor("#241916");
                p.textSecondary = Color.parseColor("#53433E");
                p.textMuted = Color.parseColor("#7F6B65");
                p.primary = Color.parseColor("#98482B");
                p.onPrimary = Color.parseColor("#FFFFFF");
                p.primaryContainer = Color.parseColor("#FFDACE");
                p.onPrimaryContainer = Color.parseColor("#3B1204");
                p.heroBg = Color.parseColor("#FFDACE");
                p.heroIconBg = Color.parseColor("#98482B");
                p.heroIconTint = Color.parseColor("#FFFFFF");
                p.heroBadgeBg = Color.parseColor("#FFFFFF");
                p.heroBadgeText = Color.parseColor("#78341B");
                p.heroTitleColor = Color.parseColor("#3B1204");
                p.heroSubColor = Color.parseColor("#65301D");
                p.previewDots = new int[] {
                        Color.parseColor("#98482B"),
                        Color.parseColor("#C86D4C"),
                        Color.parseColor("#F4A88E"),
                        Color.parseColor("#FFFFFF")
                };
            } else {
                // Default: Forest Emerald (#F4F7F4 window, #EBF0EC surface, #2D5A3C primary, #A8E6B8 container)
                p.accentId = AppPrefs.ACCENT_FOREST;
                p.accentName = "Forest Emerald";
                p.primary = Color.parseColor("#2D5A3C");
                p.onPrimary = Color.parseColor("#FFFFFF");
                p.primaryContainer = Color.parseColor("#A8E6B8");
                p.onPrimaryContainer = Color.parseColor("#0D311A");
                p.heroBg = Color.parseColor("#BCECC8");
                p.heroIconBg = Color.parseColor("#2D5A3C");
                p.heroIconTint = Color.parseColor("#FFFFFF");
                p.heroBadgeBg = Color.parseColor("#FFFFFF");
                p.heroBadgeText = Color.parseColor("#20492E");
                p.heroTitleColor = Color.parseColor("#0D311A");
                p.heroSubColor = Color.parseColor("#234B31");
                p.previewDots = new int[] {
                        Color.parseColor("#2D5A3C"),
                        Color.parseColor("#4F8A62"),
                        Color.parseColor("#8ED5A2"),
                        Color.parseColor("#FFFFFF")
                };
            }
            p.rippleColor = withAlpha(p.primary, 36);
        } else {
            p.textPrimary = Color.parseColor("#E9EFEA");
            p.textSecondary = Color.parseColor("#C2CEC5");
            p.textMuted = Color.parseColor("#8C9A90");
            p.navInactive = Color.parseColor("#95A399");

            p.accentRevision = Color.parseColor("#FBBF24");
            p.accentRevisionSoft = Color.parseColor("#3D2B08");
            p.accentSuccess = Color.parseColor("#6EE7A0");
            p.accentSuccessSoft = Color.parseColor("#113A24");
            p.accentDanger = Color.parseColor("#FFB4AB");
            p.accentDangerSoft = Color.parseColor("#541313");

            if (AppPrefs.ACCENT_INDIGO.equals(accentId)) {
                p.accentName = "Indigo Violet";
                p.bgWindow = Color.parseColor("#10121B");
                p.bgSurface = Color.parseColor("#1A1D2B");
                p.bgSurfaceAlt = Color.parseColor("#24283A");
                p.bgNav = Color.parseColor("#1E2233");
                p.borderSubtle = Color.parseColor("#2F354B");
                p.textPrimary = Color.parseColor("#EAECF6");
                p.textSecondary = Color.parseColor("#C5C9DC");
                p.textMuted = Color.parseColor("#8E94AD");
                p.primary = Color.parseColor("#B8C1FF");
                p.onPrimary = Color.parseColor("#1A2464");
                p.primaryContainer = Color.parseColor("#2D3A82");
                p.onPrimaryContainer = Color.parseColor("#DCE0FF");
                p.heroBg = Color.parseColor("#252E62");
                p.heroIconBg = Color.parseColor("#B8C1FF");
                p.heroIconTint = Color.parseColor("#1A2464");
                p.heroBadgeBg = Color.parseColor("#15192E");
                p.heroBadgeText = Color.parseColor("#DCE0FF");
                p.heroTitleColor = Color.parseColor("#F1F3FF");
                p.heroSubColor = Color.parseColor("#CBD1F5");
                p.previewDots = new int[] {
                        Color.parseColor("#B8C1FF"),
                        Color.parseColor("#7D8AE6"),
                        Color.parseColor("#4755AA"),
                        Color.parseColor("#DCE0FF")
                };
            } else if (AppPrefs.ACCENT_OCEAN.equals(accentId)) {
                p.accentName = "Ocean Teal";
                p.bgWindow = Color.parseColor("#0D1518");
                p.bgSurface = Color.parseColor("#162126");
                p.bgSurfaceAlt = Color.parseColor("#202E34");
                p.bgNav = Color.parseColor("#19262C");
                p.borderSubtle = Color.parseColor("#2A3B43");
                p.textPrimary = Color.parseColor("#E5EFF3");
                p.textSecondary = Color.parseColor("#BDD0D8");
                p.textMuted = Color.parseColor("#869EA8");
                p.primary = Color.parseColor("#7AD4EE");
                p.onPrimary = Color.parseColor("#003544");
                p.primaryContainer = Color.parseColor("#004E63");
                p.onPrimaryContainer = Color.parseColor("#B6EAFA");
                p.heroBg = Color.parseColor("#123C4B");
                p.heroIconBg = Color.parseColor("#7AD4EE");
                p.heroIconTint = Color.parseColor("#003544");
                p.heroBadgeBg = Color.parseColor("#0C242D");
                p.heroBadgeText = Color.parseColor("#C2EEFC");
                p.heroTitleColor = Color.parseColor("#E8F8FE");
                p.heroSubColor = Color.parseColor("#BFEAF8");
                p.previewDots = new int[] {
                        Color.parseColor("#7AD4EE"),
                        Color.parseColor("#40A7C4"),
                        Color.parseColor("#176C85"),
                        Color.parseColor("#B6EAFA")
                };
            } else if (AppPrefs.ACCENT_TERRACOTTA.equals(accentId)) {
                p.accentName = "Warm Terracotta";
                p.bgWindow = Color.parseColor("#191210");
                p.bgSurface = Color.parseColor("#251B18");
                p.bgSurfaceAlt = Color.parseColor("#332521");
                p.bgNav = Color.parseColor("#2A1E1B");
                p.borderSubtle = Color.parseColor("#43322D");
                p.textPrimary = Color.parseColor("#F5ECE9");
                p.textSecondary = Color.parseColor("#D6C3BD");
                p.textMuted = Color.parseColor("#A38C85");
                p.primary = Color.parseColor("#FFB59C");
                p.onPrimary = Color.parseColor("#591E08");
                p.primaryContainer = Color.parseColor("#76331B");
                p.onPrimaryContainer = Color.parseColor("#FFDACE");
                p.heroBg = Color.parseColor("#502617");
                p.heroIconBg = Color.parseColor("#FFB59C");
                p.heroIconTint = Color.parseColor("#591E08");
                p.heroBadgeBg = Color.parseColor("#2C160F");
                p.heroBadgeText = Color.parseColor("#FFDACE");
                p.heroTitleColor = Color.parseColor("#FFF0EB");
                p.heroSubColor = Color.parseColor("#F3CFC2");
                p.previewDots = new int[] {
                        Color.parseColor("#FFB59C"),
                        Color.parseColor("#DB8568"),
                        Color.parseColor("#98482B"),
                        Color.parseColor("#FFDACE")
                };
            } else {
                p.accentId = AppPrefs.ACCENT_FOREST;
                p.accentName = "Forest Emerald";
                p.bgWindow = Color.parseColor("#0F1511");
                p.bgSurface = Color.parseColor("#17201A");
                p.bgSurfaceAlt = Color.parseColor("#212D25");
                p.bgNav = Color.parseColor("#1B261F");
                p.borderSubtle = Color.parseColor("#2D3D32");
                p.primary = Color.parseColor("#8CD4A0");
                p.onPrimary = Color.parseColor("#0A371A");
                p.primaryContainer = Color.parseColor("#1B4B2B");
                p.onPrimaryContainer = Color.parseColor("#A8E6B8");
                p.heroBg = Color.parseColor("#1B3F28");
                p.heroIconBg = Color.parseColor("#8CD4A0");
                p.heroIconTint = Color.parseColor("#0A371A");
                p.heroBadgeBg = Color.parseColor("#112619");
                p.heroBadgeText = Color.parseColor("#BBEFC7");
                p.heroTitleColor = Color.parseColor("#E9F9ED");
                p.heroSubColor = Color.parseColor("#BEE6C8");
                p.previewDots = new int[] {
                        Color.parseColor("#8CD4A0"),
                        Color.parseColor("#54A86F"),
                        Color.parseColor("#2D5A3C"),
                        Color.parseColor("#A8E6B8")
                };
            }
            p.rippleColor = withAlpha(p.primary, 48);
        }
        return p;
    }

    private static ThemePalette tryBuildDynamicPalette(Context ctx, boolean dark, String mode, String fallbackAccentId) {
        try {
            ThemePalette p = buildPresetPalette(dark, mode, fallbackAccentId);
            int acc600 = ctx.getColor(android.R.color.system_accent1_600);
            int acc200 = ctx.getColor(android.R.color.system_accent1_200);
            int acc100 = ctx.getColor(android.R.color.system_accent1_100);
            int acc700 = ctx.getColor(android.R.color.system_accent1_700);
            int acc800 = ctx.getColor(android.R.color.system_accent1_800);
            int acc900 = ctx.getColor(android.R.color.system_accent1_900);
            int acc300 = ctx.getColor(android.R.color.system_accent1_300);
            int acc400 = ctx.getColor(android.R.color.system_accent1_400);
            int neu10 = ctx.getColor(android.R.color.system_neutral1_10);
            int neu50 = ctx.getColor(android.R.color.system_neutral1_50);
            int neu100 = ctx.getColor(android.R.color.system_neutral1_100);
            int neu200 = ctx.getColor(android.R.color.system_neutral1_200);
            int neu800 = ctx.getColor(android.R.color.system_neutral1_800);
            int neu900 = ctx.getColor(android.R.color.system_neutral1_900);
            int sec100 = ctx.getColor(android.R.color.system_neutral2_100);
            int sec800 = ctx.getColor(android.R.color.system_neutral2_800);

            p.dynamicActive = true;
            p.accentName = "Dynamic Material You";
            if (!dark) {
                p.bgWindow = neu10;
                p.bgSurface = sec100;
                p.bgSurfaceAlt = neu100;
                p.bgNav = Color.parseColor("#FFFFFF");
                p.borderSubtle = neu200;
                p.primary = acc600;
                p.onPrimary = Color.parseColor("#FFFFFF");
                p.primaryContainer = acc100;
                p.onPrimaryContainer = acc900;
                p.heroBg = acc100;
                p.heroIconBg = acc600;
                p.heroIconTint = Color.parseColor("#FFFFFF");
                p.heroBadgeBg = Color.parseColor("#FFFFFF");
                p.heroBadgeText = acc800;
                p.heroTitleColor = acc900;
                p.heroSubColor = acc700;
                p.previewDots = new int[] {acc600, acc400, acc200, neu50};
            } else {
                p.bgWindow = neu900;
                p.bgSurface = sec800;
                p.bgSurfaceAlt = neu800;
                p.bgNav = sec800;
                p.borderSubtle = neu800;
                p.primary = acc200;
                p.onPrimary = acc900;
                p.primaryContainer = acc700;
                p.onPrimaryContainer = acc100;
                p.heroBg = acc800;
                p.heroIconBg = acc200;
                p.heroIconTint = acc900;
                p.heroBadgeBg = acc900;
                p.heroBadgeText = acc100;
                p.heroTitleColor = acc100;
                p.heroSubColor = acc200;
                p.previewDots = new int[] {acc200, acc300, acc600, acc100};
            }
            p.rippleColor = withAlpha(p.primary, dark ? 48 : 36);
            return p;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void applyActivityChrome(Activity act, ThemePalette p) {
        Window window = act.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(p.bgWindow));
        window.setStatusBarColor(p.bgWindow);
        window.setNavigationBarColor(p.bgWindow);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (!p.dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
    }

    public static int getDialogThemeRes(Context ctx) {
        return isDarkMode(ctx)
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static GradientDrawable roundRect(int fillColor, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    public static GradientDrawable roundRectStroke(int fillColor, float radiusPx, int strokeWidthPx, int strokeColor) {
        GradientDrawable gd = roundRect(fillColor, radiusPx);
        if (strokeWidthPx > 0) {
            gd.setStroke(strokeWidthPx, strokeColor);
        }
        return gd;
    }

    public static RippleDrawable rippleRoundRect(int fillColor, int rippleColor, float radiusPx) {
        GradientDrawable content = roundRect(fillColor, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, content);
    }
}
