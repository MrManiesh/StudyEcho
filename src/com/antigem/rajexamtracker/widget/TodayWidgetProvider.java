package com.antigem.rajexamtracker.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import com.antigem.rajexamtracker.MainActivity;
import com.antigem.rajexamtracker.R;
import com.antigem.rajexamtracker.data.TrackerRepository;
import com.antigem.rajexamtracker.logic.DateUtil;
import com.antigem.rajexamtracker.logic.FormatUtil;
import com.antigem.rajexamtracker.logic.RevisionScheduler;
import com.antigem.rajexamtracker.model.BookDailySummary;
import com.antigem.rajexamtracker.model.RevisionTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Home-screen AppWidget showing Today's pending 1-3-7-21-45 revisions and must-follow goals.
 */
public class TodayWidgetProvider extends AppWidgetProvider {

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
        String todayIso = DateUtil.todayIso();

        List<RevisionTask> dueTasks = repo.getDueOrOverdueTasks(todayIso);
        List<BookDailySummary> summaries = repo.getBookSummaries(todayIso, false);

        int studyMin = 0;
        int revMin = 0;
        List<String> lines = new ArrayList<>();
        for (RevisionTask t : dueTasks) {
            String stageLabel = RevisionScheduler.getStageLabel(t.revision.stage);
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
        views.setTextViewText(R.id.widget_summary,
                "Studied: " + FormatUtil.formatMinutes(studyMin)
                        + "  •  Revised: " + FormatUtil.formatMinutes(revMin));

        int dueCount = dueTasks.size();
        if (dueCount > 0) {
            views.setTextViewText(R.id.widget_badge, dueCount + " rev due");
            views.setTextColor(R.id.widget_badge, context.getColor(R.color.accent_danger));
            views.setInt(R.id.widget_badge, "setBackgroundResource", R.drawable.bg_widget_badge_due);
        } else {
            views.setTextViewText(R.id.widget_badge, "Revs clear ✓");
            views.setTextColor(R.id.widget_badge, context.getColor(R.color.accent_success));
            views.setInt(R.id.widget_badge, "setBackgroundResource", R.drawable.bg_widget_badge_clear);
        }

        int[] rowIds = {R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3};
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

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pi);

        mgr.updateAppWidget(appWidgetId, views);
    }
}
