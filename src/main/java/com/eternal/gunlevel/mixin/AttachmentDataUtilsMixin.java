package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.ExtremeFireState;
import com.eternal.gunlevel.effect.ThunderVoiceState;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.item.GunExtremeData;
import com.eternal.gunlevel.item.GunRoarData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 主弹匣容量的唯一改写点。
 *
 * <p>锚在 {@code AttachmentDataUtils.getAmmoCountWithAttachment}：TACZ 里「这一匣装满是多少发」
 * 只有这一个来源，容量 HUD、换弹要抽多少发都是从它算出来的，所以改容量必须在这儿改，
 * 别处动都是只改显示。极光匣的翻倍在换弹那条局部变量上（见 LivingEntityReloadMixin），两者互不影响。
 */
@Mixin(com.tacz.guns.util.AttachmentDataUtils.class)
public abstract class AttachmentDataUtilsMixin {

	@Inject(method = "getAmmoCountWithAttachment", at = @At("RETURN"), cancellable = true, remap = false)
	private static void gunlevel$capacity(ItemStack gun, GunData data, CallbackInfoReturnable<Integer> cir) {
		int capacity = cir.getReturnValue();
		if (capacity <= 0) {
			return;
		}
		// 咆哮匣与极限火力定点都是技能造出来的特殊弹匣，不参与比例乘算；定点期间固定 1 发。
		if (GunRoarData.isMagOn(gun)) {
			cir.setReturnValue(Math.max(1, GunLevelMod.CONFIG.chipRoarMagAmmo));
			return;
		}
		if (GunExtremeData.isOn(gun)) {
			cir.setReturnValue(1);
			return;
		}
		double scale = ThunderVoiceState.capacityScale(gun);
		// 蓝·弹匣扩容：定值一档，与迅雷的减容量在同一条链上连乘（极光翻倍在换弹局部变量上，不在这）
		if (GunChipData.get(gun).contains(Chip.MAG_SIZE_MOD)) {
			scale *= 1.0 + GunLevelMod.CONFIG.chipBlueMagSize;
		}
		if (scale == 1.0) {
			return;
		}
		cir.setReturnValue(Math.max(1, (int) Math.round(capacity * scale)));
	}
}
