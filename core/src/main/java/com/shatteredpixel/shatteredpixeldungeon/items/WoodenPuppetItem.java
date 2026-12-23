/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木偶（道具形态）：
 * - 由起始房间的木偶「带走」掉落获得，或木偶被强制致死时掉落；
 * - 在非战斗状态下使用 → 选择一个可通行且无单位的空格 → 放置木偶（消耗本道具）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class WoodenPuppetItem extends Item {

	public static final String AC_PLACE = "PLACE";

	{
		image = ItemSpriteSheet.STATUE;   //临时复用雕像图标（待专属图标审核后替换）
		stackable = false;
		defaultAction = AC_PLACE;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = new ArrayList<>();
		actions.add( AC_PLACE );
		actions.add( AC_DROP );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		if (action.equals( AC_PLACE )) {

			GameScene.cancel();
			curUser = hero;
			curItem = this;

			//仅非战斗状态可放置
			if (StoneDirectionFuncs.inCombat( hero )) {
				GLog.w( Messages.get( this, "in_combat" ) );
				return;
			}

			GameScene.selectCell( placer );

		} else {
			super.execute( hero, action );
		}
	}

	/** 目标格是否可用于放置：可通行、非实心、无单位。 */
	private static boolean validCell( int cell ) {
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) return false;
		if (Actor.findChar( cell ) != null) return false;
		//避开已有物品堆：木偶占格后点击会被交互优先，堆在脚下的物品将无法拾取
		if (Dungeon.level.heaps.get( cell ) != null) return false;
		return true;
	}

	private static final CellSelector.Listener placer = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;

			if (!validCell( cell )) {
				GLog.w( Messages.get( WoodenPuppetItem.class, "bad_cell" ) );
				return;
			}
			if (curUser == null || curItem == null) return;

			Item detached = curItem.detach( curUser.belongings.backpack );
			if (detached == null) return;

			WoodenPuppet puppet = new WoodenPuppet();
			puppet.pos = cell;
			GameScene.add( puppet );

			GLog.i( Messages.get( WoodenPuppetItem.class, "placed" ) );
			curUser.spendAndNext( 1f );
		}

		@Override
		public String prompt() {
			return Messages.get( WoodenPuppetItem.class, "prompt" );
		}
	};
}