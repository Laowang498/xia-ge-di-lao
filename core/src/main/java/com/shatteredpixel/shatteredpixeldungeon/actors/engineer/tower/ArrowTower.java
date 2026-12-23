/*
 * 虾哥地牢 · 机关师：弓兵塔。
 *
 * 数值见 EngineerBalance：1 级 4~6 伤害、射程 4 格、冷却 1 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ArrowTowerSprite;

public class ArrowTower extends Tower {

	{
		spriteClass = ArrowTowerSprite.class;
	}

	public ArrowTower(){
		initialize( TowerType.ARROW, 1, 0 );
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.ARROW, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.ARROW, level );
	}

	@Override
	protected boolean doAttack( Char target ){
		//弓手开火 + 箭矢弹道，命中后再结算伤害
		return projectileAttack( target, "sprites/elfdefense/proj_arrow.png", 0.16f );
	}
}
