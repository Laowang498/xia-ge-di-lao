/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「空手道精神」状态：
 *  - 连续未装备武器的楼层数（进入新楼层时未装备则 +1，装备武器立即清零）
 *  - 达到 3 层后才进入可选池
 *  - 附带 饥渴难耐 / 给我砸 两个主动技能的冷却与次数在独立 Buff 中维护
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

public class KarateSpiritTracker extends Buff {

	/** 连续未装备武器的楼层数。 */
	public int weaponlessFloors = 0;
	/** 上次记账的楼层，避免同层重复 +1。 */
	public int lastFloor = Integer.MIN_VALUE;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	public static KarateSpiritTracker get( Hero hero ) {
		return hero == null ? null : hero.buff( KarateSpiritTracker.class );
	}

	public static KarateSpiritTracker ensure( Hero hero ) {
		return hero == null ? null : Buff.affect( hero, KarateSpiritTracker.class );
	}

	/** 当前是否装备了任何武器（主手/副手）。 */
	public static boolean hasWeapon( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		return hero.belongings.weapon() != null || hero.belongings.secondWep() != null;
	}

	/** 空手道精神是否满足触发条件（连续 3 层未装备武器）。 */
	public static boolean isEligible( Hero hero ) {
		if (hero == null) return false;
		KarateSpiritTracker t = get( hero );
		if (t == null) return false;
		return t.weaponlessFloors >= 3;
	}

	/** 进入新楼层：未装备武器则 +1，装备武器则清零。 */
	public static void onFloorEntered( Hero hero ) {
		if (hero == null) return;
		KarateSpiritTracker t = ensure( hero );
		if (t == null) return;
		if (t.lastFloor == Dungeon.depth) return;
		t.lastFloor = Dungeon.depth;
		if (hasWeapon( hero )) {
			t.weaponlessFloors = 0;
		} else {
			t.weaponlessFloors++;
		}
	}

	/** 装备武器：连续计数立即清零。 */
	public static void onWeaponEquipped( Hero hero ) {
		KarateSpiritTracker t = get( hero );
		if (t != null) {
			t.weaponlessFloors = 0;
		}
		//空手专属词条（79~81）：连续空手回合数同步清零
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UnarmedStreakTracker.reset( hero );
	}

	private static final String FLOORS = "karate_weaponless_floors";
	private static final String LAST   = "karate_last_floor";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FLOORS, weaponlessFloors );
		bundle.put( LAST, lastFloor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		weaponlessFloors = bundle.contains( FLOORS ) ? bundle.getInt( FLOORS ) : 0;
		lastFloor = bundle.contains( LAST ) ? bundle.getInt( LAST ) : Integer.MIN_VALUE;
	}
}
