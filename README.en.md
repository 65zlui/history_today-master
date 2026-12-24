# TodayHistory (历史上的今天)

<p align="left">
  <a href="README.md">简体中文</a> | <strong>English</strong>
</p>

An Android application (Kotlin) that combines the **Traditional Chinese Almanac (Lao Huang Li)** with **Today in History**. Styled in warm parchment cream and deep crimson seal accents, it features offline caching, a home screen widget, daily morning brief notifications, tear-off calendar poster generation, personal anniversaries, and a Jetpack Compose insight & quiz screen.

## Core Features

### 1. Lao Huang Li & Real-Time Shichen Timeline
- Displays today's Gregorian date, lunar date, weekday, Pengzu taboos, five elements, clash/evil direction, auspicious/inauspicious deities, and Yi/Ji (suitable/avoid) items.
- Activates the `laohuangli/h` endpoint with a **current shichen card + horizontally scrollable 12-shichen timeline**, automatically highlighting and scrolling to the active time period.
- Supports both real Juhe API ranges (e.g. `"23:00 - 00:59"`, `"11:00 - 12:59"`) and short ranges (e.g. `"11-13"`).
- **Horizontal swipe date switching** on the home screen (swipe left for next day, right for previous day, avoiding gesture conflict with the shichen strip) plus a **custom rounded calendar grid dialog** (`AlmanacDatePickerDialog` with a "Back to Today" shortcut).

### 2. Today in History (List, Era Filter, Search & Favorites)
- Previews the first 5 events on the home screen; tap the footer to view the full list (`HistoryActivity`).
- Filter by era: **All / Ancient (<1840) / Early Modern (1840–1949) / Contemporary (≥1950) / Favorites**.
- Real-time keyword search across titles and dates with a clear button.
- Local favorites (`SharedPreferences` + `Gson`), synced between the list and detail screens.

### 3. Paper-Style Detail Reader (`HistoryDescActivity`)
- Cleans raw API paragraphs with Chinese first-line indents, paragraph spacing, word count, and estimated reading time.
- Top-bar **4-level font size switcher** with persistence (Small / Standard / Large / Extra Large) and a **real-time reading progress bar**.
- **Multi-image gallery** with thumbnail switcher, horizontal swipe gesture, captions with `(1/N)` counter, and tap-to-view fullscreen preview.
- Includes loading state, retry button, copy full text, text summary share, and poster share.

### 4. Tear-Off Calendar Poster Generation & Sharing
- Renders a `1080×1620` tear-off calendar poster directly via `Canvas` (crimson header, perforation dots & side notches, large red day number, weekday/lunar date, Yi/Ji tags, history event card, and photo).
- Accessible from both the **home screen** (fetches the first event's details automatically to include summary & photo, gracefully falling back if unavailable) and the **detail screen**.
- Preview dialog matches the app's rounded almanac dialog style, supporting **Share** via `FileProvider` and **Save to Gallery** (`Pictures/HistoryToday`, Android 10+ with no storage permission required).

### 5. Home Screen Widget
- Resizable `4×2` almanac-style AppWidget (`TodayHistoryWidgetProvider`).
- Shows the date, lunar date, Yi/Ji, and top historical event while reusing today's cached data; includes a manual refresh button, tap-to-open home, and direct navigation to event details.

### 6. Daily Morning Brief Notifications
- Scheduled daily via `AlarmManager.setAndAllowWhileIdle()` (no `SCHEDULE_EXACT_ALARM` permission needed), with boot recovery (`RECEIVE_BOOT_COMPLETED`).
- Custom rounded settings dialog with enable/disable toggle, custom time picker (`AlmanacTimePickerDialog`), instant preview notification, and Android 13+ `POST_NOTIFICATIONS` runtime permission handling.

### 7. "My Special Day" Anniversaries & Birthday History (`MyDayActivity`)
- Save multiple birthdays or anniversaries (add, rename, switch, long-press to delete).
- Displays days elapsed/remaining, full years passed, and countdown to the next anniversary (handles leap-year Feb 29).
- Queries that day's almanac and historical events, pinning and badging **same-year events** at the top.

### 8. Plain-Language Almanac & History Quiz (`InsightActivity` · Jetpack Compose Pilot)
- Standalone Jetpack Compose screen seamlessly coexisting with existing XML pages.
- **Plain-Language Almanac**: Local dictionary & rules translate Pengzu taboos, clash directions, and auspicious/inauspicious deities into modern Chinese with a daily one-liner (works offline; ready to swap for an LLM backend later).
- **History Quiz**: Auto-generates 4-option year-guessing questions from today's loaded historical events with progress bar, instant feedback, explanations, score summary, and "View Detail" navigation.

### 9. Offline Cache & Error Retry
- **Local daily cache** (`DailyDataCache`): Caches almanac, shichen, and history events per date to enable offline browsing and reduce API quota usage.
- **Error banner & retry**: Checks `error_code != 0` and displays a friendly banner with a **Retry** button on failure (bypassing cache to refetch).

## Tech Stack
- **Language**: Kotlin `2.2.20`
- **Build**: Gradle `8.9` / AGP `8.1.2` / `compileSdk 34` / `minSdk 24` / JDK 17
- **UI**: XML + MVP (core flow) & Jetpack Compose (`compose-bom:2024.06.00` + Material3, `InsightActivity` pilot)
- **Networking & Async**: Retrofit `2.9.0` + OkHttp `4.11.0` + RxJava3 + Gson `2.10.1` + Picasso `2.8`
- **Local Storage**: `SharedPreferences` + Gson
- **Android APIs**: AppWidget, AlarmManager, NotificationCompat, FileProvider, MediaStore

## API Endpoints (Juhe Data)

| Purpose | Endpoint | Params |
| :--- | :--- | :--- |
| Lao Huang Li | `http://v.juhe.cn/laohuangli/d` | `date=yyyy-MM-dd` |
| 12 Shichen Hours | `http://v.juhe.cn/laohuangli/h` | `date=yyyy-MM-dd` |
| Today in History | `http://v.juhe.cn/todayOnhistory/queryEvent` | `date=M/d` |
| Event Details | `http://v.juhe.cn/todayOnhistory/queryDetail` | `e_id=...` |

> Cleartext HTTP for `v.juhe.cn` and `api.juheapi.com` is allowed via `res/xml/network_security_config.xml`. When migrating to your own backend proxy, simply update `baseUrl` in `RetrofitClient` and move API keys server-side.

## Project Structure

```text
history_today-master/
├── build.gradle
└── app/
    ├── build.gradle
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/animee/todayhistory/
        │   │   ├── MainActivity.kt / MainContract.kt / MainModel.kt / MainPresenter.kt
        │   │   ├── bean/        # Data models (History / HistoryDesc / LaoHuangli / Hours)
        │   │   ├── data/        # Local stores (DailyDataCache / FavoritesStore / MyDayPrefs)
        │   │   ├── network/     # RetrofitClient / ApiService
        │   │   ├── poster/      # Tear-off poster data, Canvas renderer, dialog & share/save
        │   │   ├── reminder/    # Daily morning brief prefs, scheduler & receiver
        │   │   ├── ui/          # List, Detail, My Day, Insight (Compose)
        │   │   ├── ui/widget/   # Custom rounded calendar grid & time picker dialogs
        │   │   ├── util/        # Shichen, calendar grid, formatter, filter, date math, insights
        │   │   └── widget/      # Home screen AppWidget provider & cache
        │   └── res/             # Layouts, almanac drawables, XML configs
        └── test/                # Local unit tests (7 test classes)
```

## Build & Run

The Gradle project lives in the nested `history_today-master/` folder:

```bash
cd history_today-master

# Run unit tests and build debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Install directly onto a connected Android device
./gradlew :app:installDebug
```

## Recent Changelog
- **Device fixes & home UX**: Fixed `laohuangli/h` minute-format parsing (`"23:00 - 00:59"` / `"11:00 - 12:59"`); added offline cache, error retry banner, and horizontal swipe date switching; enriched home-screen posters with event summary & photo; refined top spacing, almanac typography, and calendar FAB size.
- **Tear-off poster**: Added `1080×1620` Canvas poster rendering, unified rounded preview dialog, share, and gallery save (`c0c6638`).
- **Compose pilot**: Added `InsightActivity` with plain-language almanac explanations and history quiz (`9104ff0`).
- **Filter/favorites/My Day**: Added era filtering, keyword search, local favorites, gallery swipe, and "My Special Day" page (`e968641`).
- **Detail reader**: Redesigned into a paper-style reader with Chinese indents, 4 font sizes, reading progress bar, gallery & fullscreen preview (`0db4260`).
- **Core features**: Added real-time shichen timeline, home screen widget, daily morning brief reminder, and custom rounded calendar/time dialogs (`d2b1605`).
- **Foundation**: Migrated from Java to Kotlin and replaced raw OkHttp with Retrofit + RxJava3 (`ecbacd5` / `4eb41e0`).

## License

MIT License
