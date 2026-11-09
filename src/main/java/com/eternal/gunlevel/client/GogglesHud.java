package com.eternal.gunlevel.client;

import com.eternal.gunlevel.effect.GogglesState;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** 数据倾泻期间的主视角量子以太边框：青色细框、四角亮括号与一条缓慢扫描线。 */
public final class GogglesHud implements HudRenderCallback {
	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.options.hudHidden
				|| !GogglesState.isClientActive(client.player.getUuid())) {
			return;
		}
		int width = client.getWindow().getScaledWidth();
		int height = client.getWindow().getScaledHeight();
		long time = System.currentTimeMillis();
		int pulse = 70 + (int) (25.0 * Math.sin(time / 280.0));
		int frame = (pulse << 24) | 0x00E5FF;
		int corner = 0xCC7DF9FF;
		int margin = 6;
		int len = 26;
		int thick = 2;

		context.fill(margin, margin, width - margin, margin + 1, frame);
		context.fill(margin, height - margin - 1, width - margin, height - margin, frame);
		context.fill(margin, margin, margin + 1, height - margin, frame);
		context.fill(width - margin - 1, margin, width - margin, height - margin, frame);

		context.fill(margin, margin, margin + len, margin + thick, corner);
		context.fill(margin, margin, margin + thick, margin + len, corner);
		context.fill(width - margin - len, margin, width - margin, margin + thick, corner);
		context.fill(width - margin - thick, margin, width - margin, margin + len, corner);
		context.fill(margin, height - margin - thick, margin + len, height - margin, corner);
		context.fill(margin, height - margin - len, margin + thick, height - margin, corner);
		context.fill(width - margin - len, height - margin - thick, width - margin, height - margin, corner);
		context.fill(width - margin - thick, height - margin - len, width - margin, height - margin, corner);

		int scanY = margin + (int) ((time / 14L) % Math.max(1, height - margin * 2));
		context.fill(margin + 1, scanY, width - margin - 1, scanY + 1, 0x2200E5FF);
	}
}