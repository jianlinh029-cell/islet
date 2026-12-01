package dev.suiyun.islet.notify;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 通知队列：最多同时 3 条，按类型优先级排序，单条默认 4 秒。
 * 同一条内容 3 秒内重复触发会被吞掉（避免刷屏）。
 */
public final class NotificationQueue {

    private static final int MAX_VISIBLE = 3;
    private static final int DEFAULT_TICKS = 80; // 20 tick/s × 4s
    private static final long DEDUP_MS = 3000L;

    private static final List<Notification> QUEUE = new ArrayList<>();
    private static final Map<String, Long> DEDUP = new HashMap<>();

    private NotificationQueue() {
    }

    public static void push(NotificationType type, Component title, Component subtitle,
                            ItemStack icon, String dedupKey) {
        push(new Notification(type, title, subtitle, icon, dedupKey, DEFAULT_TICKS));
    }

    public static void push(Notification notification) {
        long now = System.currentTimeMillis();
        Long last = DEDUP.get(notification.dedupKey);
        if (last != null && now - last < DEDUP_MS) {
            return;
        }
        DEDUP.put(notification.dedupKey, now);

        QUEUE.add(notification);
        QUEUE.sort(Comparator.comparingInt((Notification n) -> n.type.priority).reversed());
        while (QUEUE.size() > MAX_VISIBLE) {
            QUEUE.remove(QUEUE.size() - 1);
        }
    }

    public static void tick() {
        Iterator<Notification> iterator = QUEUE.iterator();
        while (iterator.hasNext()) {
            Notification notification = iterator.next();
            if (--notification.ticksLeft <= 0) {
                iterator.remove();
            }
        }
        if (!DEDUP.isEmpty()) {
            long now = System.currentTimeMillis();
            DEDUP.entrySet().removeIf(entry -> now - entry.getValue() > DEDUP_MS * 4);
        }
    }

    public static List<Notification> active() {
        return QUEUE;
    }

    public static boolean hasAny() {
        return !QUEUE.isEmpty();
    }

    public static void clear() {
        QUEUE.clear();
        DEDUP.clear();
    }
}
