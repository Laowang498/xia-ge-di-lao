/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士装甲主动技【药水狂欢】：
 * 立刻获得 1 瓶随机药水，并获得药水狂欢效果持续 20 回合。
 * 专属天赋：爆破（爆炸符石+药水）/ 秘境精华（喝/扔药水回血）/ 灾厄药水（剧毒/麻痹药剂）。
 * 充能消耗 30。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.effects.LittleSkullFx;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PotionFeastBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class PotionFeast extends ArmorAbility {

	{
		baseChargeUse = 30f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		int boomPts = hero.pointsInTalent(Talent.NC_FEAST_BOOM);

		//基础 1 瓶随机药水；爆破 +2/+4 各 +1 瓶
		int potions = 1;
		boolean droppedPotion = false;
		if (boomPts >= 2) { potions++; }   //+2、+3 均为 +1
		if (boomPts >= 4) { potions++; }   //+4 共 +2
		for (int i = 0; i < potions; i++){
			Item pot = Generator.random(Generator.Category.POTION);
			if (!pot.collect()){
				droppedPotion = true;
				Dungeon.level.drop(pot, hero.pos).sprite.drop();
			}
		}

		//爆破：爆炸符石数量（+1=1，+3=2）
		int stones = (boomPts >= 1 ? 1 : 0) + (boomPts >= 3 ? 1 : 0);
		for (int i = 0; i < stones; i++){
			Item stone = new StoneOfBlast();
			if (!stone.collect()){
				Dungeon.level.drop(stone, hero.pos).sprite.drop();
			}
		}

		//灾厄药水：小灾厄=麻痹气体，灾厄=剧毒气体
		//+1=1小灾厄 +2=1灾厄 +3=1灾厄+1小灾厄 +4=2灾厄
		int calamityPts = hero.pointsInTalent(Talent.NC_FEAST_CALAMITY);
		int toxic   = (calamityPts >= 2 ? 1 : 0) + (calamityPts >= 4 ? 1 : 0);
		int paralytic = (calamityPts >= 1 ? 1 : 0) + (calamityPts >= 3 ? 1 : 0);
		for (int i = 0; i < toxic; i++) droppedPotion |= spawnPotion(hero, new PotionOfToxicGas());
		for (int i = 0; i < paralytic; i++) droppedPotion |= spawnPotion(hero, new PotionOfParalyticGas());

		Buff.affect(hero, PotionFeastBuff.class).setLeft(PotionFeastBuff.DURATION);

		hero.sprite.operate(hero.pos);
		LittleSkullFx.potion(hero, droppedPotion);
		GLog.p( Messages.get(this, "active") );

		Invisibility.dispel();
		hero.spendAndNext(Actor.TICK);
	}

	private boolean spawnPotion(Hero hero, Potion potion){
		potion.identify();
		if (!potion.collect()){
			Dungeon.level.drop(potion, hero.pos).sprite.drop();
			return true;
		}
		return false;
	}

	@Override
	public int icon() {
		return HeroIcon.ENDURE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.NC_FEAST_BOOM, Talent.NC_FEAST_HEAL, Talent.NC_FEAST_CALAMITY, Talent.HEROIC_ENERGY};
	}
}