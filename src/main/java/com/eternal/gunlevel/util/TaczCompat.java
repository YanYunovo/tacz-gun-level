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

	/**
	 * 这把枪「这一匣装满是多少发」的唯一真值（带配件修正，也含我们挂在同一条链上的
	 * 迅雷减容/弹匣扩容；极光翻倍在换弹局部变量上，不在这）。拿不到枪数据时返回 0。
	 */
	public static int magazineCapacity(ItemStack gun) {
		IGun iGun = IGun.getIGunOrNull(gun);
		if (iGun == null) {
			return 0;
		}
		return com.tacz.guns.api.TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
				.map(index -> com.tacz.guns.util.AttachmentDataUtils
						.getAmmoCountWithAttachment(gun, index.getGunData()))
				.orElse(0);
	}

	/** 这把枪的逻辑弹型 id（ammoId 在 NBT 上，不是物品 id；拿不到返回 null） */
	public static Identifier ammoIdOf(ItemStack gun) {
		IGun iGun = IGun.getIGunOrNull(gun);
		if (iGun == null) {
			return null;
		}
		return com.tacz.guns.api.TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
				.map(index -> index.getGunData().getAmmoId())
				.orElse(null);
	}
}
