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

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.ConfusionEye;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Hell18Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 革律翁（Geryon）——必定且仅出现在第 24 层深渊左侧的中立互动单位。
 */
public class Geryon extends Mob {

	public static final int FLIGHT_CD = 9;
	public static final int FLIGHT_INITIAL_CD = 3;
	public static final int FLIGHT_DURATION = 5;

	private boolean greeted = false;
	private boolean hostile = false;
	private boolean interacted = false;
	private int flightCd = FLIGHT_INITIAL_CD;
	private int flightTurns = 0;

	{

		spriteClass = Hell18Sprite.Ferryman.class;
		HP = HT = 135;
		defenseSkill = 25;
		EXP = 10;
		maxLvl = 30;
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
		properties.add(Property.DEMONIC);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(15, 23);
	}

	@Override
	public int attackSkill(Char target) {
		return 40;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	@Override
	public int defenseSkill(Char enemy) {
		int base = super.defenseSkill(enemy);
		if (flightTurns > 0) {
			return Math.round(base * 2.5f);
		}
		return base;
	}

	@Override
	protected boolean canAttack(Char enemy) {
		if (!hostile) return false;
		if (Dungeon.level == null) return false;
		if (Dungeon.level.adjacent(pos, enemy.pos)) return true;
		Ballistica atk = new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE);
		return atk.collisionPos == enemy.pos && Dungeon.level.distance(pos, enemy.pos) <= 5;
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (enemy != null && enemy.isAlive() && Dungeon.level != null && !Dungeon.level.adjacent(pos, enemy.pos)) {
			Buff.affect(enemy, Poison.class).set(Random.NormalIntRange(5, 10));
			enemy.damage(Random.NormalIntRange(10, 12), new Poison());
		}
		return damage;
	}

	@Override
	protected boolean getCloser(int target) {
		if (hostile && enemy != null && Dungeon.level != null && Dungeon.level.distance(pos, enemy.pos) <= 2) {
			return getFurther(target);
		}
		return super.getCloser(target);
	}

	@Override
	protected boolean act() {
		if (!greeted && Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			greeted = true;
			GLog.i("革律翁：嘿，冒险家快过来，说不定我这里有你想要的～");
		}
		if (!hostile) {
			spend(TICK);
			return true;
		}
		if (flightTurns > 0) {
			flightTurns--;
			flying = flightTurns > 0;
		} else if (flightCd > 0) {
			flightCd--;
		}
		if (flightTurns <= 0 && flightCd <= 0 && enemy != null && enemy.isAlive()) {
			flightTurns = FLIGHT_DURATION;
			flightCd = FLIGHT_CD;
			flying = true;
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.POSITIVE, "飞行!");
			}
		}
		return super.act();
	}

	@Override
	public boolean interact(Char c) {
		if (hostile || c != Dungeon.hero) return super.interact(c);
		if (interacted) return true;
		Hell18Sprite.showSpecial(this);
		Game.runOnRenderThread(() -> GameScene.show(new WndOptions(
				sprite(),
				"革律翁",
				"冒险家～想要什么都可以哟～都会满足你的。。\n（当前魅力可小幅提升交易成功率）",
				"1. 帮我跨过这个深渊",
				"2. 我需要一些装备提升",
				"3. 我需要一些应急物品"
		) {
			@Override
			protected void onSelect(int index) {
				handleChoice(index);
			}
		}));
		return true;
	}

	private void handleChoice(int index) {
		if (interacted || Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		interacted = true;

		if (index == 0) {
			// 运送到深渊对面右侧桥头/空地
			int dest = findRightSideDestination();
			if (dest >= 0 && Dungeon.level != null) {
				Dungeon.hero.pos = dest;
				Dungeon.hero.sprite.place(dest);
				Dungeon.level.occupyCell(Dungeon.hero);
				Dungeon.observe();
				GameScene.updateFog();
			}
			turnHostile();
			GLog.n("革律翁：用你的灵魂作为船票吧！");
			return;
		}

		float chance = Math.min(0.90f, 0.10f + 0.40f * (Math.max(0, CharmInteractions.points()) / 100f));
		if (Random.Float() < chance) {
			if (index == 1) {
				Dungeon.level.drop(new ScrollOfUpgrade(), Dungeon.hero.pos).sprite.drop();
				GLog.p("革律翁冷笑一声，将一卷升级卷轴扔给了你。");
			} else {
				Dungeon.level.drop(new PotionOfHealing(), Dungeon.hero.pos).sprite.drop();
				GLog.p("革律翁眯起眼，递来了一瓶治疗药水。");
			}
		} else {
			turnHostile();
			GLog.n("革律翁：贪婪的家伙，付出代价吧！");
		}
	}

	private void turnHostile() {
		hostile = true;
		alignment = Alignment.ENEMY;
		state = HUNTING;
		enemy = Dungeon.hero;
	}

	private int findRightSideDestination() {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int x0 = w / 2 - Hell18Level.ABYSS_WIDTH / 2;
		int x1 = x0 + Hell18Level.ABYSS_WIDTH - 1;
		int midY = h / 2;
		for (int x = x1 + 1; x < w - 1; x++) {
			for (int dy = 0; dy <= 2; dy++) {
				for (int sign : new int[]{1, -1}) {
					int y = midY + dy * sign;
					if (y < 1 || y >= h - 1) continue;
					int cell = y * w + x;
					if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && Actor.findChar(cell) == null) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (Hell18MobHelper.isMagical(src)) {
			dmg = Math.max(1, Math.round(dmg * 0.75f));
		}
		if (!hostile && src instanceof Char) {
			turnHostile();
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		if (Random.Float() < 0.10f) {
			Dungeon.level.drop(new ConfusionEye(), pos).sprite.drop();
		}
		if (!Dungeon.isChallenged(Challenges.NO_HERBALISM) && Random.Float() < 0.50f) {
			int count = Random.NormalIntRange(1, 3);
			for (int i = 0; i < count; i++) {
				Dungeon.level.drop(new Dewdrop(), pos).sprite.drop();
			}
		}
	}

	private static final String GREETED = "greeted";
	private static final String HOSTILE = "hostile";
	private static final String INTERACTED = "interacted";
	private static final String FL_CD = "flight_cd";
	private static final String FL_TURNS = "flight_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GREETED, greeted);
		bundle.put(HOSTILE, hostile);
		bundle.put(INTERACTED, interacted);
		bundle.put(FL_CD, flightCd);
		bundle.put(FL_TURNS, flightTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		greeted = bundle.getBoolean(GREETED);
		hostile = bundle.getBoolean(HOSTILE);
		interacted = bundle.getBoolean(INTERACTED);
		flightCd = bundle.contains(FL_CD) ? bundle.getInt(FL_CD) : FLIGHT_INITIAL_CD;
		flightTurns = bundle.getInt(FL_TURNS);
		flying = flightTurns > 0;
		if (hostile) {
			alignment = Alignment.ENEMY;
			state = HUNTING;
		}
	}
}
