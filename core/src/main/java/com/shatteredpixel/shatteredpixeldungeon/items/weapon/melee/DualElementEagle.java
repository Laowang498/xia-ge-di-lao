/*
 * 虾哥地牢 · 双元素之鹰（4 阶特殊远程武器，2026-11-02）
 *  - 1~5 伤害（每级 +3 最大），力量 14（首级 -1、之后每 3 级 -1，最低 10），射程 3
 *  - 一次攻击连发两颗子弹：火焰弹先发，火焰弹命中后发射寒冰弹；每颗都按面板全额独立结算
 *  - 四种药水均可灌装：液火/冰霜 +50%，炼狱/冰暴 +100%；整次攻击只扣 1%
 *  - 火焰弹：灼烧 3 回合 + 火焰附伤；旧灼烧 → 7%+等级% 爆炸
 *  - 寒冰弹：冻伤 3.2 回合 + 魔法附伤；旧冻伤 → 7%+等级% 冰冻 1.5 回合
 *  - 每级冰火双份成长；攻击力增幅 50%
 *  - 炼金：冰霜沙漠之鹰 + 火焰沙漠之鹰 + 升级套件 + 25 能量（等级相加，词条随机）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

public class DualElementEagle extends DesertEagle {

	{
		image = ItemSpriteSheet.DUAL_ELEMENT_EAGLE;
		tier = 4;
	}

	@Override
	public int min(int lvl) {
		return 1;
	}

	@Override
	public int max(int lvl) {
		return 5 + 3 * lvl;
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
		Class<?> base = HomePotionCompat.baseClass(item);
		return base == PotionOfLiquidFlame.class || base == PotionOfFrost.class
				|| base == InfernalBrew.class || base == BlizzardBrew.class;
	}

	/** 双元素两个元素进阶效果的基础概率比单元素武器高 4%（7% → 11%，封顶仍 12%）。 */
	@Override
	protected float elementChance() {
		return Math.min(0.12f, 0.11f + 0.01f * level());
	}

	@Override
	protected void appendSecondary(Hero hero, Char enemy, boolean charged) {
		//第二发与主弹同规则：未充能 → 普通黄弹；充能 → 寒冰弹（火焰弹命中后由队列发射）
		shotQueue.add(new Shot(charged ? ShotElement.FROST : ShotElement.NORMAL,
				charged, 1f, 1f, true, true));
	}

	@Override
	public int value() {
		return Pricing.unified(this, tier, 1.0f);
	}

	// ==================== 炼金配方 ====================

	/**
	 * 冰霜沙漠之鹰 + 火焰沙漠之鹰 + 升级套件 → 双元素之鹰（25 能量）。
	 * 两把武器需已鉴定、未诅咒；结果等级 = 两把等级之和；词条挑战下附带随机词条（预览不掷点）。
	 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 3) {
				return false;
			}
			boolean frost = false;
			boolean flame = false;
			boolean kit = false;

			for (Item i : ingredients) {
				if (i == null || !i.isIdentified() || i.quantity() != 1) {
					return false;
				}
				if (i instanceof FrostDesertEagle) {
					if (frost || i.cursed) return false;
					frost = true;
				} else if (i instanceof FlameDesertEagle) {
					if (flame || i.cursed) return false;
					flame = true;
				} else if (i instanceof UpgradeKit) {
					if (kit) return false;
					kit = true;
				} else {
					return false;
				}
			}
			return frost && flame && kit;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 25;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = sampleOutput(ingredients);
			// 词条挑战：实际合成结果附带随机词条（预览走 sampleOutput，不掷点）
			AffixRoller.tryAffix(result);
			for (Item i : ingredients) {
				i.quantity(0);
			}
			return result;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			int lvl = 0;
			for (Item i : ingredients) {
				if (i instanceof FrostDesertEagle || i instanceof FlameDesertEagle) {
					lvl += Math.max(0, i.level());
				}
			}
			DualElementEagle gun = new DualElementEagle();
			gun.level(lvl);
			gun.cursed = false;
			gun.cursedKnown = true;
			gun.levelKnown = true;
			return gun;
		}
	}
}
