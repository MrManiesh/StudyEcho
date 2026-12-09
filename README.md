<div align="center">

<img src="docs/logo.png" width="116" alt="StudyEcho Logo" />

<h1>StudyEcho</h1>

<p><em>Calm, offline-first study &amp; spaced-repetition tracking with Material 3 Expressive warmth</em></p>

<p>
  <img src="https://img.shields.io/badge/ANDROID-7.0%2B-2D5A3C?style=for-the-badge&labelColor=161D18" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/PURE%20JAVA-NO%20EXTERNAL%20DEPS-2D5A3C?style=for-the-badge&labelColor=161D18" alt="Pure Java" />
  <img src="https://img.shields.io/badge/APK-~120%20KB-2D5A3C?style=for-the-badge&labelColor=161D18" alt="APK ~120 KB" />
</p>
<p>
  <img src="https://img.shields.io/badge/PRIVACY-100%25%20OFFLINE-2D5A3C?style=for-the-badge&labelColor=161D18" alt="100% Offline" />
  <a href="https://github.com/MrManiesh/StudyEcho/releases/tag/v1.9">
    <img src="https://img.shields.io/badge/LATEST%20RELEASE-V1.9-2D5A3C?style=for-the-badge&labelColor=161D18" alt="Latest Release v1.9" />
  </a>
  <a href="https://github.com/MrManiesh/StudyEcho/releases/tag/v1.10-nightly">
    <img src="https://img.shields.io/badge/NIGHTLY-V1.10-D97706?style=for-the-badge&labelColor=161D18" alt="Nightly v1.10" />
  </a>
</p>

</div>

---

**StudyEcho** is an original, lightweight Android study and revision tracker built for competitive and academic exam prep—crafted in **pure Java** with standard Android Framework APIs (`Activity`, `SQLiteOpenHelper`, `AppWidgetProvider`, Storage Access Framework) and zero third-party SDKs. Its floating pill navigation bar brings tabs and quick actions together in a Material 3 Expressive shell. The canvas moves effortlessly between soft off-white (`#F4F7F4`) and deep forest charcoal (`#0F1511`), framed by tonal surfaces (`#EBF0EC`), Forest Emerald (`#2D5A3C`), Mint (`#A8E6B8`), plus switchable **Indigo**, **Ocean**, **Terracotta**, and Android 12+ **Dynamic Colors**. Everything stays on your device—no accounts, analytics, or telemetry.

---

## Screenshots

<table>
  <tr>
    <td align="center">
      <strong>First-Launch Setup</strong><br />
      <img src="docs/screenshots/01-onboarding.jpg" width="230" alt="StudyEcho First-Launch Method Setup" />
    </td>
    <td align="center">
      <strong>Today (Dark)</strong><br />
      <img src="docs/screenshots/02-today-dark.jpg" width="230" alt="StudyEcho Today Dashboard Dark Mode" />
    </td>
    <td align="center">
      <strong>Today (Light)</strong><br />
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

---

## Spaced-Repetition Methods

During first-time setup, choose the revision schedule that fits your exam timeline. To encourage consistency, your chosen method is locked on setup (reinstall the app to switch to a fresh method):

| Method | Schedule | Best Used For |
| :--- | :--- | :--- |
| **Expanded Long-Term** *(Recommended)* | `1 · 3 · 7 · 21 · 45` | Long-term exams requiring deep retention of facts, formulas, or history months later |
| **7-Day Sprint** | `1 · 4 · 7` | Short-term sprints, weekly mock prep, and smaller modules |
| **Two-Week Intensive** | `1 · 2 · 4 · 7 · 14` | Dense facts (articles, dates, vocabulary, shortcuts) needing a Day 2 check |
| **Classic Monthly Cycle** | `1 · 3 · 7 · 14 · 30` | Balanced 1-month exam cycles with tighter spaced checkpoints |
| **Minimalist 5-Week** | `1 · 7 · 16 · 35` | Lighter long-term cadence with only 3 reviews after Day 1 |
| **Exam Countdown** | `-7 · -5 · -3 · -2` | Final-month prep timed strictly before a target exam date |
| **Adaptive Confidence** | `Hard (+2d) · Good (+7d) · Easy (+15d)` | Self-paced Leitner / SM-2 style intervals updated as you review |

---

## Highlights

- **Material 3 Expressive UI & Floating Pill Nav**: Borderless tonal rounded cards (`24dp–28dp`), soft-tinted canvas, outline icons, and a capsule bottom bar with pill highlights.
- **Expressive Theme Settings**: Switch live between **System**, **Light**, and **Dark** modes, toggle Android 12+ **Dynamic Colors**, or pick from **Forest**, **Indigo**, **Ocean**, and **Terracotta** palettes.
- **Today's Must-Follow Events & Home Widget**: Prioritizes overdue/due-today revision checkpoints alongside remaining daily book study targets—both on the Today tab and in the `StudyEcho Today Checklist` home-screen widget.
- **Traffic-Light Confidence & Techniques Guide**: Tag study and recall confidence (`Weak`, `Okay`, `Strong`) and consult the built-in guide covering Active Recall, Blurting, Feynman Technique, Interleaving, Pomodoro/50-10, and SQ3R.
- **7-Day Chart & Streaks**: Custom Canvas paired bar chart comparing daily Study vs. Revision time, overall checkmark completion progress, and active streak badge.
- **Zero-Permission JSON Backup & Restore**: Export and restore books, study sessions, and revision history via Android's Storage Access Framework (`studyecho_backup_YYYY-MM-DD.json`), including backward compatibility for legacy backups.

---

## Download & Build

Download the latest signed APK directly from [**GitHub Releases**](https://github.com/MrManiesh/StudyEcho/releases/latest).

To compile and verify locally from the CLI (requires `aapt2`, `javac` JDK 8+, `d8`, `apksigner`, `keytool`, `python3`, `zip`, and Android SDK platform `android-34`):

```bash
./build.sh
```

This runs all `LogicTest` unit tests on the JVM, compiles resources with `aapt2`, builds bytecode via `d8`, 4-byte aligns `resources.arsc`, signs the APK, and verifies it with `apksigner verify` and `aapt2 dump badging`.

---

## Project Structure

- `AndroidManifest.xml` — App manifest, launcher aliases, onboarding, settings activities, and home-screen widget receiver (`versionCode 11`, `v1.10`).
- `src/com/mrmaniesh/studyecho/`
  - `MainActivity.java` — 4-tab controller (`Today`, `Revisions`, `Books`, `Report`), Floating Pill Navigation, and study/revision dialogs.
  - `OnboardingActivity.java` — First-launch locked study method selector.
  - `SettingsActivity.java` — Expressive Settings screen (Hero Summary Card, Theme Mode toggle, Dynamic Colors switch, Accent Palette grid, and Backup/Restore).
  - `data/` — `BackupManager.java` (async SAF Replace/Merge/Undo backup), `AppPrefs.java`, `TrackerDbHelper.java` (SQLite schema v3 + migrations), `TrackerRepository.java`.
  - `logic/` — Pure-Java `StudyMethod.java`, `DateUtil.java`, `RevisionScheduler.java`, `FormatUtil.java`, `SimpleJson.java`, `BackupJsonCodec.java`.
  - `model/` — `Book`, `StudySession`, `SessionRevision`, `RevisionTask`, `RevisionLog`, `BookDailySummary`, `DayTotal`, `OverallStats`.
  - `ui/` — `ThemeManager.java`, `StudyBarChartView.java`, `UiHelper.java`.
  - `widget/` — `TodayWidgetProvider.java`.
- `res/` — Adaptive Light/Dark colors & themes, vector outline icons, layouts, and widget resources.
- `test/` — Pure-Java JVM unit tests (`LogicTest.java`).
- `build.sh` & `align_apk.py` — End-to-end CLI build & signing pipeline.

---

## 🤝 How StudyEcho Was Built

**StudyEcho** was crafted by a two-person (well, one-human, one-AI) tag team:

- **Manish Choudhary (`@MrManiesh`) — The Brain & Boss 🧠**  
  Dreamed up the product, picked the features, called the shots on UI/UX and the `1-3-7-21-45` workflow, reviewed the code, and kept the whole ship pointed in the right direction.
- **Antigravity — The Keyboard Monkey ⚡**  
  Wrote the pure Java code, wired up SQLite and the widget, compiled the APKs, and happily refactored on command without ever asking for a coffee break.

*One brought the vision and taste; the other brought infinite patience and semicolons.*

---

<div align="center">

Made with ❤️ by **Manish Choudhary** · [github.com/MrManiesh](https://github.com/MrManiesh)

</div>
