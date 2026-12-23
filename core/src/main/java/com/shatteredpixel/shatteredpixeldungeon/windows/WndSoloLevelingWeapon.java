/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「我独自升级」第 1 次选择：3 件近战/特殊武器选 1。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class WndSoloLevelingWeapon extends Window {

	private static final int WIDTH = 120;
	private static final int BTN_SIZE = 32;
	private static final int BTN_GAP = 6;
	private static final int GAP = 4;

	public static void show( Hero hero ) {
		if (hero == null || Dungeon.hero != hero) return;
		ArrayList<Item> candidates = LegendTalentFuncs.soloLevelingCandidates();
		if (candidates.isEmpty()) {
			GLog.w( "我独自升级：没有可用的武器候选，天赋延后生效" );
			return;
		}
		new WndSoloLevelingWeapon( hero, candidates );
	}

	private WndSoloLevelingWeapon( final Hero hero, ArrayList<Item> candidates ) {
		super();

		RenderedTextBlock title = PixelScene.renderTextBlock( "我独自升级：选择 1 件武器", 6 );
		title.maxWidth( WIDTH );
		title.setPos( 0, 0 );
		add( title );

		float x = 0;
		float y = title.bottom() + GAP;
		for (final Item candidate : candidates) {
			ItemButton btn = new ItemButton() {
				@Override
				protected void onClick() {
					select( hero, candidate );
				}
			};
			btn.item( candidate );
			btn.setRect( x, y, BTN_SIZE, BTN_SIZE );
			add( btn );
			x += BTN_SIZE + BTN_GAP;
		}

		resize( WIDTH, (int)(y + BTN_SIZE + GAP) );
	}

	private void select( Hero hero, Item item ) {
		hide();
		SoloLevelingTracker tracker = SoloLevelingTracker.get( hero );
		if (tracker == null || tracker.mode != SoloLevelingTracker.Mode.FIRST) {
			return;
		}
		item.identify( false );
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon melee =
				(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon) item;
		tracker.weapon = melee;

		boolean locked = hero.belongings.armor()
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MartialRobe;
		if (!locked && hero.belongings.weapon == null) {
			//武器槽为空：直接装备，避免背包满时无法领取
			hero.belongings.weapon = melee;
			melee.activate( hero );
			hero.updateHT( false );
			GLog.p( "我独自升级：已选择并装备 " + item.name() + "，你的经验将用于这把武器" );
		} else if (item.collect()) {
			GLog.p( "我独自升级：已选择 " + item.name() + "，你的经验将用于这把武器" );
		} else if (Dungeon.level != null) {
			Dungeon.level.drop( item, hero.pos ).sprite.drop();
			GLog.w( "我独自升级：背包已满，武器掉落在地面" );
		}
		Item.updateQuickslot();
	}

	@Override
	public void onBackPressed() {
		//强制选择：返回键不关闭窗口
	}
}
