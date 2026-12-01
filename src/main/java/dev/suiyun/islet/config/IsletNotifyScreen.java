package dev.suiyun.islet.config;

import net.minecraft.network.chat.Component;

/** 子屏：通知总开关 + 灵动岛右侧信息项（帧率 / 时间 / 背景音乐）。 */
public class IsletNotifyScreen extends IsletSubScreen {

    public IsletNotifyScreen(IsletConfigScreen parent) {
        super(Component.translatable("islet.config.page.notify"), parent);
    }

    @Override
    protected void init() {
        IsletConfig config = IsletConfig.get();
        int w = 200;
        int x = (this.width - w) / 2;
        int y = 44;
        int row = 22;

        addRenderableWidget(ConfigWidgets.toggle(x, y, w, "islet.config.notifications",
                () -> config.notificationsEnabled, v -> config.notificationsEnabled = v));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row, w, "islet.config.fps",
                () -> config.idleShowFps, v -> config.idleShowFps = v));
        addRenderableWidget(ConfigWidgets.cycle(x, y + row * 2, w, 4,
                () -> config.timeMode, v -> config.timeMode = v,
                IsletNotifyScreen::timeText));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row * 3, w, "islet.config.music",
                () -> config.musicEnabled, v -> config.musicEnabled = v));
        addRenderableWidget(ConfigWidgets.toggle(x, y + row * 4, w, "islet.config.weather",
                () -> config.showWeather, v -> config.showWeather = v));

        addRenderableWidget(ConfigWidgets.back((this.width - 120) / 2, this.height - 30, 120, 18,
                this::onClose));
    }

    private static Component timeText(int mode) {
        String valueKey = switch (mode) {
            case 0 -> "islet.config.time.off";
            case 1 -> "islet.config.time.game";
            case 2 -> "islet.config.time.real";
            default -> "islet.config.time.both";
        };
        return ConfigWidgets.cycleText("islet.config.time", valueKey);
    }
}
