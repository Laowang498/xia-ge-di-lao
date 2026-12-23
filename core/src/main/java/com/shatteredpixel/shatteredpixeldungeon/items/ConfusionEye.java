/*
 * 虾哥地牢 —— 困惑之眼（2026-10-25）
 *
 * 变怪物挑战·蛇王注释需求：
 *  - 异蛇之眼可在炼金锅花费 1 点炼金能量转化为「困惑之眼」；
 *  - 食用困惑之眼后获得「困惑」（原版 Vertigo）15 回合；
 *  - 不继承异蛇之眼原有的“中毒 + 装备力量需求随机”效果。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class ConfusionEye extends Item {

	public static final String AC_USE = "USE";
	public static final float TIME_TO_EAT = 1f;

	{
		image = ItemSpriteSheet.SNAKE_EYE;

		stackable = true;

		defaultAction = AC_USE;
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

			hero.spend( TIME_TO_EAT );
			hero.busy();
			hero.sprite.operate( hero.pos );

			detach( hero.belongings.backpack );
			Catalog.countUse( getClass() );

			//困惑 15 回合（原版 Vertigo）
			Buff.affect( hero, Vertigo.class, 15f );
			CellEmitter.center( hero.pos ).burst( Speck.factory( Speck.CONFUSION ), 8 );

			GLog.n( Messages.get( this, "effect" ) );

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
		return 75 * quantity;
	}

	@Override
	public String info() {
		return Messages.get( this, "desc" );
	}

	/** 炼金配方：异蛇之眼 ×1 + 1 炼金能量 → 困惑之眼 ×1。 */
	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{SnakeEye.class};
			inQuantity = new int[]{1};

			cost = 1;

			output = ConfusionEye.class;
			outQuantity = 1;
		}

	}

}
