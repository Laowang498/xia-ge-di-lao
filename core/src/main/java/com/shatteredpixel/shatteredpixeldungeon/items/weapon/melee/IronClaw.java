/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 普通铁琥：2 阶近战武器（爪）。
 * 基础伤害 1~4、力量需求 10（固定）；每级 +1 最大伤害、每 3 级 +2 最大伤害 +1 最小伤害。
 * 命中时额外造成 2 次伤害（额外段不触发攻击特效，词条附伤按 20% 结算）；对持盾单位 -80% 伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class IronClaw extends ClawWeapon {

	public static final float SHIELD_PENALTY = 0.80f;
	public static final float EXTRA_AFFIX_PCT = 0.20f;

	{
		image = ItemSpriteSheet.IRON_CLAW;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.15f;

		tier = 2;
	}

	@Override public float shieldPenalty(){ return SHIELD_PENALTY; }
	@Override public float extraAffixPct(){ return EXTRA_AFFIX_PCT; }
	@Override public float noDefenseBonusPct(){ return 0f; }
	@Override public float bleedTurns(){ return 0f; }

	@Override
	public int min( int lvl ) {
		return 1 + Math.max(0, lvl) / 3;
	}

	@Override
	public int max( int lvl ) {
		int l = Math.max(0, lvl);
		return 4 + l + 2 * (l / 3);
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
	public String statsInfo(){
		return Messages.get(this, "stats_desc", Math.round((1f - SHIELD_PENALTY) * 100f),
				Math.round(EXTRA_AFFIX_PCT * 100f));
	}
}