/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 红包（娱乐挑战「新春快乐」2026-11-21 玩家口径）。
 * <p>
 * 类似箱子的随机奖励容器，但以可堆叠物品形式掉落，玩家主动打开：
 * 必定获得 5~9999 金币，并额外获得 1 份随机奖励（10% 概率为非 BOSS 怪物）。
 * <p>
 * TODO 美术：正式 16×16 红包图标尚未审核，暂用 CHEST 槽位占位，审核通过后替换 image。
 */
public class RedEnvelope extends Item {

	public static final String AC_OPEN = "OPEN";

	{
		image = ItemSpriteSheet.CHEST;
		stackable = true;
		defaultAction = AC_OPEN;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_OPEN );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_OPEN )) {
			detach( hero.belongings.backpack );
			open( hero );
			hero.spend( 1f );
			hero.busy();
		}
	}

	private void open( Hero hero ) {
		//必定掉落 5~9999 金币
		Dungeon.level.drop( new Gold( Random.IntRange( 5, 9999 ) ), hero.pos );

		//额外奖励：10% 直接刷出 1 只非 BOSS 怪物（本层刷怪池），其余为随机物品
		if (Dungeon.level != null && Random.Float() < 0.10f
				&& Dungeon.level.spawnMob( 2 )) {
			GLog.w( Messages.get(this, "open_mob") );
		} else {
			Item reward = null;
			for (int i = 0; i < 20; i++){
				Item candidate = Generator.random();
				if (candidate != null && !Challenges.isItemBlocked( candidate )){
					reward = candidate;
					break;
				}
			}
			if (reward != null){
				Dungeon.level.drop( reward, hero.pos );
			}
		}

		GLog.i( Messages.get(this, "open_gold") );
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
