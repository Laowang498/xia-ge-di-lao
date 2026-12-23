/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 噬血剑：5 阶近战武器（吸血鬼家族最喜爱的剑）。
 *   - 基础伤害 6~26（每 2 级 +1 最小 / 每级 +5 最大）
 *   - 力量需求 17（首次升级 -1，之后每 2 次升级 -1，下限 10）
 *   - [饮血]：命中实际造成生命损失的 15%（每级 +3%，至多 40%）转化为吸血治疗；
 *     治疗溢出（超出生命上限 / 被吸血疲劳限制的部分）转化为护盾，护盾上限 25（每级 +5，至多 80）
 *   - 售价比同阶武器贵 20%
 *   - 掉落：吸血鬼伯爵 10%（玩家击杀）/ 虚空宝箱（0.3% 随章节升至 3%）/ 次级BOSS房金宝箱（11 层起 3%）
 *   - 不参与常规掉落（仅嬗变可从 5 阶武器池以权重 0 产出）
 *
 *   命名说明：显示名「噬血剑」；与 1.2.43 传说天赋「饮血剑」（DRINK_BLOOD_SWORD）区分。
 *   英文类名沿用 BloodthirstSword（噬血），控制台编码 416 不变。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class BloodthirstSword extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.BLOODTHIRST_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 5;
	}

	//数值常量（供 WndUpgrade / 校验复用）
	public static final int BASE_MIN = 6;
	public static final int BASE_MAX = 26;
	public static final int MAX_PER_LEVEL = 5;
	public static final int VAMP_BASE = 15;
	public static final int VAMP_PER_LEVEL = 3;
	public static final int VAMP_CAP = 40;
	public static final int SHIELD_CAP_BASE = 25;
	public static final int SHIELD_CAP_PER_LEVEL = 5;
	public static final int SHIELD_CAP_MAX = 80;

	@Override
	public int min( int lvl ) {
		return BASE_MIN + Math.max(0, lvl) / 2;
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	//17，首次升级 -1，之后每 2 次升级 -1（下限 10）
	@Override
	public int STRReq( int lvl ) {
		int req = 17 - (lvl >= 1 ? 1 : 0) - Math.max(0, (lvl - 1) / 2);
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 当前吸血百分比（15% + 3%/级，至多 40%）。 */
	public int vampPct( int lvl ) {
		return Math.min(VAMP_BASE + VAMP_PER_LEVEL * Math.max(0, lvl), VAMP_CAP);
	}

	/** 当前吸血溢出护盾上限（25 + 5/级，至多 80）。 */
	public int shieldCap( int lvl ) {
		return Math.min(SHIELD_CAP_BASE + SHIELD_CAP_PER_LEVEL * Math.max(0, lvl), SHIELD_CAP_MAX);
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		int result = super.proc( attacker, defender, damage );

		if (attacker == Dungeon.hero
				&& defender != null && defender.isAlive()
				&& defender.alignment == Char.Alignment.ENEMY
				&& !DyingCounterShield.healingBlocked( attacker )) {

			//仅对实际造成生命损失的部分吸血：护盾全额吸收（实际掉血 0）不吸血，与 Vampiric 同口径
			int hpLost = Math.max( 0, result - defender.shielding() );
			if (hpLost > 0) {
				int healAmt = Math.max( 1, Math.round( hpLost * vampPct( level() ) / 100f ) );

				//统一吸血入口：受饥饿/吸血疲劳限制
				int healed = LifestealFatigue.heal( attacker, healAmt );
				if (healed > 0 && attacker.sprite != null) {
					attacker.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
				}

				//溢出治疗转护盾（上限随等级成长）
				int overflow = healAmt - healed;
				if (overflow > 0 && attacker.isAlive()) {
					int cap = shieldCap( level() );
					BloodthirstShield shield = Buff.affect( attacker, BloodthirstShield.class );
					if (shield != null && shield.target != null) {
						shield.incShield( overflow );
						if (shield.shielding() > cap) {
							shield.decShield( shield.shielding() - cap );
						}
					}
				}
			}
		}

		return result;
	}

	/** 饮血护盾：由溢出吸血治疗转化，总量不超过当前等级上限（随等级成长），无时间衰减。 */
	public static class BloodthirstShield extends ShieldBuff {
	}

	//售价比 5 阶武器贵 20%
	@Override
	public int value() {
		return Math.max( 1, Math.round( super.value() * 1.2f ) );
	}

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (isIdentified()) {
			info += "\n" + Messages.get( this, "vamp_desc", vampPct( level() ), shieldCap( level() ) );
		} else {
			info += "\n" + Messages.get( this, "typical_vamp_desc", vampPct( 0 ), shieldCap( 0 ) );
		}
		return info;
	}

	//--------------------------------------------------------------
	// 次级BOSS房金宝箱产出钩子（与 HolySword.maybeReplaceWeapon 同范式；11 层起的门槛由调用方判定）
	//--------------------------------------------------------------

	/** 按概率把金宝箱随机出的近战武器改写为噬血剑。 */
	public static Item maybeReplaceWeapon( Item rolled, float chance ) {
		if (!(rolled instanceof MeleeWeapon)) return rolled;
		if (Random.Float() < chance) return new BloodthirstSword();
		return rolled;
	}
}
