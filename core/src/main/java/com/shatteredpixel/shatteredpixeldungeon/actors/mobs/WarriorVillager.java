/*
 * 围攻事件友方单位：战士村民（纯近战）。
 * 属性（用户设定，2026-09-27 调整）：血量50、攻击3~16、防御1~9、命中17、闪避11。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarriorVillagerSprite;
import com.watabou.utils.Random;

public class WarriorVillager extends SiegeAllyMob {

	{
		spriteClass = WarriorVillagerSprite.class;

		HP = HT = 50;

		meleeDmgMin = 3; meleeDmgMax = 16; meleeAcc = 17;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 11;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 1, 9 );
	}
}