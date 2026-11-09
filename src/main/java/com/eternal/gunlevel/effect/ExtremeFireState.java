package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.item.GunCoreData;
import com.eternal.gunlevel.item.GunExtremeData;
import com.eternal.gunlevel.util.ChipHints;
import com.tacz.guns.api.item.IGun;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 极限火力：主动定点射击状态、连击层数和子弹回合记账。 */
public final class ExtremeFireState {
	public static final String SYNC_CHANNEL_ID = "extreme_fire";
	private static final UUID SPEED_MODIFIER_ID = UUID.nameUUIDFromBytes(
			"tacz_gun_level:extreme_fire_speed".getBytes(StandardCharsets.UTF_8));
	private static final String SPEED_MODIFIER_NAME = "tacz_gun_level_extreme_fire";
	private static final int MAX_TRACKED_ROUNDS = 1024;

	private static final class Mode {
		boolean active;
		int stacks;
		int level;
		ItemStack gun;
	}

	private static final class Round {
		final UUID shooter;
		final int level;
		final java.lang.ref.WeakReference<Entity> bullet;
		boolean active;
		boolean hit;
		boolean explosionHit;

		Round(Entity bullet, UUID shooter, int level) {
			this.bullet = new java.lang.ref.WeakReference<>(bullet);
			this.shooter = shooter;
			this.level = level;
			this.active = true;
		}
	}

	private static final Map<UUID, Mode> MODES = new ConcurrentHashMap<>();
	private static final Map<UUID, Round> ROUNDS = Collections.synchronizedMap(
			new LinkedHashMap<UUID, Round>(16, 0.75F, true) {
				@Override
				protected boolean removeEldestEntry(Map.Entry<UUID, Round> eldest) {
					return size() > MAX_TRACKED_ROUNDS;
				}
			});
	/** 客户端镜像；专用客户端与集成客户端都只读这份。 */
	private static final Map<UUID, Boolean> CLIENT_ACTIVE = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> CLIENT_STACKS = new ConcurrentHashMap<>();
	private static MinecraftServer server;

	private ExtremeFireState() {
	}

	public static boolean carries(ItemStack gun) {
		return GunChipData.holdsChip(gun, Chip.EXTREME_FIRE);
	}

	public static boolean canActivate(ItemStack gun) {
		return carries(gun) && GunCoreData.get(gun) == Element.FIRE;
	}

	public static boolean releaseIfActive(ServerPlayerEntity player) {
		Mode mode = player == null ? null : MODES.get(player.getUuid());
		if (mode != null && mode.active) {
			release(player);
			return true;
		}
		return false;
	}

	public static void toggle(ServerPlayerEntity player) {
		ItemStack gun = player.getMainHandStack();
		if (!canActivate(gun)) {
			return;
		}
		Mode mode = MODES.computeIfAbsent(player.getUuid(), id -> new Mode());
		if (mode.active) {
			release(player);
			return;
		}
		mode.active = true;
		mode.stacks = 0;
		mode.level = Math.max(1, LevelScaling.levelOfStack(gun));
		mode.gun = gun;
		// 定点弹匣必须立刻只剩 1 发；否则启用前保留的整匣会继续按普通枪打法打空。
		IGun iGun = IGun.getIGunOrNull(gun);
		if (iGun != null) {
			int current = iGun.getCurrentAmmoCount(gun);
			if (current > 1) {
				FlameRoarState.refundToReserve(player, gun, current - 1);
				iGun.setCurrentAmmoCount(gun, 1);
			}
		}
		GunExtremeData.set(gun, true);
		player.getInventory().markDirty();
		refillOneFromReserve(player, gun);
		applySpeed(player, true);
		sync(player);
		ChipHints.show(player, Chip.EXTREME_FIRE);
		if (player.getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.FLAME, player.getX(),
					player.getBodyY(0.4), player.getZ(), 26, 0.55, 0.25, 0.55, 0.03);
			world.spawnParticles(ParticleTypes.SMOKE, player.getX(),
					player.getBodyY(0.2), player.getZ(), 10, 0.45, 0.15, 0.45, 0.02);
		}
	}

	public static void release(ServerPlayerEntity player) {
		Mode mode = player == null ? null : MODES.get(player.getUuid());
		if (mode == null || !mode.active) {
			return;
		}
		mode.active = false;
		mode.stacks = 0;
		if (mode.gun != null) {
			GunExtremeData.set(mode.gun, false);
		}
		mode.gun = null;
		player.getInventory().markDirty();
		UUID playerId = player.getUuid();
		synchronized (ROUNDS) {
			for (Round round : ROUNDS.values()) {
				if (playerId.equals(round.shooter)) {
					round.active = false;
				}
			}
		}
		applySpeed(player, false);
		sync(player);
	}

	public static boolean isActive(LivingEntity entity) {
		if (entity == null) {
			return false;
		}
		if (entity.getWorld().isClient()) {
			return GunExtremeData.isOn(entity.getMainHandStack());
		}
		if (entity instanceof ServerPlayerEntity player) {
			Mode mode = MODES.get(player.getUuid());
			return mode != null && mode.active && canActivate(player.getMainHandStack());
		}
		return GunExtremeData.isOn(entity.getMainHandStack());
	}

	public static int stacks(LivingEntity entity) {
		if (entity == null) {
			return 0;
		}
		if (entity.getWorld().isClient()) {
			return CLIENT_STACKS.getOrDefault(entity.getUuid(), 0);
		}
		Mode mode = MODES.get(entity.getUuid());
		return mode == null || !mode.active ? 0 : mode.stacks;
	}

	public static double totalFireRateBonus(LivingEntity entity) {
		if (!isActive(entity)) {
			return 0.0;
		}
		int level = LevelScaling.levelOfStack(entity.getMainHandStack());
		double levelRate = GunLevelMod.CONFIG.chipExtremeFireRate;
		double stacksRate = GunLevelMod.CONFIG.chipExtremeFireRatePerStackPerLevel * level * stacks(entity);
		return levelRate + Math.min(GunLevelMod.CONFIG.chipExtremeFireRateCap, stacksRate);
	}

	public static double intervalScale(LivingEntity entity) {
		double bonus = totalFireRateBonus(entity);
		return bonus <= 0 ? 1.0 : 1.0 / (1.0 + bonus);
	}

	public static double explosionRadiusScale(ServerPlayerEntity player) {
		Mode mode = player == null ? null : MODES.get(player.getUuid());
		if (mode == null || !mode.active) {
			return 1.0;
		}
		double bonus = GunLevelMod.CONFIG.chipExtremeExplosionRadiusPerStackPerLevel
				* mode.level * mode.stacks;
		return 1.0 + Math.min(GunLevelMod.CONFIG.chipExtremeExplosionRadiusCap, bonus);
	}

	public static void onBulletSpawn(Entity bullet, ServerPlayerEntity player, int level) {
		if (bullet == null || player == null || player.getWorld().isClient()) {
			return;
		}
		Mode mode = MODES.get(player.getUuid());
		if (mode != null && mode.active) {
			ROUNDS.put(bullet.getUuid(), new Round(bullet, player.getUuid(), Math.max(1, level)));
		}
	}

	/**
	 * TACZ 已先扣掉定点弹匣里唯一的一发；从备弹补回 1 发。霰弹等同一次开火生成多颗子弹时，
	 * 第一颗补满后剩余子弹看到弹匣已经恢复，不再重复扣备弹。
	 */
	public static void refillOneFromReserve(ServerPlayerEntity player, ItemStack gun) {
		if (player == null || gun == null || gun.isEmpty()) {
			return;
		}
		IGun iGun = IGun.getIGunOrNull(gun);
		if (iGun == null || iGun.getCurrentAmmoCount(gun) >= 1) {
			return;
		}
		if (FlameRoarState.reserve(player, gun) <= 0) {
			return;
		}
		FlameRoarState.takeFromReserve(player, gun, 1);
		iGun.setCurrentAmmoCount(gun, 1);
	}

	public static boolean countDirectHit(Entity bullet, ServerPlayerEntity shooter) {
		if (bullet == null || shooter == null) {
			return false;
		}
		Round round = ROUNDS.get(bullet.getUuid());
		if (round == null || !round.active) {
			return false;
		}
		round.hit = true;
		increment(round.shooter);
		return true;
	}

	public static void countExplosionHit(Entity bullet) {
		if (bullet == null) {
			return;
		}
		Round round = ROUNDS.get(bullet.getUuid());
		if (round == null || !round.active || round.explosionHit) {
			return;
		}
		round.explosionHit = true;
		round.hit = true;
		increment(round.shooter);
	}

	public static void onBulletMiss(Entity bullet) {
		if (bullet == null) {
			return;
		}
		Round round = ROUNDS.remove(bullet.getUuid());
		if (round != null && round.active && !round.hit) {
			resetStacks(round.shooter);
		}
	}

	public static void tick(MinecraftServer minecraftServer) {
		server = minecraftServer;
		synchronized (ROUNDS) {
			java.util.Iterator<Map.Entry<UUID, Round>> it = ROUNDS.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<UUID, Round> entry = it.next();
				Round round = entry.getValue();
				Entity bullet = round.bullet.get();
				if (bullet == null || bullet.isRemoved()) {
					if (round.active && !round.hit) {
						resetStacks(round.shooter);
					}
					it.remove();
				}
			}
		}
		if (MODES.isEmpty() && ROUNDS.isEmpty()) {
			return;
		}
		for (ServerPlayerEntity player : minecraftServer.getPlayerManager().getPlayerList()) {
			Mode mode = MODES.get(player.getUuid());
			if (mode == null || !mode.active) {
				continue;
			}
			ItemStack gun = player.getMainHandStack();
			if (!player.isAlive() || mode.gun != gun || !canActivate(gun)) {
				release(player);
				GunExtremeData.set(gun, false);
				player.getInventory().markDirty();
			}
		}
		// 离线玩家直接丢账；属性修正会随实体一起消失。
		MODES.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
	}

	public static void clearClient() {
		CLIENT_ACTIVE.clear();
		CLIENT_STACKS.clear();
	}

	public static void updateClient(UUID player, boolean active, int stacks) {
		if (active) {
			CLIENT_ACTIVE.put(player, true);
			CLIENT_STACKS.put(player, stacks);
		} else {
			CLIENT_ACTIVE.remove(player);
			CLIENT_STACKS.remove(player);
		}
	}

	private static void increment(UUID playerId) {
		Mode mode = MODES.get(playerId);
		if (mode != null && mode.active) {
			mode.stacks++;
			ServerPlayerEntity player = server == null ? null : server.getPlayerManager().getPlayer(playerId);
			if (player != null) {
				sync(player);
			}
		}
	}

	private static void resetStacks(UUID playerId) {
		Mode mode = MODES.get(playerId);
		if (mode != null && mode.active) {
			mode.stacks = 0;
			ServerPlayerEntity player = server == null ? null : server.getPlayerManager().getPlayer(playerId);
			if (player != null) {
				sync(player);
			}
		}
	}

	private static void sync(ServerPlayerEntity player) {
		Mode mode = MODES.get(player.getUuid());
		boolean active = mode != null && mode.active;
		int stacks = active ? mode.stacks : 0;
		if (!ServerPlayNetworking.canSend(player, GunLevelMod.id(SYNC_CHANNEL_ID))) {
			return;
		}
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(active);
		buf.writeVarInt(stacks);
		ServerPlayNetworking.send(player, GunLevelMod.id(SYNC_CHANNEL_ID), buf);
	}

	private static void applySpeed(LivingEntity entity, boolean on) {
		EntityAttributeInstance instance = entity.getAttributes()
				.getCustomInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (instance == null) {
			return;
		}
		instance.removeModifier(SPEED_MODIFIER_ID);
		if (on) {
			instance.addTemporaryModifier(new EntityAttributeModifier(SPEED_MODIFIER_ID,
					SPEED_MODIFIER_NAME, -1.0, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	/** 客户端收到开关后挂/摘同一份移速修正。 */
	public static void applySpeedClient(PlayerEntity player, boolean on) {
		if (player != null) {
			applySpeed(player, on);
		}
	}

	public static void clear() {
		MODES.clear();
		ROUNDS.clear();
	}
}
