package dev.suiyun.islet;

import dev.suiyun.islet.net.ContainerContentPayload;
import dev.suiyun.islet.net.ContainerRequestPayload;
import dev.suiyun.islet.net.JukeboxStatePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 服务端侧：容器内容请求回传 + 唱片机播放状态广播。 */
public class IsletServer implements ModInitializer {

    private static final int JUKEBOX_SCAN_INTERVAL = 20;
    private static final double JUKEBOX_MAX_DISTANCE = 48.0;

    private static int tickCounter;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(ContainerRequestPayload.TYPE, ContainerRequestPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ContainerContentPayload.TYPE, ContainerContentPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(JukeboxStatePayload.TYPE, JukeboxStatePayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ContainerRequestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            BlockEntity blockEntity = player.level().getBlockEntity(payload.pos());
            // 合并模式且是箱子：ChestBlock.getContainer 会把相邻的另一半合成 54 格；单箱模式只取命中的那半
            Container container = null;
            net.minecraft.world.level.block.state.BlockState state = player.level().getBlockState(payload.pos());
            if (payload.mergeDouble()
                    && state.getBlock() instanceof net.minecraft.world.level.block.ChestBlock chest) {
                container = net.minecraft.world.level.block.ChestBlock.getContainer(
                        chest, state, player.level(), payload.pos(), true);
            } else if (blockEntity instanceof Container fallback) {
                container = fallback;
            }
            List<ItemStack> items = new ArrayList<>();
            int size = 0;
            if (container != null) {
                size = container.getContainerSize();
                for (int slot = 0; slot < size; slot++) {
                    // 保留空槽占位，客户端按槽位索引渲染格子
                    items.add(container.getItem(slot).copy());
                }
            }
            ServerPlayNetworking.send(player, new ContainerContentPayload(payload.pos(), size, items));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter % JUKEBOX_SCAN_INTERVAL != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                sendNearestJukebox(player);
            }
        });

        LoggerFactory.getLogger("islet").info("Islet server side initialized");
    }

    /** 找到玩家附近正在播放的唱片机，把曲目 / 时长 / 进度推给客户端。 */
    private static void sendNearestJukebox(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos origin = player.blockPosition();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        BlockPos bestPos = null;
        JukeboxBlockEntity best = null;
        double bestDistance = JUKEBOX_MAX_DISTANCE * JUKEBOX_MAX_DISTANCE;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk(chunkX + dx, chunkZ + dz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(chunkX + dx, chunkZ + dz);
                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    if (!(entry.getValue() instanceof JukeboxBlockEntity jukebox)) {
                        continue;
                    }
                    if (!jukebox.getSongPlayer().isPlaying()) {
                        continue;
                    }
                    double distance = entry.getKey().distSqr(origin);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = jukebox;
                        bestPos = entry.getKey();
                    }
                }
            }
        }

        if (best == null) {
            return;
        }
        JukeboxSong song = best.getSongPlayer().getSong();
        if (song == null) {
            return;
        }
        ServerPlayNetworking.send(player, new JukeboxStatePayload(
                bestPos,
                best.getTheItem().copy(),
                song.description().getString(),
                song.lengthInTicks(),
                (int) best.getSongPlayer().getTicksSinceSongStarted()));
    }
}
