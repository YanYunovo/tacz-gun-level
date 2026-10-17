package com.eternal.gunlevel.item;

import com.eternal.gunlevel.GunLevelData;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

import java.util.List;

/** 升级组件：永恒改装的消耗材料，工作台合成，I~IV 分别对应升到 LV.2~LV.5 */
public class UpgradeComponentItem extends Item {
	private final int targetLevel;

	public UpgradeComponentItem(int targetLevel) {
		super(new FabricItemSettings().maxCount(16).rarity(Rarity.RARE));
		this.targetLevel = targetLevel;
	}

	public int targetLevel() {
		return targetLevel;
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.tacz_gun_level.upgrade_component.desc",
				GunLevelData.displayName(targetLevel)));
	}
}
