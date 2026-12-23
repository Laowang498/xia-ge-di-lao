/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * 重锤：5 阶近战武器（来源=所有会掉落 5 阶武器的地方）。
 * 基础伤害 10~45、力量需求 20（首次升级 -1、每 3 级再 -1、至少 14）；
 * 每级 +1 最低 / +4 最高伤害。
 * <p>
 * - [力量增幅]：超出力量需求的部分在破坏力上收益提升——每点超出力量最多额外提供 3 点伤害
 *   （即原版"0~超出力量"收益 ×3）；到达 10 级后提升为 ×4。
 * - 不太精准（ACC 0.75，命中 -25%）；非常沉重（DLY 1.5，挥动耗时 ×1.5）。
 */
public class HeavyHammer extends MeleeWeapon {

	{
		image = ItemSpriteSheet.HEAVY_HAMMER;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.9f;

		tier = 5;

		ACC = 0.75f; //不太精准：命中 -25%
		DLY = 1.5f;  //非常沉重：挥动耗时 ×1.5
	}

	/** 力量增幅倍数：3 倍（每点超出力量额外提供 0~3 伤害） */
	public static final int STR_AMP = 3;
	/** 10 级起力量增幅变为 4 倍 */
	public static final int STR_AMP_MAX = 4;
	/** 力量增幅提升等级阈值 */
	public static final int STR_AMP_UPGRADE_LEVEL = 10;

	@Override
	public int min( int lvl ) {
		return 10 + lvl;
	}

	@Override
	public int max( int lvl ) {
		return 45 + 4 * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//20，首次升级 -1，之后每 3 级 -1（至少 14）
		int req = 20 - (lvl >= 1 ? 1 : 0) - lvl / 3;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max( 14, req );
	}

	//武技：原版Mace类「重击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(5+1.5*lvl) damage, roughly +55% base dmg, +60% scaling
		int dmgBoost = augment.damageFactor(5 + Math.round(1.5f*buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + Math.round(1.5f*buffedLvl()) : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.round(1.5f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	/** 当前力量增幅倍数：3（10 级起 4）。 */
	public int strAmp(){
		return level() >= STR_AMP_UPGRADE_LEVEL ? STR_AMP_MAX : STR_AMP;
	}

	/** 详情页"额外力量伤害"显示口径：按力量增幅倍数放大（与 damageRoll 实际一致）。 */
	@Override
	protected int excessStrDamage(int exStr){
		return exStr * strAmp();
	}

	/**
	 * 伤害：与 MeleeWeapon 相同的基础/附魔增幅流程，仅把"多余力量"的随机收益放大为 ×3 / ×4。
	 */
	@Override
	public int damageRoll( Char owner ) {
		int damage;
		if (owner instanceof Hero){
			damage = augment.damageFactor( Hero.heroDamageIntRange( min(), max() ) );
		} else {
			damage = augment.damageFactor( Random.NormalIntRange( min(), max() ) );
		}
		if (owner instanceof Hero){
			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0){
				damage += Hero.heroDamageIntRange( 0, exStr * strAmp() );
			}
		}
		return damage;
	}

	@Override
	public String statsInfo(){
		String info = super.statsInfo();
		if (!info.equals("")){
			info += "\n";
		}
		if (level() >= STR_AMP_UPGRADE_LEVEL){
			info += Messages.get( this, "amp_desc_max", STR_AMP_MAX );
		} else {
			info += Messages.get( this, "amp_desc", STR_AMP, STR_AMP_MAX );
		}
		info += "\n" + Messages.get( this, "acc_desc" );
		info += "\n" + Messages.get( this, "dly_desc" );
		return info;
	}
}