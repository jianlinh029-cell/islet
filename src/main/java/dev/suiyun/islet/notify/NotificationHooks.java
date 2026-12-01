package dev.suiyun.islet.notify;

import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.music.JukeboxWatcher;
import dev.suiyun.islet.music.MusicWatcher;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * 通知触发源：
 * 1. 成就解锁（AdvancementToastMixin）
 * 2. 玩家聊天（ClientReceiveMessageEvents.CHAT）
 * 3. 系统消息（可选，默认关闭，避免命令回显刷屏）
 * 4. 手持物耐久低于 10%
 * 5. 药水效果剩余 ≤ 10 秒
 */
public final class NotificationHooks {

    private static final Set<String> DURABILITY_WARNED = new HashSet<>();
    private static final Set<String> POTION_WARNED = new HashSet<>();

    private NotificationHooks() {
    }

    public static void register() {
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            if (!IsletConfig.get().notificationsEnabled) {
                return;
            }
            // 自己发出去的消息不弹通知，避免自言自语刷屏
            if (Minecraft.getInstance().player != null
                    && sender.id().equals(Minecraft.getInstance().player.getUUID())) {
                return;
            }
            NotificationQueue.push(NotificationType.CHAT,
                    Component.literal(sender.name()),
                    message,
                    NotificationType.CHAT.icon,
                    "chat:" + sender.name() + ":" + message.getString());
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !IsletConfig.get().notificationsEnabled || !IsletConfig.get().notifyGameMessages) {
                return;
            }
            NotificationQueue.push(NotificationType.CHAT,
                    Component.translatable("islet.notify.system"),
                    message,
                    NotificationType.CHAT.icon,
                    "game:" + message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(NotificationHooks::tick);
    }

    private static void tick(Minecraft client) {
        NotificationQueue.tick();

        Player player = client.player;
        if (player == null) {
            DURABILITY_WARNED.clear();
            POTION_WARNED.clear();
            return;
        }
        // 音乐监听与通知总开关无关：idle 区要能常驻显示曲名
        MusicWatcher.tick(client);
        JukeboxWatcher.tick();
        if (!IsletConfig.get().notificationsEnabled) {
            return;
        }
        checkDurability(player);
        checkPotion(player);
    }

    private static void checkDurability(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return;
        }
        int max = stack.getMaxDamage();
        if (max <= 1) {
            return;
        }
        int remaining = max - stack.getDamageValue();
        if (remaining <= 0 || remaining > Math.max(1, max / 10)) {
            return;
        }
        String key = "dur:" + stack.getItem().toString() + ":" + remaining;
        if (DURABILITY_WARNED.contains(key)) {
            return;
        }
        DURABILITY_WARNED.add(key);
        NotificationQueue.push(NotificationType.DURABILITY,
                Component.translatable("islet.notify.durability.title"),
                Component.translatable("islet.notify.durability.detail", stack.getHoverName(), remaining),
                stack,
                key);
    }

    private static void checkPotion(Player player) {
        Set<String> activeKeys = new HashSet<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.isInfiniteDuration()) {
                continue;
            }
            int duration = effect.getDuration();
            if (duration <= 0 || duration > 200) {
                continue;
            }
            String effectId = effect.getEffect().value().getDescriptionId();
            activeKeys.add(effectId);
            if (POTION_WARNED.contains(effectId)) {
                continue;
            }
            POTION_WARNED.add(effectId);
            NotificationQueue.push(NotificationType.POTION,
                    Component.translatable("islet.notify.potion.title"),
                    Component.translatable("islet.notify.potion.detail",
                            Component.translatable(effectId), (duration + 19) / 20),
                    NotificationType.POTION.icon,
                    "pot:" + effectId);
        }
        POTION_WARNED.retainAll(activeKeys);
    }
}
