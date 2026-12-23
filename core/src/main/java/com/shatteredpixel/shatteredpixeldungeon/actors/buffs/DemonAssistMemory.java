/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossSummonBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonImp;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

/**
 * 小恶魔助手记忆（DemonAssistMemory，2026-11-04 帮助恶魔线）。
 *  - owned：玩家是否拥有 BOSS 战助手小恶魔；
 *  - 每层由 GameScene.ensureOnFloor 调用 onFloorEnter：BOSS 层且场上无助手 → 入口旁投放；
 *  - 非死亡不还原（助手只是 BOSS 战期间的临时盟友，玩家死亡/换层由本类重投放）；
 *  - 召唤物干预计数（帮助3）：本层第 1 只召唤物 HP 降为 1，第 2 只灼烧 99 回合。
 */
public class DemonAssistMemory extends Buff {

	{
		revivePersists = true;
	}

	public boolean owned = false;

	/** 本层已干预的 BOSS 召唤物数量（帮助3 计数）。 */
	public int summonsCountered = 0;

	/** 本层已记录在案的召唤物 id（防重复处理）。 */
	public ArrayList<Integer> processedSummons = new ArrayList<>();

	private static final String OWNED = "demon_assist_owned";
	private static final String COUNT = "demon_assist_count";
	private static final String PROCESSED = "demon_assist_processed";

	@Override
	public boolean act() {
		//每回合扫描：BOSS 层新出现的召唤物 → 帮助3
		if (owned && Dungeon.bossLevel()) {
			DemonBossAssistScan();
		}
		spend( TICK );
		return true;
	}

	/** 帮助3：BOSS 首次召唤的召唤物 HP 降为 1；第二次召唤的召唤物灼烧 99 回合。 */
	private void DemonBossAssistScan() {
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)) continue;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) ch;
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (m instanceof DemonImp) continue;
			//召唤物判定：召唤标记 / BOSS 仆从属性 / BOSS 召唤强化
			boolean isSummon = m.buff( SummonedMark.class ) != null
					|| Char.hasProp( m, Char.Property.BOSS_MINION )
					|| m.buff( BossSummonBoost.class ) != null;
			if (!isSummon) continue;
			if (processedSummons.contains( m.id() )) continue;

			processedSummons.add( m.id() );
			summonsCountered++;
			if (summonsCountered == 1) {
				//首次召唤：血量降为 1
				m.HP = 1;
				if (m.sprite != null && m.sprite.visible) {
					m.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING,
							com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( DemonAssistMemory.class, "weakened" ) );
				}
			} else if (summonsCountered == 2) {
				//第二次召唤：灼烧 99 回合
				Buff.affect( m, Burning.class ).reignite( m, 99f );
			}
			//第三次起不干预
		}
	}

	/** 层入口（GameScene 调用）：BOSS 层且场上无助手 → 入口旁投放助手。 */
	public void onFloorEnter() {
		if (!owned || Dungeon.level == null || Dungeon.hero == null) return;
		summonsCountered = 0;
		processedSummons.clear();

		if (!Dungeon.bossLevel()) return; //只随 BOSS 战出现
		if (hasLivingAssistant()) return;

		//投放点：BOSS 层入口附近
		ArrayList<Integer> spots = new ArrayList<>();
		int entrance = Dungeon.level.entrance();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = entrance + n;
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.passable[ c ] && !Dungeon.level.avoid[ c ]
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return;

		DemonImp assistant = new DemonImp();
		assistant.assistantConverted = true;
		assistant.alignment = Char.Alignment.ALLY;
		assistant.HP = assistant.HT;
		assistant.pos = com.watabou.utils.Random.element( spots );
		GameScene.add( assistant );
		Dungeon.level.occupyCell( assistant );
	}

	private boolean hasLivingAssistant() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof DemonImp && ch.isAlive() && ((DemonImp) ch).isAssistant()) return true;
		}
		return false;
	}

	/** 转为助手时调用：登记拥有标记（BOSS 层投放由 onFloorEnter 负责）。 */
	public static void markOwned( DemonImp assistant ) {
		if (Dungeon.hero == null) return;
		DemonAssistMemory mem = Buff.affect( Dungeon.hero, DemonAssistMemory.class );
		mem.owned = true;
		mem.summonsCountered = 0;
		mem.processedSummons.clear();
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( COUNT, summonsCountered );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned = bundle.getBoolean( OWNED );
		summonsCountered = bundle.getInt( COUNT );
		processedSummons.clear();
	}
}
