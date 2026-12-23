/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵的英雄遗骸物品：破损的元素之石。
 * - 上一局英雄为元素精灵时，由遗骸（REMAINS）保底产出，代替原本回落的默认遗骸物品（纹章残蜡）；
 * - 内部元素在 木/金/火/水/土 五种基础元素中随机（生成时确定，拾取后描述可见；不含电/暗）；
 * - 与元素之石相比：无「元素切换」；「释放法术」「扔出」效果一致，但使用/扔出后残石碎裂消失；
 * - 效果数值按 0 级元素之石结算（随英雄等级成长的部分照常随当前英雄）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Locale;

public class BrokenElementalStone extends RemainsItem {

	public static final String AC_RELEASE    = "RELEASE";
	public static final String AC_ELEM_THROW = "ELEM_THROW";

	{
		image = ItemSpriteSheet.BROKEN_ELEMENTAL_STONE;

		//与元素之石一致：默认动作=扔出（可放入快捷栏，点击进入选格施法）
		defaultAction = AC_ELEM_THROW;
	}

	/** 内部元素：生成时在 木/金/火/水/土 中随机。 */
	public ElementalStone.Element element = randomElement();

	/** 仅用于数值结算与描述展示的 0 级元素之石代理（惰性创建，不入存档）。 */
	private ElementalStone proxy;

	public static ElementalStone.Element randomElement() {
		switch (Random.Int( 5 )) {
			case 0:  return ElementalStone.Element.METAL;
			case 1:  return ElementalStone.Element.FIRE;
			case 2:  return ElementalStone.Element.WATER;
			case 3:  return ElementalStone.Element.EARTH;
			default: return ElementalStone.Element.WOOD;
		}
	}

	/** 0 级元素之石代理：保证与元素之石本体同款的结算与显示口径。 */
	private ElementalStone proxy() {
		if (proxy == null) {
			proxy = new ElementalStone();
		}
		proxy.element = element;
		return proxy;
	}

	private boolean usable( Hero hero ) {
		return hero != null && hero.belongings != null && hero.belongings.contains( this );
	}

	/** 遗骸物品的「使用」效果 = 元素之石的「释放法术」（立即使用）。 */
	@Override
	protected void doEffect( Hero hero ) {
		ElementalStoneFuncs.applyReleaseEffect( hero, proxy(), element );
	}

	// ------------------------------------------------------------------
	// 动作
	// ------------------------------------------------------------------

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//与元素之石动作一致（去掉「元素切换」）；「使用」按钮由「释放法术」替代
		actions.remove( AC_USE );
		actions.add( AC_RELEASE );
		actions.add( AC_ELEM_THROW );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_RELEASE )) {

			if (!usable( hero )) return;
			if (hero.buff( MagicImmune.class ) != null) return;

			//立即使用（同元素之石「释放法术」），随后残石碎裂消失
			doEffect( hero );

			Catalog.countUse( getClass() );
			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			hero.sprite.operate( hero.pos );
			hero.spendAndNext( Actor.TICK );
			detach( hero.belongings.backpack );

		} else if (action.equals( AC_ELEM_THROW )) {

			//usesTargeting 只在真正进入选格时置 true，失败分支必须复位（BUG 091 预防）
			if (!usable( hero )) {
				usesTargeting = false;
				return;
			}
			if (hero.buff( MagicImmune.class ) != null) {
				usesTargeting = false;
				return;
			}
			usesTargeting = true;
			GameScene.selectCell( throwTargeter );
		}
	}

	// ------------------------------------------------------------------
	// 扔出（选格施法；落地结算后残石消失）
	// ------------------------------------------------------------------

	private final CellSelector.Listener throwTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;

			Hero hero = Dungeon.hero;
			if (hero == null) return;
			if (!usable( hero )) return;
			if (hero.buff( MagicImmune.class ) != null) return;

			if (cell == hero.pos || !Dungeon.level.heroFOV[cell]) {
				GLog.w( Messages.get( ElementalStone.class, "bad_cell" ) );
				return;
			}

			useThrow( hero, cell );
		}

		@Override
		public String prompt() {
			return Messages.get( ElementalStone.class, "throw_prompt" );
		}
	};

	private void useThrow( Hero hero, int cell ) {

		//扔出的是弹道复制体；残石本体在弹道落地结算后消失
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		hero.sprite.zap( cell );
		hero.busy();

		((MissileSprite) hero.sprite.parent.recycle( MissileSprite.class )).reset(
				hero.sprite, cell, this, new Callback() {
					@Override
					public void call() {
						ElementalStoneFuncs.applyThrowEffect( hero, proxy(), element, cell, false );

						Catalog.countUse( getClass() );
						Sample.INSTANCE.play( Assets.Sounds.EVOKE );
						hero.sprite.operate( hero.pos );
						hero.spendAndNext( Actor.TICK );
						detach( hero.belongings.backpack );
					}
				} );
	}

	// ------------------------------------------------------------------
	// 显示（当前元素 + 与元素之石同款的技能说明；数值按 0 级石头）
	// ------------------------------------------------------------------

	public String elementName() {
		return Messages.get( ElementalStone.class, "element_" + element.name().toLowerCase( Locale.ENGLISH ) );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get( ElementalStone.class, "current_element", elementName() );
		info += "\n\n" + elementSkillInfo();
		return info;
	}

	private String elementSkillInfo() {
		ElementalStone s = proxy();
		switch (element) {
			case WOOD:
				return Messages.get( ElementalStone.class, "wood_release", s.woodArmor() )
						+ "\n\n" + Messages.get( ElementalStone.class, "wood_throw", s.woodThrowArmor() );
			case METAL:
				return Messages.get( ElementalStone.class, "metal_release", s.metalBonus() )
						+ "\n\n" + Messages.get( ElementalStone.class, "metal_throw", s.metalGold() );
			case FIRE:
				return Messages.get( ElementalStone.class, "fire_release", s.fireBurnTurns(), s.fireBonusMin(), s.fireBonusMax() )
						+ "\n\n" + Messages.get( ElementalStone.class, "fire_throw", s.fireThrowMin(), s.fireThrowMax() );
			case WATER:
				return Messages.get( ElementalStone.class, "water_passive", s.waterHeal() )
						+ "\n\n" + Messages.get( ElementalStone.class, "water_release" )
						+ "\n\n" + Messages.get( ElementalStone.class, "water_throw" );
			case EARTH:
				return Messages.get( ElementalStone.class, "earth_release", s.earthBarkskinArmor() )
						+ "\n\n" + Messages.get( ElementalStone.class, "earth_throw", ElementalStone.EARTH_THROW_CHARGE_PENALTY );
			default:
				return "";
		}
	}

	// ------------------------------------------------------------------
	// 存档
	// ------------------------------------------------------------------

	private static final String ELEMENT = "element";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ELEMENT, element );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		element = bundle.getEnum( ELEMENT, ElementalStone.Element.class );
	}
}