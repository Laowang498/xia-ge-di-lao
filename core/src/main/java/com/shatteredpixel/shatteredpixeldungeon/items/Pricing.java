package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;

/**
 * 装备统一定价（玩家 2026-10-31 审核通过，见 docs 装备价格统一审核表.txt）。
 *
 * 建议价 = 20 × 阶数 × 能力倍率 × (等级 + 1)
 * - 原版基准：1~5 阶原版装备 0 级价 = 20/40/60/80/100；
 * - 能力倍率由每件装备自己传入（面板倍率 × 特效倍率，逐件评定）；
 * - 附魔/诅咒系数沿用原版规则：好附魔 ×1.5（水晶附魔再 ×3）、诅咒 ÷2；
 * - 词条模式下按词条档位加价：普通 +20% / 稀有 +35% / 传说 +50%。
 */
public final class Pricing {

	private Pricing(){
	}

	//词条档位加价（审核表第四节）
	private static final float AFFIX_COMMON = 0.20f;
	private static final float AFFIX_RARE   = 0.35f;
	private static final float AFFIX_LEGEND = 0.50f;

	private static final int[] AFFIX_LEGEND_IDS = {
			1, 2, 8, 14, 18, 20, 21, 22, 23, 29, 40, 41, 44, 45, 46, 64, 70, 71 };
	private static final int[] AFFIX_RARE_IDS = {
			3, 4, 5, 6, 9, 10, 11, 12, 13, 15, 17, 19, 26, 27, 28, 30, 31, 33, 39, 42, 43,
			47, 48, 49, 50, 51, 52, 53, 55, 56, 57, 58, 59, 60, 61, 62, 63, 65, 66, 67, 68, 69 };

	public static int unified( Item item, int tier, float mult ){
		int price = Math.round( 20 * tier * mult );
		//等级系数：与原版一致，只在已知等级且有等级时放大
		if (item.levelKnown && item.level() > 0){
			price *= (item.level() + 1);
		}

		//附魔/诅咒系数（与原版武器、护甲一致）
		if (item instanceof Weapon){
			Weapon w = (Weapon)item;
			if (w.hasGoodEnchant()){
				price = Math.round( price * 1.5f );
				if (w.enchantment instanceof Crystal){
					price *= 3;
				}
			}
			if (w.cursedKnown && (w.cursed || w.hasCurseEnchant())){
				price /= 2;
			}
		} else if (item instanceof Armor){
			Armor a = (Armor)item;
			if (a.hasGoodGlyph()){
				price = Math.round( price * 1.5f );
			}
			if (a.cursedKnown && (a.cursed || a.hasCurseGlyph())){
				price /= 2;
			}
		}

		//词条加价（词条挑战模式生成装备时才可能有词条）
		if (item.affixes() != null && !item.affixes().isEmpty()){
			float bonus = 0;
			for (int[] affix : item.affixes()){
				bonus += affixBonus( affix[0] );
			}
			if (bonus > 0){
				price = Math.round( price * (1f + bonus) );
			}
		}

		return Math.max( 1, price );
	}

	private static float affixBonus( int id ){
		for (int legend : AFFIX_LEGEND_IDS){
			if (legend == id) return AFFIX_LEGEND;
		}
		for (int rare : AFFIX_RARE_IDS){
			if (rare == id) return AFFIX_RARE;
		}
		return AFFIX_COMMON;
	}
}
