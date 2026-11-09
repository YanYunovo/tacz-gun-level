package com.eternal.gunlevel;

import com.eternal.gunlevel.block.ChipAssemblyTableBlock;
import com.eternal.gunlevel.block.ElementSynthesisTableBlock;
import com.eternal.gunlevel.block.UpgradeTableBlock;
import com.eternal.gunlevel.effect.AuroraEffect;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.ChipTier;
import com.eternal.gunlevel.effect.ChillEffect;
import com.eternal.gunlevel.effect.CrystallizationEffect;
import com.eternal.gunlevel.effect.Element;
import com.eternal.gunlevel.effect.QuickeningEffect;
import com.eternal.gunlevel.entity.RockConstructEntity;
import com.eternal.gunlevel.item.BrokenChipItem;
import com.eternal.gunlevel.item.ChipPackItem;
import com.eternal.gunlevel.item.ElementCoreItem;
import com.eternal.gunlevel.item.EmptyCoreItem;
import com.eternal.gunlevel.item.RandomChipItem;
import com.eternal.gunlevel.item.TacticalChipItem;
import com.eternal.gunlevel.item.UpgradeComponentItem;
import com.eternal.gunlevel.menu.ChipMenu;
import com.eternal.gunlevel.menu.SynthesisMenu;
import com.eternal.gunlevel.menu.UpgradeMenu;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public class GunLevelMod implements ModInitializer {
	public static final String MOD_ID = "tacz_gun_level";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static LevelConfig CONFIG = LevelConfig.defaults();

	public static final Block UPGRADE_TABLE = new UpgradeTableBlock(
			FabricBlockSettings.create().strength(3.0F).sounds(BlockSoundGroup.WOOD)
					.luminance(state -> 7));
	public static final Item UPGRADE_TABLE_ITEM = new BlockItem(UPGRADE_TABLE,
			new FabricItemSettings());

	public static final Block ELEMENT_TABLE = new ElementSynthesisTableBlock(
			FabricBlockSettings.create().strength(3.0F).sounds(BlockSoundGroup.WOOD)
					.luminance(state -> 7));
	public static final Item ELEMENT_TABLE_ITEM = new BlockItem(ELEMENT_TABLE,
			new FabricItemSettings());

	public static final Block CHIP_TABLE = new ChipAssemblyTableBlock(
			FabricBlockSettings.create().strength(3.0F).sounds(BlockSoundGroup.WOOD)
					.luminance(state -> 7));
	public static final Item CHIP_TABLE_ITEM = new BlockItem(CHIP_TABLE,
			new FabricItemSettings());

	public static final Item CORE_THUNDER = new ElementCoreItem(Element.THUNDER);
	public static final Item CORE_FIRE = new ElementCoreItem(Element.FIRE);
	public static final Item CORE_WATER = new ElementCoreItem(Element.WATER);
	public static final Item CORE_ICE = new ElementCoreItem(Element.ICE);
	public static final Item CORE_GRASS = new ElementCoreItem(Element.GRASS);
	public static final Item CORE_WIND = new ElementCoreItem(Element.WIND);
	public static final Item CORE_ROCK = new ElementCoreItem(Element.ROCK);
	public static final Item EMPTY_CORE = new EmptyCoreItem();

	/** 永恒改装的升级材料：I~IV 分别用于升到 LV.2~LV.5 */
	public static final Item COMPONENT_I = new UpgradeComponentItem(2);
	public static final Item COMPONENT_II = new UpgradeComponentItem(3);
	public static final Item COMPONENT_III = new UpgradeComponentItem(4);
	public static final Item COMPONENT_IV = new UpgradeComponentItem(5);

	/**
	 * 战术芯片：在芯片装配台装到枪上，LV3 一颗、LV5 两颗，共用一张贴图。
	 * 按 {@link Chip} 枚举顺序建，注册名就是 {@code Chip.itemId()}，
	 * 所以新增芯片只改枚举 + 效果分支，注册和创造标签页自动跟着走。
	 */
	public static final Item[] CHIPS = java.util.Arrays.stream(Chip.values())
			.<Item>map(TacticalChipItem::new)
			.toArray(Item[]::new);

	/**
	 * 每个品级一套「随机芯片 / 破碎的芯片 / 芯片自选包」，下标用 {@link ChipTier#ordinal()}。
	 * 三件的配方与奖池都按品级分叉，以后加紫芯片只在这个枚举里加一项。
	 */
	public static final Item[] RANDOM_CHIP = new Item[ChipTier.values().length];
	public static final Item[] BROKEN_CHIP = new Item[ChipTier.values().length];
	public static final Item[] CHIP_PACK = new Item[ChipTier.values().length];

	static {
		for (ChipTier tier : ChipTier.values()) {
			RANDOM_CHIP[tier.ordinal()] = new RandomChipItem(tier);
			BROKEN_CHIP[tier.ordinal()] = new BrokenChipItem();
			CHIP_PACK[tier.ordinal()] = new ChipPackItem(tier);
		}
	}

	/** 激化（雷+草）buff：层数在读取射击间隔时折算成射速 */
	public static final StatusEffect QUICKENING = new QuickeningEffect();
	/** 结晶（岩+任意附着）buff：按层数给金心，见 CrystallizationEffect */
	public static final StatusEffect CRYSTALLIZATION = new CrystallizationEffect();
	/** 极光弹匣（战术芯片·极光追击）buff：只给客户端预测射速用的影子，真理在枪 NBT 的极光匣标记上 */
	public static final StatusEffect AURORA = new AuroraEffect();
	/** 凝寒（战术芯片·凛冬之啸）debuff：独立的状态效果，与原版缓慢互不相干、可以叠加 */
	public static final StatusEffect CHILL = new ChillEffect();

	/**
	 * 岩元素造物（战术芯片·凝晶召唤）：泥土皮肤的僵尸，用原版的僵尸模型与骨架，
	 * 所以尺寸照抄僵尸，火焰免疫 + 不自然消失（见 RockConstructEntity）。
	 */
	public static final EntityType<RockConstructEntity> ROCK_CONSTRUCT =
			EntityType.Builder.<RockConstructEntity>create(RockConstructEntity::new, SpawnGroup.CREATURE)
					.setDimensions(0.6F, 1.95F)
					.makeFireImmune()
					.maxTrackingRange(10)
					.build("rock_construct");

	/** 本模组的创造分类：三台机器 + 四个升级组件 + 空核芯 + 七个元素核芯 + 战术芯片，图标用火元素核芯 */
	private static final RegistryKey<ItemGroup> ITEM_GROUP_KEY =
			RegistryKey.of(RegistryKeys.ITEM_GROUP, id("element_upgrade"));
	private static final ItemGroup ELEMENT_UPGRADE_GROUP = FabricItemGroup.builder()
			.displayName(Text.translatable("itemGroup.tacz_gun_level.element_upgrade"))
			.icon(() -> new ItemStack(CORE_FIRE))
			.entries((context, entries) -> {
				entries.add(UPGRADE_TABLE_ITEM);
				entries.add(ELEMENT_TABLE_ITEM);
				entries.add(CHIP_TABLE_ITEM);
				entries.add(COMPONENT_I);
				entries.add(COMPONENT_II);
				entries.add(COMPONENT_III);
				entries.add(COMPONENT_IV);
				entries.add(EMPTY_CORE);
				entries.add(CORE_THUNDER);
				entries.add(CORE_FIRE);
				entries.add(CORE_WATER);
				entries.add(CORE_ICE);
				entries.add(CORE_GRASS);
				entries.add(CORE_WIND);
				entries.add(CORE_ROCK);
				for (Item chip : CHIPS) {
					entries.add(chip);
				}
				for (ChipTier tier : ChipTier.values()) {
					entries.add(RANDOM_CHIP[tier.ordinal()]);
					entries.add(BROKEN_CHIP[tier.ordinal()]);
					entries.add(CHIP_PACK[tier.ordinal()]);
				}
			})
			.build();

	@Override
	public void onInitialize() {
		Registry.register(Registries.STATUS_EFFECT, id("quickening"), QUICKENING);
		Registry.register(Registries.STATUS_EFFECT, id("crystallization"), CRYSTALLIZATION);
		Registry.register(Registries.STATUS_EFFECT, id("aurora"), AURORA);
		Registry.register(Registries.STATUS_EFFECT, id("chill"), CHILL);
		Registry.register(Registries.ENTITY_TYPE, id("rock_construct"), ROCK_CONSTRUCT);
		// 1.20.1 的属性表不在 EntityType 上，得单独挂一张（造物按僵尸那套走）
		FabricDefaultAttributeRegistry.register(ROCK_CONSTRUCT, ZombieEntity.createZombieAttributes());
		Registry.register(Registries.BLOCK, id("gun_upgrade_table"), UPGRADE_TABLE);
		Registry.register(Registries.ITEM, id("gun_upgrade_table"), UPGRADE_TABLE_ITEM);
		Registry.register(Registries.BLOCK, id("element_synthesis_table"), ELEMENT_TABLE);
		Registry.register(Registries.ITEM, id("element_synthesis_table"), ELEMENT_TABLE_ITEM);
		Registry.register(Registries.BLOCK, id("chip_assembly_table"), CHIP_TABLE);
		Registry.register(Registries.ITEM, id("chip_assembly_table"), CHIP_TABLE_ITEM);
		Registry.register(Registries.ITEM, id("element_core_thunder"), CORE_THUNDER);
		Registry.register(Registries.ITEM, id("element_core_fire"), CORE_FIRE);
		Registry.register(Registries.ITEM, id("element_core_water"), CORE_WATER);
		Registry.register(Registries.ITEM, id("element_core_ice"), CORE_ICE);
		Registry.register(Registries.ITEM, id("element_core_grass"), CORE_GRASS);
		Registry.register(Registries.ITEM, id("element_core_wind"), CORE_WIND);
		Registry.register(Registries.ITEM, id("element_core_rock"), CORE_ROCK);
		Registry.register(Registries.ITEM, id("empty_core"), EMPTY_CORE);
		Registry.register(Registries.ITEM, id("upgrade_component_i"), COMPONENT_I);
		Registry.register(Registries.ITEM, id("upgrade_component_ii"), COMPONENT_II);
		Registry.register(Registries.ITEM, id("upgrade_component_iii"), COMPONENT_III);
		Registry.register(Registries.ITEM, id("upgrade_component_iv"), COMPONENT_IV);
		for (Chip chip : Chip.values()) {
			Registry.register(Registries.ITEM, id(chip.itemId()), CHIPS[chip.ordinal()]);
		}
		for (ChipTier tier : ChipTier.values()) {
			Registry.register(Registries.ITEM, id(tier.randomChipId()), RANDOM_CHIP[tier.ordinal()]);
			Registry.register(Registries.ITEM, id(tier.brokenChipId()), BROKEN_CHIP[tier.ordinal()]);
			Registry.register(Registries.ITEM, id(tier.chipPackId()), CHIP_PACK[tier.ordinal()]);
		}
		Registry.register(Registries.ITEM_GROUP, ITEM_GROUP_KEY, ELEMENT_UPGRADE_GROUP);
		UpgradeMenu.register();
		SynthesisMenu.register();
		ChipMenu.register();
		com.eternal.gunlevel.menu.ChipSelectMenu.register();
		com.eternal.gunlevel.menu.ChipSelectMenu.registerNetwork();
		loadConfig();
		net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register(
				(dispatcher, registry, type) -> com.eternal.gunlevel.command.GunLevelCommand.register(dispatcher));
		// 芯片主动技能的按键请求：客户端只负责说「按了技能键」，能不能放由这里裁决
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
				id(com.eternal.gunlevel.effect.WindGuardState.SKILL_CHANNEL_ID),
				(server, player, handler, buf, sender) ->
						com.eternal.gunlevel.effect.WindGuardState.requestSkill(player));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			// 提前 return 会跳过收尾注入，这里兜底清空窗口栈，避免等级串到下一把枪
			com.eternal.gunlevel.effect.LevelScaling.clear();
			com.eternal.gunlevel.effect.CombatState.tick(server);
			com.eternal.gunlevel.effect.BloomDomain.tick(server);
			com.eternal.gunlevel.effect.ChipState.tick(server);
			com.eternal.gunlevel.effect.MomentumState.tick(server);
			com.eternal.gunlevel.effect.WindGuardState.tick(server);
			com.eternal.gunlevel.effect.ThunderVoiceState.tick(server);
			com.eternal.gunlevel.effect.FervorState.tick(server);
			com.eternal.gunlevel.effect.FlameRoarState.tick(server);
			com.eternal.gunlevel.effect.HuntState.tick(server);
			com.eternal.gunlevel.effect.RhythmState.tick(server);
			com.eternal.gunlevel.effect.BurstShotState.tick(server);
			com.eternal.gunlevel.effect.ExtremeFireState.tick(server);
			com.eternal.gunlevel.effect.IceSpikeState.tick(server);
			com.eternal.gunlevel.effect.GogglesState.tick(server);
			com.eternal.gunlevel.effect.NimbleState.tick(server);
			com.eternal.gunlevel.effect.SkillLock.tick(server);
			com.eternal.gunlevel.effect.SpreeState.tick(server);
			com.eternal.gunlevel.effect.OpeningState.tick(server);
			com.eternal.gunlevel.effect.StillnessState.tick(server);
			com.eternal.gunlevel.effect.OathState.tick(server);
			com.eternal.gunlevel.effect.HardenedState.tick(server);
			com.eternal.gunlevel.effect.MedalState.tick(server);
			com.eternal.gunlevel.effect.TacticalReloadState.tick(server);
			com.eternal.gunlevel.effect.ElementSkillState.tick(server);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			com.eternal.gunlevel.effect.CombatState.clear();
			com.eternal.gunlevel.effect.BloomDomain.clear();
			com.eternal.gunlevel.effect.ChipState.clear();
			com.eternal.gunlevel.effect.MomentumState.clear();
			com.eternal.gunlevel.effect.WindGuardState.clear();
			com.eternal.gunlevel.effect.ThunderVoiceState.clear();
			com.eternal.gunlevel.effect.FervorState.clear();
			com.eternal.gunlevel.effect.FlameRoarState.clear();
			com.eternal.gunlevel.effect.HuntState.clear();
			com.eternal.gunlevel.effect.RhythmState.clear();
			com.eternal.gunlevel.effect.ExtremeFireState.clear();
			com.eternal.gunlevel.effect.IceSpikeState.clear();
			com.eternal.gunlevel.effect.GogglesState.clear();
			com.eternal.gunlevel.effect.NimbleState.clear();
			com.eternal.gunlevel.effect.SkillLock.clear();
			com.eternal.gunlevel.effect.SpreeState.clear();
			com.eternal.gunlevel.effect.OpeningState.clear();
			com.eternal.gunlevel.effect.StillnessState.clear();
			com.eternal.gunlevel.effect.HardenedState.clear();
			com.eternal.gunlevel.effect.MedalState.clear();
			com.eternal.gunlevel.effect.TacticalReloadState.clear();
			com.eternal.gunlevel.effect.ElementSkillState.clear();
			com.eternal.gunlevel.entity.RockConstructEntity.clear();
		});
		LOGGER.info("[TACZ-元素升级] 已加载，等级上限 LV{}，撕裂弹 LV{} 起，元素改造需装元素核芯",
				CONFIG.maxLevel, CONFIG.elementMinLevel);
	}

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	private void loadConfig() {
		LevelConfig defaults = LevelConfig.defaults();
		try {
			Path dir = net.fabricmc.loader.api.FabricLoader.getInstance()
					.getGameDir().resolve("config");
			Path file = dir.resolve("tacz-gun-level.json");
			Gson gson = new GsonBuilder().setPrettyPrinting().create();
			if (Files.exists(file)) {
				JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				JsonObject base = new Gson().toJsonTree(defaults).getAsJsonObject();
				boolean upgraded = false;
				for (String key : base.keySet()) {
					if (!json.has(key)) {
						json.add(key, base.get(key));
						upgraded = true;
					}
				}
				CONFIG = gson.fromJson(json, LevelConfig.class);
				if (upgraded) {
					// 旧配置缺字段：补齐后写回，方便直接编辑新增项（如元素分配）
					Files.writeString(file, gson.toJson(CONFIG));
				}
			} else {
				Files.createDirectories(dir);
				Files.writeString(file, gson.toJson(defaults));
				CONFIG = defaults;
			}
		} catch (Exception e) {
			LOGGER.warn("配置文件读取失败，使用默认配置", e);
			CONFIG = defaults;
		}
		if (CONFIG == null) {
			CONFIG = defaults;
		}
		if (CONFIG.maxLevel < GunLevelData.MIN_LEVEL) {
			CONFIG.maxLevel = defaults.maxLevel;
		}
	}

	/** 设置界面改了数值就立刻写回，不用等重启 */
	public static void saveConfig() {
		try {
			Files.writeString(configFile(), new GsonBuilder().setPrettyPrinting().create().toJson(CONFIG));
		} catch (Exception e) {
			LOGGER.warn("配置写入失败", e);
		}
	}

	private static Path configFile() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir()
				.resolve("config").resolve("tacz-gun-level.json");
	}
}
