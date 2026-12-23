/*
 * 多兰护甲·生命水晶恢复（2026-11-03）
 *
 * 触发条件（见 Char.damage 的 DoranArmor.onDamagedTrigger）：充满 100% 后受怪物攻击实际掉血。
 * 效果：每回合恢复 1 点生命，持续 regenTurns(护甲等级) 回合（4+等级，至多 16）。
 * - 极度饥饿（STARVING）期间不恢复（Buff 继续倒计时）；
 * - 饥饿（HUNGRY，未到极度）期间变为每 2 回合恢复 1 次；
 * - 自检：护甲不再穿戴（换甲/卸下/破碎）即卸载；
 * - 治疗走 Char.heal（受重伤/治疗增幅等统一口径）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class DoranRegen extends Buff {

	/** 剩余持续回合。 */
	private int left = 0;
	/** 饥饿状态下的隔回合计数。 */
	private int hungerTicks = 0;

	private static final String LEFT = "left";
	private static final String HUNGER_TICKS = "hunger_ticks";

	{
		type = buffType.POSITIVE;
	}

	/** 触发：按当前护甲等级设定持续回合。 */
	public void trigger( int turns ) {
		left = Math.max( 1, turns );
	}

	public int left() {
		return left;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof DoranArmor)){
			detach();
			return true;
		}
		if (left <= 0){
			detach();
			return true;
		}

		Hunger hunger = hero.buff( Hunger.class );
		if (hunger != null && hunger.isStarving()){
			//极度饥饿：不可恢复，回合照常消耗
		} else if (hunger != null && hunger.isHungry()){
			//饥饿（未到极度）：每 2 回合恢复一次
			if (++hungerTicks >= 2){
				hungerTicks = 0;
				hero.heal( 1 );
			}
		} else {
			hero.heal( 1 );
		}

		left--;
		if (left <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", left );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( HUNGER_TICKS, hungerTicks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
		hungerTicks = bundle.getInt( HUNGER_TICKS );
	}
}
