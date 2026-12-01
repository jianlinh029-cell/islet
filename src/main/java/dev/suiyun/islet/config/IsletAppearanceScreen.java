package dev.suiyun.islet.config;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** 子屏：背景样式 / 预设 / 缩放等外观项。 */
public class IsletAppearanceScreen extends IsletSubScreen {

    private static final String[] PRESETS = {"compact", "standard", "wide"};

    public IsletAppearanceScreen(IsletConfigScreen parent) {
        super(Component.translatable("islet.config.page.appearance"), parent);
    }

    @Override
    protected void init() {
        IsletConfig config = IsletConfig.get();
        int colW = 150;
        int gapX = 12;
        int left = (this.width - (colW * 2 + gapX)) / 2;
        int right = left + colW + gapX;
        int row = 22;
        int top = 44;

        // 左列：预设循环 / 背景样式循环 / 重置
        addRenderableWidget(ConfigWidgets.cycle(left, top, colW, 3, () -> presetIndex(config.preset),
                i -> {
                    config.applyPreset(PRESETS[i]);
                    this.rebuildWidgets();
                }, i -> ConfigWidgets.cycleText("islet.config.preset", presetValueKey(i))));

        addRenderableWidget(ConfigWidgets.cycle(left, top + row, colW, 3,
                () -> config.backgroundStyle, v -> config.backgroundStyle = v,
                IsletAppearanceScreen::bgText));

        addRenderableWidget(Button.builder(Component.translatable("islet.config.reset"), b -> {
            config.applyPreset("standard");
            config.containerMode = 2;
            config.timeMode = 1;
            config.idleShowFps = true;
            config.musicEnabled = true;
            this.rebuildWidgets();
        }).bounds(left, top + row * 2, colW, 18).build());

        // 右列：滑块
        addRenderableWidget(ConfigWidgets.slider(right, top, colW, "islet.config.scale",
                0.75, 1.75, config.scale, v -> config.scale = (float) v));
        addRenderableWidget(ConfigWidgets.slider(right, top + row, colW, "islet.config.maxWidth",
                240, 420, config.maxWidth, v -> config.maxWidth = (int) Math.round(v)));
        addRenderableWidget(ConfigWidgets.slider(right, top + row * 2, colW, "islet.config.opacity",
                0.6, 1.0, config.opacity, v -> config.opacity = (float) v));
        addRenderableWidget(ConfigWidgets.slider(right, top + row * 3, colW, "islet.config.radius",
                6, 20, config.radius, v -> config.radius = (int) Math.round(v)));
        addRenderableWidget(ConfigWidgets.slider(right, top + row * 4, colW, "islet.config.offsetY",
                0, 80, config.offsetY, v -> config.offsetY = (int) Math.round(v)));

        addRenderableWidget(ConfigWidgets.back((this.width - 120) / 2, top + row * 5 + 6, 120, 18,
                this::onClose));
    }

    private static int presetIndex(String preset) {
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].equals(preset)) {
                return i;
            }
        }
        return 1;
    }

    private static String presetValueKey(int index) {
        return switch (index) {
            case 0 -> "islet.config.preset.compact";
            case 2 -> "islet.config.preset.wide";
            default -> "islet.config.preset.standard";
        };
    }

    private static Component bgText(int style) {
        String valueKey = switch (style) {
            case 0 -> "islet.config.bg.clear";
            case 1 -> "islet.config.bg.frost";
            default -> "islet.config.bg.solid";
        };
        return ConfigWidgets.cycleText("islet.config.background", valueKey);
    }
}
