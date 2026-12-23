/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathMarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MuscleGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMuscleGuardTalk;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 事件房（陷阱房）的肌肉监狱守卫：不攻击、无技能、纯障碍物。
 * - 11 HP；所有伤害无效，仅"英雄处于任意狂暴状态时的攻击"每次固定造成 1 点伤害
 * - 无法闪避（defenseSkill=0）、无伤害减免
 * - 免疫除"诅咒"与"死亡笔记标记"外的所有负面效果
 * - 死亡笔记：写名字处决（LETHAL_DAMAGE）与死亡标记的 999 伤害都能致死，走静默离开+解锁房间
 * - HP≤1 时：提示"啊啊啊不亏是愤怒的普通人"，移速翻倍跑向地图最远处消失，并解锁所在房间
 *   （解锁在"触发逃跑的瞬间"就完成，不给玩家留下"守卫已离门、门仍上锁"的白扣钥匙窗口）
 * - 有魅力点数时可长按谈判（2026-10-28）：成功率=魅力点数%，每层一次；
 *   成功则解锁房间 → 走到本层入口楼梯后消失（静默，不计击杀）
 */
public class EventMuscleGuard extends Mob {

	{
		spriteClass = MuscleGuardSprite.class;

		HP = HT = 11;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = 30;
		state = PASSIVE;

		properties.add( Property.IMMOVABLE );
		//场景物品标记（2026-11-03 玩家设定）：与冰块等 BuildingUnit 同口径——
		//被攻击时一律按「无攻击特效段」结算，武器/饰品/护甲/附魔等挂在物品上的命中钩子全部不触发
		//（修复「不灭之心打监狱守卫可以叠加次数」）。
		properties.add( Property.BUILDING );
	}

	//所守卫房间的带锁门格子（守卫一开始逃跑/离开就解锁）
	private int doorCell = -1;
	//是否正在逃跑
	private boolean fleeing = false;
	//逃跑目的地（地图最远可通行格）
	private int fleeTarget = -1;
	//已完成离开流程（防止 leaveRoom 重复调用）
	private boolean leaveDone = false;
	//逃跑开始后的回合计数（超过1回合未移动则强制消失）
	private int fleeTurns = 0;
	//上一回合位置（检测是否移动过）
	private int lastFleePos = -1;
	//本层是否已经谈过（失败/成功后本层不再弹谈判窗）
	private boolean talkTried = false;

	public void setGuardRoom( int doorCell ){
		this.doorCell = doorCell;
	}

	/**
	 * 关卡扩建（第9层地图整体右移 shift 列）时同步平移所守门格坐标。
	 * 不平移会让逃跑/消失时的"开门"落到错位格：房门保持锁定、守卫消失后门仍锁死。
	 */
	@Override
	public void onLevelShifted( int oldWidth, int shift ) {
		super.onLevelShifted( oldWidth, shift );
		if (doorCell < 0) return;
		int x = doorCell % oldWidth;
		int y = doorCell / oldWidth;
		doorCell = (x + shift) + y * (oldWidth + shift);
	}

	//堵门障碍物：不做事，仅消耗回合
	@Override
	public boolean act() {
		if (fleeing){
			fleeTurns++;
			//强制兜底：逃跑超过1回合仍未离开（被root/寻路失败/卡住）→ 直接消失开门
			if (fleeTurns > 1 && pos == lastFleePos){
				leaveRoom();
				spend( TICK );
				return true;
			}
			lastFleePos = pos;

			if (rooted){
				spend( TICK );
				return true;
			}
			if (pos == fleeTarget){
				leaveRoom();
				spend( TICK );
				return true;
			}
			int oldPos = pos;
			int step = Dungeon.findStep( this, fleeTarget, Dungeon.level.passable, Dungeon.level.heroFOV, false );
			if (step != -1 && Dungeon.level.passable[step] && Actor.findChar( step ) == null){
				move( step );
				//移速翻倍：每次移动只消耗半回合
				spend( 0.5f );
				moveSprite( oldPos, pos );
				return true;
			}
			//到达目的地或无法寻路 → 直接消失
			leaveRoom();
			spend( TICK );
			return true;
		}
		spend( TICK );
		return true;
	}

	//所有伤害无效；仅狂暴状态下的英雄攻击每次造成固定 1 点
	@Override
	public void damage( int dmg, Object src ) {
		if (!isAlive() || dmg < 0 || fleeing) return;

		//死亡笔记（2026-10-28 用户新设定）：写名字的处决伤害与死亡标记的 999 伤害都能杀死守卫，
		//致死统一走 die()→leaveRoom()：静默离开、解锁房间，不给经验/掉落/击杀统计
		if (src instanceof DeathMarkBuff || dmg >= DeathNoteWand.LETHAL_DAMAGE){
			die( src );
			return;
		}

		if (src instanceof Hero && ZealotTalentFuncs.inAnyBerserk( (Hero) src )){
			HP = Math.max( 1, HP - 1 );
			if (sprite != null){
				sprite.showStatus( CharSprite.NEGATIVE, "-1" );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT, 1f, Random.Float( 0.87f, 1.15f ) );
			if (HP <= 2){
				startFlee();
			}
		}
		//其余伤害（陷阱/毒/火/爆炸/非狂暴攻击等）一律无效
	}

	//免疫除诅咒与死亡笔记标记外的负面效果
	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff != null && buff.type == Buff.buffType.NEGATIVE
				&& !(buff instanceof Curse) && !(buff instanceof DeathMarkBuff)){
			return false;
		}
		return super.add( buff );
	}

	@Override
	public boolean isImmune( Class effect ) {
		//守卫的其它免疫规则不能覆盖“诅咒可使其离场”的例外。
		if (effect != null && Curse.class.isAssignableFrom( effect )) return false;
		return super.isImmune( effect );
	}

	//无法闪避、无伤害减免、不会攻击
	@Override
	public int defenseSkill( Char enemy ) {
		return 0;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return 0;
	}

	@Override
	public int damageRoll() {
		return 0;
	}

	//诅咒致死等场景统一走"离开房间"流程：不产生击杀统计/经验/掉落
	@Override
	public void die( Object cause ) {
		leaveRoom();
	}

	//逃跑/消失：解锁房间 + 无击杀结算
	private void startFlee(){
		GLog.w( Messages.get( EventMuscleGuard.class, "flee" ) );
		startFlee( farthestPassableCell() );
	}

	/** 逃跑起手：解锁房间并走向 target（target<0 时原地消失）。 */
	private void startFlee( int target ){
		fleeing = true;
		//★触发逃跑的瞬间就开门：守卫下一步就会离开门口，若等到 leaveRoom()（可能要走很多回合）才解锁，
		//中间这段"门口没人、门仍 LOCKED_DOOR"的窗口里玩家点门会白扣一把铁钥匙（BUG-20261014-07）。
		openGuardedDoor();
		if (sprite != null){
			sprite.hideAlert();
			sprite.hideLost();
			sprite.hideSleep();
		}
		fleeTarget = target >= 0 ? target : pos;
	}

	//==================== 2026-10-28 魅力「谈判」 ====================

	/** 本层是否还有谈判机会（有魅力点数、未谈过、未在离开）。 */
	public boolean canTalk(){
		return isAlive() && !fleeing && !talkTried && CharmInteractions.hasCharm();
	}

	/** 长按入口（CellSelector 调用）：弹出谈判窗。 */
	public void openTalk(){
		if (!canTalk()) return;
		WndMuscleGuardTalk.show( this );
	}

	/** 谈判失败：本层不再有谈判机会，守卫继续堵门。 */
	public void negotiateFail(){
		talkTried = true;
	}

	/** 谈判成功：解锁房间 → 走开到本层入口楼梯后消失（静默，不计击杀）。 */
	public void negotiateSuccess(){
		if (!isAlive() || fleeing) return;
		talkTried = true;
		GLog.i( Messages.get( EventMuscleGuard.class, "talk_success" ) );
		startFlee( Dungeon.level != null ? Dungeon.level.entrance() : -1 );
	}

	private void leaveRoom(){
		if (leaveDone) return;
		leaveDone = true;
		fleeing = true;

		//解锁所守卫房间：LOCKED_DOOR → DOOR（守卫已触发逃跑时此处已是幂等空操作）
		openGuardedDoor();

		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
		if (sprite != null){
			sprite.killAndErase();
		}
		destroy();
	}

	/** 解锁所守卫房间：LOCKED_DOOR → DOOR（幂等；门已开时不做任何事）。 */
	private void openGuardedDoor(){
		if (Dungeon.level != null && doorCell >= 0
				&& Dungeon.level.map[doorCell] == Terrain.LOCKED_DOOR){
			Level.set( doorCell, Terrain.DOOR );
			GameScene.updateMap( doorCell );
			if (Dungeon.hero != null){
				Dungeon.observe();
			}
		}
	}

	//地图最远可通行格（朴素网格距离）
	private int farthestPassableCell(){
		Level lvl = Dungeon.level;
		int best = pos;
		int bestD = -1;
		for (int i = 0; i < lvl.length(); i++){
			if (lvl.passable[i] && !lvl.solid[i]){
				int d = lvl.distance( pos, i );
				if (d > bestD){
					bestD = d;
					best = i;
				}
			}
		}
		return best;
	}

	//守卫离开不算击杀：不产生经验/统计/图鉴等
	@Override
	public void destroy() {
		HP = 0;
		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );
	}

	private static final String DOOR_CELL   = "door_cell";
	private static final String FLEEING     = "fleeing";
	private static final String FLEE_TARGET = "flee_target";
	private static final String LEAVE_DONE  = "leave_done";
	private static final String FLEE_TURNS  = "flee_turns";
	private static final String LAST_FLEE_POS = "last_flee_pos";
	private static final String TALK_TRIED  = "talk_tried";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DOOR_CELL, doorCell );
		bundle.put( FLEEING, fleeing );
		bundle.put( FLEE_TARGET, fleeTarget );
		bundle.put( LEAVE_DONE, leaveDone );
		bundle.put( FLEE_TURNS, fleeTurns );
		bundle.put( LAST_FLEE_POS, lastFleePos );
		bundle.put( TALK_TRIED, talkTried );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		doorCell = bundle.getInt( DOOR_CELL );
		fleeing = bundle.getBoolean( FLEEING );
		fleeTarget = bundle.getInt( FLEE_TARGET );
		leaveDone = bundle.getBoolean( LEAVE_DONE );
		fleeTurns = bundle.getInt( FLEE_TURNS );
		lastFleePos = bundle.getInt( LAST_FLEE_POS );
		talkTried = bundle.getBoolean( TALK_TRIED );   //旧档无键 = false
	}
}
