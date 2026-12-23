/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwarmSprite;
import com.watabou.utils.Bundle;

/**
 * 变怪物挑战·蝇群·分裂——复制体（DirectableAlly，先例 MobAllyRat）。
 *
 * - 生成：英雄受敌方攻击伤害时，在自身 8 邻格空格生成（由 MobTalentFuncs.onHeroDamagedSwarm）；
 * - 属性：继承生成瞬间英雄的当前生命值（HP=HT），攻击力为英雄伤害的 50%/70% 快照；
 * - 存续：8/12 回合后自行消散（无尸体、无掉落）；
 * - 跟随：复用 DirectableAlly 的智慧跟随/迎击（脱战后跟随英雄）；
 * - 分类：**不属于召唤物**（不吃召唤物增幅/戒指，见 SummonRingFuncs.isSummon 排除）。
 */
public class MobSwarmClone extends DirectableAlly {

	{
		spriteClass = SwarmSprite.class;

		defenseSkill = 2;

		EXP = 0;
		maxLvl = 0;
	}

	/** 攻击力快照（生成时按英雄伤害的 50%/70% 取整）。 */
	public int attackPower = 1;
	/** 剩余存续回合（≤0 时消散）。 */
	public int turnsLeft = 8;

	@Override
	protected boolean act(){
		turnsLeft--;
		if (turnsLeft <= 0){
			expire();
			return true;
		}
		return super.act();
	}

	@Override
	public int damageRoll(){
		return Math.max( 1, attackPower );
	}

	@Override
	public int attackSkill( Char target ){
		return 8 + (Dungeon.hero == null ? 0 : Dungeon.hero.lvl);
	}

	/** 复用蝇群的显示名（"蝇群"），避免新增文本。 */
	@Override
	public String name(){
		return Messages.get( Swarm.class, "name" );
	}

	/** 说明页文本（WndInfoMob 用；直写中文，避免缺文本）。 */
	@Override
	public String description(){
		return "变怪物挑战「分裂」产生的蝇群复制体。\n\n它继承了你生成时的当前生命值与部分攻击力，会跟随你并迎击敌人；存续时间结束后自行消散。";
	}

	/** 存续时间到：消散（无尸体、无掉落）。 */
	public void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 6 );
		}
		die( null );
	}

	/** 复制体不掉任何战利品。 */
	@Override
	public void rollToDropLoot(){
		//no loot
	}

	// ———— 存档 ————

	private static final String ATTACK_POWER = "attackPower";
	private static final String TURNS_LEFT = "turnsLeft";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( ATTACK_POWER, attackPower );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		attackPower = bundle.getInt( ATTACK_POWER );
		turnsLeft = bundle.getInt( TURNS_LEFT );
	}
}