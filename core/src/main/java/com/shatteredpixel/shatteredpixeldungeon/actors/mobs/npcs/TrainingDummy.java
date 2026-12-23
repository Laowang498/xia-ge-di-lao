/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 训练木偶（战火世界·木桩挑战房事件）：
 * - 未激活：NEUTRAL 阵营、不可攻击、不动不攻击，与玩家互动弹出 5 档挑战对话框；
 * - 激活后：转为 ENEMY 阵营、生命值=档位值（A70/B100/C150/D250/E350），可被玩家攻击；
 *   头顶每回合显示剩余回合倒计时，3 回合后结束；
 * - 存活：转回中立、在信息栏嘲讽后消失（无奖励）；
 * - 死亡：在死亡格掉落该档奖励（金币/卷轴+药剂/普通宝箱/金宝箱+升级卷轴/金宝箱+随机神器）。
 * 击杀不计入击杀统计/经验/常规掉落；已被挑战过（无论胜负）不可再次激活。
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
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TrainingDummySprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

public class TrainingDummy extends Mob {

	/** 5 档木偶激活后生命值：A~E。 */
	public static final int[] TIER_HP = { 70, 100, 150, 250, 350 };

	/** 激活后倒计时回合数。 */
	public static final int COUNTDOWN_TURNS = 3;

	{
		spriteClass = TrainingDummySprite.class;

		HP = HT = 1;
		EXP = 0;
		maxLvl = 0;
		lootChance = 0f;    //训练木偶不走常规掉落

		properties.add( Property.IMMOVABLE );
		//无碰撞体积：怪物寻路/移动可直接穿过木偶所在格，避免木偶堵住通道把怪物卡死
		properties.add( Property.NO_COLLISION );

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;

		//控制类效果一律免疫：训练木偶是不可移动的假人，不该被任何方式"操控"而改变行为。
		//狂乱卷轴(Amok)/恐惧卷轴(Terror)/恐惧异变(Dread)等的施加端只过滤 ALLY 阵营，
		//NEUTRAL 的木偶会被误加 buff；这里在接收端用免疫集合统一挡掉（Buff.attachTo 通用拦截）。
		//（刻意不加 Property.STATIC：那是全局"静止物"语义，会连带影响连锁/传送等选中逻辑。）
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

	/** 当前档位（-1=未激活）。 */
	public int tier = -1;
	/** 是否正在进行挑战（激活中）。 */
	public boolean activated = false;
	/** 已被挑战过一次（无论胜负），不可重复挑战。 */
	public boolean challenged = false;
	/** 剩余回合。 */
	public int turnsLeft = 0;

	//==================== 行为 =====================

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

	@Override
	protected boolean act() {
		//图鉴：玩家视野内即记为已见
		if (sprite != null && Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Bestiary.setSeen( getClass() );
		}

		if (activated) {
			turnsLeft--;
			if (turnsLeft <= 0) {
				surviveAndVanish();
				return true;
			}
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING,
						Messages.get( this, "countdown", turnsLeft ) );
			}
		}

		return super.act();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		//纯伤害测试：命中判定必定命中
		return 0;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (!activated) {
			//未激活：不承受任何伤害
			return;
		}
		super.damage( dmg, src );
		if (isAlive() && sprite instanceof TrainingDummySprite) {
			((TrainingDummySprite) sprite).playHit();
		}
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (sprite != null) sprite.turnTo( pos, c.pos );

		//已挑战过（激活中或已结束）：不再弹出对话框
		if (activated || challenged) return true;

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndDummyChallenge( TrainingDummy.this ) );
				} catch (Throwable t) {
					reportInteractFailure( t );
				}
			}
		} );

		return true;
	}

	/** 开窗异常兜底（同 NPC）。 */
	protected static void reportInteractFailure( Throwable t ) {
		Throwable root = t;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}
		StackTraceElement[] st = root.getStackTrace();
		String where = (st != null && st.length > 0)
				? (st[0].getClassName() + ":" + st[0].getLineNumber()) : "?";
		GLog.w( "交互异常：" + root + " @" + where );
		t.printStackTrace();
	}

	//==================== 挑战流程 =====================

	/** 选择档位并激活（tier 0~4）。 */
	public void activate( int tier ) {
		if (activated || challenged) return;
		if (tier < 0 || tier >= TIER_HP.length) return;

		this.tier = tier;
		this.challenged = true;
		this.activated = true;
		this.turnsLeft = COUNTDOWN_TURNS;

		HP = HT = TIER_HP[tier];
		alignment = Alignment.ENEMY;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "activated" ) );
		}
		GLog.n( Messages.get( this, "activated" ) );
	}

	/** 3 回合存活：转回中立、嘲讽后消失（无奖励）。 */
	private void surviveAndVanish() {
		activated = false;
		alignment = Alignment.NEUTRAL;
		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "taunt" ) );
		}
		GLog.n( Messages.get( this, "taunt" ) );
		//activated 已置 false → die() 不再掉落奖励
		die( null );
	}

	@Override
	public void die( Object cause ) {
		if (activated) {
			dropRewardAt( pos );
		}
		activated = false;
		//转为中立：跳过 ENEMY 的击杀统计/经验/常规掉落/天赋钩子
		alignment = Alignment.NEUTRAL;
		super.die( cause );
	}

	//==================== 奖励掉落 =====================

	private void dropRewardAt( int cell ) {
		Level level = Dungeon.level;
		if (level == null) return;

		//死亡格已有堆时，改用相邻可通行空格，避免把奖励堆进别的箱子
		if (level.heaps.get( cell ) != null) {
			int alt = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c >= 0 && c < level.length() && level.passable[c] && level.heaps.get( c ) == null) {
					alt = c;
					break;
				}
			}
			if (alt != -1) cell = alt;
		}

		switch (tier) {
			case 0:
				level.drop( new Gold( 300 ), cell );
				break;
			case 1:
				level.drop( Generator.random( Generator.Category.SCROLL ), cell );
				level.drop( Generator.random( Generator.Category.POTION ), cell );
				break;
			case 2:
				dropChest( level, cell, false );
				break;
			case 3:
				dropChest( level, cell, true );
				//金宝箱为上锁箱：后续投放在 drop() 内自动落到相邻格，不会锁进箱内
				level.drop( new ScrollOfUpgrade(), cell );
				level.drop( new GoldenKey( Dungeon.depth ), cell );
				break;
			case 4:
				dropChest( level, cell, true );
				level.drop( Generator.random( Generator.Category.ARTIFACT ), cell );
				level.drop( new GoldenKey( Dungeon.depth ), cell );
				break;
			default:
				break;
		}
	}

	/** 生成一个内含 2 件随机物品的宝箱（locked=true 为上锁金宝箱）。 */
	private void dropChest( Level level, int cell, boolean locked ) {
		Heap heap = level.drop( Generator.random(), cell );
		heap.type = locked ? Heap.Type.LOCKED_CHEST : Heap.Type.CHEST;
		heap.drop( Generator.random() );
	}

	//==================== 存档 =====================

	private static final String TIER       = "tier";
	private static final String ACTIVATED  = "activated";
	private static final String CHALLENGED = "challenged";
	private static final String TURNS_LEFT = "turns_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TIER, tier );
		bundle.put( ACTIVATED, activated );
		bundle.put( CHALLENGED, challenged );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		tier = bundle.getInt( TIER );
		activated = bundle.getBoolean( ACTIVATED );
		challenged = bundle.getBoolean( CHALLENGED );
		turnsLeft = bundle.getInt( TURNS_LEFT );
		//读档后阵营需按激活状态还原（初始块固定为 NEUTRAL）
		alignment = activated ? Alignment.ENEMY : Alignment.NEUTRAL;
	}
}