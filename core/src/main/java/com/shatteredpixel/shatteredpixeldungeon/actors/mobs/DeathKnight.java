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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 死亡骑士（Death Knight）——地狱十八层替换蝎子（Scorpio）。
 * 血量 90、盾牌 110、攻击 27~36、有盾防御 5~12 / 无盾 0~8、物免 30%、
 * 命中 42、闪避 0（破盾后 30）、经验 10。
 */
public class DeathKnight extends Mob {

	public static final int INITIAL_SHIELD = 110;
	public static int chessShieldForStar(int star) {
		return star >= 3 ? 400 : star == 2 ? 200 : INITIAL_SHIELD;
	}
	public static final int SHIELD_POTION_GLOBAL_CAP = 2;
	public static final int UNDYING_CD = 18;
	public static final int UNDYING_INITIAL_CD = 5;
	public static final int UNDYING_DURATION = 5;

	private int shieldHp = INITIAL_SHIELD;
	private final ShieldPool boardShield = new ShieldPool(INITIAL_SHIELD);

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			int cap = chessShieldForStar(unit.star);
			boardShield.resetMax(cap);
			shieldHp = boardShield.hp();
			shieldBroken = false;
		}
	}

	@Override
	public ShieldPool shieldPool() {
		return chessUnit == null ? null : boardShield;
	}

	@Override
	public int defenseProc(Char attacker, int damage) {
		if (chessUnit == null || shieldBroken || damage <= 0 || !isChessOpponent(attacker)) {
			return super.defenseProc(attacker, damage);
		}
		if (Dungeon.level != null && Dungeon.level.distance(pos, attacker.pos) > 1) {
			boardShield.absorbRanged(damage);
		} else {
			boardShield.absorbMelee(damage, attacker);
		}
		shieldHp = boardShield.hp();
		if (boardShield.broken()) onShieldBreak(attacker);
		return 0;
	}
	private boolean shieldBroken = false;
	private boolean pauseOneTurn = false;
	private boolean blueFlameActive = false;
	private int undyingCd = UNDYING_INITIAL_CD;
	private int undyingTurns = 0;

	{

		spriteClass = Hell18Sprite.Knight.class;
		HP = HT = 90;
		defenseSkill = 0;
		EXP = 10;
		maxLvl = 30;
		properties.add(Property.DEMONIC);
	}

	@Override
	public int damageRoll() {
		return applyFury(Random.NormalIntRange(27, 36));
	}

	public int applyFury(int dmg) {
		if (undyingTurns > 0 && Random.Float() < 0.50f) {
			dmg = Math.round(dmg * 1.5f);
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.WARNING, "暴击!");
			}
		}
		return dmg;
	}

	@Override
	public int attackSkill(Char target) {
		return 42;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return shieldBroken ? 30 : 0;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + (shieldBroken ? Random.NormalIntRange(0, 8) : Random.NormalIntRange(5, 12));
	}

	@Override
	public float speed() {
		float sp = super.speed();
		if (undyingTurns > 0) sp *= 2f;
		return sp;
	}

	public int chessCooldownRemaining() { return undyingCd; }

	@Override
	protected boolean act() {
		if (chessUnit != null && !dueling) return super.act();
		if (pauseOneTurn) {
			pauseOneTurn = false;
			spend(TICK);
			return true;
		}
		if (undyingTurns > 0) {
			undyingTurns--;
		} else if (undyingCd > 0) {
			undyingCd--;
		}
		if (undyingTurns <= 0 && undyingCd <= 0 && !chessActiveBlocked() && state == HUNTING && enemy != null && enemy.isAlive()) {
			undyingTurns = UNDYING_DURATION;
			undyingCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, UNDYING_CD);
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEGATIVE, "超越死亡!");
			}
			spend(TICK);
			return true;
		}
		return super.act();
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (enemy == null || !enemy.isAlive()) return damage;

		if (enemy.buff(Burning.class) != null) {
			HT += 4;
			HP = Math.min(HT, HP + 4);
		}
		if (blueFlameActive) {
			int extraFire = Math.max(1, Math.round(damage * 0.25f));
			enemy.damage(extraFire, new Burning());
			if (enemy.isAlive()) {
				Buff.affect(enemy, Burning.class).reignite(enemy, 3f);
			}
		}
		return damage;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg <= 0) return;

		boolean mechanismKill = Hell18MobHelper.isMechanismKill(src);
		boolean isMagic = Hell18MobHelper.isMagical(src);

		// 物理伤害减免 30%
		if (!isMagic && !mechanismKill) {
			dmg = Math.max(1, Math.round(dmg * 0.70f));
		}

		// 盾牌吸收
		if (chessUnit == null && !shieldBroken && shieldHp > 0 && !mechanismKill) {
			int absorbed = Math.min(shieldHp, dmg);
			shieldHp -= absorbed;
			dmg -= absorbed;
			if (shieldHp <= 0) {
				onShieldBreak(src);
			}
			if (dmg <= 0) {
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.NEUTRAL, "盾-" + absorbed);
				}
				return;
			}
		}

		// 超越死亡：5 回合内非机制杀不可降至 4 以下
		if (undyingTurns > 0 && !mechanismKill && HP - dmg < 4) {
			int allowed = Math.max(0, HP - 4);
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.WARNING, "超越死亡");
			}
			if (allowed > 0) {
				super.damage(allowed, src);
			}
			return;
		}

		super.damage(dmg, src);
	}

	private void onShieldBreak(Object src) {
		shieldBroken = true;
		shieldHp = 0;
		pauseOneTurn = true;
		blueFlameActive = true;
		defenseSkill = 30;
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.NEGATIVE, "盾碎·蓝焰!");
		}
		if (chessUnit != null) {
			if (Dungeon.level != null) for (Mob target : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (isChessOpponent(target) && Dungeon.level.distance(pos, target.pos) <= 1) {
					Terror fear = Buff.affect(target, Terror.class, 2f);
					if (fear != null) fear.object = id();
				}
			}
			return;
		}
		if (src instanceof Char) {
			Char attacker = (Char) src;
			if (Dungeon.level != null && Dungeon.level.distance(pos, attacker.pos) <= 1 && attacker.isAlive()) {
				Buff.affect(attacker, Terror.class, 2f);
			}
			if (attacker == Dungeon.hero) {
				((Hero) attacker).spendAndNext(0f);
			}
		}
	}

	@Override
	public void die(Object cause) {
		if (chessUnit != null) {
			super.die(cause);
			return;
		}
		super.die(cause);
		if (Random.Float() < 0.0001f) {
			Dungeon.level.drop(new DeathNoteWand(), pos).sprite.drop();
		}
		if (Hell18MobHelper.dkShieldPotionDrops < SHIELD_POTION_GLOBAL_CAP) {
			float chance = Hell18MobHelper.dkKilled ? 0.15f : 0.50f;
			if (Random.Float() < chance) {
				Hell18MobHelper.dkShieldPotionDrops++;
				Dungeon.level.drop(new PotionOfShielding(), pos).sprite.drop();
			}
		}
		Hell18MobHelper.dkKilled = true;
	}

	@Override
	public String description() {
		return Messages.get(this, "desc")
				+ (shieldBroken ? "\n\n_护盾已碎裂：当前获得蓝色烈焰附魔。_" : "\n\n_当前护盾值：" + shieldHp + "/" + INITIAL_SHIELD + "_");
	}

	{
		immunities.add(Terror.class);
		immunities.add(Bleeding.class);
	}

	private static final String SHIELD_HP = "shield_hp";
	private static final String SHIELD_BROKEN = "shield_broken";
	private static final String PAUSE_TURN = "pause_turn";
	private static final String BLUE_FLAME = "blue_flame";
	private static final String UNDYING_CD_KEY = "undying_cd";
	private static final String UNDYING_TURNS_KEY = "undying_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (chessUnit != null) boardShield.store(bundle);
		bundle.put(SHIELD_HP, shieldHp);
		bundle.put(SHIELD_BROKEN, shieldBroken);
		bundle.put(PAUSE_TURN, pauseOneTurn);
		bundle.put(BLUE_FLAME, blueFlameActive);
		bundle.put(UNDYING_CD_KEY, undyingCd);
		bundle.put(UNDYING_TURNS_KEY, undyingTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		shieldHp = bundle.contains(SHIELD_HP) ? bundle.getInt(SHIELD_HP) : INITIAL_SHIELD;
		shieldBroken = bundle.contains(SHIELD_BROKEN) && bundle.getBoolean(SHIELD_BROKEN);
		pauseOneTurn = bundle.contains(PAUSE_TURN) && bundle.getBoolean(PAUSE_TURN);
		blueFlameActive = bundle.contains(BLUE_FLAME) && bundle.getBoolean(BLUE_FLAME);
		undyingCd = bundle.contains(UNDYING_CD_KEY) ? bundle.getInt(UNDYING_CD_KEY) : UNDYING_INITIAL_CD;
		undyingTurns = bundle.contains(UNDYING_TURNS_KEY) ? bundle.getInt(UNDYING_TURNS_KEY) : 0;
		if (chessUnit != null) boardShield.restore(bundle);
		defenseSkill = shieldBroken ? 30 : 0;
	}

	public boolean shieldBroken() { return shieldBroken; }
}
