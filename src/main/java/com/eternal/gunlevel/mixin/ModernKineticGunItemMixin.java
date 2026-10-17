package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.LevelScaling;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 弹道窗口：TACZ 在这里读取 BulletData.getSpeed 与 GunData.getInaccuracy，
 * 窗口内等级缩放会同时作用到实际初速与散布。
 */
@Mixin(com.tacz.guns.item.ModernKineticGunItem.class)
public abstract class ModernKineticGunItemMixin {

	@Inject(method = "shoot(Lnet/minecraft/item/ItemStack;Ljava/util/function/Supplier;"
			+ "Ljava/util/function/Supplier;ZLnet/minecraft/entity/LivingEntity;)V",
			at = @At("HEAD"))
	private void gunlevel$beginWindow(ItemStack gun, Supplier<Float> yaw, Supplier<Float> pitch,
			boolean b, LivingEntity shooter, CallbackInfo ci) {
		LevelScaling.beginWindow(LevelScaling.levelOfStack(gun), shooter);
	}

	@Inject(method = "shoot(Lnet/minecraft/item/ItemStack;Ljava/util/function/Supplier;"
			+ "Ljava/util/function/Supplier;ZLnet/minecraft/entity/LivingEntity;)V",
			at = @At("RETURN"))
	private void gunlevel$endWindow(ItemStack gun, Supplier<Float> yaw, Supplier<Float> pitch,
			boolean b, LivingEntity shooter, CallbackInfo ci) {
		LevelScaling.endWindow();
	}
}
