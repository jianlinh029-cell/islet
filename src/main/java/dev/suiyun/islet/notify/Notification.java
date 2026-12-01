package dev.suiyun.islet.notify;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class Notification {

    public final NotificationType type;
    public final Component title;
    public final Component subtitle;
    public final ItemStack icon;
    public final String dedupKey;
    public int ticksLeft;

    public Notification(NotificationType type, Component title, Component subtitle,
                        ItemStack icon, String dedupKey, int ticksLeft) {
        this.type = type;
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.dedupKey = dedupKey;
        this.ticksLeft = ticksLeft;
    }
}
