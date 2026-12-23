/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雅克布*克恩的坟墓（装饰物）：
 * - 亡灵术士首次进入第 2 层时在随机空格刷新，仅装饰、不可拾取、无任何操作。
 * - 点开/查看可阅读独白描述。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

public class JacobKernTombstone extends Item {

	{
		image = ItemSpriteSheet.GRAVE;
	}

	//纯装饰物：无任何操作
	@Override
	public ArrayList<String> actions( Hero hero ) {
		return new ArrayList<>();
	}

	//不可拾取
	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		return false;
	}

	@Override
	public boolean collect( Bag container ) {
		return false; //冗余保险，禁止进入任何背包
	}

	@Override
	public String info() {
		return Messages.get(this, "desc");
	}
}