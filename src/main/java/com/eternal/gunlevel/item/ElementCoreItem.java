package com.eternal.gunlevel.item;

import com.eternal.gunlevel.effect.Element;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * 元素核芯：装在枪械上的自建配件，由元素合成台安装到枪物品 NBT。
 * 七种核芯只有元素（贴图颜色）不同。
 */
public class ElementCoreItem extends Item {
	private final Element element;

	public ElementCoreItem(Element element) {
		super(new FabricItemSettings().maxCount(16).rarity(Rarity.RARE));
		this.element = element;
	}

	public Element element() {
		return element;
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.tacz_gun_level.element_core.desc",
				Text.translatable("element.tacz_gun_level." + element.name().toLowerCase(Locale.ROOT))));
	}
}
