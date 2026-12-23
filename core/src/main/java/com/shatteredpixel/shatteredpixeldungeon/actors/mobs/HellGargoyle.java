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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/**
 * 地狱石像鬼（Hell Gargoyle）——仅出现在第 24 层深渊左侧桥头的中立守卫。
 * 被动「永恒」：受到 > 7% 最大生命的物理伤害时每 5 点减免 1 点，并共享给相邻的禁魔石像鬼。
 */
public class HellGargoyle extends Mob {

	private boolean inCombat = false;
	private boolean warned = false;
	private boolean reviving = false;
	private boolean noRevive = false;

	{

		spriteClass = Hell18Sprite.Basalt.class;
		HP = HT = 200;
		defenseSkill = 0;
		baseSpeed = 0.8f;
		EXP = 15;
		maxLvl = 30;
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
		properties.add(Property.INORGANIC);

		immunities.add(Poison.class);
		immunities.add(ToxicGas.class);
		immunities.add(Burning.class);
		immunities.add(Fire.class);
	}

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) inCombat = true;
	}

	public boolean isInCombat() {
		return inCombat;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(20, 30);
	}

	@Override
	public int attackSkill(Char target) {
		return 40;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return 0;
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && !dueling) return super.act();
		if (reviving) {
			HP = Math.min(HT, HP + 10);
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.POSITIVE, "+10(复活)");
			}
			if (HP >= HT) {
				reviving = false;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.NEGATIVE, "复苏!");
				}
			}
			spend(TICK);
			return true;
		}

		// 进入战斗且未被束地/控制时飞行
		flying = inCombat && !rooted && buff(Roots.class) == null
				&& buff(Paralysis.class) == null && buff(Frost.class) == null;

		if (!inCombat && Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.level != null) {
			if (Dungeon.level.heroFOV[pos]) {
				int dist = Dungeon.level.distance(pos, Dungeon.hero.pos);
				if (dist <= 3 && !warned) {
					warned = true;
					GLog.w("地狱石像鬼发出了低沉的石磨声，似乎正在苏醒……");
				}
				if (dist <= 2) {
					inCombat = true;
					alignment = Alignment.ENEMY;
					state = HUNTING;
					enemy = Dungeon.hero;
				}
			}
		}

		if (!inCombat) {
			spend(TICK);
			return true;
		}
		return super.act();
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg <= 0 || (chessUnit != null && reviving)) return;

		if (Hell18MobHelper.isPoisonOrFire(src)) return;

		boolean isMagic = Hell18MobHelper.isMagical(src);
		// 未进入战斗状态时免疫物理伤害
		if (!inCombat && !isMagic) {
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEUTRAL, "免疫");
			}
			return;
		}

		// 基础 40% 防御减伤
		dmg = Math.max(1, Math.round(dmg * 0.60f));

		// 永恒被动：> 7% HT 的物理伤害，每 5 点减免 1 点
		if (!isMagic && dmg > HT * 0.07f) {
			dmg = Math.max(1, dmg - dmg / 5);
		}
		// 共享相邻禁魔石像鬼的永恒效果（魔法伤害）
		if (isMagic && hasAdjacentAntiMagic() && dmg > HT * 0.07f) {
			dmg = Math.max(1, dmg - dmg / 5);
		}

		// 玩家装备镐子额外 15~25 真实伤害且致死不复活
		boolean pickaxeHit = false;
		if (src instanceof Hero && ((Hero) src).belongings.weapon() instanceof Pickaxe) {
			int bonus = Random.NormalIntRange(15, 25);
			dmg += bonus;
			pickaxeHit = true;
		}

		if (HP - dmg <= 0) {
			if (noRevive || pickaxeHit || Hell18MobHelper.isEarthquakeOrCorrosion(src)) {
				noRevive = true;
			} else if (!reviving && chessUnit == null) {
				reviving = true;
				HP = 1;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.WARNING, "凝滞复活中");
				}
				return;
			}
		}

		super.damage(dmg, src);
	}

	private boolean hasAdjacentAntiMagic() {
		if (Dungeon.level == null) return false;
		for (int off : PathFinder.NEIGHBOURS8) {
			Char ch = Actor.findChar(pos + off);
			if (ch instanceof AntiMagicGargoyle && ch.isAlive() && (chessUnit == null || ch.alignment == alignment)) return true;
		}
		return false;
	}

	@Override
	public void die(Object cause) {
		if (!noRevive && !Hell18MobHelper.isEarthquakeOrCorrosion(cause)) {
			if (chessUnit != null) noRevive = true;
			reviving = true;
			HP = 1;
			return;
		}
		super.die(cause);
	}

	private static final String IN_COMBAT = "in_combat";
	private static final String WARNED = "warned";
	private static final String REVIVING = "reviving";
	private static final String NO_REVIVE = "no_revive";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(IN_COMBAT, inCombat);
		bundle.put(WARNED, warned);
		bundle.put(REVIVING, reviving);
		bundle.put(NO_REVIVE, noRevive);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		inCombat = bundle.getBoolean(IN_COMBAT);
		warned = bundle.getBoolean(WARNED);
		reviving = bundle.getBoolean(REVIVING);
		noRevive = bundle.getBoolean(NO_REVIVE);
		if (inCombat && chessUnit == null) {
			alignment = Alignment.ENEMY;
			state = HUNTING;
		}
	}

	/** 凝滞复活期间，地牢之弈敌人索敌自动跳过。 */
	@Override
	public boolean chessInvulnerable() {
		return (chessUnit != null && dueling && reviving) || super.chessInvulnerable();
	}

	public boolean reviving() { return reviving; }
}
