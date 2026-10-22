package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.menu.ChipSelectMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * 芯片自选包的界面：上半区把本品级的芯片摆成网格，点一颗就把序号发给服务端；
 * 下半区是玩家自己的背包（数量同步走的是这个容器的 sendContentUpdates，所以必须带上）。
 * 金蓝两档共用这一个 Screen 类，摆哪一档看菜单实例的品级。
 */
public class ChipSelectScreen extends HandledScreen<ChipSelectMenu> {
	private final List<ChipButton> choices = new ArrayList<>();

	public ChipSelectScreen(ChipSelectMenu handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = VanillaPanel.WIDTH;
		this.backgroundHeight = VanillaPanel.HEIGHT;
		this.playerInventoryTitleY = VanillaPanel.HEIGHT - 94;
	}

	@Override
	protected void init() {
		super.init();
		choices.clear();
		List<Chip> chips = this.handler.choices();
		for (int i = 0; i < chips.size(); i++) {
			ChipButton button = new ChipButton(this.x + this.handler.cellX(i),
					this.y + this.handler.cellY(i), chips.get(i), this.client);
			choices.add(button);
			this.addDrawableChild(button);
		}
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		VanillaPanel.draw(context, this.x, this.y);
		// 每颗芯片一个原版槽框：光秃秃摆物品看着像没互动的装饰
		for (int i = 0; i < this.handler.choices().size(); i++) {
			VanillaPanel.slotFrame(context, this.x, this.y,
					this.handler.cellX(i) + 2, this.handler.cellY(i) + 2);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		// 每格自带完整芯片说明，标题文字会压在网格上，就不写了
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		for (ChipButton button : choices) {
			if (button.isHovered()) {
				// 1.20.1 的 Tooltip 只提供 of(Text)，装不下一整份物品说明，所以自己画
				context.drawTooltip(this.textRenderer, button.tooltip(), mouseX, mouseY);
			}
		}
	}

	/** 一格芯片：悬停补一圈框，点击把序号发给服务端 */
	private static class ChipButton extends ClickableWidget {
		private final Chip chip;
		private final ItemStack stack;
		private final MinecraftClient client;

		ChipButton(int x, int y, Chip chip, MinecraftClient client) {
			super(x, y, 20, 20, Text.translatable(chip.nameKey()));
			this.chip = chip;
			this.client = client;
			this.stack = new ItemStack(GunLevelMod.CHIPS[chip.ordinal()]);
		}

		@Override
		protected void renderButton(DrawContext context, int mouseX, int mouseY, float delta) {
			context.drawItem(this.stack, this.getX() + 2, this.getY() + 2);
			if (this.isHovered()) {
				context.drawBorder(this.getX() + 1, this.getY() + 1, 18, 18, 0xE0FFFFFF);
			}
		}

		@Override
		public void onClick(double mouseX, double mouseY) {
			ChipSelectMenu.sendChoice(this.chip.ordinal());
		}

		List<Text> tooltip() {
			return this.stack.getTooltip(this.client.player, TooltipContext.BASIC);
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
