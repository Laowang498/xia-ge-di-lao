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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.items.food.WraithShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 幽魂骑士（Wraith Knight）——地狱十八层新怪。
 * 种族：恶魔（Property.DEMONIC）；飞行、免魔、免气、免灵爆（没有灵魂）、免流血与中毒。
 */
public class WraithKnight extends Mob {

	public static final int GHOST_SLASH_CD = 6;
	public static final int INTANGIBLE_CD = 12;

	public static class GhostSlashDamage {}

	private int ghostSlashCd = 0;
	private int ghostSlashTurns = 0;
	private int intangibleCd = 0;
	private int intangibleTurns = 0;

	{

		spriteClass = Hell18Sprite.Phantom.class;
		HP = HT = 150;
		defenseSkill = 30;
		baseSpeed = 1f;
		EXP = 15;
		maxLvl = 30;
		flying = true;
		properties.add(Property.DEMONIC);

		immunities.add(Bleeding.class);
		immunities.add(Poison.class);
		immunities.add(ScrollOfPsionicBlast.class);
		for (Class<?> gas : Hell18MobHelper.GAS_IMMUNITIES) {
			immunities.add(gas);
		}
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(12, 25);
	}

	@Override
	public int attackSkill(Char target) {
		return 40;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	protected boolean act() {
		if (ghostSlashTurns > 0) ghostSlashTurns--;
		else if (ghostSlashCd > 0) ghostSlashCd--;

		if (intangibleTurns > 0) intangibleTurns--;
		else if (intangibleCd > 0) intangibleCd--;

		if (state == HUNTING && enemy != null && enemy.isAlive()) {
			if (ghostSlashTurns <= 0 && ghostSlashCd <= 0) {
				ghostSlashTurns = 3;
				ghostSlashCd = GHOST_SLASH_CD;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.NEUTRAL, "幽冥斩!");
				}
			} else if (intangibleTurns <= 0 && intangibleCd <= 0) {
				intangibleTurns = 3;
				intangibleCd = INTANGIBLE_CD;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.NEUTRAL, "无实体!");
				}
			}
		}
		return super.act();
	}

	@Override
	protected boolean getCloser(int target) {
		if (intangibleTurns > 0 && Dungeon.level != null) {
			// 无实体期间允许穿墙直线逼近
			int step = nextWallStep(target);
			if (step >= 0) {
				move(step);
				return true;
			}
		}
		return super.getCloser(target);
	}

	private int nextWallStep(int target) {
		int w = Dungeon.level.width();
		int cx = pos % w, cy = pos / w;
		int tx = target % w, ty = target / w;
		int dx = Integer.compare(tx, cx);
		int dy = Integer.compare(ty, cy);
		int next = (cy + dy) * w + (cx + dx);
		if (Dungeon.level.insideMap(next) && com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(next) == null) {
			return next;
		}
		return -1;
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (ghostSlashTurns > 0 && enemy != null && enemy.isAlive()) {
			ghostSlashTurns = 0;
			enemy.damage(damage, new GhostSlashDamage());
			if (enemy.isAlive()) {
				Buff.affect(enemy, Terror.class, 3f);
			}
			// 已通过魔法伤害结算，避免重复造成一次物理伤害
			return 0;
		}
		return damage;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (src instanceof ScrollOfPsionicBlast) {
			Hell18MobHelper.warnNoSoul(name());
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEUTRAL, "免疫(无灵魂)");
			}
			return;
		}
		if (Hell18MobHelper.isMagical(src)) {
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEUTRAL, "免疫");
			}
			return;
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		float chance = Hell18MobHelper.wraithKnightKilled ? 0.10f : 0.50f;
		if (Random.Float() < chance) {
			Dungeon.level.drop(new WraithShard(), pos).sprite.drop();
		}
		Hell18MobHelper.wraithKnightKilled = true;
	}

	private static final String GS_CD = "gs_cd";
	private static final String GS_TURNS = "gs_turns";
	private static final String INT_CD = "int_cd";
	private static final String INT_TURNS = "int_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GS_CD, ghostSlashCd);
		bundle.put(GS_TURNS, ghostSlashTurns);
		bundle.put(INT_CD, intangibleCd);
		bundle.put(INT_TURNS, intangibleTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		ghostSlashCd = bundle.getInt(GS_CD);
		ghostSlashTurns = bundle.getInt(GS_TURNS);
		intangibleCd = bundle.getInt(INT_CD);
		intangibleTurns = bundle.getInt(INT_TURNS);
	}

	public boolean ghostSlashing() { return ghostSlashTurns > 0; }
}
