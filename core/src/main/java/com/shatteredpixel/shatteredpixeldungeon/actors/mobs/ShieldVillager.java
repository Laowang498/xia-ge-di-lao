/*
 * 围攻事件友方单位：持盾战士村民。
 * 属性（用户设定，2026-09-27 调整）：血量70、攻击4~14、防御2~12、命中17、闪避11。
 * 特性：持有盾牌，受到攻击 / BOOM爆炸伤害时 50% 概率格挡（至多格挡 7 次，次数随存档持久化）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldVillagerSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ShieldVillager extends SiegeAllyMob {

	{
		spriteClass = ShieldVillagerSprite.class;

		HP = HT = 70;

		meleeDmgMin = 4; meleeDmgMax = 14; meleeAcc = 17;
	}

	/** 剩余可格挡次数（至多 7 次） */
	private int blocksLeft = 7;

	@Override
	public int defenseSkill( Char enemy ) {
		return 11;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 2, 12 );
	}

	//*************************** 盾牌格挡 ***************************

	/** 攻击路径的格挡（近战/远程攻击经 Char.attack → defenseProc） */
	@Override
	public int defenseProc( Char enemy, int damage ) {
		if (tryShieldBlock()) {
			return 0;
		}
		return super.defenseProc( enemy, damage );
	}

	/** BOOM 爆炸不经过 defenseProc，直接在 damage 入口判定 */
	@Override
	public void damage( int dmg, Object src ) {
		if (dmg > 0 && src instanceof BoomZombie && tryShieldBlock()) {
			return;
		}
		super.damage( dmg, src );
	}

	private boolean tryShieldBlock() {
		if (blocksLeft <= 0) {
			return false;
		}
		if (Random.Float() < 0.5f) {
			blocksLeft--;
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
			}
			return true;
		}
		return false;
	}

	//*************************** 持久化 ***************************

	private static final String BLOCKS_LEFT = "blocks_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BLOCKS_LEFT, blocksLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( BLOCKS_LEFT )) {
			blocksLeft = bundle.getInt( BLOCKS_LEFT );
		}
	}
}