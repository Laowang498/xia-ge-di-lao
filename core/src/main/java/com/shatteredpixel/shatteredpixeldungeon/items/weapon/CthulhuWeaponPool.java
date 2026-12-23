/*
 * 克苏鲁武器解锁池（2026-11-11）：12 挑战击杀克苏鲁时从池中随机解锁 1 件武器。
 *
 * 口径（玩家 2026-11-11 确认）：
 *  - 仅 12 挑战（activeChallenges() >= 12）击杀克苏鲁时，从解锁池随机抽取 1 件
 *    未解锁武器解锁（解锁后走各专属低概率掉落渠道，不在本处发放实体）；
 *  - 池内武器不参与任何常规掉落与嬗变；
 *  - 观察者 / 自定义种子 / 控制台作弊局不产生任何解锁；
 *  - 结构参照 CthulhuArmorPool，后续新传说武器按需加入 WEAPON_POOL。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class CthulhuWeaponPool {

	private CthulhuWeaponPool(){
		//工具类：禁止实例化
	}

	/** 克苏鲁武器解锁池：亚托克斯之剑（后续新传说武器按需追加） */
	@SuppressWarnings("unchecked")
	private static final Class<? extends MeleeWeapon>[] WEAPON_POOL = new Class[]{
			AatroxSword.class
	};

	/** 池内未解锁候选 */
	private static ArrayList<Class<? extends MeleeWeapon>> candidates(){
		ArrayList<Class<? extends MeleeWeapon>> result = new ArrayList<>();
		for (Class<? extends MeleeWeapon> cls : WEAPON_POOL){
			if (!MetaProgress.isWeaponUnlocked( cls.getSimpleName() )){
				result.add( cls );
			}
		}
		return result;
	}

	private static boolean suppressed(){
		return Dungeon.hero == null
				|| SpectatorMode.active
				|| Dungeon.consoleCheated
				|| !Dungeon.customSeedText.isEmpty();
	}

	/**
	 * 12 挑战击杀克苏鲁结算：从解锁池随机解锁 1 件未解锁武器。
	 * 由 {@code Cthulhu.die()} 在 FinaleBossLevel + locked 分支调用（护甲池之后）。
	 */
	public static void onCthulhuSlain( int challenges ){
		if (challenges < 12 || suppressed()){
			return;
		}

		ArrayList<Class<? extends MeleeWeapon>> pool = candidates();
		if (pool.isEmpty()){
			return;
		}
		Class<? extends MeleeWeapon> cls = pool.get( Random.Int( pool.size() ) );
		MetaProgress.unlockWeapon( cls.getSimpleName() );
		Catalog.setSeen( cls );
		GLog.p( Messages.get( CthulhuWeaponPool.class, "unlocked",
				Messages.titleCase( Messages.get( cls, "name" ) ) ) );
		MetaProgress.saveGlobal();
	}
}
