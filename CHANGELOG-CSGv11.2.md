# Origin AtomicLyric 1.0.2-CSGv11.2（日志增强版）

versionCode 86　versionName 1.0.2-CSGv11.2　签名沿用正式证书（可覆盖 CSGv11 / CSGv11.1 / CSGv10）

## 为什么出这版

有用户反馈「导出全部日志」里没有有效信息，只有 `widget pub absent` 之类的噪音，没法判断是字体太大还是盒子被挤窄。查下来是三层问题：

1. 布局诊断（`LAYOUT` / `REJ`：岛宽 `gw`、盒宽 `w`、边距 `lm`/`rm`、字号 `fit`）只写进 `diag.log`，而路径写死成 `/sdcard/Android/media/com.dsh.atomiclyric/`（别人的包名目录），别的机器上系统直接拒绝写入 → 一条都没落地。
2. 「导出全部日志」不读 `diag.log`，导出前也不拉取最新模块日志。
3. 模块日志的进程间通道（Settings.Global）每次 flush 只用新缓冲覆盖旧缓冲，应用没在持续拉取时，历史全部丢失 → 即使镜像了诊断，导出时也只剩最后一秒。

## 改了什么

- **诊断写入改用应用自己的可写目录**：`getExternalMediaDirs()` / `getExternalFilesDir()`（`/sdcard/Android/media/<包名>/diag.log`），无需存储权限；旧路径保留为回退。主程序启动与注入进程绑定时都会初始化。
- **关键诊断镜像进模块日志**：`VER`、`LAYOUT`、`REJ`、`inject`、`inject skip`、`native bind`、`island`、`KARAOKE`、`GEOM`、`switch ctl`、`tpl hook`、`tf`、`font base`、`dump fail`、`track change`、`probe wins`、`stale title` 会以 `[diag]` 前缀写入模块日志通道。
- **诊断行绕过日志等级过滤**（`Logx.diag`）：用户把「日志输出等级」调成一般/警告时，这些行依然会记录，否则排查等于盲人摸象。
- **通道加环形缓冲**：每个通道额外保留最近约 6KB 日志片段，应用不常驻拉取也能在导出时拿到最近几分钟的诊断。
- **布局快照定时补写**：`LAYOUT` 原来只在宽度/边距变化时写一次，日志轮转后就没了；现在同一套几何参数每 60 秒也补一条。
- **导出前先拉取最新模块日志**，导出文件新增两段：`模块日志（最近片段）`（环形缓冲，按通道列出）与 `布局诊断（diag.log）`（可读文件路径 + 最后写入时间 + 最近 120 条关键行 + 尾部 200 行）。诊断文件一个都读不到时，会明确列出尝试过的路径和「不存在」。
- **降低噪音**：桌面歌词发布器 `s4.d0` 不存在时，同类提示由每 1~2 秒一条改为每 5 分钟最多一条。

## 怎么用它排查

1. 装这个包，重启系统界面（或重启手机）。
2. 播一首长句歌词的歌，等省略号/不滚动出现。
3. 模块 App → 调试信息 → **导出全部日志**。
4. 把导出的 `OriginAtomicLyric-log.txt` 发回来。

关注这几处的 `[diag]` 行：

- `VER 1.0.2-CSGv11.2 pkg=… proc=…`：先确认钩子到底注进哪个包/进程；只有 `com.vivo.systemuiplugin` 才会装歌词钩子。没有 VER 行 = 模块在这个机器上根本没被加载。
- `inject ok R …` / `inject skip …`：盒子是否注入了宿主布局。
- `LAYOUT R gw=… raw=… w=… lm=… rm=… fit=…`：`w` 长期≈96px（32dp 下限）→ 右栏宽度被挤没；`w` 正常仍省略 → 字号过大 + 宽度不足。

## 已知限制

- 环形缓冲只保留约 6KB（几十行）。如果诊断行非常密集，较早的行仍会被挤掉；用应用内「查看日志」页停留一会儿可把历史落盘到 `module.log`。
- `diag.log` 在系统界面进程里写的是**宿主自己的** media 目录（`com.vivo.systemuiplugin`），应用进程无法读取别人的目录，所以导出里的 `diag.log` 段只有应用进程自己那份；宿主进程的诊断靠 `[diag]` 镜像行 + 环形缓冲兜底。