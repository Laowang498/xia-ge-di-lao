/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵魂碎片：因诅咒而死的单位有几率掉落，相当于小份食物（恢复少量饱食度）。
 * 亦可被黑暗权杖"灌注"以发射黑暗激光。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulDisturbance;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class SoulShard extends Food {

	{
		image = ItemSpriteSheet.SHARD;
		energy = Hunger.HUNGRY/3f; //小份食物
	}

	@Override
	public int value() {
		return 10;
	}

	@Override
	protected void satisfy( Hero hero ) {
		//灵魂扰乱期间食用灵魂碎片不再恢复饱食度（也不刷新buff时长）
		if (hero.buff( SoulDisturbance.class ) != null){
			GLog.w( Messages.get(SoulShard.class, "disturbed") );
			return;
		}

		//先恢复饱食度（首个碎片正常恢复），再为亡灵术士添加灵魂扰乱buff
		super.satisfy( hero );

		if (hero.heroClass == HeroClass.NECROMANCER){
			Buff.affect(hero, SoulDisturbance.class).setLeft(200f);
		}
	}

	@Override
	public String info() {
		return Messages.get(this, "desc");
	}
}