package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.effect.ExtremeFireState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputExtremeMixin extends Input {
	@Inject(method = "tick(ZF)V", at = @At("TAIL"))
	private void gunlevel$holdExtremeFirePosition(boolean slowDown, float slipperyFactor, CallbackInfo ci) {
		net.minecraft.client.network.ClientPlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null && ExtremeFireState.isActive(player)) {
			this.sneaking = true;
			this.jumping = false;
			this.movementForward = 0.0F;
			this.movementSideways = 0.0F;
		}
	}
}
