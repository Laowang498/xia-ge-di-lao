/*
 * 宝可梦模式·宠物属性（9 种，捕获时随机 1 个）
 *
 * 只用于特性抽取限制、特性伤害判定与详情页显示，不改主线元素体系。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.watabou.utils.Random;

public enum PetElement {

	METAL("金", 0xC0C0C0),
	WOOD("木", 0x4CAF50),
	WATER("水", 0x42A5F5),
	FIRE("火", 0xFF7043),
	EARTH("土", 0xA1887F),
	ELECTRIC("电", 0xFFEB3B),
	WIND("风", 0x26C6DA),
	DARK("暗", 0x7E57C2),
	NORMAL("普通", 0xE0E0E0),
	//追加属性放在末尾，旧存档的 ordinal 不变
	POISON("毒", 0xB05FD6),
	LIGHT("光", 0xFFF59D);

	public final String cn;
	public final int color;

	PetElement( String cn, int color ){
		this.cn = cn;
		this.color = color;
	}

	public static PetElement roll(){
		return values()[Random.Int( values().length )];
	}

	/** 攻击属性是否克制防御属性。普通系不参与克制。 */
	public static boolean beats( PetElement attacker, PetElement defender ){
		if (attacker == null || defender == null) return false;
		if (attacker == NORMAL || defender == NORMAL) return false;
		switch (attacker){
			case FIRE:     return defender == METAL;
			case METAL:    return defender == WOOD;
			case WOOD:     return defender == EARTH;
			case EARTH:    return defender == WATER;
			case WATER:    return defender == FIRE || defender == POISON;
			case DARK:     return defender == ELECTRIC;
			case ELECTRIC: return defender == LIGHT;
			case LIGHT:    return defender == DARK;
			case POISON:   return defender == WOOD;
			case WIND:     return defender == POISON;
			default:       return false;
		}
	}

	/**
	 * 技能属性对目标属性的伤害倍率：克制 ×1.3，被克制 ×0.7，其余 ×1.0。
	 * 仅用于技能直接造成的伤害段；持续伤害不吃倍率。
	 */
	public static float skillDamageMultiplier( PetElement skill, PetElement target ){
		if (skill == null || target == null) return 1f;
		if (skill == NORMAL || target == NORMAL) return 1f;
		if (beats( skill, target )) return 1.3f;
		if (beats( target, skill )) return 0.7f;
		return 1f;
	}

	/** 角色属性：野怪读取宝可梦档案，非野怪按普通处理。 */
	public static PetElement ofChar( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ){
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob pet =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)ch;
			int id = pet.data != null ? pet.data.element : pet.pokeElement;
			return id >= 0 && id < values().length ? values()[id] : NORMAL;
		}
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)ch;
			m.ensurePokeProfile();
			if (m.pokeElement >= 0 && m.pokeElement < values().length){
				return values()[m.pokeElement];
			}
		}
		return NORMAL;
	}
}
