package dev.suiyun.islet.config;

import net.minecraft.network.chat.Component;

/** 子屏：总开关 + 方块 / 生物信息显示项。 */
public class IsletGeneralScreen extends IsletSubScreen {

    public IsletGeneralScreen(IsletConfigScreen parent) {
        super(Component.translatable("islet.config.page.general"), parent);
    }

    @Override
    protected void init() {
        IsletConfig config = IsletConfig.get();
        int w = 200;
        int x = (this.width - w) / 2;
        int y = 44;
        int row = 22;

        addRenderableWidget(ConfigWidgets.toggle(x, y, w, "islet.config.enabled",
                () -> config.enabled, v -> config.enabled = v));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row, w, "islet.config.blockId",
                () -> config.showBlockId, v -> config.showBlockId = v));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row * 2, w, "islet.config.hardness",
                () -> config.showHardness, v -> config.showHardness = v));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row * 3, w, "islet.config.entityHealth",
                () -> config.showEntityHealth, v -> config.showEntityHealth = v));
        addRenderableWidget(ConfigWidgets.cycle(x, y + row * 4, w, 3,
                () -> config.containerMode, v -> config.containerMode = v,
                IsletGeneralScreen::containerText));

        addRenderableWidget(ConfigWidgets.back((this.width - 120) / 2, this.height - 30, 120, 18,
                this::onClose));
    }

    private static Component containerText(int mode) {
        String valueKey = switch (mode) {
            case 0 -> "islet.config.container.off";
            case 1 -> "islet.config.container.single";
            default -> "islet.config.container.merge";
        };
        return ConfigWidgets.cycleText("islet.config.container", valueKey);
    }
}
