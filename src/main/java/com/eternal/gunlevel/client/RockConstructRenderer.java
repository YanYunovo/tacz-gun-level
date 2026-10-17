package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelMod;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.ZombieEntityRenderer;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;

/**
 * 岩元素造物（战术芯片·凝晶召唤）：模型、骨架、动画全部沿用原版僵尸，只把皮肤换成泥土。
 * 所以不需要新模型文件，也不注册自己的 EntityModelLayer。
 */
public class RockConstructRenderer extends ZombieEntityRenderer {
	private static final Identifier SKIN = GunLevelMod.id("textures/entity/rock_construct.png");

	public RockConstructRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
	}

	@Override
	public Identifier getTexture(ZombieEntity entity) {
		return SKIN;
	}
}
