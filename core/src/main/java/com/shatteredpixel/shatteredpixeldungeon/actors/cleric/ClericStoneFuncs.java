/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·牧师（CLERIC）方向运行时逻辑：
 *   方向1【治愈牧师】：灼热之光 → 光耀敌人物理攻击追加火焰伤害 + 护盾（血少则改治疗）；
 *                      神圣感知 → 备用药水（每新层保底 1 瓶小治疗药水；+2 持续治疗每跳对 3×3 造成等量魔法伤害，亡灵 +35%）。
 *   方向2【月影教派】：灼热之光 → 暗影法球（40/35 回合生成、上限 3、环绕悬浮、远程命中发射、光耀目标逐颗依次发射 0.2s）；
 *                      神圣感知 → 月光照耀（法典主动法术；10 回合视野扩大 200% + 敌人伤害 -10%/-15%；随后自身失明 10 回合）。
 *
 * 设计约束（与既有战士/盗贼/决斗家方向一致）：
 *  - 不新增天赋槽，复用被改造天赋（SEARING_LIGHT / DIVINE_SENSE）的既有点数（0/1/2），天赋名与效果按方向替换。
 *  - stoneDirection==0 或非牧师时，所有入口均为无副作用直通，原版天赋与其它职业行为完全不受影响。
 *  - 所有伤害源按项目口径注册进 items.armor.glyphs.AntiMagic.RESISTS（魔法口径：魔抗/法术增幅自动生效）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.cleric;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class ClericStoneFuncs {

	private ClericStoneFuncs(){
		//工具类：禁止实例化
	}

	//======================================================================
	// 数值表（+1 / +2 两档 ⇒ 下标 0 / 1）
	//======================================================================

	/** 灼热之光·治愈牧师：火焰伤害（+1:+2 / +2:+3） */
	private static final int[] SEARING_FIRE = { 2, 3 };
	/** 灼热之光·治愈牧师：护盾值（血量 <50% 时改为等量治疗）（+1:+3 / +2:+5） */
	private static final int[] SEARING_SHIELD = { 3, 5 };

	/** 暗影法球：生成间隔回合（+1:40 / +2:35） */
	private static final float[] ORB_INTERVAL = { 40f, 35f };
	/** 暗影法球：单颗魔法伤害区间（+1:3~8 / +2:4~12） */
	private static final int[] ORB_DMG_MIN = { 3, 4 };
	private static final int[] ORB_DMG_MAX = { 8, 12 };
	/** 暗影法球：上限（玩家设定 2026-10-15） */
	public static final int ORB_MAX = 3;
	/** 暗影法球：光耀目标逐颗发射的间隔（秒，玩家设定 0.2s） */
	private static final float ORB_FIRE_GAP = 0.2f;
	/**
	 * 暗影法球：远程命中后延迟起飞的启动时间（秒，玩家设定 0.3s）。
	 * 即「飞弹命中 → 等 0.3s → 法球起飞并带轨迹飞抵目标 → 抵达瞬间才结算伤害」。
	 */
	private static final float ORB_LAUNCH_DELAY = 0.3f;

	/** 备用药水：对亡灵生物的伤害加成（+35%） */
	private static final float UNDEAD_BONUS = 0.35f;

	/** 月光照耀：持续时间（回合） */
	public static final float MOON_DURATION = 10f;
	/** 月光照耀：结束后自身失明回合数 */
	public static final float MOON_BLIND_TURNS = 10f;
	/** 月光照耀：敌人伤害减免比例（+1:10% / +2:15%） */
	private static final float[] MOON_DMG_REDUCE = { 0.10f, 0.15f };
	/** 月光照耀：冷却回合（+1:400 / +2:350） */
	private static final float[] MOON_COOLDOWN = { 400f, 350f };

	/** 天赋档位下标：1 点→0，2 点→1（不足 1 点按 0 处理） */
	private static int tier( Hero hero ){
		return hero.pointsInTalent( Talent.SEARING_LIGHT ) >= 2 ? 1 : 0;
	}

	private static int tierDivine( Hero hero ){
		return hero.pointsInTalent( Talent.DIVINE_SENSE ) >= 2 ? 1 : 0;
	}

	//======================================================================
	// 伤害源（注册进 AntiMagic.RESISTS，见 items/armor/glyphs/AntiMagic.java）
	//======================================================================

	/** 暗影法球伤害源（魔法口径） */
	public static class ShadowOrbMagic {}
	public static final ShadowOrbMagic SHADOW_ORB_MAGIC = new ShadowOrbMagic();

	/** 备用药水·持续治疗 3×3 伤害源（魔法口径） */
	public static class HealBurstMagic {}
	public static final HealBurstMagic HEAL_BURST_MAGIC = new HealBurstMagic();

	//======================================================================
	// 方向1【治愈牧师】· 灼热之光：光耀敌人物理攻击 → 火焰伤害 + 护盾/治疗
	//======================================================================

	/**
	 * 灼热之光（治愈牧师版）命中结算：由 Char.attack 在「命中已被光耀的敌人」分支调用。
	 * 追加固定火焰伤害（走项目统一火焰口径），并按自身血量给护盾或治疗。
	 */
	public static void onSearingLightHit( Hero hero, Char enemy ){
		if (hero == null || enemy == null){
			return;
		}
		int idx = tier( hero );

		ElementalStoneFuncs.dealFireDamage( enemy, SEARING_FIRE[idx], hero );

		int amount = SEARING_SHIELD[idx];
		if (hero.HP * 2 < hero.HT){
			//血量低于 50%：改为治疗
			hero.heal( amount );
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( amount ), FloatingText.HEALING );
			}
		} else {
			Barrier barrier = Buff.affect( hero, Barrier.class );
			barrier.setShield( barrier.shielding() + amount );
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, Integer.toString( amount ) );
			}
		}
	}

	//======================================================================
	// 方向1【治愈牧师】· 备用药水
	//======================================================================

	/** 进入新楼层：每新层保底发放 1 瓶小治疗药水（背包放不下则掉落脚下）。 */
	public static void onNewFloor( Hero hero ){
		if (hero == null || Dungeon.level == null){
			return;
		}
		if (!StoneDirectionFuncs.isClericHealer( hero )){
			return;
		}
		if (hero.pointsInTalent( Talent.DIVINE_SENSE ) < 1){
			return;
		}
		Item bottle = new PotionOfSmallHealing();
		if (!bottle.collect()){
			Dungeon.level.drop( bottle, hero.pos ).sprite.drop();
		}
		GLog.p( Messages.get( ClericStoneFuncs.class, "backup_potion" ) );
	}

	/**
	 * 持续治疗每跳结算（由 Healing.act 调用，即「使用治疗药水每次触发」与「后续持续治疗」同一通道）。
	 * +2 起：对英雄 3×3 范围内的敌人造成等量魔法伤害，对亡灵 +35%。
	 *
	 * @param healed 本次实际回复的血量（等量伤害的基准）
	 */
	public static void onHealingTick( Hero hero, int healed ){
		if (hero == null || healed <= 0 || Dungeon.level == null){
			return;
		}
		if (!StoneDirectionFuncs.isClericHealer( hero )){
			return;
		}
		if (hero.pointsInTalent( Talent.DIVINE_SENSE ) < 2){
			return;
		}

		ArrayList<Integer> cells = new ArrayList<>();
		cells.add( hero.pos );
		for (int n : PathFinder.NEIGHBOURS8){
			cells.add( hero.pos + n );
		}
		for (int c : cells){
			if (c < 0 || c >= Dungeon.level.length()){
				continue;
			}
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			int dmg = healed;
			if (ch.properties().contains( Char.Property.UNDEAD )){
				dmg = Math.round( dmg * (1f + UNDEAD_BONUS) );
			}
			Splash.at( c, 0x9A6CE0, 6 );
			ch.damage( dmg, HEAL_BURST_MAGIC );
		}
	}

	//======================================================================
	// 方向2【月影教派】· 暗影法球
	//======================================================================

	/** 当前影球数量（非月影教派/无追踪器时为 0）。 */
	public static int orbCount( Hero hero ){
		if (hero == null){
			return 0;
		}
		ShadowOrbTracker t = hero.buff( ShadowOrbTracker.class );
		return t == null ? 0 : Math.max( 0, Math.min( ORB_MAX, t.orbs ) );
	}

	/** 确保影球追踪器存在（月影教派 + 已点灼热之光时才有意义）。 */
	public static void ensureOrbTracker( Hero hero ){
		if (hero == null){
			return;
		}
		if (!StoneDirectionFuncs.isClericMoonSect( hero )
				|| hero.pointsInTalent( Talent.SEARING_LIGHT ) < 1){
			ShadowOrbTracker t = hero.buff( ShadowOrbTracker.class );
			if (t != null){
				t.detach();
			}
			return;
		}
		Buff.affect( hero, ShadowOrbTracker.class );
	}

	/**
	 * 远程攻击命中敌人时的暗影法球结算（由 Hero 远程命中链路调用）。
	 * 未点天赋/非月影教派/无影球时为无副作用直通。
	 */
	public static void onRangedHit( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive()){
			return;
		}
		if (!StoneDirectionFuncs.isClericMoonSect( hero )){
			return;
		}
		if (hero.pointsInTalent( Talent.SEARING_LIGHT ) < 1){
			return;
		}
		int count = orbCount( hero );
		if (count <= 0){
			return;
		}
		//被光耀标记：依次发射当前全部影球（间隔 0.2s）；否则只发射 1 颗
		boolean illuminated = enemy.buff( GuidingLight.Illuminated.class ) != null;
		fireOrbs( hero, enemy, illuminated ? count : 1 );
	}

	/**
	 * 逐颗发射（命中后延迟 ORB_LAUNCH_DELAY 起飞，颗与颗之间间隔 ORB_FIRE_GAP）。
	 *
	 * 玩家要求（2026-10-15）：伤害**不在飞弹命中瞬间结算**，而是等法球带轨迹飞抵目标才结算
	 * ⇒ 伤害放在 MagicMissile 抵达回调里（与法杖 onZap 同一模式）。
	 * 影球在「起飞瞬间」消耗（英雄身边的球随之消失，视觉正确）；
	 * 若飞行途中目标已被别处击杀，则本颗落空不结算（不退还，属合理设计）。
	 */
	private static void fireOrbs( final Hero hero, final Char target, final int shots ){
		for (int i = 0; i < shots; i++){
			Actor.addDelayed( new Actor(){
				@Override
				protected boolean act(){
					Actor.remove( this );
					if (Dungeon.level == null || target == null || !target.isAlive() || !hero.isAlive()){
						return true;
					}
					if (!consumeOrb( hero )){
						return true;
					}
					//伤害在起飞时掷点（若落空则自然作废，无副作用）
					int idx = tier( hero );
					final int dmg = Random.NormalIntRange( ORB_DMG_MIN[idx], ORB_DMG_MAX[idx] );
					if (hero.sprite != null && hero.sprite.parent != null){
						//弹道表现：暗影色魔法飞弹飞向目标（SHADOW 自带 ShadowParticle.MISSILE 黑色尾痕），
						//抵达时才结算伤害/紫雾/音效 —— 即「法球飞到了再造成伤害」。
						MagicMissile.boltFromChar( hero.sprite.parent, MagicMissile.SHADOW,
								hero.sprite, target.pos, new Callback() {
							@Override
							public void call(){
								if (Dungeon.level == null || !target.isAlive()){
									return;
								}
								Splash.at( target.pos, 0x8C60D0, 8 );
								Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 1.25f );
								target.damage( dmg, SHADOW_ORB_MAGIC );
							}
						} );
					} else {
						//兜底：拿不到弹道挂点（理论上局内不会发生）时立即结算，避免白吞一颗影球
						Splash.at( target.pos, 0x8C60D0, 8 );
						Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 1.25f );
						target.damage( dmg, SHADOW_ORB_MAGIC );
					}
					return true;
				}
			}, ORB_LAUNCH_DELAY + ORB_FIRE_GAP * i );
		}
	}

	/** 消耗 1 颗影球（成功返回 true）。 */
	private static boolean consumeOrb( Hero hero ){
		ShadowOrbTracker t = hero.buff( ShadowOrbTracker.class );
		if (t == null || t.orbs <= 0){
			return false;
		}
		t.orbs--;
		return true;
	}

	/**
	 * 影球追踪器：挂在英雄身上每回合计时；到点且未满则生成 1 颗。
	 * 非月影教派 / 天赋点数归零时自毁并清空影球。
	 */
	public static class ShadowOrbTracker extends Buff {

		/** 当前影球数量 */
		public int orbs = 0;
		/** 距下一颗影球的剩余回合 */
		public float next = 0f;

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			//形态/方向/天赋失效：清空并自毁
			if (hero == null
					|| !StoneDirectionFuncs.isClericMoonSect( hero )
					|| hero.pointsInTalent( Talent.SEARING_LIGHT ) < 1){
				orbs = 0;
				detach();
				return true;
			}

			int idx = hero.pointsInTalent( Talent.SEARING_LIGHT ) >= 2 ? 1 : 0;
			if (orbs < ORB_MAX){
				if (next <= 0f){
					next = ORB_INTERVAL[idx];
				}
				next -= 1f;
				if (next <= 0f){
					orbs++;
					next = ORB_INTERVAL[idx];
				}
			}

			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE;
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( orbs );
		}

		@Override
		public String desc(){
			return Messages.get( ClericStoneFuncs.class, "orb_buff_desc", orbs, ORB_MAX );
		}

		private static final String ORBS = "orbs";
		private static final String NEXT = "next";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( ORBS, orbs );
			bundle.put( NEXT, next );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			orbs = bundle.getInt( ORBS );
			next = bundle.getFloat( NEXT );
		}
	}

	//======================================================================
	// 方向2【月影教派】· 月光照耀
	//======================================================================

	/**
	 * 每回合观察（由 Dungeon.observe 在重算 FOV 后调用）：月光照耀存续期间**揭示全图**。
	 *
	 * 玩家口径（2026-10-15 修正）：「暂时获得全图的视野（类似探地卷轴的效果）」——
	 * 即照 WndConsole.revealMap 的同款做法把 visited/mapped/discoverable/heroFOV 全部置真 +
	 * 全量刷新迷雾（地形、物品、怪物位置一并可见）。状态结束后由 Tracker.detach() 还原。
	 * 顺带：存续期间新出现的敌人也补挂「月光·削弱」。
	 */
	public static void onObserve( Hero hero, Level level ){
		if (hero == null || level == null || hero.buff( MoonlightShineTracker.class ) == null){
			return;
		}
		int len = level.length();
		for (int i = 0; i < len; i++){
			level.discoverable[i] = true;
			level.mapped[i] = true;
			level.visited[i] = true;
			level.heroFOV[i] = true;
		}
		GameScene.updateFog();

		//存续期间新出现的敌人同样被月光削弱
		for (Char ch : Actor.chars()){
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
					&& ch.buff( MoonlitWeaken.class ) == null){
				Buff.affect( ch, MoonlitWeaken.class, MOON_DURATION );
			}
		}
	}

	/**
	 * 施放「月光照耀」：挂状态 + 记录全图揭示前的快照（供结束还原）+ 给当前所有敌人挂削弱 + 立即揭示一次。
	 * 由 MoonlightShine.onCast 调用。
	 */
	public static void onCastMoonlight( Hero hero ){
		if (hero == null || Dungeon.level == null){
			return;
		}
		Level level = Dungeon.level;
		MoonlightShineTracker t = Buff.prolong( hero, MoonlightShineTracker.class, MOON_DURATION );
		t.captureSnapshot( level );

		for (Char ch : Actor.chars()){
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				Buff.affect( ch, MoonlitWeaken.class, MOON_DURATION );
			}
		}

		onObserve( hero, level );
	}

	/**
	 * 月光照耀伤害减免（由 Hero.damage 在最终伤害落账前调用）：
	 * 仅减免「**身上挂有月光·削弱**的敌人」造成的伤害（伤害削弱以敌人可见 BUFF 的形式体现）。
	 */
	public static int moonlightShineReduce( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0){
			return dmg;
		}
		if (!(src instanceof Char)){
			return dmg;
		}
		Char attacker = (Char) src;
		if (attacker.alignment != Char.Alignment.ENEMY
				|| attacker.buff( MoonlitWeaken.class ) == null){
			return dmg;
		}
		int idx = hero.pointsInTalent( Talent.DIVINE_SENSE ) >= 2 ? 1 : 0;
		return Math.max( 0, Math.round( dmg * (1f - MOON_DMG_REDUCE[idx]) ) );
	}

	/** 月光照耀冷却（+1:400 / +2:350） */
	public static float moonlightCooldown( Hero hero ){
		return MOON_COOLDOWN[ tierDivine( hero ) ];
	}

	/** 月光照耀持续状态：期间揭示全图；到期后还原地图并自身失明 10 回合。 */
	public static class MoonlightShineTracker extends FlavourBuff {

		/** 揭示全图前的快照（仅用于效果结束后还原，不参与任何玩法判定） */
		private boolean[] snapVisited;
		private boolean[] snapMapped;

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		/** 施放瞬间记录地图状态，供 detach 时还原（仅记录未被揭示的原始状态）。 */
		void captureSnapshot( Level level ){
			if (level == null){
				snapVisited = null;
				snapMapped = null;
				return;
			}
			snapVisited = level.visited.clone();
			snapMapped = level.mapped.clone();
		}

		@Override
		public void detach(){
			super.detach();
			//还原全图揭示：先按真实视野重算，再恢复快照（当前真正可见的格子保留）
			if (Dungeon.level != null && snapVisited != null && snapMapped != null
					&& snapVisited.length == Dungeon.level.length()){
				Dungeon.observe();
				Level level = Dungeon.level;
				for (int i = 0; i < level.length(); i++){
					level.visited[i] = snapVisited[i] || level.heroFOV[i];
					level.mapped[i] = snapMapped[i] || level.heroFOV[i];
				}
				GameScene.updateFog();
			}
			if (target != null && target instanceof Hero){
				//效果结束后自身失明 10 回合
				Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class,
						MOON_BLIND_TURNS );
			}
			Dungeon.observe();
			GameScene.updateFog();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HOLY_SIGHT;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0, visualcooldown() / MOON_DURATION );
		}

		private static final String SNAP_VISITED = "snapVisited";
		private static final String SNAP_MAPPED = "snapMapped";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			if (snapVisited != null){
				bundle.put( SNAP_VISITED, snapVisited );
			}
			if (snapMapped != null){
				bundle.put( SNAP_MAPPED, snapMapped );
			}
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( SNAP_VISITED )){
				snapVisited = bundle.getBooleanArray( SNAP_VISITED );
			}
			if (bundle.contains( SNAP_MAPPED )){
				snapMapped = bundle.getBooleanArray( SNAP_MAPPED );
			}
		}
	}

	/**
	 * 月光·削弱（挂在敌人身上的可见 DEBUFF）：其造成的伤害降低 10%/15%。
	 * 由「月光照耀」施放时挂到全部敌人（含效果期间新出现的敌人），时长与月光照耀同步。
	 */
	public static class MoonlitWeaken extends FlavourBuff {

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WEAKNESS;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0, visualcooldown() / MOON_DURATION );
		}
	}

	/** 月光照耀冷却计时（无效果，仅用于「冷却中不可再施放」）。 */
	public static class MoonlightShineCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}
	}
}
