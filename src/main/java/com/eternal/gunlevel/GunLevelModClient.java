package com.eternal.gunlevel;

import com.eternal.gunlevel.client.ChipHud;
import com.eternal.gunlevel.client.ChipSelectScreen;
import com.eternal.gunlevel.client.ChipMenuScreen;
import com.eternal.gunlevel.client.ChipSkillKeys;
import com.eternal.gunlevel.client.FrozenShellClient;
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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
		HudRenderCallback.EVENT.register(new com.eternal.gunlevel.client.GogglesHud());
		ChipSkillKeys.register();
		com.eternal.gunlevel.client.ThunderDash.register();
		ClientTickEvents.END_CLIENT_TICK.register(FrozenShellClient::tick);
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(ChipHints.CHANNEL_ID),
				(client, handler, buf, sender) -> chipHud.show(buf.readVarInt(), buf.readVarInt()));
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(
						com.eternal.gunlevel.effect.BurstShotState.SYNC_CHANNEL_ID),
				(client, handler, buf, sender) -> {
					int charge = buf.readVarInt();
					long overloadUntil = buf.readVarLong();
					long disabledUntil = buf.readVarLong();
					client.execute(() -> chipHud.updateBurst(charge, overloadUntil, disabledUntil));
				});
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(
						com.eternal.gunlevel.effect.CombatState.FREEZE_SYNC_CHANNEL_ID),
				(client, handler, buf, sender) -> {
					java.util.UUID target = buf.readUuid();
					long until = buf.readVarLong();
					client.execute(() -> FrozenShellClient.update(target, until));
				});
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(
						com.eternal.gunlevel.effect.ExtremeFireState.SYNC_CHANNEL_ID),
				(client, handler, buf, sender) -> {
					boolean active = buf.readBoolean();
					int stacks = buf.readVarInt();
					client.execute(() -> com.eternal.gunlevel.effect.ExtremeFireState.updateClient(
							client.player == null ? null : client.player.getUuid(), active, stacks));
				});
		ClientPlayNetworking.registerGlobalReceiver(GunLevelMod.id(
						com.eternal.gunlevel.effect.GogglesState.SYNC_CHANNEL_ID),
				(client, handler, buf, sender) -> {
					int points = buf.readVarInt();
					boolean active = buf.readBoolean();
					boolean speed = buf.readBoolean();
					client.execute(() -> {
						java.util.UUID id = client.player == null ? null : client.player.getUuid();
						com.eternal.gunlevel.effect.GogglesState.updateClient(id, points, active, speed);
						com.eternal.gunlevel.effect.GogglesState.applySpeedClient(client.player, speed);
						chipHud.updateGoggles(points, active);
					});
				});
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
