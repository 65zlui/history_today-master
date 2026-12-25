# 历史上的今天（TodayHistory）

<p align="left">
  <strong>简体中文</strong> | <a href="README.en.md">English</a>
</p>

一款结合**传统老黄历**与**历史上的今天**的 Android 应用（Kotlin），采用米黄宣纸底色与朱砂印章风格，配备**小猫史官自适应图标**与**无缝宣纸启动屏**，基于**单 Activity + 4 Fragment + Jetpack Compose 悬浮宣纸岛**架构，支持离线缓存、桌面小组件、精确闹钟每日晨报、撕历海报生成、个人纪念日与趣味问答等功能。

## 核心功能

### 1. 导航与品牌视觉
- **单 Activity + 4 Fragment**：`MainActivity` 承载 `HomeFragment`（黄历）、`FavoritesFragment`（收藏）、`InsightFragment`（趣味）、`MineFragment`（我的），采用 `show/hide` 切换保留状态。
- **Compose 悬浮宣纸岛**：`FloatingAlmanacNavBar` 常驻底部，自动适配导航栏内边距。
- **小猫史官自适应图标 & 冷启动屏**：支持 Android Adaptive Icon（宣纸底色 `#F2EBD9` + 全密度方形/圆形图标）及兼容国产 ROM 的首帧宣纸过渡层。

### 2. 老黄历 & 十二时辰实时时间轴
- 展示公历、农历、星期、**二十四节气/传统节日标签**、**每日一签诗词**、**连续打卡天数**、彭祖百忌、五行、冲煞、吉神宜趋、凶神宜忌与宜/忌。
- 盘活 `laohuangli/h` 接口，提供**当前时辰卡片 + 十二时辰横向滑动条**，自动高亮并滚动到当下时辰（兼容 `"23:00 - 00:59"`、`"11-13"` 等格式）。
- 支持**首页左右滑动切日期**与**自定义圆角月历网格弹窗**（`AlmanacDatePickerDialog`，内置「回到今天」）。

### 3. 历史上的今天（列表、筛选、搜索、收藏）
- 首页预览前 5 条事件，点击进入完整列表页（`HistoryActivity`）。
- 支持按年代筛选（全部 / 古代 / 近代 / 现代 / 收藏）、关键词实时搜索与本地收藏（独立 Compose「收藏」Tab 与列表/详情页实时同步）。

### 4. 宣纸阅读详情页（`HistoryDescActivity`）
- 自动清洗正文并添加中文首行缩进与段间距，展示字数与预计阅读时间。
- 四档字号记忆切换、实时阅读进度条、多图画廊（缩略图/手势切图/图注/全屏预览）、复制全文、文字分享与海报分享。

### 5. 「撕历风格」日历海报生成与分享
- `Canvas` 绘制 `1080×1620` 撕历海报，支持首页（自动补齐摘要与配图）与详情页生成。
- 统一圆角黄历风格预览弹窗，支持 `FileProvider` 分享及保存至相册（`Pictures/HistoryToday`）。

### 6. 桌面小组件（Widget）
- `4×2` 可拉伸黄历风格小组件（`TodayHistoryWidgetProvider`），支持刷新、打开首页与直达详情页。

### 7. 每日历史晨报（精确闹钟 + 高优先级通知）
- 接入 `SCHEDULE_EXACT_ALARM` 权限：已授权时使用 `setExactAndAllowWhileIdle()` 准点唤醒，未授权时弹窗引导开启并在返回后自动升级。
- 使用 `IMPORTANCE_HIGH` 通知渠道（`daily_morning_brief_v2`），支持开机、时间/时区变更及应用更新后自动恢复排期。

### 8. 「我的那一天」个人纪念日 / 生日历史（`MyDayActivity`）
- 支持多纪念日管理（新增、编辑、切换、长按删除），UTC 日历精确计算天数/周年/倒计时，兼容闰年 2 月 29 日，并置顶标注「同年今日」。

### 9. 趣味解读、历史问答与「我的」中心（Jetpack Compose）
- **趣味 Tab（`InsightFragment`）**：彭祖百忌/冲煞/吉神凶神白话解读 + 基于当天事件的四选一年份冷知识问答。
- **我的 Tab（`MineFragment`）**：汇总打卡天数与收藏数，集中管理「我的那一天」「我的收藏」与「每日晨报」。

### 10. 稳定性、安全与离线体验
- 按日期离线缓存（`DailyDataCache`）、错误提示条与重试按钮。
- API Key 通过 `local.properties` 注入 `BuildConfig`；日志拦截器仅在 `DEBUG` 开启；Release 包开启 R8 混淆与资源压缩；配置 Android 12+ 备份排除规则；收紧组件暴露与无障碍描述。

## 技术栈与架构
- **语言**：Kotlin `2.2.20`
- **构建**：Gradle `8.9` / AGP `8.1.2` / `compileSdk 34` / `minSdk 24` / JDK `17`
- **UI**：Single-Activity + 4 Fragment、ViewBinding + DataBinding、Jetpack Compose（`compose-bom:2024.06.00` + Material 3）
- **网络与异步**：Retrofit `2.9.0` + OkHttp `4.11.0` + RxJava `3.1.8` + Gson `2.10.1` + Picasso `2.8`
- **存储与系统**：`SharedPreferences` + Gson、AppWidget、AlarmManager、NotificationCompat、FileProvider、MediaStore

## 数据接口（聚合数据 Juhe）

| 用途 | 接口 | 参数 |
| :--- | :--- | :--- |
| 老黄历 | `http://v.juhe.cn/laohuangli/d` | `date=yyyy-MM-dd`, `key` |
| 十二时辰 | `http://v.juhe.cn/laohuangli/h` | `date=yyyy-MM-dd`, `key` |
| 历史上的今天 | `http://v.juhe.cn/todayOnhistory/queryEvent` | `date=M/d`, `key` |
| 历史事件详情 | `http://v.juhe.cn/todayOnhistory/queryDetail` | `e_id`, `key` |

> 通过 `res/xml/network_security_config.xml` 允许 `v.juhe.cn` 与 `api.juheapi.com` 明文 HTTP 请求。后续规划接入自有后端代理并隐藏第三方 Key。

## 目录结构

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
        │   │   ├── bean/        # 数据模型
        │   │   ├── data/        # CheckInStore / DailyDataCache / FavoritesStore / MyDayPrefs
        │   │   ├── network/     # RetrofitClient / ApiService
        │   │   ├── poster/      # 撕历海报绘制、预览与分享/保存
        │   │   ├── reminder/    # 每日晨报精确闹钟调度与广播接收器
        │   │   ├── ui/          # 列表、详情、我的那一天、趣味/我的、4 Fragment、自定义弹窗与悬浮岛
        │   │   ├── util/        # 时辰、节气节日、诗词、月历、排版、筛选、白话解读
        │   │   └── widget/      # 桌面小组件 Provider 与缓存
        │   └── res/             # 布局、drawable-xhdpi、Adaptive Icon、SplashScreen、备份规则
        └── test/                # 12 个本地单元测试类
```

## 构建与测试

工程目录位于仓库内层 `history_today-master/`：

1. 在 `history_today-master/local.properties`（已被 `.gitignore` 忽略）中配置聚合 Key：
   ```properties
   JUHE_HISTORY_KEY=你的历史上的今天_Key
   JUHE_LAOHUANGLI_KEY=你的老黄历_Key
   ```
2. 执行构建与测试：
   ```bash
   cd history_today-master

   # 运行 12 个单元测试类并构建 Debug APK
   ./gradlew :app:testDebugUnitTest :app:assembleDebug

   # 构建 Release 包（启用 R8 混淆与资源压缩）
   ./gradlew :app:assembleRelease

   # 安装 Debug 包到已连接设备
   ./gradlew :app:installDebug
   ```

## 变更记录（近期）
- **时辰与弹窗 DataBinding 修复（`22b9b0e`）**：修复时辰卡片与晨报弹窗变量未绑定导致的 `hint` 兜底显示问题。
- **晨报精确闹钟（`6267f74`）**：新增 `SCHEDULE_EXACT_ALARM` 与设置引导，升级高优先级通知渠道 `daily_morning_brief_v2`。
- **小猫史官图标 & 启动屏（`fd2f294`）**：更换自适应桌面图标，清理旧拼贴图与默认绿机器人，新增宣纸底色无缝冷启动屏。
- **P0/P2 工程规范整改（`22cb182`）**：抽离 Key 至 `BuildConfig`、开启 Release R8 混淆与资源压缩、隔离 `DEBUG` 日志、迁移 `TodayHistoryApp` 与 `drawable-xhdpi` 图标、补齐备份规则与无障碍描述、清理废弃文件。
- **全面审计修复（`72e6b84`）**：修复 DataBinding 迁移错误及 10 个模块的生命周期、竞态、缓存、时区与边界问题。
- **架构与核心功能**：单 Activity + 4 Fragment + Compose 悬浮宣纸岛（`cbd1146`）、节气节日/打卡/每日一签（`62b917e`）、离线缓存与重试（`e8eb048`）、撕历海报（`c0c6638`）、Compose 趣味问答（`9104ff0`）、筛选/收藏/我的那一天（`e968641`）、宣纸阅读详情页（`0db4260`）、十二时辰/小组件/晨报/自定义弹窗（`d2b1605`）。
