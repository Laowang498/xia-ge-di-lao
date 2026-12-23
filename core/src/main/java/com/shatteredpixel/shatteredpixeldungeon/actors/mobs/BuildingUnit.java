/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 建筑物单位基类（BuildingUnit）——"只有血量的静态建筑"。
 *
 * 设计口径（玩家需求 2026-10-17）：
 *  - 占格、阻挡单位通行；不移动、不行动
 *  - 不受任何状态效果（拒绝一切 Buff）
 *  - 不被任何 AI 索敌（怪物 / 召唤物 / 宠物 / 盟友 / BOSS 一律不索敌）
 *  - 无任何攻击属性（不反击、攻击/防御/伤害恒为 0，即"必中"）
 *  - 玩家可以点击它主动攻击，从而破坏它
 *
 * 为什么这样就能达成"不被索敌"（无需改动 Mob.chooseEnemy）：
 *  - Mob.chooseEnemy() 的三条分支（Amok / ALLY / ENEMY）都只挑选 ENEMY 或 ALLY 阵营的
 *    目标与英雄，中立（NEUTRAL）单位在所有分支里都落空；
 *  - Level.mobCount() 只统计 alignment == ENEMY 的单位，故建筑物天然不计入刷怪数量
 *    （不影响初始刷怪 / 补位 / 复活）；
 *  - 另打上 Property.BUILDING 语义标记，供后续"不可被选取 / 过滤兜底"复用。
 *
 * 参照先例：Turkey（火鸡）、WoodenPuppet（木偶）——同为"中立 + 覆写
 * heroShouldInteract()=false，点击即走 HeroAction.Attack"。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;

public abstract class BuildingUnit extends Mob {

	{
		//中立 + 被动：所有 AI 索敌分支落空
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
		EXP = 0;
		maxLvl = 0;

		//占格不动（阻挡通行）+ 建筑物标记
		properties.add( Property.IMMOVABLE );
		properties.add( Property.BUILDING );
	}

	/** 建筑不行动：仅消耗回合（保持 Actor 队列正常推进）。 */
	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	/** 不受任何状态：拒绝一切 Buff（无论增益或负面）。 */
	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	/** 玩家点击直接进入攻击（而非"交互"），与 Turkey / 木偶 同口径。 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	/** 无任何攻击属性：受击方防御/闪避为 0（即"必中"）、绝不反击。 */
	@Override
	public int defenseSkill( Char enemy ) { return 0; }

	@Override
	public int drRoll() { return 0; }

	@Override
	public int attackSkill( Char target ) { return 0; }

	@Override
	public int damageRoll() { return 0; }
}
