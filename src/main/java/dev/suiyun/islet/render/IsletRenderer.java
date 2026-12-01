package dev.suiyun.islet.render;

import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.music.ExternalMusicWatcher;
import dev.suiyun.islet.music.JukeboxWatcher;
import dev.suiyun.islet.music.MusicWatcher;
import dev.suiyun.islet.notify.Notification;
import dev.suiyun.islet.notify.NotificationQueue;
import dev.suiyun.islet.notify.NotificationType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 灵动岛主体。视觉参考 Jade 的 tooltip：深色底、细描边、左侧 16x16 图标、左对齐双行。
 * v0.2 起支持整体缩放、最大宽度和容器格子视图；v0.5 加弹簧动画与焦点环；
 * v0.6 整体压小、idle 态改显帧率与游戏时间、背景支持透明 / 磨砂 / 原生三档。
 */
public final class IsletRenderer {

    private static final int BG = 0x0E0A12;
    private static final int BORDER = 0x2E2638;
    private static final int TITLE = 0xFFFFFFFF;
    private static final int SUBTITLE = 0xFF9C94A8;
    /** 原版槽位就是 18×18、格子紧贴无缝，边框即分隔线。 */
    private static final int CELL = 18;
    private static final int CELL_GAP = 0;
    private static final int GRID_COLS = 9;
    /** 容器格子 1:1 照抄原版 inventory.png 的槽位：0x8B8B8B 灰底 + 上/左纯白亮边 + 下/右 0x373737 暗边。 */
    private static final int SLOT_FILL = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int SLOT_DARK = 0xFF373737;
    /** 通知卡进度条的槽底色。 */
    private static final int BAR_TRACK = 0xFF3A3150;
    /** 通知单行文字的最大宽度，超出截断加省略号。 */
    private static final int NOTIFY_TEXT_WIDTH = 200;
    private static final int MAX_ROWS = 6;

    /** 弹簧时间常数：约 200 ms 缓出到位。 */
    private static final float SPRING_TAU = 0.075f;
    /** 焦点环高亮从 1 衰减到 0 的时长（秒）。 */
    private static final float FOCUS_PULSE_SECONDS = 0.35f;
    /** 磨砂玻璃：上半高光与边框色。 */
    private static final int FROST_HI = 0x26FFFFFF;
    private static final int FROST_EDGE = 0x40FFFFFF;

    private static float animWidth = -1.0f;
    private static float animHeight = -1.0f;
    private static long lastFrameNs = 0L;
    private static Object lastFocusKey = null;
    private static float focusPulse = 0.0f;

    private IsletRenderer() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.level == null) {
            return;
        }

        IsletConfig config = IsletConfig.get();
        LookTarget target = LookTarget.capture(minecraft);
        Font font = minecraft.font;

        long now = System.nanoTime();
        float dt = lastFrameNs == 0L
                ? 0.016f
                : Math.min(0.05f, (now - lastFrameNs) / 1_000_000_000.0f);
        lastFrameNs = now;
        float springK = 1.0f - (float) Math.exp(-dt / SPRING_TAU);

        // 没有准星目标时优先显示通知，通知清空后回到音乐 / idle 胶囊
        if (target == null && config.notificationsEnabled && NotificationQueue.hasAny()) {
            renderNotifications(graphics, font, config);
            return;
        }
        // 背景音乐总开关；外接平台优先，其次唱片机，最后游戏 BGM
        if (target == null && config.musicEnabled) {
            String fpsText = config.idleShowFps ? minecraft.getFps() + " fps" : "";
            String timeText = timeText(minecraft, config);
            if (ExternalMusicWatcher.isPlaying()) {
                renderMusic(graphics, font, config, Component.literal(ExternalMusicWatcher.title()),
                        Component.literal(ExternalMusicWatcher.subtitle()),
                        new ItemStack(net.minecraft.world.item.Items.NOTE_BLOCK), -1.0f, true,
                        fpsText, timeText);
                return;
            }
            if (JukeboxWatcher.isPlaying()) {
                renderMusic(graphics, font, config, JukeboxWatcher.title(),
                        Component.translatable("islet.music.record")
                                .append(" · ")
                                .append(Component.literal(JukeboxWatcher.timeText())),
                        JukeboxWatcher.icon(), JukeboxWatcher.progress(), true, fpsText, timeText);
                return;
            }
            if (MusicWatcher.isPlaying()) {
                // 游戏 BGM 只显示「背景音乐」，不暴露曲目 ID / 路径
                renderMusic(graphics, font, config, Component.translatable("islet.music.bgm"),
                        Component.empty(), MusicWatcher.icon(), -1.0f, true, fpsText, timeText);
                return;
            }
        }

        boolean idle = target == null;
        Component title = idle ? Component.empty() : target.title;
        Component subtitle = idle ? Component.empty() : target.subtitle;
        boolean hasSubtitle = !subtitle.getString().isBlank();
        boolean hasIcon = !idle && (target.skin != null || !target.icon.isEmpty());

        int padX = 8;
        int gap = 6;
        int iconSize = 16;

        // idle 内容：帧率 + 游戏时间（任一可关；都关时退回模组名）
        String idleFps = "";
        String idleTime = "";
        if (idle && config.idleShowFps) {
            idleFps = minecraft.getFps() + " fps";
        }
        if (idle) {
            idleTime = timeText(minecraft, config);
        }
        int weatherType = config.showWeather ? currentWeather(minecraft) : 0;
        int weatherWidth = weatherType != 0 ? WEATHER_SIZE + WEATHER_GAP : 0;
        int idleTextWidth = font.width(idleFps);
        if (!idleFps.isEmpty() && !idleTime.isEmpty()) {
            idleTextWidth += 7;
        }
        if (!idleTime.isEmpty()) {
            idleTextWidth += font.width(idleTime);
        }
        if (idle) {
            idleTextWidth += weatherWidth;
        }
        boolean idleFallback = idle && idleTextWidth == 0;
        if (idleFallback) {
            idleFps = Component.translatable("islet.idle").getString();
            idleTextWidth = font.width(idleFps);
        }

        int containerMode = idle ? 0 : Math.max(0, Math.min(2, config.containerMode));
        boolean showContainer = containerMode > 0
                && target.containerItems != null
                && target.containerSize > 0;
        boolean gridMode = showContainer;
        int totalSlots = showContainer ? Math.min(target.containerSize, GRID_COLS * MAX_ROWS) : 0;

        String countText = showContainer ? target.usedSlots + " / " + totalSlots : "";
        int countWidth = showContainer ? gap + font.width(countText) : 0;
        int titleLineWidth = font.width(title.getString()) + countWidth;
        int textWidth = Math.max(titleLineWidth,
                hasSubtitle ? font.width(subtitle.getString()) : 0);
        int contentWidth = (hasIcon ? iconSize + gap : 0) + textWidth;

        int rows = 0;
        int gridWidth = 0;
        int gridHeight = 0;
        if (showContainer) {
            if (gridMode) {
                rows = Math.max(1, (totalSlots + GRID_COLS - 1) / GRID_COLS);
                gridWidth = GRID_COLS * CELL + (GRID_COLS - 1) * CELL_GAP;
                gridHeight = rows * CELL + (rows - 1) * CELL_GAP;
            } else {
                int count = target.containerItems.size();
                int cols = Math.max(1, Math.min(9, count));
                rows = Math.max(1, (count + 8) / 9);
                gridWidth = cols * 18;
                gridHeight = rows * 18;
            }
        }

        int baseHeight = idle ? 18 : (hasSubtitle ? 30 : 20);
        int gridBlock = showContainer ? gridHeight + 6 : 0;

        int boxWidth;
        if (idle) {
            boxWidth = Math.max(62, idleTextWidth + padX * 2);
        } else {
            boxWidth = Math.max(72, contentWidth + padX * 2);
        }
        if (showContainer) {
            boxWidth = Math.max(boxWidth, gridWidth + padX * 2);
        }
        int boxHeight = baseHeight + gridBlock;

        // 整体缩放：先按配置，再受两重上限约束——配置的 maxWidth，以及不超过屏幕宽度的 40%
        float scale = Math.max(0.75f, Math.min(1.75f, config.scale));
        int maxWidth = Math.max(160, config.maxWidth);
        float screenCap = graphics.guiWidth() * 0.40f / scale;
        float effectiveMax = Math.min(maxWidth, screenCap);
        if (boxWidth > effectiveMax) {
            scale = Math.max(0.55f, scale * (effectiveMax / boxWidth));
        }

        int virtualWidth = (int) (graphics.guiWidth() / scale);

        // 弹簧动画：胶囊尺寸向目标逼近；内容仍按目标尺寸布局，整体在动画胶囊内居中
        if (animWidth < 0.0f) {
            animWidth = boxWidth;
            animHeight = boxHeight;
        }
        animWidth += (boxWidth - animWidth) * springK;
        animHeight += (boxHeight - animHeight) * springK;
        int drawW = Math.max(24, (int) Math.round(animWidth));
        int drawH = Math.max(14, (int) Math.round(animHeight));

        // 焦点环：准星目标切换时外圈闪一下
        Object key = target == null ? null : target.focusKey;
        if (key != null && !key.equals(lastFocusKey)) {
            focusPulse = 1.0f;
        }
        lastFocusKey = key;
        if (focusPulse > 0.0f) {
            focusPulse = Math.max(0.0f, focusPulse - dt / FOCUS_PULSE_SECONDS);
        }

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);

        int x = (virtualWidth - drawW) / 2 + config.offsetX;
        int contentX = (virtualWidth - boxWidth) / 2 + config.offsetX;
        int y = config.offsetY;
        int radius = Math.min(Math.max(0, config.radius), drawH / 2);

        if (focusPulse > 0.02f) {
            int alpha = (int) (focusPulse * 0.6f * 255.0f);
            RenderUtil.roundedRect(graphics, x - 1, y - 1, drawW + 2, drawH + 2, radius + 1,
                    (alpha << 24) | 0x00FFFFFF);
        }

        drawCapsule(graphics, x, y, drawW, drawH, radius, config);

        if (idle) {
            int tx = contentX + (boxWidth - idleTextWidth) / 2;
            int ty = y + (baseHeight - 8) / 2;
            if (weatherType != 0) {
                drawWeatherIcon(graphics, tx, y + 2, weatherType);
                tx += WEATHER_SIZE + WEATHER_GAP;
            }
            if (!idleFps.isEmpty()) {
                graphics.drawString(font, idleFps, tx, ty, TITLE, true);
                tx += font.width(idleFps);
            }
            if (!idleFps.isEmpty() && !idleTime.isEmpty()) {
                tx += 7;
            }
            if (!idleTime.isEmpty()) {
                graphics.drawString(font, idleTime, tx, ty, SUBTITLE, true);
            }
            graphics.pose().popMatrix();
            return;
        }

        int textX = contentX + padX;
        if (hasIcon) {
            int iconY = y + (baseHeight - iconSize) / 2;
            int iconX = contentX + padX;
            if (target.skin != null) {
                // 玩家头像：交给原版 PlayerFaceRenderer 画脸 + 帽子层，
                // 不走玩家头颅物品——那是 3D 方块模型，会在图标框外漏出一条暗边
                PlayerFaceRenderer.draw(graphics, target.skin, iconX, iconY, iconSize);
            } else {
                // 裁到 16x16：1.21 的 GUI 物品渲染会带底部投影，超出格子时会露出一条
                graphics.enableScissor(iconX, iconY, iconX + iconSize, iconY + iconSize);
                graphics.renderItem(target.icon, iconX, iconY);
                graphics.disableScissor();
            }
            textX = contentX + padX + iconSize + gap;
        }

        if (hasSubtitle) {
            graphics.drawString(font, title, textX, y + 5, TITLE, true);
            graphics.drawString(font, subtitle, textX, y + 16, SUBTITLE, true);
        } else {
            graphics.drawString(font, title, textX, y + (baseHeight - 8) / 2, TITLE, true);
        }

        if (showContainer) {
            int countY = hasSubtitle ? y + 5 : y + (baseHeight - 8) / 2;
            graphics.drawString(font, countText, contentX + boxWidth - padX - font.width(countText),
                    countY, SUBTITLE, true);
        }

        if (showContainer) {
            int gx = contentX + padX;
            int gy = y + baseHeight + 2;
            if (gridMode) {
                // 先铺满所有格子底，再统一绘制物品，避免物品被后续格子的底色盖住
                for (int slot = 0; slot < totalSlots; slot++) {
                    int col = slot % GRID_COLS;
                    int row = slot / GRID_COLS;
                    drawSlot(graphics, gx + col * (CELL + CELL_GAP), gy + row * (CELL + CELL_GAP));
                }
                for (int slot = 0; slot < totalSlots; slot++) {
                    ItemStack stack = target.containerItems.get(slot);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    int col = slot % GRID_COLS;
                    int row = slot / GRID_COLS;
                    int cx = gx + col * (CELL + CELL_GAP);
                    int cy = gy + row * (CELL + CELL_GAP);
                    // 槽位 18×18，物品 16×16 内嵌偏移 1px，正好压住灰底不盖边框
                    graphics.renderItem(stack, cx + 1, cy + 1);
                    graphics.renderItemDecorations(font, stack, cx + 1, cy + 1);
                }
            } else {
                int count = target.containerItems.size();
                boolean any = false;
                for (ItemStack stack : target.containerItems) {
                    if (!stack.isEmpty()) {
                        any = true;
                        break;
                    }
                }
                if (!any) {
                    graphics.drawString(font, Component.translatable("islet.container.empty"),
                            gx, gy + 4, SUBTITLE, true);
                } else {
                    for (int index = 0; index < count; index++) {
                        ItemStack stack = target.containerItems.get(index);
                        if (stack.isEmpty()) {
                            continue;
                        }
                        int col = index % 9;
                        int row = index / 9;
                        int slotX = gx + col * 18;
                        int slotY = gy + row * 18;
                        graphics.renderItem(stack, slotX, slotY);
                        graphics.renderItemDecorations(font, stack, slotX, slotY);
                    }
                }
            }
        }

        graphics.pose().popMatrix();
    }

    /** 背景三档：0 透明、1 磨砂玻璃、2 原生纯黑（不透明度走配置）。 */
    private static void drawCapsule(GuiGraphics graphics, int x, int y, int w, int h, int r, IsletConfig config) {
        int style = Math.max(0, Math.min(2, config.backgroundStyle));
        if (style == 0) {
            RenderUtil.roundedRect(graphics, x, y, w, h, r, RenderUtil.withAlpha(BORDER, 0.5f));
            RenderUtil.roundedRect(graphics, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1),
                    RenderUtil.withAlpha(BG, 0.2f));
            return;
        }
        if (style == 1) {
            RenderUtil.roundedRect(graphics, x, y, w, h, r, FROST_EDGE);
            RenderUtil.roundedRect(graphics, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1),
                    RenderUtil.withAlpha(BG, 0.72f));
            int hiH = Math.max(3, h / 2);
            RenderUtil.gradientRoundedRect(graphics, x + 1, y + 1, w - 2, hiH, Math.max(0, r - 1),
                    FROST_HI, 0x00FFFFFF);
            if (w > r * 2) {
                graphics.fill(x + r, y, x + w - r, y + 1,
                        RenderUtil.withAlpha(0xFFFFFF, 0.16f));
            }
            return;
        }
        RenderUtil.roundedRect(graphics, x, y, w, h, r, RenderUtil.withAlpha(BORDER, 1.0f));
        RenderUtil.roundedRect(graphics, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1),
                RenderUtil.withAlpha(BG, config.opacity));
    }

    /** 游戏内时间：0 tick = 06:00，一天 24000 tick。 */
    private static String gameTimeText(Minecraft minecraft) {
        if (minecraft.level == null) {
            return "";
        }
        long dayTime = minecraft.level.getDayTime() % 24000L;
        int hh = (int) ((dayTime / 1000L + 6L) % 24L);
        int mm = (int) ((dayTime % 1000L) * 60L / 1000L);
        return String.format("%02d:%02d", hh, mm);
    }

    /** 现实时间 HH:mm：取玩家电脑的系统时区（LocalTime.now 用的是 JVM 默认时区），不写死任何时区。 */
    private static String realTimeText() {
        return java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }

    /** 按配置拼时间显示：关 / 游戏 / 现实 / 游戏 + 现实。 */
    private static String timeText(Minecraft minecraft, IsletConfig config) {
        return switch (config.timeMode) {
            case 1 -> gameTimeText(minecraft);
            case 2 -> realTimeText();
            case 3 -> {
                String game = gameTimeText(minecraft);
                String real = realTimeText();
                yield game.isEmpty() ? real : game + " · " + real;
            }
            default -> "";
        };
    }

    private static final int WEATHER_SIZE = 14;
    private static final int WEATHER_GAP = 4;

    /** 0=不显示，1=晴，2=雨，3=雪，4=雷雨。 */
    private static int currentWeather(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return 0;
        }
        if (!minecraft.level.dimensionType().hasSkyLight()) {
            return 0;
        }
        if (!minecraft.level.isRaining()) {
            return 1;
        }
        BlockPos pos = minecraft.player.blockPosition();
        Biome biome = minecraft.level.getBiome(pos).value();
        if (biome.getPrecipitationAt(pos, minecraft.level.getSeaLevel()) == Biome.Precipitation.SNOW) {
            return 3;
        }
        return minecraft.level.isThundering() ? 4 : 2;
    }

    /** 9×9 像素天气图标：晴（按游戏时间昼夜变化）/ 雨云 / 雪花 / 雷雨。 */
    private static void drawWeatherIcon(GuiGraphics graphics, int x, int y, int type) {
        if (type != 1) {
            // 雨/雪/雷图标按 9×9 画的，放到 14×14 框里各偏 2 像素居中
            x += 2;
            y += 2;
        }
        switch (type) {
            case 1 -> drawSkyIcon(graphics, x, y);
            case 2 -> {
                graphics.fill(x + 1, y + 3, x + 8, y + 6, 0xFF9AA7B8);
                graphics.fill(x + 3, y + 1, x + 6, y + 3, 0xFF9AA7B8);
                graphics.fill(x + 2, y + 7, x + 3, y + 9, 0xFF57A8FF);
                graphics.fill(x + 4, y + 7, x + 5, y + 9, 0xFF57A8FF);
                graphics.fill(x + 6, y + 7, x + 7, y + 9, 0xFF57A8FF);
            }
            case 3 -> {
                // 先铺深色粗十字当描边，白底胶囊上也能看清
                int edge = 0xFF5A6474;
                graphics.fill(x + 3, y, x + 6, y + 9, edge);
                graphics.fill(x, y + 3, x + 9, y + 6, edge);
                int w = 0xFFFFFFFF;
                graphics.fill(x + 4, y + 1, x + 5, y + 8, w);
                graphics.fill(x + 1, y + 4, x + 8, y + 5, w);
                graphics.fill(x + 2, y + 2, x + 3, y + 3, w);
                graphics.fill(x + 6, y + 6, x + 7, y + 7, w);
                graphics.fill(x + 6, y + 2, x + 7, y + 3, w);
                graphics.fill(x + 2, y + 6, x + 3, y + 7, w);
            }
            default -> {
                graphics.fill(x + 1, y + 2, x + 8, y + 5, 0xFF6E7A8C);
                graphics.fill(x + 3, y, x + 6, y + 2, 0xFF6E7A8C);
                graphics.fill(x + 4, y + 5, x + 5, y + 7, 0xFFFFD23F);
                graphics.fill(x + 3, y + 7, x + 4, y + 8, 0xFFFFD23F);
                graphics.fill(x + 5, y + 7, x + 6, y + 8, 0xFFFFD23F);
                graphics.fill(x + 2, y + 8, x + 3, y + 9, 0xFF57A8FF);
                graphics.fill(x + 6, y + 8, x + 7, y + 9, 0xFF57A8FF);
            }
        }
    }

    /**
     * 晴天图标按游戏内时间连续变化：白天是八瓣太阳，黄昏/黎明太阳沉到地平线只剩半轮，
     * 夜里换成月亮。日月都画在同一个 9×9 图标框里，不随高度上下漂移。
     */
    private static void drawSkyIcon(GuiGraphics graphics, int x, int y) {
        Minecraft minecraft = Minecraft.getInstance();
        long time = minecraft.level == null ? 6000L : minecraft.level.getDayTime() % 24000L;
        // 6000 = 正午(+1)，18000 = 午夜(-1)，0 / 12000 正好在地平线
        float height = (float) Math.cos((time - 6000.0) / 24000.0 * Math.PI * 2.0);
        // 太阳落到地平线时还留半轮，等太阳彻底落下去月亮才淡入，两者不糊在一起
        float sun = clamp((height + 0.25f) / 0.25f);
        float moon = clamp((-height - 0.08f) / 0.17f);
        if (sun > 0.02f) {
            drawSun(graphics, x, y, sun, height);
        }
        if (moon > 0.02f) {
            drawMoon(graphics, x, y, moon);
        }
        if (sun > 0.05f && height < 0f) {
            // 只有太阳真的沉到地平线以下（6:00 前 / 18:00 后）才补这条淡线，
            // 白天不能画，否则会横穿太阳，看着像多了一条灰色横杠
            graphics.fill(x, y + 9, x + 14, y + 10,
                    RenderUtil.withAlpha(0xFF8A94A6, 0.75f * sun));
        }
    }

    /** 太阳：14×14 圆盘 + 12 条光芒，每条芒从圆盘内部连出来，不会和本体断开。 */
    private static void drawSun(GuiGraphics graphics, int x, int y, float alpha, float height) {
        int color = RenderUtil.withAlpha(0xFFFFC64A, alpha);
        boolean setting = height < 0;
        // 落日只剩半轮时整颗往下挪 2px，让半轮重心落在图标正中
        int top = setting ? y + 2 : y;
        int clipBottom = y + (setting ? 9 : 14);
        double center = 6.5;
        for (int py = 0; py < 14; py++) {
            for (int px = 0; px < 14; px++) {
                double dx = px - center;
                double dy = py - center;
                if (dx * dx + dy * dy <= 4.2 * 4.2) {
                    fillClipped(graphics, x + px, top + py, x + px + 1, top + py + 1, color, clipBottom);
                }
            }
        }
        if (setting) {
            return;
        }
        // 12 条芒：从圆盘内部 (r=3.2) 画到 r=7.0，逐段取整保证像素连续
        for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(i * 30.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int step = 0; step <= 24; step++) {
                double r = 3.2 + (7.0 - 3.2) * step / 24.0;
                int px = (int) Math.round(center + r * cos);
                int py = (int) Math.round(center + r * sin);
                fillClipped(graphics, x + px, top + py, x + px + 1, top + py + 1, color, clipBottom);
            }
        }
    }

    /**
     * 月亮彩蛋：八种月相全部画出来——满月、亏凸、下弦、残月、新月、娥眉、上弦、盈凸。
     * 整个圆盘都在，只是亮部暗部随相位变化，新月也不会凭空消失。
     */
    private static void drawMoon(GuiGraphics graphics, int x, int y, float alpha) {
        Minecraft minecraft = Minecraft.getInstance();
        // 原版月相就是世界天数对 8 取余
        int phase = minecraft.level == null ? 0 : (int) ((minecraft.level.getDayTime() / 24000L) % 8L);
        int body = RenderUtil.withAlpha(0xFFE9EEF8, alpha);
        int shade = RenderUtil.withAlpha(0xFF4A5162, alpha);
        double radius = 5.2;
        double center = 6.5;
        double shadow = switch (phase) {
            case 1 -> 2.2;
            case 2 -> 4.6;
            case 3 -> 6.4;
            case 4 -> 7.4;
            case 5 -> -6.4;
            case 6 -> -4.6;
            case 7 -> -2.2;
            default -> Double.NaN;
        };
        for (int dy = -6; dy <= 6; dy++) {
            for (int dx = -6; dx <= 6; dx++) {
                if (dx * dx + dy * dy > radius * radius + 0.6) {
                    continue;
                }
                double sx = dx - shadow;
                boolean dark = !Double.isNaN(shadow) && sx * sx + dy * dy <= radius * radius + 0.6;
                int px = (int) Math.round(center + dx);
                int py = (int) Math.round(center + dy);
                graphics.fill(x + px, y + py, x + px + 1, y + py + 1, dark ? shade : body);
            }
        }
    }

    /** 画到地平线为止：太阳沉下去时只留上半轮。 */
    private static void fillClipped(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color, int clipBottom) {
        if (y1 >= clipBottom) {
            return;
        }
        graphics.fill(x1, y1, x2, Math.min(y2, clipBottom), color);
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    /**
     * 通知栈：无准星目标时展示，最多 3 条，自上而下排列。
     * 每条 = 深色胶囊 + 左侧类型色条 + 16x16 图标 + 标题（可选副标题）。
     */
    private static void renderNotifications(GuiGraphics graphics, Font font, IsletConfig config) {
        List<Notification> list = NotificationQueue.active();
        if (list.isEmpty()) {
            return;
        }
        float scale = Math.max(0.75f, Math.min(1.75f, config.scale));
        int virtualWidth = (int) (graphics.guiWidth() / scale);
        int padX = 8;
        int iconSize = 16;

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);

        int y = config.offsetY;
        for (Notification notification : list) {
            String title = truncate(font, notification.title.getString(), NOTIFY_TEXT_WIDTH);
            String subtitle = notification.subtitle == null
                    ? null
                    : truncate(font, notification.subtitle.getString(), NOTIFY_TEXT_WIDTH);
            int textWidth = Math.max(font.width(title), subtitle == null ? 0 : font.width(subtitle));
            int boxWidth = Math.max(140, padX + iconSize + 6 + textWidth + padX);
            int boxHeight = subtitle == null ? 20 : 28;
            int radius = Math.min(Math.max(0, config.radius), boxHeight / 2);
            int x = (virtualWidth - boxWidth) / 2 + config.offsetX;

            drawCapsule(graphics, x, y, boxWidth, boxHeight, radius, config);

            int iconX = x + padX;
            int iconY = y + (boxHeight - iconSize) / 2;
            graphics.renderItem(notification.icon, iconX, iconY);

            int textX = iconX + iconSize + 6;
            if (subtitle == null) {
                graphics.drawString(font, title, textX, y + (boxHeight - 8) / 2, TITLE, true);
            } else {
                graphics.drawString(font, title, textX, y + 5, TITLE, true);
                graphics.drawString(font, subtitle, textX, y + 16, SUBTITLE, true);
            }

            y += boxHeight + 4;
        }

        graphics.pose().popMatrix();
    }

    /**
     * 音乐胶囊：唱片机在放时带进度条，BGM 只显示「背景音乐」。
     * 右侧同时列出帧率 / 游戏时间；progress 传负数表示不画进度条；
     * spin 为真时图标绕自身中心顺时针旋转一圈 2.4 秒。
     */
    private static void renderMusic(GuiGraphics graphics, Font font, IsletConfig config,
                                    Component title, Component subtitle, ItemStack icon, float progress,
                                    boolean spin, String fpsText, String timeText) {
        int padX = 8;
        int gap = 6;
        int iconSize = 16;
        boolean hasBar = progress >= 0.0f;
        boolean hasIcon = !icon.isEmpty();

        int weatherType = config.showWeather ? currentWeather(Minecraft.getInstance()) : 0;
        int rightWidth = 0;
        if (weatherType != 0) {
            rightWidth += WEATHER_SIZE + WEATHER_GAP;
        }
        if (!fpsText.isEmpty()) {
            rightWidth += font.width(fpsText);
            if (!timeText.isEmpty()) {
                rightWidth += 7;
            }
        }
        if (!timeText.isEmpty()) {
            rightWidth += font.width(timeText);
        }
        int rightBlock = rightWidth > 0 ? rightWidth + gap : 0;

        int textRoom = Math.max(40, NOTIFY_TEXT_WIDTH - rightBlock);
        String titleText = truncate(font, title.getString(), textRoom);
        String subtitleText = truncate(font, subtitle.getString(), textRoom);
        int textWidth = Math.max(font.width(titleText), font.width(subtitleText));
        int contentWidth = (hasIcon ? iconSize + gap : 0) + textWidth + rightBlock;
        int boxWidth = Math.max(110, contentWidth + padX * 2);
        int boxHeight = hasBar ? 34 : 28;

        float scale = Math.max(0.75f, Math.min(1.75f, config.scale));
        int maxWidth = Math.max(160, config.maxWidth);
        float screenCap = graphics.guiWidth() * 0.44f / scale;
        float effectiveMax = Math.min(maxWidth, screenCap);
        if (boxWidth > effectiveMax) {
            scale = Math.max(0.55f, scale * (effectiveMax / boxWidth));
        }

        int virtualWidth = (int) (graphics.guiWidth() / scale);
        int x = (virtualWidth - boxWidth) / 2 + config.offsetX;
        int y = config.offsetY;
        int radius = Math.min(Math.max(0, config.radius), boxHeight / 2);

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);

        drawCapsule(graphics, x, y, boxWidth, boxHeight, radius, config);

        int iconX = x + padX;
        if (hasIcon) {
            if (spin) {
                drawSpinningItem(graphics, icon, iconX, y + 6);
            } else {
                graphics.renderItem(icon, iconX, y + 6);
            }
        }
        int textX = hasIcon ? iconX + iconSize + gap : x + padX;
        // 没有副标题时（游戏 BGM），标题与左侧图标垂直居中对齐
        int titleY = subtitleText.isBlank() ? y + (boxHeight - 9) / 2 : y + 5;
        graphics.drawString(font, titleText, textX, titleY, TITLE, true);
        if (!subtitleText.isBlank()) {
            graphics.drawString(font, subtitleText, textX, y + 16, SUBTITLE, true);
        }

        if (rightWidth > 0) {
            int rx = x + boxWidth - padX - rightWidth;
            int rightY = titleY;
            if (weatherType != 0) {
                drawWeatherIcon(graphics, rx, rightY - 3, weatherType);
                rx += WEATHER_SIZE + WEATHER_GAP;
            }
            if (!fpsText.isEmpty()) {
                graphics.drawString(font, fpsText, rx, rightY, SUBTITLE, true);
                rx += font.width(fpsText) + (timeText.isEmpty() ? 0 : 7);
            }
            if (!timeText.isEmpty()) {
                graphics.drawString(font, timeText, rx, rightY, SUBTITLE, true);
            }
        }

        if (hasBar) {
            int barX = x + padX;
            int barY = y + boxHeight - 7;
            int barWidth = boxWidth - padX * 2;
            graphics.fill(barX, barY, barX + barWidth, barY + 2, BAR_TRACK);
            int filled = (int) (barWidth * Math.max(0.0f, Math.min(1.0f, progress)));
            if (filled > 0) {
                graphics.fill(barX, barY, barX + filled, barY + 2, SUBTITLE);
            }
        }

        graphics.pose().popMatrix();
    }

    /**
     * 绕图标自身中心（16x16 的中心）旋转，看起来像唱片在转。
     * 屏幕坐标系 y 向下，正角度即视觉顺时针；2.4 秒一圈。
     */
    private static void drawSpinningItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        float angle = (System.currentTimeMillis() % 2400L) / 2400.0f * (float) (Math.PI * 2.0);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + 8.0f, y + 8.0f);
        pose.rotate(angle);
        pose.translate(-(x + 8.0f), -(y + 8.0f));
        graphics.renderItem(stack, x, y);
        pose.popMatrix();
    }

    private static String truncate(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        int ellipsis = font.width("…");
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - ellipsis)) + "…";
    }

    /** 容器格子：1:1 复刻原版槽位 18×18 —— #8B8B8B 灰底，上/左 1px 纯白外框，下/右 1px #373737 暗边。 */
    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + CELL, y + CELL, SLOT_FILL);
        graphics.fill(x, y, x + CELL, y + 1, SLOT_LIGHT);
        graphics.fill(x, y, x + 1, y + CELL, SLOT_LIGHT);
        graphics.fill(x, y + CELL - 1, x + CELL, y + CELL, SLOT_DARK);
        graphics.fill(x + CELL - 1, y, x + CELL, y + CELL, SLOT_DARK);
    }
}
