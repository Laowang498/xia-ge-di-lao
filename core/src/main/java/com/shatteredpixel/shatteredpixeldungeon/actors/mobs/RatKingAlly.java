/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋·鼠符咒：鼠王雕像复活的鼠王随从（DirectableAlly 跨层友军，吃召唤物增幅/召唤物戒指）。
 *
 * 数值（玩家设定 2026-10-10）：血量 70 / 防御 0~2；战斗时与敌人保持距离（距离 1 格内后撤，被堵住才近战反击）。
 * 长按弹出行为面板（WndRatKingPanel）：
 *   - 拾取物品开关（默认开）：自动拾取自身格的物品交给玩家（商店货架除外）；
 *   - 召唤援军开关（默认开）：战斗开始立刻在两侧召唤 2 个老鼠守卫（无法召唤则改 2 格内其他空格），
 *     之后每 2 回合召唤 1 个；持有召唤物戒指时每 3 次召唤改为腐臭老鼠（双倍数值）。
 *   - 召唤上限（玩家设定 2026-10-14）：本层同时存活的召唤物至多 {@link #MAX_SUMMONS} 个，到顶不再召唤。
 *   - 存在上限（玩家设定 2026-10-18）：每个召唤物至多存在 {@link #SUMMON_LIFESPAN} 回合（各自从出现那一刻算起），
 *     计时由 TalismanSummonAlly 标记承担，到期无尸体、无掉落地消散。
 * 被动：召唤的老鼠守卫吃召唤物增幅，命中率/闪避率 +楼层数×1.2（见 RatGuardAlly）。
 * 始终驱散自身 2 格黑雾（LegendTalentFuncs.revealFogAround2）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanSummonAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRatKingPanel;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class RatKingAlly extends DirectableAlly {

	{
		spriteClass = RatKingSprite.class;

		HP = HT = 70;
		defenseSkill = 3;
		EXP = 0;
		maxLvl = 0;

		//鼠王行为：战斗时与敌人保持距离（覆盖 DirectableAlly 默认 Hunting）
		HUNTING = new RatKingHunting();
	}

	//======================== 行为面板开关（默认开） ========================

	public boolean pickupOn = true;
	public boolean summonOn = true;

	//======================== 数值 ========================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 6 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 10;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	//======================== 每回合后置逻辑：驱散黑雾 / 拾取 / 召唤 ========================

	@Override
	protected boolean act() {
		boolean result = super.act();
		if (result && isAlive()) {
			LegendTalentFuncs.revealFogAround2( this );
			if (pickupOn) {
				autoPickup();
			}
			updateSummon();
		}
		return result;
	}

	/** 自动拾取自身格的物品给玩家（商店货架 FOR_SALE 除外；背包满则留在原地）。 */
	private void autoPickup() {
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap == null || heap.type == Heap.Type.FOR_SALE) return;
		while (!heap.items.isEmpty()) {
			Item item = heap.pickUp();
			if (item == null) break;
			if (!item.doPickUp( Dungeon.hero )) {
				Dungeon.level.drop( item, pos ).sprite.drop();
				break;
			}
		}
	}

	//======================== 召唤援军 ========================

	/** 本层同时存活的召唤物上限（玩家设定 2026-10-14）：到顶后不再召唤，待有召唤物死亡腾出名额才继续。 */
	public static final int MAX_SUMMONS = 6;

	/** 召唤物存在回合上限（玩家设定 2026-10-18）：鼠符咒复活的鼠王，其召唤物至多存在 20 回合。 */
	public static final float SUMMON_LIFESPAN = 20f;

	private boolean inCombat = false;
	private int summonTurnCounter = 0;
	private int summonsMade = 0;

	private void updateSummon() {
		Char foe = enemyTarget();
		boolean combat = state == HUNTING && foe != null && foe.isAlive();
		if (!combat) {
			inCombat = false;
			summonTurnCounter = 0;
			return;
		}
		if (!inCombat) {
			//战斗开始：首次召唤改为在两侧各召唤 1 个（共 2 个）
			inCombat = true;
			summonTurnCounter = 0;
			if (summonOn) {
				spawnGuard( findSummonCell( pos - 1 ), foe );
				spawnGuard( findSummonCell( pos + 1 ), foe );
			}
		} else {
			//之后每 2 回合召唤 1 个
			summonTurnCounter++;
			if (summonOn && summonTurnCounter >= 2) {
				summonTurnCounter = 0;
				spawnGuard( findSummonCell( -1 ), foe );
			}
		}
	}

	/** 召唤 1 只老鼠守卫（持有召唤物戒指时每 3 次召唤改为腐臭老鼠），并使其索敌指定敌人。 */
	private void spawnGuard( int cell, Char foe ) {
		if (cell == -1) return; //2 格内无空格，放弃本次
		if (aliveSummons() >= MAX_SUMMONS) return; //已到同时召唤上限，本次不再召唤
		summonsMade++;
		RatGuardAlly guard = (SummonRing.isWorn() && summonsMade % 3 == 0)
				? new RottenRatAlly()
				: new RatGuardAlly();
		guard.pos = cell;
		guard.state = guard.HUNTING;
		GameScene.add( guard );
		ScrollOfTeleportation.appear( guard, cell );
		SummonRingFuncs.onSummonSpawned( guard );
		//存在回合上限：至多 SUMMON_LIFESPAN 回合后无尸体、无掉落地消散（计时随存档持久）
		TalismanSummonAlly life = Buff.affect( guard, TalismanSummonAlly.class );
		if (life != null) {
			life.setLeft( SUMMON_LIFESPAN );
		}
		if (foe != null && foe.isAlive()) {
			guard.targetChar( foe );
		}
	}

	/**
	 * 本层当前存活的召唤物数量。
	 * <p>
	 * 老鼠守卫（RatGuardAlly）与腐臭老鼠（RottenRatAlly 继承自它）只由鼠王召唤产生，
	 * 且不跨层跟随（见 {@link RatGuardAlly#crossesFloors()}），所以本层该类型的存活随从数
	 * 就是鼠王的当前召唤物数；已死的（还在 mobs 集合里没被清理的）不计。
	 */
	private int aliveSummons() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return 0;
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof RatGuardAlly && m.isAlive()) {
				n++;
			}
		}
		return n;
	}

	/** 找召唤格：优先偏好格，否则 2 格内其他空格；找不到返回 -1。 */
	private int findSummonCell( int preferred ) {
		if (preferred != -1 && validCell( preferred )) return preferred;
		int w = Dungeon.level.width();
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int x = pos % w + dx, y = pos / w + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				int cell = x + y * w;
				if (validCell( cell )) cells.add( cell );
			}
		}
		return cells.isEmpty() ? -1 : cells.get( Random.Int( cells.size() ) );
	}

	private boolean validCell( int cell ) {
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.solid[cell]
				&& Actor.findChar( cell ) == null;
	}

	//======================== 保持距离（战斗时与敌人拉开） ========================

	public class RatKingHunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//驻守点重定向（与 DirectableAlly.Hunting 同口径）
			if (enemyInFOV && defendingPos != -1 && Dungeon.level.heroFOV[defendingPos] && !canAttack( enemy )) {
				target = defendingPos;
				state = WANDERING;
				return true;
			}
			Char foe = enemy;
			if (foe != null && foe.isAlive() && enemyInFOV) {
				int dist = Dungeon.level.distance( pos, foe.pos );
				if (dist <= 1) {
					//距离 1 格内：优先后撤保持距离；被堵住才近战反击
					int oldPos = pos;
					if (getFurther( foe.pos )) {
						spend( 1 / speed() );
						return moveSprite( oldPos, pos );
					}
					return doAttack( foe );
				}
				//距离 2 格以上：原地待命（由召唤的老鼠守卫作战）
				spend( TICK );
				return true;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	//======================== 死亡石化（新设定 2026-11-27） ========================

	@Override
	public void die( Object src ) {
		super.die( src );
		//鼠符咒复活的鼠王死亡后原地石化回老鼠雕像（可再用鼠符咒/重生十字章复活）
		if (com.shatteredpixel.shatteredpixeldungeon.items.talisman.RatTalisman.restoreRatStatue( pos )) {
			GLog.w( "鼠王重新化为老鼠雕像。" );
		}
	}

	//======================== 存档 ========================

	private static final String PICKUP_ON   = "pickup_on";
	private static final String SUMMON_ON   = "summon_on";
	private static final String IN_COMBAT   = "in_combat";
	private static final String TURN_COUNTER = "turn_counter";
	private static final String SUMMONS_MADE = "summons_made";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PICKUP_ON, pickupOn );
		bundle.put( SUMMON_ON, summonOn );
		bundle.put( IN_COMBAT, inCombat );
		bundle.put( TURN_COUNTER, summonTurnCounter );
		bundle.put( SUMMONS_MADE, summonsMade );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		pickupOn = bundle.contains( PICKUP_ON ) ? bundle.getBoolean( PICKUP_ON ) : true;
		summonOn = bundle.contains( SUMMON_ON ) ? bundle.getBoolean( SUMMON_ON ) : true;
		inCombat = bundle.getBoolean( IN_COMBAT );
		summonTurnCounter = bundle.contains( TURN_COUNTER ) ? bundle.getInt( TURN_COUNTER ) : 0;
		summonsMade = bundle.contains( SUMMONS_MADE ) ? bundle.getInt( SUMMONS_MADE ) : 0;
	}

	/** 供 CellSelector 长按呼出行为面板。 */
	public void openPanel() {
		GameScene.show( new WndRatKingPanel( this ) );
	}
}
