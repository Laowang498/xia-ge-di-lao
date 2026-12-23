/*
 * 残破的克苏鲁之甲·水下护甲（2026-10-29）
 *
 * 复用原版 Barkskin 的护甲结算（Char.drRoll 读 Barkskin.currentLevel），
 * 但 不按回合衰减：只在脱战/换甲/死亡时由护甲或跟踪器移除。
 * 与玩家自己吃到的地缚根/土元素地缚根互不覆盖；currentLevel 取最大值。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class CthulhuWaterBarkskin extends Barkskin {

	/** 挂载：level = 5 + 护甲等级。 */
	public static void grant( Hero hero, int level ){
		if (hero == null || level <= 0) return;
		CthulhuWaterBarkskin buff = Buff.affect( hero, CthulhuWaterBarkskin.class );
		if (buff != null){
			buff.set( level, 1 );
		}
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof BrokenCthulhuArmor)){
			detach();
			return true;
		}
		//不递减 level：持续到战斗结束/换甲
		spend( TICK );
		return true;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", level() );
	}
}
