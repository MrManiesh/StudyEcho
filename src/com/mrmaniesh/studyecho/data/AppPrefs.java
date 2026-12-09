package com.mrmaniesh.studyecho.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.mrmaniesh.studyecho.logic.StudyMethod;

/**
 * SharedPreferences storage for first-launch onboarding state, active study method, and exam date.
 */
public final class AppPrefs {

    private static final String PREF_NAME = "studyecho_prefs";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_DEFAULT_METHOD = "default_method_id";
    private static final String KEY_EXAM_DATE = "exam_date";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_ACCENT_PALETTE = "accent_palette";
    private static final String KEY_DYNAMIC_COLORS = "dynamic_colors";
    private static final String KEY_LAST_BACKUP_AT = "last_backup_at";
    private static final String KEY_LOGO_CHOICE = "logo_choice";

    public static final String LOGO_AUTO = "auto";
    public static final String LOGO_FOREST = "forest";
    public static final String LOGO_INDIGO = "indigo";
    public static final String LOGO_OCEAN = "ocean";
    public static final String LOGO_TERRACOTTA = "terracotta";
    public static final String LOGO_MIDNIGHT = "midnight";
    public static final String LOGO_CLASSIC = "classic";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    public static final String ACCENT_FOREST = "forest";
    public static final String ACCENT_INDIGO = "indigo";
    public static final String ACCENT_OCEAN = "ocean";
    public static final String ACCENT_TERRACOTTA = "terracotta";

    private AppPrefs() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isOnboardingDone(Context ctx) {
        return prefs(ctx).getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public static void setOnboardingDone(Context ctx, boolean done) {
        prefs(ctx).edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public static String getDefaultMethodId(Context ctx) {
        String id = prefs(ctx).getString(KEY_DEFAULT_METHOD, StudyMethod.ID_EXPANDED);
        return StudyMethod.findById(id).id;
    }

    public static void setDefaultMethodId(Context ctx, String methodId) {
        String safe = StudyMethod.findById(methodId).id;
        prefs(ctx).edit().putString(KEY_DEFAULT_METHOD, safe).apply();
    }

    public static String getExamDate(Context ctx) {
        String val = prefs(ctx).getString(KEY_EXAM_DATE, "");
        return (val != null && !val.trim().isEmpty()) ? val.trim() : null;
    }

    public static void setExamDate(Context ctx, String isoDateOrNull) {
        SharedPreferences.Editor ed = prefs(ctx).edit();
        if (isoDateOrNull == null || isoDateOrNull.trim().isEmpty()) {
            ed.remove(KEY_EXAM_DATE);
        } else {
            ed.putString(KEY_EXAM_DATE, isoDateOrNull.trim());
        }
        ed.apply();
    }

    public static String getThemeMode(Context ctx) {
        String mode = prefs(ctx).getString(KEY_THEME_MODE, THEME_SYSTEM);
        if (THEME_LIGHT.equals(mode) || THEME_DARK.equals(mode)) {
            return mode;
        }
        return THEME_SYSTEM;
    }

    public static void setThemeMode(Context ctx, String mode) {
        String safe = THEME_SYSTEM;
        if (THEME_LIGHT.equals(mode) || THEME_DARK.equals(mode)) {
            safe = mode;
        }
        prefs(ctx).edit().putString(KEY_THEME_MODE, safe).apply();
    }

    public static String getAccentPalette(Context ctx) {
        String id = prefs(ctx).getString(KEY_ACCENT_PALETTE, ACCENT_FOREST);
        if (ACCENT_INDIGO.equals(id) || ACCENT_OCEAN.equals(id) || ACCENT_TERRACOTTA.equals(id)) {
            return id;
        }
        return ACCENT_FOREST;
    }

    public static void setAccentPalette(Context ctx, String accentId) {
        String safe = ACCENT_FOREST;
        if (ACCENT_INDIGO.equals(accentId) || ACCENT_OCEAN.equals(accentId) || ACCENT_TERRACOTTA.equals(accentId)) {
            safe = accentId;
        }
        prefs(ctx).edit().putString(KEY_ACCENT_PALETTE, safe).apply();
    }

    public static boolean isDynamicColors(Context ctx) {
        return prefs(ctx).getBoolean(KEY_DYNAMIC_COLORS, false);
    }

    public static void setDynamicColors(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_DYNAMIC_COLORS, enabled).apply();
    }

    public static String getLastBackupAt(Context ctx) {
        String val = prefs(ctx).getString(KEY_LAST_BACKUP_AT, "");
        return (val != null && !val.trim().isEmpty()) ? val.trim() : null;
    }

    public static void setLastBackupAt(Context ctx, String dateIso) {
        prefs(ctx).edit().putString(KEY_LAST_BACKUP_AT, dateIso == null ? "" : dateIso.trim()).apply();
    }

    public static String getLogoChoice(Context ctx) {
        String val = prefs(ctx).getString(KEY_LOGO_CHOICE, LOGO_AUTO);
        if (LOGO_FOREST.equals(val) || LOGO_INDIGO.equals(val) || LOGO_OCEAN.equals(val)
                || LOGO_TERRACOTTA.equals(val) || LOGO_MIDNIGHT.equals(val) || LOGO_CLASSIC.equals(val)) {
            return val;
        }
        return LOGO_AUTO;
    }

    public static void setLogoChoice(Context ctx, String choice) {
        String safe = LOGO_AUTO;
        if (LOGO_FOREST.equals(choice) || LOGO_INDIGO.equals(choice) || LOGO_OCEAN.equals(choice)
                || LOGO_TERRACOTTA.equals(choice) || LOGO_MIDNIGHT.equals(choice) || LOGO_CLASSIC.equals(choice)) {
            safe = choice;
        }
        prefs(ctx).edit().putString(KEY_LOGO_CHOICE, safe).apply();
    }
}
