# StudyEcho

An open-source, offline-first Android app for tracking daily study sessions, book-wise goals, and **multi-method spaced-repetition revisions** for competitive and academic exams.

Built in **pure Java** using standard Android Framework APIs (`Activity`, `android.widget.*`, `SQLiteOpenHelper`, `AppWidgetProvider`, Storage Access Framework) — no Gradle, Kotlin, AndroidX, or external dependencies.

## 📸 Screenshots

<table>
  <tr>
    <td align="center">
      <strong>First-Launch Method Setup</strong><br />
      <img src="docs/screenshots/01-onboarding.jpg" width="230" alt="StudyEcho First-Launch Method Setup" />
    </td>
    <td align="center">
      <strong>Today Dashboard (Dark)</strong><br />
      <img src="docs/screenshots/02-today-dark.jpg" width="230" alt="StudyEcho Today Dashboard Dark Mode" />
    </td>
    <td align="center">
      <strong>Today Dashboard (Light)</strong><br />
      <img src="docs/screenshots/03-today-light.jpg" width="230" alt="StudyEcho Today Dashboard Light Mode" />
    </td>
  </tr>
  <tr>
    <td align="center">
      <strong>Log Study Session</strong><br />
      <img src="docs/screenshots/04-log-study.jpg" width="230" alt="StudyEcho Log Study Session Dialog" />
    </td>
    <td align="center">
      <strong>Revisions Queue</strong><br />
      <img src="docs/screenshots/05-revisions-queue.jpg" width="230" alt="StudyEcho Revisions Queue" />
    </td>
    <td align="center">
      <strong>Books Manager</strong><br />
      <img src="docs/screenshots/06-books-manager.jpg" width="230" alt="StudyEcho Books Manager" />
    </td>
  </tr>
  <tr>
    <td align="center">
      <strong>Report &amp; Analytics</strong><br />
      <img src="docs/screenshots/07-report-analytics.jpg" width="230" alt="StudyEcho Report and Analytics" />
    </td>
    <td align="center">
      <strong>JSON Backup &amp; Restore</strong><br />
      <img src="docs/screenshots/08-backup-restore.jpg" width="230" alt="StudyEcho JSON Backup and Restore" />
    </td>
    <td align="center">
      <strong>Expressive Settings</strong><br />
      <img src="docs/screenshots/09-settings-expressive.jpg" width="230" alt="StudyEcho Material 3 Expressive Settings" />
    </td>
  </tr>
</table>

## Features

- **First-Launch Study Method Selection (Locked Setup)**:
  - On first launch, choose your preferred spaced-repetition schedule (with **"Best used for"** descriptions and a clear warning that the choice is permanent—reinstall the app to start fresh with a different method):
    - **Expanded Long-Term (`1-3-7-21-45`)** — Long-term exams where you must retain facts, formulas, or history months after studying.
    - **7-Day Sprint (`1-4-7`)** — Short-term sprints, weekly mock prep, and smaller topics.
    - **Two-Week Intensive (`1-2-4-7-14`)** — Dense facts (articles, dates, vocabulary, shortcuts) where a Day 2 check stops rapid forgetting.
    - **Classic Monthly Cycle (`1-3-7-14-30`)** — Classic 1-month exam cycle; slightly tighter intervals than `1-3-7-21-45`.
    - **Minimalist 5-Week (`1-7-16-35`)** — Minimalist long-term schedule—only 3 revisions after Day 1 across ~5 weeks.
    - **2-3-5-7 Exam Countdown** — Final-month exam countdown—revising a topic 7, 5, 3, and 2 days before a target exam date (or `+2, +3, +5, +7` fallback).
    - **Adaptive Confidence (Leitner / SM-2)** — Dynamic intervals: `Hard (+2d)`, `Good (+7d)`, `Easy (+15d)` reschedule your next check as you review.
- **Traffic-Light Tagging & Study Techniques Guide**:
  - Tag sessions `Weak (Red)`, `Okay (Amber)`, or `Strong (Green)` and access an in-app guide covering Active Recall & Blurting, Feynman Technique, Interleaving, Pomodoro / 50-10 Blocks, and SQ3R.
- **Today's Must-Follow Events**:
  - Top checklist on the **Today** tab highlighting all overdue/due-today revisions and remaining daily book study targets.
- **Android Home Screen Widget**:
  - `StudyEcho Today Checklist` (`TodayWidgetProvider`) displays pending revisions and daily progress directly on your home screen.
- **Book & Daily Goal Tracking**:
  - Manage custom books/subjects with categories, color tags, daily study goals, and per-book session history.
  - Track **study duration** and **revision duration** separately per book and per day.
- **7-Day Report & Charts**:
  - Custom Canvas paired bar chart comparing daily study vs. revision time, overall checkmark completion rate, and active study streak.
- **JSON Backup & Restore**:
  - Export and restore all books, study sessions, and `1-3-7-21-45` revision checkpoints using Android's Storage Access Framework (`studyecho_backup_YYYY-MM-DD.json`) with zero storage permissions required. Also supports importing legacy v1 backups.
- **Material 3 Expressive Design & Theme Customization**:
  - Soft tinted surfaces (`#F4F7F4` background with `#EBF0EC` borderless `24dp`–`28dp` cards in Light Forest mode), matching dark mode surfaces, and a **Floating Pill Bottom Navigation Bar** with rounded active tab indicators and clean outline icons.
  - Dedicated **Settings** screen with **System / Light / Dark** theme mode segmented toggle, Android 12+ **Dynamic Colors** toggle, and 4 switchable Expressive accent palettes (**Forest Emerald**, **Indigo Violet**, **Ocean Teal**, **Warm Terracotta**).
  - Supports Android 7.0+ (`minSdk 24`, `targetSdk 34`) with adaptive vector launcher icons.

## Project Structure

- `AndroidManifest.xml` — App manifest, launcher, onboarding, settings activities, and home-screen widget receiver (`versionCode 6`, `v1.5`).
- `src/com/antigem/rajexamtracker/`
  - `MainActivity.java` — 4-tab UI (`Today`, `Revisions`, `Books`, `Report`) with Floating Pill Bottom Navigation, dialogs, and SAF JSON backup/restore.
  - `OnboardingActivity.java` — First-launch locked study method selector.
  - `SettingsActivity.java` — Material 3 Expressive Settings screen (Hero Summary Card, Theme Mode toggle, Dynamic Colors switch, and 4-column Accent Palette selector).
  - `data/` — `AppPrefs.java`, `TrackerDbHelper.java` (SQLite schema v3 + v1->v2->v3 migrations), and `TrackerRepository.java`.
  - `logic/` — Pure-Java `StudyMethod.java`, `DateUtil.java`, `RevisionScheduler.java`, `FormatUtil.java`, `SimpleJson.java`, `BackupJsonCodec.java`.
  - `model/` — `Book`, `StudySession`, `SessionRevision`, `RevisionTask`, `RevisionLog`, `BookDailySummary`, `DayTotal`, `OverallStats`.
  - `ui/` — `ThemeManager.java`, `StudyBarChartView.java`, and `UiHelper.java`.
  - `widget/` — `TodayWidgetProvider.java`.
- `res/` — Adaptive Light/Dark colors & themes, vector icons, layouts, and widget XML.
- `test/` — Pure-Java unit tests (`LogicTest.java`).
- `build.sh` & `align_apk.py` — CLI build pipeline (`javac` unit tests, `aapt2`, `javac`, `d8`, 4-byte alignment, `keytool`, `apksigner`).

## Building from CLI

Requires `aapt2`, `javac` (JDK 8+), `d8`, `apksigner`, `keytool`, `python3`, `zip`, and Android SDK platform `android-34` (`$ANDROID_JAR`).

```bash
./build.sh
```

This runs `LogicTest` on the JVM, compiles and links resources with `aapt2`, compiles Java sources, converts bytecode with `d8`, 4-byte aligns `resources.arsc`, signs the APK, and verifies it with `apksigner verify` and `aapt2 dump badging`.

## 🤝 How StudyEcho Was Built

**StudyEcho** was crafted by a two-person (well, one-human, one-AI) tag team:

- **Manish Choudhary (`@MrManiesh`) — The Brain & Boss 🧠**
  Dreamed up the product, picked the features, called the shots on UI/UX and the `1-3-7-21-45` workflow, reviewed the code, and kept the whole ship pointed in the right direction.
- **Antigravity — The Keyboard Monkey ⚡**
  Wrote the pure Java code, wired up SQLite and the widget, compiled the APKs, and happily refactored on command without ever asking for a coffee break.

*One brought the vision and taste; the other brought infinite patience and semicolons.*

## Author

Made with ❤️ by **Manish Choudhary** — [github.com/MrManiesh](https://github.com/MrManiesh)
