package com.eternal.gunlevel.item;

import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.ChipTier;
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
 * 随机X芯片：右键抽一颗本品级的芯片，同时附赠一个对应的破碎芯片。
 *
 * <p>奖池取 {@link ChipTier#chips()}（按品级过滤 {@link Chip} 枚举），所以新增芯片只改枚举，
 * 这里自动进池，不用回来加名单；金蓝各抽各的也是在这里天然分开的，蓝包里抽不出金芯片。
 */
public class RandomChipItem extends Item {
	private final ChipTier tier;

	public RandomChipItem(ChipTier tier) {
		super(new FabricItemSettings().maxCount(16));
		this.tier = tier;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (!world.isClient) {
			List<Chip> pool = tier.chips();
			Chip drawn = pool.get(world.getRandom().nextInt(pool.size()));
			give(user, new ItemStack(GunLevelMod.CHIPS[drawn.ordinal()]));
			give(user, new ItemStack(GunLevelMod.BROKEN_CHIP[tier.ordinal()]));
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
		tooltip.add(Text.translatable("item.tacz_gun_level." + tier.randomChipId() + ".desc"));
	}
}
