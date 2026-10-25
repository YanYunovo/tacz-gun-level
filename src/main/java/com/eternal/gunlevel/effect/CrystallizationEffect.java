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
	 * 这个 buff 实际往 absorptionAmount 里塞了多少点（按次数累计的目标值）。
	 *
	 * <p>升层时原版**只补调 onApplied**（不会先 onRemoved），所以 onApplied 里只能补「新目标 − 已给」的差额：
	 * 每次都按新档次整份加的话，每颗金心的实际进账会变成 2→4→6→8 越叠越多（2026-10-25 实测反馈：
	 * 「每次结晶都加了更多的金心」）。到期/被移除时按这个记录整份扣回。
	 */
	private static final Map<UUID, Float> GRANTED = new HashMap<>();
	/** 这一条结晶链的上限（颗）：由 CombatState 在触发那一刻按那一枪的等级写进来并定格 */
	private static final Map<UUID, Float> CAP = new HashMap<>();

	public CrystallizationEffect() {
		super(StatusEffectCategory.BENEFICIAL, 0xE8C65A);
	}

	/** 触发侧定格上限（颗）：之后换枪也不会把已经给出的心漏记 */
	public static void setCap(UUID id, float capHearts) {
		CAP.put(id, capHearts);
	}

	/** 第 amplifier+1 档应当给多少**点**吸收值（1 颗心 = 2 点）；被上限截住时就是上限 */
	private static float pointsOf(UUID id, int amplifier) {
		float base = (float) (GunLevelMod.CONFIG.crystallizeHeartsPerLevel * 2.0 * (amplifier + 1));
		Float cap = CAP.get(id);
		return cap == null ? base : Math.min(base, cap * 2.0F);
	}

	/**
	 * 把金心补到「当前档位该有的目标值」：先按实际吸收值校正记录（被打掉的部分视为已失效），再补差额。
	 * 所以金心被打光之后，下一次结晶反应会把它们补回来；到上限后也靠它留住金心，buff 不会是空壳。
	 */
	public static void refill(LivingEntity entity, int amplifier) {
		UUID id = entity.getUuid();
		float target = pointsOf(id, amplifier);
		float current = entity.getAbsorptionAmount();
		float already = Math.min(GRANTED.getOrDefault(id, 0.0F), current);
		float delta = target - already;
		if (delta > 0.0F) {
			entity.setAbsorptionAmount(current + delta);
		}
		GRANTED.put(id, target);
	}

	@Override
	public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
		// 每次结晶反应的进账恒定（crystallizeHeartsPerLevel 颗心）：升层只补差额
		refill(entity, amplifier);
		super.onApplied(entity, attributes, amplifier);
	}

	@Override
	public void onRemoved(LivingEntity entity, AttributeContainer attributes, int amplifier) {
		revoke(entity);
		CAP.remove(entity.getUuid());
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
		float ceiling = pointsOf(uuid, amplifier);
		Float mine = GRANTED.get(uuid);
		if (mine == null) {
			GRANTED.put(uuid, Math.min(ceiling, Math.max(0.0F, entity.getAbsorptionAmount())));
		} else if (mine > ceiling) {
			GRANTED.put(uuid, ceiling);
		} else if (mine > entity.getAbsorptionAmount()) {
			// 金心被打掉了：记录跟着缩水，下一次反应才补得回来，到期时也不会多扣别人的护盾
			GRANTED.put(uuid, Math.max(0.0F, entity.getAbsorptionAmount()));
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
