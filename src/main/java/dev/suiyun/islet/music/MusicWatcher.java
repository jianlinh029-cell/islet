package dev.suiyun.islet.music;

import dev.suiyun.islet.notify.NotificationQueue;
import dev.suiyun.islet.notify.NotificationType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * BGM 监听：1.21.11 的 MusicManager 会给出当前正在播放的曲目翻译键，
 * 曲目变化时推一条音乐通知，idle 时也能常驻显示曲名 + 对应唱片（v0.7.1 起）。
 */
public final class MusicWatcher {

    private static String currentKey;
    /** 调试用：/isletdebug bgm <key> 之后的强制曲目，正常流程不会赋值。 */
    private static String forcedKey;

    private MusicWatcher() {
    }

    /** 当前曲目键（短名，如 music.cat）；调试强制值优先。 */
    public static String bgmKey() {
        return forcedKey != null ? forcedKey : currentKey;
    }

    public static boolean isPlaying() {
        String key = bgmKey();
        return key != null && !key.isBlank();
    }

    public static Component currentTitle() {
        return MusicDiscs.title(bgmKey());
    }

    public static ItemStack icon() {
        return MusicDiscs.icon(bgmKey());
    }

    /** 强制显示某个曲目，仅用于实机验证唱片图标与旋转，退出客户端即失效。 */
    public static void forceKey(String key) {
        forcedKey = key;
    }

    public static void clearForce() {
        forcedKey = null;
    }

    public static void tick(Minecraft client) {
        MusicManager manager = client.getMusicManager();
        if (manager == null) {
            currentKey = null;
            return;
        }
        String key = manager.getCurrentMusicTranslationKey();
        if (key == null || key.isBlank()) {
            currentKey = null;
            return;
        }
        if (!key.equals(currentKey)) {
            currentKey = key;
            if (dev.suiyun.islet.config.IsletConfig.get().notificationsEnabled) {
                NotificationQueue.push(NotificationType.MUSIC,
                        Component.translatable("islet.music.bgm"),
                        MusicDiscs.title(key),
                        MusicDiscs.icon(key),
                        "bgm:" + key);
            }
        }
    }
}
