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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

@SuppressWarnings({"unchecked"})
/**
 * 天狗的魔术剑：1 阶近战武器。
 * 基础伤害 1~8、力量需求 10（固定）；每级 +1 最低 / +1 最高伤害、+2 耐久上限。
 * <p>
 * [未开封的大剑]：耐久 25（每级 +2）。装备该剑近战命中敌人（未闪避即计，被格挡也计）耐久 -1；
 * 耐久耗尽时剑损坏、从手中/背包中消失，并"取出"两把随机剑类武器：
 *   - 两把剑均分魔术剑等级（余数随机分配）；
 *   - 获得时即鉴定、且不带诅咒；
 *   - 魔术剑等级 ≥5：其中一把必为 3 阶剑；等级 ≥10：其中一把必为 4 阶剑并带随机正向附魔。
 */
public class TenguMagicSword extends MeleeWeapon {

	{
		image = ItemSpriteSheet.TENGU_MAGIC_SWORD;
		tier = 1;
	}

	/** 基础耐久上限（=可命中次数）：25 */
	public static final int BASE_DURABILITY = 25;
	/** 每级 +2 耐久上限 */
	public static final int DURABILITY_PER_LEVEL = 2;
	/** 升到 5 级：损坏必得 1 把 3 阶剑 */
	public static final int TIER3_LEVEL = 5;
	/** 升到 10 级：损坏必得 1 把 4 阶带附魔剑 */
	public static final int TIER4_LEVEL = 10;

	/** 已消耗耐久（命中次数） */
	protected int hits = 0;

	//===== 数值 =====

	@Override
	public int min( int lvl ) {
		return 1 + lvl;
	}

	@Override
	public int max( int lvl ) {
		return 8 + lvl;
	}

	//力量需求固定 10，不随等级变化
	@Override
	public int STRReq( int lvl ) {
		return 10;
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	/** 当前等级下的耐久上限（可命中次数）：25 + 2×等级 */
	public int durabilityMax( int lvl ){
		return BASE_DURABILITY + DURABILITY_PER_LEVEL * Math.max( 0, lvl );
	}

	/** 剩余耐久 */
	public int durabilityLeft(){
		return Math.max( 0, durabilityMax( level() ) - hits );
	}

	//===== 信息页：当前耐久 =====

	@Override
	public String statsInfo(){
		return Messages.get( this, "durability_desc", durabilityLeft(), durabilityMax( level() ) );
	}

	//===== 命中计数与损坏 =====

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );

		//命中计数：仅英雄装备该剑近战命中敌人时 +1（proc 只在命中判定通过时触发；被格挡也计）
		if (attacker == Dungeon.hero && defender != null
				&& defender.alignment == Char.Alignment.ENEMY){
			countHit();
		}
		return damage;
	}

	protected void countHit(){
		hits++;
		Item.updateQuickslot();
		if (hits >= durabilityMax( level() )){
			breakSword();
		}
	}

	/**
	 * 耐久耗尽：剑损坏消失，从中取出两把随机剑类武器（均分等级、即鉴定、无诅咒）。
	 * 一把按等级规则产出（≥10→4阶附魔 / 5~9→3阶 / <5→随机），另一把从全剑池随机。
	 */
	protected void breakSword(){
		Hero hero = Dungeon.hero;
		if (hero == null){
			return;
		}

		//1) 离手：装备槽/第二武器槽移除 + 从背包移除
		if (hero.belongings.weapon == this){
			hero.belongings.weapon = null;
		}
		if (hero.belongings.secondWep == this){
			hero.belongings.secondWep = null;
		}
		detach( hero.belongings.backpack );
		Item.updateQuickslot();

		//2) 均分等级（余数随机分配）
		int lvl = level();
		int a = lvl / 2;
		if (lvl % 2 == 1 && Random.Int( 2 ) == 0){
			a++;
		}
		int b = lvl - a;

		//3) 生成两把剑
		MeleeWeapon w1 = newSword( Random.element( SWORD_POOL ), a, false );
		MeleeWeapon w2;
		if (lvl >= TIER4_LEVEL){
			w2 = newSword( Random.element( SWORD_POOL_T4 ), b, true );
		} else if (lvl >= TIER3_LEVEL){
			w2 = newSword( Random.element( SWORD_POOL_T3 ), b, false );
		} else {
			w2 = newSword( Random.element( SWORD_POOL ), b, false );
		}

		//4) 入包（背包满则落在英雄脚下）
		GLog.w( Messages.get( this, "broken" ) );
		MeleeWeapon[] swords = new MeleeWeapon[]{w1, w2};
		StringBuilder names = new StringBuilder();
		for (MeleeWeapon w : swords){
			if (w == null){
				continue;
			}
			if (!w.collect()){
				if (Dungeon.level != null){
					Dungeon.level.drop( w, hero.pos ).sprite.drop();
				}
			}
			if (names.length() > 0){
				names.append( Messages.get( this, "and" ) );
			}
			names.append( w.name() );
		}
		GLog.p( Messages.get( this, "obtained", names.toString() ) );
	}

	//===== 剑类池 =====

	/** 剑类池（全 18 把；不含匕首类、不含魔术剑自身） */
	private static final Class<? extends MeleeWeapon>[] SWORD_POOL = new Class[]{
			WornShortsword.class, Shortsword.class, Sword.class, Longsword.class, Greatsword.class,
			Scimitar.class, Katana.class, RunicBlade.class, AssassinsBlade.class, Rapier.class,
			SwordOfChange.class, TransmutationSword.class, GiantBroadsword.class, DeathBlade.class,
			BrokenSwordHilt.class, HeroHolySword.class, GodKingSword.class, PirateScimitar.class
	};

	/** 3 阶剑（5 级起损坏必得其一）：剑、弯刀 */
	private static final Class<? extends MeleeWeapon>[] SWORD_POOL_T3 = new Class[]{
			Sword.class, Scimitar.class
	};

	/** 4 阶剑（10 级起损坏必得其一，带随机正向附魔）：长剑、武士刀、符文刃、刺客之刃、变化之剑、嬗变之剑、英雄圣剑 */
	private static final Class<? extends MeleeWeapon>[] SWORD_POOL_T4 = new Class[]{
			Longsword.class, Katana.class, RunicBlade.class, AssassinsBlade.class,
			SwordOfChange.class, TransmutationSword.class, HeroHolySword.class
	};

	/**
	 * 生成一把产出剑：触发懒初始化（变化之剑等会在此随机属性/附魔）→ 覆盖为指定等级
	 * → 鉴定 + 去诅咒 → 视需要附加随机正向附魔。
	 */
	private static MeleeWeapon newSword( Class<? extends MeleeWeapon> cls, int lvl, boolean forceEnchant ){
		MeleeWeapon w = Reflection.newInstance( cls );
		if (w == null){
			return null;
		}
		//触发懒初始化，随后统一覆盖等级与诅咒状态
		w.min( 0 );
		w.max( 0 );

		w.level( lvl );
		w.levelKnown = true;
		w.cursedKnown = true;
		w.cursed = false;
		//去除可能存在的诅咒附魔
		if (w.enchantment != null && w.enchantment.curse()){
			w.enchant( null );
		}
		//4 阶必得：附带随机正向附魔
		if (forceEnchant && w.enchantment == null){
			w.enchant( Enchantment.randomFor( w ) );
		}
		return w;
	}

	//===== 存档 =====

	private static final String HITS = "magic_sword_hits";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HITS, hits );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hits = bundle.getInt( HITS );
	}
}