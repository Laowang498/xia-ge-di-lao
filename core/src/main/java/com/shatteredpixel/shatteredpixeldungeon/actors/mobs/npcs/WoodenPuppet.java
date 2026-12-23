/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木偶（便携伤害测试假人）：
 * - 中立阵营：不被任何非玩家阵营怪物索敌（Mob 索敌排除 NEUTRAL）；
 * - 不可移动、占 1 格；免疫诅咒（Curse）等负面状态；
 * - 生命上限 10000，普通伤害后最低保留 1 点生命（打不死）；
 *   若被即死类效果强制致死，则在原地掉落「木偶」道具，可再次拾取/放置；
 * - 头顶常驻显示：大号白色累计总伤害数字 + 下方较小「本回合伤害」数字，
 *   连续 6 回合未受伤后渐隐；再次受伤重新显示并继续累加；
 * - 可交互：带走 / 取消 / 重置血量和伤害显示数字 / 设置防御值 / 设置魔抗值 / 设置元素抗性；
 * - 防御＝DR 点数区间；魔抗＝魔法伤害点数减免区间；元素抗性＝统一百分比。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.WoodenPuppetItem;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TrainingDummySprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.PuppetDamageIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPuppet;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class WoodenPuppet extends Mob {

	/** 生命上限。 */
	public static final int MAX_HP = 10000;

	/** 连续多少回合未受伤后开始渐隐。 */
	public static final int FADE_TURNS = 6;

	{
		spriteClass = TrainingDummySprite.class;

		HP = HT = MAX_HP;
		EXP = 0;
		maxLvl = 0;
		lootChance = 0f;    //不走常规掉落

		properties.add( Property.IMMOVABLE );
		//无碰撞体积：怪物寻路/移动可直接穿过木偶所在格，避免放置的木偶堵住通道把怪物卡死
		properties.add( Property.NO_COLLISION );

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;

		//诅咒对木偶无效
		immunities.add( Curse.class );

		//控制类效果一律免疫：木偶是不可移动的测试假人，不该被任何方式"操控"而离开/换行为。
		//狂乱卷轴(Amok)/恐惧卷轴(Terror)/恐惧异变(Dread)等的施加端只过滤掉 ALLY 阵营，
		//NEUTRAL 的木偶会被误加 buff；这里在接收端用免疫集合统一挡掉——与 Buff.attachTo()
		//里 `target.isImmune(getClass())` 的通用拦截天然联动，不需要改任何施加端。
		//（刻意不加 Property.STATIC：那是全局"静止物"语义，会连带影响连锁/传送等以 STATIC
		//  为判据的选中逻辑；逐条列控制 buff 更精准、副作用最小。）
		immunities.add( Amok.class );       //狂乱
		immunities.add( Terror.class );     //恐惧
		immunities.add( Dread.class );      //恐惧异变
		immunities.add( Charm.class );      //魅惑
		immunities.add( Sleep.class );      //睡眠（MagicalSleep 继承 Sleep，一并覆盖）
		immunities.add( Paralysis.class );  //麻痹
		immunities.add( Frost.class );      //冰冻
		immunities.add( Chill.class );      //冰寒
		immunities.add( Slow.class );       //减速
		immunities.add( Speed.class );      //加速（STATIC 同口径）
		immunities.add( Vertigo.class );    //眩晕（IMMOVABLE 已覆盖，此处显式写出便于阅读）
		immunities.add( Roots.class );      //定身
		immunities.add( Daze.class );       //眩晕游荡
		immunities.add( Blindness.class );  //致盲
		immunities.add( Cripple.class );    //致残
	}

	/** 木偶免疫一切 Buff/状态效果（覆盖所有卷轴施加的控制、增益与减益），但照常承受直接伤害。 */
	@Override
	public boolean isImmune( Class effect ) {
		return (effect != null && Buff.class.isAssignableFrom(effect)) || super.isImmune(effect);
	}

	/** 木偶不造成任何伤害。 */
	@Override
	public int damageRoll() {
		return 0;
	}

	//==================== 可配置测试参数 =====================

	/** 防御（DR）最小/最大值。 */
	public int drMin = 0, drMax = 0;

	/** 魔抗：每次受到魔法伤害减免的点数区间。 */
	public int mrMin = 0, mrMax = 0;

	/** 元素抗性（统一百分比，0~100），作用于元素伤害。 */
	public int elemResistPct = 0;

	//==================== 伤害记账 =====================

	/** 累计受到的总伤害（用于头顶大号数字显示）。 */
	public int totalDamage = 0;

	/** 本回合已累计、尚未滚入「每回合伤害」的伤害。 */
	public int turnDamage = 0;

	/** 最近一个回合受到的伤害（用于头顶小号数字显示）。 */
	public int lastTurnDamage = 0;

	/** 连续未受伤回合数（达到 FADE_TURNS 后渐隐）。 */
	public int turnsSinceDamage = 0;

	/** 头顶伤害数字（非持久化，随精灵/场景重建）。跨线程读写，用 volatile 保证可见性。 */
	public volatile PuppetDamageIndicator indicator = null;

	/** 是否已向渲染线程投递过一次「挂载伤害数字」任务（避免 actor 线程每回合重复投递）。 */
	private volatile boolean indicatorPending = false;

	/** 本次销毁是否为「带走」（避免重复掉落道具）。 */
	private boolean suppressDrop = false;

	//==================== 开局提示 =====================

	/** 是否已提示过「长按可以带走我」（每层实例一次性；随存档持久化）。 */
	private boolean takeHintShown = false;

	/**
	 * 开局首次进入本层时提示一次「长按可以带走我」（2026-10-19 玩家需求）。
	 * 用木偶自己的口吻走 {@link Mob#yell}（日志表现为 `木偶: "长按可以带走我。"`）。
	 * 一次性：已提示过则不再输出；随存档持久化，上下楼往返不重复。
	 */
	public void maybeShowTakeHint() {
		if (takeHintShown) return;
		takeHintShown = true;
		yell( Messages.get( WoodenPuppet.class, "take_hint" ) );
	}

	//==================== 战斗数值 =====================

	@Override
	public int drRoll() {
		if (drMax <= 0) return 0;
		return Random.NormalIntRange( drMin, drMax );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		//纯伤害测试：必定命中
		return 0;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (!isAlive() || dmg < 0) return;

		int d = dmg;

		if (src != null){
			Class<?> srcClass = src.getClass();
			if (AntiMagic.RESISTS.contains( srcClass )) {
				//魔法伤害：减去魔抗点数区间
				d -= Random.NormalIntRange( mrMin, mrMax );
			} else if (RingOfElements.RESISTS.contains( srcClass )) {
				//元素伤害：按元素抗性百分比减免
				if (elemResistPct > 0) {
					d = Math.round( d * (1 - elemResistPct / 100f) );
				}
			}
		}
		d = Math.max( 0, d );

		//记账（用于伤害测试显示；即使已到最低血量仍记录来伤值）
		if (d > 0) {
			totalDamage += d;
			turnDamage += d;
			turnsSinceDamage = 0;
			ensureIndicator();
		}

		//最低保留 1 点生命：普通伤害打不死
		int apply = Math.min( d, HP - 1 );
		if (apply > 0) {
			super.damage( apply, src );
		}

		if (sprite instanceof TrainingDummySprite) {
			((TrainingDummySprite) sprite).playHit();
		}
	}

	@Override
	protected boolean act() {
		//回合结算：把本回合伤害滚入「每回合伤害」
		lastTurnDamage = turnDamage;
		turnDamage = 0;
		if (lastTurnDamage == 0) {
			turnsSinceDamage++;
		} else {
			turnsSinceDamage = 0;
		}
		boolean result = super.act();
		//放在 super.act()（内含 spend(TICK)）之后：确保即便此处异常，也不会阻断木偶回合推进、
		//进而把整个引擎拖死（原实现把它放在 spend 之前，异常会导致木偶 time 永不推进 → 卡死）。
		ensureIndicator();
		return result;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//==================== 交互 =====================

	//BUG 213：点击木偶应发起攻击（训练假人就是给玩家打数值的），不再弹属性窗——
	//与 Turkey（火鸡）同口径：覆写 heroShouldInteract 恒 false，Hero.handle 走 HeroAction.Attack；
	//属性窗（WndPuppet）由 CellSelector 的"长按 1 秒"入口弹出，两条路径互不干扰。
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (sprite != null) sprite.turnTo( pos, c.pos );

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndPuppet( WoodenPuppet.this ) );
			}
		} );
		return true;
	}

	/** 带走：原地掉落木偶道具并移除木偶本体。 */
	public void takeAway() {
		Level level = Dungeon.level;
		if (level != null) {
			level.drop( new WoodenPuppetItem(), pos ).sprite.drop( pos );
		}
		suppressDrop = true;
		die( null );
	}

	/** 重置血量与伤害显示数字。 */
	public void resetStats() {
		HP = HT = MAX_HP;
		totalDamage = 0;
		turnDamage = 0;
		lastTurnDamage = 0;
		turnsSinceDamage = 0;
		ensureIndicator();
	}

	//==================== 头顶伤害数字 =====================

	/** 确保伤害数字已挂到场景（场景重建后自动重挂）。 */
	public void ensureIndicator() {
		if (Dungeon.level == null) return;
		if (indicator != null && indicator.parent != null) return;
		if (indicatorPending) return;
		indicatorPending = true;
		//头顶数字内部是用 RenderedTextBlock 渲染的文本，而 RenderedText 的字体测量
		//被引擎限制为「只能在渲染线程执行」（actor 线程会直接抛异常）。此前本方法在
		//actor 线程被 act()/damage() 调用并同步 new 出该组件 → 抛异常 → 木偶回合不推进 → 卡死。
		//改为投递到渲染线程创建；挂载前再校验存活，避免为已消失的木偶留下悬挂组件。
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				indicatorPending = false;
				if (isAlive() && sprite != null && Dungeon.level != null
						&& (indicator == null || indicator.parent == null)) {
					indicator = new PuppetDamageIndicator( WoodenPuppet.this );
				}
			}
		} );
	}

	//==================== 死亡 =====================

	@Override
	public void destroy() {
		if (indicator != null) {
			indicator.killAndErase();
			indicator = null;
		}
		super.destroy();
	}

	@Override
	public void die( Object cause ) {
		if (!suppressDrop) {
			Level level = Dungeon.level;
			if (level != null) {
				level.drop( new WoodenPuppetItem(), pos ).sprite.drop( pos );
			}
		}
		super.die( cause );
	}

	//==================== 存档 =====================

	private static final String DR_MIN          = "dr_min";
	private static final String DR_MAX          = "dr_max";
	private static final String MR_MIN          = "mr_min";
	private static final String MR_MAX          = "mr_max";
	private static final String ELEM_RESIST     = "elem_resist";
	private static final String TOTAL_DAMAGE    = "total_damage";
	private static final String TURN_DAMAGE     = "turn_damage";
	private static final String LAST_TURN_DMG   = "last_turn_damage";
	private static final String NO_DMG_TURNS    = "no_damage_turns";
	private static final String TAKE_HINT_SHOWN = "take_hint_shown";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DR_MIN, drMin );
		bundle.put( DR_MAX, drMax );
		bundle.put( MR_MIN, mrMin );
		bundle.put( MR_MAX, mrMax );
		bundle.put( ELEM_RESIST, elemResistPct );
		bundle.put( TOTAL_DAMAGE, totalDamage );
		bundle.put( TURN_DAMAGE, turnDamage );
		bundle.put( LAST_TURN_DMG, lastTurnDamage );
		bundle.put( NO_DMG_TURNS, turnsSinceDamage );
		bundle.put( TAKE_HINT_SHOWN, takeHintShown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		drMin = bundle.getInt( DR_MIN );
		drMax = bundle.getInt( DR_MAX );
		mrMin = bundle.getInt( MR_MIN );
		mrMax = bundle.getInt( MR_MAX );
		elemResistPct = bundle.getInt( ELEM_RESIST );
		totalDamage = bundle.getInt( TOTAL_DAMAGE );
		turnDamage = bundle.getInt( TURN_DAMAGE );
		lastTurnDamage = bundle.getInt( LAST_TURN_DMG );
		turnsSinceDamage = bundle.getInt( NO_DMG_TURNS );
		//旧档无此键：缺省 false（首次进第 1 层时仍会提示一次）
		takeHintShown = bundle.getBoolean( TAKE_HINT_SHOWN );
		//读档后阵营还原为中立
		alignment = Alignment.NEUTRAL;
	}
}