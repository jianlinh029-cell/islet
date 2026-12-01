package dev.suiyun.islet.config;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 设置主屏：只保留三个入口（启用 / 通知 / 背景样式），点进去才是明细。
 * 拖动滑块即时预览，离开时落盘。
 */
public class IsletConfigScreen extends Screen {

    private static final int LABEL_COLOR = 0xFF9C94A8;

    private final Screen parent;

    public IsletConfigScreen(Screen parent) {
        super(Component.translatable("islet.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 180;
        int h = 20;
        int gap = 10;
        int cx = (this.width - w) / 2;
        int y = 54;

        addRenderableWidget(Button.builder(Component.translatable("islet.config.page.general"),
                        b -> this.minecraft.setScreen(new IsletGeneralScreen(this)))
                .bounds(cx, y, w, h).build());
        addRenderableWidget(Button.builder(Component.translatable("islet.config.page.notify"),
                        b -> this.minecraft.setScreen(new IsletNotifyScreen(this)))
                .bounds(cx, y + h + gap, w, h).build());
        addRenderableWidget(Button.builder(Component.translatable("islet.config.page.appearance"),
                        b -> this.minecraft.setScreen(new IsletAppearanceScreen(this)))
                .bounds(cx, y + (h + gap) * 2, w, h).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(cx, y + (h + gap) * 3 + 8, w, h).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("v" + IsletConfig.modVersion()), this.width / 2, 26, LABEL_COLOR);
    }

    @Override
    public void onClose() {
        IsletConfig.save();
        if (this.parent != null) {
            this.minecraft.setScreen(this.parent);
        } else {
            super.onClose();
        }
    }
}
