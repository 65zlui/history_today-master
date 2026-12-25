# 历史上的今天（TodayHistory）

<p align="left">
  <strong>简体中文</strong> | <a href="../README.en.md">English</a>
</p>

一款结合**传统老黄历**与**历史上的今天**的 Android 应用（Kotlin），采用米黄宣纸底色与朱砂印章风格，配备**小猫史官自适应图标**与**无缝宣纸启动屏**，基于**单 Activity + 4 Fragment + Jetpack Compose 悬浮宣纸岛**架构，支持离线缓存、桌面小组件、精确闹钟每日晨报、撕历海报生成、个人纪念日与趣味问答等功能。

## ✨ 核心功能

### 1. 导航与品牌视觉
- **单 Activity + 4 Fragment**：`MainActivity` 承载 `HomeFragment`（黄历）、`FavoritesFragment`（收藏）、`InsightFragment`（趣味）、`MineFragment`（我的），采用 `show/hide` 切换保留页面状态。
- **Compose 悬浮宣纸岛导航栏**：`FloatingAlmanacNavBar` 常驻底部，自适应系统导航栏 `navigationBarsPadding()`。
- **小猫史官自适应图标 & 冷启动屏**：支持 Android Adaptive Icon（`#F2EBD9` 宣纸底色 + 全密度方形/圆形图标），搭配兼容 Android 7–16 与国产 ROM 的首帧宣纸过渡层。

### 2. 老黄历 & 十二时辰实时时间轴
- 默认展示当日公历、农历、星期、**二十四节气/传统节日标签**、**每日一签诗词**、**连续打卡天数**、彭祖百忌、五行、冲煞、吉神宜趋、凶神宜忌与宜/忌。
- 盘活 `laohuangli/h` 接口，提供**当前时辰卡片 + 十二时辰横向滑动条**，自动高亮并滚动到当下时辰（兼容 `"23:00 - 00:59"`、`"11-13"` 等多种格式）。
- 支持**首页左右滑动切换日期**（自动避开时辰条横向滚动手势冲突）及**自定义圆角月历网格弹窗**（`AlmanacDatePickerDialog`，内置「回到今天」）。

### 3. 历史上的今天（列表、筛选、搜索、收藏）
- 首页预览前 5 条事件，点击底部进入完整列表页（`HistoryActivity`）。
- 支持按年代筛选：**全部 / 古代（<1840）/ 近代（1840–1949）/ 现代（≥1950）/ 收藏**，以及标题与日期关键词实时搜索。
- 支持本地收藏/取消收藏（`FavoritesStore`），底部独立「收藏」Tab（Compose）与列表/详情页状态实时同步。

### 4. 宣纸阅读详情页（`HistoryDescActivity`）
- 自动清洗接口原始正文并添加中文全角两格缩进与段间距，展示字数与预计阅读时间。
- 顶栏支持四档字号切换与记忆（小号 / 标准 / 大号 / 特大），下方附实时阅读进度条。
- 支持**多图画廊**（缩略图切换条、左右手势切图、图注与 `(1/N)` 计数、点击全屏原比例预览），并提供一键复制全文、文字摘要分享与海报分享。

### 5. 「撕历风格」日历海报生成与分享
- 通过 `Canvas` 绘制 `1080×1620` 撕历海报（深红顶栏、撕口孔洞、大号红字日期、星期/农历、宜忌、历史事件卡片及配图）。
- 支持从首页（自动拉取首条事件详情补齐摘要与配图，失败自动降级）和详情页生成。
- 统一圆角黄历风格预览弹窗，支持通过 `FileProvider` **分享海报**以及 **保存至相册**（`Pictures/HistoryToday`）。

### 6. 桌面小组件（Widget）
- `4×2` 可拉伸传统黄历风格小组件（`TodayHistoryWidgetProvider`），展示日期、农历、宜忌与首条历史事件，支持点击刷新、打开首页或直达详情页。

### 7. 每日历史晨报（精确闹钟 + 高优先级通知）
- 接入 `SCHEDULE_EXACT_ALARM` 权限：Android 12+ 已授权时使用 `AlarmManager.setExactAndAllowWhileIdle()` 准点唤醒；未授权时自动回退并弹窗引导前往系统「闹钟和提醒」开启，返回后自动升级为精确闹钟。
- 采用 `IMPORTANCE_HIGH` 通知渠道（`daily_morning_brief_v2`），支持开机、系统时间/时区变更及应用更新后自动恢复排期。
- 自定义圆角红边设置弹窗，支持开关、双滚轮时间选择器（`AlmanacTimePickerDialog`）、立即预览及 Android 13+ `POST_NOTIFICATIONS` 权限申请。

### 8. 「我的那一天」个人纪念日 / 生日历史（`MyDayActivity`）
- 支持保存多个生日/纪念日（新增、编辑名称、切换、长按删除），展示距今已过/剩余天数、周年数与下次倒计时（UTC 日历计算避免 DST 偏移，兼容闰年 2 月 29 日）。
- 联动查询当天老黄历及同月同日历史事件，优先置顶并标注「同年今日」红标。

### 9. 趣味解读、历史问答与「我的」中心（Jetpack Compose）
- **趣味 Tab（`InsightFragment`）**：本地词典将彭祖百忌、冲煞、吉神/凶神翻译为现代白话并生成「今日一句话」；基于当天事件自动生成四选一年份冷知识问答。
- **我的 Tab（`MineFragment`）**：汇总连续打卡、累计天数、收藏数量，集中入口管理「我的那一天」「我的收藏」与「每日晨报」。

### 10. 稳定性、安全与离线体验
- **本地离线缓存**（`DailyDataCache`）：按日期缓存黄历、十二时辰与历史事件，断网可看并节省 API 额度。
- **错误提示与重试**：严格校验 `error_code != 0`，网络异常时展示提示条与「重试」按钮。
- **工程与安全规范**：API Key 通过 `local.properties` 注入 `BuildConfig`（不入库）；`HttpLoggingInterceptor` 仅在 `BuildConfig.DEBUG` 启用；Release 包开启 R8 混淆与资源压缩（`minifyEnabled true`、`shrinkResources true`）；配置 Android 12+ `backup_rules.xml` 与 `data_extraction_rules.xml` 排除临时缓存；收紧 `HistoryActivity` 及 Widget 广播暴露。

## 🏗 技术栈

| 类别 | 技术 | 版本 |
| :--- | :--- | :--- |
| 语言 | Kotlin | `2.2.20` |
| 构建 | Gradle / AGP / JDK | `8.9` / `8.1.2` / `17` |
| SDK | `minSdk` / `compileSdk` / `targetSdk` | `24` / `34` / `34` |
| UI 架构 | Single-Activity + 4 Fragment、ViewBinding + DataBinding、Jetpack Compose（Material 3） | `compose-bom:2024.06.00` |
| 网络与异步 | Retrofit + OkHttp + RxJava 3 + RxAndroid 3 | `2.9.0` / `4.11.0` / `3.1.8` / `3.0.2` |
| 解析与图片 | Gson / Picasso | `2.10.1` / `2.8` |
| 存储与系统 | SharedPreferences、AppWidget、AlarmManager、FileProvider、MediaStore | — |

## 📡 数据接口（聚合数据 Juhe）

| 用途 | 接口 | 参数 |
| :--- | :--- | :--- |
| 老黄历 | `http://v.juhe.cn/laohuangli/d` | `date=yyyy-MM-dd`, `key` |
| 十二时辰 | `http://v.juhe.cn/laohuangli/h` | `date=yyyy-MM-dd`, `key` |
| 历史上的今天 | `http://v.juhe.cn/todayOnhistory/queryEvent` | `date=M/d`, `key` |
| 历史事件详情 | `http://v.juhe.cn/todayOnhistory/queryDetail` | `e_id`, `key` |

> 通过 `res/xml/network_security_config.xml` 允许 `v.juhe.cn` 与 `api.juheapi.com` 明文 HTTP 请求。后续规划接入自有后端代理并隐藏第三方 Key。

## 🧱 目录结构

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── java/com/animee/todayhistory/
│   │   ├── TodayHistoryApp.kt     # Application 入口
│   │   ├── MainActivity.kt        # 单 Activity 容器 + 悬浮宣纸岛 + 首帧过渡层
│   │   ├── MainContract.kt / MainModel.kt / MainPresenter.kt
│   │   ├── bean/                  # History / HistoryDesc / LaoHuangli / Hours 数据模型
│   │   ├── data/                  # CheckInStore / DailyDataCache / FavoritesStore / MyDayPrefs
│   │   ├── network/               # RetrofitClient / ApiService
│   │   ├── poster/                # 撕历海报数据、Canvas 绘制、预览弹窗与分享/保存
│   │   ├── reminder/              # 每日晨报配置、精确闹钟调度与广播接收器
│   │   ├── ui/
│   │   │   ├── base/ContentURL.kt
│   │   │   ├── fragment/          # Home / Favorites / Insight / Mine Fragment
│   │   │   ├── widget/            # 悬浮宣纸岛导航栏、自定义圆角月历与时间滚轮弹窗
│   │   │   └── History* / InsightActivity / MineActivity / MyDayActivity
│   │   ├── util/                  # 时辰、节气节日、诗词、月历、排版、年代筛选、天数、白话解读
│   │   └── widget/                # TodayHistoryWidgetProvider / WidgetDataStore
│   └── res/                       # 布局、drawable-xhdpi 图标、Adaptive Icon、SplashScreen、备份规则
└── test/                          # 12 个本地单元测试类
    └── java/com/animee/todayhistory/
        ├── MainModelTest.kt
        ├── network/ContentURLTest.kt
        ├── poster/PosterDataTest.kt
        ├── reminder/MorningBriefSchedulerTest.kt
        └── util/                  # AlmanacInsight / ArticleTextFormatter / CalendarGrid /
                                   # DailyPoetry / EraFilter / MyDay / Shichen / SolarTermAndFestival
```

## 🛠 构建与测试

### 1. 配置 API Key（必须）
工程已将第三方 Key 移出源码，请在 `local.properties`（已被 `.gitignore` 忽略）中添加：

```properties
JUHE_HISTORY_KEY=你的历史上的今天_Key
JUHE_LAOHUANGLI_KEY=你的老黄历_Key
```

### 2. 构建、测试与安装

```bash
# 运行全部 12 个单元测试类并构建 Debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# 构建 Release 包（已启用 R8 混淆与资源压缩）
./gradlew :app:assembleRelease

# 直接安装 Debug 包到已连接的 Android 设备
./gradlew :app:installDebug
```

## 🔄 近期变更记录
- **时辰与弹窗修复（`22b9b0e`）**：修复 `item_shichen_chip.xml` 与 `dialog_morning_brief.xml` 的 DataBinding 变量绑定，解决所有时辰卡片退回 `hint` 默认文案「午时」的问题。
- **晨报精确闹钟升级（`6267f74`）**：接入 `SCHEDULE_EXACT_ALARM` 精确闹钟与权限引导弹窗，升级高优先级通知渠道 `daily_morning_brief_v2`。
- **品牌图标与启动屏（`fd2f294`）**：更换为小猫史官朱砂印章自适应图标，移除旧拼贴图与默认绿机器人，新增宣纸底色无缝过渡启动屏。
- **P0/P2 工程规范整改（`22cb182`）**：API Key 抽离至 `local.properties` / `BuildConfig`、Release 开启 R8 混淆与资源压缩、`DEBUG` 限定日志拦截器、迁移 `TodayHistoryApp` 与 `drawable-xhdpi` 图标、补齐备份排除规则与无障碍描述、修正 `HistoryDescContract` / `updateTime` 命名并清理废弃文件。
- **全面体检修复（`72e6b84`）**：修复 DataBinding 迁移编译错误及生命周期/弹窗泄漏、RxJava 竞态、跨天缓存污染、Widget/Receiver 超时、闰年节气与 DST 偏移等 10 个模块问题。
- **架构与功能演进**：重构为单 Activity + 4 Fragment + Compose 悬浮宣纸岛（`cbd1146`）；新增节气节日、连续打卡、每日一签（`62b917e`）、离线缓存与错误重试（`e8eb048`）、撕历海报（`c0c6638`）、Compose 趣味解读与问答（`9104ff0`）、筛选/收藏/「我的那一天」（`e968641`）、宣纸阅读详情页（`0db4260`）、十二时辰/小组件/晨报/自定义弹窗（`d2b1605`）。

## 📄 许可证
本项目基于 MIT 许可证开源。
