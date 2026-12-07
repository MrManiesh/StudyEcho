package com.antigem.rajexamtracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.antigem.rajexamtracker.data.AppPrefs;
import com.antigem.rajexamtracker.data.TrackerRepository;
import com.antigem.rajexamtracker.logic.BackupJsonCodec;
import com.antigem.rajexamtracker.logic.DateUtil;
import com.antigem.rajexamtracker.logic.FormatUtil;
import com.antigem.rajexamtracker.logic.RevisionScheduler;
import com.antigem.rajexamtracker.logic.StudyMethod;
import com.antigem.rajexamtracker.model.Book;
import com.antigem.rajexamtracker.model.BookDailySummary;
import com.antigem.rajexamtracker.model.DayTotal;
import com.antigem.rajexamtracker.model.OverallStats;
import com.antigem.rajexamtracker.model.RevisionLog;
import com.antigem.rajexamtracker.model.RevisionTask;
import com.antigem.rajexamtracker.model.SessionRevision;
import com.antigem.rajexamtracker.model.StudySession;
import com.antigem.rajexamtracker.ui.StudyBarChartView;
import com.antigem.rajexamtracker.ui.ThemeManager;
import com.antigem.rajexamtracker.ui.UiHelper;
import com.antigem.rajexamtracker.widget.TodayWidgetProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Single-activity controller for StudyEcho (multi-method spaced-repetition study tracker).
 */
public class MainActivity extends Activity {

    private static final int TAB_TODAY = 0;
    private static final int TAB_REVISIONS = 1;
    private static final int TAB_BOOKS = 2;
    private static final int TAB_STATS = 3;

    private static final int REV_FILTER_DUE = 0;
    private static final int REV_FILTER_UPCOMING = 1;
    private static final int REV_FILTER_PENDING = 2;
    private static final int REV_FILTER_DONE = 3;

    private static final int REQ_EXPORT_JSON = 1001;
    private static final int REQ_RESTORE_JSON = 1002;
    private static final int MAX_BACKUP_BYTES = 10 * 1024 * 1024;

    private static final String STATE_TAB = "state_tab";
    private static final String STATE_DATE = "state_date";
    private static final String STATE_REV_FILTER = "state_rev_filter";
    private static final String STATE_REV_BOOK = "state_rev_book";

    private static final String[] BOOK_CATEGORIES = {
        "General Studies", "Mathematics / Quant", "Reasoning", "Computer / IT",
        "Core Subject", "Current Affairs", "Mock Test / PYQ", "Other"
    };

    private TrackerRepository repo;
    private ThemeManager.ThemePalette activePalette;
    private int currentTab = TAB_TODAY;
    private String selectedDateIso;
    private int revStatusFilter = REV_FILTER_DUE;
    private long revBookFilterId = -1L;
    private boolean showArchivedBooks = false;

    private View mainRoot;
    private LinearLayout tabContentContainer;
    private TextView tvAppTitle;
    private TextView tvAppSubtitle;
    private TextView tvStreakBadge;
    private ImageView btnHeaderBackup;
    private ImageView btnHeaderSettings;
    private TextView tvNavRevBadge;
    private LinearLayout fabLogStudy;
    private ImageView ivFabIcon;
    private TextView tvFabLabel;
    private LinearLayout bottomNavPill;

    private final View[] navPills = new View[4];
    private final ImageView[] navIcons = new ImageView[4];
    private final TextView[] navLabels = new TextView[4];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AppPrefs.isOnboardingDone(this)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        repo = new TrackerRepository(this);
        selectedDateIso = DateUtil.todayIso();

        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt(STATE_TAB, TAB_TODAY);
            selectedDateIso = savedInstanceState.getString(STATE_DATE, selectedDateIso);
            revStatusFilter = savedInstanceState.getInt(STATE_REV_FILTER, REV_FILTER_DUE);
            revBookFilterId = savedInstanceState.getLong(STATE_REV_BOOK, -1L);
        }

        bindViews();
        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repo != null) {
            refreshUi();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
        outState.putString(STATE_DATE, selectedDateIso);
        outState.putInt(STATE_REV_FILTER, revStatusFilter);
        outState.putLong(STATE_REV_BOOK, revBookFilterId);
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.main_root);
        tabContentContainer = findViewById(R.id.tab_content_container);
        tvAppTitle = findViewById(R.id.tv_app_title);
        tvAppSubtitle = findViewById(R.id.tv_app_subtitle);
        tvStreakBadge = findViewById(R.id.tv_streak_badge);
        btnHeaderBackup = findViewById(R.id.btn_header_backup);
        btnHeaderSettings = findViewById(R.id.btn_header_settings);
        tvNavRevBadge = findViewById(R.id.tv_nav_rev_badge);
        fabLogStudy = findViewById(R.id.fab_log_study);
        ivFabIcon = findViewById(R.id.iv_fab_icon);
        tvFabLabel = findViewById(R.id.tv_fab_label);
        bottomNavPill = findViewById(R.id.bottom_nav_pill);

        navPills[0] = findViewById(R.id.nav_pill_today);
        navPills[1] = findViewById(R.id.nav_pill_revisions);
        navPills[2] = findViewById(R.id.nav_pill_books);
        navPills[3] = findViewById(R.id.nav_pill_stats);

        navIcons[0] = findViewById(R.id.iv_nav_today);
        navIcons[1] = findViewById(R.id.iv_nav_revisions);
        navIcons[2] = findViewById(R.id.iv_nav_books);
        navIcons[3] = findViewById(R.id.iv_nav_stats);

        navLabels[0] = findViewById(R.id.tv_nav_today);
        navLabels[1] = findViewById(R.id.tv_nav_revisions);
        navLabels[2] = findViewById(R.id.tv_nav_books);
        navLabels[3] = findViewById(R.id.tv_nav_stats);

        findViewById(R.id.nav_today).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_TODAY);
            }
        });
        findViewById(R.id.nav_revisions).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_REVISIONS);
            }
        });
        findViewById(R.id.nav_books).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_BOOKS);
            }
        });
        findViewById(R.id.nav_stats).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_STATS);
            }
        });

        fabLogStudy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentTab == TAB_BOOKS) {
                    showBookEditorDialog(null);
                } else {
                    showLogStudyDialog(null, -1L, selectedDateIso);
                }
            }
        });

        btnHeaderBackup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBackupRestoreDialog();
            }
        });

        btnHeaderSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    private void switchTab(int tab) {
        if (currentTab != tab) {
            currentTab = tab;
            refreshUi();
        }
    }

    private void refreshUi() {
        activePalette = ThemeManager.getPalette(this);
        ThemeManager.applyActivityChrome(this, activePalette);

        mainRoot.setBackgroundColor(activePalette.bgWindow);
        tvAppTitle.setTextColor(activePalette.textPrimary);
        tvAppSubtitle.setTextColor(activePalette.textMuted);

        tvStreakBadge.setBackground(ThemeManager.roundRect(activePalette.accentRevisionSoft, UiHelper.dp(this, 100)));
        tvStreakBadge.setTextColor(activePalette.accentRevision);

        btnHeaderBackup.setBackground(ThemeManager.rippleRoundRect(
                activePalette.bgSurface, activePalette.rippleColor, UiHelper.dp(this, 20)));
        btnHeaderBackup.setColorFilter(activePalette.textSecondary);

        btnHeaderSettings.setBackground(ThemeManager.rippleRoundRect(
                activePalette.bgSurface, activePalette.rippleColor, UiHelper.dp(this, 20)));
        btnHeaderSettings.setColorFilter(activePalette.textSecondary);

        GradientDrawable navBg = ThemeManager.roundRect(activePalette.bgNav, UiHelper.dp(this, 34));
        if (activePalette.dark) {
            navBg.setStroke(UiHelper.dp(this, 1), ThemeManager.withAlpha(activePalette.textPrimary, 20));
        }
        bottomNavPill.setBackground(navBg);

        fabLogStudy.setBackground(ThemeManager.rippleRoundRect(
                activePalette.primary, activePalette.rippleColor, UiHelper.dp(this, 22)));
        ivFabIcon.setColorFilter(activePalette.onPrimary);
        tvFabLabel.setTextColor(activePalette.onPrimary);

        String todayIso = DateUtil.todayIso();
        StudyMethod.Preset activeMethod = StudyMethod.findById(AppPrefs.getDefaultMethodId(this));
        tvAppSubtitle.setText("Method: " + activeMethod.title);

        int streak = repo.getCurrentStreak(todayIso);
        tvStreakBadge.setText(streak + "d streak");

        int dueCount = repo.getDueOrOverdueCount(todayIso);
        if (dueCount > 0) {
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(activePalette.accentDanger);
            badgeBg.setCornerRadius(UiHelper.dp(this, 8));
            tvNavRevBadge.setBackground(badgeBg);
            tvNavRevBadge.setText(dueCount > 99 ? "99+" : String.valueOf(dueCount));
            tvNavRevBadge.setVisibility(View.VISIBLE);
        } else {
            tvNavRevBadge.setVisibility(View.GONE);
        }

        for (int i = 0; i < 4; i++) {
            boolean selected = (i == currentTab);
            if (selected) {
                navPills[i].setBackground(ThemeManager.roundRect(activePalette.primaryContainer, UiHelper.dp(this, 16)));
                navIcons[i].setColorFilter(activePalette.onPrimaryContainer);
                navLabels[i].setTextColor(activePalette.textPrimary);
                navLabels[i].setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            } else {
                navPills[i].setBackground(null);
                navIcons[i].setColorFilter(activePalette.navInactive);
                navLabels[i].setTextColor(activePalette.navInactive);
                navLabels[i].setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            }
        }

        if (currentTab == TAB_BOOKS) {
            tvFabLabel.setText(R.string.action_add_book);
        } else {
            tvFabLabel.setText(R.string.action_log_study);
        }

        tabContentContainer.removeAllViews();
        switch (currentTab) {
            case TAB_TODAY:
                renderTodayTab(todayIso, activeMethod);
                break;
            case TAB_REVISIONS:
                renderRevisionsTab(todayIso);
                break;
            case TAB_BOOKS:
                renderBooksTab(todayIso);
                break;
            case TAB_STATS:
                renderStatsTab(todayIso, activeMethod);
                break;
        }

        tabContentContainer.addView(createFooterCredit());
        TodayWidgetProvider.requestUpdateAll(this);
    }

    // ==================== TAB 1: TODAY (HOME SCREEN) ====================

    private void renderTodayTab(final String todayIso, StudyMethod.Preset activeMethod) {
        // 1. Date switcher bar
        LinearLayout dateCard = UiHelper.createCard(this);
        dateCard.setOrientation(LinearLayout.HORIZONTAL);
        dateCard.setGravity(Gravity.CENTER_VERTICAL);
        dateCard.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8));

        ImageView btnPrev = new ImageView(this);
        btnPrev.setImageResource(R.drawable.ic_chevron_left);
        btnPrev.setColorFilter(activePalette.textPrimary);
        btnPrev.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8));
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedDateIso = DateUtil.addDays(selectedDateIso, -1);
                refreshUi();
            }
        });

        TextView tvDate = new TextView(this);
        tvDate.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvDate.setGravity(Gravity.CENTER);
        tvDate.setText(DateUtil.formatFriendlyDate(selectedDateIso, todayIso));
        tvDate.setTextColor(activePalette.textPrimary);
        tvDate.setTextSize(15f);
        tvDate.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(selectedDateIso, new DateCallback() {
                    @Override
                    public void onPicked(String picked) {
                        selectedDateIso = picked;
                        refreshUi();
                    }
                });
            }
        });

        ImageView btnNext = new ImageView(this);
        btnNext.setImageResource(R.drawable.ic_chevron_right);
        btnNext.setColorFilter(activePalette.textPrimary);
        btnNext.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8), UiHelper.dp(this, 8));
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedDateIso = DateUtil.addDays(selectedDateIso, 1);
                refreshUi();
            }
        });

        dateCard.addView(btnPrev);
        dateCard.addView(tvDate);
        dateCard.addView(btnNext);
        tabContentContainer.addView(dateCard);

        // 2. Daily summary metrics
        List<BookDailySummary> summaries = repo.getBookSummaries(selectedDateIso, false);
        int totalStudyMin = 0;
        int totalRevMin = 0;
        for (BookDailySummary s : summaries) {
            totalStudyMin += s.studyMinutes;
            totalRevMin += s.revisionMinutes;
        }
        List<RevisionTask> dueTodayTasks = repo.getDueOrOverdueTasks(todayIso);
        int dueCount = dueTodayTasks.size();

        LinearLayout summaryCard = UiHelper.createCard(this);
        summaryCard.setOrientation(LinearLayout.HORIZONTAL);
        summaryCard.addView(createMetricColumn("Studied", FormatUtil.formatMinutes(totalStudyMin),
                activePalette.primary, null));
        summaryCard.addView(createMetricColumn("Revised", FormatUtil.formatMinutes(totalRevMin),
                activePalette.accentRevision, null));
        summaryCard.addView(createMetricColumn("Due Today",
                dueCount == 0 ? "All clear" : dueCount + " due",
                dueCount > 0 ? activePalette.accentDanger : activePalette.accentSuccess,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        switchTab(TAB_REVISIONS);
                    }
                }));
        tabContentContainer.addView(summaryCard);

        // 3. Today's Must-Follow Events
        List<BookDailySummary> todaySummaries = selectedDateIso.equals(todayIso)
                ? summaries
                : repo.getBookSummaries(todayIso, false);
        renderMustFollowSection(todayIso, dueTodayTasks, todaySummaries, activeMethod);

        // 4. Per-book daily breakdown
        tabContentContainer.addView(UiHelper.createSectionTitle(this, "Books — Daily Progress"));
        if (summaries.isEmpty()) {
            tabContentContainer.addView(createEmptyCard("No active books yet. Add one in the Books tab."));
        } else {
            for (BookDailySummary bs : summaries) {
                tabContentContainer.addView(createBookDailyCard(bs));
            }
        }

        // 5. Study sessions logged on selected date
        List<StudySession> daySessions = repo.getSessionsForDate(selectedDateIso);
        tabContentContainer.addView(UiHelper.createSectionTitle(this,
                "Study Sessions (" + daySessions.size() + ")"));
        if (daySessions.isEmpty()) {
            tabContentContainer.addView(createEmptyCard(
                    "No study sessions logged for " + DateUtil.formatShortDate(selectedDateIso)
                            + ".\nTap \"Log Study\" below to schedule reviews via " + activeMethod.title + "."));
        } else {
            for (StudySession s : daySessions) {
                tabContentContainer.addView(createSessionCard(s, todayIso));
            }
        }

        // 6. Revisions completed on selected date
        List<RevisionLog> dayRevs = repo.getRevisionLogsForDate(selectedDateIso);
        if (!dayRevs.isEmpty()) {
            tabContentContainer.addView(UiHelper.createSectionTitle(this,
                    "Revisions Completed (" + dayRevs.size() + ")"));
            for (RevisionLog log : dayRevs) {
                tabContentContainer.addView(createRevisionLogCard(log));
            }
        }
    }

    private void renderMustFollowSection(final String todayIso,
                                         List<RevisionTask> dueTodayTasks,
                                         List<BookDailySummary> todaySummaries,
                                         StudyMethod.Preset activeMethod) {
        List<BookDailySummary> pendingBooks = new ArrayList<>();
        for (BookDailySummary bs : todaySummaries) {
            if (bs.studyMinutes < bs.book.dailyGoalMinutes) {
                pendingBooks.add(bs);
            }
        }
        int totalMustFollow = dueTodayTasks.size() + pendingBooks.size();

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView secTitle = UiHelper.createSectionTitle(this, "Today's Must-Follow Events");
        secTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerRow.addView(secTitle);

        TextView countPill = UiHelper.createPill(this,
                totalMustFollow == 0 ? "All Done ✓" : totalMustFollow + " pending",
                totalMustFollow == 0 ? activePalette.accentSuccessSoft : activePalette.accentDangerSoft,
                totalMustFollow == 0 ? activePalette.accentSuccess : activePalette.accentDanger);
        headerRow.addView(countPill);
        tabContentContainer.addView(headerRow);

        if (totalMustFollow == 0) {
            LinearLayout doneCard = UiHelper.createCard(this);
            TextView tvDone = new TextView(this);
            tvDone.setText("All revisions due today and daily book goals are complete ✓ (" + activeMethod.title + ")");
            tvDone.setTextColor(activePalette.accentSuccess);
            tvDone.setTextSize(13f);
            tvDone.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            doneCard.addView(tvDone);
            tabContentContainer.addView(doneCard);
            return;
        }

        for (RevisionTask rt : dueTodayTasks) {
            tabContentContainer.addView(createRevisionTaskCard(rt, todayIso));
        }

        if (!pendingBooks.isEmpty()) {
            LinearLayout goalsCard = UiHelper.createCard(this);
            TextView gTitle = new TextView(this);
            gTitle.setText("Remaining Study Targets Today");
            gTitle.setTextColor(activePalette.textPrimary);
            gTitle.setTextSize(13.5f);
            gTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            gTitle.setPadding(0, 0, 0, UiHelper.dp(this, 6));
            goalsCard.addView(gTitle);

            for (int i = 0; i < pendingBooks.size(); i++) {
                final BookDailySummary bs = pendingBooks.get(i);
                int bookColor = UiHelper.parseColorSafe(bs.book.colorHex, activePalette.primary);
                int remaining = bs.book.dailyGoalMinutes - bs.studyMinutes;

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                if (i > 0) {
                    row.setPadding(0, UiHelper.dp(this, 8), 0, 0);
                }

                row.addView(UiHelper.createColorDot(this, bookColor, 8));

                TextView tvLabel = new TextView(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = UiHelper.dp(this, 8);
                tvLabel.setLayoutParams(lp);
                tvLabel.setText(bs.book.name + " • " + FormatUtil.formatMinutes(remaining) + " left");
                tvLabel.setTextColor(activePalette.textSecondary);
                tvLabel.setTextSize(13f);
                row.addView(tvLabel);

                TextView btnLog = UiHelper.createPill(this, "+ Log",
                        UiHelper.softColor(bookColor), bookColor);
                btnLog.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showLogStudyDialog(null, bs.book.id, todayIso);
                    }
                });
                row.addView(btnLog);
                goalsCard.addView(row);
            }
            tabContentContainer.addView(goalsCard);
        }
    }

    private View createMetricColumn(String label, String value, int valueColor, View.OnClickListener onClick) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (onClick != null) {
            col.setOnClickListener(onClick);
        }

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextColor(valueColor);
        tvVal.setTextSize(18f);
        tvVal.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextColor(activePalette.textMuted);
        tvLbl.setTextSize(11.5f);
        tvLbl.setPadding(0, UiHelper.dp(this, 2), 0, 0);

        col.addView(tvVal);
        col.addView(tvLbl);
        return col;
    }

    private View createBookDailyCard(final BookDailySummary bs) {
        LinearLayout card = UiHelper.createCard(this);
        int bookColor = UiHelper.parseColorSafe(bs.book.colorHex, activePalette.primary);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        View dot = UiHelper.createColorDot(this, bookColor, 10);
        top.addView(dot);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = UiHelper.dp(this, 10);
        titleCol.setLayoutParams(titleLp);

        TextView tvName = new TextView(this);
        tvName.setText(bs.book.name);
        tvName.setTextColor(activePalette.textPrimary);
        tvName.setTextSize(15f);
        tvName.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        TextView tvMeta = new TextView(this);
        String studyStr = FormatUtil.formatMinutes(bs.studyMinutes);
        String goalStr = FormatUtil.formatMinutes(bs.book.dailyGoalMinutes);
        String revStr = FormatUtil.formatMinutes(bs.revisionMinutes);
        tvMeta.setText("Study: " + studyStr + " / " + goalStr + "  •  Revised: " + revStr);
        tvMeta.setTextColor(activePalette.textSecondary);
        tvMeta.setTextSize(12f);

        titleCol.addView(tvName);
        titleCol.addView(tvMeta);
        top.addView(titleCol);

        TextView btnQuickLog = UiHelper.createPill(this, "+ Log",
                UiHelper.softColor(bookColor), bookColor);
        btnQuickLog.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLogStudyDialog(null, bs.book.id, selectedDateIso);
            }
        });
        top.addView(btnQuickLog);

        card.addView(top);
        card.addView(UiHelper.createProgressBar(this, bs.studyMinutes, bs.book.dailyGoalMinutes, bookColor));
        return card;
    }

    private View createSessionCard(final StudySession s, String todayIso) {
        LinearLayout card = UiHelper.createCard(this);
        int bookColor = UiHelper.parseColorSafe(s.bookColorHex, activePalette.primary);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView bookPill = UiHelper.createPill(this, s.bookName, UiHelper.softColor(bookColor), bookColor);
        header.addView(bookPill);

        StudyMethod.Preset mPreset = StudyMethod.findById(s.methodId);
        TextView methodPill = UiHelper.createPill(this, mPreset.id,
                activePalette.bgSurfaceAlt, activePalette.textSecondary);
        LinearLayout.LayoutParams mpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mpLp.leftMargin = UiHelper.dp(this, 6);
        methodPill.setLayoutParams(mpLp);
        header.addView(methodPill);

        if (s.confidence > 0) {
            TextView confPill = createConfidencePill(s.confidence);
            LinearLayout.LayoutParams cpLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cpLp.leftMargin = UiHelper.dp(this, 6);
            confPill.setLayoutParams(cpLp);
            header.addView(confPill);
        }

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        header.addView(spacer);

        TextView tvDur = new TextView(this);
        tvDur.setText(FormatUtil.formatMinutes(s.durationMinutes));
        tvDur.setTextColor(activePalette.primary);
        tvDur.setTextSize(14f);
        tvDur.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(tvDur);

        card.addView(header);

        TextView tvTopic = new TextView(this);
        tvTopic.setText(s.topic);
        tvTopic.setTextColor(activePalette.textPrimary);
        tvTopic.setTextSize(15f);
        tvTopic.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTopic.setPadding(0, UiHelper.dp(this, 8), 0, 0);
        card.addView(tvTopic);

        if (!TextUtils.isEmpty(s.notes)) {
            TextView tvNotes = new TextView(this);
            tvNotes.setText(s.notes);
            tvNotes.setTextColor(activePalette.textSecondary);
            tvNotes.setTextSize(12.5f);
            tvNotes.setPadding(0, UiHelper.dp(this, 3), 0, 0);
            card.addView(tvNotes);
        }

        for (int rowIdx = 0; rowIdx < s.revisions.size(); rowIdx += 2) {
            LinearLayout revRow = new LinearLayout(this);
            revRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams revRowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            revRowLp.topMargin = UiHelper.dp(this, rowIdx == 0 ? 10 : 6);
            revRow.setLayoutParams(revRowLp);

            revRow.addView(createCheckmarkPill(s, s.revisions.get(rowIdx), todayIso));
            View gap = new View(this);
            gap.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(this, 8), 1));
            revRow.addView(gap);

            if (rowIdx + 1 < s.revisions.size()) {
                revRow.addView(createCheckmarkPill(s, s.revisions.get(rowIdx + 1), todayIso));
            } else {
                View empty = new View(this);
                empty.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                revRow.addView(empty);
            }
            card.addView(revRow);
        }

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSessionActionDialog(s);
            }
        });
        return card;
    }

    private TextView createConfidencePill(int confidence) {
        if (confidence == StudySession.CONFIDENCE_RED) {
            return UiHelper.createPill(this, "Weak",
                    activePalette.accentDangerSoft, activePalette.accentDanger);
        }
        if (confidence == StudySession.CONFIDENCE_AMBER) {
            return UiHelper.createPill(this, "Okay",
                    activePalette.accentRevisionSoft, activePalette.accentRevision);
        }
        return UiHelper.createPill(this, "Strong",
                activePalette.accentSuccessSoft, activePalette.accentSuccess);
    }

    private View createCheckmarkPill(final StudySession s, final SessionRevision sr, String todayIso) {
        RevisionScheduler.DueStatus status = RevisionScheduler.classify(sr.dueDate, sr.done, todayIso);
        String stageName = RevisionScheduler.getStageLabel(sr);
        String label;
        int bgColor;
        int txtColor;

        if (sr.done) {
            String d = sr.doneDate != null ? sr.doneDate : sr.dueDate;
            String timePart = sr.durationMinutes > 0 ? " (" + FormatUtil.formatMinutes(sr.durationMinutes) + ")" : "";
            label = "✓ " + stageName + " • " + DateUtil.formatShortDate(d) + timePart;
            bgColor = activePalette.accentSuccessSoft;
            txtColor = activePalette.accentSuccess;
        } else if (status == RevisionScheduler.DueStatus.OVERDUE) {
            label = "☐ " + stageName + " • Overdue";
            bgColor = activePalette.accentDangerSoft;
            txtColor = activePalette.accentDanger;
        } else if (status == RevisionScheduler.DueStatus.DUE_TODAY) {
            label = "☐ " + stageName + " • Today";
            bgColor = activePalette.accentRevisionSoft;
            txtColor = activePalette.accentRevision;
        } else {
            label = "☐ " + stageName + " • " + DateUtil.formatShortDate(sr.dueDate);
            bgColor = activePalette.bgSurfaceAlt;
            txtColor = activePalette.textSecondary;
        }

        TextView pill = UiHelper.createPill(this, label, bgColor, txtColor);
        pill.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pill.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 7), UiHelper.dp(this, 8), UiHelper.dp(this, 7));
        pill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleRevisionToggle(s, sr);
            }
        });
        return pill;
    }

    private View createRevisionLogCard(RevisionLog log) {
        LinearLayout card = UiHelper.createCard(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        int bookColor = UiHelper.parseColorSafe(log.bookColorHex, activePalette.accentRevision);
        View dot = UiHelper.createColorDot(this, bookColor, 9);
        card.addView(dot);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = UiHelper.dp(this, 10);
        info.setLayoutParams(lp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(log.topic);
        tvTitle.setTextColor(activePalette.textPrimary);
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        TextView tvSub = new TextView(this);
        String stageText = (log.stageLabel != null && !log.stageLabel.isEmpty())
                ? log.stageLabel
                : RevisionScheduler.getStageLabel(log.stage);
        tvSub.setText(log.bookName + "  •  " + stageText);
        tvSub.setTextColor(activePalette.textSecondary);
        tvSub.setTextSize(12f);

        info.addView(tvTitle);
        info.addView(tvSub);
        card.addView(info);

        String rightText = log.durationMinutes > 0
                ? "✓ " + FormatUtil.formatMinutes(log.durationMinutes)
                : "✓ Done";
        TextView badge = UiHelper.createPill(this, rightText,
                activePalette.accentSuccessSoft, activePalette.accentSuccess);
        card.addView(badge);
        return card;
    }

    // ==================== TAB 2: REVISIONS ====================

    private void renderRevisionsTab(String todayIso) {
        List<RevisionTask> allTasks = repo.getAllRevisionTasks(todayIso, revBookFilterId);
        int dueCnt = 0;
        int upcomingCnt = 0;
        int pendingCnt = 0;
        int doneCnt = 0;
        for (RevisionTask t : allTasks) {
            if (t.status == RevisionScheduler.DueStatus.DONE) {
                doneCnt++;
            } else {
                pendingCnt++;
                if (t.status == RevisionScheduler.DueStatus.OVERDUE
                        || t.status == RevisionScheduler.DueStatus.DUE_TODAY) {
                    dueCnt++;
                } else {
                    upcomingCnt++;
                }
            }
        }

        HorizontalScrollView hsvStatus = new HorizontalScrollView(this);
        hsvStatus.setHorizontalScrollBarEnabled(false);
        LinearLayout llStatus = new LinearLayout(this);
        llStatus.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {
            "Due (" + dueCnt + ")",
            "Upcoming (" + upcomingCnt + ")",
            "All Pending (" + pendingCnt + ")",
            "Done (" + doneCnt + ")"
        };
        for (int i = 0; i < labels.length; i++) {
            final int filterIdx = i;
            TextView chip = UiHelper.createChip(this, labels[i], revStatusFilter == i);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    revStatusFilter = filterIdx;
                    refreshUi();
                }
            });
            llStatus.addView(chip);
        }
        hsvStatus.addView(llStatus);
        tabContentContainer.addView(hsvStatus);

        List<Book> books = repo.getBooks(false);
        HorizontalScrollView hsvBooks = new HorizontalScrollView(this);
        hsvBooks.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams hbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hbLp.topMargin = UiHelper.dp(this, 8);
        hbLp.bottomMargin = UiHelper.dp(this, 8);
        hsvBooks.setLayoutParams(hbLp);

        LinearLayout llBooks = new LinearLayout(this);
        llBooks.setOrientation(LinearLayout.HORIZONTAL);
        TextView allChip = UiHelper.createChip(this, "All Books", revBookFilterId < 0);
        allChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                revBookFilterId = -1L;
                refreshUi();
            }
        });
        llBooks.addView(allChip);
        for (final Book b : books) {
            TextView bChip = UiHelper.createChip(this, b.name, revBookFilterId == b.id);
            bChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    revBookFilterId = b.id;
                    refreshUi();
                }
            });
            llBooks.addView(bChip);
        }
        hsvBooks.addView(llBooks);
        tabContentContainer.addView(hsvBooks);

        List<RevisionTask> filtered = new ArrayList<>();
        for (RevisionTask t : allTasks) {
            if (revStatusFilter == REV_FILTER_DUE) {
                if (t.status == RevisionScheduler.DueStatus.OVERDUE
                        || t.status == RevisionScheduler.DueStatus.DUE_TODAY) {
                    filtered.add(t);
                }
            } else if (revStatusFilter == REV_FILTER_UPCOMING) {
                if (t.status == RevisionScheduler.DueStatus.UPCOMING) {
                    filtered.add(t);
                }
            } else if (revStatusFilter == REV_FILTER_PENDING) {
                if (t.status != RevisionScheduler.DueStatus.DONE) {
                    filtered.add(t);
                }
            } else {
                if (t.status == RevisionScheduler.DueStatus.DONE) {
                    filtered.add(t);
                }
            }
        }

        if (filtered.isEmpty()) {
            String emptyMsg;
            if (revStatusFilter == REV_FILTER_DUE) {
                emptyMsg = "No revisions due today! Check Upcoming for scheduled dates.";
            } else if (revStatusFilter == REV_FILTER_DONE) {
                emptyMsg = "No completed revisions yet. Check off a revision when you review a topic.";
            } else {
                emptyMsg = "No revision tasks in this view.";
            }
            tabContentContainer.addView(createEmptyCard(emptyMsg));
            return;
        }

        for (RevisionTask rt : filtered) {
            tabContentContainer.addView(createRevisionTaskCard(rt, todayIso));
        }
    }

    private View createRevisionTaskCard(final RevisionTask rt, String todayIso) {
        LinearLayout card = UiHelper.createCard(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        int bookColor = UiHelper.parseColorSafe(rt.session.bookColorHex, activePalette.primary);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout badges = new LinearLayout(this);
        badges.setOrientation(LinearLayout.HORIZONTAL);
        badges.setGravity(Gravity.CENTER_VERTICAL);

        TextView bookPill = UiHelper.createPill(this, rt.session.bookName, UiHelper.softColor(bookColor), bookColor);
        badges.addView(bookPill);

        String stageText = RevisionScheduler.getStageLabel(rt.revision);
        TextView stagePill = UiHelper.createPill(this, stageText,
                activePalette.bgSurfaceAlt, activePalette.textSecondary);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        spLp.leftMargin = UiHelper.dp(this, 6);
        stagePill.setLayoutParams(spLp);
        badges.addView(stagePill);

        String dueText = RevisionScheduler.formatDueLabel(
                rt.revision.dueDate, rt.revision.done, rt.revision.doneDate, todayIso);
        int statusBg;
        int statusFg;
        if (rt.status == RevisionScheduler.DueStatus.OVERDUE) {
            statusBg = activePalette.accentDangerSoft;
            statusFg = activePalette.accentDanger;
        } else if (rt.status == RevisionScheduler.DueStatus.DUE_TODAY) {
            statusBg = activePalette.accentRevisionSoft;
            statusFg = activePalette.accentRevision;
        } else if (rt.status == RevisionScheduler.DueStatus.DONE) {
            statusBg = activePalette.accentSuccessSoft;
            statusFg = activePalette.accentSuccess;
        } else {
            statusBg = activePalette.primaryContainer;
            statusFg = activePalette.onPrimaryContainer;
        }
        TextView statusPill = UiHelper.createPill(this, dueText, statusBg, statusFg);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.leftMargin = UiHelper.dp(this, 6);
        statusPill.setLayoutParams(stLp);
        badges.addView(statusPill);

        left.addView(badges);

        TextView tvTopic = new TextView(this);
        tvTopic.setText(rt.session.topic);
        tvTopic.setTextColor(activePalette.textPrimary);
        tvTopic.setTextSize(15f);
        tvTopic.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvTopic.setPadding(0, UiHelper.dp(this, 7), 0, 0);
        left.addView(tvTopic);

        TextView tvMeta = new TextView(this);
        String meta = RevisionScheduler.getStageDescription(rt.session.methodId, rt.revision.stage, rt.revision.intervalDays)
                + " • Day 1: " + DateUtil.formatShortDate(rt.session.studyDate)
                + " (" + FormatUtil.formatMinutes(rt.session.durationMinutes) + ")";
        if (rt.revision.done && rt.revision.durationMinutes > 0) {
            meta += "  |  Revised " + FormatUtil.formatMinutes(rt.revision.durationMinutes);
        }
        tvMeta.setText(meta);
        tvMeta.setTextColor(activePalette.textMuted);
        tvMeta.setTextSize(11.5f);
        tvMeta.setPadding(0, UiHelper.dp(this, 2), 0, 0);
        left.addView(tvMeta);

        card.addView(left);

        final CheckBox cb = new CheckBox(this);
        cb.setChecked(rt.revision.done);
        cb.setButtonTintList(ColorStateList.valueOf(
                rt.revision.done ? activePalette.accentSuccess : activePalette.primary));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.leftMargin = UiHelper.dp(this, 8);
        cb.setLayoutParams(cbLp);
        cb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cb.setChecked(rt.revision.done);
                handleRevisionToggle(rt.session, rt.revision);
            }
        });
        card.addView(cb);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleRevisionToggle(rt.session, rt.revision);
            }
        });
        return card;
    }

    // ==================== TAB 3: BOOKS ====================

    private void renderBooksTab(String todayIso) {
        List<BookDailySummary> allBooks = repo.getBookSummaries(todayIso, true);
        int activeCount = 0;
        int archivedCount = 0;
        for (BookDailySummary bs : allBooks) {
            if (bs.book.archived) {
                archivedCount++;
            } else {
                activeCount++;
            }
        }

        tabContentContainer.addView(UiHelper.createSectionTitle(this,
                "Active Books (" + activeCount + ")"));

        for (BookDailySummary bs : allBooks) {
            if (!bs.book.archived) {
                tabContentContainer.addView(createBookManageCard(bs));
            }
        }

        if (archivedCount > 0) {
            TextView toggleArchived = new TextView(this);
            toggleArchived.setText(showArchivedBooks
                    ? "Hide Archived Books (" + archivedCount + ")"
                    : "Show Archived Books (" + archivedCount + ")");
            toggleArchived.setTextColor(activePalette.primary);
            toggleArchived.setTextSize(13f);
            toggleArchived.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            toggleArchived.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 8));
            toggleArchived.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showArchivedBooks = !showArchivedBooks;
                    refreshUi();
                }
            });
            tabContentContainer.addView(toggleArchived);

            if (showArchivedBooks) {
                for (BookDailySummary bs : allBooks) {
                    if (bs.book.archived) {
                        tabContentContainer.addView(createBookManageCard(bs));
                    }
                }
            }
        }
    }

    private View createBookManageCard(final BookDailySummary bs) {
        LinearLayout card = UiHelper.createCard(this);
        int bookColor = UiHelper.parseColorSafe(bs.book.colorHex, activePalette.primary);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        header.addView(UiHelper.createColorDot(this, bookColor, 12));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tLp.leftMargin = UiHelper.dp(this, 10);
        titleCol.setLayoutParams(tLp);

        TextView tvName = new TextView(this);
        tvName.setText(bs.book.name + (bs.book.archived ? " (Archived)" : ""));
        tvName.setTextColor(activePalette.textPrimary);
        tvName.setTextSize(16f);
        tvName.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        TextView tvCat = new TextView(this);
        tvCat.setText(bs.book.category + "  •  Daily goal: " + FormatUtil.formatMinutes(bs.book.dailyGoalMinutes));
        tvCat.setTextColor(activePalette.textSecondary);
        tvCat.setTextSize(12f);

        titleCol.addView(tvName);
        titleCol.addView(tvCat);
        header.addView(titleCol);
        card.addView(header);

        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = UiHelper.dp(this, 10);
        statsRow.setLayoutParams(srLp);

        statsRow.addView(createMetricColumn("All Study", FormatUtil.formatMinutes(bs.totalAllTimeStudyMinutes),
                activePalette.textPrimary, null));
        statsRow.addView(createMetricColumn("All Revised", FormatUtil.formatMinutes(bs.totalAllTimeRevisionMinutes),
                activePalette.accentRevision, null));
        statsRow.addView(createMetricColumn("Completed",
                bs.fullyRevisedSessionsCount + "/" + bs.totalSessionsCount,
                activePalette.accentSuccess, null));
        card.addView(statsRow);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        acLp.topMargin = UiHelper.dp(this, 10);
        actions.setLayoutParams(acLp);

        TextView btnSessions = UiHelper.createChip(this, "Sessions (" + bs.totalSessionsCount + ")", false);
        btnSessions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBookSessionsDialog(bs.book);
            }
        });
        actions.addView(btnSessions);

        TextView btnEdit = UiHelper.createChip(this, "Edit Book", false);
        btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showBookEditorDialog(bs.book);
            }
        });
        actions.addView(btnEdit);

        if (!bs.book.archived) {
            TextView btnLog = UiHelper.createChip(this, "+ Log Study", true);
            btnLog.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showLogStudyDialog(null, bs.book.id, DateUtil.todayIso());
                }
            });
            actions.addView(btnLog);
        }

        card.addView(actions);
        return card;
    }

    // ==================== TAB 4: REPORT / STATS ====================

    private void renderStatsTab(String todayIso, StudyMethod.Preset activeMethod) {
        OverallStats stats = repo.getOverallStats(todayIso);
        List<DayTotal> weekTotals = repo.getLastNDaysTotals(todayIso, 7);

        LinearLayout chartCard = UiHelper.createCard(this);
        TextView chartTitle = new TextView(this);
        chartTitle.setText("Last 7 Days — Study vs Revision");
        chartTitle.setTextColor(activePalette.textPrimary);
        chartTitle.setTextSize(15f);
        chartTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chartCard.addView(chartTitle);

        TextView chartSub = new TextView(this);
        chartSub.setText("Studied: " + FormatUtil.formatMinutes(stats.last7DaysStudyMinutes)
                + "   •   Revised: " + FormatUtil.formatMinutes(stats.last7DaysRevisionMinutes));
        chartSub.setTextColor(activePalette.textSecondary);
        chartSub.setTextSize(12.5f);
        chartSub.setPadding(0, UiHelper.dp(this, 3), 0, UiHelper.dp(this, 8));
        chartCard.addView(chartSub);

        StudyBarChartView barChart = new StudyBarChartView(this);
        barChart.setData(weekTotals);
        chartCard.addView(barChart);

        LinearLayout legend = new LinearLayout(this);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.setGravity(Gravity.CENTER);
        legend.setPadding(0, UiHelper.dp(this, 6), 0, 0);
        legend.addView(UiHelper.createColorDot(this, activePalette.primary, 9));
        TextView legStudy = new TextView(this);
        legStudy.setText(" Study   ");
        legStudy.setTextColor(activePalette.textSecondary);
        legStudy.setTextSize(11.5f);
        legend.addView(legStudy);
        legend.addView(UiHelper.createColorDot(this, activePalette.accentRevision, 9));
        TextView legRev = new TextView(this);
        legRev.setText(" Revision");
        legRev.setTextColor(activePalette.textSecondary);
        legRev.setTextSize(11.5f);
        legend.addView(legRev);
        chartCard.addView(legend);

        tabContentContainer.addView(chartCard);

        LinearLayout overallCard = UiHelper.createCard(this);
        TextView ovTitle = new TextView(this);
        ovTitle.setText("Overall Study & Revision");
        ovTitle.setTextColor(activePalette.textPrimary);
        ovTitle.setTextSize(15f);
        ovTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ovTitle.setPadding(0, 0, 0, UiHelper.dp(this, 10));
        overallCard.addView(ovTitle);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(createMetricColumn("Total Study", FormatUtil.formatMinutes(stats.totalStudyMinutes),
                activePalette.primary, null));
        row1.addView(createMetricColumn("Total Revised", FormatUtil.formatMinutes(stats.totalRevisionMinutes),
                activePalette.accentRevision, null));
        row1.addView(createMetricColumn("Sessions", String.valueOf(stats.totalSessions),
                activePalette.textPrimary, null));
        overallCard.addView(row1);

        int revPct = FormatUtil.clampPercentage(stats.completedCheckmarks, stats.totalCheckmarks);
        TextView tvCheckSummary = new TextView(this);
        tvCheckSummary.setText("Revision Checkmarks: " + stats.completedCheckmarks + " / "
                + stats.totalCheckmarks + " (" + revPct + "%)");
        tvCheckSummary.setTextColor(activePalette.textSecondary);
        tvCheckSummary.setTextSize(12.5f);
        tvCheckSummary.setPadding(0, UiHelper.dp(this, 12), 0, 0);
        overallCard.addView(tvCheckSummary);
        overallCard.addView(UiHelper.createProgressBar(this,
                stats.completedCheckmarks, Math.max(1, stats.totalCheckmarks),
                activePalette.accentSuccess));
        tabContentContainer.addView(overallCard);

        List<BookDailySummary> summaries = repo.getBookSummaries(todayIso, false);
        int maxBookStudy = 60;
        for (BookDailySummary bs : summaries) {
            maxBookStudy = Math.max(maxBookStudy, bs.totalAllTimeStudyMinutes);
        }

        tabContentContainer.addView(UiHelper.createSectionTitle(this, "Book-wise Total Effort"));
        for (BookDailySummary bs : summaries) {
            LinearLayout card = UiHelper.createCard(this);
            int c = UiHelper.parseColorSafe(bs.book.colorHex, activePalette.primary);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView tvName = new TextView(this);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tvName.setText(bs.book.name);
            tvName.setTextColor(activePalette.textPrimary);
            tvName.setTextSize(14f);
            tvName.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

            TextView tvTotals = new TextView(this);
            tvTotals.setText("Study " + FormatUtil.formatMinutes(bs.totalAllTimeStudyMinutes)
                    + " • Rev " + FormatUtil.formatMinutes(bs.totalAllTimeRevisionMinutes));
            tvTotals.setTextColor(activePalette.textSecondary);
            tvTotals.setTextSize(12f);

            row.addView(tvName);
            row.addView(tvTotals);
            card.addView(row);
            card.addView(UiHelper.createProgressBar(this, bs.totalAllTimeStudyMinutes, maxBookStudy, c));
            tabContentContainer.addView(card);
        }

        // Study Methods & Techniques Card
        tabContentContainer.addView(UiHelper.createSectionTitle(this, "Study Method & Techniques"));
        LinearLayout methodCard = UiHelper.createCard(this);
        TextView mTitle = new TextView(this);
        mTitle.setText("Active Method: " + activeMethod.title);
        mTitle.setTextColor(activePalette.textPrimary);
        mTitle.setTextSize(14.5f);
        mTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        methodCard.addView(mTitle);

        TextView mDesc = new TextView(this);
        mDesc.setText("Best used for: " + activeMethod.bestUsedFor
                + "\n\nLocked from initial setup. Reinstall the app to choose a different study method.");
        mDesc.setTextColor(activePalette.textSecondary);
        mDesc.setTextSize(12.5f);
        mDesc.setPadding(0, UiHelper.dp(this, 4), 0, 0);
        methodCard.addView(mDesc);

        String examDate = AppPrefs.getExamDate(this);
        if (examDate != null) {
            TextView mExam = new TextView(this);
            mExam.setText("Target Exam Date: " + DateUtil.formatShortDate(examDate));
            mExam.setTextColor(activePalette.accentRevision);
            mExam.setTextSize(12f);
            mExam.setPadding(0, UiHelper.dp(this, 4), 0, 0);
            methodCard.addView(mExam);
        }

        LinearLayout mBtns = new LinearLayout(this);
        mBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mbLp.topMargin = UiHelper.dp(this, 10);
        mBtns.setLayoutParams(mbLp);

        TextView btnTechGuide = UiHelper.createChip(this, "Techniques Guide", true);
        btnTechGuide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showStudyTechniquesDialog();
            }
        });
        mBtns.addView(btnTechGuide);
        methodCard.addView(mBtns);
        tabContentContainer.addView(methodCard);

        // Backup & Restore Card
        tabContentContainer.addView(UiHelper.createSectionTitle(this, "Data Backup & Restore"));
        LinearLayout backupCard = UiHelper.createCard(this);
        TextView bkDesc = new TextView(this);
        bkDesc.setText("Export all books, study sessions, and spaced-repetition history to a portable JSON file, or restore from an existing backup.");
        bkDesc.setTextColor(activePalette.textSecondary);
        bkDesc.setTextSize(12.5f);
        backupCard.addView(bkDesc);

        LinearLayout bkBtns = new LinearLayout(this);
        bkBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bkLp.topMargin = UiHelper.dp(this, 12);
        bkBtns.setLayoutParams(bkLp);

        TextView btnExport = UiHelper.createChip(this, "Export JSON", true);
        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startExportBackup();
            }
        });
        TextView btnRestore = UiHelper.createChip(this, "Restore JSON", false);
        btnRestore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startRestoreBackup();
            }
        });
        bkBtns.addView(btnExport);
        bkBtns.addView(btnRestore);
        backupCard.addView(bkBtns);
        tabContentContainer.addView(backupCard);

        // About StudyEcho Card
        tabContentContainer.addView(UiHelper.createSectionTitle(this, "About StudyEcho"));
        LinearLayout aboutCard = UiHelper.createCard(this);
        TextView aboutTitle = new TextView(this);
        aboutTitle.setText(getString(R.string.app_name) + " v" + getAppVersionName() + "  •  Open Source");
        aboutTitle.setTextColor(activePalette.textPrimary);
        aboutTitle.setTextSize(14.5f);
        aboutTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        aboutCard.addView(aboutTitle);

        TextView aboutCredit = new TextView(this);
        aboutCredit.setText(getString(R.string.author_credit));
        aboutCredit.setTextColor(activePalette.textSecondary);
        aboutCredit.setTextSize(13f);
        aboutCredit.setPadding(0, UiHelper.dp(this, 4), 0, 0);
        aboutCard.addView(aboutCredit);

        TextView btnGithub = UiHelper.createChip(this, "GitHub: github.com/MrManiesh ↗", false);
        LinearLayout.LayoutParams ghLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ghLp.topMargin = UiHelper.dp(this, 10);
        btnGithub.setLayoutParams(ghLp);
        btnGithub.setTextColor(activePalette.primary);
        btnGithub.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGithubRepo();
            }
        });
        aboutCard.addView(btnGithub);
        tabContentContainer.addView(aboutCard);
    }

    // ==================== DIALOGS & ACTIONS ====================

    private void showStudyTechniquesDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = UiHelper.dp(this, 14);
        container.setPadding(pad, pad, pad, pad);

        for (StudyMethod.Technique t : StudyMethod.getAllTechniques()) {
            LinearLayout card = UiHelper.createTonalCard(this, activePalette.bgSurfaceAlt, 20);
            TextView tvTitle = new TextView(this);
            tvTitle.setText(t.title);
            tvTitle.setTextColor(activePalette.textPrimary);
            tvTitle.setTextSize(14.5f);
            tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

            TextView tvBest = UiHelper.createPill(this, t.bestUsedFor,
                    activePalette.primaryContainer, activePalette.onPrimaryContainer);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = UiHelper.dp(this, 6);
            tvBest.setLayoutParams(bLp);

            TextView tvHow = new TextView(this);
            tvHow.setText(t.howTo);
            tvHow.setTextColor(activePalette.textSecondary);
            tvHow.setTextSize(12.5f);
            tvHow.setPadding(0, UiHelper.dp(this, 6), 0, 0);

            card.addView(tvTitle);
            card.addView(tvBest);
            card.addView(tvHow);
            container.addView(card);
        }
        sv.addView(container);

        AlertDialog techDialog = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle("Famous Study Techniques")
                .setView(sv)
                .setPositiveButton("Close", null)
                .show();
        UiHelper.styleAlertDialog(this, techDialog);
    }

    private void showLogStudyDialog(final StudySession existing, long preselectBookId, String defaultDateIso) {
        List<Book> books = repo.getBooks(false);
        if (books.isEmpty()) {
            Toast.makeText(this, "Add a book first!", Toast.LENGTH_SHORT).show();
            showBookEditorDialog(null);
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_log_study, null);
        UiHelper.themeDialogHierarchy(this, dialogView);
        final Spinner spBook = dialogView.findViewById(R.id.sp_book);
        final EditText etTopic = dialogView.findViewById(R.id.et_topic);
        final HorizontalScrollView hsvRecentTopics = dialogView.findViewById(R.id.hsv_recent_topics);
        final LinearLayout llRecentTopics = dialogView.findViewById(R.id.ll_recent_topics);
        final TextView btnStudyDate = dialogView.findViewById(R.id.btn_study_date);
        TextView btnDateToday = dialogView.findViewById(R.id.btn_date_today);
        TextView tvActiveMethod = dialogView.findViewById(R.id.tv_active_method);
        final TextView tvRevPreview = dialogView.findViewById(R.id.tv_rev_preview);
        tvRevPreview.setTextColor(activePalette.accentRevision);
        LinearLayout llDurationPresets = dialogView.findViewById(R.id.ll_duration_presets);
        final EditText etHours = dialogView.findViewById(R.id.et_hours);
        final EditText etMinutes = dialogView.findViewById(R.id.et_minutes);
        final LinearLayout llConfidence = dialogView.findViewById(R.id.ll_confidence_chips);
        final EditText etNotes = dialogView.findViewById(R.id.et_notes);

        android.content.Context dlgCtx = new android.view.ContextThemeWrapper(this, ThemeManager.getDialogThemeRes(this));
        ArrayAdapter<Book> adapter = new ArrayAdapter<>(dlgCtx, android.R.layout.simple_spinner_item, books);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBook.setAdapter(adapter);

        long targetBookId = existing != null ? existing.bookId : preselectBookId;
        if (targetBookId > 0) {
            for (int i = 0; i < books.size(); i++) {
                if (books.get(i).id == targetBookId) {
                    spBook.setSelection(i);
                    break;
                }
            }
        }

        String targetMethodId = existing != null ? existing.methodId : AppPrefs.getDefaultMethodId(this);
        final StudyMethod.Preset activePreset = StudyMethod.findById(targetMethodId);
        tvActiveMethod.setText(activePreset.title + " (Locked)");

        final String examDate = AppPrefs.getExamDate(this);
        final String[] chosenDate = {existing != null ? existing.studyDate : defaultDateIso};
        final Runnable updateSchedulePreview = new Runnable() {
            @Override
            public void run() {
                btnStudyDate.setText("Day 1: " + DateUtil.formatFriendlyDate(chosenDate[0], DateUtil.todayIso()));
                List<StudyMethod.PlannedCheckpoint> plan = activePreset.planCheckpoints(chosenDate[0], examDate);
                StringBuilder sb = new StringBuilder();
                sb.append("Scheduled: ");
                for (int i = 0; i < plan.size(); i++) {
                    if (i > 0) {
                        sb.append(" • ");
                    }
                    StudyMethod.PlannedCheckpoint cp = plan.get(i);
                    sb.append(cp.label).append(" (").append(DateUtil.formatShortDate(cp.dueDate)).append(")");
                }
                tvRevPreview.setText(sb.toString());
            }
        };
        updateSchedulePreview.run();

        btnStudyDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(chosenDate[0], new DateCallback() {
                    @Override
                    public void onPicked(String picked) {
                        chosenDate[0] = picked;
                        updateSchedulePreview.run();
                    }
                });
            }
        });
        btnDateToday.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chosenDate[0] = DateUtil.todayIso();
                updateSchedulePreview.run();
            }
        });

        final Runnable populateTopicSuggestions = new Runnable() {
            @Override
            public void run() {
                Book selectedBook = (Book) spBook.getSelectedItem();
                if (selectedBook == null) {
                    return;
                }
                List<String> recent = repo.getRecentTopicsForBook(selectedBook.id, 6);
                llRecentTopics.removeAllViews();
                if (recent.isEmpty()) {
                    hsvRecentTopics.setVisibility(View.GONE);
                } else {
                    hsvRecentTopics.setVisibility(View.VISIBLE);
                    for (final String t : recent) {
                        TextView chip = UiHelper.createChip(MainActivity.this, t, false);
                        chip.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                etTopic.setText(t);
                            }
                        });
                        llRecentTopics.addView(chip);
                    }
                }
            }
        };
        spBook.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                populateTopicSuggestions.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        populateTopicSuggestions.run();

        int initialMin = existing != null ? existing.durationMinutes : 60;
        etHours.setText(String.valueOf(initialMin / 60));
        etMinutes.setText(String.valueOf(initialMin % 60));

        if (existing != null) {
            etTopic.setText(existing.topic);
            etNotes.setText(existing.notes);
        }

        int[] presetMins = {30, 60, 90, 120, 180};
        String[] presetLabels = {"30m", "1h", "1.5h", "2h", "3h"};
        for (int i = 0; i < presetMins.length; i++) {
            final int pm = presetMins[i];
            TextView chip = UiHelper.createChip(this, presetLabels[i], false);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    etHours.setText(String.valueOf(pm / 60));
                    etMinutes.setText(String.valueOf(pm % 60));
                }
            });
            llDurationPresets.addView(chip);
        }

        final int[] selectedConfidence = {existing != null ? existing.confidence : StudySession.CONFIDENCE_NONE};
        final Runnable renderConfidenceChips = new Runnable() {
            @Override
            public void run() {
                llConfidence.removeAllViews();
                int[] vals = {
                    StudySession.CONFIDENCE_NONE,
                    StudySession.CONFIDENCE_RED,
                    StudySession.CONFIDENCE_AMBER,
                    StudySession.CONFIDENCE_GREEN
                };
                String[] names = {"None", "Weak (Red)", "Okay (Amber)", "Strong (Green)"};
                final Runnable self = this;
                for (int i = 0; i < vals.length; i++) {
                    final int val = vals[i];
                    TextView chip = UiHelper.createChip(MainActivity.this, names[i], selectedConfidence[0] == val);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedConfidence[0] = val;
                            self.run();
                        }
                    });
                    llConfidence.addView(chip);
                }
            }
        };
        renderConfidenceChips.run();

        AlertDialog.Builder builder = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(existing == null ? "Log Study Session (Day 1)" : "Edit Study Session")
                .setView(dialogView)
                .setPositiveButton(existing == null ? "Save Session" : "Update", null)
                .setNegativeButton("Cancel", null);

        if (existing != null) {
            builder.setNeutralButton("Delete", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    confirmDeleteSession(existing);
                }
            });
        }

        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                UiHelper.styleAlertDialog(MainActivity.this, dialog);
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Book selectedBook = (Book) spBook.getSelectedItem();
                        if (selectedBook == null) {
                            return;
                        }
                        String topic = etTopic.getText().toString().trim();
                        if (topic.isEmpty()) {
                            topic = selectedBook.name + " Study";
                        }
                        int h = FormatUtil.safeParseNonNegInt(etHours.getText().toString(), 0);
                        int m = FormatUtil.safeParseNonNegInt(etMinutes.getText().toString(), 0);
                        int totalMin = h * 60 + m;
                        if (totalMin <= 0) {
                            Toast.makeText(MainActivity.this,
                                    "Please enter study duration (> 0 min)", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String notes = etNotes.getText().toString().trim();
                        if (existing == null) {
                            repo.insertSession(selectedBook.id, topic, chosenDate[0], totalMin, notes,
                                    activePreset.id, examDate, selectedConfidence[0]);
                            Toast.makeText(MainActivity.this,
                                    "Logged " + FormatUtil.formatMinutes(totalMin) + " • " + activePreset.id,
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            repo.updateSession(existing.id, selectedBook.id, topic, chosenDate[0], totalMin, notes,
                                    activePreset.id, examDate, selectedConfidence[0]);
                            Toast.makeText(MainActivity.this, "Session updated", Toast.LENGTH_SHORT).show();
                        }
                        dialog.dismiss();
                        refreshUi();
                    }
                });
            }
        });
        dialog.show();
    }

    private void handleRevisionToggle(final StudySession s, final SessionRevision sr) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_log_revision, null);
        UiHelper.themeDialogHierarchy(this, view);
        TextView tvBook = view.findViewById(R.id.tv_rev_dialog_book);
        TextView tvTopic = view.findViewById(R.id.tv_rev_dialog_topic);
        TextView tvMeta = view.findViewById(R.id.tv_rev_dialog_meta);
        LinearLayout llPresets = view.findViewById(R.id.ll_rev_presets);
        final EditText etRevMin = view.findViewById(R.id.et_rev_minutes);
        final TextView btnRevDate = view.findViewById(R.id.btn_rev_date);
        TextView tvConfLabel = view.findViewById(R.id.tv_rev_confidence_label);
        final LinearLayout llRevConf = view.findViewById(R.id.ll_rev_confidence);

        int bookColor = UiHelper.parseColorSafe(s.bookColorHex, activePalette.primary);
        String stageName = RevisionScheduler.getStageLabel(sr);
        String stageHeader = stageName + " — "
                + RevisionScheduler.getStageDescription(s.methodId, sr.stage, sr.intervalDays);
        tvBook.setText(s.bookName + "  •  " + stageHeader);
        tvBook.setTextColor(bookColor);
        tvTopic.setText(s.topic);
        tvMeta.setText("Day 1: " + DateUtil.formatShortDate(s.studyDate)
                + " (" + FormatUtil.formatMinutes(s.durationMinutes) + ")"
                + "  •  Due " + DateUtil.formatShortDate(sr.dueDate));

        int defaultMin = sr.done ? sr.durationMinutes : 20;
        etRevMin.setText(String.valueOf(defaultMin));

        int[] presets = {0, 15, 20, 30, 45, 60};
        String[] presetLabels = {"0m (Quick ✓)", "15m", "20m", "30m", "45m", "1h"};
        for (int i = 0; i < presets.length; i++) {
            final int pm = presets[i];
            TextView chip = UiHelper.createChip(this, presetLabels[i], false);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    etRevMin.setText(String.valueOf(pm));
                }
            });
            llPresets.addView(chip);
        }

        final String[] revDate = {sr.done && sr.doneDate != null ? sr.doneDate : DateUtil.todayIso()};
        btnRevDate.setText(DateUtil.formatFriendlyDate(revDate[0], DateUtil.todayIso()));
        btnRevDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate(revDate[0], new DateCallback() {
                    @Override
                    public void onPicked(String picked) {
                        revDate[0] = picked;
                        btnRevDate.setText(DateUtil.formatFriendlyDate(revDate[0], DateUtil.todayIso()));
                    }
                });
            }
        });

        final boolean isAdaptive = StudyMethod.ID_ADAPTIVE.equals(s.methodId);
        tvConfLabel.setText(isAdaptive
                ? "Recall Confidence (schedules next adaptive check)"
                : "Recall Confidence (Traffic-Light)");
        final int[] chosenConf = {s.confidence > 0 ? s.confidence : StudySession.CONFIDENCE_AMBER};
        final Runnable renderRevConf = new Runnable() {
            @Override
            public void run() {
                llRevConf.removeAllViews();
                int[] vals = {
                    StudySession.CONFIDENCE_RED,
                    StudySession.CONFIDENCE_AMBER,
                    StudySession.CONFIDENCE_GREEN
                };
                String[] labels = isAdaptive
                        ? new String[] {"Hard (+2d)", "Good (+7d)", "Easy (+15d)"}
                        : new String[] {"Weak (Red)", "Okay (Amber)", "Strong (Green)"};
                final Runnable self = this;
                for (int i = 0; i < vals.length; i++) {
                    final int val = vals[i];
                    TextView chip = UiHelper.createChip(MainActivity.this, labels[i], chosenConf[0] == val);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            chosenConf[0] = val;
                            self.run();
                        }
                    });
                    llRevConf.addView(chip);
                }
            }
        };
        renderRevConf.run();

        AlertDialog.Builder b = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(sr.done ? "Revision Completed ✓" : "Complete " + stageName)
                .setView(view)
                .setPositiveButton(sr.done ? "Update" : "Mark Done ✓", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int mins = FormatUtil.safeParseNonNegInt(etRevMin.getText().toString(), 0);
                        repo.completeRevision(s.id, sr.stage, revDate[0], mins, chosenConf[0]);
                        refreshUi();
                    }
                })
                .setNegativeButton("Cancel", null);

        if (sr.done) {
            b.setNeutralButton("Uncheck", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    repo.uncompleteRevision(s.id, sr.stage);
                    refreshUi();
                }
            });
        }
        AlertDialog dlg = b.show();
        UiHelper.styleAlertDialog(this, dlg);
    }

    private void showSessionActionDialog(final StudySession s) {
        final List<String> options = new ArrayList<>();
        options.add("Edit Study Session");
        for (SessionRevision sr : s.revisions) {
            String lbl = RevisionScheduler.getStageLabel(sr);
            options.add(sr.done ? "Edit / Uncheck " + lbl : "Complete " + lbl);
        }
        options.add("Delete Session");

        AlertDialog actDlg = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(s.topic)
                .setItems(options.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            showLogStudyDialog(s, s.bookId, s.studyDate);
                        } else if (which == options.size() - 1) {
                            confirmDeleteSession(s);
                        } else {
                            int revIdx = which - 1;
                            if (revIdx >= 0 && revIdx < s.revisions.size()) {
                                handleRevisionToggle(s, s.revisions.get(revIdx));
                            }
                        }
                    }
                })
                .show();
        UiHelper.styleAlertDialog(this, actDlg);
    }

    private void confirmDeleteSession(final StudySession s) {
        AlertDialog delDlg = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle("Delete Session?")
                .setMessage("Delete \"" + s.topic + "\" and its revision checkpoints?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        repo.deleteSession(s.id);
                        refreshUi();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        UiHelper.styleAlertDialog(this, delDlg);
    }

    private void showBookEditorDialog(final Book existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_book_editor, null);
        UiHelper.themeDialogHierarchy(this, view);
        final EditText etName = view.findViewById(R.id.et_book_name);
        final Spinner spCategory = view.findViewById(R.id.sp_category);
        final EditText etGoal = view.findViewById(R.id.et_daily_goal);
        final LinearLayout llSwatches = view.findViewById(R.id.ll_color_swatches);

        List<String> cats = Arrays.asList(BOOK_CATEGORIES);
        android.content.Context dlgCtx = new android.view.ContextThemeWrapper(this, ThemeManager.getDialogThemeRes(this));
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(dlgCtx, android.R.layout.simple_spinner_item, cats);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(catAdapter);

        final String[] selectedColor = {existing != null ? existing.colorHex : UiHelper.BOOK_COLORS[0]};
        if (existing != null) {
            etName.setText(existing.name);
            etGoal.setText(String.valueOf(existing.dailyGoalMinutes));
            int catIdx = cats.indexOf(existing.category);
            if (catIdx >= 0) {
                spCategory.setSelection(catIdx);
            }
        } else {
            etGoal.setText("60");
        }

        final Runnable renderSwatches = new Runnable() {
            @Override
            public void run() {
                llSwatches.removeAllViews();
                for (final String hex : UiHelper.BOOK_COLORS) {
                    View swatch = new View(MainActivity.this);
                    int size = UiHelper.dp(MainActivity.this, 30);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                    lp.rightMargin = UiHelper.dp(MainActivity.this, 10);
                    swatch.setLayoutParams(lp);
                    GradientDrawable gd = new GradientDrawable();
                    gd.setShape(GradientDrawable.OVAL);
                    gd.setColor(Color.parseColor(hex));
                    if (hex.equalsIgnoreCase(selectedColor[0])) {
                        gd.setStroke(UiHelper.dp(MainActivity.this, 3), activePalette.textPrimary);
                    }
                    swatch.setBackground(gd);
                    final Runnable self = this;
                    swatch.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedColor[0] = hex;
                            self.run();
                        }
                    });
                    llSwatches.addView(swatch);
                }
            }
        };
        renderSwatches.run();

        AlertDialog.Builder b = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(existing == null ? "Add New Book" : "Edit Book")
                .setView(view)
                .setPositiveButton(existing == null ? "Add Book" : "Save", null)
                .setNegativeButton("Cancel", null);

        if (existing != null) {
            b.setNeutralButton(existing.archived ? "Unarchive" : "Archive", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    repo.updateBook(existing.id, existing.name, existing.category,
                            existing.dailyGoalMinutes, existing.colorHex, !existing.archived);
                    refreshUi();
                }
            });
        }

        final AlertDialog dialog = b.create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                UiHelper.styleAlertDialog(MainActivity.this, dialog);
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String name = etName.getText().toString().trim();
                        if (name.isEmpty()) {
                            Toast.makeText(MainActivity.this, "Please enter a book name", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String category = (String) spCategory.getSelectedItem();
                        int goal = FormatUtil.safeParseNonNegInt(etGoal.getText().toString(), 60);
                        if (goal < 10) {
                            goal = 10;
                        }
                        if (existing == null) {
                            repo.insertBook(name, category, goal, selectedColor[0]);
                        } else {
                            repo.updateBook(existing.id, name, category, goal, selectedColor[0], existing.archived);
                        }
                        dialog.dismiss();
                        refreshUi();
                    }
                });
            }
        });
        dialog.show();
    }

    private void showBookSessionsDialog(final Book book) {
        List<StudySession> sessions = repo.getSessionsForBook(book.id);
        ScrollView sv = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = UiHelper.dp(this, 14);
        container.setPadding(pad, pad, pad, pad);

        String todayIso = DateUtil.todayIso();
        final AlertDialog[] holder = new AlertDialog[1];
        if (sessions.isEmpty()) {
            container.addView(createEmptyCard("No sessions logged for " + book.name + " yet."));
        } else {
            for (final StudySession s : sessions) {
                LinearLayout row = UiHelper.createTonalCard(this, activePalette.bgSurfaceAlt, 20);
                TextView tvTop = new TextView(this);
                tvTop.setText(s.topic + "  •  " + FormatUtil.formatMinutes(s.durationMinutes));
                tvTop.setTextColor(activePalette.textPrimary);
                tvTop.setTextSize(14f);
                tvTop.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

                StringBuilder sb = new StringBuilder();
                sb.append(DateUtil.formatFriendlyDate(s.studyDate, todayIso)).append("  |  ");
                for (int i = 0; i < s.revisions.size(); i++) {
                    SessionRevision sr = s.revisions.get(i);
                    if (i > 0) {
                        sb.append(" • ");
                    }
                    sb.append(sr.done ? "✓" : "☐").append(RevisionScheduler.getStageLabel(sr));
                }
                TextView tvSub = new TextView(this);
                tvSub.setText(sb.toString());
                tvSub.setTextColor(activePalette.textSecondary);
                tvSub.setTextSize(12f);
                tvSub.setPadding(0, UiHelper.dp(this, 4), 0, 0);

                row.addView(tvTop);
                row.addView(tvSub);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (holder[0] != null) {
                            holder[0].dismiss();
                        }
                        showSessionActionDialog(s);
                    }
                });
                container.addView(row);
            }
        }
        sv.addView(container);

        holder[0] = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(book.name + " — All Sessions")
                .setView(sv)
                .setPositiveButton("Close", null)
                .setNeutralButton("+ Log Study", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        showLogStudyDialog(null, book.id, DateUtil.todayIso());
                    }
                })
                .show();
        UiHelper.styleAlertDialog(this, holder[0]);
    }

    private interface DateCallback {
        void onPicked(String isoDate);
    }

    private void pickDate(String initialIso, final DateCallback callback) {
        int[] ymd = DateUtil.parseIso(initialIso);
        DatePickerDialog picker = new DatePickerDialog(this,
                ThemeManager.getDialogThemeRes(this),
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        callback.onPicked(DateUtil.formatIso(year, month + 1, dayOfMonth));
                    }
                }, ymd[0], ymd[1] - 1, ymd[2]);
        picker.show();
    }

    private View createEmptyCard(String message) {
        LinearLayout card = UiHelper.createCard(this);
        TextView tv = new TextView(this);
        tv.setText(message);
        tv.setTextColor(activePalette.textMuted);
        tv.setTextSize(13.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 10), UiHelper.dp(this, 8), UiHelper.dp(this, 10));
        card.addView(tv);
        return card;
    }

    // ==================== JSON BACKUP & RESTORE ====================

    private void showBackupRestoreDialog() {
        BackupJsonCodec.BackupPayload current = repo.exportBackupPayload(
                DateUtil.todayIso(), AppPrefs.getDefaultMethodId(this), AppPrefs.getExamDate(this));
        String summary = "Current data: " + current.books.size() + " books, "
                + current.sessions.size() + " study sessions, "
                + current.sessionRevisions.size() + " revision checkpoints.\n\n"
                + "Export saves a portable .json file. Restore validates the .json file and replaces current data.";

        AlertDialog bkDlg = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle("JSON Backup & Restore")
                .setMessage(summary)
                .setPositiveButton("Export JSON", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        startExportBackup();
                    }
                })
                .setNeutralButton("Restore JSON", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        startRestoreBackup();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
        UiHelper.styleAlertDialog(this, bkDlg);
    }

    private void startExportBackup() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "studyecho_backup_" + DateUtil.todayIso() + ".json");
        try {
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Exception ex) {
            showErrorDialog("Export Unavailable", "Could not open file saver: " + ex.getMessage());
        }
    }

    private void startRestoreBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[] {"application/json", "text/plain", "application/octet-stream"});
        try {
            startActivityForResult(intent, REQ_RESTORE_JSON);
        } catch (Exception ex) {
            showErrorDialog("Restore Unavailable", "Could not open file picker: " + ex.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_JSON) {
            performExportToUri(uri);
        } else if (requestCode == REQ_RESTORE_JSON) {
            performRestoreFromUri(uri);
        }
    }

    private void performExportToUri(Uri uri) {
        try {
            BackupJsonCodec.BackupPayload payload = repo.exportBackupPayload(
                    DateUtil.todayIso(), AppPrefs.getDefaultMethodId(this), AppPrefs.getExamDate(this));
            String json = BackupJsonCodec.encode(payload);
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    throw new IOException("Unable to open output stream");
                }
                os.write(json.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            Toast.makeText(this,
                    "Backup exported (" + payload.books.size() + " books, "
                            + payload.sessions.size() + " sessions)",
                    Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            showErrorDialog("Export Failed", ex.getMessage() != null ? ex.getMessage() : "Unknown error");
        }
    }

    private void performRestoreFromUri(Uri uri) {
        try {
            String json = readUtf8FromUri(uri);
            final BackupJsonCodec.BackupPayload payload = BackupJsonCodec.decode(json);
            String dateInfo = (payload.exportedAt != null && !payload.exportedAt.isEmpty())
                    ? payload.exportedAt
                    : "unknown date";
            String msg = "Backup from: " + dateInfo + "\n"
                    + "• Books: " + payload.books.size() + "\n"
                    + "• Study Sessions: " + payload.sessions.size() + "\n"
                    + "• Revision Checkpoints: " + payload.sessionRevisions.size() + "\n\n"
                    + "Restoring will replace all current data in the app. Continue?";

            AlertDialog resDlg = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                    .setTitle("Confirm JSON Restore")
                    .setMessage(msg)
                    .setPositiveButton("Restore", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            try {
                                repo.restoreFromBackup(payload);
                                revBookFilterId = -1L;
                                selectedDateIso = DateUtil.todayIso();
                                refreshUi();
                                Toast.makeText(MainActivity.this,
                                        "Restored " + payload.sessions.size() + " study sessions",
                                        Toast.LENGTH_LONG).show();
                            } catch (Exception ex) {
                                showErrorDialog("Restore Failed",
                                        ex.getMessage() != null ? ex.getMessage() : "Database error");
                            }
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            UiHelper.styleAlertDialog(this, resDlg);
        } catch (Exception ex) {
            showErrorDialog("Invalid Backup File",
                    ex.getMessage() != null ? ex.getMessage() : "Could not read JSON backup");
        }
    }

    private String readUtf8FromUri(Uri uri) throws IOException {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Unable to open selected file");
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int total = 0;
            int read;
            while ((read = is.read(buf)) != -1) {
                total += read;
                if (total > MAX_BACKUP_BYTES) {
                    throw new IOException("Backup file is too large (> 10 MB)");
                }
                baos.write(buf, 0, read);
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void showErrorDialog(String title, String message) {
        AlertDialog errDlg = new AlertDialog.Builder(this, ThemeManager.getDialogThemeRes(this))
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
        UiHelper.styleAlertDialog(this, errDlg);
    }

    private View createFooterCredit() {
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, UiHelper.dp(this, 12), 0, UiHelper.dp(this, 6));

        TextView tvCredit = new TextView(this);
        tvCredit.setText(getString(R.string.app_name) + " v" + getAppVersionName()
                + "  •  " + getString(R.string.author_credit));
        tvCredit.setTextColor(activePalette.textMuted);
        tvCredit.setTextSize(11.5f);
        tvCredit.setGravity(Gravity.CENTER);

        TextView tvLink = new TextView(this);
        tvLink.setText("github.com/MrManiesh");
        tvLink.setTextColor(activePalette.primary);
        tvLink.setTextSize(11.5f);
        tvLink.setGravity(Gravity.CENTER);
        tvLink.setPadding(0, UiHelper.dp(this, 2), 0, 0);
        tvLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGithubRepo();
            }
        });

        footer.addView(tvCredit);
        footer.addView(tvLink);
        return footer;
    }

    private void openGithubRepo() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.github_url)));
            startActivity(intent);
        } catch (Exception ex) {
            Toast.makeText(this, getString(R.string.github_url), Toast.LENGTH_SHORT).show();
        }
    }

    private String getAppVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ex) {
            return "1.5";
        }
    }
}
