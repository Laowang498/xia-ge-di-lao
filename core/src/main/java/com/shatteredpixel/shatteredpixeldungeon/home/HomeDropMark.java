/*
 * 家园资源掉落：楼层初始怪标记。
 *
 * 与暗星/死亡倒计时使用的 FloorInitialMark 分开，避免家园掉落给所有楼层打标后
 * 影响零分挑战等既有逻辑。本标记只用于「地牢怪物掉落家园资源」的初始怪判定，
 * 结算后移除，保证复活/重复死亡不会重复掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

public class HomeDropMark extends Buff {

	/** 是否带家园掉落初始怪标记。 */
	public static boolean isMarked( Char c ){
		return c != null && c.buff( HomeDropMark.class ) != null;
	}

	/** 打标（幂等）。 */
	public static void apply( Mob mob ){
		if (mob == null || mob.buff( HomeDropMark.class ) != null) return;
		Buff.affect( mob, HomeDropMark.class );
	}

	/** 结算后移除，防止复活/重复死亡再次掉落。 */
	public static void consume( Char c ){
		if (c == null) return;
		HomeDropMark mark = c.buff( HomeDropMark.class );
		if (mark != null) mark.detach();
	}
}
