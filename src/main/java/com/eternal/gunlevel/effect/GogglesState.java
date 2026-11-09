package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.util.ChipHints;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 战术目镜：分析点数、阈值加成、数据倾泻主动与追踪目标选择。服务端记账，客户端只读镜像。 */
public final class GogglesState {
	public static final String SYNC_CHANNEL_ID = "goggles_sync";
	private static final UUID SPEED_ID = UUID.nameUUIDFromBytes(
			"tacz_gun_level:goggles_speed".getBytes(StandardCharsets.UTF_8));
	private static final String SPEED_NAME = "tacz_gun_level_goggles_speed";

	private static final class Ledger {
		double points;
		boolean active;
		boolean speedOn;
		boolean announced;
		WeakReference<LivingEntity> lastTarget = new WeakReference<>(null);
		WeakReference<LivingEntity> priorityTarget = new WeakReference<>(null);
		int syncedPoints = -1;
		boolean syncedActive;
		boolean syncedSpeed;
	}

	private static final Map<UUID, Ledger> LEDGERS = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> CLIENT_POINTS = new ConcurrentHashMap<>();
	private static final Map<UUID, Boolean> CLIENT_ACTIVE = new ConcurrentHashMap<>();
	private static final Map<UUID, Boolean> CLIENT_SPEED = new ConcurrentHashMap<>();
	private static MinecraftServer server;

	private GogglesState() {
	}

	private static Ledger ledger(ServerPlayerEntity player) {
		return LEDGERS.computeIfAbsent(player.getUuid(), id -> new Ledger());
	}

	public static boolean carries(ItemStack gun) {
		return !gun.isEmpty() && GunChipData.get(gun).contains(Chip.GOGGLES);
	}

	public static void onHit(LivingEntity shooter, LivingEntity target, boolean headshot) {
		if (!(shooter instanceof ServerPlayerEntity player) || shooter.getWorld().isClient()) {
			return;
		}
		Ledger ledger = ledger(player);
		double before = ledger.points;
		ledger.points = Math.min(GunLevelMod.CONFIG.chipGogglesMaxPoints,
				ledger.points + (headshot ? 2.0 : 1.0));
		if (target != null && target != shooter && target.isAlive()) {
			ledger.lastTarget = new WeakReference<>(target);
		}
		if (before < GunLevelMod.CONFIG.chipGogglesActiveThreshold
				&& ledger.points >= GunLevelMod.CONFIG.chipGogglesActiveThreshold
				&& !ledger.active && !ledger.announced) {
			ledger.announced = true;
			ChipHints.show(player, Chip.GOGGLES, ChipHints.SKILL_READY);
		}
		if (ledger.points < GunLevelMod.CONFIG.chipGogglesActiveThreshold) {
			ledger.announced = false;
		}
		sync(player);
	}

	public static double headBonus(LivingEntity shooter) {
		if (shooter == null) {
			return 0.0;
		}
		if (isActive(shooter) || points(shooter) >= GunLevelMod.CONFIG.chipGogglesHeadThreshold) {
			return GunLevelMod.CONFIG.chipGogglesHeadDamage;
		}
		return 0.0;
	}

	public static boolean speedOn(LivingEntity shooter) {
		return shooter != null && (isActive(shooter)
				|| points(shooter) >= GunLevelMod.CONFIG.chipGogglesSpeedThreshold);
	}

	public static int points(LivingEntity shooter) {
		if (shooter == null) {
			return 0;
		}
		if (shooter.getWorld().isClient()) {
			return CLIENT_POINTS.getOrDefault(shooter.getUuid(), 0);
		}
		Ledger ledger = LEDGERS.get(shooter.getUuid());
		return ledger == null ? 0 : (int) Math.floor(ledger.points);
	}

	public static boolean isActive(LivingEntity shooter) {
		if (shooter == null) {
			return false;
		}
		if (shooter.getWorld().isClient()) {
			return CLIENT_ACTIVE.getOrDefault(shooter.getUuid(), false);
		}
		Ledger ledger = LEDGERS.get(shooter.getUuid());
		return ledger != null && ledger.active;
	}

	public static boolean isClientActive(UUID player) {
		return player != null && CLIENT_ACTIVE.getOrDefault(player, false);
	}

	public static int clientPoints(UUID player) {
		return player == null ? 0 : CLIENT_POINTS.getOrDefault(player, 0);
	}

	public static LivingEntity acquireTarget(ServerPlayerEntity player) {
		Ledger ledger = LEDGERS.get(player.getUuid());
		double range = GunLevelMod.CONFIG.chipGogglesTrackRange;
		double rangeSq = range * range;
		if (ledger != null) {
			LivingEntity priority = ledger.priorityTarget.get();
			if (priority != null && priority.isAlive() && !(priority instanceof PlayerEntity)
					&& priority.squaredDistanceTo(player) <= rangeSq
					&& hasLineOfSight(player, priority)) {
				return priority;
			}
		}
		if (!(player.getWorld() instanceof ServerWorld world)) {
			return null;
		}
		LivingEntity best = null;
		double bestDist = rangeSq;
		Box box = player.getBoundingBox().expand(range);
		for (Entity entity : world.getOtherEntities(player, box,
				e -> e instanceof LivingEntity && !(e instanceof PlayerEntity)
					&& !(e instanceof ArmorStandEntity) && e.isAlive())) {
			LivingEntity living = (LivingEntity) entity;
			double dist = living.squaredDistanceTo(player);
			if (dist < bestDist && hasLineOfSight(player, living)) {
				bestDist = dist;
				best = living;
			}
		}
		return best;
	}

	public static boolean hasLineOfSight(ServerPlayerEntity player, LivingEntity target) {
		return player.canSee(target);
	}

	/** 出膛时玩家必须大致瞄准目标（视线方向与目标方向夹角 < ~30°）才开启追踪。 */
	public static boolean isAimingAt(ServerPlayerEntity player, LivingEntity target) {
		Vec3d look = player.getRotationVec(1.0F);
		Vec3d toTarget = target.getPos().add(0.0, target.getHeight() * 0.5, 0.0)
				.subtract(player.getEyePos()).normalize();
		return look.dotProduct(toTarget) > 0.85;
	}

	public static double ammoSaveChance(ServerPlayerEntity player, ItemStack gun, int level, long now) {
		double base = GunLevelMod.CONFIG.chipGogglesAmmoSavePerLevel * level;
		double fireRate = BurstShotState.totalFireRateBonus(player, gun, level, now);
		double chance = base + fireRate * 100.0 * GunLevelMod.CONFIG.chipGogglesAmmoSavePerFireRate;
		return Math.min(GunLevelMod.CONFIG.chipGogglesAmmoSaveCap, chance);
	}

	public static boolean releaseIfActive(ServerPlayerEntity player) {
		Ledger ledger = player == null ? null : LEDGERS.get(player.getUuid());
		if (ledger != null && ledger.active) {
			release(player);
			return true;
		}
		return false;
	}

	public static void toggle(ServerPlayerEntity player) {
		ItemStack gun = player.getMainHandStack();
		if (!carries(gun)) {
			return;
		}
		Ledger ledger = ledger(player);
		if (ledger.active) {
			release(player);
			return;
		}
		if (ledger.points < GunLevelMod.CONFIG.chipGogglesActiveThreshold) {
			return;
		}
		ledger.active = true;
		ledger.announced = true;
		ledger.priorityTarget = ledger.lastTarget;
		applySpeed(player, speedOn(player));
		sync(player);
		ChipHints.show(player, Chip.GOGGLES);
	}

	public static void release(ServerPlayerEntity player) {
		Ledger ledger = player == null ? null : LEDGERS.get(player.getUuid());
		if (ledger == null || !ledger.active) {
			return;
		}
		ledger.active = false;
		applySpeed(player, speedOn(player));
		sync(player);
	}

	public static void tick(MinecraftServer minecraftServer) {
		server = minecraftServer;
		for (ServerPlayerEntity player : minecraftServer.getPlayerManager().getPlayerList()) {
			Ledger ledger = LEDGERS.get(player.getUuid());
			if (ledger == null) {
				continue;
			}
			if (ledger.active) {
				double drain = ledger.points >= GunLevelMod.CONFIG.chipGogglesDrainThreshold
						? GunLevelMod.CONFIG.chipGogglesDrainPerSecond
						: GunLevelMod.CONFIG.chipGogglesDrainLow;
				ledger.points -= drain / 20.0;
				if (ledger.points <= 0.0) {
					ledger.points = 0.0;
					release(player);
				}
			}
			ItemStack gun = player.getMainHandStack();
			if (!player.isAlive() || !carries(gun)) {
				if (ledger.active) {
					release(player);
				}
			}
			boolean speed = speedOn(player);
			if (speed != ledger.speedOn) {
				ledger.speedOn = speed;
				applySpeed(player, speed);
			}
			sync(player);
		}
		LEDGERS.keySet().removeIf(id -> minecraftServer.getPlayerManager().getPlayer(id) == null);
	}

	private static void sync(ServerPlayerEntity player) {
		Ledger ledger = LEDGERS.get(player.getUuid());
		if (ledger == null) {
			return;
		}
		int points = (int) Math.floor(ledger.points);
		boolean speed = speedOn(player);
		if (ledger.syncedPoints == points && ledger.syncedActive == ledger.active
				&& ledger.syncedSpeed == speed) {
			return;
		}
		ledger.syncedPoints = points;
		ledger.syncedActive = ledger.active;
		ledger.syncedSpeed = speed;
		if (!ServerPlayNetworking.canSend(player, GunLevelMod.id(SYNC_CHANNEL_ID))) {
			return;
		}
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(points);
		buf.writeBoolean(ledger.active);
		buf.writeBoolean(speed);
		ServerPlayNetworking.send(player, GunLevelMod.id(SYNC_CHANNEL_ID), buf);
	}

	private static void applySpeed(LivingEntity entity, boolean on) {
		EntityAttributeInstance instance = entity.getAttributes()
				.getCustomInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (instance == null) {
			return;
		}
		instance.removeModifier(SPEED_ID);
		if (on) {
			instance.addTemporaryModifier(new EntityAttributeModifier(SPEED_ID, SPEED_NAME,
					GunLevelMod.CONFIG.chipGogglesSpeed,
					EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	public static void applySpeedClient(PlayerEntity player, boolean on) {
		if (player != null) {
			applySpeed(player, on);
		}
	}

	public static void updateClient(UUID player, int points, boolean active, boolean speed) {
		if (player == null) {
			return;
		}
		CLIENT_POINTS.put(player, Math.max(0, points));
		if (active) {
			CLIENT_ACTIVE.put(player, true);
		} else {
			CLIENT_ACTIVE.remove(player);
		}
		if (speed) {
			CLIENT_SPEED.put(player, true);
		} else {
			CLIENT_SPEED.remove(player);
		}
	}

	public static void clearClient() {
		CLIENT_POINTS.clear();
		CLIENT_ACTIVE.clear();
		CLIENT_SPEED.clear();
	}

	public static void clear() {
		LEDGERS.clear();
	}
}