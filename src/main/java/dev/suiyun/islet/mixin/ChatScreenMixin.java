package dev.suiyun.islet.mixin;

import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.render.ChatOpenAnimation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 聊天界面从灵动岛展开：整块聊天 UI 以“岛中心”为起点、缩放展开，并向左下方落位。
 * 按 T 或 / 打开聊天都会走这里。
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    @Unique
    private boolean islet$introApplied;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void islet$resetIntro(String initial, boolean draft, CallbackInfo ci) {
        ChatOpenAnimation.restart();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void islet$introPush(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!ChatOpenAnimation.active()) {
            return;
        }
        float p = ChatOpenAnimation.progress();
        float e = ChatOpenAnimation.ease(p);
        float gw = graphics.guiWidth();
        float gh = graphics.guiHeight();

        // 聊天内容的落点：屏幕下方偏左（输入框在上方一点的视觉重心）
        float pivotX = gw * 0.35f;
        float pivotY = gh - 44.0f;
        // 起点：灵动岛胶囊中心
        float originX = gw * 0.5f;
        float originY = IsletConfig.get().offsetY + 13.0f;

        float tx = originX + (pivotX - originX) * e;
        float ty = originY + (pivotY - originY) * e - ChatOpenAnimation.lift(p) * (1.0f - e);
        float s = 0.34f + 0.66f * e;

        graphics.pose().pushMatrix();
        graphics.pose().translate(tx, ty);
        graphics.pose().scale(s, s);
        graphics.pose().translate(-pivotX, -pivotY);
        islet$introApplied = true;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void islet$introPop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (islet$introApplied) {
            graphics.pose().popMatrix();
            islet$introApplied = false;
        }
    }
}
