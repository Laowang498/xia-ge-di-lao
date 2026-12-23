/*
 * 虾哥地牢 · 机关师：建造/升级冷却（M5）。
 *
 * 每个塔种独立冷却（投矛 40 / 水晶 70 / 兵营 125 / 冰炮 150 回合）；
 * 建造或升级该塔种后刷新，冷却中不能再次建造/升级同种塔。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

public class EngineerBuildCooldown extends Buff {

	private final int[] cooldowns = new int[TowerType.values().length];

	{
		revivePersists = true;
	}

	public static EngineerBuildCooldown get( Hero hero ){
		return hero == null ? null : hero.buff( EngineerBuildCooldown.class );
	}

	/** 该塔种是否已冷却完毕。 */
	public static boolean ready( Hero hero, TowerType type ){
		EngineerBuildCooldown buff = get( hero );
		return buff == null || buff.cooldowns[type.ordinal()] <= 0;
	}

	/** 该塔种剩余冷却回合。 */
	public static int remaining( Hero hero, TowerType type ){
		EngineerBuildCooldown buff = get( hero );
		return buff == null ? 0 : Math.max( 0, buff.cooldowns[type.ordinal()] );
	}

	/** 建造/升级后刷新该塔种冷却。 */
	public static void trigger( Hero hero, TowerType type ){
		if (hero == null || type == null){
			return;
		}
		EngineerBuildCooldown buff = Buff.affect( hero, EngineerBuildCooldown.class );
		buff.cooldowns[type.ordinal()] = EngineerBalance.buildCooldown( type );
	}

	@Override
	public boolean act(){
		for (int i = 0; i < cooldowns.length; i++){
			if (cooldowns[i] > 0){
				cooldowns[i]--;
			}
		}
		spend( TICK );
		return true;
	}

	private static final String CD = "eng_build_cd_";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		for (TowerType t : TowerType.values()){
			bundle.put( CD + t.name(), cooldowns[t.ordinal()] );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		for (TowerType t : TowerType.values()){
			if (bundle.contains( CD + t.name() )){
				cooldowns[t.ordinal()] = bundle.getInt( CD + t.name() );
			}
		}
	}
}
