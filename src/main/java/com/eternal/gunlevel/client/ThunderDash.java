package com.eternal.gunlevel.client;

import com.eternal.gunlevel.effect.ThunderVoiceState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 迅捷闪冲的执行端：服务端只批「能不能冲、冲几格」，位置由客户端自己挪。
 *
 * <p>必须在客户端做：1.20.1 玩家移动是客户端预测的，服务端直接改位置会被下一帧位置包抹平。
 * 逐格往里退着试 {@code isSpaceFree}，撞墙时就停在墙前那一格，不会把人塞进方块里。
 */
public final class ThunderDash {
	private static final double STEP = 0.25;

	private ThunderDash() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ThunderVoiceState.DASH_CHANNEL_ID,
				(client, handler, buf, sender) -> {
					double blocks = buf.readDouble();
					client.execute(() -> dash(client.player, blocks));
				});
	}

	private static void dash(PlayerEntity player, double blocks) {
		if (player == null || blocks <= 0) {
			return;
		}
		Vec3d look = player.getRotationVector();
		double dx = look.x;
		double dz = look.z;
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length < 1.0E-4) {
			return;
		}
		dx /= length;
		dz /= length;
		Vec3d from = player.getPos();
		World world = player.getWorld();
		Box box = player.getBoundingBox();
		for (double step = blocks; step >= STEP; step -= STEP) {
			Vec3d to = from.add(dx * step, 0.0, dz * step);
			if (spaceAt(world, player, box.offset(to.x - from.x, 0.0, to.z - from.z))) {
				player.refreshPositionAndAngles(to.x, to.y, to.z, player.getYaw(), player.getPitch());
				// 位置改完要主动告诉服务端，否则它按老位置算，下一帧就把人拽回去
				player.velocityModified = true;
				return;
			}
		}
	}

	/** 那一格到底空不空：没有任何方块碰撞体挡着才算空 */
	private static boolean spaceAt(World world, PlayerEntity player, Box box) {
		return !world.getBlockCollisions(player, box).iterator().hasNext();
	}
}
