package com.mrmaniesh.studyecho.data;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.mrmaniesh.studyecho.logic.BackupJsonCodec;
import com.mrmaniesh.studyecho.logic.DateUtil;
import com.mrmaniesh.studyecho.logic.StudyMethod;
import com.mrmaniesh.studyecho.ui.IconManager;
import com.mrmaniesh.studyecho.ui.ThemeManager;
import com.mrmaniesh.studyecho.ui.UiHelper;
import com.mrmaniesh.studyecho.widget.TodayWidgetProvider;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared SAF JSON backup, restore (Replace & Merge), pre-restore undo snapshot, and async I/O helper.
 */
public final class BackupManager {

    public static final int REQ_EXPORT_JSON = 1001;
    public static final int REQ_RESTORE_JSON = 1002;

    private static final int MAX_BACKUP_BYTES = 10 * 1024 * 1024;
    private static final String SNAPSHOT_FILE = "pre_restore_snapshot.json";

    private BackupManager() {}

    public static BackupJsonCodec.BackupPayload buildCurrentPayload(Context ctx, TrackerRepository repo) {
        BackupJsonCodec.BackupPayload payload = repo.exportBackupPayload(
                DateUtil.todayIso(),
                AppPrefs.getDefaultMethodId(ctx),
                AppPrefs.getExamDate(ctx));
        payload.themeMode = AppPrefs.getThemeMode(ctx);
        payload.accentPalette = AppPrefs.getAccentPalette(ctx);
        payload.dynamicColors = AppPrefs.isDynamicColors(ctx);
        payload.logoChoice = AppPrefs.getLogoChoice(ctx);
        return payload;
    }

    public static boolean hasPreRestoreSnapshot(Context ctx) {
        File f = new File(ctx.getFilesDir(), SNAPSHOT_FILE);
        return f.exists() && f.length() > 0;
    }

    public static void showBackupRestoreDialog(final Activity act,
                                               final TrackerRepository repo,
                                               final Runnable onDataChanged) {
        BackupJsonCodec.BackupPayload current = buildCurrentPayload(act, repo);
        String lastBackup = AppPrefs.getLastBackupAt(act);
        String lastStr = lastBackup != null ? DateUtil.formatShortDate(lastBackup) + " (" + lastBackup + ")" : "Never";

        String summary = "Current data: " + current.books.size() + " books, "
                + current.sessions.size() + " study sessions, "
                + current.sessionRevisions.size() + " revision checkpoints.\n"
                + "Last backup: " + lastStr + "\n\n"
                + "Export saves a portable .json backup (including exam date & theme settings). "
                + "Restore lets you Replace all data or Merge new items safely.";

        AlertDialog.Builder b = new AlertDialog.Builder(act, ThemeManager.getDialogThemeRes(act))
                .setTitle("JSON Backup & Restore")
                .setMessage(summary)
                .setPositiveButton("Export JSON", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        startExportBackup(act);
                    }
                })
                .setNegativeButton("Restore JSON", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        startRestoreBackup(act);
                    }
                });

        if (hasPreRestoreSnapshot(act)) {
            b.setNeutralButton("Undo Last Restore", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    confirmUndoLastRestore(act, repo, onDataChanged);
                }
            });
        } else {
            b.setNeutralButton("Close", null);
        }

        AlertDialog dlg = b.show();
        UiHelper.styleAlertDialog(act, dlg);
    }

    public static void startExportBackup(Activity act) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "studyecho_backup_" + DateUtil.todayIso() + ".json");
        try {
            act.startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Exception ex) {
            showErrorDialog(act, "Export Unavailable", "Could not open file saver: " + ex.getMessage());
        }
    }

    public static void startRestoreBackup(Activity act) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // Use */* without EXTRA_MIME_TYPES because OEM file pickers often grey out .json files
        intent.setType("*/*");
        try {
            act.startActivityForResult(intent, REQ_RESTORE_JSON);
        } catch (Exception ex) {
            showErrorDialog(act, "Restore Unavailable", "Could not open file picker: " + ex.getMessage());
        }
    }

    public static boolean handleActivityResult(final Activity act,
                                               int requestCode,
                                               int resultCode,
                                               Intent data,
                                               final TrackerRepository repo,
                                               final Runnable onDataChanged) {
        if (requestCode != REQ_EXPORT_JSON && requestCode != REQ_RESTORE_JSON) {
            return false;
        }
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_JSON) {
            performExportToUri(act, repo, uri, onDataChanged);
        } else {
            performRestoreFromUri(act, repo, uri, onDataChanged);
        }
        return true;
    }

    private static void performExportToUri(final Activity act,
                                           final TrackerRepository repo,
                                           final Uri uri,
                                           final Runnable onDone) {
        final Context appCtx = act.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final BackupJsonCodec.BackupPayload payload = buildCurrentPayload(appCtx, repo);
                    String json = BackupJsonCodec.encode(payload);
                    try (OutputStream os = openTruncatingOutputStream(appCtx, uri)) {
                        if (os == null) {
                            throw new IOException("Unable to open output stream");
                        }
                        os.write(json.getBytes(StandardCharsets.UTF_8));
                        os.flush();
                    }
                    AppPrefs.setLastBackupAt(appCtx, DateUtil.todayIso());
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            Toast.makeText(act,
                                    "Backup exported (" + payload.books.size() + " books, "
                                            + payload.sessions.size() + " sessions)",
                                    Toast.LENGTH_LONG).show();
                            if (onDone != null) {
                                onDone.run();
                            }
                        }
                    });
                } catch (final Exception ex) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showErrorDialog(act, "Export Failed",
                                    ex.getMessage() != null ? ex.getMessage() : "Unknown error");
                        }
                    });
                }
            }
        }).start();
    }

    private static OutputStream openTruncatingOutputStream(Context ctx, Uri uri) throws IOException {
        try {
            OutputStream os = ctx.getContentResolver().openOutputStream(uri, "wt");
            if (os != null) {
                return os;
            }
        } catch (Exception ignored) {
            // Fall back to default mode when provider rejects "wt"
        }
        return ctx.getContentResolver().openOutputStream(uri);
    }

    private static void performRestoreFromUri(final Activity act,
                                              final TrackerRepository repo,
                                              final Uri uri,
                                              final Runnable onDataChanged) {
        final Context appCtx = act.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = readUtf8FromUri(appCtx, uri);
                    final BackupJsonCodec.BackupPayload payload = BackupJsonCodec.decode(json);
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showRestoreChoiceDialog(act, repo, payload, onDataChanged);
                        }
                    });
                } catch (final Exception ex) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showErrorDialog(act, "Invalid Backup File",
                                    ex.getMessage() != null ? ex.getMessage() : "Could not read JSON backup");
                        }
                    });
                }
            }
        }).start();
    }

    private static void showRestoreChoiceDialog(final Activity act,
                                                final TrackerRepository repo,
                                                final BackupJsonCodec.BackupPayload payload,
                                                final Runnable onDataChanged) {
        final ThemeManager.ThemePalette p = ThemeManager.getPalette(act);
        String dateInfo = (payload.exportedAt != null && !payload.exportedAt.isEmpty())
                ? payload.exportedAt
                : "unknown date";
        final StudyMethod.Preset backupMethod = StudyMethod.findById(payload.defaultMethodId);
        final StudyMethod.Preset currentMethod = StudyMethod.findById(AppPrefs.getDefaultMethodId(act));

        ScrollView sv = new ScrollView(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = UiHelper.dp(act, 18);
        root.setPadding(pad, UiHelper.dp(act, 10), pad, UiHelper.dp(act, 6));

        StringBuilder msg = new StringBuilder();
        msg.append("Backup from: ").append(dateInfo).append("\n")
                .append("• Books: ").append(payload.books.size()).append("\n")
                .append("• Study Sessions: ").append(payload.sessions.size()).append("\n")
                .append("• Revision Checkpoints: ").append(payload.sessionRevisions.size()).append("\n")
                .append("• Backup Method: ").append(backupMethod.title);
        if (payload.examDate != null) {
            msg.append("\n• Target Exam Date: ").append(DateUtil.formatShortDate(payload.examDate));
        }
        if (payload.accentPalette != null || payload.themeMode != null) {
            msg.append("\n• Theme Included: Yes");
        }
        if (payload.books.isEmpty()) {
            msg.append("\n\n⚠ Warning: This backup contains 0 books. 'Replace All' will clear all current data.");
        }

        TextView tvSummary = new TextView(act);
        tvSummary.setText(msg.toString());
        tvSummary.setTextColor(p.textSecondary);
        tvSummary.setTextSize(13f);
        root.addView(tvSummary);

        // Method Choice Card during Restore
        LinearLayout methodBox = UiHelper.createTonalCard(act, p.bgSurfaceAlt, 20);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mbLp.topMargin = UiHelper.dp(act, 14);
        mbLp.bottomMargin = UiHelper.dp(act, 4);
        methodBox.setLayoutParams(mbLp);

        TextView tvMethodHdr = new TextView(act);
        tvMethodHdr.setText("Revision Method After Restore");
        tvMethodHdr.setTextColor(p.textPrimary);
        tvMethodHdr.setTextSize(13.5f);
        tvMethodHdr.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        methodBox.addView(tvMethodHdr);

        TextView tvMethodHint = new TextView(act);
        tvMethodHint.setText("Keep your already selected method, use the backup's method, or switch to another:");
        tvMethodHint.setTextColor(p.textMuted);
        tvMethodHint.setTextSize(11.5f);
        LinearLayout.LayoutParams mhLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mhLp.topMargin = UiHelper.dp(act, 3);
        methodBox.addView(tvMethodHint, mhLp);

        final List<StudyMethod.Preset> allPresets = StudyMethod.getAllPresets();
        final String[] selectedMethodId = {currentMethod.id};

        final LinearLayout chipRow = new LinearLayout(act);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = UiHelper.dp(act, 10);
        chipRow.setLayoutParams(crLp);
        methodBox.addView(chipRow);

        Context dlgCtx = new ContextThemeWrapper(act, ThemeManager.getDialogThemeRes(act));
        final Spinner spMethod = new Spinner(dlgCtx);
        List<String> labels = new ArrayList<>(allPresets.size());
        int currentIndex = 0;
        for (int i = 0; i < allPresets.size(); i++) {
            StudyMethod.Preset pr = allPresets.get(i);
            StringBuilder lbl = new StringBuilder(pr.title);
            boolean isCurr = pr.id.equals(currentMethod.id);
            boolean isBack = pr.id.equals(backupMethod.id);
            if (isCurr && isBack) {
                lbl.append("  (Current & Backup)");
            } else if (isCurr) {
                lbl.append("  (Current)");
            } else if (isBack) {
                lbl.append("  (From Backup)");
            }
            labels.add(lbl.toString());
            if (isCurr) {
                currentIndex = i;
            }
        }
        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(dlgCtx, android.R.layout.simple_spinner_item, labels);
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMethod.setAdapter(spAdapter);
        spMethod.setBackground(ThemeManager.roundRect(p.bgSurface, UiHelper.dp(act, 14)));
        spMethod.setPadding(UiHelper.dp(act, 10), UiHelper.dp(act, 6), UiHelper.dp(act, 10), UiHelper.dp(act, 6));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(act, 44));
        spLp.topMargin = UiHelper.dp(act, 8);
        spMethod.setLayoutParams(spLp);
        methodBox.addView(spMethod);

        final CheckBox cbReschedule = new CheckBox(act);
        cbReschedule.setText("Also update restored sessions' pending schedule to this method");
        cbReschedule.setTextColor(p.textSecondary);
        cbReschedule.setTextSize(12f);
        cbReschedule.setButtonTintList(ColorStateList.valueOf(p.primary));
        cbReschedule.setChecked(false);
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.topMargin = UiHelper.dp(act, 8);
        cbReschedule.setLayoutParams(cbLp);
        methodBox.addView(cbReschedule);

        final Runnable renderQuickChips = new Runnable() {
            @Override
            public void run() {
                chipRow.removeAllViews();
                boolean currSelected = currentMethod.id.equals(selectedMethodId[0]);
                TextView chipCurr = UiHelper.createChip(act, "Selected: " + currentMethod.id, currSelected);
                chipCurr.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        for (int i = 0; i < allPresets.size(); i++) {
                            if (allPresets.get(i).id.equals(currentMethod.id)) {
                                spMethod.setSelection(i);
                                break;
                            }
                        }
                    }
                });
                chipRow.addView(chipCurr);

                if (!backupMethod.id.equals(currentMethod.id)) {
                    boolean backSelected = backupMethod.id.equals(selectedMethodId[0]);
                    TextView chipBack = UiHelper.createChip(act, "Backup: " + backupMethod.id, backSelected);
                    chipBack.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            for (int i = 0; i < allPresets.size(); i++) {
                                if (allPresets.get(i).id.equals(backupMethod.id)) {
                                    spMethod.setSelection(i);
                                    break;
                                }
                            }
                        }
                    });
                    chipRow.addView(chipBack);
                }
            }
        };

        spMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < allPresets.size()) {
                    selectedMethodId[0] = allPresets.get(position).id;
                    renderQuickChips.run();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        spMethod.setSelection(currentIndex);
        renderQuickChips.run();

        root.addView(methodBox);
        sv.addView(root);

        AlertDialog dlg = new AlertDialog.Builder(act, ThemeManager.getDialogThemeRes(act))
                .setTitle("Restore Backup")
                .setView(sv)
                .setPositiveButton("Replace All", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        executeReplaceRestore(act, repo, payload, true,
                                selectedMethodId[0], cbReschedule.isChecked(), onDataChanged);
                    }
                })
                .setNeutralButton("Merge", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        executeMergeRestore(act, repo, payload,
                                selectedMethodId[0], cbReschedule.isChecked(), onDataChanged);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        UiHelper.styleAlertDialog(act, dlg);
    }

    private static void executeReplaceRestore(final Activity act,
                                              final TrackerRepository repo,
                                              final BackupJsonCodec.BackupPayload payload,
                                              final boolean saveUndoSnapshot,
                                              final String chosenMethodId,
                                              final boolean rescheduleSessions,
                                              final Runnable onDataChanged) {
        final Context appCtx = act.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (saveUndoSnapshot) {
                        savePreRestoreSnapshotQuietly(appCtx, repo);
                    }
                    repo.restoreFromBackup(payload);
                    AppPrefs.setDefaultMethodId(appCtx, chosenMethodId);
                    AppPrefs.setExamDate(appCtx, payload.examDate);
                    if (rescheduleSessions) {
                        repo.reapplyMethodToAllSessions(chosenMethodId, payload.examDate);
                    }
                    if (payload.themeMode != null) {
                        AppPrefs.setThemeMode(appCtx, payload.themeMode);
                    }
                    if (payload.accentPalette != null) {
                        AppPrefs.setAccentPalette(appCtx, payload.accentPalette);
                    }
                    if (payload.dynamicColors != null) {
                        AppPrefs.setDynamicColors(appCtx, payload.dynamicColors);
                    }
                    if (payload.logoChoice != null) {
                        AppPrefs.setLogoChoice(appCtx, payload.logoChoice);
                    }
                    IconManager.syncLauncherIcon(appCtx);
                    TodayWidgetProvider.requestUpdateAll(appCtx);

                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            if (onDataChanged != null) {
                                onDataChanged.run();
                            }
                            Toast.makeText(act,
                                    "Restored " + payload.sessions.size() + " sessions • Method: "
                                            + StudyMethod.findById(chosenMethodId).id,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception ex) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showErrorDialog(act, "Restore Failed",
                                    ex.getMessage() != null ? ex.getMessage() : "Database error");
                        }
                    });
                }
            }
        }).start();
    }

    private static void executeMergeRestore(final Activity act,
                                            final TrackerRepository repo,
                                            final BackupJsonCodec.BackupPayload payload,
                                            final String chosenMethodId,
                                            final boolean rescheduleSessions,
                                            final Runnable onDataChanged) {
        final Context appCtx = act.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final TrackerRepository.MergeResult mr = repo.mergeFromBackup(payload);
                    AppPrefs.setDefaultMethodId(appCtx, chosenMethodId);
                    if (AppPrefs.getExamDate(appCtx) == null && payload.examDate != null) {
                        AppPrefs.setExamDate(appCtx, payload.examDate);
                    }
                    if (rescheduleSessions) {
                        repo.reapplyMethodToAllSessions(chosenMethodId, AppPrefs.getExamDate(appCtx));
                    }
                    TodayWidgetProvider.requestUpdateAll(appCtx);

                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            if (onDataChanged != null) {
                                onDataChanged.run();
                            }
                            String summary = "Merged: " + mr.booksAdded + " books, "
                                    + mr.sessionsAdded + " sessions added";
                            if (mr.sessionsSkipped > 0) {
                                summary += " (" + mr.sessionsSkipped + " skipped)";
                            }
                            Toast.makeText(act, summary, Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (final Exception ex) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showErrorDialog(act, "Merge Failed",
                                    ex.getMessage() != null ? ex.getMessage() : "Database error");
                        }
                    });
                }
            }
        }).start();
    }

    private static void confirmUndoLastRestore(final Activity act,
                                               final TrackerRepository repo,
                                               final Runnable onDataChanged) {
        final Context appCtx = act.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = readInternalSnapshot(appCtx);
                    final BackupJsonCodec.BackupPayload prev = BackupJsonCodec.decode(json);
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            AlertDialog dlg = new AlertDialog.Builder(act, ThemeManager.getDialogThemeRes(act))
                                    .setTitle("Undo Last Restore?")
                                    .setMessage("Revert back to your previous snapshot ("
                                            + prev.books.size() + " books, "
                                            + prev.sessions.size() + " sessions)?")
                                    .setPositiveButton("Revert Now", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            executeReplaceRestore(act, repo, prev, false,
                                                    prev.defaultMethodId, false, onDataChanged);
                                        }
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            UiHelper.styleAlertDialog(act, dlg);
                        }
                    });
                } catch (final Exception ex) {
                    act.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (act.isFinishing() || act.isDestroyed()) {
                                return;
                            }
                            showErrorDialog(act, "Undo Unavailable",
                                    ex.getMessage() != null ? ex.getMessage() : "Snapshot invalid");
                        }
                    });
                }
            }
        }).start();
    }

    private static void savePreRestoreSnapshotQuietly(Context ctx, TrackerRepository repo) {
        try {
            BackupJsonCodec.BackupPayload current = buildCurrentPayload(ctx, repo);
            String json = BackupJsonCodec.encode(current);
            File f = new File(ctx.getFilesDir(), SNAPSHOT_FILE);
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(json.getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
        } catch (Exception ignored) {
        }
    }

    private static String readInternalSnapshot(Context ctx) throws IOException {
        File f = new File(ctx.getFilesDir(), SNAPSHOT_FILE);
        if (!f.exists()) {
            throw new IOException("No pre-restore snapshot found");
        }
        try (FileInputStream fis = new FileInputStream(f)) {
            return readAllUtf8(fis);
        }
    }

    private static String readUtf8FromUri(Context ctx, Uri uri) throws IOException {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Unable to open selected file");
            }
            return readAllUtf8(is);
        }
    }

    private static String readAllUtf8(InputStream is) throws IOException {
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

    private static void showErrorDialog(Activity act, String title, String message) {
        AlertDialog errDlg = new AlertDialog.Builder(act, ThemeManager.getDialogThemeRes(act))
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
        UiHelper.styleAlertDialog(act, errDlg);
    }
}
