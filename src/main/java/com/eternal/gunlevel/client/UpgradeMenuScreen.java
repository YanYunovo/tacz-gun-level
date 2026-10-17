package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.menu.UpgradeCosts;
import com.eternal.gunlevel.menu.UpgradeMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * 枪械升级台界面：原版箱子底图（自定义区平铺空白带，槽框另外补画），
 * 上半区放等级/材料提示，一排三个槽位下方带小标签。
 */
public class UpgradeMenuScreen extends HandledScreen<UpgradeMenu> {
	private static final int TEXT = 0x404040;
	private static final int TEXT_DIM = 0x6C6C6C;
	private static final int TEXT_OK = 0x3F6E2E;
	private static final int TEXT_LACK = 0x9C3A2E;

	public UpgradeMenuScreen(UpgradeMenu handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = VanillaPanel.WIDTH;
		this.backgroundHeight = VanillaPanel.HEIGHT;
		this.playerInventoryTitleY = VanillaPanel.HEIGHT - 94;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		VanillaPanel.draw(context, this.x, this.y);
		VanillaPanel.slotFrame(context, this.x, this.y, UpgradeMenu.SLOT_GUN_X, UpgradeMenu.SLOT_Y);
		VanillaPanel.slotFrame(context, this.x, this.y, UpgradeMenu.SLOT_MAT_X, UpgradeMenu.SLOT_Y);
		VanillaPanel.slotFrame(context, this.x, this.y, UpgradeMenu.SLOT_RESULT_X, UpgradeMenu.SLOT_Y);

		ItemStack gun = handler.container.getStack(UpgradeMenu.SLOT_GUN);
		int level = gun.isEmpty() ? 0 : GunLevelData.getLevel(gun);
		int max = GunLevelMod.CONFIG.maxLevel;
		int centerX = this.x + VanillaPanel.WIDTH / 2;

		if (level <= 0) {
			center(context, "gui.tacz_gun_level.hint", centerX, this.y + 22, TEXT_DIM);
		} else if (level >= max) {
			center(context, "gui.tacz_gun_level.max", centerX, this.y + 22, TEXT);
		} else {
			center(context, Text.translatable("gui.tacz_gun_level.level", level, level + 1),
					centerX, this.y + 19, TEXT);
			UpgradeCosts.Cost cost = UpgradeCosts.costFor(level);
			if (cost != null) {
				boolean enough = UpgradeCosts.matches(level,
						handler.container.getStack(UpgradeMenu.SLOT_MATERIAL));
				center(context, Text.translatable("gui.tacz_gun_level.cost",
								cost.item().getName().getString(), cost.count()),
						centerX, this.y + 28, enough ? TEXT_OK : TEXT_LACK);
			}
		}

		int label = this.y + UpgradeMenu.SLOT_Y + 21;
		center(context, "gui.tacz_gun_level.slot_gun", this.x + UpgradeMenu.SLOT_GUN_X + 9, label, TEXT_DIM);
		center(context, "gui.tacz_gun_level.slot_material", this.x + UpgradeMenu.SLOT_MAT_X + 9, label, TEXT_DIM);
		center(context, "gui.tacz_gun_level.slot_result", this.x + UpgradeMenu.SLOT_RESULT_X + 9, label, TEXT_DIM);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		// 1.20.1 的 HandledScreen#render 不会自己画悬停提示
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	private void center(DrawContext context, String key, int centerX, int y, int color) {
		center(context, Text.translatable(key), centerX, y, color);
	}

	private void center(DrawContext context, Text text, int centerX, int y, int color) {
		VanillaPanel.center(context, text, this.textRenderer, centerX, y, color);
	}
}
