package dev.suiyun.islet.render;

import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.net.ContainerCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;
import java.util.Optional;

/**
 * 当前准星目标：客户端可见的方块 / 实体数据。
 * 容器内容通过 islet:container_request / container_content 由服务端回传。
 */
public final class LookTarget {

    public final Component title;
    public final Component subtitle;
    public final ItemStack icon;
    /** 玩家实体专用：该玩家的皮肤，渲染时交给原版 PlayerFaceRenderer 画头像；null 表示用 icon 物品图标。 */
    public final PlayerSkin skin;
    /** 非容器方块为 null；空容器为空列表。 */
    public final List<ItemStack> containerItems;
    /** 容器总格数；非容器为 0。 */
    public final int containerSize;
    /** 容器已占用格数；非容器为 0。 */
    public final int usedSlots;
    /** 焦点环用：目标身份，切换时触发一次高亮。 */
    public final Object focusKey;

    private LookTarget(Component title, Component subtitle, ItemStack icon, PlayerSkin skin,
                       List<ItemStack> containerItems, int containerSize, int usedSlots,
                       Object focusKey) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.skin = skin;
        this.containerItems = containerItems;
        this.containerSize = containerSize;
        this.usedSlots = usedSlots;
        this.focusKey = focusKey;
    }

    public static LookTarget capture(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return null;
        }
        HitResult hit = minecraft.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        if (hit instanceof BlockHitResult blockHit) {
            return captureBlock(minecraft, blockHit.getBlockPos());
        }
        if (hit instanceof EntityHitResult entityHit) {
            return captureEntity(entityHit.getEntity());
        }
        return null;
    }

    private static LookTarget captureBlock(Minecraft minecraft, BlockPos pos) {
        BlockState state = minecraft.level.getBlockState(pos);
        if (state.isAir()) {
            return null;
        }
        IsletConfig config = IsletConfig.get();

        BlockEntity blockEntity = minecraft.level.getBlockEntity(pos);
        boolean isContainer = blockEntity instanceof Container;
        ContainerCache.Entry entry = isContainer ? ContainerCache.get(pos) : null;

        MutableComponent title = Component.empty().append(state.getBlock().getName());
        MutableComponent subtitle = Component.empty();
        if (config.showBlockId) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            subtitle.append(Component.literal(id.toString()).withStyle(ChatFormatting.GRAY));
        }
        if (config.showHardness) {
            float hardness = state.getDestroySpeed(minecraft.level, pos);
            if (hardness >= 0.0f) {
                if (!subtitle.getSiblings().isEmpty()) {
                    subtitle.append(Component.literal("  ").withStyle(ChatFormatting.GRAY));
                }
                subtitle.append(Component.translatable("islet.block.hardness", format(hardness)));
            }
        }
        int used = 0;
        if (entry != null) {
            for (ItemStack stack : entry.items()) {
                if (!stack.isEmpty()) {
                    used++;
                }
            }
        }

        ItemStack icon = new ItemStack(state.getBlock().asItem());
        List<ItemStack> items = entry != null ? entry.items() : null;
        int size = entry != null ? entry.size() : 0;
        // 焦点键只记“类型”，不记坐标：一路扫过同样的草方块不重复闪，换到石头才闪一次
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return new LookTarget(title, subtitle, icon, null, items, size, used,
                "block:" + blockId + (isContainer ? "#container" : ""));
    }

    private static LookTarget captureEntity(Entity entity) {
        MutableComponent title = Component.empty().append(entity.getName());
        MutableComponent subtitle = Component.empty();
        if (entity instanceof LivingEntity living && IsletConfig.get().showEntityHealth) {
            subtitle.append(Component.translatable("islet.entity.health",
                    format(living.getHealth()), format(living.getMaxHealth())));
        } else {
            subtitle.append(Component.literal(EntityType.getKey(entity.getType()).toString()).withStyle(ChatFormatting.GRAY));
        }
        String focusKey = entity instanceof ItemEntity itemEntity && !itemEntity.getItem().isEmpty()
                ? "item:" + BuiltInRegistries.ITEM.getKey(itemEntity.getItem().getItem())
                : "entity:" + EntityType.getKey(entity.getType());
        return new LookTarget(title, subtitle, entityIcon(entity), playerSkin(entity),
                null, 0, 0, focusKey);
    }

    /**
     * 玩家实体不再用玩家头颅物品（那是默认 Steve 头，且 3D 模型会在图标框外漏出一条边），
     * 直接取该玩家的皮肤，渲染时按原版头像（脸 + 帽子层）绘制。
     */
    private static PlayerSkin playerSkin(Entity entity) {
        if (entity instanceof AbstractClientPlayer clientPlayer) {
            return clientPlayer.getSkin();
        }
        return null;
    }

    /**
     * 实体图标：掉落物用物品本体的贴图；生物统一用刷怪蛋（僵尸 / 骷髅 / 苦力怕都不再用头颅），
     * 玩家没有刷怪蛋，保留玩家头颅；最后才退回命名牌。
     */
    private static ItemStack entityIcon(Entity entity) {
        if (entity instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty()) {
                return stack.copy();
            }
        }
        if (entity instanceof Player) {
            return new ItemStack(Items.PLAYER_HEAD);
        }
        Identifier eggId = Identifier.withDefaultNamespace(
                EntityType.getKey(entity.getType()).getPath() + "_spawn_egg");
        Optional<Item> egg = BuiltInRegistries.ITEM.getOptional(eggId);
        if (egg.isPresent() && egg.get() != Items.AIR) {
            return new ItemStack(egg.get());
        }
        return new ItemStack(Items.NAME_TAG);
    }

    private static String format(float value) {
        if (Math.abs(value - Math.round(value)) < 0.001f) {
            return Integer.toString(Math.round(value));
        }
        return String.format("%.1f", value);
    }
}
