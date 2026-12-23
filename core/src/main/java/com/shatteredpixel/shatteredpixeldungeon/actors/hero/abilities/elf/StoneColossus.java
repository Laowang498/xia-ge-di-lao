/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵装甲主动技【石巨像】：
 * - 标记一个地块，1 回合后石巨像从空中坠入：对标记格造成 30~50 物理伤害并击退 1 格，
 *   对 3×3 范围敌人造成 5~20 点物理伤害；
 * - 随后石巨像加入战斗并跟随你持续 100 回合（跨层跟随）；
 * - 同一时间只能存在一个石巨像（已存在时提示且不消耗充能）；
 * - 消耗充能 100（受通用天赋「英雄能量」减免）。
 * T4 天赋：猛击 / 保护我！ / 冲锋！（另含通用减耗天赋）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class StoneColossus extends ArmorAbility {

	{
		baseChargeUse = 100f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos( Char user, int dst ) {
		return dst;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {

		if (target == null) return;

		//同一时间只能存在一个石巨像：已存在则提示且不消耗充能
		if (ElfColossusFuncs.colossusExists()){
			GLog.w( Messages.get( this, "already" ) );
			return;
		}

		if (!Dungeon.level.insideMap( target ) || !Dungeon.level.heroFOV[target] || Dungeon.level.solid[target]){
			GLog.w( Messages.get( this, "bad_cell" ) );
			return;
		}

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		hero.sprite.zap( target );

		//排定 1 回合后的坠落
		ElfColossusFuncs.scheduleLanding( hero, target );

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		hero.sprite.operate( hero.pos );
		GLog.p( Messages.get( this, "cast" ) );

		hero.spendAndNext( Actor.TICK );
	}

	@Override
	public int icon() {
		return HeroIcon.ELF_STONE_COLOSSUS;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{
				Talent.EF_COLOSSUS_SMASH, Talent.EF_COLOSSUS_PROTECT, Talent.EF_COLOSSUS_CHARGE, Talent.HEROIC_ENERGY };
	}
}
