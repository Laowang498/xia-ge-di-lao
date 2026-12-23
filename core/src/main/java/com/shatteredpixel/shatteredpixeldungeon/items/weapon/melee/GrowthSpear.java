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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 成长之矛：成长型 1 阶近战武器。
 * 基础伤害 2~9、力量需求 10。武器【等级】即成长等级：玩家每升 1 级，身上所有
 * 成长之矛（背包/快捷栏/装备/副手）等级各 +1（无法通过升级卷轴提升）；
 * 幽灵/商店发放的初始 +0~3 级直接叠加在等级上。等级无上限，每 3 级提升 1 阶
 * （至多 5 阶，仅影响显示与通用机制）。
 *
 * 成长伤害：前 10 级每级 +0~1（下限+0/上限+1），之后每级 +1~1（下限+1/上限+1）。
 *
 * 等级解锁能力（描述中未解锁条目显示为灰色，已解锁数值显示为黄色）：
 *   [2级]  攻击距离+1
 *   [5级]  +2 穿甲
 *   [7级]  对无防御的敌人 +45% 伤害
 *   [10级] 攻击有 50% 概率造成 3 次伤害，每次只有 34% 的伤害（仅第一段触发攻击特效）
 */
public class GrowthSpear extends MeleeWeapon {

	{
		image = ItemSpriteSheet.GROWTH_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 1;
	}

	private static final String GROW_LEVEL = "grow_level";

	/** 有效成长等级 = 武器真实等级（初始发放等级 + 随玩家升级的成长）。 */
	public int effLvl(){
		return level();
	}

	/** 当前阶数：每 3 级 +1 阶，至多 5 阶。 */
	public int currentTier(){
		return Math.min(5, 1 + effLvl()/3);
	}

	//同步 tier 字段，使 info()/通用机制按当前阶显示与运作
	private void syncTier(){
		tier = currentTier();
	}

	/** 成长攻击：前 10 级每级 +0~1（min+0/max+1），之后每级 +1~1（min+1/max+1）。 */
	@Override
	public int min(int lvl) {
		int g = effLvl();
		//前 10 级下限不成长，第 11 级起每级 +1
		return 2 + Math.max(0, g - 10);
	}

	@Override
	public int max(int lvl) {
		int g = effLvl();
		//上限每级恒 +1
		return 9 + g;
	}

	//力量需求固定 10，不随等级变化
	@Override
	public int STRReq(int lvl) {
		return 10;
	}

	//攻击距离：2 级起 +1
	@Override
	public int reachFactor(Char owner) {
		int reach = super.reachFactor(owner);
		if (effLvl() >= 2){
			reach += 1;
		}
		return reach;
	}

	//成长之矛无法通过升级卷轴升级
	@Override
	public boolean isUpgradable() {
		return false;
	}

	//武术技：与刺剑相同的「疾步突刺」——朝目标地点疾步（不消耗回合、不可穿墙），落地后攻击范围内优先级最高的敌人。
	//伤害受成长等级加成，让武术家也能使用成长之矛。
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int minDmg = augment.damageFactor(6 + effLvl());
		int maxDmg = augment.damageFactor(12 + 2*effLvl());
		Rapier.strideAbility(hero, target, minDmg, maxDmg, this);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(6 + effLvl()), augment.damageFactor(12 + 2*effLvl()));
		} else {
			return Messages.get(this, "typical_ability_desc", 6, 12);
		}
	}

	public String upgradeAbilityStat(int level){
		return augment.damageFactor(6 + level) + "-" + augment.damageFactor(12 + 2*level);
	}

	@Override
	public String info() {
		syncTier();
		String info = super.info();

		info += "\n\n" + Messages.get(this, "growth_desc");

		//四条等级解锁能力（未解锁灰色 ~~、已解锁数值 **黄色**）
		info += "\n" + growthLine(2,  Messages.get(this, "abil_2"));
		info += "\n" + growthLine(5,  Messages.get(this, "abil_5"));
		info += "\n" + growthLine(7,  Messages.get(this, "abil_7"));
		info += "\n" + growthLine(10, Messages.get(this, "abil_10"));

		return info;
	}

	/** 生成一条成长能力描述：未解锁整条灰色，已解锁普通文字+数值黄色高亮。 */
	private String growthLine(int reqLvl, String ability){
		String prefix = Messages.get(this, "growth_lvl", reqLvl);
		if (effLvl() >= reqLvl){
			return prefix + ability.replaceAll("(\\d+)", "**$1**");
		} else {
			//~~ 切换灰色（引擎扩展标记）
			return "~~" + prefix + ability + "~~";
		}
	}

	//成长描述中用到的成长等级，依附于武器真实等级（level() 由 Item 基类序列化）
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	/**
	 * 玩家升级时调用：令玩家身上【所有】成长之矛（含背包/快捷栏/装备/副手）等级各 +1。
	 * 通过 Belongings 迭代器覆盖全部物品，用 set 去重避免同一实例被重复计数。
	 * 等级即成长：直接改武器真实等级，标题"+N"与描述数值随之同步更新
	 * （同时置 levelKnown，保证成长等级可见）。
	 */
	public static void onHeroLevelUp(Hero hero){
		if (hero == null || hero.belongings == null) return;
		boolean updated = false;
		java.util.HashSet<GrowthSpear> seen = new java.util.HashSet<>();
		java.util.Iterator<com.shatteredpixel.shatteredpixeldungeon.items.Item> it = hero.belongings.iterator();
		while (it.hasNext()){
			com.shatteredpixel.shatteredpixeldungeon.items.Item i = it.next();
			if (i instanceof GrowthSpear && seen.add((GrowthSpear) i)){
				GrowthSpear gs = (GrowthSpear) i;
				gs.level( gs.level() + 1 );
				//成长等级对玩家可见（不影响诅咒/附魔的未鉴定状态）
				gs.levelKnown = true;
				updated = true;
			}
		}
		if (updated){
			Item.updateQuickslot();
		}
	}

	/** 当前英雄近战是否使用成长之矛。 */
	public static GrowthSpear equippedGrowthSpear(Hero hero){
		if (hero.belongings.attackingWeapon() instanceof GrowthSpear){
			return (GrowthSpear) hero.belongings.attackingWeapon();
		}
		return null;
	}

	/**
	 * 嬗变等级继承（2026-10-17 调整）：成长之矛被嬗变（变化天赋/嬗变卷轴）后，
	 * 产出的武器只继承其 **30%** 的等级（向下取整 floor；原为 50%，本轮下调）；
	 * 其余武器全额继承。
	 * 统一入口供 LegendTalentFuncs.copyWeaponState 与 ScrollOfTransmutation.changeWeapon 调用，
	 * 防止任一路径绕过该规则完整克隆成长等级。
	 */
	public static int transmuteInheritedLevel(Weapon w){
		int level = w.trueLevel();
		if (w instanceof GrowthSpear){
			//只保留原本的 30%（向下取整，绝不高于投入）
			return Math.floorDiv( level * 3, 10 );
		}
		return level;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		//成长等级即武器等级，由 Item 基类序列化，无需额外字段
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档迁移：原 growLevel 为独立字段，合并进武器真实等级（之后成长直接改等级）
		if (bundle.contains(GROW_LEVEL)) {
			int oldGrow = bundle.getInt(GROW_LEVEL);
			if (oldGrow > 0) {
				level(level() + oldGrow);
				levelKnown = true; //旧档已成长的矛直接显示成长后等级
			}
		}
		syncTier();
	}
}