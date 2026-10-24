package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.FlameRoarState;
import com.eternal.gunlevel.effect.HuntState;
import com.eternal.gunlevel.effect.WindGuardState;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 芯片主动技能的客户端接线：一个技能键（默认 V，可在「控制」里改）把按键请求交给服务端结算，
 * 再加风元素枪的二段跳，以及护佑移速修正的本端同步。
 *
 * <p>二段跳只做在客户端：1.20.1 玩家的移动由客户端预测、服务端接受客户端上报的位置，
 * 在服务端给玩家加初速反而会被下一帧的位置包抹掉。免摔落伤害那条才需要服务端说了算。
 */
public final class ChipSkillKeys {
	/** 与原版起跳同一档初速（LivingEntity#getJumpVelocity 是 protected，取不出来就照抄这个数） */
	private static final double AIR_JUMP_VELOCITY = 0.42;

	private KeyBinding skillKey;
	/** 这一段腾空已经用过的气跳次数，落地清零 */
	private boolean airJumpUsed;

	private ChipSkillKeys() {
	}

	public static ChipSkillKeys register() {
		ChipSkillKeys keys = new ChipSkillKeys();
		keys.skillKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.tacz_gun_level.chip_skill", InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_V, "key.category.tacz_gun_level"));
		ClientTickEvents.END_CLIENT_TICK.register(keys::tick);
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(WindGuardState.GUARD_CHANNEL_ID),
				(client, handler, buf, sender) -> WindGuardState.applySpeedClient(client.player,
						buf.readBoolean()));
		// 烈焰咆哮的减速：同一个形状，两端各挂一份移速修正（原版不同步玩家属性）
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(FlameRoarState.SPEED_CHANNEL_ID),
				(client, handler, buf, sender) -> FlameRoarState.applySpeedClient(client.player,
						buf.readBoolean()));
		// 狩猎时刻那档移速加成：同一个形状，两端各挂一份
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(HuntState.SPEED_CHANNEL_ID),
				(client, handler, buf, sender) -> HuntState.applySpeedClient(client.player,
						buf.readBoolean()));
		// 灵动步伐：移速 +20% 与护甲 −4 一起挂/一起摘，客户端那份还管 HUD 上那排护甲图标对不对
		ClientPlayNetworking.registerGlobalReceiver(
				GunLevelMod.id(com.eternal.gunlevel.effect.NimbleState.CHANNEL_ID),
				(client, handler, buf, sender) -> com.eternal.gunlevel.effect.NimbleState.applyClient(
						client.player, buf.readBoolean()));
		// 硬化护甲：护甲 +4，同一个形状
		ClientPlayNetworking.registerGlobalReceiver(
				GunLevelMod.id(com.eternal.gunlevel.effect.HardenedState.CHANNEL_ID),
				(client, handler, buf, sender) -> com.eternal.gunlevel.effect.HardenedState.applyClient(
						client.player, buf.readBoolean()));
		return keys;
	}

	private void tick(MinecraftClient client) {
		if (client.player == null || client.currentScreen != null) {
			return;
		}
		while (skillKey.wasPressed()) {
			// 只报「按下了技能键」，能不能放、放哪一颗都由服务端裁决
			ClientPlayNetworking.send(GunLevelMod.id(WindGuardState.SKILL_CHANNEL_ID),
					PacketByteBufs.create());
		}
		airJump(client);
	}

	private void airJump(MinecraftClient client) {
		// 按键标记每 tick 都要读走一次，否则腾空期间按的那一下会攒着、落地后又冒出来
		boolean pressed = client.options.jumpKey.wasPressed();
		if (!canAirJump(client.player)) {
			return;
		}
		if (client.player.isOnGround()) {
			airJumpUsed = false;
			return;
		}
		// 只有已经开始下落了才给第二次跳：上升途中把 y 重新设成起跳初速，只是把这一跳拉长，
		// 看着就是「跳跃高度增加」而不是二段跳（用户实测到的正是这个）
		if (airJumpUsed || !pressed || client.player.getVelocity().y > 0.0
				|| client.player.getAbilities().flying || client.player.isFallFlying()
				|| client.player.isTouchingWater() || client.player.isClimbing()) {
			return;
		}
		airJumpUsed = true;
		var velocity = client.player.getVelocity();
		client.player.setVelocity(velocity.x, AIR_JUMP_VELOCITY, velocity.z);
		client.player.velocityModified = true;
		client.player.fallDistance = 0.0F;
	}

	/** 二段跳的两颗芯片：灵风之祝（风元素枪）或紫芯片·风灵祝福（任意枪，只看主手） */
	private static boolean canAirJump(net.minecraft.entity.LivingEntity entity) {
		if (WindGuardState.passiveActive(entity)) {
			return true;
		}
		return entity instanceof net.minecraft.entity.player.PlayerEntity player
				&& com.eternal.gunlevel.item.GunChipData.holdsChip(player.getMainHandStack(),
						com.eternal.gunlevel.effect.Chip.WIND_GRACE);
	}
}
