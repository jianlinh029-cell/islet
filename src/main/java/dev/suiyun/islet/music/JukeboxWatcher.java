package dev.suiyun.islet.music;

import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.net.JukeboxStatePayload;
import dev.suiyun.islet.notify.NotificationQueue;
import dev.suiyun.islet.notify.NotificationType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 唱片机监听。
 *
 * 客户端拿不到 JukeboxBlockEntity 的唱片内容（服务端只同步了方块状态，没同步方块实体 NBT），
 * 所以真实数据由服务端每 20 tick 通过 {@link JukeboxStatePayload} 推过来；
 * 客户端只负责本地插值（每 tick 推进一格进度）与「3 秒没更新就认为停了」的超时清理。
 */
public final class JukeboxWatcher {

    private static final int STALE_TICKS = 60;

    private static BlockPos pos;
    private static Component songTitle;
    private static ItemStack songIcon = ItemStack.EMPTY;
    private static int elapsed;
    private static int length;
    private static int stale;

    private JukeboxWatcher() {
    }

    public static boolean isPlaying() {
        return pos != null && songTitle != null;
    }

    public static Component title() {
        return songTitle;
    }

    public static ItemStack icon() {
        return songIcon;
    }

    public static int elapsed() {
        return elapsed;
    }

    public static int length() {
        return length;
    }

    public static float progress() {
        return length <= 0 ? 0.0f : Math.min(1.0f, elapsed / (float) length);
    }

    public static String timeText() {
        return mmss(Math.min(elapsed, Math.max(0, length))) + " / " + mmss(length);
    }

    /** 收到服务端同步。 */
    public static void acceptServerState(JukeboxStatePayload payload) {
        boolean isNew = pos == null
                || !pos.equals(payload.pos())
                || songTitle == null
                || !songTitle.getString().equals(payload.title());

        pos = payload.pos();
        songTitle = Component.literal(payload.title());
        songIcon = payload.disc().copy();
        length = payload.lengthTicks();
        elapsed = payload.elapsedTicks();
        stale = 0;

        if (isNew && !MusicWatcher.isPlaying() && IsletConfig.get().notificationsEnabled) {
            NotificationQueue.push(NotificationType.MUSIC,
                    Component.translatable("islet.music.record"),
                    songTitle.copy().append(" · " + mmss(length)),
                    songIcon.copy(),
                    "music:" + pos.toShortString() + "|" + payload.title());
        }
    }

    public static void tick() {
        if (pos == null) {
            return;
        }
        if (++stale > STALE_TICKS) {
            reset();
            return;
        }
        elapsed++;
        if (length > 0 && elapsed > length) {
            reset();
        }
    }

    public static void clear() {
        reset();
    }

    private static void reset() {
        pos = null;
        songTitle = null;
        songIcon = ItemStack.EMPTY;
        elapsed = 0;
        length = 0;
        stale = 0;
    }

    private static String mmss(int ticks) {
        int totalSeconds = Math.max(0, ticks / 20);
        return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
}
