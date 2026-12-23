/*
 * 虾哥地牢 · 机关师：魔法塔。
 *
 * 单体魔法伤害，冷却 2 回合；数值见 EngineerBalance（9~13 / 20~40 / 30~65）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MagicTowerSprite;

public class MagicTower extends Tower {

	{
		spriteClass = MagicTowerSprite.class;
	}

	public MagicTower(){
		initialize( TowerType.MAGE, 1, 0 );
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.MAGE, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.MAGE, level );
	}

	@Override
	protected boolean doAttack( Char target ){
		//法球弹道，命中后再结算伤害（命中时仍按魔法源结算）
		return projectileAttack( target, "sprites/elfdefense/proj_magic.png", 0.22f );
	}
}
