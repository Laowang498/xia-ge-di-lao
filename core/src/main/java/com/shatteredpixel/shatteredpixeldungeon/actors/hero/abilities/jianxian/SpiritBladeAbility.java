/*
 * 虾哥地牢 —— 剑仙护甲主动技【虾哥之英灵】（耗 70 充能，限盘古重剑专精）。
 *
 * 金光环绕 15 回合：期间悬浮飞剑会对飞行路径上的敌人造成伤害。
 * 子词条效果见 SpiritBlade（处斩回血 / 无尽之刃暴击 / 传奇飞剑穿透）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.JianXianLegendFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class SpiritBladeAbility extends ArmorAbility {

	{
		baseChargeUse = 70f;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		//2026-10-25：取消「必须选某专精才能使用」的限制（装甲主动技对两个专精都开放）
		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		SpiritBlade buff = hero.buff( SpiritBlade.class );
		if (buff == null) buff = Buff.affect( hero, SpiritBlade.class );
		buff.refresh();
		LegendArmorSound.play(hero, "j4");
		Invisibility.dispel( hero );

		if (hero.sprite != null && !JianXianLegendFx.spirit( hero )) {
			new Flare( 6, 32 ).color( 0xFFE24A, true ).show( hero.sprite, 1f );
		}
		GLog.p( Messages.get( this, "active" ) );

		hero.spendAndNext( 1f );
	}

	@Override
	public int icon() {
		return HeroIcon.JX_SPIRIT_BLADE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{ Talent.JX_SP_EXECUTE, Talent.JX_SP_ENDLESS,
				Talent.JX_SP_LEGEND, Talent.HEROIC_ENERGY };
	}
}
