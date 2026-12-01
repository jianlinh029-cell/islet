package dev.suiyun.islet.config;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 配置页子屏基类：标题 + 返回主屏。 */
abstract class IsletSubScreen extends Screen {

    static final int LABEL_COLOR = 0xFF9C94A8;

    protected final IsletConfigScreen parent;

    protected IsletSubScreen(Component title, IsletConfigScreen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    public void onClose() {
        IsletConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("v" + IsletConfig.modVersion()), this.width / 2, 26, LABEL_COLOR);
    }
}
