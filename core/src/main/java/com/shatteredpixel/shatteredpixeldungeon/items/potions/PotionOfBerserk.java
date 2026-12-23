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
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BerserkEruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 狂暴药剂：饮用后获得10回合狂暴状态（行为与血狂者"嗜血狂暴"完全一致：全图自动索敌攻击、攻速/移速翻倍、攻击+25%、吸血15%）。
 * 若已处于任意狂暴状态（药水/嗜血狂暴/终极狂暴）则清除狂暴进入冷静。
 * 来源与常规药水一致（加入药水生成池）。
 */
public class PotionOfBerserk extends Potion {

	{
		//背包格子右上角小图标：复用原版狂暴状态图标
		icon = ItemSpriteSheet.Icons.POTION_BERSERK;
	}

	@Override
	protected void drink( Hero hero ) {
		//天狗剧情：狂暴爆发期间禁止饮用（不消耗药剂、不消耗回合）
		if (hero.buff(BerserkEruption.class) != null) {
			GLog.w("你的血脉正在狂暴爆发，现在饮用狂暴药剂会直接死亡！");
			return;
		}
		super.drink( hero );
	}

	@Override
	public void apply( Hero hero ) {
		identify();
		ZealotTalentFuncs.drinkBerserkPotion( hero );
	}

	@Override
	public int value() {
		return isKnown() ? 40 * quantity : super.value();
	}
}