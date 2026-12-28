# 历史上的今天（TodayHistory）

<p align="left">
  <strong>简体中文</strong> | <a href="../README.en.md">English</a>
</p>

一款结合**传统老黄历**与**历史上的今天**的 Android 应用（Kotlin），采用米黄宣纸底色与朱砂印章风格，配备**小猫史官自适应图标**与**无缝宣纸启动屏**，基于**单 Activity + 4 Fragment + Jetpack Compose 悬浮宣纸岛**架构，支持离线缓存、桌面小组件、精确闹钟每日晨报、撕历海报生成、个人纪念日、「历史上的同龄人」与「朝代时间轴 · 四阶小猫史官段位」。

## ✨ 核心功能

- **单 Activity + 4 Fragment + 悬浮宣纸岛**：`MainActivity` 承载黄历 / 收藏 / 趣味 / 我的四个 Fragment，底部常驻 Compose `FloatingAlmanacNavBar`。
- **小猫史官自适应图标 & 无缝宣纸启动屏**：全密度方形/圆形图标 + Adaptive Icon（`#F2EBD9`）+ 兼容国产 ROM 的首帧宣纸过渡层。
- **老黄历 & 十二时辰实时时间轴**：公历/农历、二十四节气与传统节日、每日一签、连续打卡、十二时辰横向高亮时间条、左右滑切日期与自定义圆角月历弹窗。
- **历史上的今天（筛选 / 搜索 / 收藏）**：年代筛选（全部 / 古代 / 近代 / 现代 / 收藏）、关键词搜索、本地收藏（与底部独立 Compose「收藏」Tab 实时同步）。
- **宣纸阅读详情页**：自动清洗正文缩进与段间距、四档字号记忆、阅读进度条、多图画廊与全屏预览、复制全文与文字/海报分享。
- **撕历海报 & 同龄人海报**：`Canvas` 绘制 `1080×1620` 撕历风格海报，支持分享与保存至相册（`Pictures/HistoryToday`）。
- **桌面小组件**：`4×2` 黄历风格小组件（`TodayHistoryWidgetProvider`），支持刷新与跳转详情。
- **每日历史晨报**：接入 `SCHEDULE_EXACT_ALARM` 精确闹钟与 Android 14+ 权限引导弹窗，`IMPORTANCE_HIGH` 通知渠道（`daily_morning_brief_v2`），支持开机/时区/更新自动恢复。
- **我的那一天 & 历史上的同龄人**：多纪念日管理、UTC 精确天数/周年/倒计时、同年今日红标；内置 40+ 位古今中外历史人物同龄典故库（10–80 岁），支持切换年龄、展开典故与生成同龄人撕历海报。
- **趣味页 · 朝代时间轴 & 四阶小猫史官段位**：`黄历白话 | 历史问答 | 朝代段位` 三段胶囊切换；答对题目解锁 **书童（0 题）→ 秀才（10 题）→ 翰林（20 题）→ 太史令（40 题）**，含 4 张独立手绘小猫头像、4 阶等距对齐进度条及竖向朝代时间轴（先秦 / 秦汉 / 唐宋 / 明清 / 近现代）。
- **工程与安全**：离线缓存与错误重试；API Key 通过 `local.properties` 注入 `BuildConfig`；日志仅在 `DEBUG` 启用；Release 开启 R8 混淆与资源压缩；Android 12+ 备份排除规则；15 个本地单元测试类全覆盖。

## 🛠 构建与测试

### 1. 配置 API Key（必须）
在 `local.properties`（已被 `.gitignore` 忽略）中添加：

```properties
JUHE_HISTORY_KEY=你的历史上的今天_Key
JUHE_LAOHUANGLI_KEY=你的老黄历_Key
```

### 2. 构建、测试与安装

```bash
# 运行全部 15 个单元测试类并构建 Debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# 构建 Release 包（启用 R8 混淆与资源压缩）
./gradlew :app:assembleRelease

# 安装 Debug 包到已连接设备
./gradlew :app:installDebug
```

更多架构说明、接口文档、目录结构与完整变更记录请查看仓库根目录：[简体中文 README](../README.md) | [English README](../README.en.md)。

## 📄 许可证
本项目基于 MIT 许可证开源。
