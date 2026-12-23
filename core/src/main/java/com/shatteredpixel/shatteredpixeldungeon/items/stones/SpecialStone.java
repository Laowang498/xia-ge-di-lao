/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 特异强化石（纯净版）：营地商店消耗品 / 世界唯一掉落物。
 * 战士·盗贼使用 → 弹出方向选择，选一个方向永久改造本职业 2 个天赋；
 * 其他职业（"已足够强"）使用 → 指定某个天赋 +1 点。
 * 详细裁决见 SpecialStoneUse。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

public class SpecialStone extends Item {

	public static final String AC_USE = "USE";

	{
		image = ItemSpriteSheet.SPECIAL_STONE;

		stackable = false;

		defaultAction = AC_USE;

		bones = false;
	}

	/** 混沌版本重写为 true */
	public boolean isChaos(){
		return false;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_USE )) {
			curUser = hero;
			SpecialStoneUse.use( this, hero, isChaos() );
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 500 * quantity;
	}
}