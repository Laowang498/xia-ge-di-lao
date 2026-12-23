/*
 * 虾哥地牢 - 「魅力」互动统一入口（2026-10-25）
 *
 * 口径（用户裁决）：
 *  - 魅力点数 = 神器位 + 副手位上的 72 号词条合计，不消耗；
 *  - 成功率 = 魅力点数 / 100（10 → 10%，100 → 100%）；
 *  - 「限男角色」= 女猎手 / 元素精灵 / 剑仙之外的全部职业；
 *  - 所有魅力互动只在「词条挑战」模式下可见（魅力词条本身只在该模式生成）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Random;

public final class CharmInteractions {

	private CharmInteractions(){
		//工具类：禁止实例化
	}

	/** 当前是否拥有魅力点数。 */
	public static boolean hasCharm(){
		return AffixStats.hasCharm();
	}

	/** 当前魅力点数（0~200，双神器位可叠加）。 */
	public static int points(){
		return AffixStats.charmPoints();
	}

	/** 成功率（0~1）。 */
	public static float chance(){
		return AffixStats.charmChance();
	}

	/** 是否男角色（女猎手 / 元素精灵 / 剑仙为女，其余职业按男处理）。 */
	public static boolean isMaleHero(){
		Hero hero = Dungeon.hero;
		if (hero == null) return false;
		switch (hero.heroClass){
			case HUNTRESS:
			case ELEMENTAL_ELF:
			case JIANXIAN:
				return false;
			default:
				return true;
		}
	}

	/** 是否满足「男角色 + 有魅力」：魅魔/前女友/希洛尔的限定条件。 */
	public static boolean canCharmMaleInteraction(){
		return hasCharm() && isMaleHero();
	}

	/** 掷一次成功率。没有魅力点数时恒失败。 */
	public static boolean rollSuccess(){
		return hasCharm() && Random.Float() < chance();
	}

	/** 是否处于词条挑战（整套魅力互动的前提）。 */
	public static boolean challengeActive(){
		return Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE );
	}
}
