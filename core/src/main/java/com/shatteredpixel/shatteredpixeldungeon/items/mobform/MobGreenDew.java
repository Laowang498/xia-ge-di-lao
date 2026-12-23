/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * 变怪物挑战·粘液增生生成的绿露珠。
 *
 * 拾取时消耗并恢复自身"已损生命值"的 5%/7%（pct 随天赋档位写入）；
 * 在敌人 3×3 范围或 50 回合后消失（由 MobTalentFuncs.onTrackerTickGoo 统一计时/清理）。
 * 复用原版露珠贴图（ItemSpriteSheet.DEWDROP），不新增美术资源。
 */
public class MobGreenDew extends Item {

	/** 恢复比例（百分数；5=5%，7=7%），生成时按天赋档位写入。 */
	public int pct = 5;
	/** 存活回合数（每英雄回合 +1；达 50 消失）。 */
	public int age = 0;

	{
		image = ItemSpriteSheet.DEWDROP;
		stackable = false;
		dropsDownHeap = true;
	}

	@Override
	public boolean doPickUp( Hero hero, int pos ){
		if (hero == null){
			return false;
		}

		int lost = hero.HT - hero.HP;
		if (lost > 0){
			//回复 = 已损生命值 × pct%（至少 1）
			int heal = Math.max( 1, Math.round( lost * (pct / 100f) ) );
			hero.HP = Math.min( hero.HT, hero.HP + heal );
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		} else {
			//满血时仍消耗，仅提示
			GLog.i( "你的生命值已满，绿露珠被白白消耗了。" );
		}

		Catalog.setSeen( getClass() );
		Catalog.countUse( getClass() );
		Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		hero.spendAndNext( pickupDelay() );
		return true;
	}

	@Override
	public boolean isUpgradable(){
		return false;
	}

	@Override
	public boolean isIdentified(){
		return true;
	}

	// —— 存档 ——
	private static final String PCT = "pct";
	private static final String AGE = "age";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( PCT, pct );
		bundle.put( AGE, age );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		pct = bundle.getInt( PCT );
		age = bundle.getInt( AGE );
	}
}