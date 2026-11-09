package com.eternal.gunlevel.item;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

import java.util.UUID;

/** 爆裂射击的每把枪独立身份：让同一位玩家手上的两把枪各记各的充能。 */
public final class GunBurstData {
	private static final String TAG = "tacz_gun_level_burst_id";
	private static final UUID NONE = new UUID(0L, 0L);

	private GunBurstData() {
	}

	public static UUID id(ItemStack stack) {
		if (stack.isEmpty()) {
			return NONE;
		}
		NbtCompound nbt = stack.getNbt();
		if (nbt != null && nbt.containsUuid(TAG)) {
			return nbt.getUuid(TAG);
		}
		UUID id = UUID.randomUUID();
		stack.getOrCreateNbt().putUuid(TAG, id);
		return id;
	}
}