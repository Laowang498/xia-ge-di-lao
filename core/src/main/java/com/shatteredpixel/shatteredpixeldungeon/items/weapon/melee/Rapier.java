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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Rapier extends MeleeWeapon {

	{
		image = ItemSpriteSheet.RAPIER;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.3f;

		tier = 1;

		bones = false;
	}

	@Override
	public int max(int lvl) {
		return  4*(tier+1) +    //8 base, down from 10
				lvl*(tier+1);   //scaling unchanged
	}

	@Override
	public int defenseFactor( Char owner ) {
		return 1;	//1 extra defence
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	//武技改造「疾步突刺」：朝目标地点移动（不耗费回合、不可穿墙），
	//落地后按优先级攻击范围内最近敌人，造成 6~12 点固定伤害（随武器等级提升）
	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//基础 6~12，每级 min+1 / max+2（原版武技成长风格）
		int minDmg = augment.damageFactor(6 + buffedLvl());
		int maxDmg = augment.damageFactor(12 + 2*buffedLvl());
		strideAbility(hero, target, minDmg, maxDmg, this);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(6 + buffedLvl()), augment.damageFactor(12 + 2*buffedLvl()));
		} else {
			return Messages.get(this, "typical_ability_desc", 6, 12);
		}
	}

	public String upgradeAbilityStat(int level){
		return augment.damageFactor(6 + level) + "-" + augment.damageFactor(12 + 2*level);
	}

	/** 疾步突刺：最大位移距离（需路径连通，不可穿墙） */
	public static final int STRIDE_RANGE = 4;

	/**
	 * 疾步突刺：朝目标地点移动（不耗费回合，不可穿墙），落地后按优先级攻击范围内最近敌人。
	 * 伤害为固定值（6~12 基础，随武器等级提升），必定命中；攻击本身消耗回合
	 * （液蕴机敏击破破绽的免费攻击在 attackDelay 中结算，可免回合）。
	 * 优先级：低血量(<50%)带破绽 > 低血量 > 高血量带破绽 > 其他，同级取最近。
	 */
	public static void strideAbility(Hero hero, Integer target, int minDmg, int maxDmg, MeleeWeapon wep){
		if (target == null){
			return;
		}

		if (hero.rooted){
			PixelScene.shake( 1, 1f );
			GLog.w(Messages.get(wep, "ability_target_range"));
			return;
		}

		if (target == hero.pos
				|| Dungeon.level.distance(hero.pos, target) > STRIDE_RANGE
				|| Dungeon.level.solid[target]
				|| Actor.findChar(target) != null
				|| !(Dungeon.level.passable[target] || (Dungeon.level.avoid[target] && hero.flying))){
			GLog.w(Messages.get(wep, "ability_target_range"));
			return;
		}

		//不可穿墙：从当前位置到目标地点必须存在可通行路径
		boolean[] passable = BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null);
		PathFinder.buildDistanceMap(hero.pos, passable);
		if (PathFinder.distance[target] == Integer.MAX_VALUE || PathFinder.distance[target] > STRIDE_RANGE){
			GLog.w(Messages.get(wep, "ability_target_wall"));
			return;
		}

		//落点攻击范围内必须有敌人（武技为位移+攻击组合技，防止白嫖位移）
		if (pickStrideTarget(hero, target) == null){
			GLog.w(Messages.get(wep, "ability_no_target"));
			return;
		}

		final int dest = target;

		hero.busy();
		Sample.INSTANCE.play(Assets.Sounds.MISS);

		//剑术大师「防守反击」：武技位移过程中免疫伤害并自动反弹
		SwordMasterFuncs.onFeintJump(hero);

		hero.sprite.jump(hero.pos, dest, 0, 0.1f, new Callback() {
			@Override
			public void call() {
				if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
					Door.leave( hero.pos );
				}
				//传奇天赋：大地苏醒（疾步突袭跳跃属于位移）
				EarthWakeTracker.onHeroDisplaced( hero.pos, dest );
				hero.pos = dest;
				Dungeon.level.occupyCell(hero);
				Dungeon.observe();
				//位移结束：移除防守反击位移格挡
				SwordMasterFuncs.onFeintLand(hero);

				hero.belongings.abilityWeapon = wep; //set this early so we can check canAttack
				Char enemy = pickStrideTarget(hero, hero.pos);

				if (enemy != null && hero.canAttack(enemy)) {
					hero.sprite.attack(enemy.pos, new Callback() {
						@Override
						public void call() {

							wep.beforeAbilityUsed(hero, enemy);
							AttackIndicator.target(enemy);
							//固定伤害 6~12（随武器等级提升），必定命中；multi=0 不叠加武器基础伤害
							int dmg = Random.NormalIntRange(minDmg, maxDmg);
							if (hero.attack(enemy, 0, dmg, Char.INFINITE_ACCURACY)) {
								Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
								if (!enemy.isAlive()) {
									MeleeWeapon.onAbilityKill(hero, enemy);
								}
							}
							Invisibility.dispel();
							//攻击消耗回合（免费回合天赋在此结算）
							hero.spendAndNext(hero.attackDelay());
							wep.afterAbilityUsed(hero);
						}
					});
				} else {
					//防御性兜底：落点目标已失效（理论上不会发生），退还充能；移动本身不消耗回合
					Charger charger = Buff.affect(hero, Charger.class);
					charger.partialCharge -= 1;
					while (charger.partialCharge < 0 && charger.charges > 0) {
						charger.charges--;
						charger.partialCharge++;
					}
					hero.belongings.abilityWeapon = null;
					updateQuickslot();
					GLog.w(Messages.get(Rapier.class, "ability_no_target"));
					hero.next();
				}
			}
		});
	}

	/**
	 * 选择疾步突刺的攻击目标（以 pos 为落点）：
	 * 优先级：低血量(<50%)带破绽(3) > 低血量(2) > 高血量带破绽(1) > 其他(0)；同级取最近。
	 */
	private static Char pickStrideTarget(Hero hero, int pos){
		Char best = null;
		int bestPriority = -1;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars().toArray(new Char[0])){
			if (ch == null || !ch.isAlive()) continue;
			if (ch == hero) continue;
			if (ch.alignment != Char.Alignment.ENEMY
					&& !(ch instanceof Mimic && ch.alignment == Char.Alignment.NEUTRAL)) continue;
			if (!Dungeon.level.adjacent(pos, ch.pos)) continue;
			int priority = stridePriority(ch);
			int dist = Dungeon.level.distance(pos, ch.pos);
			if (priority > bestPriority || (priority == bestPriority && dist < bestDist)){
				best = ch;
				bestPriority = priority;
				bestDist = dist;
			}
		}
		return best;
	}

	/** 疾步突刺目标优先级：低血量带破绽 3 / 低血量 2 / 高血量带破绽 1 / 其他 0 */
	private static int stridePriority(Char ch){
		boolean lowHP = ch.HP < ch.HT * 0.5f;
		boolean hasOpening = ch.buff(OpeningBuff.class) != null;
		if (lowHP && hasOpening) return 3;
		if (lowHP) return 2;
		if (hasOpening) return 1;
		return 0;
	}

	public static void lungeAbility(Hero hero, Integer target, float dmgMulti, int dmgBoost, MeleeWeapon wep){
		if (target == null){
			return;
		}

		Char enemy = Actor.findChar(target);
		//duelist can lunge out of her FOV, but this wastes the ability instead of cancelling if there is no target
		if (Dungeon.level.heroFOV[target]) {
			if (enemy == null || enemy == hero || hero.isCharmedBy(enemy)) {
				GLog.w(Messages.get(wep, "ability_no_target"));
				return;
			}
		}

		if (hero.rooted || Dungeon.level.distance(hero.pos, target) < 2
				|| Dungeon.level.distance(hero.pos, target)-1 > wep.reachFactor(hero)){
			GLog.w(Messages.get(wep, "ability_target_range"));
			if (hero.rooted) PixelScene.shake( 1, 1f );
			return;
		}

		int lungeCell = -1;
		for (int i : PathFinder.NEIGHBOURS8){
			if (Dungeon.level.distance(hero.pos+i, target) <= wep.reachFactor(hero)
					&& Actor.findChar(hero.pos+i) == null
					&& (Dungeon.level.passable[hero.pos+i] || (Dungeon.level.avoid[hero.pos+i] && hero.flying))){
				if (lungeCell == -1 || Dungeon.level.trueDistance(hero.pos + i, target) < Dungeon.level.trueDistance(lungeCell, target)){
					lungeCell = hero.pos + i;
				}
			}
		}

		if (lungeCell == -1){
			GLog.w(Messages.get(wep, "ability_target_range"));
			return;
		}

		final int dest = lungeCell;

		hero.busy();
		Sample.INSTANCE.play(Assets.Sounds.MISS);
		hero.sprite.jump(hero.pos, dest, 0, 0.1f, new Callback() {
			@Override
			public void call() {
				if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
					Door.leave( hero.pos );
				}
				//传奇天赋：大地苏醒（突刺跳跃属于位移）
				EarthWakeTracker.onHeroDisplaced( hero.pos, dest );
				hero.pos = dest;
				Dungeon.level.occupyCell(hero);
				Dungeon.observe();

				hero.belongings.abilityWeapon = wep; //set this early so we can check canAttack
				if (enemy != null && hero.canAttack(enemy)) {
					hero.sprite.attack(enemy.pos, new Callback() {
						@Override
						public void call() {

							wep.beforeAbilityUsed(hero, enemy);
							AttackIndicator.target(enemy);
							if (hero.attack(enemy, dmgMulti, dmgBoost, Char.INFINITE_ACCURACY)) {
								Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
								if (!enemy.isAlive()) {
									MeleeWeapon.onAbilityKill(hero, enemy);
								}
							}
							Invisibility.dispel();
							hero.spendAndNext(hero.attackDelay());
							wep.afterAbilityUsed(hero);
						}
					});
				} else {
					//spends charge but otherwise does not count as an ability use
					Charger charger = Buff.affect(hero, Charger.class);
					charger.partialCharge -= 1;
					while (charger.partialCharge < 0 && charger.charges > 0) {
						charger.charges--;
						charger.partialCharge++;
					}
					hero.belongings.abilityWeapon = null;
					updateQuickslot();
					GLog.w(Messages.get(Rapier.class, "ability_no_target"));
					hero.spendAndNext(1/hero.speed());
				}
			}
		});
	}
}
