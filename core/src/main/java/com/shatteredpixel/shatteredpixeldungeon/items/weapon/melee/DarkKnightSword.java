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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AttackDownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 黑暗之剑：变怪物挑战·黑暗骑士兽人形态的专属武器（同一物品三阶，用【升级套件】进阶）。
 *
 * 形态数值（tier / 基础伤害 / 力量需求 / 等级成长）：
 *   1 一阶 黑暗之剑     tier2  2~17  STR10  不随等级成长
 *   2 二阶 黑暗之剑     tier3  4~27  STR10  不随等级成长；命中额外造成 5% 已损生命值物理伤害（BOSS 2%）
 *   3 三阶 查理轻取者   tier4  7~32  STR10  不随等级成长；额外伤害 10%（BOSS 3%）+【查理的低语】
 *
 * 黑暗之魂：累积攻击力加成（soulBonus），进阶时保留，直接叠加在 min/max 之上。
 * 仅黑暗骑士兽人持有，不进入任何掉落池与嬗变池。
 */
public class DarkKnightSword extends MeleeWeapon {

	public static final int MAX_FORM = 3;

	//形态 1~3
	public int form = 1;

	//黑暗之魂：持久化的累积攻击力加成（进阶不清零）
	public int soulBonus = 0;

	{
		image = ItemSpriteSheet.DARK_SWORD_FORM1;
		hitSound = Assets.Sounds.HIT_SLASH;

		tier = 2;
	}

	//--------------------------------------------------------------
	// 形态同步
	//--------------------------------------------------------------

	/** 按当前形态同步 tier 与图标（读档/进阶后调用）。 */
	public void syncForm(){
		if (form < 1) form = 1;
		if (form > MAX_FORM) form = MAX_FORM;
		switch (form){
			case 1: default:
				tier = 2; image = ItemSpriteSheet.DARK_SWORD_FORM1; break;
			case 2:
				tier = 3; image = ItemSpriteSheet.DARK_SWORD_FORM2; break;
			case 3:
				tier = 4; image = ItemSpriteSheet.DARK_SWORD_CHARLIE; break;
		}
	}

	//--------------------------------------------------------------
	// 伤害 / 力量
	//--------------------------------------------------------------

	/** 基础最小伤害（lvl 不参与），叠加黑暗之魂加成。 */
	@Override
	public int min(int lvl) {
		int base;
		switch (form){
			case 2: base = 4; break;
			case 3: base = 7; break;
			case 1: default: base = 2;
		}
		return base + soulBonus;
	}

	/** 基础最大伤害（lvl 不参与），叠加黑暗之魂加成。 */
	@Override
	public int max(int lvl) {
		int base;
		switch (form){
			case 2: base = 27; break;
			case 3: base = 32; break;
			case 1: default: base = 17;
		}
		return base + soulBonus;
	}

	/** 三个形态力量需求恒为 10。 */
	@Override
	public int STRReq(int lvl) {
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

	//--------------------------------------------------------------
	// 黑暗之魂加成（供主动技能/外部调用）
	//--------------------------------------------------------------

	public void addSoulBonus(int amount){
		soulBonus = Math.max(0, soulBonus + amount);
	}

	public int soulBonus(){
		return soulBonus;
	}

	//--------------------------------------------------------------
	// 名称 / 描述
	//--------------------------------------------------------------

	@Override
	public String name() {
		return Messages.get(this, "name_" + form);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc_" + form);
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "bonus_line", soulBonus);
		return info;
	}

	//--------------------------------------------------------------
	// 命中效果（额外伤害 + 护盾 + 查理的低语）
	//--------------------------------------------------------------

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (defender == null || !defender.isAlive() || damage <= 0){
			return damage;
		}

		//本次伤害结算前的缺失血量（本次攻击前的状态，作为一切比例计算的基准）
		int htBefore = defender.HT;
		int hpBefore = defender.HP;
		int missing = Math.max(0, htBefore - hpBefore);

		//形态2/3：额外物理伤害 = 已损生命值 × 比例（普通 5%/10%，BOSS 2%/3%）
		if (form >= 2){
			float pct;
			if (isBoss(defender)){
				pct = form >= MAX_FORM ? 0.03f : 0.02f;
			} else {
				pct = form >= MAX_FORM ? 0.10f : 0.05f;
			}
			int extra = Math.max(1, Math.round(pct * missing));

			int extraBefore = defender.HP;
			defender.damageFromPhysicalAttack(extra, this);
			int actual = Math.max(0, extraBefore - defender.HP);

			//自身获得等于实际造成值的护盾，持续 3 回合
			if (actual > 0 && attacker != null && attacker.isAlive()){
				ArmorShieldBuff shield = Buff.affect(attacker, ArmorShieldBuff.class);
				shield.setBlock(actual, false, 3f);
			}
		}

		//形态3【查理的低语】：本次攻击把目标血量打到低于 50% 时触发
		if (form >= MAX_FORM && defender.isAlive()
				&& hpBefore >= htBefore * 0.5f
				&& defender.HP - damage < htBefore * 0.5f){

			//吸取 10% 最大生命值（下限 1）
			int drain = Math.max(1, htBefore / 10);
			defender.damage(drain, this);

			//自身获得等于吸取值的临时最大生命值（HT 与 HP 同增），持续到战斗结束
			if (attacker != null && attacker.isAlive()){
				Buff.affect(attacker, CharlieBoost.class).addBoost(drain);
			}

			//同时施加虚弱、易伤、失明、攻击力减少 20%，持续 4 回合
			if (defender.isAlive()){
				Buff.affect(defender, Weakness.class, 4f);
				Buff.affect(defender, Vulnerable.class, 4f);
				Buff.affect(defender, Blindness.class, 4f);
				Buff.affect(defender, AttackDownBuff.class, 4f);
			}
		}

		return damage;
	}

	/** 目标是否为 BOSS（用项目图鉴 BOSS 区清单判定，口径同 DarkOrcSquire）。 */
	private static boolean isBoss(Char c){
		return c != null && Bestiary.BOSSES.entities().contains(c.getClass());
	}

	//--------------------------------------------------------------
	// 数值 / 序列化
	//--------------------------------------------------------------

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	private static final String FORM       = "form";
	private static final String SOUL_BONUS = "soul_bonus";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FORM, form);
		bundle.put(SOUL_BONUS, soulBonus);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		form = bundle.contains(FORM) ? bundle.getInt(FORM) : 1;
		soulBonus = bundle.contains(SOUL_BONUS) ? Math.max(0, bundle.getInt(SOUL_BONUS)) : 0;
		syncForm();
	}

	//--------------------------------------------------------------
	// 查理的低语：吸取所得临时最大生命（战斗结束回落）
	//--------------------------------------------------------------

	public static class CharlieBoost extends Buff {

		{
			type = buffType.POSITIVE;
		}

		public int boost = 0;

		//脱战累计回合（照 DarkOrcSquire 的脱战回落写法）
		private float outOfCombatTurns = 0f;

		/** 增加临时最大生命（HT 与 HP 同增）。 */
		public void addBoost(int amount){
			if (amount <= 0 || target == null){
				return;
			}
			boost += amount;
			target.HT += amount;
			target.HP += amount;
		}

		@Override
		public boolean act() {
			if (inCombat(target)){
				outOfCombatTurns = 0f;
			} else {
				outOfCombatTurns += TICK;
			}
			//脱战 1 回合后回落
			if (outOfCombatTurns >= 1f){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public void detach() {
			if (boost > 0 && target != null){
				target.HT = Math.max(1, target.HT - boost);
				if (target.HP > target.HT){
					target.HP = target.HT;
				}
				boost = 0;
			}
			super.detach();
		}

		private static boolean inCombat(Char ch){
			if (ch == null){
				return false;
			}
			if (ch instanceof Hero){
				return StoneDirectionFuncs.inCombat((Hero) ch);
			}
			if (ch instanceof Mob){
				return !SummonRingFuncs.isOutOfCombat(ch);
			}
			//其它单位无法判定，按战斗中处理，避免误回落
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public String toString() {
			return "黑暗之魂";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "黑暗之魂：查理的低语吸取所得，暂时提升最大生命值（持续至战斗结束）。";
		}

		private static final String BOOST = "boost";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BOOST, boost);
			bundle.put("out_of_combat_turns", outOfCombatTurns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			boost = bundle.getInt(BOOST);
			outOfCombatTurns = bundle.getFloat("out_of_combat_turns");
		}
	}
}
