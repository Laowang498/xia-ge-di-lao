/*
 * 拟态怪假楼梯·坠落死亡原因（2026-11-23 玩家口径）。
 *
 * 与普通深渊坠落（Chasm）区分：
 *  - 死亡提示与排行榜死因均记为「拟态怪变成的楼梯」；
 *  - 仍按坠落死亡处理（保留坠落死亡徽章判定）；
 *  - 只作为 Hero.damage 的 cause 使用，由 Hero.reallyDie 调用 onDeath()。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class MimicStairFall implements Hero.Doom {

	@Override
	public void onDeath() {
		Badges.validateDeathFromFalling();
		Dungeon.fail( MimicStairFall.class );
		GLog.n( Messages.get( MimicStairFall.class, "ondeath" ) );
	}
}
