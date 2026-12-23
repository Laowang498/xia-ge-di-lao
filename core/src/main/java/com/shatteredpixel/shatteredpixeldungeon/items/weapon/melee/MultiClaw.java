/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 多爪铁琥：3 阶近战武器（爪）。
 * 基础伤害 1~6、力量需求 13（首次升级 -1，此后每 3 级 -1，至少 10）；
 * 每级 +1 最大伤害、每 3 级 +2 最大伤害 +1 最小伤害。
 * 命中时额外造成 2 次伤害（额外段不触发攻击特效，词条附伤按 30% 结算）；
 * 对持盾单位 -50% 伤害；对无防御敌人 +30% 伤害并附加流血 3 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class MultiClaw extends ClawWeapon {

	public static final float SHIELD_PENALTY = 0.50f;
	public static final float EXTRA_AFFIX_PCT = 0.30f;
	public static final float NO_DEFENSE_BONUS = 0.30f;
	public static final float BLEED_TURNS = 3f;

	{
		image = ItemSpriteSheet.MULTI_CLAW;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.05f;

		tier = 3;
	}

	@Override public float shieldPenalty(){ return SHIELD_PENALTY; }
	@Override public float extraAffixPct(){ return EXTRA_AFFIX_PCT; }
	@Override public float noDefenseBonusPct(){ return NO_DEFENSE_BONUS; }
	@Override public float bleedTurns(){ return BLEED_TURNS; }

	@Override
	public int min( int lvl ) {
		return 1 + Math.max(0, lvl) / 3;
	}

	@Override
	public int max( int lvl ) {
		int l = Math.max(0, lvl);
		return 6 + l + 2 * (l / 3);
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
	public String statsInfo(){
		return Messages.get(this, "stats_desc", Math.round((1f - SHIELD_PENALTY) * 100f),
				Math.round(EXTRA_AFFIX_PCT * 100f), Math.round(NO_DEFENSE_BONUS * 100f),
				Math.round(BLEED_TURNS));
	}
}