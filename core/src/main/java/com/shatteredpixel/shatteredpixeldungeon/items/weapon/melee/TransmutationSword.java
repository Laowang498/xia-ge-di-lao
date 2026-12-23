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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 嬗变之剑：4阶近战武器（标签设定）。
 * 基础伤害 2~4、力量需求 11。拾取 1 回合后首次变身，此后每 50 回合变身为
 * 全近战(1~5阶)随机一柄（BOSS 层不改变）。变身后面板图标与名字随之改变
 * （前缀"嬗变*"），数值/外观代理到当前形态，附魔忠实保留在剑身上。
 * 商店售价 50~200。
 */
@SuppressWarnings({"unchecked"})
public class TransmutationSword extends MeleeWeapon {

	//当前形态的近战武器（仅用于读取外观与数值，附魔保留在嬗变之剑本体）
	public MeleeWeapon form = null;
	public boolean madeFirstChange = false;
	public int price = 0;

	private static final String FORM = "form";
	private static final String MADE_FIRST_CHANGE = "made_first_change";
	private static final String PRICE = "price";

	{
		image = ItemSpriteSheet.TRANSMUTE_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 4;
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

	@Override
	public int min(int lvl) {
		if (form != null) return form.min(lvl);
		return 2;
	}

	@Override
	public int max(int lvl) {
		if (form != null) return form.max(lvl);
		return 4;
	}

	@Override
	public int STRReq(int lvl) {
		if (form != null) return form.STRReq(lvl);
		//初始固定（不随等级变化所需，仅嬗变后随形态走）
		return 11;
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero){
			TransmuteTimer t = Buff.affect(ch, TransmuteTimer.class);
			t.turnsLeft = madeFirstChange ? 50 : 1;
		}
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (Dungeon.hero != null){
			TransmuteTimer t = Dungeon.hero.buff(TransmuteTimer.class);
			if (t != null) t.detach();
		}
	}

	//嬗变为随机另一把全近战武器（1~5阶）
	protected void transmute(){
		Class<? extends MeleeWeapon> cls = randomWeaponClass();
		MeleeWeapon f = (MeleeWeapon) Reflection.newInstance(cls);
		form = f;
		image = form.image;
		madeFirstChange = true;
		Item.updateQuickslot();
		GLog.p(Messages.get(this, "transmuted", form.name()));
	}

	@SuppressWarnings({"unchecked"})
	protected Class<? extends MeleeWeapon> randomWeaponClass(){
		ArrayList<Class<?>> all = new ArrayList<>();
		for (Generator.Category c : Generator.wepTiers){
			for (Class<?> cl : c.classes){
				//各职业初始专属武器（破旧短剑/匕首/镶钉手套/细剑/木棒等）不进嬗变池：
				//2026-11-06 修复「小恶魔宝库地面/宝箱出现其他英雄的初始武器」——嬗变之剑本身是宝库 4 阶武器战利品，
				//原变形池含全部 1~5 阶近战武器，会把别的职业的开局武器变出来
				if (MeleeWeapon.class.isAssignableFrom(cl)
						&& cl != getClass()
						&& cl != MagesStaff.class
						&& !com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isClassStartingWeapon(cl)){
					all.add(cl);
				}
			}
		}
		if (all.isEmpty()) return Longsword.class;
		return (Class<? extends MeleeWeapon>) Random.element(all);
	}

	@Override
	public String name() {
		if (form != null){
			return Messages.get(this, "transmuted_name", form.name());
		}
		return super.name();
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "transmute_desc");
		return info;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.0f );
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FORM, form);
		bundle.put(MADE_FIRST_CHANGE, madeFirstChange);
		bundle.put(PRICE, price);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		form = (MeleeWeapon) bundle.get(FORM);
		madeFirstChange = bundle.getBoolean(MADE_FIRST_CHANGE);
		price = bundle.getInt(PRICE);
		//恢复当前形态的显示图标
		if (form != null) image = form.image;
	}

	//嬗变计时：每回合递减，首次 1 回合，其后每 50 回合嬗变一次（BOSS 层不变）
	public static class TransmuteTimer extends Buff {

		public int turnsLeft = 1;

		@Override
		public boolean act() {
			spend(TICK);
			turnsLeft--;
			if (turnsLeft <= 0){
				if (!Dungeon.bossLevel()
						&& Dungeon.hero != null
						&& Dungeon.hero.isAlive()){
					//不从存档恢复 sword 引用（Bundle.get 每次返回新实例，isEquipped 身份比较必然失败，
					//会导致读档后嬗变永久停止）。改为每回合从装备栏动态查找当前装备的嬗变之剑。
					TransmutationSword s = (Dungeon.hero.belongings.weapon instanceof TransmutationSword)
							? (TransmutationSword) Dungeon.hero.belongings.weapon : null;
					if (s != null){
						s.transmute();
					}
				}
				turnsLeft = 50;
			}
			return true;
		}

		private static final String TURNS_LEFT = "turns_left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS_LEFT, turnsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = bundle.getInt(TURNS_LEFT);
		}
	}
}