package com.eternal.gunlevel.mixin;

import com.eternal.gunlevel.GunLevelData;
import com.eternal.gunlevel.GunLevelMod;
import com.eternal.gunlevel.effect.AuroraState;
import com.eternal.gunlevel.effect.Chip;
import com.eternal.gunlevel.effect.LevelScaling;
import com.eternal.gunlevel.item.GunAuroraData;
import com.eternal.gunlevel.item.GunChipData;
import com.eternal.gunlevel.util.TaczCompat;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 每 tick 的换弹状态推进同样处于“射击窗口”，使 GunReloadTime 的读取获得等级加成。
 * 另外承担极光追击的两件事：换弹真的开始那一刻结算极光匣（结束旧的、需要就开新的），
 * 以及极光匣期间把这一匣的容量翻倍。
 */
@Mixin(com.tacz.guns.entity.shooter.LivingEntityReload.class)
public abstract class LivingEntityReloadMixin {

	@Shadow(remap = false)
	private LivingEntity shooter;

	@Inject(method = "tickReloadState", at = @At("HEAD"), remap = false)
	private void gunlevel$beginWindow(CallbackInfoReturnable<com.tacz.guns.api.entity.ReloadState> cir) {
		ItemStack main = shooter.getMainHandStack();
		// 窗口带着射手：GunReloadTimeMixin 要靠它读主手那把枪的换弹改造芯片
		LevelScaling.beginWindow(TaczCompat.isGun(main) ? GunLevelData.getLevel(main) : 0, shooter);
	}

	@Inject(method = "tickReloadState", at = @At("RETURN"), remap = false)
	private void gunlevel$endWindow(CallbackInfoReturnable<com.tacz.guns.api.entity.ReloadState> cir) {
		LevelScaling.endWindow();
		// 战术换弹：状态归位的那一拍就是「换弹刚完成」，往主手枪 NBT 写伤害加成截止时刻
		com.eternal.gunlevel.effect.TacticalReloadState.onTick(shooter, cir.getReturnValue());
	}

	/**
	 * 极光匣结算。挂在 {@code lambda$reload$0} 末尾而不是 reload() 开头：
	 * 那个 lambda 里有「正在换弹 / 射击冷却 / 弹药不够」好几处提前 return，
	 * 只有走到底才是真的开始换弹，否则就绪会被白白消耗掉、还平白送人一匣加速。
	 *
	 * 这里同时是极光匣唯一的结束点：任何一次换弹开头都把标记抹掉，所以这一匣不管是被打完的
	 * 还是被换掉的，加成都不会跟着下一匣继续存在；而攒满就绪的那次换弹则重新打上标记，
	 * 于是这次换弹自己的后续 tickReloadState 就会看到容量翻倍。
	 */
	@Inject(method = "lambda$reload$0", at = @At("TAIL"), remap = false)
	private void gunlevel$auroraReload(CallbackInfo ci) {
		if (shooter.getWorld().isClient()) {
			return;
		}
		ItemStack main = shooter.getMainHandStack();
		// 换弹就意味着上一匣结束：先抹掉标记，再决定这一匣是不是新的极光匣
		GunAuroraData.set(main, false);
		int level = LevelScaling.levelOfStack(main);
		// 就绪与消耗都按**这把枪**问（命中账记在枪 NBT 上，换枪不会接到别的枪的进度）
		if (level > 0 && AuroraState.carries(main) && AuroraState.isReady(main)) {
			AuroraState.consume(main);
			GunAuroraData.set(main, true);
		}
		AuroraState.syncCarrier(shooter);
	}

	/**
	 * 极光匣的容量翻倍：局部表 13 是 tickReloadState 里那个「装满应该是多少发」
	 * （getAmmoCountWithAttachment 的返回值，唯一的 ISTORE 13，后面两段填弹分支都读它）。
	 * 翻倍只发生在这里，所以换弹**开始时的库存检查**仍按原容量算 —— 弹药不够时
	 * getAndExtractNeedAmmoCount 会按实际能抽到的数量封顶，不会出现「攒满了却因为
	 * 弹药不足而换不了弹」的死局，只是这一匣打不满两倍。
	 *
	 * 也正因为抽弹数量恒为「容量 − 现有」且容量没被顶高，装满出来的极光匣会超过面板容量
	 * （30 发的枪装满 60）。TACZ 的 inventoryHasAmmo 开头就是 current &gt;= capacity 直接 false，
	 * 所以匣内还剩多于原容量时按换弹不会起手，要打回原容量以下才能换下一匣 ——
	 * 不会出现「需求数为负、拿负数去库存抽弹」那种没定义的行为。
	 *
	 * 判据是极光匣标记（服务端读枪 NBT、客户端读同步过来的效果），而标记只在换弹起手那一刻打上或抹掉，
	 * 所以「翻倍」精确地只跟着那一次换弹：特殊换弹装满 2N，之后的普通换弹立刻回到 N。
	 */
	@ModifyVariable(method = "tickReloadState", at = @At("STORE"), index = 13, remap = false)
	private int gunlevel$auroraCapacity(int capacity) {
		if (capacity <= 0 || !AuroraState.isAuroraMag(shooter)) {
			return capacity;
		}
		ItemStack main = shooter.getMainHandStack();
		if (!GunChipData.get(main).contains(Chip.AURORA)) {
			return capacity;
		}
		return (int) Math.round(capacity * GunLevelMod.CONFIG.chipAuroraMagMultiplier);
	}
}
