/*
 * 虾哥地牢 · 冰霜沙漠之鹰（3 阶特殊远程武器，2026-11-02）
 *  - 1~5 伤害（每级 +2 最大），力量 14（首级 -1、之后每 3 级 -1，最低 10），射程 3
 *  - 冰霜药剂 +50% / 冰暴魔药 +100% 充能；攻击扣 1%
 *  - 充能弹：冻伤 3.2 回合 + 魔法附伤 1~(2+等级)；命中前已有冻伤 → 7%+等级%（上限 12%）冰冻 1.5 回合
 *  - 攻击力增幅 100%
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class FrostDesertEagle extends DesertEagle {

	{
		image = ItemSpriteSheet.FROST_DESERT_EAGLE;
		tier = 3;
	}

	@Override
	public int min(int lvl) {
		return 1;
	}

	@Override
	public int max(int lvl) {
		return 5 + 2 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) {
			return 14;
		}
		return Math.max(10, 14 - 1 - lvl / 3);
	}

	@Override
	protected ShotElement primaryElement() {
		return ShotElement.FROST;
	}

	@Override
	protected boolean acceptsPotion(Item item) {
		return HomePotionCompat.matches(item, PotionOfFrost.class) || item instanceof BlizzardBrew;
	}

	@Override
	public int value() {
		return Pricing.unified(this, tier, 1.0f);
	}

	/** 掉落用：按词条挑战规则附带随机词条（无挑战时为空操作）。 */
	public static FrostDesertEagle createForDrop() {
		FrostDesertEagle gun = new FrostDesertEagle();
		AffixRoller.tryAffix(gun);
		return gun;
	}
}
