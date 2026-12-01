package dev.suiyun.islet.render;

/**
 * 聊天界面的开场动画：从灵动岛的位置展开、向左下铺开。
 * 只在 ChatScreen 新建时重置一次，resize 不重播。
 */
public final class ChatOpenAnimation {

    /** 动画总时长（纳秒）。 */
    private static final long DURATION_NS = 350_000_000L;

    private static volatile long startNs = 0L;

    private ChatOpenAnimation() {
    }

    /** ChatScreen 新建时调用一次。 */
    public static void restart() {
        startNs = System.nanoTime();
    }

    /** 0 → 1 的原始线性进度；动画结束后停在 1。 */
    public static float progress() {
        long start = startNs;
        if (start == 0L) {
            return 1.0f;
        }
        float p = (System.nanoTime() - start) / (float) DURATION_NS;
        if (p >= 1.0f) {
            return 1.0f;
        }
        return p;
    }

    public static boolean active() {
        return progress() < 1.0f;
    }

    /** easeOutCubic：开头快、结尾缓。 */
    public static float ease(float p) {
        float inv = 1.0f - p;
        return 1.0f - inv * inv * inv;
    }

    /** 动画期间在 tap 位置的上方轻抬一下，做“从上方落下”的弧线。 */
    public static float lift(float p) {
        return (float) Math.sin(Math.PI * p) * 9.0f;
    }
}
