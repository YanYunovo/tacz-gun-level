package com.eternal.gunlevel.item;

import com.eternal.gunlevel.effect.ChipTier;
import com.eternal.gunlevel.menu.ChipSelectMenu;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * X芯片自选包：右键开一个界面，从本品级的所有芯片里挑一颗。
 * 由 9 个对应的破碎芯片合成，本身没有随机成分——玩家想要哪颗就拿哪颗。
 */
public class ChipPackItem extends Item {
	private final ChipTier tier;

	public ChipPackItem(ChipTier tier) {
		super(new FabricItemSettings().maxCount(16));
		this.tier = tier;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (!world.isClient) {
			// 界面自己不带槽位数据，直接把菜单类当 ScreenHandlerProvider 用，品级交给菜单实例
			user.openHandledScreen(new ChipSelectMenu(0, user.getInventory(), tier));
		}
		return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
	}
}
