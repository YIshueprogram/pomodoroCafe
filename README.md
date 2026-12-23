# 番茄咖啡 (PomodoroCafe) 🍅

一款二次元风格的手机番茄钟 App，采用 **Kotlin + Jetpack Compose + Material 3** 原生开发，最终产出 **APK** 安卓安装包。

UI 参考 p3R 的简约设计风格，配合丝滑的平滑过渡动画。

> 🎮 **核心理念**：把「专注学习」变成「抽卡养成」—— 每完成一个番茄钟就积累经验升级，升级送卡包，抽卡集齐全图鉴。让坚持变得有奖励、有期待。

<div align="center">

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=android)](https://developer.android.com/jetpack/compose)
[![minSdk](https://img.shields.io/badge/minSdk-24-3DDC84?logo=android)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

</div>

---

## ✨ 功能清单

| 功能 | 说明 |
|------|------|
| 🍅 番茄钟计时 | 专注 / 短休息 / 长休息 三阶段，自动循环切换 |
| ⚙️ 自定义时长 | 专注 / 短休 / 长休分钟数可自由设定并保存，即时生效 |
| 🔁 循环次数 | 设定「专注 → 休息」循环 N 轮，完成后自动停止，可一键开启新一轮 |
| 📊 学习时长统计 | 按实际专注时长累计，首页直观展示「今日学了 X 小时 Y 分钟」+ 8 小时目标进度 + 近 7 天柱状图 |
| 🗓️ 学习日历 | 月历可翻看任意月份，每天用热力色深浅 + 分钟数标记专注时长，点选任意一天查看当天详细统计（突破 7 天限制） |
| 🎨 平滑动画 | 进度环、颜色过渡、打钩动效、柱状图均用 `animateFloatAsState` 实现 |
| ⏰ 后台计时 | 前台 Service + Partial WakeLock + 真实时间戳驱动 + 状态持久化；切 App / 熄屏 / 进程被杀后按真实时间补算，不会暂停或走慢，设置里可一键加入电池优化白名单 |
| 🎮 等级系统 | 专注按**实际专注秒数**精确攒经验（用了多久加多久，不足 1 分钟的秒数累积不丢）→ 升级 → 送卡包 |
| 🎴 抽卡玩法 | 卡包抽卡，**不重复抽取**，集齐全图鉴 |
| 📚 卡牌仓库 | 展示收集进度（已获得 / 总数），未抽到的显示为 "?" |
| ✅ 待办打钩 | 可交互打钩，未完成/已完成分区展示 |
| 📝 日记 | 标题 + 内容 + 心情星级 |
| 📅 日程 | 添加日程安排 |
| 🎵 音乐导入 | 从手机选择本地歌曲，拷贝入库，支持播放/暂停/上一首/下一首/进度拖动 |

---

## 🚀 打包成 APK（必读）

### 第一步：安装环境

1. **安装 JDK 17**：到 [Adoptium](https://adoptium.net/) 下载 Temurin 17 并安装。
2. **安装 Android Studio**：到 [官网](https://developer.android.com/studio) 下载安装。
   - 首次启动会引导你下载 **Android SDK**，一路默认即可。

### 第二步：打开项目

1. 打开 Android Studio → `File` → `Open`
2. 选择本项目的根目录 `PomodoroCafe/`
3. 等待 Gradle 同步完成（首次会下载依赖，需要几分钟，需要联网）

### 第三步：生成 APK

**方式 A（图形界面，推荐）**
1. 菜单栏 `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`
2. 等待构建完成，右下角弹窗点击 `locate` 即可找到 APK
3. APK 路径：`PomodoroCafe/app/build/outputs/apk/debug/app-debug.apk`

**方式 B（命令行）**
```bash
cd PomodoroCafe
./gradlew assembleDebug
```

### 第四步：安装到手机

- 把 `app-debug.apk` 传到手机，点击安装即可（需允许"未知来源"安装）
- 或用数据线连接手机开启 USB 调试后：`./gradlew installDebug`

---

## 🎴 替换成你的二次元卡面（重要）

卡牌占位图在 `app/src/main/assets/cards/` 目录下：

| 文件 | 稀有度 |
|------|--------|
| `placeholder_n.png` | N（灰） |
| `placeholder_r.png` | R（绿） |
| `placeholder_sr.png` | SR（蓝） |
| `placeholder_ssr.png` | SSR（金） |

**如何替换：**
1. 把你截图/收藏的二次元图，裁剪成 **3:4 竖版**（建议 300×400 以上）
2. 按稀有度覆盖同名文件（或新增文件，并修改 `CardCatalog.kt` 里的 `imagePath` 和卡名）
3. 卡片名称在 `data/CardCatalog.kt` 的 `CARD_POOL` 里自由修改

> 想加更多卡？在 `CARD_POOL` 里追加 `CardEntity(新id, "卡名", 稀有度, "cards/你的图.png")` 即可，仓库进度会自动更新总数。

---

## 📁 项目结构

```
app/src/main/java/com/pomodoro/cafe/
├── PomodoroApp.kt          # Application
├── MainActivity.kt         # 入口 Activity（权限申请）
├── data/                   # Room 数据库、实体、DAO、卡池
│   ├── AppDatabase.kt
│   ├── TaskEntity.kt / DiaryEntity.kt / ScheduleEntity.kt
│   ├── CardEntity.kt / PlayerEntity.kt
│   ├── CardCatalog.kt      # ★ 卡池定义（改卡名/加卡在这）
│   └── *_Dao.kt
├── domain/                 # 业务逻辑
│   ├── TimerEngine.kt      # 计时状态机
│   ├── LevelSystem.kt      # 等级/经验
│   └── GachaEngine.kt      # 抽卡（不重复）
├── service/TimerService.kt # 前台计时服务
├── service/MusicPlayer.kt  # 音乐播放器（Media3 单例）
└── ui/
    ├── theme/Theme.kt      # p3R 简约配色
    ├── MainViewModel.kt    # 整合所有业务
    ├── PomodoroAppRoot.kt  # 导航 + 底部栏
    ├── GlobalOverlay.kt    # 提示/抽卡弹窗
    └── screens/
        ├── TimerScreen.kt  # 番茄钟
        ├── TaskScreen.kt   # 待办打钩
        ├── CardScreen.kt   # 卡牌仓库
        └── MoreScreen.kt   # 日记/日程/音乐
```

---

## 🛠 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3
- **架构**：MVVM + StateFlow
- **持久化**：Room（任务/日记/日程/卡片/玩家/歌曲数据）
- **计时**：前台 Service + 纯 Kotlin 状态机
- **动画**：Compose Animation（`animateFloatAsState`、`AnimatedContent`）
- **音乐**：Media3 ExoPlayer（本地歌曲导入 + 播放控制）

---

## 📄 开源协议

本项目采用 [MIT License](LICENSE) 开源，你可以自由使用、修改、分发，甚至用于商业项目，只需保留版权声明。

## 🤝 参与贡献

欢迎提 Issue 和 Pull Request！如果你想参与开发，可以：

1. Fork 本项目
2. 创建你的功能分支（`git checkout -b feature/AmazingFeature`）
3. 提交改动（`git commit -m 'Add some AmazingFeature'`）
4. 推送到分支（`git push origin feature/AmazingFeature`）
5. 发起 Pull Request

---

## 📮 联系作者

- GitHub：[YIshueprogram](https://github.com/YIshueprogram)

> 如果这个项目对你有帮助，欢迎给个 ⭐ Star 支持一下～
