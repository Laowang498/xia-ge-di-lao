/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 10: 余震；batch 11 改版).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * 余震（改版）：受击反击。
 * 被敌方单位攻击受到伤害后：防御提升 50% 并在 6 回合内线性衰减（每回合 -1/6，第 6 回合末归零，见 Hero.drRoll），
 * 下回合自动释放：对周围 1 格（3×3）内敌人造成 最大防御值×1.5 的物理伤害，
 * 之后进入 60 回合冷却。冷却期间受击不触发（也不刷新防御加成）。
 */
public class AftershockCharge extends Buff {

	/** 释放后的冷却回合数。 */
	public static final int COOLDOWN_TURNS = 60;
	/** 反击范围半径（1 = 3×3）。 */
	public static final int RADIUS = 1;
	/** 防御加成持续回合数（受击后从满值线性衰减到 0）。 */
	public static final int DEF_TURNS = 6;
	/** 防御加成满值比例（+50%）。 */
	public static final float DEF_BONUS = 0.5f;

	{
		revivePersists = true;
	}

	/** 是否处于"受击待释放"状态（下回合自动反击）。 */
	private boolean armed = false;
	/** 释放后的冷却剩余回合。 */
	private int cooldown = 0;
	/** 防御加成剩余回合（>0 时按剩余比例生效）。 */
	private int defLeft = 0;

	public boolean isArmed() {
		return armed;
	}

	public int cooldownLeft() {
		return cooldown;
	}

	/** 当前防御加成比例（受击后 6 回合内线性衰减；冷却/平时为 0）。 */
	public float defenseBonus() {
		if (defLeft <= 0) return 0f;
		return DEF_BONUS * defLeft / DEF_TURNS;
	}

	/**
	 * 受到敌方单位攻击实际掉血后（由 LegendTalentFuncs.onHeroDamaged 调用）：
	 * 进入待释放状态、防御加成刷新为满值并开始 6 回合衰减，播放预告粒子。冷却中或已待释放时忽略。
	 */
	public void onDamaged() {
		if (cooldown > 0 || armed) return;
		armed = true;
		defLeft = DEF_TURNS;
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.WARNING, "余震");
		}
		showPrepareRange();
		GLog.w("余震：你受到伤害，防御提升 50%（6 回合内逐渐衰减，下回合反击）");
		BuffIndicator.refreshHero();
	}

	/** 是否处于蓄力（待释放）状态（供 Hero.drRoll 等判定）。 */
	public boolean isCharging() {
		return armed;
	}

	/** 受到近战攻击时蓄力（Hero.defenseProc 调用；与 onDamaged 同逻辑）。 */
	public void onMeleeHit() {
		onDamaged();
	}

	/**
	 * 公开释放（休息/跳过回合可提前释放）。
	 * early 参数为调用方语义预留（true=提前释放、false=常规），当前行为一致。
	 */
	public void release( boolean early ) {
		if (armed) {
			release();
		}
	}

	@Override
	public boolean act() {
		if (cooldown > 0) {
			cooldown--;
			BuffIndicator.refreshHero();
		}
		if (defLeft > 0) {
			defLeft--;
			BuffIndicator.refreshHero();
		}
		if (armed) {
			release();
		}
		spend(TICK);
		return true;
	}

	/** 预告：3×3 范围可见格尘土微扬（地面松动前兆）。 */
	private void showPrepareRange() {
		if (Dungeon.level == null || target == null) return;
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int cx = target.pos % width;
		int cy = target.pos / width;
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dy = -RADIUS; dy <= RADIUS; dy++) {
				int nx = cx + dx;
				int ny = cy + dy;
				if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
				int c = ny * width + nx;
				if (c != target.pos && Dungeon.level.heroFOV[c]) {
					CellEmitter.center(c).burst(Speck.factory(Speck.DUST), 1);
				}
			}
		}
	}

	/** 释放：对周围 1 格内敌人造成 最大防御值×1.5 物理伤害，随后进入冷却。 */
	private void release() {
		armed = false;
		cooldown = COOLDOWN_TURNS;

		if (!(target instanceof Hero) || Dungeon.level == null) {
			BuffIndicator.refreshHero();
			return;
		}
		Hero hero = (Hero) target;

		//伤害 = 最大防御值（drRoll 最大值版）×1.5，至少 1
		int dmg = Math.max(1, Math.round(hero.drMaxValue() * 1.5f));

		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int cx = hero.pos % width;
		int cy = hero.pos / width;
		boolean hitAny = false;
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dy = -RADIUS; dy <= RADIUS; dy++) {
				int nx = cx + dx;
				int ny = cy + dy;
				if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
				int c = ny * width + nx;
				Char ch = Actor.findChar(c);
				//敌人死亡/离图后不生效（逐格实时校验）
				if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY && ch != hero) {
					ch.damageFromPhysicalAttack(dmg, hero);
					if (ch.sprite != null) {
						ch.sprite.centerEmitter().burst(Speck.factory(Speck.ROCK), 4);
					}
					hitAny = true;
				}
			}
		}

		//尘爆 + 屏幕震动 + 音效
		if (hero.sprite != null) {
			CellEmitter.center(hero.pos).burst(Speck.factory(Speck.DUST), 8);
			hero.sprite.operate(hero.pos);
		}
		PixelScene.shake(4, 0.3f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);

		if (hitAny) {
			GLog.p("余震：大地震动，范围内的敌人受到 " + dmg + " 点物理伤害（冷却 " + COOLDOWN_TURNS + " 回合）");
		} else {
			GLog.i("余震：大地震动，但范围内没有敌人（冷却 " + COOLDOWN_TURNS + " 回合）");
		}
		BuffIndicator.refreshHero();
	}

	@Override
	public int icon() {
		return BuffIndicator.AFTERSHOCK;
	}

	@Override
	public void tintIcon(Image icon) {
		if (armed) {
			//待释放：亮岩灰橙
			icon.hardlight(0.95f, 0.7f, 0.35f);
		} else if (cooldown > 0) {
			//冷却中：变暗
			icon.hardlight(0.4f, 0.4f, 0.4f);
		} else {
			//待机：岩灰
			icon.hardlight(0.55f, 0.5f, 0.45f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (armed) {
			return "!";
		} else if (cooldown > 0) {
			return Integer.toString(cooldown);
		}
		return "";
	}

	@Override
	public String toString() {
		return "余震";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (armed) {
			return "已触发：防御提升 50%（6 回合内逐渐衰减），下回合对周围敌人释放余震反击";
		} else if (cooldown > 0) {
			return "冷却中：剩余 " + cooldown + " 回合（冷却期间受击不触发）";
		}
		return "待机：被敌方单位攻击受到伤害后，防御提升 50%（6 回合内逐渐衰减），下回合反击";
	}

	private static final String ARMED    = "armed";
	private static final String COOLDOWN = "cooldown";
	private static final String DEF_LEFT = "def_left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ARMED, armed);
		bundle.put(COOLDOWN, cooldown);
		bundle.put(DEF_LEFT, defLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档兼容：armed 键不存在时按未触发处理；cooldown 键沿用旧名；defLeft 缺省 0（旧行为无衰减期）
		armed = bundle.contains(ARMED) && bundle.getBoolean(ARMED);
		cooldown = bundle.contains(COOLDOWN) ? bundle.getInt(COOLDOWN) : 0;
		defLeft = bundle.contains(DEF_LEFT) ? bundle.getInt(DEF_LEFT) : 0;
	}
}