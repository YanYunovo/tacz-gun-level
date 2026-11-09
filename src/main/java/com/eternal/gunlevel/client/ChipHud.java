package com.eternal.gunlevel.client;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.util.ChipHints;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/**
 * 芯片触发提示：画在经验条上方那一块，每有一颗在显示就多占一行、往上叠，
 * 两颗同时触发也分得清是哪两颗。
 * 不能用 action bar —— 假人模组的 DPS 读数就是发 overlay 消息，会和它叠在同一行。
 * 原版把 overlay 画在 scaledHeight-68 平移后再 -4（即底部往上 72px），
 * 所以默认从 84 起，正好压在那条读数上方一行，间距想调就改 chipHintBottomMargin。
 */
public final class ChipHud implements HudRenderCallback {
	private static final Chip[] CHIPS = Chip.values();
	private static final long SHOW_MILLIS = 1500L;
	private static final int LINE_HEIGHT = 12;
	private static final int COLOR = 0xFFE066;

	private final long[] triggeredAt = new long[CHIPS.length];
	/** 每颗芯片当前这一行用哪种文案（ChipHints 的 kind） */
	private final int[] kinds = new int[CHIPS.length];
	private int burstCharge;
	private long burstOverloadUntil;
	private long burstDisabledUntil;
	private int gogglesPoints;
	private boolean gogglesActive;

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!GunLevelMod.CONFIG.chipHintEnabled
				|| client.player == null || client.options.hudHidden) {
			return;
		}
		int centerX = client.getWindow().getScaledWidth() / 2;
		int baseY = client.getWindow().getScaledHeight() - GunLevelMod.CONFIG.chipHintBottomMargin;
		long now = System.currentTimeMillis();
		// 行号跟着「当前在显示的第几条」走，不绑芯片序号，
		// 否则以后芯片种类多于槽位数时，装着的会是靠后的几颗、中间空出一行
		int row = 0;
		if (client.world != null && GunChipData.get(client.player.getMainHandStack())
				.contains(Chip.BURST_SHOT)) {
			long gameTime = client.world.getTime();
			Text line;
			if (gameTime < this.burstOverloadUntil) {
				line = Text.translatable("msg.tacz_gun_level.burst.overload",
						seconds(this.burstOverloadUntil - gameTime));
			} else if (gameTime < this.burstDisabledUntil) {
				line = Text.translatable("msg.tacz_gun_level.burst.disabled",
						seconds(this.burstDisabledUntil - gameTime));
			} else {
				line = Text.translatable("msg.tacz_gun_level.burst.charge",
						this.burstCharge, GunLevelMod.CONFIG.chipBurstChargeMax);
			}
			context.drawCenteredTextWithShadow(client.textRenderer, line,
					centerX, baseY - row * LINE_HEIGHT, COLOR);
			row++;
		}
		if (client.world != null && GunChipData.get(client.player.getMainHandStack())
				.contains(Chip.GOGGLES)) {
			Text line = this.gogglesActive
					? Text.translatable("msg.tacz_gun_level.goggles.active",
							this.gogglesPoints, GunLevelMod.CONFIG.chipGogglesMaxPoints)
					: Text.translatable("msg.tacz_gun_level.goggles.points",
							this.gogglesPoints, GunLevelMod.CONFIG.chipGogglesMaxPoints);
			context.drawCenteredTextWithShadow(client.textRenderer, line,
					centerX, baseY - row * LINE_HEIGHT, 0x7DF9FF);
			row++;
		}
		for (int i = 0; i < CHIPS.length; i++) {
			if (now - triggeredAt[i] >= SHOW_MILLIS) {
				continue;
			}
			Text line = switch (kinds[i]) {
				case ChipHints.AURORA_READY -> Text.translatable("msg.tacz_gun_level.aurora.ready");
				case ChipHints.SKILL_READY -> Text.translatable(CHIPS[i].skillReadyKey());
				case ChipHints.SKILL_LOCKED -> Text.translatable("msg.tacz_gun_level.skill.locked");
				default -> Text.translatable("msg.tacz_gun_level.chip.trigger",
						Text.translatable(CHIPS[i].nameKey()));
			};
			context.drawCenteredTextWithShadow(client.textRenderer, line,
					centerX, baseY - row * LINE_HEIGHT, COLOR);
			row++;
		}
	}

	private static String seconds(long ticks) {
		return String.format(java.util.Locale.ROOT, "%.1f", Math.max(0L, ticks) / 20.0);
	}

	public void updateBurst(int charge, long overloadUntil, long disabledUntil) {
		this.burstCharge = charge;
		this.burstOverloadUntil = overloadUntil;
		this.burstDisabledUntil = disabledUntil;
	}

	public void updateGoggles(int points, boolean active) {
		this.gogglesPoints = points;
		this.gogglesActive = active;
	}

	public void show(int chipOrdinal, int kind) {
		if (chipOrdinal >= 0 && chipOrdinal < CHIPS.length) {
			triggeredAt[chipOrdinal] = System.currentTimeMillis();
			kinds[chipOrdinal] = kind;
		}
	}
}
