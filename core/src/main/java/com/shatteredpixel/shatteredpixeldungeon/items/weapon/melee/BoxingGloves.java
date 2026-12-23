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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 拳套：大力士的初始武器。
 * 1 阶近战武器，造成 2~8 点伤害，需要 11 点力量，非常快（2 倍速度）。
 */
public class BoxingGloves extends MeleeWeapon {

	{
		image = ItemSpriteSheet.GLOVES;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1.3f;

		tier = 1;
		DLY = 0.5f; //2x speed

		bones = false;
	}

	/**
	 * 大力士皮肤「深海女仆」（2026-11-01 用户口径）：
	 * 只在装备该高清皮肤时，初始武器图标换成不锈钢铁盆、命中音换成铁盆砸击音。
	 */
	public BoxingGloves(){
		super();
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin skin =
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin.equippedFor(
						com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.STRONGMAN);
		if (skin != null && skin.isHd()){
			image = ItemSpriteSheet.BASIN_STEEL;
		}
	}

	//武技：原版Gloves类「连击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(3+0.75*lvl) damage, roughly +100% base damage, +100% scaling
		int dmgBoost = augment.damageFactor(3 + buffedLvl());
		Sai.comboStrikeAbility(hero, target, 0, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 3 + buffedLvl() : 3;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", augment.damageFactor(dmgBoost));
		}
	}

	public String upgradeAbilityStat(int level){
		return "+" + augment.damageFactor(3 + level);
	}

	@Override
	public int min(int lvl) {
		return 2 + lvl; //2 base, +1 per level
	}

	@Override
	public int max(int lvl) {
		return 8 + lvl; //8 base, +1 per level
	}

	//拳套需要 11 点力量，且不会因为升级而降低需求
	@Override
	public int STRReq(int lvl) {
		return Math.max( 11, super.STRReq( lvl ) );
	}

}