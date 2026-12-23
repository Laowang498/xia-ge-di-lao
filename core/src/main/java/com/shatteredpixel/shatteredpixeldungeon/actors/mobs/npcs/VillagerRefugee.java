/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom NPC for Ruined City escort quest.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChargingGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVillagerRefuge;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVillagerReward;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/**
 * 破败城市锁房里的落难村民（护送任务）。
 *
 * 与悲伤幽灵同款交互范式：
 *  - 初始对话（WndVillagerRefuge）→ 任务开始 → 村民自动向上行楼梯（本层入口）寻路；
 *  - 每走过 30% 路程，在距其 6~9 格环刷新 3~5 只本阶段怪物朝其赶来（第二波固定含 2 只精英）；
 *  - 到达楼梯且 4 格内无怪 → 可交互弹出同款奖励窗（WndVillagerReward，掉落与幽灵一致）；
 *  - 领奖后村民走到楼梯格消失。
 *
 * 护送途中：2 格内有敌人时原地戒备不移动；每 3 回合回复 2 点血量。
 * 村民 60 血、不攻击、只移动；玩家无法攻击它；追击怪可伤害它。
 * 护送开始后村民转为 ALLY 阵营 —— 怪物天然会视其为目标；
 * 波次怪直接以 HUNTING 指向村民（enemy/target 锁定），关闭视野也会一路赶来。
 *
 * 到达楼梯口完成瞬间：村民会发起一次「奥术飞弹」齐射 —— 向玩家视野内所有敌对单位挨个发射，
 * 每发 99 点魔法伤害（标准魔法伤害口径：无视物理护甲，可被抗魔/奥术护甲/魔法免疫减免）。
 * 齐射逐发结算（每回合 1 发、有先后间隔），期间不开放领奖交互，清场完毕后才恢复正常完成流程。
 */
public class VillagerRefugee extends NPC {

	//齐射：每发伤害（标准魔法伤害口径）
	private static final int BARRAGE_DAMAGE = 99;

	/**
	 * 齐射期间保护（玩家口径 2026-10-30）：村民进入发射飞弹状态时
	 * 立即回满血并获得 5 回合无敌（避免它一边站桩齐射一边被追击怪打死）。
	 */
	private static final float BARRAGE_INVULN_TURNS = 5f;

	{
		spriteClass = ShopkeeperSprite.class;

		HP = HT = 60;
		EXP = 0;

		//和悲伤幽灵一样标记 LARGE，避免堵住楼梯口/门缝
		properties.add( Property.LARGE );

		state = PASSIVE;
	}

	//护送状态
	protected boolean escorting = false;   //任务进行中（向楼梯赶路）
	protected boolean settled  = false;    //已到楼梯且4内无怪（可领奖）
	protected boolean leaving  = false;    //领取奖励后走向楼梯格消失
	protected boolean dead     = false;    //死亡清理重入标记（防重复结算）
	protected boolean hinted   = false;    //进入楼层时的"求救声"提示是否已播报（只播一次）

	//路程与波次
	private int initialDist = -1;        //任务开始时的最短路径距离（村民→上行楼梯）
	private int waveMask    = 0;         //已触发波次位掩码（bit0=30% bit1=60% bit2=90%）
	private int regenTurns  = 0;         //护送期回血计时（每2回合+1血）

	//到达楼梯口的奥术飞弹齐射
	private boolean barrageFired  = false;   //本次护送是否已发起齐射（只触发一次）
	private boolean barrageActive = false;   //齐射进行中（逐发发射）
	private final ArrayList<Integer> barrageTargets = new ArrayList<>(); //目标 id 队列（到达瞬间的快照）

	/** 任务开始：转 ALLY、算初始路程、生成奖励。 */
	public void startEscort(){
		if (escorting) return;
		escorting = true;
		alignment = Alignment.ALLY;
		initialDist = Math.max( 1, distanceTo( Dungeon.level.entrance() ) );
		Quest.give();
	}

	/** 领取奖励后：开始走向楼梯格（在 act 中执行）。 */
	public void startLeaving(){
		leaving = true;
	}

	@Override
	protected boolean act() {

		//玩家进入有村民事件的楼层：播报一次远处求救声（每个村民只播一次，随存档保留）
		if (!hinted){
			hinted = true;
			GLog.w( Messages.get( this, "distant_cry" ) );
		}

		//护送期间：每3回合回复2点血量
		if (escorting && ++regenTurns >= 3){
			regenTurns = 0;
			heal( 2 );
		}

		if (leaving){
			return leaveAct();
		}

		//未开始护送 / 已结算：原地待命
		if (!escorting || settled){
			sprite.turnTo( pos, Dungeon.hero.pos );
			spend( TICK );
			return true;
		}

		Level level = Dungeon.level;
		int entrance = level.entrance();

		//已到达楼梯（或相邻）
		if (pos == entrance || level.distance( pos, entrance ) <= 1){

			//到达完成瞬间：发起一次奥术飞弹齐射，逐发清掉玩家视野内的敌人
			if (!barrageFired){
				startBarrage();
			}
			if (barrageActive){
				return barrageAct();
			}

			if (enemiesWithin( 4 )){
				//4格内有怪：等待清场，不结算
				spend( TICK );
				return true;
			}
			settled = true;
			GLog.p( Messages.get( this, "completed_msg" ) );
			spend( TICK );
			return true;
		}

		//进度波次判定
		updateWaves( level, entrance );

		//2格内有敌人：原地戒备，不移动（等玩家清场；领奖后的离场段不受此限制）
		if (enemiesWithin( 2 )){
			spend( TICK );
			return true;
		}

		//新设定：护送期间村民不会离开玩家 2 格范围（切比雪夫格距离）。
		// - 若已被拉开 >2 格：先朝玩家方向回走，保证不掉队；
		// - 正常朝上行楼梯走一格，但若该步会走出 2 格范围，则原地等玩家靠近。
		Hero hero = Dungeon.hero;
		boolean heroValid = hero != null && hero.isAlive();
		int heroDist = heroValid ? level.distance( pos, hero.pos ) : 0;

		int oldPos = pos;
		int step;
		if (heroValid && heroDist > 2){
			step = Dungeon.findStep( this, hero.pos, level.passable, level.heroFOV, false );
		} else {
			step = Dungeon.findStep( this, entrance, level.passable, level.heroFOV, false );
			//该步会让村民离开玩家 2 格 → 不迈这一步，原地等待
			if (step != -1 && heroValid && level.distance( step, hero.pos ) > 2){
				step = -1;
			}
		}
		if (step != -1 && step != pos && level.passable[step] && Actor.findChar( step ) == null){
			move( step, false );
			moveSprite( oldPos, pos );
			spend( 1f / speed() );
		} else {
			//寻路受阻（被堵/无路）或超出玩家 2 格范围：原地等待
			spend( TICK );
		}
		return true;
	}

	/** 领取奖励后：走到上行楼梯格然后消失。 */
	private boolean leaveAct(){
		Level level = Dungeon.level;
		int entrance = level.entrance();
		//必须真正踩到楼梯格才消失，保证"移动到楼梯口再消失"的观感（不再用 distance<=1 提前消失）
		if (pos == entrance){
			disappear();
			return true;
		}
		int oldPos = pos;
		int step = Dungeon.findStep( this, entrance, level.passable, level.heroFOV, false );
		if (step != -1 && level.passable[step] && Actor.findChar( step ) == null){
			move( step, false );
			moveSprite( oldPos, pos );
			spend( TICK );
		} else if (step == -1){
			//楼梯格已被占/无路可走（findStep 返回 -1）：不再卡住，就地消失
			disappear();
		} else {
			//被玩家/其他单位堵住：原地等一回合，让开后继续走向楼梯再消失
			spend( TICK );
		}
		return true;
	}

	/** 完成任务：从楼层移除并销毁（不走击杀结算）。 */
	protected void disappear(){
		if (sprite != null){
			sprite.killAndErase();
		}
		Quest.complete();
		//完成村民护送 → 解锁骑士职业（未解锁时由 KnightRefugee 替换村民）
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateKnightUnlock();
		//弓箭手任务：完成一次村民护送（推进护送类任务进度）
		com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onEscortCompleted();
		destroy();
	}

	//=====================================================
	// 到达楼梯口的奥术飞弹齐射
	//=====================================================

	/**
	 * 到达完成瞬间：快照玩家视野范围内的所有敌对单位，进入逐发齐射状态。
	 * 视野快照只在到达那一刻取一次；之后新进入视野的敌人不补射（与"到达楼层后"语义一致）。
	 */
	private void startBarrage(){
		barrageFired = true;
		barrageTargets.clear();

		Level level = Dungeon.level;
		for (Mob m : level.mobs){
			if (m == this || !m.isAlive()) continue;
			if (m.alignment != Alignment.ENEMY) continue;
			if (m.pos < 0 || m.pos >= level.length()) continue;
			if (!level.heroFOV[m.pos]) continue;   //仅玩家视野范围内
			barrageTargets.add( m.id() );
		}

		barrageActive = !barrageTargets.isEmpty();
		if (barrageActive){
			//齐射期间保护：回满血 + 5 回合无敌（Invulnerability 走 Char.damage 的统一无敌分支）
			HP = HT;
			Buff.prolong( this, Invulnerability.class, BARRAGE_INVULN_TURNS );
			GLog.p( Messages.get( this, "barrage_guard" ) );
			GLog.w( Messages.get( this, "barrage_start" ) );
		}
	}

	/**
	 * 逐发射击：每回合射出 1 发奥术飞弹，弹道命中那一刻才结算 99 点魔法伤害
	 * （伤害源 LegendMagic 已登记 AntiMagic.RESISTS → 标准魔法伤害：无视物理护甲，可被抗魔等减免）。
	 */
	private boolean barrageAct(){
		//取队首仍存活的目标，顺带丢弃已死亡/已消失的目标
		Char target = null;
		while (!barrageTargets.isEmpty()){
			Actor actor = Actor.findById( barrageTargets.remove( 0 ) );
			if (actor instanceof Char){
				Char c = (Char) actor;
				if (c.isAlive()){
					target = c;
					break;
				}
			}
		}

		if (target == null){
			barrageActive = false;
			spend( TICK );
			return true;
		}

		final Char victim = target;
		if (sprite != null){
			sprite.turnTo( pos, victim.pos );
		}

		if (sprite != null && sprite.parent != null){
			MagicMissile.boltFromChar( sprite.parent, MagicMissile.MAGIC_MISSILE, sprite, victim.pos,
					new Callback() {
						@Override
						public void call(){
							//弹道命中时结算
							if (victim.isAlive()){
								victim.damage( BARRAGE_DAMAGE, new LegendTalentFuncs.LegendMagic() );
							}
						}
					} );
		} else if (victim.isAlive()){
			//无精灵（极罕见）：直接结算，保证逻辑不丢
			victim.damage( BARRAGE_DAMAGE, new LegendTalentFuncs.LegendMagic() );
		}
		Sample.INSTANCE.play( Assets.Sounds.ZAP );

		spend( TICK );  //1 发 / 回合 —— 挨个发射、有间隔
		return true;
	}

	/** 波次进度判定：跨 30%/60%/90% 各触发一波。 */
	private void updateWaves( Level level, int entrance ){
		int curDist = Math.max( 0, level.distance( pos, entrance ) );
		int traveled = Math.max( 0, initialDist - curDist );
		float pct = initialDist <= 0 ? 1f : Math.min( 1f, (float)traveled / initialDist );

		if (pct >= 0.9f && (waveMask & 0b100) == 0){
			waveMask |= 0b100;
			spawnWave( 2 ); //90%：普通一波
		} else if (pct >= 0.6f && (waveMask & 0b010) == 0){
			waveMask |= 0b010;
			spawnWave( 1 ); //60%：第二波，3~5只中固定2只本阶段精英
		} else if (pct >= 0.3f && (waveMask & 0b001) == 0){
			waveMask |= 0b001;
			spawnWave( 0 ); //30%：第一波
		}
	}

	/** 刷新一波朝村民赶来的怪物。 waveIndex：0/1/2。 */
	private void spawnWave( int waveIndex ){
		Level level = Dungeon.level;

		int need = Random.IntRange( 3, 5 );

		//距村民 6~9 格环的随机空位
		ArrayList<Integer> cells = ringCells( level, pos, 6, 9, need );
		if (cells.isEmpty()){
			//兜底：缩到 3~9 环找空位
			cells = ringCells( level, pos, 3, 9, need );
		}
		if (cells.isEmpty()) return;

		GLog.w( Messages.get( this, waveIndex == 1 ? "elite_msg" : "wave_msg" ) );

		for (int i = 0; i < cells.size(); i++){
			//第二波（waveIndex==1）：前两只固定为本阶段精英
			if (waveIndex == 1 && i < 2){
				spawnChaser( chooseElite(), cells.get( i ) );
			} else {
				spawnChaser( chooseRandom(), cells.get( i ) );
			}
		}
	}

	/** 生成一只锁定村民的追击怪（HUNTING + enemy=村民）。 */
	private void spawnChaser( Class<? extends Mob> cls, int cell ){
		if (cls == null) return;
		Mob mob = Reflection.newInstance( cls );
		if (mob == null) return;
		mob.pos = cell;
		mob.aggro( this );       //enemy=村民 + state=HUNTING
		forceTarget( mob, pos ); //未入视野时的寻路目标（protected target，反射写入）
		GameScene.add( mob );
		if (mob.sprite != null){
			mob.sprite.showLost();
		}
	}

	/** 反射写入 Mob.target（protected），让追击怪关闭视野也能朝村民赶来。 */
	private void forceTarget( Mob mob, int cell ){
		try {
			java.lang.reflect.Field f = Mob.class.getDeclaredField( "target" );
			f.setAccessible( true );
			f.setInt( mob, cell );
		} catch (Exception e){
			//失败不致命：怪进入视野后会自行锁定目标
		}
	}

	/** 在 center 的 [minR..maxR] 环形带内找 need 个可通行空位（随机乱序取前 need）。 */
	private ArrayList<Integer> ringCells( Level level, int center, int minR, int maxR, int need ){
		ArrayList<Integer> candidates = new ArrayList<>();
		int W = level.width();
		int cx = center % W, cy = center / W;
		for (int y = Math.max( 0, cy - maxR ); y <= Math.min( level.height() - 1, cy + maxR ); y++){
			for (int x = Math.max( 0, cx - maxR ); x <= Math.min( W - 1, cx + maxR ); x++){
				int c = x + y * W;
				if (c == center) continue;
				int dx = Math.abs( x - cx ), dy = Math.abs( y - cy );
				int ring = Math.max( dx, dy );
				if (ring < minR || ring > maxR) continue;
				if (!level.passable[c] || level.solid[c]) continue;
				if (Actor.findChar( c ) != null) continue;
				//钥匙房/锁房：未开门前不刷追击怪（否则怪会被锁死在房内）
				if (level.isInUnopenedLockedRoom( c )) continue;
				candidates.add( c );
			}
		}
		Random.shuffle( candidates );
		int n = Math.min( need, candidates.size() );
		return new ArrayList<>( candidates.subList( 0, n ) );
	}

	/** 本阶段稀有/精英单位：持盾骷髅、巨型蓄能史莱姆（6~9层）、狙击守卫（9层）。 */
	private Class<? extends Mob> chooseElite(){
		ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
		pool.add( ShieldSkeleton.class );
		pool.add( ChargingGiantSlime.class );
		if (Dungeon.depth == 9){
			pool.add( SniperGuard.class );
		}
		return Random.element( pool );
	}

	/** 本阶段随怪：本层实际刷怪池。 */
	private Class<? extends Mob> chooseRandom(){
		ArrayList<Class<? extends Mob>> rotation = MobSpawner.getMobRotation( Dungeon.depth );
		if (rotation.isEmpty()){
			return ShieldSkeleton.class;
		}
		return Random.element( rotation );
	}

	/** 村民→格子的最短路径距离。 */
	private int distanceTo( int cell ){
		Level level = Dungeon.level;
		PathFinder.buildDistanceMap( pos, level.passable, Integer.MAX_VALUE );
		int d = PathFinder.distance[cell];
		return d == Integer.MAX_VALUE ? level.distance( pos, cell ) : d;
	}

	/** 距村民 radius 范围内是否有敌对怪（ENEMY 阵营）。 */
	protected boolean enemiesWithin( int radius ){
		for (Mob m : Dungeon.level.mobs){
			if (m == this || !m.isAlive()) continue;
			if (m.alignment != Alignment.ENEMY) continue;
			if (Dungeon.level.distance( pos, m.pos ) <= radius){
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean interact( Char c ) {
		sprite.turnTo( pos, c.pos );

		if (c != Dungeon.hero){
			return true;
		}

		//齐射进行中：只给提示，暂不开放领奖（清场完毕后再开放）
		if (barrageActive){
			GLog.i( Messages.get( this, "barrage_active" ) );
			return true;
		}

		//可领奖条件改为"点击瞬间"即时判定，不再等自身 act() 把 settled 置位，
		//避免村民已到楼梯口却因时序/残留怪导致无法打开奖励界面
		boolean atStairs = pos == Dungeon.level.entrance()
				|| Dungeon.level.distance( pos, Dungeon.level.entrance() ) <= 1;

		if (Quest.given) {
			if (leaving){
				//领取后正在离开：不再响应
				return true;
			}
			if (atStairs && !enemiesWithin( 4 )){
				//已到楼梯口且周边安全：弹悲伤幽灵同款奖励界面
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndVillagerReward( VillagerRefugee.this ) );
					}
				});
			} else if (atStairs){
				GLog.w( Messages.get( this, "settled_threat" ) );
			} else if (Dungeon.level.adjacent( pos, c.pos ) && Dungeon.hero != null
					&& Dungeon.hero.ready && Dungeon.hero.curAction == null){
				//赶路中（未到楼梯口）：相邻点击 → 与村民互换位置（玩家消耗 1 回合，村民继续赶路）
				swapWithHero( Dungeon.hero );
			} else {
				GLog.i( Messages.get( this, "escort_active" ) );
			}
		} else {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndVillagerRefuge( VillagerRefugee.this ){
						@Override
						public void hide() {
							super.hide();
							if (VillagerRefugee.this.isAlive()){
								VillagerRefugee.this.startEscort();
								GLog.i( Messages.get( VillagerRefugee.this, "start_moving" ) );
							}
						}
					} );
				}
			});
		}

		return true;
	}

	/**
	 * 与英雄互换位置（护送赶路中由英雄点击触发）：
	 * 双方数据位置与精灵同步互换；英雄消耗 1 回合（回合结束），村民不额外消耗、继续赶路。
	 */
	private void swapWithHero( Hero hero ){
		int villagerPos = pos;
		int heroPos = hero.pos;
		if (villagerPos == heroPos || !hero.isAlive()) return;

		//村民 → 英雄原格
		move( heroPos, false );
		moveSprite( villagerPos, pos );

		//英雄 → 村民原格（瞬移语义：直接放置精灵，避免与移动动画冲突）
		hero.move( villagerPos, false );
		if (hero.sprite != null){
			//先打断可能仍在播放的走路补间：PosTweener 会继续改写 x/y，
			//只 place 不打断会让英雄「数据已换位、图片还停在原格」
			hero.sprite.interruptMotion();
			hero.sprite.place( villagerPos );
		}
		GameScene.updateFog();

		GLog.i( Messages.get( this, "swap_pos" ) );
		hero.spendAndNext( 1f );
	}

	//村民死亡 = 任务失败（不结算、不产生击杀统计），本层消失，后续破败城市楼层可再触发
	@Override
	public void die( Object cause ) {
		//【关键】Char.damage() 只在 !isAlive() 时才调用 die()，因此绝不能用 isAlive() 做重入判断，
		//否则守卫恒真 → 死亡清理永不执行：精灵残留、任务不失败、村民滞留 mobs/Actor，
		//死亡被掩盖成"到达楼梯口"，玩家再点它永远零反应（Hero.actInteract 的 isAlive 门禁）。
		if (dead) return;
		dead = true;
		if (escorting && !leaving){
			GLog.n( Messages.get( this, "died_msg" ) );
		}
		if (sprite != null){
			sprite.killAndErase();
		}
		Quest.fail();
		destroy();
	}

	@Override
	public void destroy() {
		HP = 0;
		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );
	}

	//不闪避、无免伤、不攻击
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

	//玩家无法攻击村民（防误杀）；其余伤害（怪物追击等）正常生效
	//受到敌方单位伤害且存活时立即反击一次（不消耗村民回合）
	@Override
	public void damage( int dmg, Object src ) {
		if (!isAlive() || dmg < 0) return;
		if (src instanceof Hero) return;
		//齐射无敌期间：Char.damage 会走「无敌」分支直接跳过结算；
		//此时不算「受到伤害」，也就不触发反击（否则每挨一下都白打敌人一次）
		boolean invulnerable = buff( Invulnerability.class ) != null;
		super.damage( dmg, src );
		if (invulnerable) return;

		//反击：伤害来源为存活敌对单位、村民也存活 → 反击该敌人
		if (isAlive() && src instanceof Char && src != this){
			Char attacker = (Char) src;
			if (attacker.alignment == Alignment.ENEMY && attacker.isAlive()){
				counterAttack( attacker );
			}
		}
	}

	/**
	 * 村民反击：命中率 20 掷骰（vs 目标 defenseSkill，非必中）；
	 * 命中后造成 1~8 点物理伤害（按目标护甲减免），并沿“村民→敌人”背向击退最多 2 格；
	 * 一格都没推动（无法击退）→ 眩晕（Paralysis）2 回合。燃烧/毒气等无归属伤害（src 非 Char）不触发。
	 */
	private void counterAttack( Char target ){
		//命中判定：与 Char.hit() 同款骰法（参照 BoomZombie 固定命中骰范式）
		float acuRoll = Random.Float( 20f );
		if (acuRoll < Random.Float( Math.max( 0, target.defenseSkill( this ) ) )
				* AscensionChallenge.statModifier( target )){
			return; //未命中，无后续
		}

		//转向敌人（表现）
		if (sprite != null){
			sprite.turnTo( pos, target.pos );
		}

		//1~8 点物理伤害（按目标护甲减免，减免后 <=0 则不结算飘字）
		int damage = Math.max( 0, Random.NormalIntRange( 1, 8 ) - target.drRoll() );
		if (damage > 0){
			target.damage( damage, this );
		}

		//击退最多 2 格：沿“村民→敌人”方向逐格推进（遇墙/占用即停；参照 TerminatorSkillFuncs.knockBack 范式）
		int w = Dungeon.level.width();
		int dx = Integer.signum( (target.pos % w) - (pos % w) );
		int dy = Integer.signum( (target.pos / w) - (pos / w) );
		int step = dx + dy * w;

		int dest = target.pos;
		for (int i = 0; i < 2; i++){
			int next = dest + step;
			if (next < 0 || next >= Dungeon.level.length()) break;
			//横向回绕检查（相邻格列差必 <=1，防止跨行瞬移）
			if (Math.abs( (next % w) - (dest % w) ) > 1) break;
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) break;
			if (Char.hasProp( target, Char.Property.LARGE ) && !Dungeon.level.openSpace[next]) break;
			if (Actor.findChar( next ) != null) break;
			dest = next;
		}

		if (dest == target.pos){
			//无法击退 → 眩晕 2 回合
			Buff.prolong( target, Paralysis.class, 2f );
		} else {
			ScrollOfTeleportation.appear( target, dest );
		}
	}

	//免疫负面效果（防被控制导致无法护送）
	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff != null && buff.type == Buff.buffType.NEGATIVE && !(buff instanceof Curse)){
			return false;
		}
		return super.add( buff );
	}

	@Override
	public boolean reset() {
		return true;
	}

	private static final String ESCORTING   = "escorting";
	private static final String SETTLED     = "settled";
	private static final String LEAVING     = "leaving";
	private static final String INITIAL_DIST= "initial_dist";
	private static final String WAVE_MASK   = "wave_mask";
	private static final String REGEN_TURNS = "regen_turns";
	private static final String HINTED      = "hinted";
	private static final String BARRAGE_FIRED   = "barrage_fired";
	private static final String BARRAGE_ACTIVE  = "barrage_active";
	private static final String BARRAGE_TARGETS = "barrage_targets";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ESCORTING, escorting );
		bundle.put( SETTLED, settled );
		bundle.put( LEAVING, leaving );
		bundle.put( INITIAL_DIST, initialDist );
		bundle.put( WAVE_MASK, waveMask );
		bundle.put( REGEN_TURNS, regenTurns );
		bundle.put( HINTED, hinted );
		bundle.put( BARRAGE_FIRED, barrageFired );
		bundle.put( BARRAGE_ACTIVE, barrageActive );
		int[] targets = new int[barrageTargets.size()];
		for (int i = 0; i < targets.length; i++){
			targets[i] = barrageTargets.get( i );
		}
		bundle.put( BARRAGE_TARGETS, targets );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		escorting = bundle.getBoolean( ESCORTING );
		settled = bundle.getBoolean( SETTLED );
		leaving = bundle.getBoolean( LEAVING );
		initialDist = bundle.getInt( INITIAL_DIST );
		waveMask = bundle.getInt( WAVE_MASK );
		regenTurns = bundle.getInt( REGEN_TURNS );
		hinted = bundle.getBoolean( HINTED );
		barrageFired = bundle.getBoolean( BARRAGE_FIRED );
		barrageActive = bundle.getBoolean( BARRAGE_ACTIVE );
		barrageTargets.clear();
		if (bundle.contains( BARRAGE_TARGETS )){
			for (int id : bundle.getIntArray( BARRAGE_TARGETS )){
				barrageTargets.add( id );
			}
		}
		//读档兜底：队列空则不可能还在齐射中
		if (barrageTargets.isEmpty()){
			barrageActive = false;
		}
	}

	//=====================================================
	// 任务状态（仿 Ghost.Quest 静态+存档）
	//=====================================================
	public static class Quest {

		private static boolean spawned;     //本局是否已放置过锁房
		private static boolean given;       //任务是否已开始
		private static boolean failed;      //村民死亡（标记用，不阻止后续楼层重试）
		private static int targetFloor = -1;//本章节村民事件的目标楼层（6~9，本局固定）

		public static Weapon weapon;
		public static Armor armor;
		public static Weapon.Enchantment enchant;
		public static Armor.Glyph glyph;

		public static void reset() {
			spawned = false;
			given = false;
			failed = false;
			targetFloor = -1;
			weapon = null;
			armor = null;
			enchant = null;
			glyph = null;
		}

		/**
		 * 破败城市：整个章节（6~9 层）**必定有一层**刷新村民事件——随机定层、本局固定；
		 * 目标层错过（村民阵亡 / 房间未能放下）时在 [当前层, 9] 内重新定层，保证章节内一定出现过一次。
		 * 仅由 RuinedCityLevel.initRooms 调用。
		 */
		public static boolean shouldSpawnForFloor(){
			if (spawned || given) return false;
			int depth = Dungeon.depth;
			if (depth < 6 || depth > 9) return false;
			if (targetFloor < 6 || targetFloor > 9 || depth > targetFloor){
				targetFloor = depth + Random.Int( 9 - depth + 1 );
			}
			return depth == targetFloor;
		}

		/** 锁房已放置。 */
		public static void markSpawned(){
			spawned = true;
		}

		/** 任务开始。 */
		private static void give(){
			given = true;
			generateRewards();
		}

		@SuppressWarnings({"unchecked"})
		/** 生成奖励（与悲伤幽灵逻辑完全一致，含成长之矛/死亡之刃改写）。 */
		private static void generateRewards(){
			//50%:tier2, 30%:tier3, 15%:tier4, 5%:tier5
			switch (Random.chances(new float[]{0, 0, 10, 6, 3, 1})){
				default:
				case 2: armor = new LeatherArmor(); break;
				case 3: armor = new MailArmor();    break;
				case 4: armor = new ScaleArmor();   break;
				case 5: armor = (Armor) Reflection.newInstance( Generator.pickArmorClass( 4 ) );   break;
			}
			int wepTier = Random.chances(new float[]{0, 0, 10, 6, 3, 1});

			//成长之矛：50% 概率替换，等级沿用 0~3 规则
			if (Random.Float() < 0.5f){
				//天狗的魔术剑：35% 概率代替成长之矛出现
				if (Random.Float() < 0.35f){
					weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword();
				} else {
					weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear();
				}
			//火焰沙漠之鹰（2026-11-02）：3 阶奖励分支 10% 改写，需营地/花园已解锁
			} else if (wepTier == 3
					&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class)
					&& Random.Float() < 0.10f){
				weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle();
			//死亡之刃：摇到 5 阶奖励时 50% 改写
			} else if (wepTier == 5 && Random.Float() < 0.5f){
				weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DeathBlade();
			} else {
				weapon = (Weapon) Generator.random(Generator.wepTiers[wepTier - 1]);
			}

			weapon.level(0);
			weapon.enchant(null);
			weapon.cursed = false;
			//沙漠之鹰系（2026-11-02）：词条挑战下附带随机词条
			if (weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle){
				com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(weapon);
			}

			//50%:+0, 30%:+1, 15%:+2, 5%:+3
			float itemLevelRoll = Random.Float();
			int itemLevel;
			if (itemLevelRoll < 0.5f){
				itemLevel = 0;
			} else if (itemLevelRoll < 0.8f){
				itemLevel = 1;
			} else if (itemLevelRoll < 0.95f){
				itemLevel = 2;
			} else {
				itemLevel = 3;
			}
			weapon.upgrade(itemLevel);
			armor.upgrade(itemLevel);

			//20% base chance to be enchanted
			enchant = Weapon.Enchantment.randomFor( weapon );
			glyph = Armor.Glyph.random();

			float enchantRoll = Random.Float();
			if (enchantRoll > 0.2f * ParchmentScrap.enchantChanceMultiplier()){
				enchant = null;
				glyph = null;
			}

			//词条挑战：事件奖励必出词条（escalation=0.4，3 条以上的概率略降；非词条模式静默跳过）
			AffixRoller.tryAffix(weapon, false, 0.4f);
			AffixRoller.tryAffix(armor, false, 0.4f);
		}

		/** 村民死亡：本层消失，允许后续破败城市楼层重新出现（重新定层）。 */
		public static void fail(){
			given = false;
			failed = true;
			spawned = false;
			targetFloor = -1;
			weapon = null;
			armor = null;
			enchant = null;
			glyph = null;
		}

		/** 领取奖励完成：本局不再出现。 */
		public static void complete(){
			given = false;
			spawned = true;
			weapon = null;
			armor = null;
			enchant = null;
			glyph = null;
		}

		private static final String NODE = "villagerRefugee";

		private static final String SPAWNED = "spawned";
		private static final String GIVEN   = "given";
		private static final String FAILED  = "failed";
		private static final String TARGET_FLOOR = "target_floor";
		private static final String WEAPON  = "weapon";
		private static final String ARMOR   = "armor";
		private static final String ENCHANT = "enchant";
		private static final String GLYPH   = "glyph";

		public static void storeInBundle( Bundle bundle ) {
			Bundle node = new Bundle();

			node.put( SPAWNED, spawned );
			node.put( TARGET_FLOOR, targetFloor );
			if (spawned || failed){
				node.put( GIVEN, given );
				node.put( FAILED, failed );
			}
			if (given){
				node.put( WEAPON, weapon );
				node.put( ARMOR, armor );
				if (enchant != null){
					node.put( ENCHANT, enchant );
					node.put( GLYPH, glyph );
				}
			}

			bundle.put( NODE, node );
		}

		public static void restoreFromBundle( Bundle bundle ) {
			Bundle node = bundle.getBundle( NODE );

			if (!node.isNull() && (spawned = node.getBoolean( SPAWNED ))) {
				given = node.getBoolean( GIVEN );
				failed = node.getBoolean( FAILED );

				if (given){
					weapon = (Weapon)node.get( WEAPON );
					armor = (Armor)node.get( ARMOR );

					if (node.contains(ENCHANT)) {
						enchant = (Weapon.Enchantment) node.get(ENCHANT);
						glyph   = (Armor.Glyph) node.get(GLYPH);
					}
				}
			} else {
				reset();
			}
			//目标层也要随存档保留：否则未放置阶段读档会重新定层，导致村民事件提前/错位
			if (node.contains( TARGET_FLOOR )){
				targetFloor = node.getInt( TARGET_FLOOR );
			}
		}
	}
}