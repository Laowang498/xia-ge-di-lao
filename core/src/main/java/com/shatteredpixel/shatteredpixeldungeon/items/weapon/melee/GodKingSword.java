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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 神王之剑 / 炽天使之剑：五形态成长型近战武器（用【升级套件】逐级进阶）。
 *
 * 形态数值（tier / 基础伤害 / 力量 / 每级成长）：
 *   1 一阶 神王之剑   tier2  2~10  STR12  +1/+2
 *   2 二阶 神王之剑   tier3  4~18  STR13  +1/+3
 *   3 三阶 神王之剑   tier4  6~23  STR14  +1/+4  命中35%灼烧5回合
 *   4 四阶 神王之剑   tier4  6~23  STR15  +1/+4  命中35%灼烧5回合 +【主动：火刃】
 *   5 五阶 炽天使之剑 tier5  7~36  STR16  +2/+4  命中100%灼烧5回合 + 攻击范围+2(火刃) + 攻击叠攻速
 *
 * 力量需求：max(10, 形态基础值 - (lvl>=1?1:0) - lvl/3)
 * 进阶保留等级/附魔/刻印/打磨/诅咒（由 UpgradeKit 就地改 form）
 * 仅一阶进入掉落池；二~五阶不参与掉落与嬗变。
 */
public class GodKingSword extends MeleeWeapon {

	public static final String AC_FIRE_BLADE = "FIRE_BLADE";

	public static final int MAX_FORM = 5;

	//形态 1~5
	public int form = 1;

	//形态4【火刃】充能：2层，100回合/层（受充能BUFF加成）
	public static final int MAX_CHARGES = 2;
	public static final float CHARGE_TURNS_PER_CHARGE = 100f;
	public static final int BLADE_RANGE = 5;

	public int charges = MAX_CHARGES;
	public float partialCharge = 0f;

	//形态5【烈焰疾风】：每次攻击 +1 层（至多10层），不攻击时每2回合衰减1层
	public static final int MAX_RUSH = 10;

	{
		image = ItemSpriteSheet.GODKING_SWORD_1;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;

		usesTargeting = true;
	}

	//本武器不提供决斗家武技：避免出现点了没反应的无效武技按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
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
				tier = 2; image = ItemSpriteSheet.GODKING_SWORD_1; break;
			case 2:
				tier = 3; image = ItemSpriteSheet.GODKING_SWORD_2; break;
			case 3:
				tier = 4; image = ItemSpriteSheet.GODKING_SWORD_3; break;
			case 4:
				tier = 4; image = ItemSpriteSheet.GODKING_SWORD_4; break;
			case 5:
				tier = 5; image = ItemSpriteSheet.GODKING_SWORD_5; break;
		}
	}

	/** 形态基础值（+0 时的力量需求）。 */
	private int baseSTR(){
		switch (form){
			case 2: return 13;
			case 3: return 14;
			case 4: return 15;
			case 5: return 16;
			case 1: default: return 12;
		}
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 4 + lvl;
			case 3: case 4: return 6 + lvl;
			case 5: return 7 + 2 * lvl;
			case 1: default: return 2 + lvl;
		}
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 18 + 3 * lvl;
			case 3: case 4: return 23 + 4 * lvl;
			case 5: return 36 + 4 * lvl;
			case 1: default: return 10 + 2 * lvl;
		}
	}

	//力量需求：首次升级 -1，每 3 级 -1（至少 10）
	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		return Math.max(10, baseSTR() - (lvl >= 1 ? 1 : 0) - lvl / 3);
	}

	//形态5：攻击范围 +2（1格内为近战，1格外发射火刃弹道）
	@Override
	public int reachFactor(Char owner) {
		int reach = super.reachFactor(owner);
		if (form >= MAX_FORM){
			reach += 2;
		}
		return reach;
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

	/**
	 * 形态4【火刃】基础火焰伤害：8~15，每级 +2max / 每2级 +1min。
	 */
	public int fireMin(int lvl){
		lvl = Math.max(0, lvl);
		return augment.damageFactor(8 + lvl / 2);
	}

	public int fireMax(int lvl){
		lvl = Math.max(0, lvl);
		return augment.damageFactor(15 + 2 * lvl);
	}

	/** 形态5火刃额外火焰加成：每级 +2max / 每2级 +1min（叠加在攻击力之上）。 */
	public int fireBonusMin(){
		return fireBonusMin(level());
	}

	public int fireBonusMin(int lvl){
		return augment.damageFactor(Math.max(0, lvl) / 2);
	}

	public int fireBonusMax(){
		return fireBonusMax(level());
	}

	public int fireBonusMax(int lvl){
		return augment.damageFactor(2 * Math.max(0, lvl));
	}

	/** 形态5攻速：每层 = 5% + min(等级,5)*1%（每层的等级加成上限 +5%）。 */
	public float rushPerStack(){
		return 0.05f + Math.min(5, Math.max(0, level())) * 0.01f;
	}

	@Override
	protected float speedMultiplier(Char owner) {
		float multi = super.speedMultiplier(owner);
		if (form >= MAX_FORM){
			BladeRush rush = owner.buff(BladeRush.class);
			if (rush != null){
				multi += rush.stacks * rushPerStack();
			}
		}
		return multi;
	}

	//--------------------------------------------------------------
	// 命中效果（灼烧）
	//--------------------------------------------------------------

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (defender != null && defender.isAlive()){
			boolean burn;
			if (form >= MAX_FORM){
				burn = true;                       //五阶：命中必定灼烧
			} else if (form >= 3){
				burn = Random.Float() < 0.35f;      //三/四阶：35% 概率
			} else {
				burn = false;
			}
			if (burn){
				Buff.affect(defender, Burning.class).reignite(defender, 5f);
			}
		}

		return damage;
	}

	//--------------------------------------------------------------
	// 形态5：攻击叠加攻速层数
	//--------------------------------------------------------------

	/** 每次攻击 +1 层（至多10层）；由 Hero.attack() 在普攻链路调用。 */
	public void addRushStack(Hero hero){
		if (form < MAX_FORM) return;
		Buff.affect(hero, BladeRush.class).addStack();
	}

	/** 形态5远程火刃弹道（纯视觉，伤害仍走标准攻击链路）。 */
	public void spawnBladeVFX(int cell){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
		MissileSprite m = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
		m.reset(hero.pos, cell, new FireBladeVFX(), null);
		m.trail = true;      //粒子拖尾
		m.blazeTrail = true; //火焰粒子
	}

	//--------------------------------------------------------------
	// 形态4：主动【火刃】技能
	//--------------------------------------------------------------

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (form == 4){
			actions.add(AC_FIRE_BLADE);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		if (form == 4){
			return AC_FIRE_BLADE;
		}
		return super.defaultAction();
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_FIRE_BLADE)){
			return Messages.get(this, "ac_fire_blade");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_FIRE_BLADE)){
			if (!isEquipped(hero)){
				GLog.w(Messages.get(this, "need_equip"));
				return;
			}
			if (form != 4){
				return;
			}
			if (charges <= 0){
				GLog.w(Messages.get(this, "no_charge"));
				updateQuickslot();
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(bladeSelector);
		}
	}

	protected CellSelector.Listener bladeSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof GodKingSword){
				((GodKingSword) curItem).castFireBlade(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(GodKingSword.class, "prompt_blade");
		}
	};

	/**
	 * 形态4【火刃】：向 5 格内一个目标发射火刃，命中造成 8~15（每级成长）点火焰伤害。
	 * 消耗 1 层充能、1 回合。
	 */
	public void castFireBlade(final Hero hero, final int target) {
		if (!isEquipped(hero)){
			GLog.w(Messages.get(this, "need_equip"));
			return;
		}
		if (form != 4){
			return;
		}
		if (charges <= 0){
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}
		if (Dungeon.level.distance(hero.pos, target) > BLADE_RANGE
				|| Dungeon.level.solid[target]){
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		final Char enemy = Actor.findChar(target);
		if (enemy == null || enemy == hero || !enemy.isAlive() || enemy.alignment == hero.alignment){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		//消耗 1 层充能
		charges--;
		updateQuickslot();

		//弹道视觉
		spawnBladeVFX(target);

		//命中判定（与标准攻击同一算法）
		float acuStat = hero.attackSkill(enemy);
		float defStat = enemy.defenseSkill(hero);
		boolean hit = Random.Float() < acuStat / (acuStat + defStat);

		if (hit){
			int dmg = Random.NormalIntRange(fireMin(level()), fireMax(level()));
			//攻击特效（附魔/刻印）由武器 proc 结算
			dmg = proc(hero, enemy, dmg);
			enemy.damageFromPhysicalAttack(dmg, this);
			GLog.p(Messages.get(this, "blade_hit", dmg));
			//视为远程攻击：触发远程命中天赋
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRangedHit(hero, enemy);
		} else {
			GLog.w(Messages.get(this, "blade_miss"));
		}

		hero.spendAndNext(1f);
	}

	//--------------------------------------------------------------
	// 充能显示 / 充能恢复
	//--------------------------------------------------------------

	@Override
	public String status() {
		if (isEquipped(Dungeon.hero) && form == 4){
			return charges + "/" + MAX_CHARGES;
		}
		return super.status();
	}

	//装备时挂上充能追踪器（仅形态4需要）
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero && form == 4){
			Buff.affect(ch, BladeCharge.class);
		}
	}

	//--------------------------------------------------------------
	// 数值 / 序列化
	//--------------------------------------------------------------

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.8f );
	}

	@Override
	public String info() {
		String info = super.info();

		if (form >= 3){
			info += "\n\n" + Messages.get(this, "burn_desc");
		}
		if (form == 4){
			info += "\n\n" + Messages.get(this, "blade_desc_4", fireMin(level()), fireMax(level()));
			info += "\n\n" + Messages.get(this, "charge_desc", charges, MAX_CHARGES);
		}
		if (form >= MAX_FORM){
			info += "\n\n" + Messages.get(this, "blade_desc_5", fireBonusMin(), fireBonusMax());
			info += "\n\n" + Messages.get(this, "rush_desc");
		}

		return info;
	}

	/** 当前英雄近战是否使用神王之剑。 */
	public static GodKingSword equippedGodKingSword(Hero hero) {
		if (hero.belongings.attackingWeapon() instanceof GodKingSword){
			return (GodKingSword) hero.belongings.attackingWeapon();
		}
		return null;
	}

	/**
	 * 成就「神王降临」解锁后：用装备中的神王之剑击杀 BOSS 自动提升一阶
	 * （上限 5 阶，不消耗升级套件、不消耗回合）。由 Badges.validateBossSlain() 调用。
	 */
	public static void onBossKilled() {
		if (!com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isGodkingDescentUnlocked()) {
			return;
		}
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon aw = hero.belongings.attackingWeapon();
		if (!(aw instanceof GodKingSword)) {
			return;
		}
		GodKingSword sword = (GodKingSword) aw;
		if (sword.form >= MAX_FORM) {
			return;
		}
		sword.form++;
		sword.syncForm();
		sword.charges = MAX_CHARGES;
		sword.partialCharge = 0f;
		//形态4需要火刃充能追踪器
		if (sword.form == 4 && sword.isEquipped(hero)) {
			Buff.affect(hero, BladeCharge.class);
		}
		Item.updateQuickslot();
		GLog.p( Messages.get(GodKingSword.class, "boss_upgrade") );
		//若本次自动升阶正好到第 5 阶，同样计入「神王降临」
		if (sword.form >= MAX_FORM) {
			//炽天使之剑与单手镰刀互斥（2026-11-03）
			OneHandSickle.dropIfHolySwordGained( hero );
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateGodkingDescent();
		}
	}

	private static final String FORM           = "form";
	private static final String CHARGES        = "charges";
	private static final String PARTIAL_CHARGE = "partial_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FORM, form);
		bundle.put(CHARGES, charges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		form = bundle.getInt(FORM);
		charges = Math.max(0, Math.min(MAX_CHARGES, bundle.getInt(CHARGES)));
		partialCharge = Math.max(0f, bundle.getFloat(PARTIAL_CHARGE));
		syncForm();
		//旧档缺省字段兜底
		if (!bundle.contains(CHARGES)) charges = MAX_CHARGES;
	}

	//--------------------------------------------------------------
	// 火刃弹道用的隐藏物品（仅作为 MissileSprite 的视觉载体，不可获得）
	//--------------------------------------------------------------

	public static class FireBladeVFX extends Item {
		{
			image = ItemSpriteSheet.FIRE_BLADE;
		}

		@Override
		public String name() {
			return Messages.get(GodKingSword.class, "blade_name");
		}

		@Override
		public boolean isUpgradable() {
			return false;
		}

		@Override
		public boolean isIdentified() {
			return true;
		}
	}

	//--------------------------------------------------------------
	// 形态4：火刃充能（挂在英雄身上，100回合/层，受充能BUFF加成）
	//--------------------------------------------------------------

	public static class BladeCharge extends Buff {

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			GodKingSword wep = null;
			if (target instanceof Hero){
				wep = equippedGodKingSword((Hero) target);
			}
			//未装备或已非形态4：自动移除
			if (wep == null || wep.form != 4){
				detach();
				return true;
			}
			if (wep.charges < MAX_CHARGES){
				float rate = 1f / CHARGE_TURNS_PER_CHARGE;
				if (target.buff(Recharging.class) != null || target.buff(ArtifactRecharge.class) != null){
					rate *= 2f;
				}
				wep.partialCharge += rate;
				while (wep.partialCharge >= 1f && wep.charges < MAX_CHARGES){
					wep.charges++;
					wep.partialCharge--;
				}
				if (wep.charges >= MAX_CHARGES){
					wep.charges = MAX_CHARGES;
					wep.partialCharge = 0f;
				}
				Item.updateQuickslot();
			} else {
				wep.partialCharge = 0f;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.RECHARGING;
		}
	}

	//--------------------------------------------------------------
	// 形态5：烈焰疾风（攻速层数，每2回合衰减1层）
	//--------------------------------------------------------------

	public static class BladeRush extends Buff {

		{
			type = buffType.POSITIVE;
		}

		public int stacks = 0;

		private float decayCounter = 0f;

		public void addStack(){
			stacks = Math.min(MAX_RUSH, stacks + 1);
			decayCounter = 0f;
			Item.updateQuickslot();
		}

		@Override
		public boolean act() {
			//每 2 回合衰减 1 层
			decayCounter += 1f;
			if (decayCounter >= 2f){
				decayCounter -= 2f;
				stacks--;
				if (stacks <= 0){
					detach();
					return true;
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public void detach() {
			stacks = 0;
			super.detach();
		}

		@Override
		public void fx(boolean on) {
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(stacks);
		}

		private static final String STACKS = "stacks";
		private static final String DECAY  = "decay";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STACKS, stacks);
			bundle.put(DECAY, decayCounter);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			stacks = bundle.getInt(STACKS);
			decayCounter = bundle.getFloat(DECAY);
		}
	}
}
