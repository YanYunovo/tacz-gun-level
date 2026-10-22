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
 * 芯片自选包的界面：上半区把本品级的芯片摆成网格（一排 5 格，装不下的靠滚轮往下翻），
 * 点一颗就把序号发给服务端；下半区是玩家自己的背包
 * （数量同步走的是这个容器的 sendContentUpdates，所以必须带上）。
 * 金蓝两档共用这一个 Screen 类，摆哪一档看菜单实例的品级。
 */
public class ChipSelectScreen extends HandledScreen<ChipSelectMenu> {
	/** 一格 20px、间隔 2px。一排 5 格而不是铺满：芯片还会继续加，摆成两排七列迟早挤成一坨 */
	private static final int CELL = 22;
	private static final int COLUMNS = 5;
	/** 原版底图给自定义区只留得下两行（y=17~71，再往下就是背包标题），多出来的行只能滚 */
	private static final int VISIBLE_ROWS = 2;
	private static final int GRID_Y = 20;
	/** 左边留 32 比居中偏左 2px，给右边那条滚动条让出位置 */
	private static final int GRID_X = 32;
	private static final int BAR_X = GRID_X + COLUMNS * CELL + 6;
	private static final int BAR_WIDTH = 4;
	private static final int TRACK_HEIGHT = VISIBLE_ROWS * CELL - 2;

	private final List<ChipButton> choices = new ArrayList<>();
	/** 已经翻过去的行数（按整行翻，滚半行看着像没对齐） */
	private int scroll;

	public ChipSelectScreen(ChipSelectMenu handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = VanillaPanel.WIDTH;
		this.backgroundHeight = VanillaPanel.HEIGHT;
		this.playerInventoryTitleY = VanillaPanel.HEIGHT - 94;
	}

	private int rows() {
		return (this.handler.choices().size() + COLUMNS - 1) / COLUMNS;
	}

	private int maxScroll() {
		return Math.max(0, rows() - VISIBLE_ROWS);
	}

	@Override
	protected void init() {
		super.init();
		choices.clear();
		List<Chip> chips = this.handler.choices();
		for (int i = 0; i < chips.size(); i++) {
			ChipButton button = new ChipButton(chips.get(i), this.client);
			choices.add(button);
			this.addDrawableChild(button);
		}
		scroll = Math.min(scroll, maxScroll());
		layout();
	}

	/** 按当前滚动量重排每一格：看不见的行摆到面板外，同时置灰，免得点不到却还能被键盘选中 */
	private void layout() {
		for (int i = 0; i < choices.size(); i++) {
			ChipButton button = choices.get(i);
			int row = i / COLUMNS;
			int view = row - scroll;
			boolean shown = view >= 0 && view < VISIBLE_ROWS;
			button.setX(this.x + GRID_X + (i % COLUMNS) * CELL);
			button.setY(this.y + GRID_Y + view * CELL);
			button.visible = shown;
			button.active = shown;
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		if (maxScroll() == 0 || amount == 0.0
				|| mouseY < this.y + GRID_Y || mouseY > this.y + GRID_Y + TRACK_HEIGHT
				|| mouseX < this.x || mouseX > this.x + VanillaPanel.WIDTH) {
			return super.mouseScrolled(mouseX, mouseY, amount);
		}
		int next = Math.max(0, Math.min(maxScroll(), scroll + (amount < 0 ? 1 : -1)));
		if (next != scroll) {
			scroll = next;
			layout();
		}
		return true;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		VanillaPanel.draw(context, this.x, this.y);
		// 每颗芯片一个原版槽框：光秃秃摆物品看着像没互动的装饰
		int chips = this.handler.choices().size();
		for (int row = scroll; row < Math.min(rows(), scroll + VISIBLE_ROWS); row++) {
			for (int col = 0; col < COLUMNS && row * COLUMNS + col < chips; col++) {
				VanillaPanel.slotFrame(context, this.x, this.y,
						GRID_X + col * CELL + 2, GRID_Y + (row - scroll) * CELL + 2);
			}
		}
		drawScrollBar(context);
	}

	/** 只在真需要翻的时候画：不满两行还挂条灰杠，看着像界面坏了 */
	private void drawScrollBar(DrawContext context) {
		int max = maxScroll();
		if (max == 0) {
			return;
		}
		int top = this.y + GRID_Y;
		context.fill(BAR_X + this.x, top, BAR_X + this.x + BAR_WIDTH, top + TRACK_HEIGHT, 0xFFB2B2B2);
		int thumb = Math.max(8, TRACK_HEIGHT * VISIBLE_ROWS / rows());
		int thumbTop = top + (TRACK_HEIGHT - thumb) * scroll / max;
		context.fill(BAR_X + this.x, thumbTop, BAR_X + this.x + BAR_WIDTH, thumbTop + thumb, 0xFF585858);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		// 每格自带完整芯片说明，标题文字会压在网格上，就不写了
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		for (ChipButton button : choices) {
			if (button.visible && button.isHovered()) {
				// 1.20.1 的 Tooltip 只提供 of(Text)，装不下一整份物品说明，所以自己画
				context.drawTooltip(this.textRenderer, button.tooltip(), mouseX, mouseY);
			}
		}
	}

	/** 一格芯片：悬停补一圈框，点击把序号发给服务端。位置由 {@link #layout()} 按滚动量摆 */
	private static class ChipButton extends ClickableWidget {
		private final Chip chip;
		private final ItemStack stack;
		private final MinecraftClient client;

		ChipButton(Chip chip, MinecraftClient client) {
			super(0, 0, 20, 20, Text.translatable(chip.nameKey()));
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
