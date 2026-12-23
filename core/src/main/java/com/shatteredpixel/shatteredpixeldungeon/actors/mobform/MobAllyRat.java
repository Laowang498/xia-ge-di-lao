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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.watabou.utils.Random;

/**
 * 变怪物挑战·老鼠支援——召唤鼠（DirectableAlly，先例：宠物熊/鼠王随从/灵壤守卫）。
 *
 * - 属性与普通老鼠一致（血量 8 / 攻击 1~4 / 命中 8 / 闪避 2；与鼠化能力 RATFORCEMENTS 的召唤鼠同口径）；
 * - 拥有"一定智慧"：玩家双击本体 → 进入选点模式，令其前往指定格子防守（DirectableAlly.defendPos）；
 * - 存续由英雄侧追踪器（MobFormTracker.summonLeft）统一计时，到期由 MobTalentFuncs.expireSummonedRats 全体消散；
 * - 召唤物分类：DirectableAlly 天然计入召唤物（受召唤物增幅影响）；
 * - 不掉战利品、不给经验、不提供夺魂记录（类不在 8 怪清单内）。
 */
public class MobAllyRat extends DirectableAlly {

	{
		spriteClass = RatSprite.class;

		HP = HT = 8;
		defenseSkill = 2;

		EXP = 0;
		maxLvl = 0;
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange( 1, 4 );
	}

	@Override
	public int attackSkill( Char target ){
		return 8;
	}

	@Override
	public int drRoll(){
		return super.drRoll() + Random.NormalIntRange( 0, 1 );
	}

	/** 复用普通老鼠的显示名（"老鼠"），避免新增文本。 */
	@Override
	public String name(){
		return Messages.get( Rat.class, "name" );
	}

	/** 说明页文本（WndInfoMob 用；直写中文，避免缺文本）。 */
	@Override
	public String description(){
		return "变怪物挑战「老鼠支援」召唤的跟随鼠。\n\n它会跟着你战斗；双击它可以指挥它前往一个地点驻守（双击后点选目标格）。";
	}

	/** 持续时间到：消散（无尸体、无掉落）。 */
	public void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 6 );
		}
		die( null );
	}

	/** 召唤鼠不掉任何战利品。 */
	@Override
	public void rollToDropLoot(){
		//no loot
	}

	/** 死亡（含被击杀/到期消散）：通知形态天赋（鼠王·殉职狂暴）。 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSummonDeath( Dungeon.hero );
		super.die( cause );
	}
}