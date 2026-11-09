package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.util.TaczCompat;
import com.tacz.guns.api.item.IGun;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 弹药征用：击杀后直接填充主弹匣，数量按弹匣容量、永恒改装等级和溢出上限计算。
 */
public final class SalvageState {
	private SalvageState() {
	}

	public static void onKill(ServerPlayerEntity player, ItemStack gun, int level) {
		if (player == null || gun == null || gun.isEmpty() || level <= 0) {
			return;
		}
		IGun iGun = IGun.getIGunOrNull(gun);
		int capacity = TaczCompat.magazineCapacity(gun);
		if (iGun == null || capacity <= 0) {
			return;
		}
		double ratio = GunLevelMod.CONFIG.chipSalvageMagazineRatio;
		int wanted = Math.max(GunLevelMod.CONFIG.chipSalvageMinAmmo,
				(int) Math.ceil(capacity * ratio * level));
		int current = Math.max(0, iGun.getCurrentAmmoCount(gun));
		int limit = Math.max(0, (int) Math.round(capacity
				* GunLevelMod.CONFIG.chipSalvageCapacityCapRatio));
		int target = Math.min(limit, current + wanted);
		if (target > current) {
			iGun.setCurrentAmmoCount(gun, target);
		}
	}
}
