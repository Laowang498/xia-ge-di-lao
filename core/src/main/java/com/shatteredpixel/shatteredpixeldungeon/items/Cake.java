/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「当心蛋糕」（2026-11-10 新增）：地图随机刷新的蛋糕道具。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.watabou.noosa.audio.Sample;

/**
 * 蛋糕：当心蛋糕天赋在每个楼层随机刷新的地面道具。
 * - 任何单位踏入该格即被吃掉（见 LegendTalentFuncs.onCharStepOnCake）；
 * - 英雄点击拾取走本类的 doPickUp，效果与踩踏一致；
 * - 无法主动使用、不可升级、不进背包（拾取即消耗）。
 */
public class Cake extends Item {

	{
		image = ItemSpriteSheet.CAKE;

		stackable = false;
		dropsDownHeap = true;
		unique = false;
	}

	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		Catalog.setSeen( getClass() );
		Statistics.itemTypesDiscovered.add( getClass() );

		LegendTalentFuncs.cakeEatenByHero( hero );
		GameScene.pickUp( this, pos );

		Sample.INSTANCE.play( Assets.Sounds.EAT );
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

	@Override
	public int value() {
		return 0;
	}
}
