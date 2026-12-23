/*
 * 虾哥地牢 · 机关师：防御塔种类。
 *
 * M5：投矛塔（初始）、兵营（初始）、破碎水晶塔（T3+1）、冰炮塔（T3+1）。
 * 弓兵塔 / 魔法塔为 M3 遗留，仅用于读取旧档，不再出现在建造菜单。
 * 所有数值集中在 EngineerBalance，本枚举只负责标识、显示名与实例化。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.ArrowTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.BarracksTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.CrystalTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.IceCannonTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.MagicTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.SpearTower;

public enum TowerType {

	ARROW( "弓兵塔" ),
	MAGE( "魔法塔" ),
	SPEAR( "投矛塔" ),
	BARRACKS( "兵营" ),
	CRYSTAL( "破碎水晶塔" ),
	ICE( "冰炮塔" );

	public final String displayName;

	TowerType( String displayName ){
		this.displayName = displayName;
	}

	/** 新建 1 级塔实例；未知类型返回 null（由调用方兜底）。 */
	public Tower create(){
		switch (this){
			case MAGE:
				return new MagicTower();
			case SPEAR:
				return new SpearTower();
			case BARRACKS:
				return new BarracksTower();
			case CRYSTAL:
				return new CrystalTower();
			case ICE:
				return new IceCannonTower();
			case ARROW:
			default:
				return new ArrowTower();
		}
	}
}
