/*
 * 虾哥地牢 —— 达克摩斯之剑·诅咒状态（低血剑落倒计时 / 受击直接触发）
 *
 * 状态机（玩家口径 2026-10-31）：
 *  - IDLE：生命值 < 10% 最大生命 → 播放红色大 × → ARMED（下回合剑落）
 *  - ARMED：下一回合剑落，对英雄造成 999 点真实伤害（走 trueDamageFloat 通道，无视护甲/格挡）；
 *    死亡按普通判定结算（安卡/复活/变身等保命手段有效）。期间回血到 ≥10% → 取消（受击 0.5% 触发的除外）
 *  - 受怪物攻击真实掉血时 0.5% 概率直接点亮（不论当前血量）
 *  - 背包里没有剑时自动解除（读档异常兜底）
 *
 * 持久化：armed / doom_next_tick / unavoidable 全部随档，倒计时中读档继续执行。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ExecutionX;
import com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DamoclesCurse extends Buff {

	/** 低血阈值：生命值低于最大生命的这个比例即触发行刑 */
	public static final float LOW_HP_RATIO = 0.10f;

	/** 受到怪物攻击真实掉血时，直接触发行刑的概率 */
	public static final float ATTACK_TRIGGER_CHANCE = 0.005f;

	/** 红色大 × 已点亮（处于行刑流程中） */
	private boolean armed = false;
	/** 下一次 act 真正落下剑 */
	private boolean doomNextTick = false;
	/** 由受击 0.5% 触发：即使回血到阈值以上也不取消 */
	private boolean unavoidable = false;

	{
		type = buffType.NEGATIVE;
		announced = false;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}

		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || DamoclesSword.carriedBy( hero ) == null) {
			//剑已不在背包（被祛邪卷轴 / 商人消除 / 旧档异常）：自动解除，避免幽灵状态
			detach();
			return true;
		}

		boolean lowHp = hero.HP < hero.HT * LOW_HP_RATIO;

		if (doomNextTick) {
			if (!unavoidable && !lowHp) {
				//回血到阈值以上：取消本次处决
				armed = false;
				doomNextTick = false;
				GLog.p( Messages.get( this, "canceled" ) );
			} else {
				//剑落：999 点真实伤害（trueDamageFloat 通道 = 无视护甲/格挡）；
				//死亡按普通判定结算，安卡/复活/变身等保命手段照常生效（玩家口径 2026-10-31）
				armed = false;
				doomNextTick = false;
				ExecutionX.show( hero.pos );
				hero.trueDamageFloat = true;
				try {
					hero.damage( 999, this );
				} finally {
					hero.trueDamageFloat = false;
				}
				detach();
				return true;
			}
		} else if (lowHp) {
			arm( false );
		}

		spend( TICK );
		return true;
	}

	/**
	 * 点亮红色大 × 并进入倒计时。
	 *
	 * @param forced true = 受击 0.5% 触发（不论当前血量、且回血也不取消）
	 */
	private void arm( boolean forced ) {
		if (doomNextTick) {
			return; //已在倒计时
		}
		armed = true;
		doomNextTick = true;
		if (forced) {
			unavoidable = true;
		}
		if (target != null) {
			ExecutionX.show( target.pos );
		}
		GLog.n( Messages.get( this, "armed" ) );
	}

	/**
	 * 英雄受到怪物攻击且真实掉血时调用（Hero.damage 出口）。
	 * 内部处理两件事：低血立刻点亮；0.5% 不论血量直接点亮。
	 */
	public static void onHeroHitByEnemy( Hero hero ) {
		if (hero == null || !hero.isAlive() || DamoclesSword.carriedBy( hero ) == null) {
			return;
		}

		if (hero.HP < hero.HT * LOW_HP_RATIO) {
			Buff.affect( hero, DamoclesCurse.class ).arm( false );
		}

		if (Random.Float() < ATTACK_TRIGGER_CHANCE) {
			Buff.affect( hero, DamoclesCurse.class ).arm( true );
		}
	}

	private static final String ARMED = "armed";
	private static final String DOOM_NEXT_TICK = "doom_next_tick";
	private static final String UNAVOIDABLE = "unavoidable";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMED, armed );
		bundle.put( DOOM_NEXT_TICK, doomNextTick );
		bundle.put( UNAVOIDABLE, unavoidable );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺键 → 默认未点亮
		armed = bundle.contains( ARMED ) && bundle.getBoolean( ARMED );
		doomNextTick = bundle.contains( DOOM_NEXT_TICK ) && bundle.getBoolean( DOOM_NEXT_TICK );
		unavoidable = bundle.contains( UNAVOIDABLE ) && bundle.getBoolean( UNAVOIDABLE );
	}
}
