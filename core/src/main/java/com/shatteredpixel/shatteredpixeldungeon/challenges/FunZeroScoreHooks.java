/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CounterBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Random;

/**
 * 娱乐挑战「零分挑战」（2026-11-22 玩家口径）：财富戒指额外产出升级卷轴的保底判定。
 * <p>
 * 装备财富戒指时，每次击杀敌方单位额外判定一次升级卷轴（与财富戒指原有掉落独立，命中即额外追加 1 张）：
 * <ul>
 *   <li>基础概率 2%；</li>
 *   <li>判定失败：本层初始怪物 +1~3 个百分点，非初始怪物（召唤物 / 后刷单位）+0 或 1 个百分点；</li>
 *   <li>判定成功：掉出升级卷轴，概率清空并重置回基础 2%。</li>
 * </ul>
 * 累积值保存在英雄身上的 {@link PityTracker} 中，随存档持久化，新局自然清空。
 */
public final class FunZeroScoreHooks {

	/** 基础概率（百分比） */
	public static final int BASE_PERCENT = 2;

	private FunZeroScoreHooks(){}

	/**
	 * 击杀入口：由 {@link Mob#rollToDropLoot()} 调用（仅 ENEMY 阵营死亡时进入）。
	 */
	public static void onMobKilled( Mob dead ){
		if (dead == null) return;
		if (!Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)) return;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || hero.belongings == null) return;
		if (!isWealthRingEquipped( hero )) return;

		Level level = Dungeon.level;
		if (level == null) return;

		PityTracker pity = hero.buff(PityTracker.class);
		if (pity == null){
			pity = Buff.affect( hero, PityTracker.class );
		}

		if (Random.Float(100f) < BASE_PERCENT + pity.count()){
			level.drop( new ScrollOfUpgrade(), dead.pos ).sprite.drop();
			//命中后清空累积，下一次重新从 2% 起算
			pity.detach();
		} else {
			//初始怪物：+1~3%；召唤物 / 后刷单位：只 +0 或 +1%
			pity.countUp( FloorInitialMark.isMarked( dead )
					? Random.NormalIntRange( 1, 3 )
					: Random.Int( 2 ) );
		}
	}

	/** 财富戒指是否装备在主戒指位或杂项位。 */
	private static boolean isWealthRingEquipped( Hero hero ){
		if (hero.belongings.ring() instanceof RingOfWealth) return true;
		return hero.belongings.misc() instanceof RingOfWealth;
	}

	/** 升级卷轴保底累积（百分点）。 */
	public static class PityTracker extends CounterBuff {
	}
}
