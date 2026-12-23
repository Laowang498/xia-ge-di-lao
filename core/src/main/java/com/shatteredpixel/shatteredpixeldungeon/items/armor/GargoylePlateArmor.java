/*
 * 石像鬼板甲（2026-11-18）
 *
 * 3 阶：抵挡 1 ~ 4 + 2×lvl + 3×floor(lvl/2)，力量 14（+1 级 -1、+3 级再 -1）。
 * 每有 1 个敌人索敌英雄：面板最大抵挡 +2（实际 roll 区间随之提升 0~2），不设上限。
 * 来源：3 阶护甲池权重 0.75、活化石像 11.25% 额外携带、宝箱/次级 BOSS 房。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GargoylePlateArmor extends Armor {

	{
		image = ItemSpriteSheet.GARGOYLE_PLATE_ARMOR;
	}

	public GargoylePlateArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 4 + 2*lvl + 3*(lvl/2) + 2*targetingEnemies();
	}

	@Override
	public int DRMin( int lvl ) {
		return 1;
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 14 - (lvl >= 1 ? 1 : 0) - (lvl >= 3 ? 1 : 0);
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	/** 存活且正在索敌英雄的敌人数量。 */
	public static int targetingEnemies() {
		if (Dungeon.level == null || Dungeon.hero == null) return 0;
		int count = 0;
		for (Mob m : Dungeon.level.mobs){
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.isTargeting( Dungeon.hero )){
				count++;
			}
		}
		return count;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", targetingEnemies() );
		return info;
	}
}
