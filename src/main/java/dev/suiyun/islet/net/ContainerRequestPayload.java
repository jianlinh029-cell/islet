package dev.suiyun.islet.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 客户端 -> 服务端：请求某个容器方块的内容；mergeDouble 为真时把相邻双箱合成 54 格。 */
public record ContainerRequestPayload(BlockPos pos, boolean mergeDouble) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ContainerRequestPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("islet", "container_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ContainerRequestPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ContainerRequestPayload::pos,
                    ByteBufCodecs.BOOL, ContainerRequestPayload::mergeDouble,
                    ContainerRequestPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
