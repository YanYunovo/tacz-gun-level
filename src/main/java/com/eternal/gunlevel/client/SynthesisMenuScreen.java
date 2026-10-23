package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.menu.SynthesisMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * 元素合成台界面：深色枪钢面板（槽位烘焙在贴图里），左组合成核芯、右组给枪安装核芯。
 */
public class SynthesisMenuScreen extends HandledScreen<SynthesisMenu> {
	private static final int TEXT = VanillaPanel.TEXT;
	private static final int TEXT_DIM = VanillaPanel.TEXT_DIM;
	private static final String[] SLOT_KEYS = {
			"gui.tacz_gun_level.slot_material_core", "gui.tacz_gun_level.slot_carrier",
			"gui.tacz_gun_level.slot_core", "gui.tacz_gun_level.slot_gun",
			"gui.tacz_gun_level.slot_core", "gui.tacz_gun_level.slot_result",
	};

	public SynthesisMenuScreen(SynthesisMenu handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = VanillaPanel.WIDTH;
		this.backgroundHeight = VanillaPanel.HEIGHT;
		this.playerInventoryTitleY = VanillaPanel.HEIGHT - 94;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		VanillaPanel.draw(context, this.x, this.y, VanillaPanel.SIX);
		center(context, "gui.tacz_gun_level.group_core",
				this.x + SynthesisMenu.GROUP_CORE_CENTER, this.y + 20, TEXT);
		center(context, "gui.tacz_gun_level.group_install",
				this.x + SynthesisMenu.GROUP_INSTALL_CENTER, this.y + 20, TEXT);

		int label = this.y + SynthesisMenu.SLOT_Y + 21;
		for (int i = 0; i < SLOT_KEYS.length; i++) {
			center(context, SLOT_KEYS[i], this.x + SynthesisMenu.SLOT_X[i] + 9, label, TEXT_DIM);
		}

		// 枪槽里那把枪当前装的是什么核芯，直接标在组标题下
		ItemStack gun = handler.container.getStack(SynthesisMenu.SLOT_GUN);
		String element = gun.isEmpty() ? null : GunLevelData.elementName(gun);
		if (element != null) {
			center(context, Text.translatable("gui.tacz_gun_level.current_core", element),
					this.x + SynthesisMenu.GROUP_INSTALL_CENTER, this.y + 29, TEXT_DIM);
		}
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
