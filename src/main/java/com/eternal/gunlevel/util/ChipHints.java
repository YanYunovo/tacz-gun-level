package com.eternal.gunlevel.util;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 芯片触发提示：服务端只把「哪颗芯片触发」发给客户端，位置和文案都由客户端 HUD 决定。
 * 走 action bar 会和测试假人的 DPS 读数重叠，所以自己画。
 */
public final class ChipHints {
	public static final String CHANNEL_ID = "chip_hint";
	/** 提示文案：「XX触发」 */
	public static final int TRIGGER = 0;
	/** 提示文案：「极光弹匣已就绪」——攒满命中时说的是「可以去换弹」，不是「这一发触发了什么」 */
	public static final int AURORA_READY = 1;
	/** 提示文案：「风的护佑已就绪」——主动技能冷却走完那一下，玩家该按的是技能键 */
	public static final int SKILL_READY = 2;
	/** 提示文案：「其他主动技能冷却中」——这一键被全局技能锁挡住了 */
	public static final int SKILL_LOCKED = 3;

	private ChipHints() {
	}

	public static void show(Entity shooter, Chip chip) {
		show(shooter, chip, TRIGGER);
	}

	public static void show(Entity shooter, Chip chip, int kind) {
		if (!(shooter instanceof ServerPlayerEntity player)) {
			return;
		}
		// 客户端没注册这个 channel（比如原版客户端连服）就不发，省得刷无用的包
		if (!ServerPlayNetworking.canSend(player, GunLevelMod.id(CHANNEL_ID))) {
			return;
		}
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(chip.ordinal());
		buf.writeVarInt(kind);
		ServerPlayNetworking.send(player, GunLevelMod.id(CHANNEL_ID), buf);
	}
}
