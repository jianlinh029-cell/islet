package dev.suiyun.islet.config;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** 配置页共用的小部件（开关 / 循环按钮 / 滑块）；由各 Screen 自己 addRenderableWidget。 */
final class ConfigWidgets {

    private ConfigWidgets() {
    }

    static Button toggle(int x, int y, int w, String labelKey,
                         BooleanSupplier getter, Consumer<Boolean> setter) {
        return Button.builder(toggleText(labelKey, getter.getAsBoolean()), b -> {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            b.setMessage(toggleText(labelKey, next));
        }).bounds(x, y, w, 18).build();
    }

    static Button cycle(int x, int y, int w, int count, IntSupplier getter, IntConsumer setter,
                        IntFunction<Component> labeler) {
        return Button.builder(labeler.apply(getter.getAsInt()), b -> {
            int next = (getter.getAsInt() + 1) % count;
            setter.accept(next);
            b.setMessage(labeler.apply(next));
        }).bounds(x, y, w, 18).build();
    }

    static AbstractSliderButton slider(int x, int y, int w, String labelKey,
                                       double min, double max, double current, DoubleConsumer setter) {
        return new AbstractSliderButton(x, y, w, 18,
                sliderText(labelKey, current), (current - min) / (max - min)) {
            @Override
            protected void updateMessage() {
                this.setMessage(sliderText(labelKey, min + (max - min) * this.value));
            }

            @Override
            protected void applyValue() {
                setter.accept(min + (max - min) * this.value);
            }
        };
    }

    static Button back(int x, int y, int w, int h, Runnable action) {
        return Button.builder(Component.translatable("islet.config.back"), b -> action.run())
                .bounds(x, y, w, h).build();
    }

    static Component toggleText(String labelKey, boolean value) {
        return Component.translatable("islet.config.toggle",
                Component.translatable(labelKey),
                Component.translatable(value ? "islet.config.on" : "islet.config.off"));
    }

    /** 循环按钮文案：「标签：当前值」。 */
    static Component cycleText(String labelKey, String valueKey) {
        return Component.translatable("islet.config.toggle",
                Component.translatable(labelKey),
                Component.translatable(valueKey));
    }

    static Component sliderText(String labelKey, double value) {
        String num = Math.abs(value - Math.round(value)) < 0.005
                ? String.valueOf((int) Math.round(value))
                : String.format("%.2f", value);
        return Component.translatable("islet.config.slider",
                Component.translatable(labelKey),
                Component.literal(num));
    }
}
