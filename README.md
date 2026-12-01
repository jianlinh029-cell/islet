# Islet

A Dynamic-Island style HUD for Minecraft **1.21.11 (Fabric)**: everything the crosshair sees, every notification and every song is folded into one capsule that stretches at the top of your screen.

![hud](screenshots/hud-block.png)

**English** · [中文说明](#中文说明)

---

## Features

- **Crosshair info capsule** — point at a block, a container, an entity or a dropped item and the capsule grows to show its 16×16 icon, name and a second line (block ID + hardness / health / item amount).
- **Vanilla-styled container grid** — chests and other inventories render as 18×18 slots with the same light/dark 1 px bevel as the vanilla inventory; single chest 27 slots, double chest 54.
- **Real player faces** — entities and players show their own skin head (`PlayerFaceRenderer`), not a generic player head.
- **Notification stack** — advancement / chat / durability / potion / music, priority ordered, max 3 at a time, 4 s each, with spring in-and-out. No coloured accent bar.
- **Music capsule** — jukebox, game BGM and external players (Windows SMTC / Linux MPRIS) share one capsule with the matching music-disc icon that spins clockwise. Priority: jukebox > external > BGM.
- **Sky & weather** — 12-ray sun that sinks into a half disc at dusk, 8-phase moon that fades in at night, plus rain / snow / thunder weather icons on the right.
- **Idle mode** — when nothing is targeted: FPS and time, one line, fully optional.
- **Config screen** — Mod Menu entry or `/islet`; three presets (Compact / Standard / Wide), scale, max width, opacity, radius, offset, three background styles (transparent / frosted / native black), per-feature toggles.
- **Spring animation, focus ring, i18n** — width/height follow a first-order spring (`TAU = 0.075 s`); a 1 px ring flashes when the target *type* changes; full `zh_cn` / `en_us` translations and system-time-zone-aware real clock.
- **No keys bound by default** — bind "Toggle HUD" / "Open config" yourself under Options → Controls → Islet.

## Install

1. Install **Fabric Loader ≥ 0.20.1** for Minecraft **1.21.11** and **Fabric API**.
2. Drop `islet-<version>.jar` into `.minecraft/mods/` (remove any older `islet-*.jar` first — Fabric loads only one version).
3. Optional: **Mod Menu** for the settings entry point.

Requires Java 21+. Client-side mod (works on servers without installing anything server-side, although the jukebox module has an optional server companion).

## Build

Loom 1.19 needs JDK 25 to run Gradle, while the mod itself targets Java 21:

```bash
JAVA_HOME=/path/to/jdk-25 ./gradlew build
# -> build/libs/islet-<version>.jar
```

## Compatibility

| | |
|---|---|
| Minecraft | 1.21.11 |
| Loader | Fabric ≥ 0.20.1 |
| Fabric API | 0.141.6+1.21.11 |
| Mod Menu | 17.0.1 (optional) |
| Java | 21 |

## License

MIT — see [LICENSE](LICENSE).

---

## 中文说明

Islet 是一个 Minecraft **1.21.11 Fabric** 客户端模组，把准星信息、通知、音乐收进屏幕顶部一个会伸缩的胶囊里。视觉参考 Jade：深色底、细描边、左侧 16×16 图标、左对齐双行文字。

### 主要功能

- **准星信息**：指向方块 / 容器 / 实体 / 掉落物时，胶囊展开显示图标、名称与第二行（方块 ID + 硬度、生命值、物品数量）。
- **原版容器格**：箱子等容器按 18×18 槽位渲染，左上白高光、右下深灰阴影与原版背包一致；单箱 27 格、大箱 54 格。
- **玩家真实头像**：玩家与实体显示各自的皮肤头（`PlayerFaceRenderer`），不再是统一的玩家头颅。
- **通知栈**：成就 / 聊天 / 耐久 / 药水 / 音乐，按优先级最多 3 条、各 4 秒，弹簧进出场，**没有左侧色条**。
- **音乐胶囊**：唱片机、游戏 BGM、外接播放器（Windows SMTC / Linux MPRIS）共用一条胶囊，左侧唱片图标顺时针旋转。优先级：唱片机 > 外接曲目 > BGM。
- **天空与天气**：12 道光芒的太阳，黄昏沉到地平线只剩半轮；夜间 8 相月亮淡入；右侧常驻雨 / 雪 / 雷天气图标。
- **空闲态**：没有目标时显示 FPS 与时间，各开关可单独关闭。
- **配置页**：Mod Menu 或 `/islet` 打开，三档预设（紧凑 / 标准 / 宽）、缩放、最大宽度、透明度、圆角、偏移、三种背景（透明 / 磨砂玻璃 / 原生纯黑）。
- **弹簧动画与焦点环**：宽高按一阶指数弹簧（`TAU = 0.075s`）跟随，只在目标**类型**变化时闪一次 1px 外圈。
- **中英双语**：全部走语言文件，中文客户端显示中文、英文客户端整页英文；现实时间跟随系统时区。
- **默认不占按键**：两个快捷键默认未绑定，需要时在「选项 → 控制 → 按键绑定 → 灵动岛」自行设置。

### 安装

1. 为 Minecraft **1.21.11** 装好 **Fabric Loader ≥ 0.20.1** 与 **Fabric API**。
2. 把 `islet-<版本>.jar` 放进 `.minecraft/mods/`，**先删掉其他旧版 `islet-*.jar`**（Fabric 只会加载一个版本）。
3. 可选装 **Mod Menu** 以获得设置入口。

需要 Java 21+。客户端模组，单人 / 服务器都能用（唱片机模块带可选的服务端组件）。

### 构建

```bash
JAVA_HOME=/path/to/jdk-25 ./gradlew build
```

### 已知限制

- 天气图标只在雪松林（`snowy_taiga`）取证过雪花；雷雨图标未截图。
- 外接音乐只识别系统媒体会话，浏览器标签页的音乐来源记为「浏览器」。
- Windows SMTC 链路用 JSON 假源验证，未在真机 Windows 会话下截图。
- 准星命中沿用原版 `minecraft.hitResult`，鼠标未锁定的远程环境需把指针移到窗口中心。

## 截图

| | |
|---|---|
| ![hud](screenshots/hud-block.png) | ![config](screenshots/config.png) |
| 方块信息 | 配置页 |
| ![container](screenshots/container.png) | ![weather](screenshots/weather-mobs.png) |
| 容器网格 | 天气与生物图标 |
| ![daynight](screenshots/day-night.png) | ![sun](screenshots/sun-and-slots.png) |
| 太阳 / 月亮八相 | 12 芒太阳与槽位白边 |
| ![skin](screenshots/player-skin.png) | ![notify](screenshots/notification.png) |
| 玩家皮肤头像 | 通知卡（无色条） |
| ![chat](screenshots/chat.png) | ![bg](screenshots/backgrounds.png) |
| 聊天展开 | 三种背景 |

## 版本 1.0

1.0 是 0.8.x 视觉迭代线的定版，功能与 0.8.11 一致，仅版本号转正。

- **0.8.11** 删除通知卡左侧色条（移除 `NotificationType.accent`，布局回收 3px）
- **0.8.10** 玩家头像改真实皮肤脸（`PlayerFaceRenderer`），修掉 3D 头颅裁剪溢出导致的灰竖条
- **0.8.9** 修太阳中间的灰横杠（地平线判定改 `height < 0`）；槽位 18×18 原版白边
- **0.8.8** 光芒与本体相连；月亮双色八相
- **0.8.7** 12 道光芒（每 30° 一条）
- **0.8.6** 太阳改圆盘 + 光芒、日月垂直居中、月相按 `dayTime / 24000 % 8`

更早的 0.2–0.8.5 变更见 [CHANGELOG.md](CHANGELOG.md)。
