package dev.suiyun.islet.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 服务端 -> 客户端：附近唱片机正在播放的曲目。
 *
 * 客户端读不到 JukeboxBlockEntity 的唱片内容（BlockEntity 默认不发 update packet），
 * 所以由服务端每 20 tick 主动推一条。
 */
public record JukeboxStatePayload(BlockPos pos, ItemStack disc, String title,
                                  int lengthTicks, int elapsedTicks) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<JukeboxStatePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("islet", "jukebox_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, JukeboxStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, JukeboxStatePayload::pos,
                    ItemStack.OPTIONAL_STREAM_CODEC, JukeboxStatePayload::disc,
                    ByteBufCodecs.STRING_UTF8, JukeboxStatePayload::title,
                    ByteBufCodecs.VAR_INT, JukeboxStatePayload::lengthTicks,
                    ByteBufCodecs.VAR_INT, JukeboxStatePayload::elapsedTicks,
                    JukeboxStatePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
