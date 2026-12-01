package dev.suiyun.islet.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 服务端 -> 客户端：某个容器方块的物品摘要。 */
public record ContainerContentPayload(BlockPos pos, int size, List<ItemStack> items) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ContainerContentPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("islet", "container_content"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ContainerContentPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ContainerContentPayload::pos,
                    ByteBufCodecs.VAR_INT, ContainerContentPayload::size,
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC, ContainerContentPayload::items,
                    ContainerContentPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
