# Changelog

## 1.0

定版。功能与 0.8.11 完全一致，仅版本号转正；jar 内 `fabric.mod.json` 版本为 1.0。

## 0.8.11

- 删除通知卡左侧色条：移除 `NotificationType.accent` 字段，枚举构造签名改为 `(priority, icon)`，布局回收 3px（`boxWidth = padX + iconSize + 6 + textWidth + padX`）。

## 0.8.10

- 玩家头像改用真实皮肤脸：`LookTarget` 增加 `PlayerSkin skin`，`captureEntity` 对 `AbstractClientPlayer` 取 `getSkin()`，渲染走原版 `PlayerFaceRenderer.draw(...)`。
- 修掉玩家卡左侧灰竖条：原因是图标裁剪用未缩放的 GUI 坐标，而面板做了 `pose().scale(scale)`，3D 头颅模型左边缘漏出。

## 0.8.9

- 修太阳中间多出的灰横杠：地平线条件从不严格的 `sun > 0.05 && height < 0.35` 改为 `height < 0`，只在太阳真正沉到地平线以下才画。
- 容器槽位回到原版观感：`CELL` 16→18、`CELL_GAP` 2→0、填充 `0xFF8B8B8B`、亮边 `0xFFFFFFFF`、暗边 `0xFF373737`，物品渲染偏移 +1 内嵌。
- 紧凑模式尺寸随之回归。

## 0.8.8

- 太阳光芒从 `r = 3.2` 起画到 `r = 7.0`，逐段取整，消除本体与光芒之间的断口。
- 月亮改双色八相：亮部 `0xFFE9EEF8`、暗部 `0xFF4A5162`，半径 5.2，暗圆按相位偏移；新月全暗但轮廓保留。

## 0.8.7

- 太阳从 8 瓣改 12 道光芒：极坐标每 30° 一条，14×14 画布。

## 0.8.6

- 容器格弃用 `container/slot` 贴图改自绘。
- 太阳从 2×2 角块改为圆盘 + 8 芒；日月去掉垂直漂移固定居中。
- 月相改用 `(getDayTime() / 24000L) % 8L`（1.21.11 `ClientLevel` 无 `getMoonPhase()`）。

## 0.8.5

- 两个快捷键默认改为不绑定（`InputConstants.UNKNOWN`），并对老 `options.txt` 做一次性迁移（`keyDefaultsCleared`）。
- 修按键分类名不翻译：补 `key.category.islet.main`。
- 界面语言跟随 Minecraft，配置页 / HUD / 通知 / BGM 场景名全部走 `Component.translatable`。
- 现实时间跟随玩家系统时区（`LocalTime.now()`）。

## 0.8.4

- 焦点环只在目标类型变化时闪（`focusKey` 改为 `block:` / `entity:` / `item:` 类型键）。
- 音乐竖条清零。
- 晴天图标昼夜四态（cos 太阳高度曲线）。

## 0.8.3

- 天气图标：晴 / 雨 / 雪 / 雷四种 9×9 像素图标，雨雪用 `Biome.getPrecipitationAt` 判定。
- 生物图标统一刷怪蛋，玩家保留头颅（0.8.10 起改皮肤脸）。

## 0.8.2

- 配置页拆分主屏 + 启用 / 通知 / 背景样式三个子页；新增 `/islet` 命令。
- 时间四档：关 / 游戏 / 现实 / 游戏 + 现实。
- 容器单箱 27 格、双箱 54 格。

## 0.8.1

- 音乐胶囊三合一：BGM / 唱片机 / 外接平台共用一个「背景音乐」开关，砍掉左侧绿色竖条。

## 0.7.1

- 配置页全中文化；BGM 对应具体唱片图标；唱片图标顺时针旋转；新增 `/isletdebug bgm`。

## 0.7.0

- 外接平台音乐（Windows SMTC / Linux MPRIS），优先级唱片机 > 外接 > BGM。
- 实体识别改用图标；掉落物用物品本体贴图；新增 `/isletdebug`。

## 0.6.0

- 尺寸压小（双行 30、单行 20、idle 18），默认 Scale 0.9。
- idle 显示帧率与游戏时间；背景三档（透明 / 磨砂 / 纯黑）。

## 0.5.0

- 一阶指数弹簧宽高动画（`TAU = 0.075s`）；目标切换时的焦点环；`tools/make_icon.py` 生成图标。

## 0.4.0

- 唱片机曲目常驻胶囊（曲名 / 时长 / 进度条）；`IsletServer` 每 20 tick 扫 48 格内唱片机；BGM 曲名监听。

## 0.3.0

- 通知层：成就 5 > 聊天 4 > 耐久 3 > 药水 2 > 音乐 1，最多 3 条、单条 4 秒；`ToastManagerMixin` 接管成就弹窗。

## 0.2.0

- `scale` / `maxWidth` / `opacity` / `radius` / `offsetY` 可调，三档预设；Mod Menu 入口 + 自绘配置页；9×N 容器网格；默认 `I` / `O` 键。
