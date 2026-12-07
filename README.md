# StudyEcho

An open-source, offline-first Android app for tracking daily study sessions, book-wise goals, and **1-3-7-21-45** spaced-repetition revisions for competitive and academic exams.

Built in **pure Java** using standard Android Framework APIs (`Activity`, `android.widget.*`, `SQLiteOpenHelper`, `AppWidgetProvider`, Storage Access Framework) — no Gradle, Kotlin, AndroidX, or external dependencies.

## Features

- **1-3-7-21-45 Spaced Repetition**:
  - **Day 1**: Log a study session (book, topic/chapter, duration, notes).
  - **Day 3 (+3d)**: First quick review.
  - **Day 7 (+7d)**: Second review.
  - **Day 21 (+21d)**: Third review (monthly memory lock).
  - **Day 45 (+45d)**: Final check before mocks or exams.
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
- **Adaptive Light & Dark Theme**:
  - Supports Android 7.0+ (`minSdk 24`, `targetSdk 34`) with adaptive vector launcher icons.

## Project Structure

- `AndroidManifest.xml` — App manifest, launcher activity, and home-screen widget receiver (`versionCode 3`, `v1.2`).
- `src/com/antigem/rajexamtracker/`
  - `MainActivity.java` — Single-activity 4-tab UI (`Today`, `Revisions`, `Books`, `Report`), dialogs, and SAF JSON backup/restore.
  - `data/` — `TrackerDbHelper.java` (SQLite schema v2 + v1->v2 migration) and `TrackerRepository.java`.
  - `logic/` — Pure-Java `DateUtil.java`, `RevisionScheduler.java`, `FormatUtil.java`, `SimpleJson.java`, `BackupJsonCodec.java`.
  - `model/` — `Book`, `StudySession`, `SessionRevision`, `RevisionTask`, `RevisionLog`, `BookDailySummary`, `DayTotal`, `OverallStats`.
  - `ui/` — `StudyBarChartView.java` and `UiHelper.java`.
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
