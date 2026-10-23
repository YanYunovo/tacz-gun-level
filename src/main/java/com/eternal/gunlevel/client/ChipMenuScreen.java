package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.menu.ChipMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * 芯片装配台界面：深色枪钢面板（槽位烘焙在贴图里），左组装芯片、右组拆芯片。
 */
public class ChipMenuScreen extends HandledScreen<ChipMenu> {
	private static final int TEXT = VanillaPanel.TEXT;
	private static final int TEXT_DIM = VanillaPanel.TEXT_DIM;
	private static final String[] SLOT_KEYS = {
			"gui.tacz_gun_level.slot_gun", "gui.tacz_gun_level.slot_chip",
			"gui.tacz_gun_level.slot_result", "gui.tacz_gun_level.slot_gun",
			"gui.tacz_gun_level.slot_taken", "gui.tacz_gun_level.slot_result",
	};

	public ChipMenuScreen(ChipMenu handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = VanillaPanel.WIDTH;
		this.backgroundHeight = VanillaPanel.HEIGHT;
		this.playerInventoryTitleY = VanillaPanel.HEIGHT - 94;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		VanillaPanel.draw(context, this.x, this.y, VanillaPanel.SIX);
		center(context, "gui.tacz_gun_level.group_chip_install",
				this.x + ChipMenu.GROUP_INSTALL_CENTER, this.y + 20, TEXT);
		center(context, "gui.tacz_gun_level.group_chip_unload",
				this.x + ChipMenu.GROUP_UNLOAD_CENTER, this.y + 20, TEXT);

		int label = this.y + ChipMenu.SLOT_Y + 21;
		for (int i = 0; i < SLOT_KEYS.length; i++) {
			center(context, SLOT_KEYS[i], this.x + ChipMenu.SLOT_X[i] + 9, label, TEXT_DIM);
		}

		// 两组各自的枪槽下面标出这颗枪的芯片占用：已装 n / 上限 m
		chipSlots(context, ChipMenu.SLOT_GUN, ChipMenu.GROUP_INSTALL_CENTER);
		chipSlots(context, ChipMenu.SLOT_UNLOAD_GUN, ChipMenu.GROUP_UNLOAD_CENTER);
	}

	private void chipSlots(DrawContext context, int gunSlot, int groupCenter) {
		ItemStack gun = handler.container.getStack(gunSlot);
		if (gun.isEmpty()) {
			return;
		}
		int level = GunLevelData.getLevel(gun);
		center(context, Text.translatable("gui.tacz_gun_level.chip_slots",
						GunChipData.get(gun).size(), GunChipData.capacity(level)),
				this.x + groupCenter, this.y + 29, TEXT_DIM);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	/** 标题与「物品栏」默认画 0x404040，在钢底上不可读，翻成浅色 */
	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, TEXT, false);
		context.drawText(this.textRenderer, this.playerInventoryTitle,
				this.playerInventoryTitleX, this.playerInventoryTitleY, TEXT_DIM, false);
	}

	private void center(DrawContext context, String key, int centerX, int y, int color) {
		center(context, Text.translatable(key), centerX, y, color);
	}

	private void center(DrawContext context, Text text, int centerX, int y, int color) {
		VanillaPanel.center(context, text, this.textRenderer, centerX, y, color);
	}
}
