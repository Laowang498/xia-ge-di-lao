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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PanlongDecreeAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemActiveSkill;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class MeleeWeapon extends Weapon implements GemSlots.HasGemSlots {

	public static String AC_ABILITY = "ABILITY";
	//传说天赋「盘龙决」独立按钮（2026-11-11）：不再与决斗家武技共用 AC_ABILITY，
	//使有自带武技的纯近战武器（如暗杀之刃）也能同时获得盘龙决
	public static final String AC_PANLONG = "PANLONG";
	public static final String AC_GEM_SKILL = "GEM_SKILL";

	private static final String GEM_SLOTS = "gem_slots";
	public final GemSlots gemSlots = new GemSlots();

	@Override
	public GemSlots gemSlots() {
		return gemSlots;
	}

	protected int gemSkillCooldown(Hero hero, float base) {
		int turns = Math.max(1, Math.round(base) - com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.sapphireCdReduction(this));
		return Math.max(1, turns - com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.refundWeaponSkillCooldown(hero, turns));
	}

	@Override
	public Item random() {
		super.random();
		gemSlots.initRandom();
		return this;
	}

	//*************************** 装备回收与融合（2026-12-06） ***************************

	private static final String RECYCLING_ROLL = "recycling_roll";
	/** 尚未判定。 */
	public static final int RECYCLING_ROLL_NONE = -1;
	/** 本次尝试判定为失败。 */
	public static final int RECYCLING_ROLL_FAIL = 0;
	/** 本次尝试判定为成功。 */
	public static final int RECYCLING_ROLL_SUCCESS = 1;

	/**
	 * 回收融合「升级武器」的待结算判定（{@link #RECYCLING_ROLL_NONE} / FAIL / SUCCESS）。
	 * <p>口径来自 docs/ALIGNMENT_装备回收与融合_20261206.md：同一件武器本次尚未结算的尝试保留同一判定，
	 * 取消或读档后重试仍是同一结果；结算一次后由 {@link #clearRecyclingRoll()} 清空，下次尝试才重新抽取。
	 * <p>界面层落地时负责首次抽取并写入（{@link #setRecyclingRoll(int)}），本类只负责保存与清空。
	 */
	private int recyclingRoll = RECYCLING_ROLL_NONE;

	// 残剑注灵归属于武器实例，独立于保养、等级和鉴定；不修改共享武器模板。
	private static final String SPIRIT_MAX = "remains_spirit_max";
	private int spiritMax;

	public void infuseSwordSpirit() {
		spiritMax += 2;
	}

	@Override
	public int max() {
		return super.max() + spiritMax;
	}

	public int recyclingRoll(){
		return recyclingRoll;
	}

	public void setRecyclingRoll( int roll ){
		recyclingRoll = roll;
	}

	/** 结算一次后清空待判定，下次尝试重新抽取。 */
	public void clearRecyclingRoll(){
		recyclingRoll = RECYCLING_ROLL_NONE;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if (spiritMax > 0) bundle.put(SPIRIT_MAX, spiritMax);
		if (recyclingRoll != RECYCLING_ROLL_NONE) bundle.put(RECYCLING_ROLL, recyclingRoll);
		if (gemSlots.capacity > 0 || !gemSlots.gems.isEmpty()) {
			Bundle gBundle = new Bundle();
			gemSlots.storeInBundle(gBundle);
			bundle.put(GEM_SLOTS, gBundle);
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		spiritMax = bundle.contains(SPIRIT_MAX) ? Math.max(0, bundle.getInt(SPIRIT_MAX)) : 0;
		//旧存档没有该键，保持「尚未判定」
		recyclingRoll = bundle.contains( RECYCLING_ROLL ) ? bundle.getInt( RECYCLING_ROLL ) : RECYCLING_ROLL_NONE;
		if (bundle.contains(GEM_SLOTS)) {
			gemSlots.restoreFromBundle(bundle.getBundle(GEM_SLOTS));
		} else {
			gemSlots.capacity = 0;
			gemSlots.gems.clear();
		}
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero && ((Hero) ch).heroClass == HeroClass.DUELIST){
			Buff.affect(ch, Charger.class);
		}
	}

	@Override
	public String defaultAction() {
		//强化石·战士方向：盾牌在快捷栏的默认动作（斩将先锋=掷盾 / 持盾勇士=不灭之盾），
		//使盾牌可放入快捷栏（QuickSlotButton 以 defaultAction()!=null 判定可放入）
		String shieldQuickslot = StoneDirectionFuncs.shieldQuickslotAction( Dungeon.hero, this );
		if (shieldQuickslot != null){
			return shieldQuickslot;
		}
		if (Dungeon.hero != null){
			//决斗家 + 自带武技 → 武技；盘龙决走独立动作 AC_PANLONG（两者可共存）
			if (Dungeon.hero.heroClass == HeroClass.DUELIST && hasDuelistAbility()){
				return AC_ABILITY;
			}
			if (hasPanlongAbility(Dungeon.hero)){
				return AC_PANLONG;
			}
			if (Dungeon.hero.hasTalent(Talent.SWIFT_EQUIP)){
				return AC_ABILITY;
			}
		}
		return super.defaultAction();
	}

	/** 是否提供决斗家武技：新增的一批武器不提供（隐藏技能按钮/描述/默认动作）。 */
	public boolean hasDuelistAbility(){
		return true;
	}

	/**
	 * 盘龙决口径（2026-11-11）：是否为纯近战武器。
	 * 既可近战又可投掷/发射魔弹的混合武器（沙漠之鹰系、电磁枪系、盈能火炮、DM300发射器、
	 * 法师法杖、暗影法杖、三叉戟系、灵魂之矛、君王剑）覆写为 false。
	 */
	public boolean isPureMelee(){
		return true;
	}

	/** 特殊武器口径（2026-11-19）：详情页显示“特殊武器”的非近战特殊武器（电磁枪/沙漠之鹰等）。 */
	public boolean isSpecialWeapon(){
		return nonMelee();
	}

	/** 传说天赋「盘龙决」（2026-11-09）：已选天赋 + 纯近战武器时，任意职业都可使用（独立按钮，可与自带武技共存）。 */
	public boolean hasPanlongAbility(Hero hero){
		return hero != null
				&& isPureMelee()
				&& Dungeon.hasLegendTalent(LegendTalent.PANLONG_DECREE);
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)){
			if (hero.heroClass == HeroClass.DUELIST && hasDuelistAbility()){
				actions.add(AC_ABILITY);
			}
			if (hasPanlongAbility(hero)){
				actions.add(AC_PANLONG);
			}
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)){
				actions.add(AC_GEM_SKILL);
			}
		}
		//元素精灵·元素之石：带「电击附魔」的近战武器追加「元素附电」按钮
		//（石头随身 + 更多元素≥1 + 武器电击附魔；背包/装备中的武器均满足）
		if (ElementalStoneFuncs.canAttachElectric( hero, this )){
			actions.add( ElementalStoneFuncs.AC_ELEM_ATTACH );
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_GEM_SKILL.equals(action)){
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)){
				int rem = GemActiveSkill.cooldownRemaining(hero, activeGem);
				return rem > 0 ? activeGem.activeActionName() + " (" + rem + ")" : activeGem.activeActionName();
			}
			return Gem.msg("ac_active", "激活宝石");
		}
		if (action.equals(AC_PANLONG)){
			return "盘龙决";
		}
		if (action.equals(AC_ABILITY)){
			if (hasPanlongAbility(hero) && !(hero.heroClass == HeroClass.DUELIST && hasDuelistAbility())){
				//旧存档兼容：盘龙决曾共用 AC_ABILITY 按钮位
				return "盘龙决";
			}
			return Messages.upperCase(Messages.get(this, "ability_name"));
		} else {
			return super.actionName(action, hero);
		}
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (AC_GEM_SKILL.equals(action)){
			GemActiveSkill.triggerActiveGem(hero);
			return;
		}

		//元素精灵·元素之石：武器「元素附电」（元素之石切换为电元素，消耗1回合）
		if (ElementalStoneFuncs.handleAttachElectric( hero, this, action )){
			return;
		}

		if (action.equals(AC_PANLONG)
				|| (action.equals(AC_ABILITY) && hasPanlongAbility(hero)
					&& !(hero.heroClass == HeroClass.DUELIST && hasDuelistAbility()))){
			//盘龙决（传说天赋）：独立按钮；旧存档快捷栏里指向 AC_ABILITY 的做兼容转发
			//沉默：无法使用装备主动技（完美机甲口径）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( hero )){
				GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class, "no_skill"));
				return;
			}
			executePanlong(hero);
			return;
		}

		if (action.equals(AC_ABILITY)){
			usesTargeting = false;
			//沉默：无法使用装备主动技（完美机甲口径）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( hero )){
				GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class, "no_skill"));
				return;
			}
			if (!isEquipped(hero)) {
				if (hero.hasTalent(Talent.SWIFT_EQUIP)){
					if (hero.buff(Talent.SwiftEquipCooldown.class) == null
						|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
						execute(hero, AC_EQUIP);
					} else if (hero.heroClass == HeroClass.DUELIST) {
						GLog.w(Messages.get(this, "ability_need_equip"));
					}
				} else if (hero.heroClass == HeroClass.DUELIST) {
					GLog.w(Messages.get(this, "ability_need_equip"));
				}
			} else if (hero.heroClass != HeroClass.DUELIST){
				//do nothing
			} else if (STRReq() > hero.STR()){
				GLog.w(Messages.get(this, "ability_low_str"));
			} else if ((Buff.affect(hero, Charger.class).charges + Buff.affect(hero, Charger.class).partialCharge) < abilityChargeUse(hero, null)) {
				GLog.w(Messages.get(this, "ability_no_charge"));
			} else {

				if (targetingPrompt() == null){
					duelistAbility(hero, hero.pos);
					updateQuickslot();
				} else {
					usesTargeting = useTargeting();
					GameScene.selectCell(new CellSelector.Listener() {
						@Override
						public void onSelect(Integer cell) {
							if (cell != null) {
								duelistAbility(hero, cell);
								updateQuickslot();
							}
						}

						@Override
						public String prompt() {
							return targetingPrompt();
						}
					});
				}
			}
		}
	}

	/** 盘龙决（传说天赋）：装备/力量/充能校验后进入目标选择。AC_PANLONG 与旧快捷栏 AC_ABILITY 兼容路径共用。 */
	private void executePanlong(Hero hero){
		usesTargeting = false;
		if (!isEquipped(hero)) {
			if (hero.hasTalent(Talent.SWIFT_EQUIP)){
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
					execute(hero, AC_EQUIP);
				} else if (hero.heroClass == HeroClass.DUELIST) {
					GLog.w(Messages.get(this, "ability_need_equip"));
				}
			} else if (hero.heroClass == HeroClass.DUELIST) {
				GLog.w(Messages.get(this, "ability_need_equip"));
			}
		} else if (STRReq() > hero.STR()){
			GLog.w(Messages.get(this, "ability_low_str"));
		} else if ((Buff.affect(hero, Charger.class).charges + Buff.affect(hero, Charger.class).partialCharge) < abilityChargeUse(hero, null)) {
			GLog.w(Messages.get(this, "ability_no_charge"));
		} else {
			usesTargeting = true;
			GameScene.selectCell(new CellSelector.Listener() {
				@Override
				public void onSelect(Integer cell) {
					if (cell != null) {
						PanlongDecreeAbility.activate(hero, cell, MeleeWeapon.this);
						updateQuickslot();
					}
				}

				@Override
				public String prompt() {
					return "盘龙决：选择近战范围内可见的敌人";
				}
			});
		}
	}

	//leave null for no targeting
	public String targetingPrompt(){
		return null;
	}

	public boolean useTargeting(){
		return targetingPrompt() != null;
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return dst; //weapon abilities do not use projectile logic, no autoaim
	}

	protected void duelistAbility( Hero hero, Integer target ){
		//do nothing by default
	}

	protected void beforeAbilityUsed(Hero hero, Char target){
		hero.belongings.abilityWeapon = this;
		Charger charger = Buff.affect(hero, Charger.class);

		float useAmt = abilityChargeUse(hero, target);
		if (com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.hasSapphireLv3WeaponRefund(hero) && useAmt > 0f) {
			useAmt *= 0.90f;
		}
		charger.partialCharge -= useAmt;
		while (charger.partialCharge < 0 && charger.charges > 0) {
			charger.charges--;
			charger.partialCharge++;
		}

		if (hero.heroClass == HeroClass.DUELIST
				&& hero.hasTalent(Talent.AGGRESSIVE_BARRIER)
				&& (hero.HP / (float)hero.HT) <= 0.5f){
			int shieldAmt = 1 + 2*hero.pointsInTalent(Talent.AGGRESSIVE_BARRIER);
			//飘字显示实际生效值（含治疗护盾词条增幅）
			Barrier wepBarrier = Buff.affect(hero, Barrier.class);
			wepBarrier.setShield(shieldAmt);
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(wepBarrier.shielding()), FloatingText.SHIELDING);
		}

		updateQuickslot();
	}

	/** 供传说天赋武技（盘龙决）调用：结算充能与武技相关天赋。 */
	public void beginTalentAbility(Hero hero, Char target){
		beforeAbilityUsed(hero, target);
	}

	public void endTalentAbility(Hero hero){
		afterAbilityUsed(hero);
	}

	protected void afterAbilityUsed( Hero hero ){
		hero.belongings.abilityWeapon = null;
		if (hero.hasTalent(Talent.PRECISE_ASSAULT)){
			Buff.prolong(hero, Talent.PreciseAssaultTracker.class, hero.cooldown()+4f);
		}
		if (hero.hasTalent(Talent.VARIED_CHARGE)){
			Talent.VariedChargeTracker tracker = hero.buff(Talent.VariedChargeTracker.class);
			if (tracker == null || tracker.weapon == getClass() || tracker.weapon == null){
				Buff.affect(hero, Talent.VariedChargeTracker.class).weapon = getClass();
			} else {
				tracker.detach();
				Charger charger = Buff.affect(hero, Charger.class);
				charger.gainCharge(hero.pointsInTalent(Talent.VARIED_CHARGE) / 6f);
				ScrollOfRecharging.charge(hero);
			}
		}
		if (hero.hasTalent(Talent.COMBINED_LETHALITY)) {
			Talent.CombinedLethalityAbilityTracker tracker = hero.buff(Talent.CombinedLethalityAbilityTracker.class);
			if (tracker == null || tracker.weapon == this || tracker.weapon == null){
				Buff.affect(hero, Talent.CombinedLethalityAbilityTracker.class, hero.cooldown()).weapon = this;
			} else {
				//we triggered the talent, so remove the tracker
				tracker.detach();
			}
		}
		if (hero.hasTalent(Talent.COMBINED_ENERGY)){
			Talent.CombinedEnergyAbilityTracker tracker = hero.buff(Talent.CombinedEnergyAbilityTracker.class);
			if (tracker == null || !tracker.monkAbilused){
				Buff.prolong(hero, Talent.CombinedEnergyAbilityTracker.class, 5f).wepAbilUsed = true;
			} else {
				tracker.wepAbilUsed = true;
				Buff.affect(hero, MonkEnergy.class).processCombinedEnergy(tracker);
			}
		}
		if (hero.buff(Talent.CounterAbilityTacker.class) != null){
			Charger charger = Buff.affect(hero, Charger.class);
			charger.gainCharge(hero.pointsInTalent(Talent.COUNTER_ABILITY)*0.375f);
			hero.buff(Talent.CounterAbilityTacker.class).detach();
		}

		//强化石·决斗家：武技完整结束后触发方向效果（武器大师→炫技；轻功大师→闪避打击）
		com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.onAbilityEnd(hero);
	}

	public static void onAbilityKill( Hero hero, Char killed ){
		//强化石·决斗家方向：夺命余势改为“击杀敌人→2回合速度/瞬移”，武技击杀的旧瞬移效果由方向接管
		if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.directionChosen(hero)) return;
		if (killed.alignment == Char.Alignment.ENEMY && hero.hasTalent(Talent.LETHAL_HASTE)){
			//夺命余势：瞬间移动 +1=1回合 / +2=2回合
			int turns = hero.pointsInTalent(Talent.LETHAL_HASTE) == 2 ? 2 : 1;
			Buff.affect(hero, GreaterHaste.class).set(turns);
		}
	}

	protected int baseChargeUse(Hero hero, Char target){
		return 1; //abilities use 1 charge by default
	}

	public final float abilityChargeUse(Hero hero, Char target){
		return baseChargeUse(hero, target);
	}

	public int tier;

	@Override
	public int min(int lvl) {
		return  tier +  //base
				lvl;    //level scaling
	}

	@Override
	public int max(int lvl) {
		return  5*(tier+1) +    //base
				lvl*(tier+1);   //level scaling
	}

	public int STRReq(int lvl){
		int req = STRReq(tier, lvl);
		if (masteryPotionBonus){
			req -= 2;
		}
		return req;
	}

	private static boolean evaluatingTwinUpgrades = false;
	@Override
	public int buffedLvl() {
		if (!evaluatingTwinUpgrades && Dungeon.hero != null && isEquipped(Dungeon.hero) && Dungeon.hero.hasTalent(Talent.TWIN_UPGRADES)){
			KindOfWeapon other = null;
			if (Dungeon.hero.belongings.weapon() != this) other = Dungeon.hero.belongings.weapon();
			if (Dungeon.hero.belongings.secondWep() != this) other = Dungeon.hero.belongings.secondWep();

			if (other instanceof MeleeWeapon) {
				evaluatingTwinUpgrades = true;
				int otherLevel = other.buffedLvl();
				evaluatingTwinUpgrades = false;

				//weaker weapon needs to be 2/1/0 tiers lower, based on talent level
				if ((tier + (3 - Dungeon.hero.pointsInTalent(Talent.TWIN_UPGRADES))) <= ((MeleeWeapon) other).tier
						&& otherLevel > super.buffedLvl()) {
					//借用对方等级时，本武器自己的临时等级（修改现实/登神长阶）仍然叠加
					return otherLevel + tempLevelBonus + ascensionLevelBonus;
				}

			}
		}
		return super.buffedLvl();
	}

	@Override
	public int damageRoll(Char owner) {
		int damage = augment.damageFactor(super.damageRoll( owner ));

		if (owner instanceof Hero) {
			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0) {
				damage += Hero.heroDamageIntRange( 0, exStr );
			}
		}
		return damage;
	}

	/**
	 * 详情页"额外力量伤害"一行的数值口径（默认=原始力量差）。
	 * 重锤等放大额外力量收益的武器覆写此方法，使描述与实际伤害一致。
	 */
	protected int excessStrDamage(int exStr){
		return exStr;
	}

	/**
	 * 非近战特殊武器（电磁枪）覆写为 true：详情页那一行改用「特殊武器」文案，
	 * 且不显示「额外力量造成 0~N 点额外伤害」（这类武器额外力量不增幅伤害）。
	 */
	protected boolean nonMelee(){
		return false;
	}

	protected int[] infoDamage() {
		return AttackPower.totalFrom(this, Dungeon.hero, AttackPower.scopeOf(this, false),
				augment.damageFactor(min()), augment.damageFactor(max()));
	}

	@Override
	public String info() {

		String info = super.info();

		//骑士·武器保养：多段武器加成上限 0~1，描述与实际生效同源
		int maintMin = maintenanceBonusMin;
		int maintMax = Math.min(maintenanceBonusMax,
				com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.maintenanceCap(this));

		if (isIdentified()) {
			//词条挑战·装备描述统一化（T5）：鉴定后该行数值改为「实际伤害」
			//（基础掷点 + 全部攻击力加成，与伤害结算同源，走 AttackPower，不消耗随机数）
			int baseMin = augment.damageFactor(min());
			int baseMax = augment.damageFactor(max());
			//特殊远程武器（沙漠之鹰系）按投掷作用域显示；普通近战仍为 MELEE
			int[] total = infoDamage();
			int dmgMin = total != null ? total[0] : baseMin;
			int dmgMax = total != null ? total[1] : baseMax;
			//骑士·武器保养：永久伤害加成计入面板
			if (maintMax > 0){
				dmgMin += maintMin;
				dmgMax += maintMax;
			}
			//骑士·绝望之盾：持盾时力量需求显示为 0，且不再提示「过于沉重」
			int effReq = Dungeon.hero != null
					? com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
							.effectiveSTRReq(Dungeon.hero, this)
					: STRReq();
			info += "\n\n" + Messages.get(MeleeWeapon.class, nonMelee() ? "stats_known_special" : "stats_known",
					tier, dmgMin, dmgMax, effReq);
			if (Dungeon.hero != null) {
				if (effReq > Dungeon.hero.STR()) {
					info += " " + Messages.get(Weapon.class, "too_heavy");
				} else if (!nonMelee() && Dungeon.hero.STR() > effReq) {
					info += " " + Messages.get(Weapon.class, "excess_str", excessStrDamage(Dungeon.hero.STR() - effReq));
				}
			}
		} else {
			//未鉴定：只显示 0 级（基础）数值，不泄露等级与词条
			info += "\n\n" + Messages.get(MeleeWeapon.class, nonMelee() ? "stats_unknown_special" : "stats_unknown",
					tier, min(0), max(0) + spiritMax, STRReq(0));
			if (Dungeon.hero != null && STRReq(0) > Dungeon.hero.STR()) {
				info += " " + Messages.get(MeleeWeapon.class, "probably_too_heavy");
			}
		}

		String statsInfo = statsInfo();
		if (!statsInfo.equals("")) info += "\n\n" + statsInfo;

		if (spiritMax > 0) {
			info += "\n\n" + Messages.get(MeleeWeapon.class, "spirit_max", spiritMax);
		}

		//骑士·武器保养：显示永久保养加成
		if (maintMax > 0){
			info += "\n\n" + Messages.get(Weapon.class, "maintenance_bonus", maintMin, maintMax);
		}

		switch (augment) {
			case SPEED:
				info += " " + Messages.get(Weapon.class, "faster");
				break;
			case DAMAGE:
				info += " " + Messages.get(Weapon.class, "stronger");
				break;
			case NONE:
		}

		if (isEquipped(Dungeon.hero) && !hasCurseEnchant() && Dungeon.hero.buff(HolyWeapon.HolyWepBuff.class) != null
				&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || enchantment == null)){
			info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", Messages.get(HolyWeapon.class, "ench_name", Messages.get(Enchantment.class, "enchant"))));
			info += " " + Messages.get(HolyWeapon.class, "ench_desc");
		} else if (enchantment != null && (cursedKnown || !enchantment.curse())){
			info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
			if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
			info += " " + enchantment.desc();
		} else if (enchantHardened){
			info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
		}

		if (cursed && isEquipped( Dungeon.hero )) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			if (enchantment != null && enchantment.curse()) {
				info += "\n\n" + Messages.get(Weapon.class, "weak_cursed");
			} else {
				info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
			}
		}

		//the mage's staff has no ability as it can only be gained by the mage
		if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.DUELIST && hasDuelistAbility() && !(this instanceof MagesStaff)){
			info += "\n\n" + abilityInfo();
		}

		//词条挑战：鉴定后追加词条行
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		
		return info;
	}
	
	public String statsInfo(){
		return Messages.get(this, "stats_desc");
	}

	public String abilityInfo() {
		return Messages.get(this, "ability_desc");
	}

	public String upgradeAbilityStat(int level){
		return null;
	}

	@Override
	public String status() {
		if (isEquipped(Dungeon.hero)
				&& Dungeon.hero.buff(Charger.class) != null) {
			Charger buff = Dungeon.hero.buff(Charger.class);
			return buff.charges + "/" + buff.chargeCap();
		} else {
			return super.status();
		}
	}

	@Override
	public int value() {
		return vanillaValue();
	}

	/**
	 * 原版近战武器定价公式（无视子类覆写）。
	 * 玩家出售价统一用这个值，保证自定义武器和同阶原版武器卖价一致（见 Shopkeeper.playerSellValue）。
	 */
	public int vanillaValue() {
		int price = 20 * tier;
		if (hasGoodEnchant()) {
			price *= 1.5f;
			if (enchantment instanceof Crystal){
				price *= 3;
			}
		}
		if (cursedKnown && (cursed || hasCurseEnchant())) {
			price /= 2;
		}
		if (levelKnown && level() > 0) {
			price *= (level() + 1);
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}

	public static class Charger extends Buff implements ActionIndicator.Action {

		{
			//so that duelist keeps weapon charge on ankh revive
			revivePersists = true;
		}

		public int charges = 2;
		public float partialCharge;

		@Override
		public boolean act() {
			if (charges < chargeCap()){
				//时间领主战期间放开武器充能恢复（不受 LockedFloor 抑制）；仅识别时间领主，不影响矮人王战
				if (Regeneration.regenOn()
						|| com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.chargeRegenUnsuppressed()){
					//60 to 45 turns per charge
					float chargeToGain = 1/(60f-1.5f*(chargeCap()-charges));

					//40 to 30 turns per charge for champion
					if (Dungeon.hero.subClass == HeroSubClass.CHAMPION){
						chargeToGain *= 1.5f;
					}

					//50% slower charge gain with brawler's stance enabled, even if buff is inactive
					if (Dungeon.hero.buff(RingOfForce.BrawlersStance.class) != null){
						chargeToGain *= 0.50f;
					}

					//冷静水晶：技能武器冷却回复速度加成
					if (target instanceof Hero) {
						float calmBonus = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects
								.calmSkillCdSpeedBonus((Hero) target);
						if (calmBonus != 0f) {
							chargeToGain *= Math.max(0.2f, 1f + calmBonus);
						}
					}

					partialCharge += chargeToGain;
				}

				int points = ((Hero)target).pointsInTalent(Talent.WEAPON_RECHARGING);
				if (points > 0 && target.buff(Recharging.class) != null || target.buff(ArtifactRecharge.class) != null){
					//1 every 15 turns at +1, 10 turns at +2
					partialCharge += 1/(20f - 5f*points);
				}

				if (partialCharge >= 1){
					charges++;
					partialCharge--;
					updateQuickslot();
				}
			} else {
				partialCharge = 0;
			}

			if (ActionIndicator.action != this && Dungeon.hero.subClass == HeroSubClass.CHAMPION) {
				ActionIndicator.setAction(this);
			}

			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (on && Dungeon.hero.subClass == HeroSubClass.CHAMPION) {
				ActionIndicator.setAction(this);
			}
		}

		@Override
		public void detach() {
			super.detach();
			ActionIndicator.clearAction(this);
		}

		public int chargeCap(){
			//caps at level 19 with 8 or 10 charges
			int cap;
			if (Dungeon.hero.subClass == HeroSubClass.CHAMPION){
				cap = Math.min(10, 4 + (Dungeon.hero.lvl - 1) / 3);
			} else {
				cap = Math.min(8, 2 + (Dungeon.hero.lvl - 1) / 3);
			}
			//决斗家强化石：手持双节棍/铁柄双节棍时按武器等级提升充能上限（每2级+1，至多5）
			cap += com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.nunchakuChargeBonus();
			return cap;
		}

		public void gainCharge( float charge ){
			if (charges < chargeCap()) {
				partialCharge += charge;
				while (partialCharge >= 1f) {
					charges++;
					partialCharge--;
				}
				if (charges >= chargeCap()){
					partialCharge = 0;
					charges = chargeCap();
				}
				updateQuickslot();
			}
		}

		public static final String CHARGES          = "charges";
		private static final String PARTIALCHARGE   = "partialCharge";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CHARGES, charges);
			bundle.put(PARTIALCHARGE, partialCharge);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			charges = bundle.getInt(CHARGES);
			partialCharge = bundle.getFloat(PARTIALCHARGE);
		}

		@Override
		public String actionName() {
			return Messages.get(MeleeWeapon.class, "swap");
		}

		@Override
		public int actionIcon() {
			return HeroIcon.WEAPON_SWAP;
		}

		@Override
		public Visual primaryVisual() {
			Image ico;
			if (Dungeon.hero.belongings.weapon == null){
				ico = new HeroIcon(this);
 			} else {
				ico = new ItemSprite(Dungeon.hero.belongings.weapon);
			}
			ico.width += 4; //shift slightly to the left to separate from smaller icon
			return ico;
		}

		@Override
		public Visual secondaryVisual() {
			Image ico;
			if (Dungeon.hero.belongings.secondWep == null){
				ico = new HeroIcon(this);
			} else {
				ico = new ItemSprite(Dungeon.hero.belongings.secondWep);
			}
			ico.scale.set(PixelScene.align(0.51f));
			ico.brightness(0.6f);
			return ico;
		}

		@Override
		public int indicatorColor() {
			return 0x5500BB;
		}

		@Override
		public void doAction() {
			if (Dungeon.hero.subClass != HeroSubClass.CHAMPION){
				return;
			}

			if (Dungeon.hero.belongings.secondWep == null && Dungeon.hero.belongings.backpack.items.size() >= Dungeon.hero.belongings.backpack.capacity()){
				GLog.w(Messages.get(MeleeWeapon.class, "swap_full"));
				return;
			}

			KindOfWeapon temp = Dungeon.hero.belongings.weapon;
			Dungeon.hero.belongings.weapon = Dungeon.hero.belongings.secondWep;
			Dungeon.hero.belongings.secondWep = temp;

			Dungeon.hero.sprite.operate(Dungeon.hero.pos);
			Sample.INSTANCE.play(Assets.Sounds.UNLOCK);

			ActionIndicator.setAction(this);
			Item.updateQuickslot();
			AttackIndicator.updateState();
		}
	}

}
