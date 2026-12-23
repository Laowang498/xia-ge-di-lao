/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原千足虫·躯干（SnowCentipedeSegment）——头部的"挂件单位"。
 *
 * 设计口径（用户 2026-10-17 确认，见 docs/雪原怪物/CONSENSUS_雪原怪物.md）：
 *  - 每段躯干独立血量（30）、独立血条、可被玩家单独点击攻击；
 *  - 只阻挡通行，不主动攻击、不反击；
 *  - **阵营取 NEUTRAL**，由此天然获得三件事（无需改 chooseEnemy）：
 *      ① 不计入 Level.mobCount()（不影响初始刷怪/补位/复活）；
 *      ② 不被任何怪物 / 召唤物 / 宠物 / 盟友索敌（Mob.chooseEnemy 只挑 ENEMY / ALLY）；
 *      ③ 死亡不结算任何击杀钩子：经验、掉落、Statistics、Bestiary、天赋叠层等
 *         （Mob.die() 的击杀结算块整体由 alignment == ENEMY 门控）；
 *  - **不可被推 / 击退**（Property.IMMOVABLE，Char:327）；
 *  - **不可被腐化**（immunities.add(Corruption.class)），**其余异常状态照常可中**
 *    （中毒 / 燃烧 / 冰冻 / 麻痹等都能挂上）；
 *  - 位置**只允许由头部调用 relocateTo() 改动**，外部强制位移一律忽略；
 *  - 打上 Property.BUILDING：被打碎时**不刷**"XX 死了"的世界提示（Mob:1356 / Char:1134 同口径）。
 *
 * 注意：躯干**不登记图鉴**（用户口径"仅头部"），但必须有 .name 文案键，否则悬停/受击会
 *       出现 !!!NO TEXT FOUND!!!（本项目既有缺陷类型，见记忆243/244 与规则10）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowCentipedeSegmentSprite;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SnowCentipedeSegment extends Mob {

	private static final String HEAD_ID	= "head_id";

	/** 头部 Actor id（-1 = 未链接 / 头部已消失） */
	protected int headId = -1;

	{
		spriteClass = SnowCentipedeSegmentSprite.class;

		HP = HT = 30;
		defenseSkill = 0;

		EXP = 0;
		maxLvl = 0;

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;

		properties.add( Property.IMMOVABLE );
		properties.add( Property.BUILDING );

		immunities.add( Corruption.class );
	}

	/** 躯干不行动：仅消耗回合，保持 Actor 队列正常推进。 */
	@Override
	protected boolean act() {
		spend( TICK );
		return true;
	}

	/** 点击直接进入攻击（而非"交互"），与 BuildingUnit / 火鸡 / 木偶同口径。 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	//===== 属性：只提供"厚甲血包"，不提供任何攻击 =====

	@Override
	public int damageRoll() {
		return 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return 0;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 1, 5 );
	}

	//===== 位移：只允许头部改动 =====

	/**
	 * 由头部调用的原子重定位（唯一允许的位移来源）。
	 * 说明：躯干是"头部走过的轨迹"，因此不做寻路校验——目标格合法性由头部在
	 * relocateTo 之前统一判定（头部的 advanceHead 只在头能进新格时才整条重定位）。
	 * 但仍做边界兜底，避免越界写 pos 造成崩溃。
	 */
	public void relocateTo( int cell ) {
		if (Dungeon.level == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		pos = cell;
		Dungeon.level.occupyCell( this );
		if (sprite != null) {
			sprite.place( cell );
		}
	}

	/** 外部强制位移（推挤 / 击退 / 传送等）一律忽略（叠加 Property.IMMOVABLE 双保险）。 */
	@Override
	public void move( int step, boolean travelling ) {
		// no-op
	}

	//===== 链接 =====

	/** 反查头部（不缓存实例，避免存档重连后引用失效）。 */
	public SnowCentipede head() {
		if (headId < 0 || Dungeon.level == null) return null;
		Actor a = Actor.findById( headId );
		return (a instanceof SnowCentipede) ? (SnowCentipede) a : null;
	}

	public void linkTo( SnowCentipede head, int cell ) {
		this.headId = head.id();
		this.pos = cell;
	}

	//===== 死亡 =====

	@Override
	public void die( Object cause ) {
		super.die( cause );			// NEUTRAL：无经验 / 无掉落 / 无击杀统计
		SnowCentipede h = head();
		if (h != null) {
			h.onSegmentDied( this );
		}
	}

	//===== 存档 =====

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HEAD_ID, headId );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		headId = bundle.contains( HEAD_ID ) ? bundle.getInt( HEAD_ID ) : -1;
	}
}
