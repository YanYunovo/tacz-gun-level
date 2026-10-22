package com.eternal.gunlevel;

import com.eternal.gunlevel.client.ChipHud;
import com.eternal.gunlevel.client.ChipSelectScreen;
import com.eternal.gunlevel.client.ChipMenuScreen;
import com.eternal.gunlevel.client.ChipSkillKeys;
import com.eternal.gunlevel.client.GunLevelOptionsScreen;
import com.eternal.gunlevel.client.RockConstructRenderer;
import com.eternal.gunlevel.client.SynthesisMenuScreen;
import com.eternal.gunlevel.client.UpgradeMenuScreen;
import com.eternal.gunlevel.menu.ChipMenu;
import com.eternal.gunlevel.menu.SynthesisMenu;
import com.eternal.gunlevel.menu.UpgradeMenu;
import com.eternal.gunlevel.mixin.ScreenDrawableChildAccessor;
import com.eternal.gunlevel.util.ChipHints;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class GunLevelModClient implements ClientModInitializer {
	private final ChipHud chipHud = new ChipHud();

	@Override
	public void onInitializeClient() {
		ScreenRegistry.register(UpgradeMenu.TYPE, UpgradeMenuScreen::new);
		ScreenRegistry.register(SynthesisMenu.TYPE, SynthesisMenuScreen::new);
		ScreenRegistry.register(ChipMenu.TYPE, ChipMenuScreen::new);
		for (com.eternal.gunlevel.effect.ChipTier tier : com.eternal.gunlevel.effect.ChipTier.values()) {
			ScreenRegistry.register(com.eternal.gunlevel.menu.ChipSelectMenu.typeOf(tier), ChipSelectScreen::new);
		}
		EntityRendererRegistry.register(GunLevelMod.ROCK_CONSTRUCT, RockConstructRenderer::new);
		HudRenderCallback.EVENT.register(chipHud);
		ChipSkillKeys.register();
		com.eternal.gunlevel.client.ThunderDash.register();
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(ChipHints.CHANNEL_ID),
				(client, handler, buf, sender) -> chipHud.show(buf.readVarInt(), buf.readVarInt()));
		// 原版「选项」界面左上角挂一个大类按钮（没装 Mod Menu，只能自己加），
		// 挂在基类上，视频/声音/按键这些子设置页都会带进去
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof GameOptionsScreen)) {
				return;
			}
			Text label = Text.translatable("gui.tacz_gun_level.settings_category");
			// 走原版自己的 addDrawableChild（accessor mixin 拿到这个 protected 方法）。
			// 不能用 Screens.getButtons(screen).add(...)：Fabric 那个包装列表按 drawables 的长度算追加下标，
			// 而「选项」标签页界面的 drawables 比 children 多一项，点一下标签就下标越界崩溃
			((ScreenDrawableChildAccessor) screen).gunlevel$addDrawableChild(
					ButtonWidget.builder(label,
									button -> client.setScreen(new GunLevelOptionsScreen(screen)))
							.dimensions(4, 4, client.textRenderer.getWidth(label) + 8, 20)
							.build());
		});
	}
}
