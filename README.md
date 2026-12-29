<div align="center">

# NACRE 🐚

**Android 音频应用 · ASMR 与 MUSIC 双模式 · v0.30**

<p>
  🌏 <a href="README.en.md">English</a> &nbsp;|&nbsp; 中文
</p>

</div>

---

## 关于这个项目

NACRE（珍珠母）是一个由学生在课余时间开发的 Android 个人项目，开发过程中使用了 Claude Code 和 Codex。

---

## 🎯 它是什么

NACRE 是一款 Android 音频应用，核心是**两个模式**：

| 模式 | 做什么 | 适合 |
|------|--------|------|
| 🌙 **ASMR 模式** | 本地音频 + 白噪音 + 双耳节拍 + 助眠工具 | 放松、冥想、专注、助眠 |
| 🎵 **MUSIC 模式** | 在线音乐（网易云 / QQ 音乐 / 酷狗概念版 / 哔哩哔哩 / YouTube）+ 歌词 + 榜单推荐 | 日常听歌 |

两个模式共用同一套音频引擎（Media3 ExoPlayer 双播放器混音），你可以在主音频之外再叠一层背景环境音，营造沉浸氛围。

---

## ✨ 功能总览

### 🎵 在线音乐（MUSIC 模式）

| 功能 | 说明 |
|------|------|
| **五个在线平台** | 网易云音乐、QQ 音乐、酷狗概念版、哔哩哔哩、YouTube。搜索、登录和播放能力因平台而异。 |
| **搜索** | 跨平台搜索歌曲 / 歌手 / 歌单 / 专辑 / 播客（B站为博主） |
| **发现页** | 双列榜单、每日推荐、私人 FM 和个人歌单。滚动时底部播放器可收起为封面。 |
| **账号与同步** | 网易云支持密码、验证码和扫码登录。QQ 音乐与哔哩哔哩支持网页登录。酷狗概念版支持扫码登录、同步个人歌单，可选择开启每日会员领取任务，领取结果以平台为准。 |
| **一起听** | 从 MUSIC 菜单进入网易云「一起听」，在房间内同步播放进度。 |
| **封面样式** | 方形、无边框沉浸、黑胶唱片。98 项专辑特效按专辑信息与封面版本匹配。 |
| **沉浸演出** | 原生、景深、流光、莫奈、时计、心象、光辉、雾窗、街隅。支持自定义背景。 |
| **歌词** | 逐词 / 整句歌词、滚动歌词（平铺 / 鱼眼两种样式）、歌词偏移校准、沉浸/正常模式独立字号与行间距 |
| **播客 / 电台** | 播客搜索与详情（电台节目）；B站博主搜索及主页视频 |
| **探索模块** | 发现页「探索」：漫游 / 每日播客 / 歌单推荐（「换平台」移入设置） |

### 🌙 ASMR 模式（助眠 · 放松）

| 功能 | 说明 |
|------|------|
| **本地音频库** | 自动扫描设备存储，也可手动导入 |
| **内置自然音效** | 🌧️ 雨声 · 🌊 溪流 · 🔥 篝火 · 💨 风声 · ⚡ 雷声 · 🌊 海浪（6 种免费 OGG） |
| **声音时间轴** | 可叠加多轨声音，按时间安排播放，也可用声音盲盒随机选取声音。 |
| **环境音混音** | 环境音可与主音频同时播放，独立调节；循环衔接自动淡化 |
| **双耳节拍** | Delta / Theta / Alpha / Beta / Gamma 多档预设 |
| **噪音生成器** | 白噪音 / 粉红噪音 / 棕色噪音，独立音量 |
| **3D 空间音效** | 左右扫掠 / 环绕旋转 / 空间扩展 |
| **番茄钟** | 专注 / 休息循环 |
| **睡眠日志与续听** | 记录和回顾睡眠时段，继续播放上次睡前收听的内容。 |

### 🎛️ 音频效果

| 效果 | 说明 |
|------|------|
| **10 段均衡器** | 在 MUSIC 的「音效器」中调整各频段增益、选择耳机适配预设和设置混响。 |
| **播放处理** | 左右声道平衡、变速变调、限幅、噪声门，可选择暂停时渐弱音量。 |
| **音量触发特效** | 喷洒 / 闪烁 / 喷泉动画，颜色与 Emoji 可自定义 |
| **音频可视化** | 镜面频谱、极光丝带、星轨光环、星核脉冲、双向波峰、霓虹山脉、黑胶引力。可展开调整参数。 |

### ✨ 视觉与主题

| 功能 | 说明 |
|------|------|
| **界面风格** | Android 与 iOS 两种界面风格均可搭配六套主题。iOS 风格可调节玻璃材质。 |
| **主题与动态背景** | 经典、新拟物派、果冻时代、日系清新、酸性平面、霓虹复古。后四套支持动态背景。 |
| **16 套主题色** | 苹果蓝 / 暗夜紫 / 暖橙 / 森林绿 / 海洋蓝 / 玫瑰金 / 极简灰 / 克莱因蓝 / 暗黑金 / 绚烂红 / 薄荷绿 / 青碧 / 薰衣草紫 / 樱花粉 / 玫瑰红 / 暗龙胆紫 |
| **自定义字体** | 导入 `.ttf` / `.otf`，全局生效 |
| **图片幻灯片** | 全屏图片轮播，视觉放松 |

### 📂 内容管理

| 功能 | 说明 |
|------|------|
| **播放列表** | 创建、编辑、播放、导入和导出歌单。 |
| **书签与片段** | 为播放位置命名并保存音频片段。 |
| **分类备份** | 可按类别备份与合并布局、主题、混音、时间轴、歌单、书签、片段和续听记录。JSON 文件不含账号凭据、缓存和原始媒体。 |
| **视频提取音频** | 从本地视频提取音轨。哔哩哔哩视频可选择分 P、在线收听或保存音频，媒体按段读取。 |

---

## 🏗️ 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin 2.1.0 |
| UI | Jetpack Compose + Material 3 |
| 导航 | Jetpack Navigation Compose（三页横向滑动 + 子页） |
| 依赖注入 | Hilt + KSP |
| 数据库 | Room + KSP |
| 播放 | Media3 ExoPlayer + MediaSession（双实例混音） |
| 网络 | OkHttp（音源层） |
| 加密 | 自研：网易云 weapi / xeapi（RSA、AES、X25519 ECDH、HMAC）、QQ zzc 签名 |
| 图片 | Coil + Palette |
| 异步 | Kotlin Coroutines + StateFlow |
| 音频特效 | Android Equalizer / Virtualizer / DynamicsProcessing + Media3 AudioProcessor / AudioTrack |

---

## 🧱 项目结构

```
app/src/main/java/com/asmrhelper/
├── data/                        # 数据层
│   ├── local/db/               # Room 数据库、DAO、实体
│   ├── local/scanner/          # 本地音频扫描
│   ├── mapper/                 # 实体 ↔ 领域模型映射
│   ├── music/                  # 在线音乐源
│   │   ├── netease/            #   网易云（weapi/xeapi/eapi）
│   │   ├── neteaselib/         #   X25519 / Xeapi / Weapi / Eapi 加密库
│   │   ├── bilibili/           #   哔哩哔哩
│   │   ├── kugou/              #   酷狗概念版
│   │   ├── youtube/            #   YouTube
│   │   └── qq/                 #   QQ 音乐（zzc 签名）
│   └── repository/             # 仓库实现
├── di/                         # Hilt 依赖注入
├── domain/
│   ├── model/                  # 领域模型
│   └── repository/             # 仓库接口
├── player/                     # 音频引擎层
│   ├── PlayerManager.kt        #   播放编排（双 ExoPlayer）
│   ├── AsmrMediaService.kt     #   前台服务 + WakeLock + MediaSession
│   ├── ToneAudioProcessor.kt   #   十段均衡
│   ├── V3ReverbController.kt   #   混响
│   ├── LayerMixer.kt           #   多轨混音
│   ├── EqualizerController.kt  #   均衡器
│   ├── BinauralBeatEngine.kt   #   双耳节拍合成
│   ├── NoiseGenerator.kt       #   白/粉/棕噪音
│   ├── SpatialAudioController.kt # 空间音效
│   ├── AudioVisualizerController.kt # FFT 采集
│   ├── SceneEffectsController.kt   # 触发特效
│   ├── AudioFocusManager.kt    #   音频焦点
│   ├── AudioDeviceMonitor.kt   #   耳机/蓝牙拔插监听
│   └── VideoAudioExtractor.kt  #   视频提取音频
├── ui/                         # 表现层（Compose）
│   ├── play/                   #   播放页（ASMR + MUSIC）
│   ├── discover/               #   发现页（在线音乐）
│   ├── profile/                #   我的
│   ├── library/ playlist/ history/ background/ triggerpad/ sleep/ slideshow/
│   ├── studio/                 #   混音、时间轴与备份
│   ├── settings/               #   设置
│   ├── components/             #   共享组件
│   └── theme/                  #   Material 3 主题、色彩预设、字体
├── util/                       # 工具类（电池优化、隐私遮罩、字体、本地化等）
├── MainActivity.kt             # 单 Activity
├── AsmrApplication.kt          # Hilt 应用 + 通知渠道
└── CrashHandler.kt             # 全局崩溃捕获
```

---

## 🚀 构建与运行

| 要求 | 版本 |
|------|------|
| 系统 | Android 8.0+（API 26） |
| IDE | Android Studio（较新版本即可） |
| Android SDK | 35 |
| JDK | 17 |
| Gradle | 8.11.1 |
| Kotlin | 2.1.0 |

```bash
# 克隆仓库
git clone https://github.com/Jiaozi258/NACRE.git

# 用 Android Studio 打开 → 同步 Gradle → 运行
```

---

## ⚠️ 免责声明

- 这是一个**个人学习项目**，请勿用于生产或商业用途。
- 内置的在线音乐源是**逆向第三方公开接口**实现的，仅供学习研究，接口随时可能失效或产生账号风险，使用请自行负责。
- 不提供任何付费/版权内容的破解，VIP 歌曲等版权受限内容会正常提示无法播放。

---

## 🙏 致谢与开源引用

- 感谢 Jetpack Compose、Media3、Room、Hilt、Coil 等开源库，以及整个 Android 开源生态。

### 耳机适配数据

耳机适配选用了 Jaakko Pasanen 的 [AutoEq](https://github.com/jaakkopasanen/AutoEq) 项目中 [FixedBandEQ 结果](https://github.com/jaakkopasanen/AutoEq/tree/master/results) 的 506 条配置，覆盖 49 个品牌。另有 7 条旧版补充预设，单独维护。

每条 AutoEq 配置记录测量来源、前级增益和 10 个频段的增益。若任一频段的增益绝对值超过 10 dB，应用按相同比例缩放各频段与前级增益。

[配置数据](app/src/main/assets/autoeq/profiles.tsv) · [MIT 许可及版权声明](app/src/main/assets/autoeq/LICENSE.txt) · Copyright © 2018–2022 Jaakko Pasanen
