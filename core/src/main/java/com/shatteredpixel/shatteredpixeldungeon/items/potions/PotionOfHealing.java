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

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class PotionOfHealing extends Potion {

	{
		icon = ItemSpriteSheet.Icons.POTION_HEALING;

		bones = true;
	}
	
	@Override
	public void apply( Hero hero ) {
		identify();
		//传奇天赋（2026-11-14）：吸血之牙——喝下治疗药水时重置本层次数
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.vampiricFangResetOnPotion( hero );
		cure( hero );
		heal( hero );
	}

	public static void heal( Char ch ){
		if (ch == Dungeon.hero && Dungeon.isChallenged(Challenges.NO_HEALING)){
			pharmacophobiaProc(Dungeon.hero);
		} else if (ch == Dungeon.hero && ch.buff(DyingCounterShield.class) != null){
			//传奇天赋：濒死反击护盾存在期间无法获得治疗
			GLog.w("濒死反击：护盾存在，无法获得治疗");
		} else {
			//starts out healing 30 hp, equalizes with hero health total at level 11
			int healAmt = (int) (0.8f * ch.HT + 14);
			//词条挑战：药水效果增幅（治疗类）
			healAmt = Math.round(healAmt * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionMultiplier());
			//传奇天赋（2026-11-04）：吸血之牙治疗药水效果 -25%、饮血剑·血宴变种效能减半（叠乘）
			healAmt = Math.round(healAmt * com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.healingPotionMult( ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
							? (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) ch : null ));
			//传奇天赋：统一治疗增幅由 Healing.setHeal 内部调用 ampHeal 处理，此处不再单独加成
			Healing healing = Buff.affect(ch, Healing.class);
			healing.setHeal(healAmt, 0.25f, 0, true);
			if (ch == Dungeon.hero){
				GLog.p( Messages.get(PotionOfHealing.class, "heal") );
			}
		}
	}

	public static void pharmacophobiaProc( Hero hero ){
		// harms the hero for ~40% of their max HP in poison
		Buff.affect( hero, Poison.class).set(4 + hero.lvl/2);
	}
	
	public static void cure( Char ch ) {
		Buff.detach( ch, Poison.class );
		Buff.detach( ch, Cripple.class );
		Buff.detach( ch, Weakness.class );
		Buff.detach( ch, Vulnerable.class );
		Buff.detach( ch, Bleeding.class );
		Buff.detach( ch, Blindness.class );
		Buff.detach( ch, Drowsy.class );
		Buff.detach( ch, Slow.class );
		Buff.detach( ch, Vertigo.class);
		//家园麻醉药剂：困倦与麻醉属于可被治疗药水解除的负面效果
		Buff.detach( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnestheticDrowsy.class );
		Buff.detach( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia.class );
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}

	// ==================== 宝可梦模式：喂养宠物（2026-11-11） ====================
	public static final String AC_FEED = "FEED";

	@Override
	public java.util.ArrayList<String> actions( Hero hero ) {
		java.util.ArrayList<String> actions = super.actions( hero );
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.canFeed()){
			actions.add( AC_FEED );
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (action.equals( AC_FEED )) return "喂养";
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ) {
		if (action.equals( AC_FEED )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.feedFromItem( this, hero );
			return;
		}
		super.execute( hero, action );
	}
}
