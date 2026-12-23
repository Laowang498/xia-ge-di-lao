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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class PotionOfExperience extends Potion {

	{
		icon = ItemSpriteSheet.Icons.POTION_EXP;

		bones = true;

		talentFactor = 2f;
	}
	
	@Override
	public void apply( Hero hero ) {
		identify();
		hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(hero.maxExp()), FloatingText.EXPERIENCE);
		hero.earnExp( hero.maxExp(), getClass() );
		new Flare( 6, 32 ).color(0xFFFF00, true).show( curUser.sprite, 2f );

		//词条挑战：药水效果增幅达到满值（50%）时，额外获得随机 1 点天赋点
		if (com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionAtMax()){
			grantRandomTalentPoint( hero );
		}
	}

	//随机挑选一个可继续升级、且所在层已解锁的天赋 +1
	private void grantRandomTalentPoint( Hero hero ){
		//变怪物挑战：职业天赋全禁用，该项增幅不再发放（避免"声称+1但实际无效"的误导提示）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			return;
		}
		ArrayList<Talent> candidates = new ArrayList<>();
		for (int tier = 0; tier < hero.talents.size(); tier++){
			//第3层需已选定子职业，第4层需已获得护甲能力
			if (tier == 2 && hero.subClass == HeroSubClass.NONE) continue;
			if (tier == 3 && hero.armorAbility == null) continue;
			for (Talent t : hero.talents.get(tier).keySet()){
				if (hero.pointsInTalent(t) < t.maxPoints()){
					candidates.add(t);
				}
			}
		}
		if (candidates.isEmpty()) return;
		//Random.Int(n) 取 [0,n)，原先用 size()-1 会永远选不到最后一个候选，改为 size()
		Talent picked = candidates.get( Random.Int( candidates.size() ) );
		hero.upgradeTalent( picked );
		GLog.p("药水增幅满溢：随机天赋点 +1");
	}
	
	@Override
	public int value() {
		return isKnown() ? 50 * quantity : super.value();
	}

	@Override
	public int energyVal() {
		return isKnown() ? 10 * quantity : super.energyVal();
	}
}
