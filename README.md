# 校园助手 UniMate

面向大学生的开源离线校园效率工具，采用 **Kotlin + Jetpack Compose + Material Design 3** 构建，适配 **Android 8.0 (API 26) 及以上**系统。

## 功能概览

- **智能课表**：7×12 周视图网格、周次切换与开学日期校准、自定义第 1–12 节作息时间、自定义渐变或本地图片背景、1080×1920 高清长图导出与分享，支持导入教务系统导出的 `.doc`（RTF/HTML）与 `.docx` 课表文件（自动识别单双周、多段周次、教师与教室）。
- **生活费记账**：默认基础预算为 `0` 元，添加生活费入账自动增加剩余额度；支持修改消费/入账日期与时间、支出分类占比环形图、近 7 天 / 近 6 月消费趋势折线图、按日聚合账单卡、**长按弹出操作抽屉删除 + 4.5 秒延迟落盘撤销**、以及 UTF-8 BOM CSV 导出。
- **课程起床闹钟**：根据课表未来 7 天首节课自动提前计算起床时间，支持仅早课模式、无课日兜底闹钟、单日跳过、自定义手动闹钟、调用系统时钟（`AlarmClock`）及锁屏全屏响铃界面。
- **待办与提醒**：支持关联课程，区分 **普通（黄色 `#F59E0B`）** 与 **紧急（红色 `#DC2626`）** 优先级；未完成普通/紧急待办自动常驻通知栏并支持一键标为已完成；紧急待办支持自定义高频循环提醒（如每 2 小时 3 次）。
- **实用工具与今日概览**：今日概览聚合页、可自定义电子学生证与个人信息卡片（默认全空）、宿舍 AA 分摊与最少转账结算计算器、桌面小组件（今日课表 / 生活费与待办）、离线 JSON 全量备份与恢复。
- **个性化外观**：支持跟随系统 / 浅色 / 深色模式，提供学院靛蓝、青苔翠绿、暖阳琥珀及 Android 12+ 动态取色。

## 隐私与开源说明

- **100% 本地离线存储**：应用不申请网络权限，无任何数据收集、分析统计或云端上传。
- **纯净零预置数据**：默认不包含任何个人姓名、学号、学校、课表或特定作息信息，首次打开即为干净空状态。
- 本项目使用 **MIT License** 开源。

## 技术栈

- Kotlin 2.0.21 + Coroutines
- Jetpack Compose BOM 2024.10.01 + Material Design 3
- Room 2.6.1 + DataStore Preferences 1.1.1
- Android AppWidget (`RemoteViews`) + `AlarmManager`
- Gradle 8.11.1 + AGP 8.7.2 + KSP 2.0.21-1.0.28

## 本地构建

- 环境要求：JDK 17+（推荐 JDK 17/21）、Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)。
- 使用 Android Studio 直接打开本项目根目录，或执行：

```bash
./gradlew assembleDebug
```

Windows PowerShell：

```powershell
.\gradlew.bat assembleDebug
```

若工作目录路径包含非 ASCII 字符，可附加 `-Pandroid.overridePathCheck=true`。

## 许可证

[MIT License](LICENSE)
