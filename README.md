> **这是 bilibilicsg 维护的下游版本（CSGv）。**
>
> - 下游项目：https://github.com/bilibilicsg/Origin-AtomicLyric
> - 上游项目（原作者 ENDDREAM-ZM）：https://github.com/ENDDREAM-ZM/Origin-AtomicLyric
> - 下游版本基于上游 1.0.2，补充了酷狗/酷狗概念版歌名、切歌歌词保持、显示范围等修复。
> - 上游已停止维护；本下游后续由 bilibilicsg 接手更新与打包。

## 最新版本：1.0.2-CSGv6

下载：[Release v1.0.2-CSGv6](https://github.com/bilibilicsg/Origin-AtomicLyric/releases/tag/v1.0.2-CSGv6)

### 相对 CSGv2 的改动

- CSGv3：切歌保护，切歌瞬间先清空右栏歌词，避免继续滚上一首
- CSGv4：每 500ms 主动读取播放状态，切歌后进度可自动恢复
- CSGv5：进程内取播放位置，通过广播同步歌词进度
- CSGv6：适配酷狗、酷狗概念版、网易云、QQ音乐、喜马拉雅

### 已知问题

> **QQ 音乐有 BUG，不推荐使用**：切歌后可能显示上一首歌词，或标题变成歌词行，点一下原子岛才会恢复。

### 安装

装完 APK 后在 LSPosed 启用模块，并**重启手机**，否则原子岛进程不会加载新模块。

---

# Origin AtomicLyric 停止维护说明

> 因个人事务繁忙，精力有限，即日起停止本模块的开发与维护，不再接受任何问题反馈与适配请求。
>
> 本项目为 LSPosed 模块，源码以 GPL-3.0 在 GitHub 上完整公开，允许任何人自由拉取、修改、构建及再分发，后续使用与维护由使用者自行负责。
>
> 感谢各位在使用期间给予的反馈与支持。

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
  <a href="https://github.com/ENDDREAM-ZM/Origin-AtomicLyric/releases"><strong>下载与更新</strong></a> ·
  <a href="#preview">界面展示</a> ·
  <a href="https://github.com/ENDDREAM-ZM/Origin-AtomicLyric/issues">问题反馈</a>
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

1. 安装 `Origin-AtomicLyric` APK。
2. 在 LSPosed 中启用模块。作用域已固定为 `com.vivo.systemuiplugin`，无需手动勾选。
3. 在 LSPosed 中启用 [SuperLyric](https://github.com/HChenX/SuperLyric)。
4. 点击应用主页右上角「重启」，重启一次原子岛组件。
5. 播放音乐，打开原子岛页面按需调整显示内容与文字样式。

## 兼容性

- 系统：OriginOS 5/6/7 (OS 5/7未经测试)
- 架构：arm64-v8a
- 支持：Android 15 及以上
- 框架：LSPosed / libxposed API 102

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
