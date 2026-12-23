/*
 * 宝可梦模式·宠物继承英雄天赋的集中结算点。
 *
 * 设计原则：
 *  - 只在该模式下生效，不影响原版英雄；
 *  - 旧档缺字段一律按 0 处理，不改变已有存档行为；
 *  - 所有宠物专属状态尽量落在 PetData / TamedMob 上，随存档持久化。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.watabou.utils.Random;

public final class PetTalentSupport {

	private PetTalentSupport(){
		//工具类：禁止实例化
	}

	/**
	 * 进食类天赋：
	 *  - 丰盛一餐：宠物血量低于 50% 时治疗 3/6；
	 *  - 钢铁之胃：宠物也获得 WarriorFoodImmunity（时长与英雄一致）。
	 */
	public static void onFoodEaten( Hero hero ){
		if (!PokemonMode.active || hero == null) return;
		TamedMob pet = PokemonMode.activePet();
		if (pet == null || !pet.isAlive()) return;

		if (hero.hasTalent( Talent.HEARTY_MEAL ) && pet.HT > 0 && pet.HP < pet.HT * 0.5f){
			int amount = 3 * hero.pointsInTalent( Talent.HEARTY_MEAL );
			int before = pet.HP;
			pet.HP = Math.min( pet.HT, pet.HP + amount );
			int healed = pet.HP - before;
			if (healed > 0){
				pet.showPetTag( "+" + healed );
				pet.syncSkillCooldowns();
			}
		}

		if (hero.hasTalent( Talent.IRON_STOMACH ) && hero.cooldown() > 0){
			Buff.affect( pet, Talent.WarriorFoodImmunity.class, hero.cooldown() );
		}
	}

	/**
	 * 每回合：钢铁意志。
	 * 宠物血量低于 50% 时获得 10%/15% 最大生命的护盾（持续 3 回合），
	 * 触发后进入 10 回合冷却；纹章本体仍只作用于英雄，这里是宠物版本。
	 */
	public static void tickPet( TamedMob pet ){
		if (!PokemonMode.active || Dungeon.hero == null || pet == null || !pet.isAlive()) return;

		if (pet.ironWillCd > 0){
			pet.ironWillCd--;
		}
		if (pet.ironWillCd > 0) return;
		if (!Dungeon.hero.hasTalent( Talent.IRON_WILL )) return;
		if (pet.HT <= 0 || pet.HP >= pet.HT * 0.5f) return;

		int pts = Dungeon.hero.pointsInTalent( Talent.IRON_WILL );
		int amount = Math.max( 1, Math.round( pet.HT * (pts >= 2 ? 0.15f : 0.10f) ) );
		PetIronWillShield shield = Buff.affect( pet, PetIronWillShield.class );
		shield.setShield( amount );
		pet.ironWillCd = 10;
		pet.showPetTag( "意志护盾!" );
		pet.syncSkillCooldowns();
	}

	/** 钢铁意志·宠物版护盾：固定持续 3 回合后消失。 */
	public static class PetIronWillShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {

		private int turns = 3;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			if (shielding() <= 0 || --turns <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( shielding() );
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			turns = bundle.contains( TURNS ) ? bundle.getInt( TURNS ) : 3;
		}
	}

	/** 手起刀落：宠物击杀敌人时 34%/67% 概率本次行动不消耗回合。 */
	public static void onPetKill( TamedMob pet ){
		if (!PokemonMode.active || Dungeon.hero == null || pet == null) return;
		if (!Dungeon.hero.hasTalent( Talent.LETHAL_MOMENTUM )) return;
		float chance = 0.34f + 0.33f * Dungeon.hero.pointsInTalent( Talent.LETHAL_MOMENTUM );
		if (Random.Float() < chance){
			pet.freeAct = true;
		}
	}

	/**
	 * 给当前出战宠物加护盾。
	 * 用于：液蕴意志（药剂增幅）、备用屏障（法杖最后一发）、储能护盾（法杖自充能）。
	 */
	public static void givePetShield( int amount ){
		if (!PokemonMode.active || amount <= 0) return;
		TamedMob pet = PokemonMode.activePet();
		if (pet == null || !pet.isAlive()) return;
		Barrier barrier = Buff.affect( pet, Barrier.class );
		barrier.incShield( amount );
		pet.showPetTag( "+" + amount + "盾" );
		pet.syncSkillCooldowns();
	}

	/**
	 * 宠物技能造成直接伤害时：
	 *  - 波涌余威：消耗英雄的 LingeringMagicTracker，附加 点数~2 伤害；
	 *  - 奥术感知：给命中的敌人挂上英雄的 CharAwareness（+5/+10 回合）。
	 */
	public static int onPetSkillDamage( Char source, Char target, int amount ){
		if (!PokemonMode.active || !(source instanceof TamedMob)) return amount;
		if (target == null || amount <= 0) return amount;
		Hero hero = Dungeon.hero;
		if (hero == null) return amount;

		if (hero.hasTalent( Talent.LINGERING_MAGIC )
				&& hero.buff( Talent.LingeringMagicTracker.class ) != null){
			amount += Random.IntRange( hero.pointsInTalent( Talent.LINGERING_MAGIC ), 2 );
			hero.buff( Talent.LingeringMagicTracker.class ).detach();
		}

		if (hero.hasTalent( Talent.ARCANE_VISION )
				&& target.alignment == Char.Alignment.ENEMY){
			int dur = 5 + 5 * hero.pointsInTalent( Talent.ARCANE_VISION );
			Buff.append( hero, TalismanOfForesight.CharAwareness.class, dur ).charID = target.id();
		}
		return amount;
	}
}
