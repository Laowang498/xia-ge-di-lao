/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「血球」（2026-11-04 新增）：击杀怪物掉落的血色露珠。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.watabou.noosa.audio.Sample;

/**
 * 血色露珠：血球天赋击杀怪物掉落（每层至多 5 个）。
 * 拾取后在 3 回合内恢复 5+8%已损生命值 的血量（受治疗增幅，见 LegendTalentFuncs.onBloodDewPicked）。
 * 不入水袋、不可叠加、不可升级（与普通露珠不同，直接走拾取结算）。
 */
public class BloodDew extends Item {

	{
		image = ItemSpriteSheet.BLOOD_DEW;

		stackable = false;
		dropsDownHeap = true;
	}

	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		Catalog.setSeen( getClass() );
		Statistics.itemTypesDiscovered.add( getClass() );

		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onBloodDewPicked( hero );
		GameScene.pickUp( this, pos );

		Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		hero.spendAndNext( pickupDelay() );
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
