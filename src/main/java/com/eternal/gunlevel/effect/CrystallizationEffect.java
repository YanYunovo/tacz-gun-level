package com.eternal.gunlevel.effect;

import com.eternal.gunlevel.GunLevelMod;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 结晶（岩+任意已附着元素）：每级 2 颗金心，和原版伤害吸收共用同一条 absorptionAmount 心条。
 */
public class CrystallizationEffect extends StatusEffect {
	/**
	 * 这个 buff 实际往 absorptionAmount 里塞了多少点。升层时原版传给出的两个钩子的等级是同一个新等级，
	 * 按等级加减会算成「-新 +新 = 0」，心数永远停在第一次那档、到期还按最高档多扣别人的吸收心，
	 * 所以只能自己记账，扣的时候扣记下的数。
	 */
	private static final Map<UUID, Float> GRANTED = new HashMap<>();

	public CrystallizationEffect() {
		super(StatusEffectCategory.BENEFICIAL, 0xE8C65A);
	}

	/** 一颗心 = 2 点吸收值 */
	private static float heartsOf(int amplifier) {
		return (float) (GunLevelMod.CONFIG.crystallizeHeartsPerLevel * 2.0 * (amplifier + 1));
	}

	@Override
	public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
		float hearts = heartsOf(amplifier);
		GRANTED.put(entity.getUuid(), hearts);
		entity.setAbsorptionAmount(entity.getAbsorptionAmount() + hearts);
		super.onApplied(entity, attributes, amplifier);
	}

	@Override
	public void onRemoved(LivingEntity entity, AttributeContainer attributes, int amplifier) {
		revoke(entity);
		super.onRemoved(entity, attributes, amplifier);
	}

	/**
	 * 读存档时原版是直接把实例塞回状态表、不调那两个钩子，所以我们的心会留下一段没记录的历史。
	 * 每 tick 校正一次：没记录就按现有吸收值认领一份（上限只到自己该给的那一档，多的仍算原版
	 * 伤害吸收的），记录超过当前档次就压回档次值。这里只改记录、不动心条。
	 */
	@Override
	public void applyUpdateEffect(LivingEntity entity, int amplifier) {
		UUID uuid = entity.getUuid();
		float ceiling = heartsOf(amplifier);
		Float mine = GRANTED.get(uuid);
		if (mine == null) {
			GRANTED.put(uuid, Math.min(ceiling, Math.max(0.0F, entity.getAbsorptionAmount())));
		} else if (mine > ceiling) {
			GRANTED.put(uuid, ceiling);
		}
	}

	@Override
	public boolean canApplyUpdateEffect(int duration, int amplifier) {
		return true;
	}

	private static void revoke(LivingEntity entity) {
		Float mine = GRANTED.remove(entity.getUuid());
		if (mine != null && mine > 0.0F) {
			entity.setAbsorptionAmount(Math.max(0.0F, entity.getAbsorptionAmount() - mine));
		}
	}
}
