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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardBlessBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SkeletonEmpowerBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.watabou.utils.Random;

/**
 * 天狗剧情：正义小队·亡灵术士召唤的骷髅。
 * 与普通骷髅的两处差异：攻击力 1~5、死亡不爆骨。
 * 无经验无掉落、不自然生成、不注册图鉴（未列入Bestiary，自动满足）。
 */
public class StorySkeleton extends Skeleton {

	{
		spriteClass = SkeletonSprite.class;  //占位：美术待审查后替换

		state = HUNTING;

		//no loot or exp
		EXP = 0;
		maxLvl = -5;
		loot = null;
		lootChance = 0;
	}

	@Override
	public int damageRoll() {
		SkeletonEmpowerBuff b = buff( SkeletonEmpowerBuff.class );
		if (b != null) {
			//强化：最低攻击力+2（1~5 → 3~5）
			return Random.NormalIntRange( 1 + b.minDamageBonus, 5 );
		}
		return Random.NormalIntRange( 1, 5 );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		//强化于实际命中后消耗
		SkeletonEmpowerBuff b = buff( SkeletonEmpowerBuff.class );
		if (b != null) {
			b.detach();
		}
		//亡灵术士召唤的骷髅：命中敌人附加1层诅咒持续8回合
		if (enemy.isAlive()) {
			Curse curse = enemy.buff( Curse.class );
			if (curse != null) {
				curse.curse( 1, 8f );
			} else {
				Buff.affect( enemy, Curse.class ).curse( 1, 8f );
			}
		}
		return damage;
	}

	/** 防御祝福：物理伤害减免 +1×层数（牧师的周期防御技能施加，至多+5） */
	@Override
	public int drRoll() {
		int dr = super.drRoll();
		GuardBlessBuff bless = buff( GuardBlessBuff.class );
		if (bless != null) {
			dr += bless.stacks();
		}
		return dr;
	}

	@Override
	protected void boneExplosion( Object cause ) {
		//天狗剧情骷髅：死亡不爆骨
	}

	@Override
	public float spawningWeight() {
		return 0;
	}

	@Override
	public String name() {
		return "正义小队·骷髅";
	}

	@Override
	public String description() {
		return "被亡灵术士唤起的骸骨战士，空洞的眼窝里燃烧着幽绿的火焰。"
				+ "它们没有自我意志，只是机械地执行主人的杀戮命令。";
	}
}
