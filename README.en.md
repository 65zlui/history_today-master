# TodayHistory (History Today)

<p align="left">
  <a href="README.md">简体中文</a> | <strong>English</strong>
</p>

An Android app (Kotlin) combining the **Traditional Chinese Almanac (Lao Huang Li)** with **Today in History**. Designed in a warm parchment-and-vermilion seal aesthetic, it features a **cat-historian adaptive launcher icon**, a **seamless parchment splash screen**, and a **single-Activity + 4-Fragment architecture with a persistent Jetpack Compose floating parchment navigation island**, offering offline caching, a home widget, exact-alarm morning briefs, tear-off calendar posters, personal anniversaries, and interactive quizzes.

## Core Features

### 1. Navigation & Brand Visuals
- **Single-Activity + 4 Fragments**: `MainActivity` hosts `HomeFragment` (Almanac), `FavoritesFragment` (Favorites), `InsightFragment` (Fun/Insights), and `MineFragment` (Me) using `show/hide` transactions to preserve state.
- **Compose Floating Island Navigation**: Persistent `FloatingAlmanacNavBar` anchored at the bottom with automatic `navigationBarsPadding()`.
- **Cat-Historian Adaptive Icon & Splash Screen**: Full-density square/round icons + Android Adaptive Icon (`#F2EBD9` parchment background) paired with an OEM-compatible first-frame parchment transition overlay.

### 2. Traditional Almanac & Real-Time Shichen Timeline
- Displays solar/lunar dates, weekday, **24 solar terms & traditional festival badges**, **daily poetry quote**, **check-in streak**, Pengzu taboos, Five Elements, Clash/Sha, auspicious/inauspicious deities, and Yi/Ji guidance.
- Uses `laohuangli/h` to power a **current Shichen card + horizontal 12-Shichen timeline**, auto-highlighting and centering the active hour (supports both `"23:00 - 00:59"` and `"11-13"` formats).
- Supports **horizontal swipe date switching** and a **custom rounded calendar grid dialog** (`AlmanacDatePickerDialog`) with a "Back to Today" shortcut.

### 3. Today in History (List, Era Filter, Search & Favorites)
- Home preview of the top 5 events; tap through to the full list (`HistoryActivity`).
- Filter by era (**All / Ancient (<1840) / Modern Era (1840–1949) / Contemporary (≥1950) / Favorites**) and search by title or date keywords.
- Local favorites (`FavoritesStore`) synced live across the dedicated Compose **Favorites** tab, list screen, and detail reader.

### 4. Parchment Article Reader (`HistoryDescActivity`)
- Cleans raw API body text with Chinese full-width first-line indents and paragraph spacing, displaying word count and estimated reading time.
- 4-step persistent font sizing, live reading progress bar, **multi-image gallery** (thumbnail strip, horizontal swipe, captions, `(1/N)` counter, fullscreen viewer), copy-full-text, text summary share, and poster share.

### 5. Tear-Off Calendar Poster Generator & Sharing
- Draws a `1080×1620` tear-off calendar poster via `Canvas`, available from both Home (auto-fetches top event detail for summary & photo with graceful fallback) and the Detail Reader.
- Unified rounded almanac preview dialog with `FileProvider` **Share** and **Save to Gallery** (`Pictures/HistoryToday`).

### 6. Home Screen Widget
- Resizable `4×2` almanac-style widget (`TodayHistoryWidgetProvider`) showing date, lunar date, Yi/Ji, and top event with quick refresh, home launch, and deep-link to event detail.

### 7. Daily Morning Brief (Exact Alarms + High-Importance Channel)
- Declares `SCHEDULE_EXACT_ALARM`: uses `AlarmManager.setExactAndAllowWhileIdle()` when permitted on Android 12+, or gracefully falls back and prompts the user to enable **Alarms & reminders** in system settings (auto-upgrading on resume).
- Uses an `IMPORTANCE_HIGH` notification channel (`daily_morning_brief_v2`), automatically rescheduling on boot, time/timezone changes, and app updates.

### 8. "My Day" Personal Anniversary / Birthday History (`MyDayActivity`)
- Manage multiple birthdays/anniversaries (add, rename, switch, long-press delete), showing elapsed/remaining days, anniversary count, and countdown using UTC math (DST-safe, leap-day Feb 29 compatible).
- Loads the corresponding almanac and historical events, pinning and badging **"Same Year Today"** matches.

### 9. Insights, History Quiz & "Me" Hub (Jetpack Compose)
- **Insights Tab (`InsightFragment`)**: Offline plain-language explanations for Pengzu taboos, Clash/Sha, and deities, plus a daily 4-choice history year quiz generated from loaded events.
- **Me Tab (`MineFragment`)**: Summarizes check-in streaks, total days, and favorites count with quick access to My Day, Favorites, and Morning Brief settings.

### 10. Reliability, Security & Offline Experience
- Date-keyed offline caching (`DailyDataCache`), strict `error_code != 0` handling, and error banner with retry.
- API keys injected from `local.properties` into `BuildConfig` (never committed); `HttpLoggingInterceptor` gated behind `BuildConfig.DEBUG`; Release builds enable R8 minification & resource shrinking; Android 12+ backup exclusion rules; tightened component exports and accessibility labels.

## Tech Stack
- **Language**: Kotlin `2.2.20`
- **Build**: Gradle `8.9` / AGP `8.1.2` / `compileSdk 34` / `minSdk 24` / JDK `17`
- **UI**: Single-Activity + 4 Fragments, ViewBinding + DataBinding, Jetpack Compose (`compose-bom:2024.06.00` + Material 3)
- **Networking & Async**: Retrofit `2.9.0` + OkHttp `4.11.0` + RxJava `3.1.8` + Gson `2.10.1` + Picasso `2.8`
- **Storage & System**: `SharedPreferences` + Gson, AppWidget, AlarmManager, NotificationCompat, FileProvider, MediaStore

## APIs (Juhe Data)

| Purpose | Endpoint | Params |
| :--- | :--- | :--- |
| Daily Almanac | `http://v.juhe.cn/laohuangli/d` | `date=yyyy-MM-dd`, `key` |
| 12 Shichen Hours | `http://v.juhe.cn/laohuangli/h` | `date=yyyy-MM-dd`, `key` |
| Today in History | `http://v.juhe.cn/todayOnhistory/queryEvent` | `date=M/d`, `key` |
| Event Detail | `http://v.juhe.cn/todayOnhistory/queryDetail` | `e_id`, `key` |

> Plaintext HTTP is allowed only for `v.juhe.cn` and `api.juheapi.com` via `res/xml/network_security_config.xml`. A future backend proxy is planned to keep third-party API keys server-side.

## Project Structure

```text
history_today-master/
├── build.gradle
└── app/
    ├── build.gradle
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/animee/todayhistory/
        │   │   ├── TodayHistoryApp.kt
        │   │   ├── MainActivity.kt / MainContract.kt / MainModel.kt / MainPresenter.kt
        │   │   ├── bean/        # Data models
        │   │   ├── data/        # CheckInStore / DailyDataCache / FavoritesStore / MyDayPrefs
        │   │   ├── network/     # RetrofitClient / ApiService
        │   │   ├── poster/      # Tear-off poster renderer, dialog & share/save
        │   │   ├── reminder/    # Exact-alarm morning brief scheduler & receiver
        │   │   ├── ui/          # List, reader, My Day, Insight/Mine, 4 Fragments, dialogs & nav bar
        │   │   ├── util/        # Shichen, solar terms, poetry, calendar, formatting, filters, insights
        │   │   └── widget/      # Home widget provider & store
        │   └── res/             # Layouts, drawable-xhdpi, Adaptive Icon, SplashScreen, backup rules
        └── test/                # 12 local unit test classes
```

## Build & Test

The Android Gradle project lives in the nested `history_today-master/` directory:

1. Add your Juhe API keys to `history_today-master/local.properties` (gitignored):
   ```properties
   JUHE_HISTORY_KEY=your_history_key
   JUHE_LAOHUANGLI_KEY=your_laohuangli_key
   ```
2. Run tests and builds:
   ```bash
   cd history_today-master

   # Run all 12 unit test classes and build Debug APK
   ./gradlew :app:testDebugUnitTest :app:assembleDebug

   # Build Release APK (R8 minification + resource shrinking enabled)
   ./gradlew :app:assembleRelease

   # Install Debug APK to a connected Android device
   ./gradlew :app:installDebug
   ```

## Recent Changelog
- **Shichen & Dialog DataBinding Fix (`22b9b0e`)**: Bound DataBinding variables properly in `item_shichen_chip.xml` / `HomeFragment.kt` and `dialog_morning_brief.xml` callers, fixing every chip reverting to the `"午时"` hint.
- **Exact-Alarm Morning Brief (`6267f74`)**: Added `SCHEDULE_EXACT_ALARM` with permission prompt dialog and upgraded to `IMPORTANCE_HIGH` channel `daily_morning_brief_v2`.
- **Cat-Historian Icon & Splash Screen (`fd2f294`)**: Replaced legacy icon and default robot with adaptive cat-historian seal icon and seamless parchment splash screen.
- **P0/P2 Engineering Standards (`22cb182`)**: Extracted keys to `local.properties`/`BuildConfig`, enabled R8 + `shrinkResources`, gated OkHttp logging to `DEBUG`, moved `TodayHistoryApp` & `drawable-xhdpi` icons, added backup rules & accessibility descriptions, and cleaned up dead files.
- **10-Area Audit Fixes (`72e6b84`)**: Resolved DataBinding migration errors, lifecycle/dialog leaks, RxJava races, cross-day cache pollution, widget/receiver timeouts, and leap-year/DST edge cases.
- **Architecture & Feature Milestones**: Single-Activity + 4 Fragments + Compose floating island (`cbd1146`), solar terms/check-in/daily poetry (`62b917e`), offline cache & retry (`e8eb048`), tear-off posters (`c0c6638`), Compose insights & quiz (`9104ff0`), filters/favorites/My Day (`e968641`), parchment reader (`0db4260`), Shichen timeline/widget/morning brief/custom dialogs (`d2b1605`).
