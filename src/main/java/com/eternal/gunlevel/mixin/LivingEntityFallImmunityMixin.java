package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.WindGuardState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 灵风之祝的「免疫摔落伤害」：手持装了这颗芯片的风枪时，摔落伤害算出来就是 0。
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
		if (WindGuardState.passiveActive((LivingEntity) (Object) this)) {
			cir.setReturnValue(0);
		}
	}
}
