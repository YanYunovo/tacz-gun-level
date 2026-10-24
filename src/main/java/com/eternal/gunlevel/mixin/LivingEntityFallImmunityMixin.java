package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.WindGuardState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 免疫摔落伤害的两颗芯片：灵风之祝（风元素枪 + 芯片，见 {@link WindGuardState#passiveActive}）
 * 与紫芯片·风灵契约（风元素核芯 + 芯片，同样只看主手）。
 *
 * <p>挂在 {@code computeFallDamage} 而不是伤害事件上：摔落伤害是落地那刻按 fallDistance 现算的，
 * 从源头断掉连伤害源都不会产生（也就不会白白吃掉一次受伤间隔）。
 * 描述符只有基本类型，不引用 MC 类，但仍要 refmap 把方法名换成正式服的 intermediary 名。
 */
@Mixin(LivingEntity.class)
public class LivingEntityFallImmunityMixin {

	@Inject(method = "computeFallDamage(FF)I", at = @At("HEAD"), cancellable = true)
	private void gunlevel$noFallDamage(float fallDistance, float damageMultiplier,
			CallbackInfoReturnable<Integer> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (WindGuardState.passiveActive(self)
				|| WindGuardState.purpleWindActive(self, Chip.WIND_PACT)) {
			cir.setReturnValue(0);
		}
	}
}
