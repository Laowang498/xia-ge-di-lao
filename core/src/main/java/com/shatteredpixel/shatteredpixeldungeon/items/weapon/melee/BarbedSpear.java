/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 倒勾长矛：2 阶近战武器（矛）。上面装了倒钩的铁制长矛，略微增强了威力。
 * 基础伤害 1~9、力量需求 10（固定）；每级 +1 最低伤害 +1 最高伤害。
 * 拥有较远的攻击距离（RCH = 2，固定值，不随等级增长）。
 * 武技：决斗家可使用原版长矛武技「突刺」（Spear.spikeAbility）。
 * 来源：常规 2 阶武器掉落池。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class BarbedSpear extends MeleeWeapon {

	private static final int MIN_PRICE = 100;
	private static final int MAX_PRICE = 300;
	private static final int PRICE_PER_LEVEL = 40;

	{
		image = ItemSpriteSheet.BARBED_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 2;
		RCH = 2; //较远的攻击距离（固定）
	}

	@Override
	public int min( int lvl ) {
		return 1 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		return 9 + Math.max(0, lvl);
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 10;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.1f );
	}

	//武技：原版长矛「突刺」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(9 + Math.round(2f * buffedLvl()));
		Spear.spikeAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 9 + Math.round(2f * buffedLvl()) : 9;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 9 + Math.round(2f * level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}
}
