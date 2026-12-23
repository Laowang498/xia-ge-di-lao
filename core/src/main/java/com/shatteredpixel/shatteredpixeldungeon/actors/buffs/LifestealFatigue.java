/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 吸血疲劳 + 全局吸血限制（仅对英雄/玩家生效，怪物与召唤物不受影响）。
 *
 * 规则：
 *  1) 饥饿（饥饿度 >= Hunger.HUNGRY）时，吸血效果降低 50%；
 *     极度饥饿（>= Hunger.STARVING）时才完全无法吸血；
 *  2) 在 20 回合的滚动窗口内，通过吸血累计治疗量 超过 自身最大生命值 ×120% 时，
 *     获得「吸血疲劳」20 回合，期间无法再吸血。
 *
 * 统一入口：
 *  所有英雄吸血治疗都应改为调用 LifestealFatigue.heal(target, amount)，
 *  由它统一处理「饥饿/疲劳拦截」与「吸血量统计」，并返回实际回复量。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class LifestealFatigue extends Buff {

	public static final int   WINDOW = 20;          // 统计窗口（回合）
	public static final int   FATIGUE_TURNS = 20;   // 疲劳持续（回合）
	public static final float THRESHOLD = 1.20f;    // 阈值：120% 最大生命
	//饥饿（>=300）但未极度饥饿（<450）时的吸血折扣
	public static final float HUNGRY_SCALE = 0.5f;

	// 始祖不朽斗篷（新效果，2026-10-19 用户口径）：
	//  ① 触发阈值 120% → **200%** 最大生命；
	//  ② 疲劳持续 20 → **10** 回合（减半）。
	public static final float ANCESTOR_THRESHOLD = 2.00f;

	/** 本局触发阈值：穿始祖不朽斗篷时 200%，否则 120%。 */
	public static float thresholdFor( Hero hero ) {
		return com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
				.wearingAncestor( hero ) ? ANCESTOR_THRESHOLD : THRESHOLD;
	}

	/** 本次疲劳应持续的回合数：穿始祖不朽斗篷时 10（减半），否则 20；
	 *  吸血蝙蝠·吸血鬼之牙：7/3 回合，与斗篷取更短者。 */
	public static int turnsFor( Hero hero ) {
		int base = com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
				.wearingAncestor( hero ) ? FATIGUE_TURNS / 2 : FATIGUE_TURNS;
		int fang = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.vampireFatigueTurns( hero );
		int turns = fang > 0 ? Math.min( base, fang ) : base;
		int gemRed = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects
				.bloodLifestealCdReduction( hero );
		return Math.max( 1, turns - gemRed );
	}

	// 剩余疲劳回合（>0 表示疲劳中，禁止吸血）
	private float fatigueLeft = 0f;
	// 本次疲劳的总回合（20 或始祖斗篷下的 10）：图标褪色比例按它算，随档保存
	private float fatigueMax = FATIGUE_TURNS;
	// 滚动窗口：每个槽位记录「对应回合」的吸血治疗量
	private float[] window = new float[WINDOW];
	private int idx = 0;

	@Override
	public boolean act() {
		if (fatigueLeft > 0f) {
			fatigueLeft--;
			if (fatigueLeft <= 0f) {
				fatigueLeft = 0f;
				GLog.i( "吸血疲劳消退，可以再次吸血了。" );
			}
			BuffIndicator.refreshHero();
		}
		// 推进滚动窗口：新回合对应槽位清零
		idx = (idx + 1) % WINDOW;
		window[idx] = 0f;
		spend( TICK );
		return true;
	}

	/** 当前是否禁止吸血：极度饥饿（>=450）或 疲劳中（仅英雄）。饥饿（>=300）只降效，见 heal()。 */
	public static boolean blocked( Char target ) {
		if (!(target instanceof Hero)) return false;
		Hero hero = (Hero) target;

		Hunger hunger = hero.buff( Hunger.class );
		if (hunger != null && hunger.isStarving()) return true;

		LifestealFatigue f = hero.buff( LifestealFatigue.class );
		return f != null && f.fatigueLeft > 0f;
	}

	/**
	 * 统一吸血治疗入口。
	 * - 英雄：极度饥饿/吸血疲劳 → 0；饥饿（>=300）→ 吸血量减半；并通过窗口统计累计吸血量；
	 * - 其他单位：按原逻辑直接治疗，不做限制。
	 * @return 本次实际通过吸血回复的血量（被限制时返回 0）
	 */
	public static int heal( Char target, int amount ) {
		if (amount <= 0 || !target.isAlive()) return 0;

		if (target instanceof Hero) {
			if (blocked( target )) return 0;
			Hero hero = (Hero) target;
			//饥饿（>=300）只降效：吸血量减半；极度饥饿（>=450）已在 blocked 里拦成 0
			Hunger hunger = hero.buff( Hunger.class );
			if (hunger != null && hunger.isHungry()) {
				amount = Math.max( 1, Math.round( amount * HUNGRY_SCALE ) );
			}
			int before = hero.HP;
			hero.heal( amount );
			int healed = Math.max( 0, hero.HP - before );
			int overflow = Math.max( 0, amount - healed );
			if (overflow > 0) {
				//吸血蝙蝠·血液屏障（2026-11-16）：溢出优先转血液护盾（上限15/30，持续到被打破）
				overflow = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.vampireBloodBarrierOverflow( hero, overflow );
			}
			if (overflow > 0) {
				//饮血剑·血宴变种（2026-11-04）：吸血溢出治疗转化为护盾（至多 10% 最大生命），返回剩余溢出
				overflow = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.bloodSwordOverflowToShield( hero, overflow );
			}
			if (overflow > 0) {
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
						.onOverheal( hero, overflow );
			}
			if (healed > 0) {
				record( hero, healed );
			}
			return healed;
		}

		target.heal( amount );
		return amount;
	}

	/** 累计吸血治疗量；窗口内累计超过阈值（默认 120%，穿始祖不朽斗篷为 200%）最大生命值则触发疲劳。 */
	private static void record( Hero hero, int healed ) {
		LifestealFatigue f = hero.buff( LifestealFatigue.class );
		if (f == null) {
			f = Buff.affect( hero, LifestealFatigue.class );
		}
		f.window[f.idx] += healed;

		float sum = 0f;
		for (float v : f.window) {
			sum += v;
		}
		if (sum > hero.HT * thresholdFor( hero )) {
			//持续时长按"当次装备"定格：穿始祖斗篷→10 回合（减半），否则 20 回合
			f.fatigueMax = turnsFor( hero );
			f.fatigueLeft = f.fatigueMax;
			for (int i = 0; i < WINDOW; i++) {
				f.window[i] = 0f;
			}
			BuffIndicator.refreshHero();
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.NEGATIVE, "吸血疲劳" );
			}
			GLog.w( "你短时间内吸入了过多生命，陷入吸血疲劳！" );
		}
	}

	@Override
	public int icon() {
		//专属图标（帧 114：血滴 + 横杠"暂时无法吸血"，2026-10-19 新增）；未疲劳时不显示
		return fatigueLeft > 0f ? BuffIndicator.LIFESTEAL_FATIGUE : BuffIndicator.NONE;
	}

	@Override
	public float iconFadePercent() {
		float max = fatigueMax > 0f ? fatigueMax : FATIGUE_TURNS;
		return Math.max(0f, (max - fatigueLeft) / max);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( (int) Math.ceil( fatigueLeft ) );
	}

	@Override
	public String toString() {
		return "吸血疲劳";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "短时间内通过吸血治疗了过多生命，暂时无法再吸血。剩余 " + (int) Math.ceil( fatigueLeft ) + " 回合。";
	}

	private static final String FATIGUE_LEFT = "fatigue_left";
	private static final String FATIGUE_MAX = "fatigue_max";
	private static final String WINDOW_DATA = "window";
	private static final String IDX = "idx";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FATIGUE_LEFT, fatigueLeft );
		bundle.put( FATIGUE_MAX, fatigueMax );
		bundle.put( WINDOW_DATA, window );
		bundle.put( IDX, idx );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		fatigueLeft = bundle.getFloat( FATIGUE_LEFT );
		//旧档无此键：按默认 20 回合兜底（与改动前口径一致）
		fatigueMax = bundle.contains( FATIGUE_MAX ) ? bundle.getFloat( FATIGUE_MAX ) : FATIGUE_TURNS;
		window = bundle.getFloatArray( WINDOW_DATA );
		if (window == null || window.length != WINDOW) {
			window = new float[WINDOW];
		}
		idx = bundle.getInt( IDX );
	}
}
