package dev.suiyun.islet.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 读取 AdvancementToast 的私有字段，供 ToastManagerMixin 在拦截时取成就内容。
 * 对象此时已构造完成，字段一定已赋值。
 */
@Mixin(AdvancementToast.class)
public interface AdvancementToastAccessor {

    @Accessor("advancement")
    AdvancementHolder islet$advancement();
}
