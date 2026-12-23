/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dorya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·女猎手（精灵猎手/艺术家共用）装甲主动技：箭雨。
 * 替换「灵魂飞刃」：标记正方形区域，持续 10 回合，每回合对区域内敌人造成
 * 6 + 攻击力×0.5×法术增幅 的物理伤害（可暴击，每箭独立命中判定，基于命中率）。
 * 范围：基础 3×3；方向1 按「扩大箭雨」点数提升（+1/+2=5×5，+3/+4=7×7）；方向2 固定 3×3。
 * 充能消耗：60。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArrowRainArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class ArrowRain extends ArmorAbility {

	{
		baseChargeUse = 60f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		if (target == null){
			return;
		}

		int radius = 1;
		if (HuntressStoneFuncs.isElfHunter( hero )){
			int pts = hero.pointsInTalent( Talent.FAN_OF_BLADES );
			radius = pts >= 3 ? 3 : ( pts >= 1 ? 2 : 1 );
		}

		ArrowRainArea area = Buff.affect( hero, ArrowRainArea.class );
		area.setup( target, radius );
		LegendArmorSound.play(hero, "h1_draw");

		//种子灌注（强化石·精灵猎手）：释放箭雨消耗强化灵能弓上的灌注，
		//增益种子对区域内友军（含玩家本人）各施加一次效果；敌人伤害照常由箭雨承担
		if (hero.belongings != null && hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow bow =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow) hero.belongings.attackingWeapon();
			Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed> seed = bow.infusedSeed;
			if (seed != null){
				bow.infusedSeed = null;
				Item.updateQuickslot();
				com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs.onArrowRain( hero, area, seed );
			}
		}

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		if (!(hero.sprite instanceof HeroSprite) || !((HeroSprite) hero.sprite).playHdArrowRain()) {
			hero.sprite.zap( target );
		}
		hero.busy();
		hero.spendAndNext( 1f );
		GLog.p( Messages.get( this, "active" ) );
	}

	@Override
	public int icon() {
		return HeroIcon.SPECTRAL_BLADES;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.FAN_OF_BLADES, Talent.PROJECTING_BLADES, Talent.SPIRIT_BLADES, Talent.HEROIC_ENERGY};
	}
}
