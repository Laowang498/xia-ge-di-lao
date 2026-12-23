/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「盘龙决」的武技实现（2026-11-09）。
 * 穿过目标一次、再穿回原点，两段伤害都在同一回合内结算；
 * 位移视作一次位移，仅上报 1 次「大地苏醒」。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.PanlongDragonFx;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public final class PanlongDecreeAbility {

	private PanlongDecreeAbility(){
		//工具类：禁止实例化
	}

	/**
	 * 盘龙决：选择 1 个近战范围内可见的敌人，穿过其造成一段伤害，
	 * 再穿回原点造成 50% 伤害；两段均在 1 回合内结算。
	 */
	public static void activate(Hero hero, Integer cell, MeleeWeapon wep){
		if (hero == null || cell == null || wep == null) return;
		if (!wep.isEquipped(hero)) return;

		if (hero.rooted){
			GLog.w("盘龙决：你被定身了，无法位移");
			return;
		}

		Char enemy = Actor.findChar(cell);
		if (enemy == null || enemy == hero || enemy.alignment != Char.Alignment.ENEMY){
			GLog.w("盘龙决：没有可选择的目标");
			return;
		}
		if (!Dungeon.level.heroFOV[cell]){
			GLog.w("盘龙决：目标不在视野内");
			return;
		}

		int reach = 1 + wep.reachFactor(hero);
		if (Dungeon.level.distance(hero.pos, cell) > reach){
			GLog.w("盘龙决：目标不在近战范围内");
			return;
		}
		if (!hero.canAttack(enemy)){
			GLog.w("盘龙决：无法攻击该目标");
			return;
		}

		final int landing = landingBehind(hero, enemy.pos);
		if (landing == -1){
			GLog.w("盘龙决：目标背后没有可落脚的位置");
			return;
		}

		final int origin = hero.pos;
		wep.beginTalentAbility(hero, enemy);

		hero.busy();
		//青龙穿云（2026-11-11 特效方案A）：起手盘绕一闪 + 两段穿身（大幅放慢后与位移同步）
		//2026-11-11 注：并行线曾改引用未定义的 PANLONG_ROAR（Assets 常量与音频文件均缺失，
		//阻断编译）——回退到已审定方案 A 的 PIERCE_SLASH；若确需龙吼音效，先补 Assets.Sounds
		//常量 + sounds/ 音频文件后再替换。
		Sample.INSTANCE.play(Assets.Sounds.PIERCE_SLASH);
		PanlongDragonFx.showCoil(origin);
		PanlongDragonFx.showDash(origin, landing);

		//两段位移时长与青龙飞行节奏同步（动画加速开启时减半，仅演出不影响机制）
		float jumpDur = SPDSettings.snowfieldAnimSpeed() ? 0.22f : 0.45f;
		hero.sprite.jump(origin, landing, 4f, jumpDur, new Callback() {
			@Override
			public void call() {
				enterCell(hero, landing);
				//位移只上报 1 次大地苏醒（回程不再上报）
				EarthWakeTracker.onHeroDisplaced(origin, landing);

				strike(hero, wep, enemy, 1f);

				PanlongDragonFx.showDash(landing, origin);
				hero.sprite.jump(landing, origin, 4f, jumpDur, new Callback() {
					@Override
					public void call() {
						enterCell(hero, origin);
						if (enemy.isAlive()
								&& Dungeon.level.distance(hero.pos, enemy.pos) <= 1 + wep.reachFactor(hero)){
							strike(hero, wep, enemy, 0.5f);
						}
						Invisibility.dispel();
						hero.spendAndNext(hero.attackDelay());
						wep.endTalentAbility(hero);
					}
				});
			}
		});
	}

	/** 一次命中：固定伤害（可暴击、可触发攻击命中类效果），multi=0 不叠武器基础伤害。 */
	private static void strike(Hero hero, MeleeWeapon wep, Char enemy, float multiplier){
		if (!enemy.isAlive()) return;
		AttackIndicator.target(enemy);
		int dmg = rollDamage(hero, wep, multiplier);
		if (hero.attack(enemy, 0, dmg, Char.INFINITE_ACCURACY)){
			PanlongDragonFx.showImpact(enemy.pos);
			//2026-11-11：回退并行线未完成的 PANLONG_HIT（常量缺失）→ 已审定的 HIT_STRONG
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
			if (!enemy.isAlive()){
				MeleeWeapon.onAbilityKill(hero, enemy);
			}
		}
	}

	/**
	 * 伤害：最小 = 3 + floor(总等级 × 0.5)，最大 = 8 + round(最大攻击力 × 15%) + 总等级。
	 * 总等级 = 携带的 3 阶及以下、可升级近战武器等级之和（排除成长类）。
	 */
	private static int rollDamage(Hero hero, MeleeWeapon wep, float multiplier){
		int levels = LegendTalentFuncs.carriedTierLe3WeaponLevelSum();
		int min = 3 + (int)Math.floor(levels * 0.5f);
		int max = 8 + levels;

		int[] range = AttackPower.range(wep, hero, AttackPower.Scope.MELEE);
		if (range != null){
			max += Math.round(range[1] * 0.15f);
		}
		if (max < min) max = min;

		int dmg = Random.NormalIntRange(min, max);
		if (multiplier != 1f){
			dmg = Math.max(1, Math.round(dmg * multiplier));
		}
		return dmg;
	}

	/**
	 * 目标背后一格（英雄→目标方向的延长线）作为穿出落点。
	 * 越界/实心/悬崖/不可通行/已被占用时返回 -1（技能不可用，不扣充能）。
	 */
	private static int landingBehind(Hero hero, int target){
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int fx = hero.pos % w, fy = hero.pos / w;
		int tx = target % w, ty = target / w;
		int dx = Integer.signum(tx - fx);
		int dy = Integer.signum(ty - fy);
		if (dx == 0 && dy == 0) return -1;

		int lx = tx + dx, ly = ty + dy;
		if (lx < 0 || lx >= w || ly < 0 || ly >= h) return -1;

		int landing = ly * w + lx;
		if (Dungeon.level.solid[landing] || Dungeon.level.pit[landing]) return -1;
		if (Dungeon.level.map[landing] == Terrain.CHASM) return -1;
		if (!Dungeon.level.passable[landing]
				&& !(Dungeon.level.avoid[landing] && hero.flying)) return -1;
		if (Actor.findChar(landing) != null) return -1;
		return landing;
	}

	private static void enterCell(Hero hero, int cell){
		if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR){
			Door.leave(hero.pos);
		}
		hero.pos = cell;
		Dungeon.level.occupyCell(hero);
		Dungeon.observe();
		GameScene.updateFog();
	}
}
