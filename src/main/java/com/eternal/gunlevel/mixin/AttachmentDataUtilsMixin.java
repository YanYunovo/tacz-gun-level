package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.ThunderVoiceState;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 迅雷之音的主弹匣容量减少。
 *
 * <p>锚在 {@code AttachmentDataUtils.getAmmoCountWithAttachment}：TACZ 里「这一匣装满是多少发」
 * 只有这一个来源，容量 HUD、换弹要抽多少发都是从它算出来的，所以减容量必须在这儿减，
 * 别处改都是只改显示。极光匣的翻倍在换弹那条局部变量上（见 LivingEntityReloadMixin），两者互不影响。
 */
@Mixin(com.tacz.guns.util.AttachmentDataUtils.class)
public abstract class AttachmentDataUtilsMixin {

	@Inject(method = "getAmmoCountWithAttachment", at = @At("RETURN"), cancellable = true, remap = false)
	private static void gunlevel$capacity(ItemStack gun, GunData data, CallbackInfoReturnable<Integer> cir) {
		int capacity = cir.getReturnValue();
		double scale = ThunderVoiceState.capacityScale(gun);
		if (capacity <= 0 || scale == 1.0) {
			return;
		}
		cir.setReturnValue(Math.max(1, (int) Math.round(capacity * scale)));
	}
}
