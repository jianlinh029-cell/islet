package dev.suiyun.islet.notify;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 通知类型：优先级决定队列排序，icon 是左侧 16x16 图标。
 */
public enum NotificationType {

    ADVANCEMENT(5, new ItemStack(Items.NETHER_STAR)),
    CHAT(4, new ItemStack(Items.PAPER)),
    DURABILITY(3, new ItemStack(Items.IRON_PICKAXE)),
    POTION(2, new ItemStack(Items.POTION)),
    MUSIC(1, new ItemStack(Items.MUSIC_DISC_CAT));

    public final int priority;
    public final ItemStack icon;

    NotificationType(int priority, ItemStack icon) {
        this.priority = priority;
        this.icon = icon;
    }
}
