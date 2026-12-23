/*
 * 宝可梦模式·怪物特性（16 条）
 *
 * 图标顺序与本枚举 ordinal 一致：interfaces/traits.png 8 列 × 2 行。
 * 抽取规则详见 docs/宝可梦模式/族群与特性设定.md 第十一节。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.watabou.utils.Random;

public enum PetTrait {

	SOFT("柔软"),            //0
	POISON_IMMUNE("免毒"),   //1
	SLEEP_IMMUNE("不眠"),    //2
	SLOW("迟钝"),            //3
	WATER_GUARD("蓄水"),     //4
	CHARGE_GUARD("蓄能"),    //5
	FIRE_GUARD("闪火"),      //6
	INTIMIDATE("恐吓"),      //7
	SILENCE("沉默"),         //8
	RUSH("冲锋"),            //9
	SPORE("孢子"),           //10
	STATIC("静电"),          //11
	STRONG("大力士"),        //12
	MAGE("法师"),            //13
	STONE_GARGOYLE("石像鬼"), //14：每个索敌自身的敌人使防御区间 +1
	ADAPTABLE("随遇而安");    //15：场上恢复较慢，野怪脱战后恢复

	public final String cn;

	PetTrait( String cn ){
		this.cn = cn;
	}

	public static boolean has( int t1, int t2, PetTrait trait ){
		return t1 == trait.ordinal() || t2 == trait.ordinal();
	}

	/** 普通怪 1 条；精英 1~2 条。返回 {t1, t2}，无则 -1。 */
	public static int[] roll( PetRace race, PetElement element, boolean elite ){
		int count = elite && Random.Int( 2 ) == 0 ? 2 : 1;
		int[] picked = new int[]{ -1, -1 };

		for (int k = 0; k < count; k++){
			int total = 0;
			for (PetTrait t : values()){
				if (contains( picked, t.ordinal() )) continue;
				if (conflicts( picked, t )) continue;
				total += weight( race, element, t );
			}
			if (total <= 0) break;

			int r = Random.Int( total );
			for (PetTrait t : values()){
				if (contains( picked, t.ordinal() )) continue;
				if (conflicts( picked, t )) continue;
				int w = weight( race, element, t );
				if (r < w){
					picked[k] = t.ordinal();
					break;
				}
				r -= w;
			}
		}
		return picked;
	}

	private static boolean contains( int[] picked, int v ){
		return picked[0] == v || picked[1] == v;
	}

	private static boolean conflicts( int[] picked, PetTrait t ){
		for (int p : picked){
			if (p < 0) continue;
			PetTrait other = values()[p];
			if (isElementGuard( t ) && isElementGuard( other )) return true;
			if ((t == SLOW && other == RUSH) || (t == RUSH && other == SLOW)) return true;
		}
		return false;
	}

	public static boolean isElementGuard( PetTrait t ){
		return t == WATER_GUARD || t == CHARGE_GUARD || t == FIRE_GUARD;
	}

	public static int weight( PetRace race, PetElement element, PetTrait t ){
		//元素硬限制
		if (t == WATER_GUARD && element == PetElement.FIRE) return 0;
		if (t == CHARGE_GUARD && element == PetElement.WOOD) return 0;
		if (t == FIRE_GUARD && element == PetElement.WATER) return 0;

		if (excluded( race, t )) return 0;

		int w = primary( race, t ) ? 5 : (secondary( race, t ) ? 2 : 1);

		//属性加权
		if (t == CHARGE_GUARD && (element == PetElement.ELECTRIC || element == PetElement.METAL)){
			w = Math.round( w * 1.5f );
		} else if (t == WATER_GUARD && (element == PetElement.WATER || element == PetElement.EARTH)){
			w = Math.round( w * 1.5f );
		} else if (t == FIRE_GUARD && (element == PetElement.FIRE || element == PetElement.WIND)){
			w = Math.round( w * 1.5f );
		}
		return w;
	}

	private static boolean excluded( PetRace race, PetTrait t ){
		switch (race){
			case RAT:       return t == SOFT;
			case SLIME:     return t == STRONG || t == MAGE;
			case BEASTMAN:  return t == MAGE;
			case CONSTRUCT: return t == SOFT || t == WATER_GUARD || t == FIRE_GUARD;
			case DEMON:     return t == WATER_GUARD;
			case HUMAN:     return t == SOFT;
			default:        return false;
		}
	}

	private static boolean primary( PetRace race, PetTrait t ){
		switch (race){
			case RAT:       return t == POISON_IMMUNE || t == STATIC;
			case SLIME:     return t == SOFT || t == POISON_IMMUNE || t == WATER_GUARD || t == SPORE;
			case BEASTMAN:  return t == INTIMIDATE || t == RUSH || t == STRONG;
			case BAT:       return t == SLEEP_IMMUNE || t == RUSH;
			case UNDEAD:    return t == POISON_IMMUNE || t == SLEEP_IMMUNE;
			case ARTHROPOD: return t == SOFT || t == POISON_IMMUNE || t == STATIC || t == SPORE;
			case PLANT:     return t == SPORE || t == WATER_GUARD;
			case CONSTRUCT: return t == POISON_IMMUNE || t == SLEEP_IMMUNE || t == SLOW || t == CHARGE_GUARD;
			case DEMON:     return t == FIRE_GUARD || t == SILENCE;
			case ELEMENTAL: return t == WATER_GUARD || t == CHARGE_GUARD || t == FIRE_GUARD;
			case HUMAN:     return t == INTIMIDATE || t == SILENCE || t == RUSH || t == STRONG || t == MAGE;
			case BEAST:     return t == STRONG || t == RUSH;
			default:        return false;
		}
	}

	private static boolean secondary( PetRace race, PetTrait t ){
		switch (race){
			case RAT:       return t == SLOW || t == RUSH || t == SPORE || t == STRONG;
			case SLIME:     return t == SLOW || t == STATIC;
			case BEASTMAN:  return t == SOFT || t == POISON_IMMUNE || t == SLOW
					|| t == FIRE_GUARD || t == SILENCE || t == STATIC;
			case BAT:       return t == SOFT || t == FIRE_GUARD || t == INTIMIDATE
					|| t == STATIC || t == STRONG;
			case UNDEAD:    return t == SOFT || t == SLOW || t == SILENCE || t == STATIC
					|| t == STRONG || t == MAGE;
			case ARTHROPOD: return t == SLOW || t == WATER_GUARD || t == CHARGE_GUARD
					|| t == RUSH || t == STRONG;
			case PLANT:     return t == SOFT || t == POISON_IMMUNE || t == SLOW
					|| t == STRONG || t == MAGE;
			case CONSTRUCT: return t == STATIC || t == STRONG || t == MAGE;
			case DEMON:     return t == SOFT || t == CHARGE_GUARD || t == INTIMIDATE
					|| t == RUSH || t == STRONG || t == MAGE;
			case ELEMENTAL: return t == SOFT || t == POISON_IMMUNE || t == SLEEP_IMMUNE
					|| t == STATIC || t == STRONG || t == MAGE;
			case HUMAN:     return t == SLOW;
			case BEAST:     return t == SOFT || t == POISON_IMMUNE || t == SLOW
					|| t == FIRE_GUARD || t == INTIMIDATE || t == STATIC;
			default:        return false;
		}
	}
}
