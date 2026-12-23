/*
 * 生命结晶甲·生命回流 BUFF（2026-11-18）
 *
 * 每次损失耐久：+2 临时最大生命值并回复 2 点生命，持续 30 回合；
 * 重复触发叠加层数并刷新持续时间。到期后移除加成并钳制当前生命。
 * 最大生命加成通过 Hero.updateHT 统一读取，升级/换装重算不会丢失。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

public class LifeCrystalVigor extends Buff {

	public int bonusHT = 0;
	private int turnsLeft = 30;

	private static final String BONUS = "lcv_bonus";
	private static final String TURNS = "lcv_turns";

	public static void grant( Hero hero, int amount ){
		if (hero == null || amount <= 0) return;
		LifeCrystalVigor b = Buff.affect( hero, LifeCrystalVigor.class );
		b.bonusHT += amount;
		b.turnsLeft = 30;
		hero.updateHT( false );
		hero.HP = Math.min( hero.HT, hero.HP + amount );
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)){
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		turnsLeft--;
		if (turnsLeft <= 0){
			bonusHT = 0;
			hero.updateHT( false );
			if (hero.HP > hero.HT) hero.HP = hero.HT;
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonusHT );
		bundle.put( TURNS, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonusHT = bundle.getInt( BONUS );
		turnsLeft = bundle.getInt( TURNS );
	}
}
