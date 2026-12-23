/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 赌徒商人（战火世界·赌徒房）——决斗管理器：
 * - 中立 NPC、不可移动、免疫英雄伤害与负面效果（避免房间机制被破坏）；
 * - 决斗双方是"真怪本体"（该层刷怪池之外的全局常规/稀有怪，随机抽取），只被打上 duelTeam 标记，
 *   其技能/被动/AI 全部保留；行为约束（只打对方、免疫外界、不打玩家）由 Mob 层的统一闸门实现；
 * - 玩家互动 → 打开输入式下注窗（押蓝方/红方，金额自填）；
 * - 下注先扣金币：胜=返还本金+额外赢得双倍押注（净赚 2 倍）、败不返、平局退还本金；每房仅一局；
 * - 任一方全灭即结算（本 NPC 每回合轮询，胜过依赖各怪重写的 die()）；
 * - 同时为 Mob.onAdd 提供"召唤/分裂体自动并入就近阵营"所需的场地范围与就近决斗者查询。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGamblerBet;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class GamblerMerchant extends NPC {

	/** 蓝方（决斗场上半区）。 */
	public static final int TEAM_BLUE = 0;
	/** 红方（决斗场下半区）。 */
	public static final int TEAM_RED  = 1;

	{
		spriteClass = ShopkeeperSprite.class;   //占位贴图（待美术审核后替换专用立绘）

		properties.add( Property.IMMOVABLE );
	}

	/** 是否已下注（保持记录，含已结算）。 */
	public boolean betPlaced = false;
	/** 押注方（TEAM_*），-1=未下注。 */
	public int bettingSide = -1;
	/** 押注金额。 */
	public int betAmount = 0;
	/** 决斗回合上限：超过该回合数仍未分出胜负则按平局结算（僵局兜底，防止押注永久挂起）。 */
	public static final int MAX_DUEL_TURNS = 100;

	/** 本局是否已结束：结束后只提示、不再接受下注。 */
	public boolean duelOver = false;
	/** 已下注后的决斗回合计数（用于僵局兜底）。 */
	public int duelTurns = 0;
	/** 房间是否已成功放置决斗双方（由 GamblerRoom 写入，随存档保留）。 */
	public boolean duelExists = false;

	//决斗场地范围（含边界；由 GamblerRoom 写入，随存档保留；供召唤/分裂体自动入阵营判定）
	public int duelLeft, duelTop, duelRight, duelBottom;

	@Override
	protected boolean act() {
		if (sprite != null && Dungeon.hero != null) {
			sprite.turnTo( pos, Dungeon.hero.pos );
		}
		//已下注且未结算：任一方全灭即刻派彩（轮询，避免依赖各怪自定义 die()）
		if (betPlaced && !duelOver) {
			if (countAlive( TEAM_BLUE ) == 0 || countAlive( TEAM_RED ) == 0) {
				checkDuelEnd();
			} else if (++duelTurns >= MAX_DUEL_TURNS) {
				//僵局兜底：超过上限仍未分出胜负 → 按平局结算并退还本金，避免押注永久挂起
				duelOver = true;
				Dungeon.gold += betAmount;
				GLog.n( Messages.get( this, "draw", betAmount ) );
				removeDuelists();
			}
		}
		return super.act();
	}

	//==================== 免疫（防止房间机制被破坏） =====================

	@Override
	public void damage( int dmg, Object src ) {
		if (src == Dungeon.hero) {
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "immune" ) );
			}
			return;
		}
		super.damage( dmg, src );
	}

	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff != null && buff.type == Buff.buffType.NEGATIVE) {
			return false;
		}
		return super.add( buff );
	}

	@Override
	public boolean reset() {
		return true;
	}

	//==================== 交互 =====================

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (sprite != null) sprite.turnTo( pos, c.pos );

		if (duelOver) {
			GLog.n( Messages.get( this, "duel_done" ) );
			return true;
		}
		if (betPlaced) {
			GLog.n( Messages.get( this, "already_bet" ) );
			return true;
		}
		if (!duelExists || countAlive( TEAM_BLUE ) == 0 || countAlive( TEAM_RED ) == 0) {
			GLog.w( Messages.get( this, "duel_unavailable" ) );
			return true;
		}

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					GameScene.show( new WndGamblerBet( GamblerMerchant.this ) );
				} catch (Throwable t) {
					reportInteractFailure( t );
				}
			}
		} );

		return true;
	}

	//==================== 下注与派彩 =====================

	/** 玩家下注（由 WndGamblerBet 调用）。 */
	public void placeBet( int side, int amount ) {
		if (duelOver || betPlaced) return;
		if (side != TEAM_BLUE && side != TEAM_RED) return;

		if (amount <= 0 || amount > Dungeon.gold) {
			GLog.w( Messages.get( this, "invalid_amount" ) );
			return;
		}
		if (!duelExists || countAlive( TEAM_BLUE ) == 0 || countAlive( TEAM_RED ) == 0) {
			GLog.w( Messages.get( this, "duel_unavailable" ) );
			return;
		}

		betPlaced = true;
		bettingSide = side;
		betAmount = amount;
		Dungeon.gold -= amount;
		GLog.p( Messages.get( this, "bet_placed", amount ) );

		//双方开打
		beginDuel();
	}

	/** 让所有存活决斗者进入互相猎杀状态（其自身 AI 每回合会把 state 置为 HUNTING）。 */
	public void beginDuel(){
		if (Dungeon.level == null) return;
		duelTurns = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m.duelTeam >= 0 && m.isAlive()) {
				m.dueling = true;
			}
		}
	}

	/** 结束判定：任一方存活数为 0 即结算（胜/败/同归于尽）。 */
	public void checkDuelEnd() {
		if (duelOver) return;

		int blueAlive = countAlive( TEAM_BLUE );
		int redAlive  = countAlive( TEAM_RED );
		if (blueAlive > 0 && redAlive > 0) return;   //尚未分出胜负

		duelOver = true;

		if (betPlaced) {
			if (blueAlive > 0 || redAlive > 0) {
				int winnerSide = (blueAlive > 0) ? TEAM_BLUE : TEAM_RED;
				if (bettingSide == winnerSide) {
					Dungeon.gold += betAmount;      //返还本金
					Dungeon.gold += betAmount * 2;  //额外赢得双倍押注（净赚 2 倍押注）
					GLog.p( Messages.get( this, "win", betAmount * 2 ) );
				} else {
					GLog.n( Messages.get( this, "lose", betAmount ) );
				}
			} else {
				//同归于尽：退还本金
				Dungeon.gold += betAmount;
				GLog.n( Messages.get( this, "draw", betAmount ) );
			}
		}

		//结算后清场：直接移除全部存活决斗者，避免留下"免疫一切伤害"的无敌障碍物
		removeDuelists();
	}

	/** 结算后直接移除全部决斗者（无死亡特效/无掉落/不计击杀），房间恢复干净。 */
	private void removeDuelists(){
		if (Dungeon.level == null) return;
		ArrayList<Mob> toRemove = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m.duelTeam >= 0) toRemove.add( m );
		}
		for (Mob m : toRemove) {
			m.dueling = false;
			m.duelTeam = -1;
			if (m.isAlive()) {
				//置为中立，避免 destroy() 内的击杀统计/经验/图鉴结算被触发
				m.alignment = Char.Alignment.NEUTRAL;
				CharSprite killSprite = m.sprite;
				m.destroy();
				if (killSprite != null) killSprite.killAndErase();
			}
		}
	}

	//==================== 查询 =====================

	/** 指定阵营的存活决斗者数量（含其召唤/分裂出的单位）。 */
	public int countAlive( int team ) {
		return teamMobs( team ).size();
	}

	/** 指定阵营的存活决斗者列表。 */
	public ArrayList<Mob> teamMobs( int team ) {
		ArrayList<Mob> list = new ArrayList<>();
		if (Dungeon.level == null) return list;
		for (Mob m : Dungeon.level.mobs) {
			if (m.duelTeam == team && m.isAlive()) list.add( m );
		}
		return list;
	}

	/** 指定阵营的展示名（单只=怪名；多只=怪名 ×数量）。 */
	public String duelistName( int team ) {
		ArrayList<Mob> list = teamMobs( team );
		if (list.isEmpty()) return Messages.get( this, "duelist_unknown" );
		Mob first = list.get( 0 );
		//用怪自己的 name()：本作自定义怪（矮人魔导师 / 猎头蟹 / 拟态怪等）多把名字硬编码在 name() 里、
		//消息表里没有 .name 键，走 Messages.get(类,"name") 会拿到 NO TEXT FOUND（2026-10-15 修）。
		String name = first.name();
		if (name == null || Messages.NO_TEXT_FOUND.equals( name )) {
			//兜底也必须用**必定存在**的键：原先回退到 Messages.get(Mob.class,"name")，
			//而 actors.mobs.mob.name 这条键根本不存在（下层所有怪各自带 .name）→ 回退也拿到 NO TEXT FOUND。
			name = Messages.get( this, "duelist_unknown" );
		}
		if (list.size() > 1) name = name + " ×" + list.size();
		return name;
	}

	/** 全场"已下注且未结算"的赌徒商人（供 Mob.onAdd 判定召唤/分裂体入阵营）。 */
	public static GamblerMerchant activeDuel() {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof GamblerMerchant) {
				GamblerMerchant gm = (GamblerMerchant) m;
				if (gm.betPlaced && !gm.duelOver) return gm;
			}
		}
		return null;
	}

	/** 目标格是否落在决斗场地内。 */
	public boolean duelBoundsContains( int cell ) {
		if (Dungeon.level == null) return false;
		int x = cell % Dungeon.level.width();
		int y = cell / Dungeon.level.width();
		return x >= duelLeft && x <= duelRight && y >= duelTop && y <= duelBottom;
	}

	/** 离目标格最近的决斗者（用于把新生成的召唤/分裂体并入其阵营）。 */
	public Mob nearestDuelist( int cell ) {
		if (Dungeon.level == null) return null;
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			if (m.duelTeam < 0 || !m.isAlive()) continue;
			int d = Dungeon.level.distance( cell, m.pos );
			if (d < bestDist) { bestDist = d; best = m; }
		}
		return best;
	}

	//==================== 存档 =====================

	private static final String BET_PLACED = "bet_placed";
	private static final String BET_SIDE   = "bet_side";
	private static final String BET_AMOUNT = "bet_amount";
	private static final String DUEL_OVER  = "duel_over";
	private static final String DUEL_EXISTS= "duel_exists";
	private static final String DUEL_TURNS = "duel_turns";
	private static final String BOUND_L    = "duel_left";
	private static final String BOUND_T    = "duel_top";
	private static final String BOUND_R    = "duel_right";
	private static final String BOUND_B    = "duel_bottom";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BET_PLACED, betPlaced );
		bundle.put( BET_SIDE, bettingSide );
		bundle.put( BET_AMOUNT, betAmount );
		bundle.put( DUEL_OVER, duelOver );
		bundle.put( DUEL_EXISTS, duelExists );
		bundle.put( DUEL_TURNS, duelTurns );
		bundle.put( BOUND_L, duelLeft );
		bundle.put( BOUND_T, duelTop );
		bundle.put( BOUND_R, duelRight );
		bundle.put( BOUND_B, duelBottom );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		betPlaced = bundle.getBoolean( BET_PLACED );
		bettingSide = bundle.getInt( BET_SIDE );
		betAmount = bundle.getInt( BET_AMOUNT );
		duelOver = bundle.getBoolean( DUEL_OVER );
		duelExists = bundle.getBoolean( DUEL_EXISTS );
		if (bundle.contains( DUEL_TURNS )) duelTurns = bundle.getInt( DUEL_TURNS );
		duelLeft = bundle.getInt( BOUND_L );
		duelTop = bundle.getInt( BOUND_T );
		duelRight = bundle.getInt( BOUND_R );
		duelBottom = bundle.getInt( BOUND_B );
	}
}