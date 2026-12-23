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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class KingsCrown extends Item {
	
	private static final String AC_WEAR = "WEAR";
	
	{
		image = ItemSpriteSheet.CROWN;

		defaultAction = AC_WEAR;

		unique = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_WEAR );
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals(AC_WEAR)) {

			curUser = hero;
			if (hero.belongings.armor() != null){
				Armor armor = hero.belongings.armor();
				if (armor.hasIntrinsicActiveAbility() || armor.isHeroic()) {
					GLog.w( "该护甲已有主动技能，无法附着皇冠" );
				} else {
					GameScene.show( new WndChooseAbility(this, armor, hero));
				}
			} else {
				GLog.w( Messages.get(this, "naked"));
			}
			
		}
	}
	
	/**
	 * 英雄是否已经有皇冠（玩家口径 2026-11-08）：已戴过（英雄甲有职业能力）或背包里还揣着一个。
	 * 是的话第三阶段 BOSS 不再掉皇冠——再掉一个也只能烂在地上。
	 */
	public static boolean heroAlreadyHasCrown(){
		Hero h = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (h == null) return false;
		if (h.armorAbility != null) return true;
		return h.belongings.getItem( KingsCrown.class ) != null;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	public void upgradeArmor(Hero hero, Armor armor, ArmorAbility ability) {
		if (armor == null || armor.hasIntrinsicActiveAbility() || armor.isHeroic()) {
			GLog.w( "该护甲已有主动技能，无法附着皇冠" );
			return;
		}

		detach(hero.belongings.backpack);
		Catalog.countUse( getClass() );

		hero.sprite.emitter().burst( Speck.factory( Speck.CROWN), 12 );
		hero.spend(Actor.TICK);
		hero.busy();

		if (armor != null){

			if (ability instanceof Ratmogrify){
				GLog.p(Messages.get(this, "ratgraded"));
			} else {
				GLog.p(Messages.get(this, "upgraded"));
			}

			//就地赋能：保留护甲本体（等级/阶/刻印/纹章/词条/自身特效与充能全部不动），
			//仅打上英雄甲标记、给初始充能并挂载回充；外观与图标随之变为英雄甲。
			armor.makeHeroic(hero);
			if (hero.belongings.armor == armor) {
				((HeroSprite) hero.sprite).updateArmor();
			}
		}

		hero.armorAbility = ability;
		Talent.initArmorTalents(hero);
		com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry
				.recordArmorAbility(hero.heroClass, hero.subClass, ability);

		hero.sprite.operate( hero.pos );
		Sample.INSTANCE.play( Assets.Sounds.MASTERY );
	}

}
