/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 钻石巨锤：5 阶近战武器（锤）。巨魔首领使用的武器，正常人类不可能拿得动它。
 * 基础伤害 35~45、力量需求 30（首次升级 -1，此后每 3 级 -1，至少 22）；
 * 每级 +4 最低伤害 +6 最高伤害。
 * 十分缓慢：攻速 -25%（DLY = 4/3），不在武器描述中显示。
 * 武技：决斗家可使用原版锤子武技「重击」（Mace.heavyBlowAbility）。
 * 来源：营地花费 1100 金币解锁后在所有刷新 5 阶武器的地方出现。
 * 售价：500~1800（比常规武器售价高 30%）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class DiamondGreatHammer extends MeleeWeapon {

	/** 攻速倍率 0.75（即“攻速减少 25%”）：DLY = 1 / 0.75 = 4/3。 */
	public static final float DLY_SLOW = 4f / 3f;

	private static final int BASE_PRICE = 500;
	private static final int PRICE_PER_LEVEL = 130;
	private static final int MAX_PRICE = 1800;
	/** 售价比常规武器高 30%。 */
	private static final float PRICE_BONUS = 1.30f;

	{
		image = ItemSpriteSheet.DIAMOND_GREAT_HAMMER;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.85f;

		tier = 5;
		DLY = DLY_SLOW; //十分缓慢：攻速 -25%（不显示）
	}

	@Override
	public int min( int lvl ) {
		return 35 + 4 * Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		return 45 + 6 * Math.max(0, lvl);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = 30 - (lvl >= 1 ? 1 : 0) - lvl / 3;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(22, req);
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 2.0f );
	}

	//武技：原版锤子「重击」
	@Override
	public String targetingPrompt(){
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target){
		int dmgBoost = augment.damageFactor(6 + Math.round(1.5f * buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo(){
		int dmgBoost = levelKnown ? 6 + Math.round(1.5f * buffedLvl()) : 6;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 6 + Math.round(1.5f * level);
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}
}
