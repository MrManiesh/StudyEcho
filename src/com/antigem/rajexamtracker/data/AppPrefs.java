package com.antigem.rajexamtracker.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.antigem.rajexamtracker.logic.StudyMethod;

/**
 * SharedPreferences storage for first-launch onboarding state, active study method, and exam date.
 */
public final class AppPrefs {

    private static final String PREF_NAME = "studyecho_prefs";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_DEFAULT_METHOD = "default_method_id";
    private static final String KEY_EXAM_DATE = "exam_date";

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
}
