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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.watabou.utils.Random;

/**
 * 变怪物挑战·僵尸来袭——召唤僵尸（DirectableAlly，先例：老鼠支援召唤鼠）。
 *
 * - 拥有"一定智慧"：玩家双击本体 → 进入选点模式，令其前往指定格子防守（DirectableAlly.defendPos）；
 * - 存续由英雄侧追踪器统一计时（召唤单位持续 90 回合），到期由 MobTalentFuncs.expireSummonedZombies 全体消散；
 * - 装甲僵尸（僵尸来袭+2 的 10% 概率）：更厚更硬（生命 ×1.5、闪避 +2、防御 +2），贴图灰化；
 * - 掉落/经验：无（召唤物）；不给夺魂记录（类不在形态清单内）。
 */
public class MobAllyZombie extends DirectableAlly {

	/** 装甲僵尸标记（僵尸来袭+2 的 10% 概率）。 */
	public boolean armored = false;

	{
		spriteClass = ZombieSprite.class;

		HP = HT = 20;
		defenseSkill = 4;

		EXP = 0;
		maxLvl = 0;
	}

	/** 转为装甲僵尸：生命 ×1.5、闪避 +2、贴图灰化（在加入场景后调用贴图着色）。 */
	public void makeArmored(){
		armored = true;
		HT = Math.round( HT * 1.5f );
		HP = HT;
		defenseSkill += 2;
	}

	/** 加入场景后调用：装甲僵尸灰化贴图（未装甲则无动作）。 */
	public void applyArmorTint(){
		if (armored && sprite != null){
			sprite.hardlight( 0x9E9E9E );
		}
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange( 2, 8 );
	}

	@Override
	public int attackSkill( Char target ){
		return 10;
	}

	@Override
	public int drRoll(){
		return super.drRoll() + Random.NormalIntRange( 0, armored ? 2 : 1 );
	}

	/** 复用普通僵尸的显示名（"僵尸"），避免新增文本。 */
	@Override
	public String name(){
		return Messages.get( Zombie.class, "name" );
	}

	/** 说明页文本（WndInfoMob 用；直写中文，避免缺文本）。 */
	@Override
	public String description(){
		return "变怪物挑战「僵尸来袭」召唤的僵尸。\n\n它会跟着你战斗；双击它可以指挥它前往一个地点驻守（双击后点选目标格）。";
	}

	/** 持续时间到：消散（无尸体、无掉落）。 */
	public void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 6 );
		}
		die( null );
	}

	/** 召唤僵尸不掉任何战利品。 */
	@Override
	public void rollToDropLoot(){
		//no loot
	}

	/** 死亡（含被击杀/到期消散）：通知形态天赋（鼠王·殉职狂暴等召唤物类天赋）。 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSummonDeath( Dungeon.hero );
		super.die( cause );
	}
}
