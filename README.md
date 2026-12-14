> **这是 ImCSG 维护的下游版本（CSGv）。**
>
> - 下游项目：https://github.com/ImCSG/Origin-AtomicLyric
> - 上游项目（原作者 ENDDREAM-ZM）：https://github.com/ENDDREAM-ZM/Origin-AtomicLyric
> - 基于上游 1.0.2 接手维护：修复了切歌歌词残留、卡第一句、岛进程被反复杀死等问题，补上了酷狗/酷狗概念版/网易云/QQ音乐的歌名与进度适配。
> - 上游已停止维护；下载、反馈与更新以本下游仓库为准。

## 最新版本：1.0.2-CSGv11.3

下载：[Release v1.0.2-CSGv11.3](https://github.com/ImCSG/Origin-AtomicLyric/releases/tag/v1.0.2-CSGv11.3) · [更新日志](CHANGELOG-CSGv11.3.md)

### 相对上游 1.0.2 的主要改动

**新功能**

- CSGv10：新增逐字歌词（接入 SuperLyric 逐字时间轴，长音连续渐变）、歌词/标题/艺术家颜色自定义（8 色调色盘与 `#RRGGBB` 代码）、滚动边缘淡出（2–30dp 可调）、歌词字体跟随系统。
- CSGv9：首字偏移支持左栏/右栏切换；新增歌词字体跟随系统并用 Paint 合成斜体/加粗；减少滚动、切歌时的偶发掉帧。
- CSGv8：新增检查更新——启动时每 6 小时自动检查一次 GitHub Release，有新版本会弹窗显示更新说明并可直接下载 APK；「关于」页也加了手动「检查更新」入口。

**稳定性（重点）**

- CSGv11.3：修复部分机型逐字歌词不滚动、只显示省略号——逐字模式下现在强制横向滚动并清掉省略号，不再被「滚动歌词/自适应」开关判成静态行；`KARAOKE` 日志新增宽度/滚动位置字段便于排查。
- CSGv11.2：日志增强——诊断改写到应用自己的可写目录、关键诊断镜像进模块日志并加环形缓冲、导出时先拉取最新模块日志并给出「布局诊断」段。
- CSGv11：修复逐字歌词「唱完了还在慢慢染色」——没有逐字数据的歌词行原先把「本句到下一句」整段（含长间奏）当成演唱时长，字会一格一格慢慢染；现按字数估算填色窗口，并在最后一个逐字词唱完后整句补满。
- CSGv11：修复原子岛收起/展开后歌词错位——等宿主布局完成再显示、边距每轮现算、隐藏文本不再挤占盒宽、位置读数锚定并对坏帧作废，新增 `LAYOUT`/`REJ` 诊断日志。
- CSGv8：修复歌词忽隐忽现——部分音乐 App（如酷狗）没有稳定的 mediaId，却会反复改写元数据标题（歌名 ↔ 歌词行），旧逻辑把标题变化误判为换歌并清空歌词文档，导致右栏在「有歌词 / 空白」之间来回闪。现在只在 mediaId 真正变化时重置歌词，同一份歌词文档被重新下发时会自动恢复。
- CSGv7：修复「原子岛显示一下就消失」——模块 hook `MediaController.getMetadata()/getPlaybackState()` 时在回调里再次调用这两个方法，触发无限递归，`StackOverflowError` 杀死原子岛进程。用线程级重入保护修掉后，原子岛进程可长期存活。
- **CSGv7：修复部分音乐 App 不显示歌词**（QQ 音乐、酷狗等）——这些 App 会把当前歌词行写进 SuperLyric 文档标题，模块原先拿它和歌名比对，对不上就清空歌词。现在标题像歌词时不再作为串台依据；切歌后仅短暂留空 3 秒等待新歌词，随后正常显示，必要时重新取词。
- CSGv7：修复 QQ 音乐已知 BUG——切歌后显示上一首歌词、标题变成歌词行。现在会核对歌词文档与媒体元数据，不一致时清空旧歌词并重新取词，不再串台。

**歌词正确性**

- CSGv3：切歌瞬间先清空右栏歌词，避免继续滚上一首
- CSGv4：每 500ms 主动读取播放状态，切歌后进度可自动恢复
- CSGv5：进程内取播放位置（轮询播放器实例），通过广播同步歌词进度，不再依赖系统回调的静止进度
- CSGv6/CSGv9：支持酷狗、酷狗概念版、网易云、QQ音乐等多音乐 App，并按「谁在播」自动接管会话

**显示**

- 右栏歌词固定显示范围，不再一卡一卡从最右侧展开
- 标题/歌手优先取媒体元数据与常驻通知里的歌名，减少「标题变成歌词」
- 切歌时短暂留空，等 SuperLyric 新歌词到达再显示，不串上一首

### 已知问题

- QQ 音乐取词依赖上游 SuperLyric 的 QQ 适配（CSGv2 起可用）；只装官方 SuperLyric 时 QQ 音乐可能没有歌词。
- 少数音乐 App 的通知标题会带歌词行，模块已过滤，但仍可能有漏网情况，欢迎反馈日志。
- 需要 LSPosed 同时启用本模块与 SuperLyric，并重启手机。

### 安装

1. 安装 `OriginAtomicLyric-1.0.2-CSGv11.3.apk`。
2. LSPosed 启用模块，作用域已固定为 `com.vivo.systemuiplugin`。
3. 同时启用 [SuperLyric](https://github.com/HChenX/SuperLyric)（酷狗/QQ 建议用带取词修复的 CSGv2 版）。
4. **重启手机**，否则原子岛进程不会加载新模块；之后播放音乐即可。

---

# 关于上游

> 上游原作者 ENDDREAM-ZM 已停止维护该项目，不再接受问题反馈与适配请求。本仓库在其 1.0.2 源码（GPL-3.0）基础上继续维护与打包，后续问题请反馈到本仓库。

---

<p align="center">
  <strong>简体中文</strong> · <a href="README.en.md">English</a>
</p>

<h1 align="center">Origin AtomicLyric</h1>

<p align="center">
  <strong>将歌词送进 Vivo OriginOS 原子岛</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-15%2B-3DDC84?style=flat-square" alt="最低 Android 15" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a-64748B?style=flat-square" alt="arm64-v8a" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-6D28D9?style=flat-square" alt="LSPosed API 102" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-2563EB?style=flat-square" alt="GPL-3.0 许可证" /></a>
</p>

<p align="center">
  <a href="https://github.com/ImCSG/Origin-AtomicLyric/releases"><strong>下载与更新</strong></a> ·
  <a href="#preview">界面展示</a> ·
  <a href="https://github.com/ImCSG/Origin-AtomicLyric/issues">问题反馈</a>
</p>

---

Origin AtomicLyric 是面向 **vivo OriginOS 原子岛** 的 LSPosed 模块。它作为 **SuperLyric** 的接收端，通过 Binder 获取完整的歌曲与歌词信息，注入系统界面组件的原子岛模板中显示

模块只作用于 `com.vivo.systemuiplugin`，不修改音乐应用本体，也不上传任何数据

> [!IMPORTANT]
> 需要在 LSPosed 中同时启用 [SuperLyric](https://github.com/HChenX/SuperLyric)。Origin AtomicLyric 只负责接收和显示

<a id="preview"></a>
## 界面展示

<p align="center">
  <a href="assets/screenshots/island.jpg"><img src="assets/screenshots/island.jpg" alt="原子岛歌词" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>原子岛</strong> · 左标题 右歌词 · 歌词展示 · 音乐波形(开/关)</sub>
</p>

<p align="center">
  <a href="assets/screenshots/app-pages.jpg"><img src="assets/screenshots/app-pages.jpg" alt="应用界面" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>应用界面</strong> · 主页 · 原子岛 · 设置 · 关于</sub>
</p>

点击图片可查看原图。截图来自不同设备与配置，实际效果可能因版本与系统设置而异。

## 功能一览

| 方向 | 说明 |
| :--- | :--- |
| **歌词来源** | 通过 SuperLyric Binder 接口接收标题、歌手与歌词，切换歌曲自动更新 |
| **原子岛显示** | 左右两栏可分别设置标题、艺术家、专辑、歌词、下一句等内容 |
| **文字样式** | 字号、多行比例、字重、斜体、英数窄字体、逐字着色 |
| **滚动与动画** | 滚动速度、延迟、循环与多种歌词切换动画 |
| **摄像头避让** | 按系统挖孔与厂家 `mCenterCutout` 精确计算左右内侧留白 |
| **配置管理** | 一键备份 / 恢复全部配置 |
| **调试信息** | 日志等级、查看日志、导出全部日志 |

## 使用教程

1. 安装 `OriginAtomicLyric-1.0.2-CSGv11.3.apk`。
2. 在 LSPosed 中启用模块。作用域已固定为 `com.vivo.systemuiplugin`，无需手动勾选。
3. 在 LSPosed 中启用 [SuperLyric](https://github.com/HChenX/SuperLyric)。
4. **重启手机**（或在应用主页右上角点「重启」重启原子岛组件）。
5. 播放音乐，打开原子岛页面按需调整显示内容与文字样式。

## 兼容性

- 系统：OriginOS 5/6/7（实测 OriginOS 7）
- 架构：arm64-v8a
- 支持：Android 15 及以上
- 框架：LSPosed / libxposed API 102
- 音乐 App：酷狗音乐、酷狗概念版、网易云音乐、QQ 音乐、喜马拉雅等（歌词由 SuperLyric 提供）

注入目标固定为 `com.vivo.systemuiplugin` 的 `:island` 子进程；其他 ROM 或非 OriginOS 设备不在支持范围内。

## 开发与构建

需要 JDK 21、Android SDK（compileSdk 37、buildTools 37.0.0）。

```bash
gradle assembleRelease
```

产物位于 `app/build/outputs/apk/release/app-release.apk`。

release 使用仓库根目录的 `keystore.properties` 签名（v3 only）：

```properties
storeFile=/path/to/keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

缺少该文件时回退为 debug 签名。

## 致谢与许可证

- [libxposed](https://github.com/libxposed/api)：模块 API 与框架服务
- [SuperLyric](https://github.com/HChenX/SuperLyric) / [SuperLyricApi](https://github.com/HChenX/SuperLyricApi)：歌词发布与 Binder 接口
- [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)：界面组件
- [Jetpack Compose](https://developer.android.com/jetpack/compose)：界面框架
- [HyperIsland](https://github.com/1812z/HyperIsland)：关于页彩色渐变背景的配色与实现参考

本项目以 **GNU General Public License v3.0** 发布，详见 [LICENSE](LICENSE)。
