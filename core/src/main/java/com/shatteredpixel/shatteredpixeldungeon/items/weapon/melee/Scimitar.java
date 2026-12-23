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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 弯刀：3 阶近战武器。
 * 使用【升级套件】可强化为金弯刀（仅模型改变）：攻击附带 +2 穿甲（忽视目标 2 点护甲）。
 * 等级/附魔/打磨状态全部保留。
 */
public class Scimitar extends MeleeWeapon {

	{
		image = ItemSpriteSheet.SCIMITAR;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.2f;

		tier = 3;
		DLY = 0.8f; //1.25x speed
	}

	//金弯刀形态（使用升级套件强化，仅模型改变 + 穿甲+2）
	public boolean golden = false;

	/** 穿甲值：金弯刀 +2，其余为 0（见 Char.attack 护甲减免处与 WndHero 属性栏）。 */
	public int armorPierce() {
		return golden ? 2 : 0;
	}

	//金弯刀名称（升级套件强化后；保留附魔前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	//武器速度与精准度描述之后，追加金形态新增效果（信息栏顺序：名称/描述/属性/速度精准/新增效果）
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	@Override
	public int max(int lvl) {
		return  4*(tier+1) +    //16 base, down from 20
				lvl*(tier+1);   //scaling unchanged
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		beforeAbilityUsed(hero, null);
		//1 turn less as using the ability is instant
		Buff.prolong(hero, SwordDance.class, 3+buffedLvl());
		hero.sprite.operate(hero.pos);
		hero.next();
		afterAbilityUsed(hero);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc", 4+buffedLvl());
		} else {
			return Messages.get(this, "typical_ability_desc", 4);
		}
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Integer.toString(4+level);
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GOLDEN, golden);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		golden = bundle.getBoolean(GOLDEN);
		//金弯刀形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_SCIMITAR;
		}
	}

	public static class SwordDance extends FlavourBuff {

		{
			announced = true;
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.DUEL_DANCE;
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (4 - visualcooldown()) / 4);
		}
	}

}
