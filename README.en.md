# TodayHistory (History Today)

<p align="left">
  <a href="README.md">简体中文</a> | <strong>English</strong>
</p>

An Android app (Kotlin) combining the **Traditional Chinese Almanac (Lao Huang Li)** with **Today in History**. Designed in a warm parchment-and-vermilion seal aesthetic, it features a **cat-historian adaptive launcher icon**, a **seamless parchment splash screen**, and a **single-Activity + 4-Fragment architecture with a persistent Jetpack Compose floating parchment navigation island**, offering offline caching, a home widget, exact-alarm morning briefs, tear-off calendar posters, personal anniversaries, **Historical Peers**, and a **Dynasty Timeline with 4-tier Cat Historian Ranks**.

## Core Features

### 1. Navigation & Brand Visuals
- **Single-Activity + 4 Fragments**: `MainActivity` hosts `HomeFragment` (Almanac), `FavoritesFragment` (Favorites), `InsightFragment` (Fun/Insights), and `MineFragment` (Me) using `show/hide` transactions to preserve state.
- **Compose Floating Island Navigation**: Persistent `FloatingAlmanacNavBar` anchored at the bottom with automatic `navigationBarsPadding()`.
- **Cat-Historian Adaptive Icon & Splash Screen**: Full-density square/round icons + Android Adaptive Icon (`#F2EBD9` parchment background) paired with an OEM-compatible first-frame parchment transition overlay.

### 2. Traditional Almanac & Real-Time Shichen Timeline
- Displays solar/lunar dates, weekday, **24 solar terms & traditional festival badges**, **daily poetry quote**, **check-in streak**, Pengzu taboos, Five Elements, Clash/Sha, auspicious/inauspicious deities, and Yi/Ji guidance.
- Uses `laohuangli/h` to power a **current Shichen card + horizontal 12-Shichen timeline**, auto-highlighting and centering the active hour (supports `"23:00 - 00:59"`, `"11-13"`, and shorthand formats).
- Supports **horizontal swipe date switching** and a **custom rounded calendar grid dialog** (`AlmanacDatePickerDialog`) with a "Back to Today" shortcut.

### 3. Today in History (List, Era Filter, Search & Favorites)
- Home preview of the top 5 events; tap through to the full list (`HistoryActivity`).
- Filter by era (**All / Ancient / Modern Era / Contemporary / Favorites**) and search by title or date keywords.
- Local favorites (`FavoritesStore`) synced live across the dedicated Compose **Favorites** tab, list screen, and detail reader.

### 4. Parchment Article Reader (`HistoryDescActivity`)
- Cleans raw API body text with Chinese full-width first-line indents and paragraph spacing, displaying word count and estimated reading time.
- 4-step persistent font sizing, live reading progress bar, **multi-image gallery** (thumbnail strip, horizontal swipe, captions, `(1/N)` counter, fullscreen viewer), copy-full-text, text share, and poster share.

### 5. Tear-Off Calendar Posters & Peer Posters
- Draws `1080×1620` tear-off calendar posters via `Canvas`, available from Home (auto-fetches top event detail for summary & photo), the Detail Reader, and **Historical Peers**.
- Unified rounded almanac preview dialog with `FileProvider` **Share** and **Save to Gallery** (`Pictures/HistoryToday`).

### 6. Home Screen Widget
- Resizable `4×2` almanac-style widget (`TodayHistoryWidgetProvider`) showing date, lunar date, Yi/Ji, and top event with quick refresh, home launch, and deep-link to event detail.

### 7. Daily Morning Brief (Exact Alarms + High-Importance Channel)
- Declares `SCHEDULE_EXACT_ALARM`: uses `AlarmManager.setExactAndAllowWhileIdle()` when permitted on Android 12+, or gracefully falls back and prompts the user to enable **Alarms & reminders** in system settings (auto-upgrading on resume).
- Uses an `IMPORTANCE_HIGH` notification channel (`daily_morning_brief_v2`), automatically rescheduling on boot, time/timezone changes, and app updates.

### 8. "My Day" & "Historical Peers"
- **My Day (`MyDayActivity`)**: Manage multiple birthdays/anniversaries (add, rename, switch, long-press delete) using DST-safe UTC math (leap-day Feb 29 compatible), pinning **"Same Year Today"** matches.
- **Historical Peers (`HistoricalPeersActivity`)**: Editorial Compose screen with 40+ curated Chinese & world historical figures across ages 10–80. Auto-calculates age from saved birthdays, lets users switch ages, expand stories, and generate tear-off **Historical Peers** posters.

### 9. Insights, History Quiz, Dynasty Timeline & 4-Tier Cat Historian Rank
- 3-segment pill toggle: **Plain Talk | History Quiz | Dynasty & Rank**.
- **Plain Talk**: Offline plain-language explanations for Pengzu taboos, Clash/Sha, and deities.
- **History Quiz**: Daily 4-choice history year quiz generated from loaded events.
- **Dynasty & Rank (`QuizProgressStore` + `DynastyHelper`)**: Correct answers unlock **Shutong / 书童 (0) → Xiucai / 秀才 (10) → Hanlin / 翰林 (20) → Taishiling / 太史令 (40)** with **4 distinct hand-drawn cat-historian avatars**, a milestone-aligned segmented progress bar (tap any rank to preview its avatar & threshold), and a vertical **Dynasty Timeline** (Pre-Qin / Qin-Han / Tang-Song / Ming-Qing / Modern).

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
        │   │   ├── data/        # CheckInStore / DailyDataCache / FavoritesStore / MyDayPrefs / QuizProgressStore
        │   │   ├── network/     # RetrofitClient / ApiService
        │   │   ├── poster/      # Tear-off & Historical Peers poster renderer, dialog & share/save
        │   │   ├── reminder/    # Exact-alarm morning brief scheduler & receiver
        │   │   ├── ui/          # List, reader, My Day, Historical Peers, Insight/Mine, 4 Fragments, dialogs & nav bar
        │   │   ├── util/        # Shichen, solar terms, poetry, dynasty, peers, calendar, formatting, filters, insights
        │   │   └── widget/      # Home widget provider & store
        │   └── res/             # Layouts, drawable-xhdpi, 4 cat rank avatars, Adaptive Icon, SplashScreen, backup rules
        └── test/                # 15 local unit test classes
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

   # Run all 15 unit test classes and build Debug APK
   ./gradlew :app:testDebugUnitTest :app:assembleDebug

   # Build Release APK (R8 minification + resource shrinking enabled)
   ./gradlew :app:assembleRelease

   # Install Debug APK to a connected Android device
   ./gradlew :app:installDebug
   ```

## Recent Changelog
- **Rank Progress Bar Alignment Fix**: Added `QuizProgressStore.overallRankProgress()` to map the 4 rank milestones (`书童=0`, `秀才=10`, `翰林=20`, `太史令=40`) evenly onto the progress bar and replaced the default `LinearProgressIndicator` stop-dot artifact.
- **Historical Peers & Dynasty Rank (`323246c`)**: Added `HistoricalPeersActivity` with tear-off poster sharing, Dynasty Timeline & 4-tier Cat Historian Rank with 4 unique avatars, cross-test fixes (dialog lifecycle, age/birth-year consistency, `rememberSaveable`, cross-entry sync), and 3 new unit test suites.
- **Shichen & Dialog DataBinding Fix (`22b9b0e`)**: Bound DataBinding variables properly in `item_shichen_chip.xml` and `dialog_morning_brief.xml` callers.
- **Exact-Alarm Morning Brief (`6267f74`)**: Added `SCHEDULE_EXACT_ALARM` with permission prompt dialog and upgraded to `IMPORTANCE_HIGH` channel `daily_morning_brief_v2`.
- **Cat-Historian Icon & Splash Screen (`fd2f294`)**: Replaced legacy icon and default robot with adaptive cat-historian seal icon and seamless parchment splash screen.
- **P0/P2 Engineering Standards (`22cb182`)**: Extracted keys to `BuildConfig`, enabled R8 + `shrinkResources`, gated OkHttp logging to `DEBUG`, added backup rules & accessibility descriptions.
- **10-Area Audit Fixes (`72e6b84`)**: Resolved DataBinding migration errors, lifecycle/dialog leaks, RxJava races, cross-day cache pollution, widget/receiver timeouts, and leap-year/DST edge cases.

## License
This project is open source under the MIT License.
