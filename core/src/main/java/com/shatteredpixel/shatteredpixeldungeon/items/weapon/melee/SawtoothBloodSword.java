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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 锯刃血剑：血红宝石制作而成的锯齿宝剑，4 阶近战武器。
 * 基础伤害 4~24、力量需求 16；每级 +1min/+3max（6 级起 +1min/+4max）；
 * 首次升级 -1 力量需求，之后每 2 级再 -1。武技：与普通剑相同（横扫）。
 *
 * 特性[血刃]：
 *   ① 命中"无防御"目标（该轮护甲减免为 0）→ 施加流血（初始强度 6，约持续 6 回合）；
 *   ② 对已流血目标造成伤害 → 吸血 min(50%, 15% + 2% × 等级)（按实际血量损失）；
 *   ③ 对"带盾"目标（有护盾 Buff 或手持盾类武器，二者不叠加）伤害 -35%。
 *
 * 来源：局外花园小概率解锁后出现在 4 阶武器来源（掉落权重比常规低 40%）；祭坛献祭事件另有额外概率获取。
 */
public class SawtoothBloodSword extends MeleeWeapon {

	/** 施加的初始流血强度（原版流血按强度自然衰减，约合 6 回合） */
	public static final float BLEED_STRENGTH = 6f;
	/** 基础吸血比例 */
	public static final float LIFESTEAL_BASE = 0.15f;
	/** 每级吸血加成 */
	public static final float LIFESTEAL_PER_LVL = 0.02f;
	/** 吸血上限 */
	public static final float LIFESTEAL_MAX = 0.50f;
	/** 对带盾目标的伤害折减 */
	public static final float SHIELD_DAMAGE_PENALTY = 0.35f;

	//本次命中是否判定为"无防御"（由 Char.attack 置位，proc 结算后复位）
	public boolean pendingNoDefense = false;

	{
		image = ItemSpriteSheet.SAWTOOTH_BLOOD_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 4;
	}

	@Override
	public int min( int lvl ) {
		return 4 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max(0, lvl);
		if (lvl <= 5){
			return 24 + 3 * lvl;
		}
		return 24 + 15 + 4 * (lvl - 5);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = 16 - (lvl >= 1 ? 1 : 0) - lvl / 2;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 当前吸血比例（上限 50%）。 */
	public float lifestealPercent(){
		return Math.min(LIFESTEAL_MAX, LIFESTEAL_BASE + LIFESTEAL_PER_LVL * Math.max(0, level()));
	}

	public static SawtoothBloodSword attackingBloodSword( Hero hero ){
		if (hero == null) return null;
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof SawtoothBloodSword ? (SawtoothBloodSword) wep : null;
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		if (attacker == null || defender == null) return damage;
		if (defender.alignment == attacker.alignment) return damage;

		boolean noDefense = pendingNoDefense;
		pendingNoDefense = false;

		//① 无防御命中 → 施加流血
		if (noDefense && defender.isAlive()){
			Bleeding bleed = Buff.affect(defender, Bleeding.class);
			if (bleed != null && bleed.target != null){
				bleed.set( BLEED_STRENGTH );
			}
		}

		//② 对已流血目标 → 吸血（仅按实际血量损失）
		Bleeding existing = defender.buff( Bleeding.class );
		if (existing != null && damage > 0){
			int hpLost = Math.max(0, damage - defender.shielding());
			if (hpLost > 0){
				int healAmt = Math.round(hpLost * lifestealPercent());
				if (healAmt > 0){
					int healed = LifestealFatigue.heal( attacker, healAmt );
					if (healed > 0 && attacker.sprite != null){
						attacker.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
					}
				}
			}
		}

		return damage;
	}

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		String mech;
		if (isIdentified()){
			mech = Messages.get(this, "mech_desc",
					Math.round(BLEED_STRENGTH),
					Math.round(lifestealPercent() * 100),
					Math.round(LIFESTEAL_MAX * 100),
					Math.round(SHIELD_DAMAGE_PENALTY * 100));
		} else {
			mech = Messages.get(this, "typical_mech_desc",
					Math.round(BLEED_STRENGTH),
					Math.round(LIFESTEAL_BASE * 100),
					Math.round(LIFESTEAL_MAX * 100),
					Math.round(SHIELD_DAMAGE_PENALTY * 100));
		}
		return (info == null || info.trim().isEmpty()) ? mech : info + "\n" + mech;
	}

	//武技：普通剑的横扫
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}
}
