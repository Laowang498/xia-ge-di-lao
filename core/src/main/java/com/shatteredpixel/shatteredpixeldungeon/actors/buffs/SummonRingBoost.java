/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 召唤物戒指·生命光环与脱战恢复（挂在召唤物身上的隐藏 buff）：
 * - 佩戴期间：每回合与 SummonRing.healthAmplification() 同步（升级/强化/诅咒/跨层自动一致），
 *   记录已加生命 bonusHp，随时可精确还原；
 * - 脱下：立即还原（HT -= bonusHp；HP 钳制到新上限）；
 * - 脱战恢复：无索敌目标时每 5 回合回复 SummonRing.outOfCombatRecovery() 点（战斗中计时清零，满血不回）。
 * 状态自愈：所有数值同步以本 buff 为唯一状态源（base = HT - bonusHp），不依赖其它系统的触发时机。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class SummonRingBoost extends Buff {

	/** 已施加的生命加成（HT/HP 增量；0 = 未施加）。 */
	private int bonusHp = 0;
	/** 脱战恢复计时（0~5）。 */
	private float healTurns = 0f;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean attachTo( Char target ) {
		if (super.attachTo( target )) {
			syncBonus();   //生成/装备当帧即生效，不等下一回合（倍率含戒指与词条）
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		removeBonus();
		super.detach();
	}

	@Override
	public boolean act() {

		if (target == null || !target.isAlive()){
			removeBonus();
			detach();
			return true;
		}

		//增幅来源不在（戒指未佩戴且无词条召唤物增幅）：还原并移除
		if (!SummonRingFuncs.boostActive()){
			removeBonus();
			detach();
			return true;
		}

		syncBonus();

		//脱战恢复：无索敌目标时每 5 回合回复（战斗中计时清零；满血不回）
		int heal = SummonRing.outOfCombatRecovery();
		if (heal > 0 && SummonRingFuncs.isOutOfCombat( target )){
			healTurns += TICK;
			if (healTurns >= 5f){
				healTurns -= 5f;
				if (target.HP < target.HT){
					target.HP = Math.min( target.HT, target.HP + heal );
					if (target.sprite != null && target.sprite.visible){
						target.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
			}
		} else {
			healTurns = 0f;
		}

		spend( TICK );
		return true;
	}

	/** 生命加成同步：base = HT - bonusHp，desired = round(base × (倍率-1)) + 石巨人玩偶平生命，差值即时应用。 */
	private void syncBonus(){
		if (target.HT <= 0) return;
		float mult = SummonRing.healthAmplification();
		int flat = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll.summonHpBonus();
		int base = Math.max( 1, target.HT - bonusHp );
		int desired = Math.round( base * (mult - 1f) ) + flat;
		if (desired == bonusHp) return;
		int delta = desired - bonusHp;
		bonusHp = desired;
		target.HT = Math.max( 1, target.HT + delta );
		if (delta > 0){
			target.HP = Math.min( target.HT, target.HP + delta );
		} else {
			target.HP = Math.min( target.HP, target.HT );
		}
	}

	/** 还原生命加成（幂等）。 */
	private void removeBonus(){
		if (target == null || bonusHp == 0) return;
		target.HT = Math.max( 1, target.HT - bonusHp );
		target.HP = Math.min( target.HP, target.HT );
		bonusHp = 0;
	}

	/** 当前已施加的生命加成（供外部系统在改写 HT 前保留加成；未挂载/无加成 = 0）。 */
	public static int bonusOf( Char ch ){
		if (ch == null) return 0;
		SummonRingBoost b = ch.buff( SummonRingBoost.class );
		return b == null ? 0 : b.bonusHp;
	}

	private static final String BONUS_HP = "bonus_hp";
	private static final String HEAL_TURNS = "heal_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS_HP, bonusHp );
		bundle.put( HEAL_TURNS, healTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonusHp = bundle.getInt( BONUS_HP );
		healTurns = bundle.getFloat( HEAL_TURNS );
	}
}