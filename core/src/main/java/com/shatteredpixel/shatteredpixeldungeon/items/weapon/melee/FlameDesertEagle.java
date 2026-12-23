/*
 * 虾哥地牢 · 火焰沙漠之鹰（3 阶特殊远程武器，2026-11-02）
 *  - 1~5 伤害（每级 +2 最大），力量 14（首级 -1、之后每 3 级 -1，最低 10），射程 3
 *  - 液火药剂 +50% / 炼狱魔药 +100% 充能；攻击扣 1%
 *  - 充能弹：灼烧 3 回合 + 火焰附伤 1~(2+等级)；命中前已有灼烧 → 7%+等级%（上限 12%）火焰爆炸
 *    （主目标 10% 最大生命值——BOSS 5%/克苏鲁 2%，3×3 范围内敌人 50%）
 *  - 攻击力增幅 50%
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class FlameDesertEagle extends DesertEagle {

	{
		image = ItemSpriteSheet.FLAME_DESERT_EAGLE;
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
	public float attackBonusFactor() {
		return 0.5f;
	}

	@Override
	protected ShotElement primaryElement() {
		return ShotElement.FIRE;
	}

	@Override
	protected boolean acceptsPotion(Item item) {
		return item instanceof PotionOfLiquidFlame || HomePotionCompat.matches(item, InfernalBrew.class);
	}

	@Override
	public int value() {
		return Pricing.unified(this, tier, 1.0f);
	}

	/** 掉落用：按词条挑战规则附带随机词条（无挑战时为空操作）。 */
	public static FlameDesertEagle createForDrop() {
		FlameDesertEagle gun = new FlameDesertEagle();
		AffixRoller.tryAffix(gun);
		return gun;
	}
}
