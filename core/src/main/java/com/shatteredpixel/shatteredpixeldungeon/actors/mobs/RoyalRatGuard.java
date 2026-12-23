/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 皇家老鼠守卫（RoyalRatGuard）—— 鼠王财产事件房专属怪物（用户设定 2026-10-12）。
 *
 * 属性（= 普通老鼠守卫「老鼠守卫 RatGuard」+ 用户口径加成）：
 *   HP +12（12→24）、防御 +0~3（0~2→0~5）、最大攻击 +3（1~7→1~10）；
 *   命中 12 / 闪避 3 / 经验 1 / 等级上限 8 / 盾牌特性（12 盾池、近战 80% 格挡、碎盾换无盾外观）全部沿用。
 *
 * 行为（用户口径）：
 *   - 默认不主动攻击：发现玩家只在信息栏发一条警告（3 选 1，每名守卫一次）；
 *   - 玩家进入 3 格内 / 主动攻击 / 中负面状态 → 两名守卫一起立刻敌对；
 *   - 首次敌对（且警报未响）：离警报陷阱更近的一名守卫先去踩陷阱激活警报，随后参战；
 *   - 被玩家攻击：信息栏发求援文本（2 选 1，短冷却防刷屏）。
 *
 * 贿赂（向任意守卫投掷蜂蜜罐 / 永野一夏的胖次，见 Honeypot / EinoPanty.onThrow）：
 *   - 两名守卫靠近不再主动敌对（⑩：主动攻击仍会敌对并触发警报/波次）；
 *   - 随机对话 2 选 1；持钥匙的守卫把黄金宝箱钥匙扔出；
 *   - 胖次追加台词，该守卫收下胖次并走向本层入口后消失；期间被击杀正常掉落胖次。
 *
 * 掉落：只掉"携带物"——持钥匙掉金钥匙、持胖次掉胖次；无常规掉落。
 * 灵视：持钥匙守卫的查看描述由 WndInfoMob 追加黄色"该守卫身上挂了一个钥匙"。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EinoPanty;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RoyalRatGuardSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class RoyalRatGuard extends RatGuard {

	{
		spriteClass = RoyalRatGuardSprite.class;

		//普通老鼠守卫 12 → 皇家 +12 = 24（攻击/防御在下方覆写）
		HP = HT = 24;

		//默认不主动攻击（照角羊模板）；覆写 heroShouldInteract 让玩家可以点击主动攻击
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	//==================== 属性 ====================

	/** 波次增强：最大攻击加成（第 2 波 +1~2、第 3 波 +2~4，按波次累加）。 */
	private int atkBonus = 0;

	/** 警报增援：按波次强化（第 1 波不强化）。 */
	public void applyReinforcement( int wave ) {
		if (wave <= 1) return;
		int mult = wave - 1;
		HT += 10 * mult;
		HP = HT;
		atkBonus = Random.IntRange( mult, mult * 2 );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 10 + atkBonus );   //普通 1~7 → 皇家 1~10
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 3 );   //普通 0~2 → 皇家 0~5
	}

	//灵视属性面板：攻击区间随波次增强（面板=实际）
	@Override
	public int[] displayDamageRange() {
		return new int[]{ 1, 10 + atkBonus };
	}

	//==================== 交互 / 阵营 ====================

	//中立但可被玩家主动攻击（照火鸡/木偶口径：点击 = 攻击，不弹交互）
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	//未战斗（PASSIVE）时不接受任何引诱：保证"守卫未进入战斗时只呆在宝箱旁、不移动"（用户口径 2026-10-12）
	@Override
	public void beckon( int cell ) {
		if (state != PASSIVE) super.beckon( cell );
	}

	//==================== 状态（全部入档） ====================

	private boolean warned = false;        //已发过"发现玩家"警告
	private boolean bribed = false;        //已被贿赂（两名守卫同置）
	private boolean holdsKey = false;      //持有黄金宝箱钥匙
	private boolean carriesPanty = false;  //收下胖次（离场；被击杀掉胖次）
	private boolean walkToTrap = false;    //首次敌对：正在走向警报陷阱
	private int walkTurns = 0;
	private boolean leaving = false;       //胖次流程：离场中
	private int leaveTurns = 0;
	private int helpCooldown = 0;          //求援喊话冷却（防同一回合连刷）

	public void setHoldsKey( boolean holdsKey ) {
		this.holdsKey = holdsKey;
	}

	public boolean holdsKey() {
		return holdsKey;
	}

	public boolean isBribed() {
		return bribed;
	}

	public boolean isWalkingToTrap() {
		return walkToTrap;
	}

	public boolean isLeaving() {
		return leaving;
	}

	public void startWalkToTrap() {
		if (leaving || walkToTrap) return;
		walkToTrap = true;
		walkTurns = 0;
	}

	/** 警报增援：出生即敌对。 */
	public void alertHostile() {
		toHostile( null );
	}

	//==================== 敌对 ====================

	private void toHostile( Char enemy ) {
		//已敌对：幂等返回；**已盟友化（ALLY，腐化/召唤友军）**：不得被本方法拉回敌方阵营
		//（旧判据只挡 ENEMY，腐化后受击会走这里重新变敌、掉头打玩家 —— 玩家口径 2026-10-16）
		if (alignment == Alignment.ENEMY || alignment == Alignment.ALLY) return;
		alignment = Alignment.ENEMY;
		if (enemy != null && enemy.isAlive()) aggro( enemy );
		else if (Dungeon.hero != null) aggro( Dungeon.hero );
		state = HUNTING;
		if (sprite != null) {
			sprite.hideLost();
			sprite.hideSleep();
			sprite.showAlert();
		}
	}

	/** 玩家靠近 3 格 / 攻击 / 中负面状态 → 双守卫一起敌对；首次敌对派近陷阱者去激活警报（幂等）。 */
	public void becomeHostile( Object src ) {
		if (leaving) return;
		Char enemy = (src instanceof Char && ((Char) src).isAlive()) ? (Char) src : null;
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof RoyalRatGuard) {
					((RoyalRatGuard) m).toHostile( m == this ? enemy : null );
				}
			}
		} else {
			toHostile( enemy );
		}
		//首次敌对：警报未响 → 由离陷阱更近的一名守卫先去踩陷阱（内部幂等）
		if (!RatKingPropertyRoom.isAlarmFired( Dungeon.level )) {
			RatKingPropertyRoom.dispatchTrapWalker( this );
		}
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (leaving) {
			//离场中：正常受击（可被击杀 → 掉胖次），不再转敌对
			super.damage( dmg, src );
			return;
		}
		//被玩家攻击 → 信息栏求援（2 选 1；短冷却）
		if (src instanceof Hero && dmg > 0 && helpCooldown <= 0) {
			helpCooldown = 3;
			yell( Messages.get( this, "help_" + Random.IntRange( 1, 2 ) ) );
		}
		becomeHostile( src );
		super.damage( dmg, src );
	}

	@Override
	public synchronized boolean add( Buff buff ) {
		if (super.add( buff )) {
			if (buff.type == Buff.buffType.NEGATIVE) becomeHostile( null );
			return true;
		}
		return false;
	}

	//==================== 回合逻辑 ====================

	@Override
	protected boolean act() {

		if (leaving)    return actLeaving();
		if (walkToTrap) return actWalkToTrap();

		if (alignment != Alignment.ENEMY) {
			//2026-10-12 修复：所有"发现玩家"判定必须先确认玩家真的进了事件房。
			//此前仅看切比雪夫距离（忽略墙体），玩家在房外贴墙/隔壁走廊经过时也可能满足 ≤3，
			//守卫随即被派去踩陷阱 → 警报在玩家进门前就响了（表现为随机触发）。
			//现在玩家未进房时，警告喊话与靠近敌对一并拦截，不触发任何警报逻辑。
			boolean heroInsideRoom = RatKingPropertyRoom.isHeroInsideRoom( Dungeon.level );
			//发现玩家：警告一次（信息栏；3 选 1）
			if (heroInsideRoom && !warned && Dungeon.hero != null && Dungeon.hero.isAlive()
					&& Dungeon.level.heroFOV[pos]
					&& Dungeon.level.distance( pos, Dungeon.hero.pos ) <= 8) {
				warned = true;
				yell( Messages.get( this, "warn_" + Random.IntRange( 1, 3 ) ) );
			}
			//玩家进入 3 格 → 双守卫敌对（贿赂后不再因靠近而敌对）
			if (heroInsideRoom && !bribed && Dungeon.hero != null && Dungeon.hero.isAlive()
					&& Dungeon.level.distance( pos, Dungeon.hero.pos ) <= 3) {
				becomeHostile( Dungeon.hero );
			}
		}

		if (helpCooldown > 0) helpCooldown--;

		return super.act();
	}

	//首次敌对流程：走向警报陷阱，踩上即触发警报，随后正常参战
	private boolean actWalkToTrap() {
		int trapPos = RatKingPropertyRoom.findAlarmTrapCell( Dungeon.level );

		//陷阱不存在 / 警报已响（别人先踩了）→ 直接参战
		if (trapPos == -1 || RatKingPropertyRoom.isAlarmFired( Dungeon.level )) {
			walkToTrap = false;
			return super.act();
		}

		if (pos == trapPos) {
			//站上陷阱：引擎 pressCell 会自动触发；这里直接激活作为保险（幂等）
			RatKingPropertyRoom.activateAlarm( Dungeon.level, trapPos );
			walkToTrap = false;
			spend( TICK );
			return true;
		}

		if (paralysed > 0 || rooted) {
			spend( TICK );
			return true;
		}

		walkTurns++;
		int oldPos = pos;
		int step = Dungeon.findStep( this, trapPos, Dungeon.level.passable, Dungeon.level.heroFOV, true );
		if (walkTurns <= 10 && step != -1 && Dungeon.level.passable[step] && Actor.findChar( step ) == null) {
			move( step );
			spend( attackDelay() );
			moveSprite( oldPos, pos );
			return true;
		}

		//寻路失败 / 超时：直接激活警报（保证流程推进）
		RatKingPropertyRoom.activateAlarm( Dungeon.level, trapPos );
		walkToTrap = false;
		spend( TICK );
		return true;
	}

	//胖次离场流程：走到本层入口（上行楼梯）后消失
	private boolean actLeaving() {
		if (paralysed > 0 || rooted) {
			spend( TICK );
			return true;
		}

		int target = Dungeon.level.entrance();
		if (pos == target) {
			despawn();
			return true;
		}

		leaveTurns++;
		int oldPos = pos;
		int step = Dungeon.findStep( this, target, Dungeon.level.passable, Dungeon.level.heroFOV, true );
		if (leaveTurns <= 40 && step != -1 && Dungeon.level.passable[step] && Actor.findChar( step ) == null) {
			move( step );
			spend( attackDelay() );
			moveSprite( oldPos, pos );
			return true;
		}

		despawn();
		return true;
	}

	//到达入口（或超时）：安静离场，不计击杀/经验/掉落
	private void despawn() {
		if (Dungeon.level != null) Dungeon.level.mobs.remove( this );
		if (sprite != null) sprite.killAndErase();
		destroy();
	}

	//==================== 贿赂 ====================

	/**
	 * 投掷物（蜂蜜罐 / 胖次）命中皇家守卫 → 贿赂。
	 * @return true = 已按贿赂处理（投掷物被收下，不再落地/碎裂）
	 */
	public static boolean tryBribe( RoyalRatGuard guard, boolean panty ) {
		if (guard == null || Dungeon.level == null) return false;

		//两名守卫一起进入"已贿赂"状态（玩家靠近不再主动敌对）
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof RoyalRatGuard) ((RoyalRatGuard) m).bribed = true;
		}

		//随机对话（2 选 1）
		guard.yell( Messages.get( RoyalRatGuard.class, "bribe_" + Random.IntRange( 1, 2 ) ) );

		//持钥匙的守卫把钥匙扔出（口径⑤：若与胖次同一名守卫，先扔钥匙再离开）
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof RoyalRatGuard && ((RoyalRatGuard) m).holdsKey) {
				((RoyalRatGuard) m).throwKey();
			}
		}

		//胖次分支：收下并追加台词，随后该守卫去本层入口并消失
		if (panty) {
			guard.carriesPanty = true;
			guard.yell( Messages.get( RoyalRatGuard.class, "panty_leave" ) );
			guard.startLeaving();
		}
		return true;
	}

	private void throwKey() {
		holdsKey = false;
		int cell = keyDropCell();
		Dungeon.level.drop( new GoldenKey( Dungeon.depth ), cell ).sprite.drop();
	}

	/** 钥匙落点：朝英雄方向的相邻可站空格；无合适格则落原地。 */
	private int keyDropCell() {
		if (Dungeon.hero == null) return pos;
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			int d = Dungeon.level.distance( c, Dungeon.hero.pos );
			if (d < bestD) {
				bestD = d;
				best = c;
			}
		}
		return best != -1 ? best : pos;
	}

	private void startLeaving() {
		leaving = true;
		walkToTrap = false;
		//不再敌对、不再攻击：只走路（照"去厕所"口径）
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
		enemy = null;
		enemySeen = false;
	}

	//==================== 掉落 ====================

	/** 无常规掉落（照角羊不调 super）：只掉携带物。 */
	@Override
	public void rollToDropLoot() {
		dropCarriedLoot();
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		//兜底：中立状态（离场中的持胖次守卫）被击杀时不会走掉落结算 → 这里补掉（掉落即清标记，幂等）
		dropCarriedLoot();
	}

	private void dropCarriedLoot() {
		if (Dungeon.level == null) return;
		if (holdsKey) {
			holdsKey = false;
			Dungeon.level.drop( new GoldenKey( Dungeon.depth ), pos ).sprite.drop();
		}
		if (carriesPanty) {
			carriesPanty = false;
			Dungeon.level.drop( new EinoPanty(), pos ).sprite.drop();
		}
	}

	//==================== 存档 ====================

	private static final String WARNED    = "warned";
	private static final String BRIBED    = "bribed";
	private static final String HOLDS_KEY = "holds_key";
	private static final String PANTY     = "carries_panty";
	private static final String WALK_TRAP = "walk_to_trap";
	private static final String WALK_TURNS= "walk_turns";
	private static final String LEAVING   = "leaving";
	private static final String LEAVE_TURNS = "leave_turns";
	private static final String HELP_CD   = "help_cd";
	private static final String ATK_BONUS = "atk_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( WARNED, warned );
		bundle.put( BRIBED, bribed );
		bundle.put( HOLDS_KEY, holdsKey );
		bundle.put( PANTY, carriesPanty );
		bundle.put( WALK_TRAP, walkToTrap );
		bundle.put( WALK_TURNS, walkTurns );
		bundle.put( LEAVING, leaving );
		bundle.put( LEAVE_TURNS, leaveTurns );
		bundle.put( HELP_CD, helpCooldown );
		bundle.put( ATK_BONUS, atkBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		warned = bundle.getBoolean( WARNED );
		bribed = bundle.getBoolean( BRIBED );
		holdsKey = bundle.getBoolean( HOLDS_KEY );
		carriesPanty = bundle.getBoolean( PANTY );
		walkToTrap = bundle.getBoolean( WALK_TRAP );
		walkTurns = bundle.getInt( WALK_TURNS );
		leaving = bundle.getBoolean( LEAVING );
		leaveTurns = bundle.getInt( LEAVE_TURNS );
		helpCooldown = bundle.getInt( HELP_CD );
		atkBonus = bundle.getInt( ATK_BONUS );
	}
}