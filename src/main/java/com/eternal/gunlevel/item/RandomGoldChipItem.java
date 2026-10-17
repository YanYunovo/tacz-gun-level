package com.eternal.gunlevel.item;

import com.eternal.gunlevel.GunLevelMod;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * 随机金芯片：右键抽一颗金芯片，同时附赠一个破碎的金芯片。
 *
 * <p>奖池直接取 {@link GunLevelMod#CHIPS}（按 {@link com.eternal.gunlevel.effect.Chip} 枚举建的数组），
 * 所以以后新增金芯片只改枚举，这里自动进池，不用回来加名单。
 */
public class RandomGoldChipItem extends Item {
	public RandomGoldChipItem() {
		super(new FabricItemSettings().maxCount(16));
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (!world.isClient) {
			Item[] pool = GunLevelMod.CHIPS;
			give(user, new ItemStack(pool[world.getRandom().nextInt(pool.length)]));
			give(user, new ItemStack(GunLevelMod.BROKEN_GOLD_CHIP));
			stack.decrement(1);
		}
		return TypedActionResult.success(stack, world.isClient());
	}

	/** 优先塞进背包，背包满了才丢在脚下，别让抽到的东西凭空消失 */
	private static void give(PlayerEntity player, ItemStack drop) {
		if (!player.getInventory().insertStack(drop)) {
			player.dropItem(drop, false);
		}
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.tacz_gun_level.random_gold_chip.desc"));
	}
}
