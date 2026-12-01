package dev.suiyun.islet.render;

import net.minecraft.client.gui.GuiGraphics;

/**
 * 绘制工具：M0 先用逐行填充做圆角，后续换成 SDF / 九宫格贴图。
 */
public final class RenderUtil {

    private RenderUtil() {
    }

    public static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
        gradientRoundedRect(graphics, x, y, width, height, radius, color, color);
    }

    /** 逐行填充的圆角矩形，纵向颜色从 topColor 线性过渡到 bottomColor。 */
    public static void gradientRoundedRect(GuiGraphics graphics, int x, int y, int width, int height,
                                           int radius, int topColor, int bottomColor) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        for (int row = 0; row < height; row++) {
            int inset;
            if (row < r) {
                inset = r - (int) Math.sqrt((double) (r * r - (r - row) * (r - row)));
            } else if (row >= height - r) {
                int d = height - 1 - row;
                inset = r - (int) Math.sqrt((double) (r * r - (r - d) * (r - d)));
            } else {
                inset = 0;
            }
            float t = height <= 1 ? 0.0f : row / (float) (height - 1);
            int color = topColor == bottomColor ? topColor : lerpColor(topColor, bottomColor, t);
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
        }
    }

    /** ARGB 线性插值，t=0 取 a，t=1 取 b。 */
    public static int lerpColor(int a, int b, float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        int aa = (int) (((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * k);
        int rr = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * k);
        int gg = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * k);
        int bb = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    public static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
