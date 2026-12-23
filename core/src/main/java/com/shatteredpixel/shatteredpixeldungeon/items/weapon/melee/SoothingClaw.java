/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 抚慰之爪：3 阶近战武器（爪）。
 * 基础伤害 1~6、力量需求 13（首次升级 -1，此后每 3 级 -1，至少 10）。
 * 每级 +1 最大伤害，每 2 级 +1 最小伤害。
 * 命中时额外造成 2 次伤害（额外段不触发攻击特效，词条附伤按 20% 结算）；
 * 对持盾单位 -80% 伤害；对无防御敌人 +50% 伤害并附加流血 3 回合。
 * 来源：花园「领悟」随机抽取池解锁后在 3 阶武器来源出现。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class SoothingClaw extends ClawWeapon {

	public static final float SHIELD_PENALTY = 0.80f;
	public static final float EXTRA_AFFIX_PCT = 0.20f;
	public static final float NO_DEFENSE_BONUS = 0.50f;
	public static final float BLEED_TURNS = 3f;

	private static final int MIN_PRICE = 150;
	private static final int MAX_PRICE = 700;
	private static final int PRICE_PER_LEVEL = 55;

	{
		image = ItemSpriteSheet.SOOTHING_CLAW;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.0f;

		tier = 3;
	}

	@Override public float shieldPenalty(){ return SHIELD_PENALTY; }
	@Override public float extraAffixPct(){ return EXTRA_AFFIX_PCT; }
	@Override public float noDefenseBonusPct(){ return NO_DEFENSE_BONUS; }
	@Override public float bleedTurns(){ return BLEED_TURNS; }

	@Override
	public int min( int lvl ) {
		return 1 + Math.max(0, lvl) / 2;
	}

	@Override
	public int max( int lvl ) {
		return 6 + Math.max(0, lvl);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = (lvl <= 0) ? 13 : (13 - 1 - lvl / 3);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	@Override
	public String statsInfo(){
		return Messages.get(this, "stats_desc", Math.round((1f - SHIELD_PENALTY) * 100f),
				Math.round(EXTRA_AFFIX_PCT * 100f), Math.round(NO_DEFENSE_BONUS * 100f),
				Math.round(BLEED_TURNS));
	}
}
