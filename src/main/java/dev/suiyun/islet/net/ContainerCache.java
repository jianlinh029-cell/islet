package dev.suiyun.islet.net;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 客户端缓存：服务端回传的容器内容，短 TTL，避免每帧发包。 */
public final class ContainerCache {

    /** size 是容器总格数，items 只含非空槽。 */
    public record Entry(int size, List<ItemStack> items) {
    }

    private static final long TTL_MS = 2500L;
    private static final long REQUEST_INTERVAL_MS = 1200L;

    private static final Map<BlockPos, Entry> CACHE = new HashMap<>();
    private static final Map<BlockPos, Long> TIMES = new HashMap<>();
    private static BlockPos lastRequested;
    private static long lastRequestTime;

    private ContainerCache() {
    }

    public static void put(BlockPos pos, int size, List<ItemStack> items) {
        BlockPos key = pos.immutable();
        CACHE.put(key, new Entry(size, List.copyOf(items)));
        TIMES.put(key, System.currentTimeMillis());
    }

    /** 返回 null 表示该容器还没有服务端数据或已过期。 */
    public static Entry get(BlockPos pos) {
        BlockPos key = pos.immutable();
        Entry entry = CACHE.get(key);
        if (entry == null) {
            return null;
        }
        long time = TIMES.getOrDefault(key, 0L);
        if (System.currentTimeMillis() - time > TTL_MS) {
            CACHE.remove(key);
            TIMES.remove(key);
            return null;
        }
        return entry;
    }

    public static boolean shouldRequest(BlockPos pos) {
        long now = System.currentTimeMillis();
        if (pos.equals(lastRequested) && now - lastRequestTime < REQUEST_INTERVAL_MS) {
            return false;
        }
        lastRequested = pos.immutable();
        lastRequestTime = now;
        return true;
    }

    public static void clear() {
        CACHE.clear();
        TIMES.clear();
        lastRequested = null;
        lastRequestTime = 0L;
    }
}
