package com.eternal.gunlevel.util;

import com.tacz.guns.api.item.IGun;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/**
 * 判断是否为 TACZ 枪械物品并读取 gun id。
 * 通过 IGun 接口识别，兼容附属/枪包模组的实现类。
 */
public final class TaczCompat {
	private TaczCompat() {
	}

	public static boolean isGun(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		return IGun.getIGunOrNull(stack) != null;
	}

	public static Identifier gunIdOf(ItemStack stack) {
		IGun gun = IGun.getIGunOrNull(stack);
		if (gun == null) {
			return null;
		}
		return gun.getGunId(stack);
	}

	/** 在射手手上或背包里找到对应 gunId 的枪物品；找不到返回 EMPTY */
	public static ItemStack findGunStack(LivingEntity shooter, Identifier gunId) {
		if (shooter == null || gunId == null) {
			return ItemStack.EMPTY;
		}
		ItemStack main = shooter.getMainHandStack();
		if (matches(main, gunId)) {
			return main;
		}
		ItemStack off = shooter.getOffHandStack();
		if (matches(off, gunId)) {
			return off;
		}
		if (shooter instanceof PlayerEntity player) {
			for (ItemStack stack : player.getInventory().main) {
				if (matches(stack, gunId)) {
					return stack;
				}
			}
		}
		return ItemStack.EMPTY;
	}

	private static boolean matches(ItemStack stack, Identifier gunId) {
		return isGun(stack) && gunId.equals(gunIdOf(stack));
	}
}
