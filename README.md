# Personal OS

An **offline-first Android application** for connecting long-term life direction with everyday execution and honest activity evaluation.

Personal OS helps you define your **Life Vision**, **Personal Values**, and **8 Life Domains** (each with its own **Mission**), then translate those Missions directly into concrete **Tasks**, **Habits**, and **recurring TimeBlocks**, log **ActualActivities**, and evaluate how your real time aligns with your priorities—all stored locally on-device with zero cloud lock-in.

---

## Key Features

### 1. Life Direction & Mission Integration
- **Life Vision & Personal Values:** Define your overarching direction and guiding principles.
- **Life Domains & Missions:** Manage life domains (e.g., Career, Health, Relationships, Learning) with custom color tags and Missions.
- **Direct Mission → Activity Flow:** Schedule `TimeBlock`s or create `Task`s directly from any Life Domain without being forced to create Goals or Milestones first.

### 2. Daily Cockpit & Unified Scheduling
- **Home Cockpit:** Today's Focus, Daily Progress ring (TimeBlocks, Tasks, Habits), quick actions (`+ Schedule`, `+ Habit`, `+ Journal`), Up Next spotlight, filterable upcoming schedule (`All`, `Today`, `Next 7 Days`), and **Daily Recap**.
- **Calendar (Daily & Weekly):** Timeline and weekly rhythm overview with filters (`All`, `TimeBlocks`, `Events`, `Actual`), custom Date & Time wheel picker modal, and past-activity logging.
- **Unified Schedule Sheet:** Create `Focus Block` (with rich Notes/Instructions), `Event`, or `Log Activity` from a single consistent interface.

### 3. Continuous Recurrence & Series Management
- **Flexible Cadences:** `Once`, `Daily`, `Weekdays`, `Weekly`, `Custom` (`MON..SUN` canonical weekday selection), `4 Weeks`, and `8 Weeks`.
- **Rolling Generation Engine:** Automatically extends active recurring series asynchronously on Home launch and Calendar navigation (28-day rolling horizon, up to 180 days on far-future navigation, and at least 2 upcoming occurrences for multi-week intervals) with database-level deduplication.
- **Series Lifecycle Controls:** Edit or delete *this occurrence only*, *this & upcoming planned occurrences*, or *all planned occurrences in series* while keeping `COMPLETED`, `SKIPPED`, `CANCELLED`, historical schedules, and `ActualActivity` logs untouched.

### 4. Growth Hub & Mission Evaluation
- **Mission Evaluation:** Compare **Actual** time (from completed `ActualActivity` records only) vs. **Planned** time across Life Domains over `This Week`, `This Month`, or a `Custom` date range, including time distribution and expandable per-Mission activity breakdowns.
- **Optional Growth Tools:** Habits (binary, quantity, duration with immutable `HabitTargetHistory` snapshots), Tasks & Priorities, Goals & Milestones, Journal & Weekly Reflections, and Learning & Skills tracking.

### 5. Local Data Protection & Portability
- **Offline-First Persistence:** Local SQLite database via Room (schema `v10`, with tested incremental migrations `v1 -> v10`).
- **Backup & Restore:** Export and restore full workspace state as versioned JSON (`appSchemaVersion = 10`, backward-compatible with `v8`/`v9` backups) with reference validation and pre-restore safety snapshots.
- **Template Import:** Preview and merge structured routine/domain/goal templates with conflict-resolution strategies (`SKIP_CONFLICTS`, `IMPORT_AS_NEW`).

---

## Architecture & Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (Light: *Lively Sky & Mint* / Dark: *Deep Navy Night*)
- **Architecture:** Single-module (`:app`) pragmatic **MVVM** with unidirectional state (`StateFlow`, Coroutines) and clean package boundaries (`core`, `data`, `domain`, `ui`, `di`)
- **Database:** Room / SQLite (`PersonalOSDatabase`, `v10`) with exported schema JSONs (`app/schemas/`) and transactional invariants
- **Dependency Injection:** Hilt
- **Serialization:** `kotlinx.serialization`
- **SDK Targets:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`, JVM `17`

---

## Project Structure

```text
app/src/main/java/com/personalos/
├── core/         # Common utilities, DateTimeUtils, theme/design system, navigation
├── data/         # Room entities, DAOs, migrations, mappers, repository impls, backup/template codecs
├── domain/       # Pure Kotlin domain models, repository interfaces, use cases
├── ui/           # Compose screens, ViewModels, shared components (Home, Calendar, Growth, Profile)
└── di/           # Hilt dependency injection modules
```

---

## Getting Started

### Prerequisites
- Android Studio (recent version supporting AGP 9 / Kotlin / Java 17)
- JDK 17
- Android SDK 36

### Build & Run
```bash
# Build debug APK
./gradlew assembleDebug

# Run JVM unit tests
./gradlew testDebugUnitTest

# Run instrumented tests (requires connected device or emulator)
./gradlew connectedDebugAndroidTest
```

---

## Status
- **Version:** `0.1.0` (Offline-first MVP)
- **Verification:** Verified with **76 JVM unit tests** and **39 instrumented tests** (including Room migrations `v1 -> v10`, concurrent rolling recurrence, backup/restore, and end-to-end Compose UI workflows).
- **Future Scope:** Weekly Program Builder, optional background notifications, and multi-device sync.
