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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempStrength;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/*
 * 临时力量药水：饮用后 +1 力量，持续 200 回合。
 * 仅由大力士遗骸掉落，不加入随机/商店/炼金来源。
 * 外观复用普通药瓶金色帧（标准广口药瓶）。
 */
public class PotionOfTempStrength extends Potion {

	{
		//复用普通药瓶金色帧（标准广口药瓶外观，与常规药瓶一致）
		image = ItemSpriteSheet.POTION_GOLDEN;

		unique = true;
	}

	//不走随机颜色识别，固定为金色普通药瓶图标
	@Override
	public void reset(){
		super.reset();
		image = ItemSpriteSheet.POTION_GOLDEN;
		color = "golden";
	}

	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public void apply( Hero hero ) {
		identify();

		//词条挑战：药水效果增幅（状态类延长持续时间）；女巫被动 ×1.5
		Buff.affect(hero, TempStrength.class,
				TempStrength.DURATION * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionMultiplier()
						* com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.witchPotionMult());
		hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "1", FloatingText.STRENGTH );

		GLog.p( Messages.get(this, "msg", hero.STR()) );
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}

	@Override
	public int energyVal() {
		return isKnown() ? 6 * quantity : super.energyVal();
	}
}