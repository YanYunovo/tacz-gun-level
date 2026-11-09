package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.item.GunCoreData;
import com.eternal.gunlevel.item.GunRoarData;
import com.eternal.gunlevel.util.ChipHints;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 烈焰咆哮的被动：拿着这把枪就慢 40%，切走武器后这个减速还要再拖 3 秒才消失。
 *
 * <p>拖尾是故意的 —— 它是这颗芯片的代价，能靠切枪白嫖掉就等于没有代价。
 * 所以这里按玩家记「最后一次拿着这把枪是哪一刻」，只要「正拿着」或「刚放下不到 3 秒」就挂着减速。
 *
 * <p>和风的护佑一样，移速修正必须**两端各挂一次**：1.20.1 玩家移动由客户端预测，
 * 只挂服务端等于没挂（客户端还按自己的属性算加速），而原版没有玩家属性的 S2C 同步包，
 * 所以自己发一个 {@link #SPEED_CHANNEL_ID}，两端用同一个修正 UUID。
 */
public final class FlameRoarState {
	/** S2C：告诉客户端把减速挂上/摘掉 */
	public static final String SPEED_CHANNEL_ID = "roar_speed";
	private static final UUID SPEED_MODIFIER_ID = UUID.nameUUIDFromBytes(
			"tacz_gun_level:roar_speed".getBytes(StandardCharsets.UTF_8));
	private static final String SPEED_MODIFIER_NAME = "tacz_gun_level_roar_speed";

	private static final class Slow {
		/** 最后一次拿着装了这颗芯片的主手枪是哪一刻 */
		long lastHeldAt;
		/** 减速现在挂着没有（只在真的翻转时才发包） */
		boolean on;
	}

	private static final Map<UUID, Slow> SLOWS = new ConcurrentHashMap<>();

	private FlameRoarState() {
	}

	/** 这把枪是不是装了烈焰咆哮（被动只看芯片，不看元素） */
	public static boolean carries(ItemStack gun) {
		return !gun.isEmpty() && GunChipData.get(gun).contains(Chip.FLAME_ROAR);
	}

	public static void tick(MinecraftServer server) {
		long linger = Math.max(1, Math.round(GunLevelMod.CONFIG.chipRoarLingeringSeconds * 20));
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			boolean holding = carries(player.getMainHandStack());
			Slow slow = SLOWS.get(player.getUuid());
			if (slow == null) {
				if (!holding) {
					continue;
				}
				slow = new Slow();
				SLOWS.put(player.getUuid(), slow);
			}
			long now = player.getWorld().getTime();
			if (holding) {
				slow.lastHeldAt = now;
			}
			boolean should = holding || now - slow.lastHeldAt <= linger;
			if (should == slow.on) {
				continue;
			}
			slow.on = should;
			applySpeed(player, should);
			syncSpeed(player, should);
		}
		SLOWS.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
	}

	/**
	 * 咆哮一击：把这一匣重铸成「只剩一发」的特殊弹匣 —— 匣里原有的子弹退回后备，
	 * 再从后备真实扣掉一发装进去，然后给这一发挂上 400% 基础伤害的截止时刻。
	 *
	 * <p>全程绕开 TACZ 的换弹状态机（它做不到「只装一发、立刻」）。状态机在 FINISHING 是按
	 * 「容量 − 当前」补弹的，而咆哮匣期间容量被我们顶成 1、当前也是 1，它算出来的需求量就是 0，
	 * 所以就算玩家正好在换弹中途按了技能，也不会被覆盖、更不会重复扣弹。
	 *
	 * <p>扣弹/退弹自己扫玩家背包，判兼容只用 TACZ 的 {@code IAmmo#isAmmoOfGun} 与
	 * {@code IAmmoBox#isAmmoBoxOfGun}（弹匣盒里的存量按盒内计数算），不按物品 id 硬猜。
	 */
	public static void roar(ServerPlayerEntity player) {
		ItemStack gun = player.getMainHandStack();
		if (!carries(gun) || GunCoreData.get(gun) != Element.FIRE || !GunRoarData.isReady(gun)) {
			return;
		}
		IGun iGun = IGun.getIGunOrNull(gun);
		Identifier ammoId = ammoId(gun);
		int load = GunLevelMod.CONFIG.chipRoarMagAmmo;
		if (iGun == null || ammoId == null) {
			// 认不出弹型就整个不放：宁可什么都不发生，也不能把匣里的子弹凭空吞掉
			return;
		}
		// 正在换弹时不动弹匣：状态机在 FEEDING→FINISHING 那一跳会按「容量 − 当前」补弹并写回，
		// 我们抢在它中间写会打架。这个状态是同步实体数据，服务端读到的最多晚一 tick。
		ReloadState.StateType state = IGunOperator.fromLivingEntity(player)
				.getSynReloadState().getStateType();
		if (state != ReloadState.StateType.NOT_RELOADING) {
			return;
		}
		int inMagazine = Math.max(0, iGun.getCurrentAmmoCount(gun));
		if (inMagazine < load && reserve(player, gun) + inMagazine < load) {
			// 匣里没弹、背包也没这种弹 ⇒ 这一发特殊弹无从装填
			return;
		}
		if (inMagazine > 0) {
			returnToReserve(player, ammoId, inMagazine);
		}
		takeFromReserve(player, gun, load);
		iGun.setCurrentAmmoCount(gun, load);
		GunRoarData.use(gun, player.getWorld().getTime(), Math.max(1,
				Math.round(GunLevelMod.CONFIG.chipRoarEmpowerSeconds * 20)));
		ChipHints.show(player, Chip.FLAME_ROAR);
		if (player.getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.FLAME, player.getX(),
					player.getBodyY(0.45), player.getZ(), 28, 0.65, 0.3, 0.65, 0.04);
			world.spawnParticles(ParticleTypes.LAVA, player.getX(),
					player.getBodyY(0.3), player.getZ(), 6, 0.45, 0.15, 0.45, 0.02);
			world.spawnParticles(ParticleTypes.SMOKE, player.getX(),
					player.getBodyY(0.25), player.getZ(), 10, 0.5, 0.2, 0.5, 0.02);
		}
	}

	/** 背包里这种弹还有多少发：普通弹药按堆叠数，弹匣盒按盒内存量 */
	public static int reserve(PlayerEntity player, ItemStack gun) {
		long total = 0;
		for (ItemStack stack : player.getInventory().main) {
			total += countIn(stack, gun);
			if (total >= Integer.MAX_VALUE) {
				return Integer.MAX_VALUE;
			}
		}
		return (int) Math.max(0L, total);
	}

	private static int countIn(ItemStack stack, ItemStack gun) {
		if (stack.isEmpty()) {
			return 0;
		}
		IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
		if (ammo != null && ammo.isAmmoOfGun(gun, stack)) {
			return stack.getCount();
		}
		if (stack.getItem() instanceof IAmmoBox box && box.isAmmoBoxOfGun(gun, stack)) {
			return box.getAmmoCount(stack);
		}
		return 0;
	}

	private static void returnToReserve(ServerPlayerEntity player, Identifier ammoId, int rounds) {
		// 造弹只能走 AmmoItemBuilder：TACZ 全模组共用一个弹药物品，弹型写在 NBT 的 AmmoId 上，
		// 所以 new ItemStack(某个物品) 造不出子弹；堆叠上限也得先带上弹型才读得到（按弹种 json 的 stack_size）
		int max = Math.max(1, AmmoItemBuilder.create().setId(ammoId).setCount(1).build().getMaxCount());
		int left = rounds;
		while (left > 0) {
			int size = Math.min(left, max);
			left -= size;
			ItemStack stack = AmmoItemBuilder.create().setId(ammoId).setCount(size).build();
			// insertStack 塞不下的部分留在 stack 里并返回 false，剩下的掉在脚下，绝不凭空消失
			if (!player.getInventory().insertStack(stack) && !stack.isEmpty()) {
				player.dropItem(stack, false);
			}
		}
	}

	public static void takeFromReserve(PlayerEntity player, ItemStack gun, int amount) {
		int left = amount;
		List<ItemStack> main = player.getInventory().main;
		for (int i = 0; i < main.size() && left > 0; i++) {
			ItemStack stack = main.get(i);
			if (stack.isEmpty()) {
				continue;
			}
			IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
			if (ammo != null && ammo.isAmmoOfGun(gun, stack)) {
				int take = Math.min(left, stack.getCount());
				stack.decrement(take);
				left -= take;
				if (stack.isEmpty()) {
					main.set(i, ItemStack.EMPTY);
				}
				continue;
			}
			if (stack.getItem() instanceof IAmmoBox box && box.isAmmoBoxOfGun(gun, stack)) {
				int have = box.getAmmoCount(stack);
				int take = Math.min(left, have);
				box.setAmmoCount(stack, have - take);
				left -= take;
			}
		}
	}

	/** 定点射击启用时把超出 1 发的旧弹匣退回后备，避免吞掉玩家原有弹药。 */
	public static void refundToReserve(PlayerEntity player, ItemStack gun, int rounds) {
		if (rounds <= 0) {
			return;
		}
		Identifier ammoId = ammoId(gun);
		if (ammoId != null && player instanceof ServerPlayerEntity serverPlayer) {
			returnToReserve(serverPlayer, ammoId, rounds);
		}
	}

	/**
	 * 这把枪用的弹型 id。注意它是**逻辑弹型**而不是物品注册 id —— TACZ 所有弹药共用一个弹药物品，
	 * 弹型写在 NBT 的 AmmoId 上，所以拿这个 id 去查物品注册表只会拿到空气。
	 */
	private static Identifier ammoId(ItemStack gun) {
		IGun iGun = IGun.getIGunOrNull(gun);
		if (iGun == null) {
			return null;
		}
		return TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
				.map(index -> index.getGunData().getAmmoId())
				.orElse(null);
	}

	public static void clear() {
		SLOWS.clear();
	}

	private static void applySpeed(LivingEntity entity, boolean on) {
		EntityAttributeInstance instance = entity.getAttributes()
				.getCustomInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (instance == null) {
			return;
		}
		instance.removeModifier(SPEED_MODIFIER_ID);
		if (on) {
			// MULTIPLY_TOTAL 配负值就是按比例扣：-0.40 ⇒ 只剩 60%
			instance.addTemporaryModifier(new EntityAttributeModifier(SPEED_MODIFIER_ID,
					SPEED_MODIFIER_NAME, -GunLevelMod.CONFIG.chipRoarSpeedPenalty,
					EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	/** 客户端那一份：S2C 收到后给本地玩家挂/摘同一个修正 */
	public static void applySpeedClient(LivingEntity clientPlayer, boolean on) {
		if (clientPlayer != null) {
			applySpeed(clientPlayer, on);
		}
	}

	private static void syncSpeed(ServerPlayerEntity player, boolean on) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(on);
		ServerPlayNetworking.send(player, GunLevelMod.id(SPEED_CHANNEL_ID), buf);
	}
}
