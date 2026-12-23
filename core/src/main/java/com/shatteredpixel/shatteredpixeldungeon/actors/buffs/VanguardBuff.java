/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：战斗先锋（相邻敌人提供临时最大生命）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

/**
 * 战斗先锋：英雄回合开始时重算，周围 1 格内每个存活敌人
 * 提供 +4/+6 临时最大生命。只抬高上限，不回血；减少时按上限截断。
 */
public class VanguardBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public int bonus = 0;

	/** 每个英雄回合开始时重算临时生命加成。 */
	public static void recalc( Hero hero ){
		//蜕变秘卷：其他职业获得战斗先锋后同样生效
		if (!hero.isClassOrMeta( HeroClass.STRONGMAN ) || !hero.hasTalent( Talent.SM_VANGUARD )){
			VanguardBuff b = hero.buff( VanguardBuff.class );
			if (b != null) b.detach();
			return;
		}

		int count = 0;
		for (int i : PathFinder.NEIGHBOURS8){
			Char c = Actor.findChar( hero.pos + i );
			if (c != null && c.isAlive() && c.alignment == Char.Alignment.ENEMY){
				count++;
			}
		}

		int newBonus = count * (hero.pointsInTalent( Talent.SM_VANGUARD ) == 1 ? 4 : 6);

		VanguardBuff b = hero.buff( VanguardBuff.class );
		if (newBonus <= 0){
			if (b != null) b.detach();
			return;
		}
		if (b == null) b = Buff.affect( hero, VanguardBuff.class );

		if (b.bonus != newBonus){
			b.bonus = newBonus;
			//走 Hero.updateHT 钩子重算最大生命（不可直接改 HT：升级/换装备等会触发 updateHT 重算，
			//直接改会被抹掉，导致 buff 移除时按 bonus 扣除而永久亏损血上限）。
			//2026-10-25 修复：这里必须传 false（只抬上限、不回血）。
			//传 true 时 updateHT 会执行 HP += HT - curHT，敌人靠近就白送一次回血；
			//而 bonus 会随相邻敌人数在 0/4/6/… 间反复变化（敌人进格、死亡时换人顶上），
			//于是每波动一次就回一次血，可以原地反复刷血。
			hero.updateHT( false );
			BuffIndicator.refreshHero();
		}
	}

	@Override
	public void detach(){
		Hero hero = (target instanceof Hero) ? (Hero) target : null;
		super.detach();
		//本 buff 已移除，由 updateHT 重算以回收它抬高过的最大生命（HP 会自动截断）。
		if (hero != null){
			hero.updateHT( false );
			BuffIndicator.refreshHero();
		}
	}

	@Override
	public int icon(){
		return BuffIndicator.HEART;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.4f, 0.3f );
	}

	@Override
	public String iconTextDisplay(){
		return "+" + bonus;
	}

	@Override
	public String toString(){
		return "战斗先锋";
	}

	@Override
	public String name(){
		return toString();
	}

	@Override
	public String desc(){
		return "战斗先锋：周围敌人使你的最大生命提高 " + bonus + " 点。";
	}

	private static final String BONUS = "bonus";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		bonus = bundle.getInt( BONUS );
	}
}
