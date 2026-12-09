package com.mrmaniesh.studyecho.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import com.mrmaniesh.studyecho.R;
import com.mrmaniesh.studyecho.data.AppPrefs;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages themed in-app logos and Android home-screen launcher icon switching via activity-alias.
 */
public final class IconManager {

    private IconManager() {}

    public static final class LogoSpec {
        public final String id;
        public final String label;
        public final String aliasRelativeName;
        public final int previewDrawableRes;

        public LogoSpec(String id, String label, String aliasRelativeName, int previewDrawableRes) {
            this.id = id;
            this.label = label;
            this.aliasRelativeName = aliasRelativeName;
            this.previewDrawableRes = previewDrawableRes;
        }
    }

    public static List<LogoSpec> getAllLogos() {
        List<LogoSpec> list = new ArrayList<>(6);
        list.add(new LogoSpec(AppPrefs.LOGO_FOREST, "Forest", ".LauncherForest", R.drawable.logo_forest));
        list.add(new LogoSpec(AppPrefs.LOGO_INDIGO, "Indigo", ".LauncherIndigo", R.drawable.logo_indigo));
        list.add(new LogoSpec(AppPrefs.LOGO_OCEAN, "Ocean", ".LauncherOcean", R.drawable.logo_ocean));
        list.add(new LogoSpec(AppPrefs.LOGO_TERRACOTTA, "Terracotta", ".LauncherTerracotta", R.drawable.logo_terracotta));
        list.add(new LogoSpec(AppPrefs.LOGO_MIDNIGHT, "Midnight", ".LauncherMidnight", R.drawable.logo_midnight));
        list.add(new LogoSpec(AppPrefs.LOGO_CLASSIC, "Classic", ".LauncherClassic", R.drawable.logo_classic));
        return list;
    }

    public static LogoSpec findById(String id) {
        for (LogoSpec spec : getAllLogos()) {
            if (spec.id.equals(id)) {
                return spec;
            }
        }
        return getAllLogos().get(0);
    }

    public static String resolveEffectiveLogoId(Context ctx) {
        String choice = AppPrefs.getLogoChoice(ctx);
        if (!AppPrefs.LOGO_AUTO.equals(choice)) {
            return findById(choice).id;
        }
        String accent = AppPrefs.getAccentPalette(ctx);
        return findById(accent).id;
    }

    public static LogoSpec getEffectiveLogoSpec(Context ctx) {
        return findById(resolveEffectiveLogoId(ctx));
    }

    /**
     * Enables the resolved launcher alias first, then disables other aliases cleanly without killing the app.
     * Returns true if the home-screen launcher component actually changed.
     */
    public static boolean syncLauncherIcon(Context ctx) {
        try {
            PackageManager pm = ctx.getApplicationContext().getPackageManager();
            String pkg = ctx.getApplicationContext().getPackageName();
            LogoSpec target = getEffectiveLogoSpec(ctx);
            List<LogoSpec> all = getAllLogos();

            boolean needsUpdate = false;
            for (LogoSpec spec : all) {
                ComponentName cn = new ComponentName(pkg, pkg + spec.aliasRelativeName);
                int state = pm.getComponentEnabledSetting(cn);
                boolean enabledNow;
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    enabledNow = true;
                } else if (state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    enabledNow = false;
                } else {
                    enabledNow = AppPrefs.LOGO_FOREST.equals(spec.id);
                }
                boolean shouldEnable = spec.id.equals(target.id);
                if (enabledNow != shouldEnable) {
                    needsUpdate = true;
                    break;
                }
            }
            if (!needsUpdate) {
                return false;
            }

            // Enable target FIRST so a launcher alias is always active
            ComponentName targetCn = new ComponentName(pkg, pkg + target.aliasRelativeName);
            pm.setComponentEnabledSetting(
                    targetCn,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);

            for (LogoSpec spec : all) {
                if (!spec.id.equals(target.id)) {
                    ComponentName otherCn = new ComponentName(pkg, pkg + spec.aliasRelativeName);
                    pm.setComponentEnabledSetting(
                            otherCn,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP);
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
