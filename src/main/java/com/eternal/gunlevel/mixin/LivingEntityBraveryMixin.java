package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.ExtremeFireState;
import com.eternal.gunlevel.effect.MedalState;
import com.eternal.gunlevel.item.GunChipData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 勇者无惧的代价：主手拿着装了这颗芯片的枪时，受到的伤害放大 15%。
 *
 * <p>挂在 {@code LivingEntity#damage} 的入参上，也就是护甲与魔咒减免**之前**。Forge 版用
 * {@code LivingHurtEvent}，它正是在 {@code LivingEntity#hurt}（同一个方法，只是映射名不同）
 * 开头、减免之前触发，所以两边放大的那个量是同一个，不会出现「同一颗芯片两个 loader 数值不同」。
 *
 * <p>只认主手：这颗芯片的收益（+20% 伤害）本来就只属于扣它的那把枪，
 * 换枪就该连代价一起换掉，不然会出现「拿别的枪打人却替这把枪挨罚」。
 * 紫芯片·不破誓约的 15% 减免也挂在这里（同一个注入点做减法，两颗同装时乘法叠加）。
 * 金芯片·磐岩壁垒的「有护盾吸收时减免」同样挂这儿（它只管减伤，上限那档在 CombatState）。
 */
@Mixin(LivingEntity.class)
public class LivingEntityBraveryMixin {

	@Inject(method = "damage(Lnet/minecraft/entity/damage/DamageSource;F)Z", at = @At("HEAD"))
	private void gunlevel$extremeExplosionHit(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (amount > 0 && source.isIn(net.minecraft.registry.tag.DamageTypeTags.IS_EXPLOSION)) {
			ExtremeFireState.countExplosionHit(source.getSource());
		}
	}

	@ModifyVariable(method = "damage(Lnet/minecraft/entity/damage/DamageSource;F)Z",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float gunlevel$braveButExposed(float amount) {
		if (!((Object) this instanceof PlayerEntity player)) {
			return amount;
		}
		ItemStack gun = player.getMainHandStack();
		if (GunChipData.holdsChip(gun, Chip.FEARLESS)) {
			amount *= 1.0F + (float) GunLevelMod.CONFIG.chipPurpleFearlessDamageTaken;
		}
		if (GunChipData.holdsChip(gun, Chip.STEADFAST_OATH)) {
			amount *= 1.0F - (float) GunLevelMod.CONFIG.chipPurpleOathReduction;
		}
		// 磐岩壁垒：有护盾吸收时受伤减免（有吸收=岩系玩法的进行时）
		if (GunChipData.holdsChip(gun, Chip.ROCK_WARD) && player.getAbsorptionAmount() > 0) {
			int level = GunLevelData.getLevel(gun);
			amount *= 1.0F - (float) (GunLevelMod.CONFIG.chipRockDamageReduction * level);
		}
		// 荣誉勋章：自己受到伤害立刻整条清零（用户口径）
		MedalState.onPlayerDamaged(player);
		return amount;
	}
}
