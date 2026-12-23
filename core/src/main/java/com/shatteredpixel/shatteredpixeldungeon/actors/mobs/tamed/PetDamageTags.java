/*
 * 宝可梦模式·受伤元素判定（轻量推断）
 *
 * 项目现有伤害没有统一的元素参数，这里按伤害来源类名做保守推断：
 *  - 火焰/燃烧/爆炸 → 火
 *  - 冰/霜/雪/水 → 水
 *  - 闪电/电/特斯拉 → 电
 *  - 其余（普通攻击/毒/物理陷阱）→ 普通（视为物理）
 *
 * 只用于宠物特性减伤，不影响主线伤害结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import java.util.Locale;

public final class PetDamageTags {

	private PetDamageTags(){}

	public static PetElement elementOf( Object src ){
		if (src == null) return PetElement.NORMAL;

		String n = src.getClass().getSimpleName().toLowerCase( Locale.ROOT );

		if (n.contains( "fire" ) || n.contains( "flame" ) || n.contains( "burn" )
				|| n.contains( "blaze" ) || n.contains( "ember" ) || n.contains( "explos" )){
			return PetElement.FIRE;
		}
		if (n.contains( "frost" ) || n.contains( "ice" ) || n.contains( "snow" )
				|| n.contains( "chill" ) || n.contains( "water" )){
			return PetElement.WATER;
		}
		if (n.contains( "lightning" ) || n.contains( "electric" ) || n.contains( "tesla" )
				|| n.contains( "shock" ) || n.contains( "shocking" )){
			return PetElement.ELECTRIC;
		}
		return PetElement.NORMAL;
	}
}
