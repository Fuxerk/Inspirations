# Inspirations

一款克制、安静的个人记录应用。把日常写进日记，把计划交给待办，把习惯留在计数里，也把看过的书、影、音、游标记在同一个地方。

使用 Jetpack Compose + Material 3 编写，界面不使用 emoji，所有图标均为 Material 矢量图标。

## 截图

<p align="center">
  <img src="docs/screenshots/diary.png" width="220" alt="日记" />
  <img src="docs/screenshots/media.png" width="220" alt="书影音游" />
  <img src="docs/screenshots/todo.png" width="220" alt="待办" />
</p>
<p align="center">
  <img src="docs/screenshots/counter.png" width="220" alt="计数" />
  <img src="docs/screenshots/stats.png" width="220" alt="统计" />
  <img src="docs/screenshots/settings.png" width="220" alt="设置" />
</p>

## 功能

- **日记**：随手记录日常，支持图片、GIF 与视频、标签和评论。
- **书影音游**：登录豆瓣账号同步标记，在应用内搜索、评分、写短评并同步回豆瓣。
- **待办**：截止日期、优先级与逾期提示。
- **计数**：自定义单位、步长与目标，记录每日打卡。
- **统计**：总计 / 年度 / 月度总览，活跃与连续天数、分布柱状图、53 周热力图、那年今天与随机漫步。
- **数据与隐私**：内容只保存在本机，支持 ZIP 备份与恢复；回收站保留 30 天；无广告、无内置账号与密钥。
- **外观**：浅色 / 深色 / 跟随系统，单一强调色 `#2789FD`，液态玻璃悬浮导航栏。

## 技术栈

- Kotlin 2.2.21 · AGP 8.13.2 · Gradle 8.13
- Jetpack Compose（BOM 2026.01.00，Material 3 1.4.0）· 单 Activity · ViewModel
- compileSdk / targetSdk 36（Android 16）· minSdk 26
- kotlinx.serialization · Android WebView · [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) 液态玻璃
- JUnit 4 · Robolectric 4.18.1 · Compose UI Test

## 构建

需要 JDK 17 与 Android SDK Platform 36、Build-Tools 36。

```bash
./gradlew :app:assembleDebug
```

Windows 下使用 `gradlew.bat`。首次导入需自行创建 `local.properties` 写入本机 SDK 路径（`sdk.dir=...`），该文件已被 `.gitignore` 忽略。生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 测试

共 142 个 JVM 单元测试（Robolectric + Compose UI Test）：

| 测试类 | 数量 | 说明 |
| --- | --- | --- |
| `AppSmokeTest` | 59 | 界面与交互冒烟测试 |
| `StatsCalcTest` | 21 | 统计、热力图、那年今天、随机漫步计算 |
| `DoubanApiTest` | 17 | 豆瓣接口、解析与标记写入 |
| `MediaDetailScreenTest` | 11 | 书影音游详情、筛选与添加面板 |
| `MediaDisplayTest` | 9 | 书影音游排序、筛选与联动计数 |
| `DiaryImageStoreTest` | 6 | 图片 / GIF / 视频导入与清理 |
| `AutoDiaryLaunchTest` | 5 | 启动时自动写日记 |
| `AppBackupArchiveTest` | 4 | ZIP 备份导出与恢复 |
| `AppRepositoryTest` | 4 | 本地数据存取与格式校验 |
| `TrashBinTest` | 4 | 回收站保留期、恢复与清理 |
| `TagUsageTest` | 2 | 标签按最近使用排序 |

Backdrop 1.0.2 以 Java 21 字节码发布，JVM 测试需 JDK 21+ 运行时，可通过 `-Pinspirations.testJavaHome=...` 或环境变量 `INSPIRATIONS_TEST_JAVA_HOME` 指定：

```bash
./gradlew :app:testDebugUnitTest -Pinspirations.testJavaHome=/path/to/jdk21
```

## 豆瓣接入

- 通过应用内 WebView 打开豆瓣官方登录页，登录成功后只读取会话 Cookie（Android Keystore AES-256-GCM 加密保存，不写入备份），也支持粘贴 Cookie 登录。
- 使用豆瓣移动端网页接口读取标记，并通过网页端条目编辑表单同步状态、评分与短评。
- 接口可能随豆瓣调整、限流或要求验证而失效；真实写入需在真机用有效登录账号验证。

## 开源许可

本项目以 [GNU General Public License v3.0](LICENSE)（GPL-3.0）协议开源，Copyright (C) 2026 Inspirations contributors。

你可以按照 GPL-3.0 的条款自由使用、修改和分发本项目的源代码；分发修改后的版本时需同样以 GPL-3.0 开源，并保留版权与许可声明。本软件按「现状」提供，不附带任何明示或暗示的担保。

## 声明

本项目为个人开源项目，与豆瓣（Douban）官方没有任何关联，也未经豆瓣认可或授权。应用内的书影音游同步功能通过豆瓣移动端网页接口与网页端条目编辑表单实现，并非豆瓣面向第三方开放的正式 API；相关接口可能随豆瓣调整、限流或要求验证而失效。请自行评估账号使用风险，并遵守豆瓣用户协议及相关法律法规。
