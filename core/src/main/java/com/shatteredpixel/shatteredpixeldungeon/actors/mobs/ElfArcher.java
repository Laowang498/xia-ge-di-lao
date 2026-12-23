/*
 * 围攻事件友方单位：精灵弓箭手。
 * 属性（用户设定）：血量18、远程攻击3~12/命中20/射程4、近战3~8/命中15、防御0~4、闪避13。
 * 行为：射程内且弹道无阻挡时射箭；被贴脸时自动切换近战。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfArcherSprite;
import com.watabou.utils.Random;

public class ElfArcher extends SiegeAllyMob {

	{
		spriteClass = ElfArcherSprite.class;

		HP = HT = 18;

		meleeDmgMin = 3;  meleeDmgMax = 8;   meleeAcc = 15;
		rangedDmgMin = 3; rangedDmgMax = 12; rangedAcc = 20;
	}

	@Override
	protected int rangedRange() {
		return 4;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 13;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 4 );
	}
}