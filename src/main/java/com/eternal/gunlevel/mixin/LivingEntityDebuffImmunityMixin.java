package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.BloomDomain;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 净化领域第三档「免疫 debuff」：挡掉新施加的负面状态效果。
 * 挂在一切的总入口上 —— 单参数的 {@code addStatusEffect} 只是转调这个两参数版本，
 * 而本模组这版 Fabric API 没有状态效果事件（{@code ServerLivingEntityEvents} 只有伤害/死亡/转化），
 * 所以只能自己注入。正面与中立效果照常，玩家以外的目标照常（该挨的毒还得挨）。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDebuffImmunityMixin {

	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;"
			+ "Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
	private void gunlevel$blockDebuff(StatusEffectInstance effect, Entity cause,
			CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (effect.getEffectType().getCategory() == StatusEffectCategory.HARMFUL
				&& BloomDomain.isDebuffImmune(self)) {
			cir.setReturnValue(false);
		}
	}
}
