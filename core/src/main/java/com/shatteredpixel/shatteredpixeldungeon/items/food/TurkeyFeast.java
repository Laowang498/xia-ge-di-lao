/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 火鸡大餐（TurkeyFeast）：聚餐用的丰盛食物。
 * - 食用：恢复 400 饱食度 + 获得"饱腹"(WellFed) 效果 200 回合。
 * - 可多次食用（共 3 次），因此不可堆叠；每次食用消耗 1 次，用尽后消失。
 * - 炼金釜合成：熟火鸡肉 + 土豆 + 破碎蜂蜜罐（8 炼金能量）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

@SuppressWarnings({"unchecked"})
public class TurkeyFeast extends Food {

	// 最大可食用次数
	public static final int USES_MAX = 3;

	private int uses = USES_MAX;

	private static final String USES = "uses";

	{
		image = ItemSpriteSheet.TURKEY_FEAST;
		energy = 400f;
		stackable = false;
	}

	@Override
	protected void satisfy( Hero hero ) {
		super.satisfy( hero );
		// 饱腹效果 200 回合（WellFed：游戏内名称"饱腹"）
		Buff.affect( hero, WellFed.class ).extend( 200f );
	}

	/**
	 * 多次食用：每次食用消耗 1 次；仍有剩余则放回背包，用尽则消失。
	 * 不可堆叠（stackable=false），故 Food 的 detach 会整体移除本物品，此处按次数重新放回。
	 */
	@Override
	public void execute( Hero hero, String action ) {

		if (AC_EAT.equals( action ) && uses > 0) {

			uses--;
			super.execute( hero, action );   // 执行一次进食（内部会 detach 本物品）

			if (uses > 0) {
				// 还有剩余次数：放回背包（背包满则落在地上）
				if (!collect( hero.belongings.backpack )) {
					Dungeon.level.drop( this, hero.pos );
				}
				updateQuickslot();
			}

		} else {
			super.execute( hero, action );
		}
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", uses, USES_MAX );
	}

	@Override
	public int value() {
		return 60 * quantity;
	}

	// 炼金：熟火鸡肉 + 土豆 + 破碎蜂蜜罐 -> 1 个火鸡大餐（8 能量）
	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ CookedTurkeyMeat.class, Potato.class, Honeypot.ShatteredPot.class };
			inQuantity = new int[]{ 1, 1, 1 };

			cost = 8;

			output = TurkeyFeast.class;
			outQuantity = 1;
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES, uses );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		uses = Math.max( 0, bundle.getInt( USES ) );
		if (uses <= 0) {
			uses = USES_MAX;   // 兜底：不应出现
		}
	}
}