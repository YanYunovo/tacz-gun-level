package com.eternal.gunlevel.item;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.List;

/** 空核芯：元素合成台合成元素核芯用的载体，原版工作台用铁锭+玻璃+紫水晶碎片做出来 */
public class EmptyCoreItem extends Item {
	public EmptyCoreItem() {
		super(new FabricItemSettings().maxCount(64));
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.tacz_gun_level.empty_core.desc"));
	}
}
