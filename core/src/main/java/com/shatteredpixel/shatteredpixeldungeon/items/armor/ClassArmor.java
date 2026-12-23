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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * 英雄甲（职业护甲）。
 *
 * 重构说明：主动技、充能、外观、图标与回充逻辑已上移到基类 {@link Armor}，由"英雄甲标记"统一处理。
 * 本类现在只负责：
 *  - 置位 {@code heroic = true}（旧档里的英雄甲照常生效）；
 *  - 保存/读取 tier（英雄甲不替换护甲本体，需单独记阶）；
 *  - 保留「转移」动作（2026-10-19 起**实现已上移到基类** `Armor#transferAbility`，本类只做转发）。
 */
abstract public class ClassArmor extends Armor {


	{
		levelKnown = true;
		cursedKnown = true;
		defaultAction = AC_ABILITY;
		//英雄甲标记：主动技/充能/图标/外观均按英雄甲处理
		heroic = true;

		bones = false;
	}

	public ClassArmor() {
		super( 5 );
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return user.armorAbility.targetedPos(user, dst);
	}

	private static final String ARMOR_TIER	= "armortier";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMOR_TIER, tier );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		tier = bundle.getInt( ARMOR_TIER );
		//英雄甲本体恒为英雄甲：旧存档没有 heroic 键，Armor.restoreFromBundle 会读成 false，
		//导致主动技动作(AC_ABILITY)不注册、快捷栏点击无效——此处读档后强制还原。
		heroic = true;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		//「转移」已上移到基类 Armor.actions()，按"英雄甲标记"统一注册（本类恒为英雄甲 → 天然带上，不重复添加）
		return super.actions( hero );
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals(AC_TRANSFER)){
			//「转移」实现已上移到基类 Armor#transferAbility（2026-10-19：王冠赋能的普通护甲也需要该动作，两处共用一份实现）
			transferAbility( hero );
		}
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	//================ 词条挑战：56 击杀回充 ================

	/** 每次触发回复的充能量（面板只写概率，未给回复量 —— 由实现定：1/10 管充能）。 */
	public static final float KILL_CHARGE_RESTORE = 10f;

	/**
	 * 56 击杀回充：英雄击杀时按 X% 概率回复护甲主动技充能（仅近战武器与法杖、仅第 15 层刷出）。
	 * 与金海盗弯刀同口径挂在 Mob.die 的「英雄阵营击杀」块里。
	 * - 近战击杀：cause == hero，实际武器取 belongings.attackingWeapon()；
	 * - 法杖击杀：cause 就是法杖本体（法师之杖/黑暗权杖传的是内嵌魔杖，AffixStats 会反查回法杖）。
	 */
	public static void onHeroKillChargeRestore( Hero hero, Char victim, Object cause ){
		if (hero == null || victim == null || !hero.isAlive()) return;

		Armor armor = hero.belongings.armor;
		if (armor == null || !armor.isHeroic()) return;

		Item src;
		if (cause == hero){
			src = hero.belongings.attackingWeapon();
		} else if (cause instanceof Item){
			src = (Item) cause;
		} else {
			return;
		}

		float chance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.chargeOnKillChance(src);
		if (chance <= 0f || com.watabou.utils.Random.Float() >= chance) return;

		if (armor.charge >= 100f) return;
		armor.charge = Math.min(100f, armor.charge + KILL_CHARGE_RESTORE);
		Item.updateQuickslot();
		GLog.p( Messages.get(ClassArmor.class, "affix_charge_on_kill") );
	}
}
