package com.eternal.gunlevel.command;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.util.TaczCompat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * /gunlevel set <1-5>：把主手枪械设为指定等级（调试/单包地图用）。
 */
public final class GunLevelCommand {
	private GunLevelCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(CommandManager.literal("gunlevel")
				.requires(source -> source.hasPermissionLevel(2))
				.then(CommandManager.literal("set")
						.then(CommandManager.argument("level", IntegerArgumentType.integer(
								GunLevelData.MIN_LEVEL, GunLevelMod.CONFIG.maxLevel))
								.executes(ctx -> {
									int level = IntegerArgumentType.getInteger(ctx, "level");
									var stack = ctx.getSource().getPlayerOrThrow().getMainHandStack();
									if (!TaczCompat.isGun(stack)) {
										ctx.getSource().sendError(Text.translatable("msg.tacz_gun_level.not_gun"));
										return 0;
									}
									GunLevelData.setLevel(stack, level);
									GunLevelData.applyLore(stack, level);
									ctx.getSource().sendFeedback(() -> Text.translatable(
											"msg.tacz_gun_level.set", GunLevelData.displayName(level)), true);
									return 1;
								})))
				.then(CommandManager.literal("info")
						.executes(ctx -> {
							var stack = ctx.getSource().getPlayerOrThrow().getMainHandStack();
							if (!TaczCompat.isGun(stack)) {
								ctx.getSource().sendError(Text.translatable("msg.tacz_gun_level.not_gun"));
								return 0;
							}
							var id = TaczCompat.gunIdOf(stack);
							ctx.getSource().sendFeedback(() -> Text.literal(
									"枪械: " + id + "  等级: " + GunLevelData.displayName(GunLevelData.getLevel(stack))), true);
							return 1;
						})));
	}
}
