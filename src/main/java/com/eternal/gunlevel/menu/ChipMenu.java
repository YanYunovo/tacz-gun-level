package com.eternal.gunlevel.menu;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.util.TaczCompat;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

/**
 * 芯片装配台的两段操作：
 * 枪械 + 战术芯片 → 装上芯片的枪（消耗芯片）；枪械 → 少一颗芯片的枪，卸下的芯片落在中间的卸出槽。
 */
public class ChipMenu extends ScreenHandler {
	public static final int SLOT_GUN = 0;
	public static final int SLOT_CHIP = 1;
	public static final int SLOT_RESULT = 2;
	public static final int SLOT_UNLOAD_GUN = 3;
	public static final int SLOT_TAKEN = 4;
	public static final int SLOT_UNLOADED = 5;
	private static final int CUSTOM_SLOTS = 6;
	/** 两组三槽：枪械/芯片/成品 —— 枪械/卸出/成品 */
	public static final int[] SLOT_X = {26, 48, 70, 104, 126, 148};
	public static final int SLOT_Y = 38;
	public static final int GROUP_INSTALL_CENTER = 57;
	public static final int GROUP_UNLOAD_CENTER = 135;

	private static final int INVENTORY_Y = 85;
	private static final int HOTBAR_Y = 143;

	public static ScreenHandlerType<ChipMenu> TYPE;

	public final SimpleInventory container = new SimpleInventory(CUSTOM_SLOTS);
	private final PlayerInventory playerInventory;
	private boolean syncing;

	public ChipMenu(int syncId, PlayerInventory playerInventory) {
		super(TYPE, syncId);
		this.playerInventory = playerInventory;
		addSlot(new FilterSlot(container, SLOT_GUN, SLOT_X[0], SLOT_Y, TaczCompat::isGun));
		addSlot(new FilterSlot(container, SLOT_CHIP, SLOT_X[1], SLOT_Y, GunChipData::isChip));
		addSlot(new OutputSlot(container, SLOT_RESULT, SLOT_X[2], SLOT_Y, this::performInstall));
		addSlot(new FilterSlot(container, SLOT_UNLOAD_GUN, SLOT_X[3], SLOT_Y, TaczCompat::isGun));
		addSlot(new FilterSlot(container, SLOT_TAKEN, SLOT_X[4], SLOT_Y, stack -> false));
		addSlot(new OutputSlot(container, SLOT_UNLOADED, SLOT_X[5], SLOT_Y, this::performUnload));
		addPlayerInventory(playerInventory);
		container.addListener(inventory -> updateResult());
	}

	public static void register() {
		TYPE = ScreenHandlerRegistry.registerSimple(GunLevelMod.id("chip_assembly_table"), ChipMenu::new);
	}

	private void addPlayerInventory(PlayerInventory playerInventory) {
		// 背包坐标照抄原版三行箱子：下半段底图从 y+71 起，槽框顶线落在 84，格子本身在 85
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(playerInventory, col, 8 + col * 18, HOTBAR_Y));
		}
	}

	public void updateResult() {
		if (syncing) {
			return; // setStack 会再触发监听器，避免递归
		}
		syncing = true;
		try {
			ItemStack result = ItemStack.EMPTY;
			ItemStack gun = container.getStack(SLOT_GUN);
			Chip chip = GunChipData.chipOfStack(container.getStack(SLOT_CHIP));
			if (!gun.isEmpty() && chip != null && GunChipData.canInstall(gun, chip)) {
				result = gun.copy();
				GunChipData.add(result, chip);
				GunLevelData.applyLore(result, GunLevelData.getLevel(result));
			}
			if (!ItemStack.canCombine(result, container.getStack(SLOT_RESULT))) {
				container.setStack(SLOT_RESULT, result);
			}

			ItemStack unloaded = ItemStack.EMPTY;
			ItemStack unloadGun = container.getStack(SLOT_UNLOAD_GUN);
			if (!unloadGun.isEmpty() && !GunChipData.get(unloadGun).isEmpty()) {
				unloaded = unloadGun.copy();
				GunChipData.removeLast(unloaded);
				GunLevelData.applyLore(unloaded, GunLevelData.getLevel(unloaded));
			}
			if (!ItemStack.canCombine(unloaded, container.getStack(SLOT_UNLOADED))) {
				container.setStack(SLOT_UNLOADED, unloaded);
			}
			sendContentUpdates();
		} finally {
			syncing = false;
		}
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotId) {
		if (slotId == SLOT_RESULT || slotId == SLOT_UNLOADED) {
			return shiftTakeOutput(slotId);
		}
		Slot slot = slots.get(slotId);
		if (!slot.hasStack()) {
			return ItemStack.EMPTY;
		}
		ItemStack original = slot.getStack().copy();
		ItemStack moving = slot.getStack();

		if (slotId < CUSTOM_SLOTS) {
			if (!insertItem(moving, CUSTOM_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			int target = transferTarget(moving);
			if (target < 0 || !insertItem(moving, target, target + 1, false)) {
				return ItemStack.EMPTY;
			}
		}

		if (moving.isEmpty()) {
			slot.setStack(ItemStack.EMPTY);
		} else {
			slot.markDirty();
		}
		updateResult();
		return original;
	}

	/**
	 * shift 点成品。原版 {@code clickSlot} 的 QUICK_MOVE 分支会一直重复调 quickMove，
	 * 只要槽里还是同一件物品就继续，所以这里必须真的结算（吃掉芯片/原枪），否则就是无限白拿。
	 */
	private ItemStack shiftTakeOutput(int slotId) {
		ItemStack result = container.getStack(slotId);
		if (result.isEmpty() || !canSettle(slotId)) {
			return ItemStack.EMPTY;
		}
		if (!insertItem(result.copy(), CUSTOM_SLOTS, slots.size(), false)) {
			return ItemStack.EMPTY;
		}
		ItemStack moved = result.copy();
		if (slotId == SLOT_RESULT) {
			performInstall();
		} else {
			performUnload();
		}
		return moved;
	}

	/** 和 updateResult 的判定一致：确认这次 shift 真会吃掉输入，才不会变成无限白拿 */
	private boolean canSettle(int slotId) {
		if (slotId == SLOT_RESULT) {
			ItemStack gun = container.getStack(SLOT_GUN);
			Chip chip = GunChipData.chipOfStack(container.getStack(SLOT_CHIP));
			return !gun.isEmpty() && chip != null && GunChipData.canInstall(gun, chip);
		}
		ItemStack gun = container.getStack(SLOT_UNLOAD_GUN);
		return !gun.isEmpty() && !GunChipData.get(gun).isEmpty();
	}

	/** 从背包 shift 点击时该物品应落到哪个自定义槽：枪优先给安装组，安装组占了就给拆卸组 */
	private int transferTarget(ItemStack stack) {
		if (TaczCompat.isGun(stack)) {
			return container.getStack(SLOT_GUN).isEmpty() ? SLOT_GUN : SLOT_UNLOAD_GUN;
		}
		return GunChipData.isChip(stack) ? SLOT_CHIP : -1;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return true;
	}

	@Override
	public void onClosed(PlayerEntity player) {
		super.onClosed(player);
		// 两格成品是幽灵物品，丢回玩家背包前先清掉；卸出槽里是真芯片，跟着容器一起退还
		container.setStack(SLOT_RESULT, ItemStack.EMPTY);
		container.setStack(SLOT_UNLOADED, ItemStack.EMPTY);
		dropInventory(player, container);
	}

	/** 安装：消耗 1 颗芯片，原枪被改造后的成品替换 */
	private void performInstall() {
		ItemStack chip = container.getStack(SLOT_CHIP);
		chip.decrement(1);
		container.setStack(SLOT_CHIP, chip.isEmpty() ? ItemStack.EMPTY : chip);
		container.setStack(SLOT_GUN, ItemStack.EMPTY);
		container.setStack(SLOT_RESULT, ItemStack.EMPTY);
		container.markDirty();
		updateResult();
	}

	/** 拆卸：原枪被少一颗芯片的成品替换，卸下的芯片进卸出槽 */
	private void performUnload() {
		// 上一次拆出的芯片还在卸出槽：先安全送回背包/脚下，不能被下一次拆卸覆盖。
		flushTaken();
		Chip removed = GunChipData.removeLast(container.getStack(SLOT_UNLOAD_GUN));
		container.setStack(SLOT_UNLOAD_GUN, ItemStack.EMPTY);
		container.setStack(SLOT_UNLOADED, ItemStack.EMPTY);
		if (removed != null) {
			storeTaken(GunChipData.newChip(removed));
		}
		container.markDirty();
		updateResult();
	}

	private void flushTaken() {
		ItemStack taken = container.getStack(SLOT_TAKEN);
		if (taken.isEmpty()) {
			return;
		}
		ItemStack moving = taken.copy();
		container.setStack(SLOT_TAKEN, ItemStack.EMPTY);
		PlayerEntity player = playerInventory.player;
		if (!player.getInventory().insertStack(moving)) {
			player.dropItem(moving, false);
		}
	}

	/** 卸出的芯片先攒在卸出槽；槽里是别的芯片就直接塞回玩家背包，别把它变没 */
	private void storeTaken(ItemStack chip) {
		ItemStack taken = container.getStack(SLOT_TAKEN);
		if (taken.isEmpty()) {
			container.setStack(SLOT_TAKEN, chip);
			return;
		}
		if (ItemStack.canCombine(taken, chip)) {
			taken.increment(1);
			container.setStack(SLOT_TAKEN, taken);
			return;
		}
		PlayerEntity player = playerInventory.player;
		if (!player.getInventory().insertStack(chip)) {
			player.dropItem(chip, false);
		}
	}

	private static class FilterSlot extends Slot {
		private final java.util.function.Predicate<ItemStack> accepted;

		FilterSlot(Inventory inventory, int index, int x, int y,
				java.util.function.Predicate<ItemStack> accepted) {
			super(inventory, index, x, y);
			this.accepted = accepted;
		}

		@Override
		public boolean canInsert(ItemStack stack) {
			return accepted.test(stack);
		}
	}

	private static class OutputSlot extends Slot {
		private final Runnable onTake;

		OutputSlot(Inventory inventory, int index, int x, int y, Runnable onTake) {
			super(inventory, index, x, y);
			this.onTake = onTake;
		}

		@Override
		public boolean canInsert(ItemStack stack) {
			return false;
		}

		@Override
		public ItemStack takeStack(int amount) {
			if (!hasStack()) {
				return ItemStack.EMPTY;
			}
			ItemStack result = getStack().copy(); // 结算会清空本槽，先留一份
			onTake.run();
			return result;
		}
	}
}
