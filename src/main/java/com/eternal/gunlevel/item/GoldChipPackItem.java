package com.eternal.gunlevel.item;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.menu.ChipSelectMenu;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * 金芯片自选包：右键开一个界面，从所有金芯片里挑一颗。
 * 由 9 个破碎的金芯片合成，本身没有随机成分——玩家想要哪颗就拿哪颗。
 */
public class GoldChipPackItem extends Item {
	public GoldChipPackItem() {
		super(new FabricItemSettings().maxCount(16));
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (!world.isClient) {
			// 界面自己不带槽位数据，直接把菜单类当 ScreenHandlerProvider 用
			user.openHandledScreen(new ChipSelectMenu(0, user.getInventory()));
		}
		return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
	}
}
