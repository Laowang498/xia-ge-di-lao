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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.BloodDew;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;

/**
 * 三头犬（Cerberus）——地狱十八层替换撕裂恶魔（RipperDemon）。
 * 血量 120、攻击 6~13 × 存活头颅数、防御 0~8、命中 38、闪避 40、移速 2、经验 15、火抗 50%。
 */
public class Cerberus extends Mob {

	public static final int HEAL_DROP_GLOBAL_CAP = 4;
	public static final int WEAPON_DROP_GLOBAL_CAP = 2;
	public static final int FIREBALL_CD = 11;
	public static final int FIREBALL_INITIAL_CD = 6;

	private int heads = 3;
	private int fireballCd = FIREBALL_INITIAL_CD;
	private int fireballTarget = -1;
	// 疯狂寻肉（同僵尸狗）：不受攻击中断/贴脸限制；打断蓄力火球；400饥饿以上肉类需2回合食用
	private int meatCell = -1;
	private int eatTurnsLeft = 0;

	{

		spriteClass = Hell18Sprite.Hound.class;
		HP = HT = 120;
		defenseSkill = 40;
		baseSpeed = 2f;
		EXP = 15;
		maxLvl = 30;
		properties.add(Property.DEMONIC);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(6, 13);
	}

	@Override
	public int attackSkill(Char target) {
		return 38;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 8);
	}

	public int chessCooldownRemaining() { return fireballCd; }

	@Override
	protected boolean act() {
		if (chessUnit != null && !dueling) return super.act();
		// 疯狂寻肉优先（打断凝聚火球技能）
		if (chessUnit == null && meatSeekAllowed()) {
			if (eatTurnsLeft > 0) {
				if (meatCell < 0 || !cellHasMeat(meatCell) || pos != meatCell) {
					eatTurnsLeft = 0;
					meatCell = -1;
				} else {
					fireballTarget = -1;
					eatTurnsLeft--;
					if (eatTurnsLeft <= 0) {
						finishEatingMeat(meatCell);
						meatCell = -1;
					} else if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.NEUTRAL, "进食中...");
					}
					spend(TICK);
					return true;
				}
			}
			int found = (meatCell >= 0 && cellHasMeat(meatCell) && Dungeon.level != null && Dungeon.level.passable[meatCell])
					? meatCell : findMeatCell();
			if (found >= 0) {
				meatCell = found;
				if (fireballTarget >= 0) {
					fireballTarget = -1;
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.NEUTRAL, "技能打断!");
					}
				}
				if (pos == meatCell) {
					Item meat = findFirstMeat(meatCell);
					if (meat instanceof Food && ((Food) meat).energy >= 400f) {
						eatTurnsLeft = 1; // 本回合为第1回合，下回合完成食用并回血
						if (sprite != null && sprite.visible) {
							sprite.showStatus(CharSprite.NEUTRAL, "进食中...");
						}
						spend(TICK);
						return true;
					} else {
						finishEatingMeat(meatCell);
						meatCell = -1;
						spend(1 / speed());
						return true;
					}
				} else {
					target = meatCell;
					int oldPos = pos;
					if (getCloser(meatCell)) {
						spend(1 / speed());
						return moveSprite(oldPos, pos);
					} else {
						meatCell = -1;
					}
				}
			} else {
				meatCell = -1;
			}
		} else {
			meatCell = -1;
			eatTurnsLeft = 0;
		}

		// 若上一回合已凝聚火球，本回合发射弹道
		if (chessActiveBlocked()) fireballTarget = -1;
		if (fireballTarget >= 0) {
			int tgt = fireballTarget;
			fireballTarget = -1;
			fireballCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, FIREBALL_CD);
			launchFireball(tgt);
			spend(attackDelay());
			return true;
		}
		if (fireballCd > 0) fireballCd--;

		if (fireballCd <= 0 && !chessActiveBlocked() && state == HUNTING && enemy != null && enemy.isAlive()
				&& Dungeon.level != null && Dungeon.level.distance(pos, enemy.pos) <= 6) {
			fireballTarget = enemy.pos;
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.WARNING, "凝聚火球!");
			}
			spend(TICK);
			return true;
		}
		return super.act();
	}

	@Override
	protected boolean doAttack(Char enemy) {
		// 每个存活头颅各攻击一次，可攻击周围不同敌对目标
		if (sprite instanceof Hell18Sprite.Hound && sprite.visible) {
			((Hell18Sprite.Hound) sprite).bite(enemy.pos);
		}
		ArrayList<Char> targets = findHeadTargets(enemy);
		for (int i = 0; i < heads; i++) {
			Char t = targets.isEmpty() ? enemy : targets.get(i % targets.size());
			if (t != null && t.isAlive()) {
				attack(t);
			}
		}
		spend(attackDelay());
		return true;
	}

	private ArrayList<Char> findHeadTargets(Char primary) {
		ArrayList<Char> list = new ArrayList<>();
		if (primary != null && primary.isAlive()) list.add(primary);
		if (Dungeon.level == null) return list;
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = pos + off;
			Char ch = Actor.findChar(c);
			if (ch != null && ch != this && ch != primary && (chessUnit == null || isChessOpponent(ch)) && ch.isAlive() && ch.alignment != alignment) {
				list.add(ch);
			}
		}
		return list;
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (enemy == null) return damage;
		if (enemy.buff(Bleeding.class) != null && damage > 0) {
			int heal = Math.max(1, Math.round(damage * 0.25f));
			HP = Math.min(HT, HP + heal);
		}
		if (enemy.isAlive() && Random.Float() < 0.35f) {
			Buff.affect(enemy, Bleeding.class).set(6f);
		}
		return damage;
	}

	private void launchFireball(int targetCell) {
		if (Dungeon.level == null) return;
		Ballistica b = new Ballistica(pos, targetCell, Ballistica.PROJECTILE);
		int impact = b.collisionPos;
		if (sprite instanceof Hell18Sprite.Hound && sprite.visible) {
			((Hell18Sprite.Hound) sprite).launch(impact);
		}
		int mainDmg;
		int splashRadius = 1;
		if (chessUnit != null) {
			int star = Math.max(1, Math.min(3, chessUnit.star));
			mainDmg = star >= 3 ? 80 : star == 2 ? Random.NormalIntRange(25, 30) : Random.NormalIntRange(15, 25);
			if (star >= 3) splashRadius = 2;
		} else {
			mainDmg = Random.NormalIntRange(10, 20) + 5 * heads;
		}

		Char center = Actor.findChar(impact);
		if (center != null && center.isAlive() && (chessUnit == null || isChessOpponent(center))) {
			dealChessSkillDamage(center, mainDmg, new Burning(), false);
			if (center.isAlive()) {
				Buff.affect(center, Burning.class).reignite(center, 5f);
			}
		}
		int splashDmg = Math.max(1, Math.round(mainDmg * 0.50f));
		int w = Dungeon.level.width();
		int ix = impact % w, iy = impact / w;
		for (int dy = -splashRadius; dy <= splashRadius; dy++) {
			for (int dx = -splashRadius; dx <= splashRadius; dx++) {
				if (dx == 0 && dy == 0) continue;
				int nx = ix + dx, ny = iy + dy;
				if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) continue;
				int c = ny * w + nx;
				if (!Dungeon.level.insideMap(c)) continue;
				Char ch = Actor.findChar(c);
				if (ch != null && ch.isAlive() && ch != this) {
					dealChessSkillDamage(ch, splashDmg, new Burning(), false);
				}
				if (!Dungeon.level.solid[c]) {
					GameScene.add(Blob.seed(c, 5, Fire.class));
				}
			}
		}
		if (!Dungeon.level.solid[impact]) {
			GameScene.add(Blob.seed(impact, 5, Fire.class));
		}
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg <= 0) return;
		if (Hell18MobHelper.isFire(src)) {
			dmg = Math.max(1, Math.round(dmg * 0.50f));
		}
		if (HP - dmg <= 0 && heads > 1 && !Hell18MobHelper.isMechanismKill(src)) {
			heads--;
			HT = Math.max(1, Math.round(HT * 0.70f));
			HP = HT;
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.WARNING, "断首! 剩" + heads + "头");
			}
			return;
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		if (chessUnit != null) {
			super.die(cause);
			return;
		}
		super.die(cause);
		if (Hell18MobHelper.cerberusHealDrops < HEAL_DROP_GLOBAL_CAP) {
			float chance = Hell18MobHelper.cerberusKilled ? 0.15f : 0.50f;
			if (Random.Float() < chance) {
				Hell18MobHelper.cerberusHealDrops++;
				if (Dungeon.isChallenged(Challenges.NO_HEALING)) {
					Dungeon.level.drop(new BloodDew(), pos).sprite.drop();
				} else {
					Dungeon.level.drop(new PotionOfHealing(), pos).sprite.drop();
				}
			}
		}
		if (Hell18MobHelper.cerberusWeaponDrops < WEAPON_DROP_GLOBAL_CAP) {
			float chance = Hell18MobHelper.cerberusKilled ? 0.20f : 0.40f;
			if (Random.Float() < chance) {
				Hell18MobHelper.cerberusWeaponDrops++;
				Dungeon.level.drop(Generator.randomWeapon(Random.IntRange(4, 5)), pos).sprite.drop();
			}
		}
		Hell18MobHelper.cerberusKilled = true;
	}

	private boolean meatSeekAllowed() {
		if (alignment != Alignment.ENEMY || Dungeon.level == null) return false;
		if (state == SLEEPING || state == FLEEING || state == PASSIVE) return false;
		if (buff(Sleep.class) != null || buff(MagicalSleep.class) != null) return false;
		if (buff(Roots.class) != null || buff(Amok.class) != null || buff(Charm.class) != null) return false;
		return true;
	}

	private int findMeatCell() {
		if (fieldOfView == null || Dungeon.level == null || Dungeon.level.heaps == null) return -1;
		SparseArray<Heap> heaps = Dungeon.level.heaps;
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int cell : heaps.keyArray()) {
			Heap heap = heaps.get(cell, null);
			if (heap == null || heap.type != Heap.Type.HEAP) continue;
			if (!cellHasMeat(cell)) continue;
			if (cell < 0 || cell >= fieldOfView.length || !fieldOfView[cell]) continue;
			if (!Dungeon.level.passable[cell]) continue;
			int dist = Dungeon.level.distance(pos, cell);
			if (dist < bestDist) {
				bestDist = dist;
				best = cell;
			}
		}
		return best;
	}

	private boolean cellHasMeat(int cell) {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return false;
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null || heap.type != Heap.Type.HEAP || heap.items == null) return false;
		for (Item item : heap.items) {
			if (NaturalZombie.isMeatFood(item)) return true;
		}
		return false;
	}

	private Item findFirstMeat(int cell) {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return null;
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null || heap.items == null) return null;
		for (Item item : heap.items) {
			if (NaturalZombie.isMeatFood(item)) return item;
		}
		return null;
	}

	private void finishEatingMeat(int cell) {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return;
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null || heap.items == null) return;
		Item meat = findFirstMeat(cell);
		if (meat == null) return;
		heap.items.remove(meat);
		heap.items.addFirst(meat);
		heap.pickUp();
		int healed = Math.min(30, HT - HP);
		HP += healed;
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.POSITIVE, "+" + healed);
		}
		if (Dungeon.level.heroFOV[pos]) {
			CellEmitter.get(pos).burst(Speck.factory(Speck.HEALING), 6);
			Sample.INSTANCE.play(Assets.Sounds.EAT);
		}
	}

	private static final String HEADS = "heads";
	private static final String FB_CD = "fireball_cd";
	private static final String FB_TGT = "fireball_target";
	private static final String MEAT_CELL = "cerb_meat_cell";
	private static final String EAT_TURNS = "cerb_eat_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HEADS, heads);
		bundle.put(FB_CD, fireballCd);
		bundle.put(FB_TGT, fireballTarget);
		bundle.put(MEAT_CELL, meatCell);
		bundle.put(EAT_TURNS, eatTurnsLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		heads = bundle.contains(HEADS) ? Math.max(1, bundle.getInt(HEADS)) : 3;
		fireballCd = bundle.contains(FB_CD) ? bundle.getInt(FB_CD) : FIREBALL_INITIAL_CD;
		fireballTarget = bundle.contains(FB_TGT) ? bundle.getInt(FB_TGT) : -1;
		meatCell = bundle.contains(MEAT_CELL) ? bundle.getInt(MEAT_CELL) : -1;
		eatTurnsLeft = bundle.contains(EAT_TURNS) ? bundle.getInt(EAT_TURNS) : 0;
	}

	public int heads() { return heads; }

	public int fireballTarget() { return fireballTarget; }
}
