package dev.suiyun.islet.mixin;

import dev.suiyun.islet.notify.NotificationQueue;
import dev.suiyun.islet.notify.NotificationType;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管原版成就 toast：
 * 1. 从 AdvancementToast 取成就标题 / 描述 / 图标推进 Islet 通知队列；
 * 2. 取消右上角原版弹窗，避免同一个成就被显示两次。
 */
@Mixin(ToastManager.class)
public class ToastManagerMixin {

    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void islet$interceptAdvancementToast(Toast toast, CallbackInfo ci) {
        if (!(toast instanceof AdvancementToast advancementToast)) {
            return;
        }
        AdvancementHolder advancement = ((AdvancementToastAccessor) advancementToast).islet$advancement();
        DisplayInfo display = advancement == null ? null : advancement.value().display().orElse(null);
        if (display != null) {
            NotificationQueue.push(NotificationType.ADVANCEMENT,
                    display.getTitle(),
                    display.getDescription(),
                    display.getIcon(),
                    "adv:" + advancement.id());
        }
        ci.cancel();
    }
}
