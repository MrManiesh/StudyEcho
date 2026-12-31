package com.mrmaniesh.studyecho.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import com.mrmaniesh.studyecho.MainActivity;
import com.mrmaniesh.studyecho.R;
import com.mrmaniesh.studyecho.data.TrackerRepository;
import com.mrmaniesh.studyecho.logic.DateUtil;
import com.mrmaniesh.studyecho.logic.FormatUtil;
import com.mrmaniesh.studyecho.logic.RevisionScheduler;
import com.mrmaniesh.studyecho.model.BookDailySummary;
import com.mrmaniesh.studyecho.model.RevisionTask;
import com.mrmaniesh.studyecho.ui.ThemeManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Home-screen AppWidget synced with Expressive theme palette and quick + Log action.
 */
public class TodayWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_QUICK_LOG = "com.mrmaniesh.studyecho.ACTION_QUICK_LOG";

    public static void requestUpdateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        if (mgr == null) {
            return;
        }
        ComponentName cn = new ComponentName(context, TodayWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        if (ids != null && ids.length > 0) {
            for (int appWidgetId : ids) {
                updateAppWidget(context, mgr, appWidgetId);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    private static void updateAppWidget(Context context, AppWidgetManager mgr, int appWidgetId) {
        TrackerRepository repo = new TrackerRepository(context);
        ThemeManager.ThemePalette p = ThemeManager.getPalette(context);
        String todayIso = DateUtil.todayIso();

        List<RevisionTask> dueTasks = repo.getDueOrOverdueTasks(todayIso);
        List<BookDailySummary> summaries = repo.getBookSummaries(todayIso, false);

        int studyMin = 0;
        int revMin = 0;
        List<String> lines = new ArrayList<>();
        for (RevisionTask t : dueTasks) {
            String stageLabel = RevisionScheduler.getStageLabel(t.revision);
            String tag = t.status == RevisionScheduler.DueStatus.OVERDUE ? "Overdue" : "Today";
            lines.add("• " + t.session.topic + " (" + stageLabel + " • " + tag + ")");
        }
        for (BookDailySummary bs : summaries) {
            studyMin += bs.studyMinutes;
            revMin += bs.revisionMinutes;
            if (bs.studyMinutes < bs.book.dailyGoalMinutes) {
                int left = bs.book.dailyGoalMinutes - bs.studyMinutes;
                lines.add("○ " + bs.book.name + ": " + FormatUtil.formatMinutes(left) + " left today");
            }
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today);

        // Apply live Material 3 Expressive theme palette colors
        views.setInt(R.id.widget_bg, "setColorFilter", p.bgSurface);
        views.setTextColor(R.id.widget_title, p.textPrimary);
        views.setTextColor(R.id.widget_summary, p.textSecondary);
        views.setTextColor(R.id.widget_more, p.primary);

        views.setInt(R.id.widget_btn_log_bg, "setColorFilter", p.primary);
        views.setTextColor(R.id.widget_btn_log_text, p.onPrimary);

        views.setTextViewText(R.id.widget_summary,
                "Studied: " + FormatUtil.formatMinutes(studyMin)
                        + "  •  Revised: " + FormatUtil.formatMinutes(revMin));

        int dueCount = dueTasks.size();
        if (dueCount > 0) {
            views.setTextViewText(R.id.widget_badge, dueCount + " rev due");
            views.setTextColor(R.id.widget_badge, p.accentDanger);
            views.setInt(R.id.widget_badge_bg, "setColorFilter", p.accentDangerSoft);
        } else {
            views.setTextViewText(R.id.widget_badge, "Revs clear ✓");
            views.setTextColor(R.id.widget_badge, p.accentSuccess);
            views.setInt(R.id.widget_badge_bg, "setColorFilter", p.accentSuccessSoft);
        }

        int[] rowIds = {R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3};
        for (int rowId : rowIds) {
            views.setTextColor(rowId, p.textPrimary);
        }

        if (lines.isEmpty()) {
            views.setTextViewText(R.id.widget_item_1, "All today's revisions & book goals completed ✓");
            views.setViewVisibility(R.id.widget_item_1, View.VISIBLE);
            views.setViewVisibility(R.id.widget_item_2, View.GONE);
            views.setViewVisibility(R.id.widget_item_3, View.GONE);
            views.setViewVisibility(R.id.widget_more, View.GONE);
        } else {
            for (int i = 0; i < rowIds.length; i++) {
                if (i < lines.size()) {
                    views.setTextViewText(rowIds[i], lines.get(i));
                    views.setViewVisibility(rowIds[i], View.VISIBLE);
                } else {
                    views.setViewVisibility(rowIds[i], View.GONE);
                }
            }
            if (lines.size() > 3) {
                views.setTextViewText(R.id.widget_more, "+" + (lines.size() - 3) + " more — tap to open");
                views.setViewVisibility(R.id.widget_more, View.VISIBLE);
            } else {
                views.setViewVisibility(R.id.widget_more, View.GONE);
            }
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                context, 100, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, openPi);

        Intent quickLogIntent = new Intent(context, MainActivity.class);
        quickLogIntent.setAction(ACTION_QUICK_LOG);
        quickLogIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent quickLogPi = PendingIntent.getActivity(
                context, 101, quickLogIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_btn_log, quickLogPi);

        mgr.updateAppWidget(appWidgetId, views);
    }
}
