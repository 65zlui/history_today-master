# 历史上的今天（TodayHistory）

<p align="left">
  <strong>简体中文</strong> | <a href="README.en.md">English</a>
</p>

一款结合**传统老黄历**与**历史上的今天**的 Android 应用（Kotlin），采用温暖的米黄宣纸底色与深红印章风格，支持离线缓存、桌面小组件、每日晨报提醒、撕历海报生成、个人纪念日与趣味问答等功能。

## 核心功能

### 1. 老黄历 & 十二时辰实时时间轴
- 默认展示当日公历、农历、星期、彭祖百忌、五行、冲煞、吉神宜趋、凶神宜忌与宜/忌。
- 盘活 `laohuangli/h` 接口，提供**当前时辰卡片 + 十二时辰横向滑动条**，自动高亮并滚动到当下时辰，点击可切换查看各时辰宜忌与解释。
- 兼容聚合数据真实返回格式（如 `"23:00 - 00:59"`、`"11:00 - 12:59"`）与简写格式（如 `"11-13"`）。
- 支持**首页左右滑动切换日期**（左滑次日、右滑前日，自动避开时辰条手势冲突）及**自定义圆角月历网格弹窗**（`AlmanacDatePickerDialog`，内置「回到今天」）。

### 2. 历史上的今天（列表、筛选、搜索、收藏）
- 首页预览前 5 条事件，点击底部进入完整列表页（`HistoryActivity`）。
- 支持按年代筛选：**全部 / 古代（<1840）/ 近代（1840–1949）/ 现代（≥1950）/ 收藏**。
- 支持标题与日期关键词实时搜索（带一键清除按钮）。
- 支持本地收藏/取消收藏（`SharedPreferences` + `Gson`），列表页与详情页状态实时同步。

### 3. 宣纸阅读详情页（`HistoryDescActivity`）
- 自动清洗接口原始正文并添加中文全角两格缩进与段间距，展示字数与预计阅读时间。
- 顶栏支持四档字号切换与记忆（小号 / 标准 / 大号 / 特大），下方附实时阅读进度条。
- 支持**多图画廊**（缩略图切换条、左右手势切图、图注与 `(1/N)` 计数、点击全屏原比例预览）。
- 提供加载态、错误重试、一键复制全文、文字摘要分享与海报分享。

### 4. 「撕历风格」日历海报生成与分享
- 通过 `Canvas` 直接绘制 `1080×1620` 撕历海报（深红顶栏、撕口孔洞、大号红字日期、星期/农历、宜忌、历史事件卡片及配图）。
- 支持从**首页**（自动后台拉取首条事件详情补齐摘要与配图，失败自动降级）和**详情页**生成。
- 预览弹窗与项目整体黄历圆角弹窗风格统一，支持通过 `FileProvider` **分享海报**以及 **保存至相册**（Android 10+ 无需存储权限，`Pictures/HistoryToday`）。

### 5. 桌面小组件（Widget）
- 提供 `4×2` 可拉伸传统黄历风格小组件（`TodayHistoryWidgetProvider`）。
- 展示日期、农历、宜忌与首条历史事件，复用 App 今日缓存，支持点击右上角「刷新」更新、点击日期打开首页、点击事件直达详情页。

### 6. 每日历史晨报 / 推送提醒
- 基于 `AlarmManager.setAndAllowWhileIdle()` 实现每日定时推送（无需 `SCHEDULE_EXACT_ALARM` 权限），支持开机恢复调度。
- 自定义圆角红边设置弹窗，支持开关、自定义提醒时间（`AlmanacTimePickerDialog` 双滚轮）、立即预览一条晨报通知及 Android 13+ `POST_NOTIFICATIONS` 运行时权限申请。

### 7. 「我的那一天」个人纪念日 / 生日历史（`MyDayActivity`）
- 支持保存多个生日/纪念日（新增、编辑名称、切换、长按删除）。
- 展示距今已过/剩余天数、满多少周年、距下次纪念日倒计时（兼容闰年 2 月 29 日）。
- 联动查询那天的老黄历及同月同日历史事件，优先置顶并标注「同年今日」红标。

### 8. 趣味解读 & 历史冷知识小问答（`InsightActivity` · Jetpack Compose 试点）
- 采用 Jetpack Compose 独立实现，与现有 XML 页面无缝共存。
- **黄历白话**：内置本地词典与规则，将彭祖百忌、冲煞、吉神/凶神翻译为现代白话并生成「今日一句话」（离线秒开，预留后续替换大模型接口）。
- **历史问答**：基于当天已加载的历史事件自动生成四选一年份选择题，含进度条、正误高亮、解析、得分结算与「看详情」跳转。

### 9. 体验兜底与离线缓存
- **本地离线缓存**（`DailyDataCache`）：按日期缓存老黄历、十二时辰和历史事件，已看过的日期断网可看并节省 API 调用额度。
- **错误提示与重试**：首页补齐 `error_code != 0` 校验，网络失败或限流时展示友好提示条与「重试」按钮（点击强制跳过缓存重拉）。

## 技术栈与架构
- **语言**：Kotlin `2.2.20`
- **构建**：Gradle `8.9` / AGP `8.1.2` / `compileSdk 34` / `minSdk 24` / JDK 17
- **UI**：XML + MVP（主流程）& Jetpack Compose（`compose-bom:2024.06.00` + Material3，`InsightActivity` 试点）
- **网络与异步**：Retrofit `2.9.0` + OkHttp `4.11.0` + RxJava3 + Gson `2.10.1` + Picasso `2.8`
- **本地存储**：`SharedPreferences` + Gson（离线缓存、收藏、纪念日、晨报配置、小组件缓存）
- **系统能力**：AppWidget、AlarmManager、NotificationCompat、FileProvider、MediaStore

## 数据接口（聚合数据 Juhe）

| 用途 | 接口 | 参数 |
| :--- | :--- | :--- |
| 老黄历 | `http://v.juhe.cn/laohuangli/d` | `date=yyyy-MM-dd` |
| 十二时辰 | `http://v.juhe.cn/laohuangli/h` | `date=yyyy-MM-dd` |
| 历史上的今天 | `http://v.juhe.cn/todayOnhistory/queryEvent` | `date=M/d` |
| 历史事件详情 | `http://v.juhe.cn/todayOnhistory/queryDetail` | `e_id=...` |

> 通过 `res/xml/network_security_config.xml` 允许 `v.juhe.cn` 与 `api.juheapi.com` 明文 HTTP 请求。后续如迁移到自有后端代理，只需替换 `RetrofitClient` 的 `baseUrl` 并收回客户端 Key。

## 目录结构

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
        │   │   ├── bean/        # 数据模型（History / HistoryDesc / LaoHuangli / Hours）
        │   │   ├── data/        # 本地存储（DailyDataCache / FavoritesStore / MyDayPrefs）
        │   │   ├── network/     # RetrofitClient / ApiService
        │   │   ├── poster/      # 撕历海报数据、Canvas 绘制、预览弹窗与分享/保存
        │   │   ├── reminder/    # 每日晨报配置、调度与广播接收器
        │   │   ├── ui/          # 列表、详情、我的那一天、趣味解读（Compose）
        │   │   ├── ui/widget/   # 自定义圆角黄历月历弹窗与时间滚轮弹窗
        │   │   ├── util/        # 时辰解析、月历计算、排版、年代筛选、天数计算、白话解读
        │   │   └── widget/      # 桌面小组件 Provider 与缓存
        │   └── res/             # 布局、黄历配色 drawable、xml 配置
        └── test/                # 本地单元测试（7 个测试类）
```

## 构建与测试

工程目录位于仓库内层 `history_today-master/`：

```bash
cd history_today-master

# 运行单元测试并构建 Debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# 直接安装到已连接的 Android 设备
./gradlew :app:installDebug
```

## 变更记录（近期）
- **实机修复与首页增强**：修复 `laohuangli/h` 带分钟格式（`"23:00 - 00:59"` / `"11:00 - 12:59"`）导致的时辰误判；首页新增离线缓存、错误重试提示条、左右滑动切日期；首页生成海报自动拉取首条事件详情补齐摘要与配图；优化顶部留白、黄历行距与日历悬浮按钮尺寸。
- **撕历海报**：新增 `1080×1620` Canvas 撕历海报生成、圆角黄历风格预览弹窗、分享与保存到相册（`c0c6638`）。
- **Compose 试点**：新增 `InsightActivity`（黄历白话解读 + 历史冷知识小问答）（`9104ff0`）。
- **筛选/收藏/纪念日**：新增年代筛选、关键词搜索、本地收藏、详情页画廊左右滑及「我的那一天」专属页（`e968641`）。
- **详情页阅读体验**：重构为宣纸卡片排版、中文首行缩进、四档字号记忆、阅读进度条、多图画廊与大图预览（`0db4260`）。
- **核心功能扩展**：新增十二时辰实时时间轴、桌面小组件、每日晨报提醒与自定义圆角黄历日期/时间弹窗（`d2b1605`）。
- **基础重构**：Java 迁移至 Kotlin，网络层迁移至 Retrofit + RxJava3（`ecbacd5` / `4eb41e0`）。

## License

MIT License
