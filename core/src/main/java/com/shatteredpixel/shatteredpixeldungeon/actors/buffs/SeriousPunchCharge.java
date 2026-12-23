/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：认真一拳蓄力层数。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 认真一拳蓄力：
 * 跳过回合（等待/休息均可）且周围1格内有敌人时 +1 层。
 * 攻击时消耗全部层数追加伤害，上限 99999。
 * 蓄力期间角色身上冒金色光粒，层数越多粒子越浓。
 */
public class SeriousPunchCharge extends Buff {

	public static final int MAX_STACKS = 99999;

	private int stacks = 0;

	/** 获得层数（自动封顶），并刷新蓄力粒子浓度。 */
	public void gain( int amt ){
		stacks = Math.min( MAX_STACKS, stacks + amt );
		BuffIndicator.refreshHero();
		refreshParticles();
	}

	public int stacks(){
		return stacks;
	}

	/** 清空全部层数（触发认真一拳后调用），并停止蓄力粒子。 */
	public void reset(){
		stacks = 0;
		BuffIndicator.refreshHero();
		refreshParticles();
	}

	/** 根据当前层数刷新角色身上的蓄力粒子。 */
	private void refreshParticles(){
		if (target != null && target.sprite != null){
			target.sprite.seriousCharge( stacks );
		}
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( stacks );
	}

	@Override
	public int icon(){
		return BuffIndicator.WEAPON;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.55f, 0.1f );
	}

	@Override
	public String toString(){
		return "认真一拳";
	}

	@Override
	public String name(){
		return toString();
	}

	@Override
	public String desc(){
		return "认真一拳蓄力：" + stacks + " 层。跳过回合且周围1格内有敌人时蓄力+1层。下一次近战攻击将消耗全部层数并追加巨额伤害。";
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
	}
}
