package com.eternal.gunlevel.client;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 冻结反应的纯客户端冰壳：只按截止刻显示，不触碰实体行为或碰撞箱。 */
public final class FrozenShellClient {
	private static final Map<UUID, Long> FROZEN_UNTIL = new HashMap<>();
	private static ClientWorld world;

	private FrozenShellClient() {
	}

	public static void update(UUID target, long until) {
		FROZEN_UNTIL.merge(target, until, Math::max);
	}

	public static void tick(MinecraftClient client) {
		if (client.world != world) {
			world = client.world;
			FROZEN_UNTIL.clear();
		}
		if (client.world != null) {
			long now = client.world.getTime();
			FROZEN_UNTIL.values().removeIf(until -> now >= until);
		}
	}

	private static boolean isFrozen(LivingEntity entity) {
		if (!entity.isAlive() || entity.isInvisible()) {
			return false;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return false;
		}
		Long until = FROZEN_UNTIL.get(entity.getUuid());
		return until != null && client.world.getTime() < until;
	}

	public static void render(LivingEntity entity, MatrixStack matrices,
			VertexConsumerProvider vertexConsumers, int light) {
		if (!isFrozen(entity)) {
			return;
		}
		float pad = 0.04F;
		float width = entity.getWidth() + pad * 2.0F;
		float height = entity.getHeight() + pad * 2.0F;
		matrices.push();
		matrices.translate(-width * 0.5F, -pad, -width * 0.5F);
		matrices.scale(width, height, width);
		MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(
				Blocks.ICE.getDefaultState(), matrices, vertexConsumers, light,
				OverlayTexture.DEFAULT_UV);
		matrices.pop();
	}
}
