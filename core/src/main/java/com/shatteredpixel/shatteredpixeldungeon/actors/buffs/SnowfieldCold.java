/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原严寒（SnowfieldCold）——雪原层（{@link SnowfieldLevel}）的"无护甲即冻伤"环境效果（需求 N1，2026-10-17）。
 *
 * 口径：
 *  - 仅当处于雪原层、且英雄**未装备护甲**（belongings.armor == null）时生效；
 *  - 每回合施加"冻伤"（{@link Chill}，中文名"冻伤"，见 actors_zh.properties:194），冻伤最多累计 5 回合；
 *  - 累计到 5 后改为施加"冰冻"（{@link Frost}）1 回合，并把冻伤清零（冻结期间 Chill 因免疫无法附着 →
 *    自然"重新累计"）；
 *  - 离开雪原层 / 不再是英雄身上的状态 → 自行失效（同 记忆179 的"异层自检 detach"范式）。
 *
 * ★关键实现决策（已核实源码，务必先读）：
 *
 * 1) 需求原文写的是"读 Chill 剩余时长，< 5 则 Buff.affect(hero, Chill.class, 1f)"。
 *    但核实后**该写法无法累计**，故本类改用等价且正确的写法：
 *      · Buff.affect(Char, Class, float)（actors/buffs/Buff.java:209-213）对**已存在**的 Buff 只做
 *        `spend(duration)`——即把该 Buff 的 Actor.time 往后推 duration；而它的 cooldown = time - now
 *        （actors/Actor.java:90-92），now 每回合也会 +1 → 净效果 **cooldown 恒定不变**；
 *      · 更要命的是 Chill/Frost 都是 FlavourBuff，其 act() 只做 `detach()`（actors/buffs/FlavourBuff.java:29-33）
 *        ——它们不是"每回合递减"，而是"到点触发一次即自我 detach"，剩余时长完全由 cooldown() 表示；
 *      · 于是每回合 affect(Chill, 1f) 会让 Chill 的剩余时长**恒为 1**，永远到不了 5 → 冰冻永不触发。
 *    改用 Buff.prolong(hero, Chill.class, exposure)（actors/buffs/Buff.java:215-220）把 Chill 的
 *    Actor.time 直接钉到 `now + exposure`，从而让"冻伤剩余时长"真实反映累计回合数（1→2→3→4→5）。
 *    另外：冰冻结束（Frost.detach）在冰面上会白送 5 回合 Chill（Frost.java:107-113），只延长不削减会破坏
 *    "清零后重新累计"的口径，故累计值不足时延长、过多时用 FlavourBuff.reduceCooldownBy 削减
 *    （详见 pinChill 的注释）。
 *
 * 2) Buff.affect 的 duration 参数会乘上 target.resist(...)（Buff.java:209-213），故天赋/装备的抗性会
 *    缩短每回合实际叠上的冻伤——这是既有框架语义，保留。
 *
 * 3) 类型取 buffType.NEUTRAL（默认）：真正的负面效果由 Chill/Frost 自身（它们 type=NEGATIVE）承担，
 *    本类只做"节拍器"。若也标成 NEGATIVE，会额外触发一堆"英雄获得负面状态"的钩子
 *    （actors/Char.java:2588-2610：大力士无畏加护盾 / 亡灵恶性传播 / 传奇净化等），造成与 Chill/Frost
 *    重复结算，且可能被"净化/负面免疫"整条拦掉而使机制失效。
 *
 * 4) 不显示独立图标：icon() 默认 BuffIndicator.NONE，状态栏会跳过 NONE 不显示（ui/BuffIndicator.java:240），
 *    避免与 Chill/Frost 的"冰霜"图标重复显示。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.watabou.utils.Bundle;

public class SnowfieldCold extends Buff {

	/** 冻伤累计上限：达到该值即转为 1 回合冰冻（需求 N1）。 */
	public static final int MAX_CHILL = 5;

	/** 已累计的"无护甲暴露"回合数（1 ~ MAX_CHILL）；存档保留。 */
	private int exposure = 0;

	private static final String EXPOSURE = "exposure";

	@Override
	public boolean act() {
		//离开雪原层或不再是英雄身上的状态 → 本 Buff 作废（依据：记忆179 的"演出/环境 Buff 异层自检 detach"范式）
		if (!(Dungeon.level instanceof SnowfieldLevel) || target != Dungeon.hero) {
			detach();
			return true;
		}

		if (target.isAlive() && Dungeon.hero.belongings.armor == null) {
			//未装备护甲：每回合叠 1 回合冻伤
			exposure++;
			if (exposure < MAX_CHILL) {
				pinChill( exposure );
			} else {
				//累计满 5：施加冰冻 1 回合，并把冻伤清零后重新累计
				Buff.affect( target, Frost.class, 1f );
				//Frost.attachTo 自身会 detach Chill（actors/buffs/Frost.java:52-58），此处再显式清一次以明确"清零"语义
				Buff.detach( target, Chill.class );
				exposure = 0;
			}
		} else {
			//有护甲 / 已阵亡：不叠冻伤，累计归零（已有的 Chill 自行按原机制衰减）
			exposure = 0;
		}

		spend( TICK );
		return true;
	}

	/**
	 * 把冻伤（{@link Chill}）的剩余时长**精确**钉到指定回合数（本类的累计值）。
	 *
	 * - 不足则延长：Buff.prolong(...)（actors/buffs/Buff.java:215-220，内部以 postpone 把 Actor.time 推到 now+duration）；
	 * - 过多则削减：FlavourBuff.reduceCooldownBy(...)（actors/buffs/FlavourBuff.java:54-58）。
	 *   为什么必须能削减：Frost.detach() 有一条原版规则——解冻时若目标站在水/冰上，会再补 5 回合 Chill
	 *   （actors/buffs/Frost.java:107-113）。雪原本层"全是冰"（water[] 为真），于是每次冰冻结束都会白送 5 回合冻伤；
	 *   若只延长不削减，英雄会长期滞留 5 回合冻伤 → 每 5 回合被再次冰冻（近似永久减速+周期性冰冻），
	 *   与需求"把冻伤清零、之后重新累计"不符。削减后 Chill 的显示值与减速程度严格等于累计回合数（1→2→3→4→5）。
	 *
	 * 副作用说明：雪原层无护甲时，来自其它来源的 Chill 也会被削到本类累计值（1~5），
	 * 这是"叠加口径统一"的代价，实际影响极小（雪原本层本身就在持续施冻伤）。
	 */
	private void pinChill( int turns ) {
		Chill chill = target.buff( Chill.class );
		if (chill != null) {
			float excess = chill.cooldown() - turns;
			if (excess > 0f) {
				chill.reduceCooldownBy( excess );
				return;
			}
		}
		Buff.prolong( target, Chill.class, turns );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( EXPOSURE, exposure );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( EXPOSURE )) {
			exposure = bundle.getInt( EXPOSURE );
		}
	}
}
