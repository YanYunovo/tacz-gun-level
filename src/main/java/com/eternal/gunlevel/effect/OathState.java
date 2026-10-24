package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.item.GunChipData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

/**
 * 不破誓约的嘲讽：每 10 tick 一拍，把主手持枪装了这颗芯片的玩家 {@code chipPurpleOathTauntRadius}
 * 格内、当前正把**某个玩家**当目标的敌对生物的目标抢到装备者身上 —— 只抢已有敌意的
 * （在打别人 = 抢过来；本来没在打人的不主动开怪，免得路过就 train 一车）。
 * 写法与凝晶召唤的嘲讽同一套：setAttacker 借优先级 1 的 RevengeGoal 按住仇恨
 * （它读 attacker 与受击时间），setTarget 给没有寻仇 goal 的怪兜底，详见那边的踩坑记录。
 */
public final class OathState {
	private OathState() {
	}

	public static void tick(MinecraftServer server) {
		if (server.getOverworld().getTime() % 10 != 0) {
			return;
		}
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			if (!GunChipData.holdsChip(player.getMainHandStack(), Chip.STEADFAST_OATH)) {
				continue;
			}
			if (!(player.getWorld() instanceof ServerWorld world)) {
				continue;
			}
			double radius = GunLevelMod.CONFIG.chipPurpleOathTauntRadius;
			Box box = player.getBoundingBox().expand(radius);
			for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, box,
					mob -> mob instanceof Monster && mob.getTarget() instanceof PlayerEntity)) {
				mob.setAttacker(player);
				mob.setTarget(player);
			}
		}
	}
}
