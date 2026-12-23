/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵装甲主动技【混沌爆发】：
 * - 选中一个格子：对其释放元素之石「所有扔出效果」（5 基础元素 + 已解锁的电/暗）；
 * - 若选定格子是自身：对自身释放元素之石「所有立即使用效果」；
 * - 消耗充能 50（受通用天赋「英雄气概」减免）；需持有元素之石（装备或背包均可）；
 * - 不消耗元素之石充能、不触发「自适应魔法石」；若石头处于「元素增幅待发」，5 基础元素按增幅档位结算并消耗待发。
 * T4 天赋：魔法屏障（元素反应得可叠加护盾）/ 魔抗削弱（敌人负面状态越多受魔法伤害越高）/ 魔液强化（饮药水增益时长增加）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.AbyssElfArmorFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class ChaosBurst extends ArmorAbility {

	{
		baseChargeUse = 50f;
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

		//需要持有元素之石（装备或背包均可）；否则不消耗充能
		ElementalStone stone = hero.belongings != null ? hero.belongings.getItem( ElementalStone.class ) : null;
		if (stone == null){
			GLog.w( Messages.get( this, "no_stone" ) );
			return;
		}

		if (!Dungeon.level.insideMap( target )){
			GLog.w( Messages.get( this, "bad_cell" ) );
			return;
		}

		if (target == hero.pos){
			//自身格：释放所有「立即使用」效果（木→金→火→水→土→电→暗）
			armor.charge -= chargeUse( hero );
			Item.updateQuickslot();

			applyAllRelease( hero, stone );
			ElfSuccubusFx.chaos(hero, target);
			AbyssElfArmorFx.chaos(hero, target);

			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			hero.sprite.operate( hero.pos );
			GLog.p( Messages.get( this, "self" ) );

		} else {
			if (!Dungeon.level.heroFOV[target]){
				GLog.w( Messages.get( this, "bad_cell" ) );
				return;
			}

			armor.charge -= chargeUse( hero );
			Item.updateQuickslot();

			hero.sprite.zap( target );
			ElfSuccubusFx.chaos(hero, target);
			AbyssElfArmorFx.chaos(hero, target);

			//按固定顺序结算全部「扔出」效果：金→火→水→木→土（→电→暗）
			//Q3：若石头处于「元素增幅·首次扔出」待发，5 基础元素按增幅档位结算并消耗待发（电/暗除外）
			boolean ampUsed = false;
			for (ElementalStone.Element e : burstElements( hero )){
				if (ElementalStoneFuncs.applyThrowEffect( hero, stone, e, target, stone.ampReady )){
					ampUsed = true;
				}
			}
			if (ampUsed){
				stone.ampReady = false;
				Item.updateQuickslot();
			}

			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			hero.sprite.operate( hero.pos );
			GLog.p( Messages.get( this, "burst" ) );
		}

		hero.spendAndNext( Actor.TICK );
	}

	/** 爆发元素顺序：金→火→水→木→土（「更多元素」+1 追加电，+2 追加暗）。 */
	private static ElementalStone.Element[] burstElements( Hero hero ) {

		int more = hero.pointsInTalent( Talent.EF_MORE_ELEMENTS );

		if (more >= 2){
			return new ElementalStone.Element[]{
					ElementalStone.Element.METAL, ElementalStone.Element.FIRE, ElementalStone.Element.WATER,
					ElementalStone.Element.WOOD, ElementalStone.Element.EARTH,
					ElementalStone.Element.ELECTRIC, ElementalStone.Element.DARK};
		} else if (more >= 1){
			return new ElementalStone.Element[]{
					ElementalStone.Element.METAL, ElementalStone.Element.FIRE, ElementalStone.Element.WATER,
					ElementalStone.Element.WOOD, ElementalStone.Element.EARTH,
					ElementalStone.Element.ELECTRIC};
		}
		return new ElementalStone.Element[]{
				ElementalStone.Element.METAL, ElementalStone.Element.FIRE, ElementalStone.Element.WATER,
				ElementalStone.Element.WOOD, ElementalStone.Element.EARTH};
	}

	/** 自身格：立即使用效果顺序 木→金→火→水→土（→电→暗）。 */
	private static void applyAllRelease( Hero hero, ElementalStone stone ) {

		int more = hero.pointsInTalent( Talent.EF_MORE_ELEMENTS );

		ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.WOOD );
		ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.METAL );
		ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.FIRE );
		ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.WATER );
		ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.EARTH );
		if (more >= 1) ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.ELECTRIC );
		if (more >= 2) ElementalStoneFuncs.applyReleaseEffect( hero, stone, ElementalStone.Element.DARK );
	}

	@Override
	public int icon() {
		return HeroIcon.ELF_CHAOS_BURST;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EF_BURST_SHIELD, Talent.EF_BURST_PIERCE, Talent.EF_BURST_POTION, Talent.HEROIC_ENERGY};
	}
}