package com.eternal.gunlevel.mixin;

import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 只为拿到 protected 的 {@code Screen#addDrawableChild}。
 *
 * <p>不能用 Fabric 的 {@code Screens.getButtons(screen).add(...)}：那个包装列表按 {@code drawables}
 * 的长度算「追加到末尾」的下标，而原版「选项」的标签页界面里 {@code drawables} 比 {@code children} 多一项
 * （有只画不点的组件），换算出来的下标就越界 ——
 * {@code IndexOutOfBoundsException: Index: 8, Size: 7} at {@code ButtonList.translateIndex}，
 * 点标签页当场崩。走原版自己的方法，三个列表由 vanilla 维护，不会错位。
 */
@Mixin(Screen.class)
public interface ScreenDrawableChildAccessor {

	@Invoker("addDrawableChild")
	Element gunlevel$addDrawableChild(Element drawable);
}
