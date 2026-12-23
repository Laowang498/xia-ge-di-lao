/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Rat extends Mob {

	{
		spriteClass = RatSprite.class;
		
		HP = HT = 8;
		defenseSkill = 2;

		maxLvl = 5;
	}

	/** 被动友好状态实例：鼠化能力/老鼠形态激活时，老鼠转入该状态（豺狼流寇式被动）。 */
	private final AiState passiveRat = new PassiveRat();

	@Override
	protected boolean act() {
		//老鼠类"豺狼流寇式"被动：观察者鼠化能力（原版先例）或"变怪物挑战·老鼠形态"（被动：老鼠类怪物不再主动攻击你）。
		//2026-10-14 修复：此前置 alignment=NEUTRAL，Mob.heroShouldInteract() 对非敌对怪返回 true，
		//玩家点击走"交互"分支 → 老鼠无法被选取攻击。现照豺狼流寇（GnollExile）口径：
		//阵营保持 ENEMY（点击=攻击、正常获得经验），仅以被动状态压制主动攻击（不随机警觉）；
		//被玩家攻击后转 HUNTING 正常反击（此处只拉回 SLEEPING/WANDERING，不影响已进入战斗的老鼠）。
		if (alignment != Alignment.ALLY
				&& Dungeon.level.heroFOV[pos]
				&& (Dungeon.hero.armorAbility instanceof Ratmogrify
					|| isMobFormRatFriendly())){
			if (enemy == Dungeon.hero) enemy = null;
			if (state == SLEEPING || state == WANDERING) state = passiveRat;
		}
		return super.act();
	}

	//被动友好期间被警觉传播/警铃等 beckon 引导：只让它移动过去看看，不转敌对（照 GnollExile.beckon）
	@Override
	public void beckon( int cell ) {
		if (state == passiveRat && alignment != Alignment.ALLY){
			target = cell;
			return;
		}
		super.beckon( cell );
	}

	/**
	 * 被动友好状态（照豺狼流寇 GnollExile.Passive 模板，继承 Wandering）：
	 * 游荡但不随机警觉；只有被攻击（justAlerted）才 noticeEnemy 转入战斗。
	 * 与 GnollExile.Passive 一致不进入 Mob 的 state 存档分支，读档后落回默认状态，
	 * 下一回合 act() 会重新拉回被动（无新增风险）。
	 */
	private class PassiveRat extends Wandering {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV && justAlerted) {
				return noticeEnemy();
			} else {
				return continueWandering();
			}
		}
	}

	/** 变怪物挑战：英雄当前为老鼠形态 → 老鼠类怪物不主动攻击（硬门槛内建，非本挑战恒 false）。 */
	private static boolean isMobFormRatFriendly(){
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( Dungeon.hero )
					== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.RAT;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 4 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 8;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 1);
	}

	private static final String RAT_ALLY = "rat_ally";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (alignment == Alignment.ALLY) bundle.put(RAT_ALLY, true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(RAT_ALLY)) alignment = Alignment.ALLY;
	}
}
