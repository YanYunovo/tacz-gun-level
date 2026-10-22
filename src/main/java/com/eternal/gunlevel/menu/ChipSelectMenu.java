package com.eternal.gunlevel.menu;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.ChipTier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 芯片自选包的界面，一个品级一个菜单类型。
 *
 * <p>为什么不是工作台配方：9 个破碎芯片的输入完全相同，挂 9 条同输入的配方在合成台上没法让玩家挑，
 * 拿到的永远是同一条。所以 9 破碎 → 1 自选包，选哪颗交给这个界面，点一下由服务端结算。
 *
 * <p>为什么按品级各注册一个类型：客户端只拿得到 {@code ScreenHandlerType}，把品级编在类型上，
 * 界面开起来就知道该摆金芯片还是蓝芯片，不用为了传一个枚举去碰扩展数据包那套东西。
 *
 * <p>界面里带上玩家自己的背包槽不是为了让玩家整理背包，而是背包数量的同步走的就是当前容器的
 * {@code sendContentUpdates}：不带槽位的话，扣掉一个自选包、多出一颗芯片这些变化客户端根本看不到。
 */
public class ChipSelectMenu extends ScreenHandler implements NamedScreenHandlerFactory {
	/** C2S：玩家点了哪颗芯片（全局 {@link Chip#ordinal()}，服务端再按品级校验） */
	public static final Identifier CHANNEL_ID = GunLevelMod.id("chip_select");
	/**
	 * 选择区排版：一格 20px、间隔 2px，最多两行（原版容器底图给自定义区留的高度只放得下两行，
	 * 所以列数按本品级的芯片数算出来，最多 7 列 = 14 颗，以后加芯片也还在两行里）。
	 */
	public static final int CELL = 22;
	public static final int GRID_Y = 20;
	public static final int PANEL_WIDTH = 176;

	private static final Map<ChipTier, ScreenHandlerType<ChipSelectMenu>> TYPES =
			new EnumMap<>(ChipTier.class);

	private final ChipTier tier;

	public static ScreenHandlerType<ChipSelectMenu> typeOf(ChipTier tier) {
		return TYPES.get(tier);
	}

	public ChipSelectMenu(int syncId, PlayerInventory playerInventory, ChipTier tier) {
		super(TYPES.get(tier), syncId);
		this.tier = tier;
		int row;
		for (row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 85 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(playerInventory, col, 8 + col * 18, 143));
		}
	}

	/** 每个品级注册一个类型，id 带品级名（chip_select_gold / chip_select_blue） */
	public static void register() {
		for (ChipTier tier : ChipTier.values()) {
			TYPES.put(tier, ScreenHandlerRegistry.registerSimple(
					GunLevelMod.id("chip_select_" + tier.id()),
					(syncId, inventory) -> new ChipSelectMenu(syncId, inventory, tier)));
		}
	}

	public List<Chip> choices() {
		return tier.chips();
	}

	public int columns() {
		return Math.max(1, Math.min(7, (choices().size() + 1) / 2));
	}

	public int cellX(int index) {
		return (PANEL_WIDTH - columns() * CELL + 2) / 2 + (index % columns()) * CELL;
	}

	public int cellY(int index) {
		return GRID_Y + (index / columns()) * CELL;
	}

	/** 服务端收包：只认「当前确实开着这个界面」的玩家，一次消耗一个自选包 */
	public static void registerNetwork() {
		ServerPlayNetworking.registerGlobalReceiver(CHANNEL_ID,
				(server, player, handler, buf, sender) -> {
					int ordinal = buf.readVarInt();
					server.execute(() -> choose(player, ordinal));
				});
	}

	private static void choose(net.minecraft.server.network.ServerPlayerEntity player, int ordinal) {
		Chip[] chips = Chip.values();
		if (ordinal < 0 || ordinal >= chips.length
				|| !(player.currentScreenHandler instanceof ChipSelectMenu menu)) {
			return;
		}
		Chip chip = chips[ordinal];
		// 序号是客户端发的，必须确认它就在这个包对应的品级里，否则蓝自选包能点出金芯片
		if (chip.tier() != menu.tier) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		int slot = inventory.getSlotWithStack(new ItemStack(GunLevelMod.CHIP_PACK[menu.tier.ordinal()]));
		if (slot < 0) {
			return;
		}
		inventory.main.get(slot).decrement(1);
		ItemStack given = new ItemStack(GunLevelMod.CHIPS[chip.ordinal()]);
		if (!inventory.insertStack(given)) {
			player.dropItem(given, false);
		}
		// 挑完就关：自选包一次只换一颗，留着界面只会让人以为还能再点
		player.closeHandledScreen();
	}

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
		return new ChipSelectMenu(syncId, playerInventory, tier);
	}

	@Override
	public Text getDisplayName() {
		return Text.translatable("container.tacz_gun_level.chip_select_" + tier.id());
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return true;
	}

	/** 没有可移动的槽位：shift 点芯片什么都不做 */
	@Override
	public ItemStack quickMove(PlayerEntity player, int slot) {
		return ItemStack.EMPTY;
	}

	/** 客户端点选后发给服务端 */
	public static void sendChoice(int ordinal) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(ordinal);
		ClientPlayNetworking.send(CHANNEL_ID, buf);
	}
}
