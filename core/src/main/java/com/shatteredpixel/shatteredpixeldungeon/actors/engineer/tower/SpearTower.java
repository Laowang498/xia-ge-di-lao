/*
 * 虾哥地牢 · 机关师：投矛塔。
 *
 * 单体物理、长射程；基础伤害随当前楼层提升，数值见 EngineerBalance。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpearTowerSprite;

public class SpearTower extends Tower {

	{
		spriteClass = SpearTowerSprite.class;
	}

	public SpearTower(){
		initialize( TowerType.SPEAR, 1, 0 );
	}

	/** 投矛塔：始终可越墙攻击。 */
	@Override
	protected boolean ignoresWalls(){
		return true;
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.SPEAR, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.SPEAR, level );
	}

	@Override
	protected boolean doAttack( Char target ){
		//投手动效 + 长矛弹道，命中后再结算伤害
		return projectileAttack( target, "sprites/elfdefense/proj_spear.png", 0.18f );
	}
}
