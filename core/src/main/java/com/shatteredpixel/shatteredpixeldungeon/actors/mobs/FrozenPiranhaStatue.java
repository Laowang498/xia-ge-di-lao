/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰冻食人鱼雕像（FrozenPiranhaStatue）——雪原事件房"冰冻食人鱼雕像房"内的**纯装饰物**。
 *
 * 口径（玩家需求 2026-10-17）：与 {@link IceBlock}（冰块）**完全同设定**——只是一个静态装饰：
 *  - 中立/被动：不索敌、不移动、**绝不攻击任何人**（不反击）；
 *  - 只有血量；受击按"本次攻击所用武器/伤害来源"固定扣血（同冰块）；
 *  - 被玩家攻击破坏后**必定掉落冰冻的肉**（FrozenCarpaccio）。
 *
 * 实现方式：直接继承 {@link IceBlock}（复用 BuildingUnit 的静态建筑语义 + 固定扣血 + 掉落框架），
 * 仅覆写外观精灵，并把内部内容固定为冰冻的肉。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FrozenPiranhaStatueSprite;

public class FrozenPiranhaStatue extends IceBlock {

	{
		//覆写父类（IceBlock 实例初始化块里设的 IceBlockSprite）——子类实例初始化块后执行
		spriteClass = FrozenPiranhaStatueSprite.class;
	}

	/**
	 * 事件房放置用工厂：破开后**必定掉落冰冻的肉**（其余与冰块完全一致）。
	 * 生成期即确定内部内容（同 IceBlock.withContents 口径）。
	 */
	public static FrozenPiranhaStatue create() {
		FrozenPiranhaStatue statue = new FrozenPiranhaStatue();
		statue.forcedItem = new FrozenCarpaccio();
		statue.content = statue.forcedItem;
		statue.contentDetermined = true;
		statue.dewCount = 1;
		return statue;
	}
}
