package com.eternal.gunlevel.menu;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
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

/**
 * 金芯片自选包的选择界面。
 *
 * <p>为什么不是工作台配方：9 个破碎金芯片的输入完全相同，挂 9 条同输入的配方在合成台上没法让玩家挑，
 * 拿到的永远是同一条。所以 9 破碎 → 1 自选包，选哪颗交给这个界面，点一下由服务端结算。
 *
 * <p>界面里带上玩家自己的背包槽不是为了让玩家整理背包，而是背包数量的同步走的就是当前容器的
 * {@code sendContentUpdates}：不带槽位的话，扣掉一个自选包、多出一颗芯片这些变化客户端根本看不到。
 */
public class ChipSelectMenu extends ScreenHandler implements NamedScreenHandlerFactory {
	/** C2S：玩家点了第几颗芯片（{@link Chip#ordinal()}） */
	public static final Identifier CHANNEL_ID = GunLevelMod.id("chip_select");
	/**
	 * 选择区排版：一格 20px、间隔 2px，最多两行（原版容器底图给自定义区留的高度只放得下两行，
	 * 所以列数按芯片数算出来，最多 7 列 = 14 颗，以后加金芯片也还在两行里）。
	 */
	public static final int CELL = 22;
	public static final int GRID_Y = 20;
	public static final int PANEL_WIDTH = 176;

	public static int columns() {
		int n = Chip.values().length;
		return Math.max(1, Math.min(7, (n + 1) / 2));
	}

	public static int gridX() {
		return (PANEL_WIDTH - columns() * CELL + 2) / 2;
	}

	public static int cellX(int index) {
		return gridX() + (index % columns()) * CELL;
	}

	public static int cellY(int index) {
		return GRID_Y + (index / columns()) * CELL;
	}

	public static ScreenHandlerType<ChipSelectMenu> TYPE;

	public ChipSelectMenu(int syncId, PlayerInventory playerInventory) {
		super(TYPE, syncId);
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

	public static void register() {
		TYPE = ScreenHandlerRegistry.registerSimple(GunLevelMod.id("chip_select"), ChipSelectMenu::new);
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
				|| !(player.currentScreenHandler instanceof ChipSelectMenu)) {
			return;
		}
		PlayerInventory inventory = player.getInventory();
		int slot = inventory.getSlotWithStack(new ItemStack(GunLevelMod.GOLD_CHIP_PACK));
		if (slot < 0) {
			return;
		}
		inventory.main.get(slot).decrement(1);
		ItemStack chip = new ItemStack(GunLevelMod.CHIPS[ordinal]);
		if (!inventory.insertStack(chip)) {
			player.dropItem(chip, false);
		}
		// 挑完就关：自选包一次只换一颗，留着界面只会让人以为还能再点
		player.closeHandledScreen();
	}

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
		return new ChipSelectMenu(syncId, playerInventory);
	}

	@Override
	public Text getDisplayName() {
		return Text.translatable("container.tacz_gun_level.chip_select");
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
