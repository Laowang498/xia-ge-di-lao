/*
 * 宝可梦模式·文本映射：特征 / 技能的中文显示名。
 * 供驯兽球描述、宠物详情窗、队伍面板共用，避免三处文案不一致。
 */

package com.shatteredpixel.shatteredpixeldungeon;

public final class PokemonText {

	private PokemonText(){}

	public static String traitName( int trait ){
		switch (trait){
			case PokemonMode.TRAIT_SWIFT:    return "迅捷";
			case PokemonMode.TRAIT_TOUGH:    return "厚皮";
			case PokemonMode.TRAIT_FRENZY:   return "残暴";
			case PokemonMode.TRAIT_VENOM:    return "毒牙";
			default: return "无";
		}
	}

	public static String skillName( int skill ){
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.nameOf( skill );
	}
}
