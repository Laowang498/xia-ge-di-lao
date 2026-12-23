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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class WoodSpirit extends MissileWeapon {

	{
		image = ItemSpriteSheet.WOOD_SPIRIT;
		hitSound = Assets.Sounds.HIT_MAGIC;
		hitSoundPitch = 1.2f;

		tier = 5;
		baseUses = 15; //每使用15次损坏一件
	}

	//物理伤害：基础5~12，每级+1最低、+2最高
	@Override
	public int min(int lvl) {
		return 5 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 12 + 2 * lvl;
	}

	//魔法伤害：基础3~6，每级+1最低、+3最高
	public int magicMin(int lvl) {
		return 3 + lvl;
	}

	public int magicMax(int lvl) {
		return 6 + 3 * lvl;
	}

	//基础17点力量；首次升级-1，之后每3次升级-1
	@Override
	public int STRReq(int lvl) {
		return 17 - (lvl >= 1 ? 1 : 0) - (lvl / 3);
	}

	//成群出现，数量可大量叠加
	@Override
	public int defaultQuantity() {
		return 9;
	}

	//本次攻击对应的数量：投掷瞬间源堆数量 + 正在扔出的这1个
	private int spiritCount() {
		if (parent != null){
			return parent.quantity() + 1;
		}
		return quantity();
	}

	//说明栏：物理/魔法伤害按当前等级动态显示（未鉴定显示基础值），与上方动态数值行口径一致
	@Override
	public String statsInfo(){
		if (isIdentified()){
			return Messages.get(this, "stats_desc",
					augment.damageFactor(min()), augment.damageFactor(max()),
					magicMin(level()), magicMax(level()));
		} else {
			return Messages.get(this, "typical_stats_desc",
					min(0), max(0), magicMin(0), magicMax(0));
		}
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		int result = super.proc(attacker, defender, damage);

		if (attacker == Dungeon.hero){
			int count = spiritCount();

			//魔法伤害：基础3~6 + 每级成长，可被抗魔减免
			int magDmg = Random.IntRange(magicMin(level()), magicMax(level()));
			if (magDmg > 0){
				defender.damage(magDmg, LegendTalentFuncs.LegendMagic.class);
				defender.sprite.emitter().burst(MagicMissile.WhiteParticle.YELLOW, 5);
				Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC);
			}

			//[3个]：对身后目标（投掷方向延伸1格）造成50%混伤（物理一半+魔法一半）
			if (count >= 3){
				int dir = defender.pos + (defender.pos - attacker.pos);
				if (Dungeon.level.insideMap(dir)){
					Char behind = Actor.findChar(dir);
					if (behind != null && behind.alignment != attacker.alignment){
						behind.damageFromPhysicalAttack(Math.max(1, damage / 2), attacker);
						behind.damage(Math.max(1, magDmg / 2), LegendTalentFuncs.LegendMagic.class);
						behind.sprite.emitter().burst(MagicMissile.WhiteParticle.YELLOW, 6);
					}
				}
			}

			//[6个]：周围1格有墙体则眩晕1回合
			if (count >= 6){
				boolean wallAdjacent = false;
				for (int n : PathFinder.NEIGHBOURS8){
					int c = defender.pos + n;
					if (Dungeon.level.insideMap(c) && Dungeon.level.solid[c]){
						wallAdjacent = true;
						break;
					}
				}
				if (wallAdjacent){
					Buff.prolong(defender, Paralysis.class, 1f);
					defender.sprite.emitter().burst(SparkParticle.FACTORY, 6);
				}
			}

			//[9个]：每次命中额外扔出一个小精灵（spawnedForEffect 副本，不消耗数量）
			if (count >= 9 && !spawnedForEffect){
				WoodSpirit extra = new WoodSpirit();
				extra.spawnedForEffect = true;
				extra.level(level());
				extra.quantity(1);
				int extraPhys = extra.damageRoll(attacker);
				if (extraPhys > 0){
					defender.damage(extraPhys, extra);
				}
				int extraMag = Random.IntRange(extra.magicMin(extra.level()), extra.magicMax(extra.level()));
				if (extraMag > 0){
					defender.damage(extraMag, LegendTalentFuncs.LegendMagic.class);
				}
				defender.sprite.emitter().burst(SparkParticle.FACTORY, 5);
			}
		}

		return result;
	}
}
