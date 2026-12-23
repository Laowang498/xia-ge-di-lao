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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.talisman.Talisman;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blasting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.IronChainCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Ascension;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Draven;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.GhostPiercing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.MultiShot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.NightBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SamadhiFire;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SharpEdge;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.TetanusBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.WeakPiercing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;

abstract public class Weapon extends KindOfWeapon {

	public float    ACC = 1f;	// Accuracy modifier
	public float	DLY	= 1f;	// Speed modifier
	public int      RCH = 1;    // Reach modifier (only applies to melee hits)

	public enum Augment {
		SPEED   (0.7f, 2/3f),
		DAMAGE  (1.5f, 5/3f),
		NONE	(1.0f, 1f);

		private float damageFactor;
		private float delayFactor;

		Augment(float dmg, float dly){
			damageFactor = dmg;
			delayFactor = dly;
		}

		public int damageFactor(int dmg){
			return Math.round(dmg * damageFactor);
		}

		public float damageFactor(float dmg){
			return dmg * damageFactor;
		}

		public float delayFactor(float dly){
			return dly * delayFactor;
		}
	}
	
	public Augment augment = Augment.NONE;

	protected int usesToID(){
		return 20;
	}
	protected float usesLeftToID = usesToID();
	protected float availableUsesToID = usesToID()/2f;
	
	public Enchantment enchantment;
	public boolean enchantHardened = false;
	public boolean curseInfusionBonus = false;
	public boolean masteryPotionBonus = false;

	//符咒：贴在武器上的贴附物（武器侧首例；与护甲侧印章/胖次无关，仅本武器至多一个）
	protected Talisman talisman;

	/** 拆卸符咒的动作名。 */
	public static final String AC_DETACH_TALISMAN = "DETACH_TALISMAN";

	/** 词条附伤（火/毒/诅咒附伤）结算比例；默认1，武器可覆写（投击者之刃=50%+5%×等级，封顶80%）。 */
	public float affixDamageSettle() {
		return 1f;
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {

		//护盾/完美格挡：本次攻击没有打到本体，其附伤/命中特效一律不结算（2026-10-27 玩家设定）
		boolean shieldFullBlock = defender instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) defender)
						.meleeFullyBlockedThisAttack();

		if (attacker.buff(MagicImmune.class) == null && !shieldFullBlock) {
			Enchantment trinityEnchant = null;
			//only when it's the hero or a char that uses the hero's weapon
			if (Dungeon.hero.buff(BodyForm.BodyFormBuff.class) != null && this instanceof MeleeWeapon
					&& (attacker == Dungeon.hero || attacker instanceof MirrorImage || attacker instanceof ShadowClone.ShadowAlly)){
				trinityEnchant = Dungeon.hero.buff(BodyForm.BodyFormBuff.class).enchant();
				if (enchantment != null && trinityEnchant != null && trinityEnchant.getClass() == enchantment.getClass()){
					trinityEnchant = null;
				}
			}

			if (attacker instanceof Hero && isEquipped((Hero) attacker)
					&& attacker.buff(HolyWeapon.HolyWepBuff.class) != null){
				if (enchantment != null &&
						(((Hero) attacker).subClass == HeroSubClass.PALADIN || hasCurseEnchant())){
					damage = enchantment.proc(this, attacker, defender, damage);
				}
				if (defender.isAlive() && trinityEnchant != null){
					damage = trinityEnchant.proc(this, attacker, defender, damage);
				}
				if (defender.isAlive()) {
					int dmg = ((Hero) attacker).subClass == HeroSubClass.PALADIN ? 6 : 2;
					defender.damage(Math.round(dmg * Enchantment.genericProcChanceMultiplier(attacker)), HolyWeapon.INSTANCE);
				}

			} else {
				if (enchantment != null) {
					damage = enchantment.proc(this, attacker, defender, damage);
				}

				if (defender.isAlive() && trinityEnchant != null){
					damage = trinityEnchant.proc(this, attacker, defender, damage);
				}
			}

			if (attacker instanceof Hero && isEquipped((Hero) attacker) &&
					attacker.buff(Smite.SmiteTracker.class) != null && defender.isAlive()){
				defender.damage(Smite.bonusDmg((Hero) attacker, defender), Smite.INSTANCE);
			}

			//符咒·火符咒贴附武器：每次命中额外造成 1~3 点火焰伤害（仅英雄本人）
			if (attacker == Dungeon.hero && defender.isAlive()
					&& talisman instanceof com.shatteredpixel.shatteredpixeldungeon.items.talisman.FireTalisman){
				defender.damage(Random.IntRange(1, 3),
						com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource());
			}

			//词条挑战：火/毒元素附伤 + 诅咒附加（仅英雄本人；近战与投掷通用，命中后结算）
			if (attacker == Dungeon.hero && defender.isAlive()){
				//剑仙副剑（齐射 / 千万剑决的非主剑）命中：附伤 ×0.2、诅咒不触发、概率类 ×0.2
				boolean subSword = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
						.JianXianTalentFuncs.inSubSwordHit();
				//多段攻击的额外段（蟹钳攻击第二击）：附伤/概率/状态类攻击特效按系数缩放（0.3/0.5）
				float procScale = ((Hero) attacker).procScale();
				//武器侧词条附伤结算比例（默认1；投击者之刃=50%+5%×等级，封顶80%）
				float affixScale = affixDamageSettle();
				int fireBonus = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireBonus(this);
				if (subSword) fireBonus = Math.round( fireBonus * 0.2f );
				if (procScale < 1f) fireBonus = Math.round( fireBonus * procScale );
				fireBonus = Math.round( fireBonus * affixScale );
				if (fireBonus > 0){
					defender.damage(fireBonus, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource());
				}
				if (defender.isAlive()){
					int poisonBonus = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonBonus(this);
					if (subSword) poisonBonus = Math.round( poisonBonus * 0.2f );
					if (procScale < 1f) poisonBonus = Math.round( poisonBonus * procScale );
					poisonBonus = Math.round( poisonBonus * affixScale );
					if (poisonBonus > 0){
						defender.damage(poisonBonus, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonDamageSource());
					}
				}
				//剑仙副剑不触发诅咒附伤（用户 2026-10-26）
				if (defender.isAlive() && !subSword){
					int curseMag = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.curseMagnitude(this);
					int curseDur = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.curseDuration(this);
					if (procScale < 1f){
						curseMag = Math.round( curseMag * procScale );
						curseDur = Math.max( 1, Math.round( curseDur * procScale ) );
					}
					curseMag = Math.round( curseMag * affixScale );
					if (curseMag > 0 && curseDur > 0){
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
								defender, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse.class).curse(curseMag, curseDur);
					}
				}
				//词条挑战：眩晕（锤类专属）——命中时按 X% 概率麻痹 1 回合；BOSS/小BOSS 无效
				if (defender.isAlive()){
					float stunChance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.stunChance(this);
					if (subSword) stunChance *= 0.2f;
					if (procScale < 1f) stunChance *= procScale;
					if (stunChance > 0f
							&& !defender.properties().contains(Char.Property.BOSS)
							&& !defender.properties().contains(Char.Property.MINIBOSS)
							&& Random.Float() < stunChance){
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
								defender, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, 1f);
					}
				}
				//词条挑战：鞭打（鞭子专属）——命中时按"目标最大生命值 × X%"造成真实伤害
				if (defender.isAlive()){
					float lashPct = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.whipLashPercent(this);
					//BOSS：鞭打降低 93%（只保留 7% 效果；1 万血 × 6% × 0.07 ≈ 42 真实伤害）
					if (defender.properties().contains(Char.Property.BOSS)) lashPct *= 0.07f;
					//剑仙副剑：附伤类口径，×0.2
					if (subSword) lashPct *= 0.2f;
					//多段攻击的额外段（蟹钳第二击）：鞭打附伤 ×攻击特效系数
					if (procScale < 1f) lashPct *= procScale;
					if (lashPct > 0f){
						int lashDmg = Math.round(defender.HT * lashPct);
						if (lashDmg > 0){
							//真伤口径：直接 damage() 绕过护甲——DR 是攻击侧在 Char.attack 里结算的（同 Raider.dealTrueDamage）
							defender.trueDamageFloat = true;
							try {
								defender.damage(lashDmg, attacker);
							} finally {
								defender.trueDamageFloat = false;
							}
						}
					}
				}
				//词条挑战·第三期（49~53）：毁灭陨石/火焰打击/冰冻斩击/藤蔓打击/嘲讽（近战触发，含内置冷却）
				if (defender.isAlive()){
					com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs
							.onMeleeProc(this, (Hero) attacker, defender);
				}
			}
		}

		//do not progress toward ID in the specific case of a missile weapon with no parent using
		// up it's last shot, as in this case there's nothing left to ID anyway
		if (this instanceof MissileWeapon
				&& ((MissileWeapon) this).durabilityLeft() <= ((MissileWeapon) this).durabilityPerUse()
				&& ((MissileWeapon) this).parent == null){
			return damage;
		}
		
		if (!levelKnown && attacker == Dungeon.hero) {
			float uses = Math.min( availableUsesToID, Talent.itemIDSpeedFactor(Dungeon.hero, this) );
			availableUsesToID -= uses;
			usesLeftToID -= uses;
			if (usesLeftToID <= 0) {
				if (ShardOfOblivion.passiveIDDisabled()){
					if (usesLeftToID > -1){
						GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), name());
					}
					setIDReady();
				} else {
					identify();
					GLog.p(Messages.get(Weapon.class, "identify"));
					Badges.validateItemLevelAquired(this);
				}
			}
		}

		return damage;
	}
	
	public void onHeroGainExp( float levelPercent, Hero hero ){
		levelPercent *= Talent.itemIDSpeedFactor(hero, this);
		if (!levelKnown && (isEquipped(hero) || this instanceof MissileWeapon)
				&& availableUsesToID <= usesToID()/2f) {
			//gains enough uses to ID over 0.5 levels
			availableUsesToID = Math.min(usesToID()/2f, availableUsesToID + levelPercent * usesToID());
		}
	}
	
	private static final String USES_LEFT_TO_ID = "uses_left_to_id";
	private static final String AVAILABLE_USES  = "available_uses";
	private static final String ENCHANTMENT	    = "enchantment";
	private static final String ENCHANT_HARDENED = "enchant_hardened";
	private static final String CURSE_INFUSION_BONUS = "curse_infusion_bonus";
	private static final String MASTERY_POTION_BONUS = "mastery_potion_bonus";
	private static final String AUGMENT	        = "augment";
	private static final String FORCED_STR      = "forced_str";
	private static final String TALISMAN        = "talisman";
	private static final String MAINT_MIN       = "maintenance_bonus_min";
	private static final String MAINT_MAX       = "maintenance_bonus_max";
	private static final String MAINT_USES      = "maintenance_bonus_uses";

	/** 强制力量需求：>0 时覆盖原有力量需求（沉重石板发放的武器），0 表示未设置。 */
	public int forcedSTR = 0;

	//==================== 骑士「武器保养」 ====================
	//每次维护套装保养永久 +0~1 / 0~2 / 0~3（按天赋 1/2/3 点）；
	//同一把武器最多保养 5/7/8 次（按天赋 1/2/3 点，见 MaintenanceKit.maxCareUses）。
	public int maintenanceBonusMin = 0;
	public int maintenanceBonusMax = 0;
	/** 该武器已被维护套装保养的次数（用于 5/7/8 次上限）。 */
	public int maintenanceUses = 0;

	/** 是否已有保养加成（用于描述/选择器判定）。 */
	public boolean hasMaintenanceBonus(){
		return maintenanceBonusMax > 0;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES_LEFT_TO_ID, usesLeftToID );
		bundle.put( AVAILABLE_USES, availableUsesToID );
		bundle.put( ENCHANTMENT, enchantment );
		bundle.put( ENCHANT_HARDENED, enchantHardened );
		bundle.put( CURSE_INFUSION_BONUS, curseInfusionBonus );
		bundle.put( MASTERY_POTION_BONUS, masteryPotionBonus );
		bundle.put( AUGMENT, augment );
		bundle.put( FORCED_STR, forcedSTR );
		bundle.put( TALISMAN, talisman );
		bundle.put( MAINT_MIN, maintenanceBonusMin );
		bundle.put( MAINT_MAX, maintenanceBonusMax );
		bundle.put( MAINT_USES, maintenanceUses );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		usesLeftToID = bundle.getFloat( USES_LEFT_TO_ID );
		availableUsesToID = bundle.getFloat( AVAILABLE_USES );
		enchantment = (Enchantment)bundle.get( ENCHANTMENT );
		enchantHardened = bundle.getBoolean( ENCHANT_HARDENED );
		curseInfusionBonus = bundle.getBoolean( CURSE_INFUSION_BONUS );
		masteryPotionBonus = bundle.getBoolean( MASTERY_POTION_BONUS );

		augment = bundle.getEnum(AUGMENT, Augment.class);
		forcedSTR = bundle.getInt( FORCED_STR );
		talisman = bundle.contains(TALISMAN) ? (Talisman)bundle.get(TALISMAN) : null;
		maintenanceBonusMin = bundle.getInt( MAINT_MIN );
		maintenanceBonusMax = bundle.getInt( MAINT_MAX );
		//旧存档没有该字段：按 0 次处理（不影响已有保养加成）
		maintenanceUses = bundle.getInt( MAINT_USES );
	}

	@Override
	public void reset() {
		super.reset();
		usesLeftToID = usesToID();
		availableUsesToID = usesToID()/2f;
		//符咒为贴附物，不随骸骨保留
		talisman = null;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (talisman != null) actions.add(AC_DETACH_TALISMAN);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (action.equals(AC_DETACH_TALISMAN) && talisman != null){
			Talisman detaching = detachTalisman();
			GLog.i( Messages.get(Talisman.class, "detach") );
			hero.sprite.operate(hero.pos);
			if (detaching != null && !detaching.collect()){
				Dungeon.level.drop(detaching, hero.pos);
			}
		}
	}

	//==================== 符咒：贴附 / 拆卸 / 查询 ====================

	/** 贴附符咒（调用前须自行保证互斥）。 */
	public void affixTalisman(Talisman talisman){
		this.talisman = talisman;
	}

	/** 拆卸符咒：解除绑定并返回被拆下的符咒。 */
	public Talisman detachTalisman(){
		Talisman detaching = talisman;
		talisman = null;
		return detaching;
	}

	public Talisman checkTalisman(){
		return talisman;
	}

	@Override
	public boolean collect(Bag container) {
		if(super.collect(container)){
			if (Dungeon.hero != null && Dungeon.hero.isAlive() && isIdentified() && enchantment != null){
				Catalog.setSeen(enchantment.getClass());
				Statistics.itemTypesDiscovered.add(enchantment.getClass());
			}
			return true;
		} else {
			return false;
		}
	}

	@Override
	public Item identify(boolean byHero) {
		if (enchantment != null && byHero && Dungeon.hero != null && Dungeon.hero.isAlive()){
			Catalog.setSeen(enchantment.getClass());
			Statistics.itemTypesDiscovered.add(enchantment.getClass());
		}
		return super.identify(byHero);
	}

	public void setIDReady(){
		usesLeftToID = -1;
	}

	public boolean readyToIdentify(){
		return !isIdentified() && usesLeftToID <= 0;
	}
	
	@Override
	public float accuracyFactor(Char owner, Char target) {
		
		int encumbrance = 0;
		
		if( owner instanceof Hero ){
			//骑士·绝望之盾：持盾时力量需求视为 0（命中/攻速同样不再受力量惩罚）
			encumbrance = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.effectiveSTRReq((Hero)owner, this) - ((Hero)owner).STR();
		}

		float ACC = this.ACC;

		if (owner.buff(Wayward.WaywardBuff.class) != null && enchantment instanceof Wayward){
			ACC /= 5;
		}

		return encumbrance > 0 ? (float)(ACC / Math.pow( 1.5, encumbrance )) : ACC;
	}
	
	@Override
	public float delayFactor( Char owner ) {
		return baseDelay(owner) * (1f/speedMultiplier(owner));
	}

	protected float baseDelay( Char owner ){
		float delay = augment.delayFactor(this.DLY);
		if (owner instanceof Hero) {
			//骑士·绝望之盾：持盾时力量需求视为 0（命中/攻速同样不再受力量惩罚）
			int encumbrance = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.effectiveSTRReq((Hero)owner, this) - ((Hero)owner).STR();
			if (encumbrance > 0){
				delay *= Math.pow( 1.2, encumbrance );
			}
		}

		return delay;
	}

	/** 外部攻速加成（攻速戒指/词条/剑舞等），不含武器自带攻速。 */
	public float externalSpeedMultiplier(Char owner ){
		float multi = RingOfFuror.attackSpeedMultiplier(owner);

		//词条挑战：攻速增幅（仅英雄）
		if (owner == Dungeon.hero){
			multi *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.attackSpeedMultiplier();
		}

		if (owner.buff(Scimitar.SwordDance.class) != null){
			multi += 0.6f;
		}

		return multi;
	}

	protected float speedMultiplier(Char owner ){
		return externalSpeedMultiplier(owner);
	}

	/** 武器自带攻速倍率（DLY + 子类 speedMultiplier 附加部分，不含外部加成）。1=无自带攻速。 */
	public float innateSpeedFactor(Char owner ){
		float ext = externalSpeedMultiplier(owner);
		if (ext <= 0f) return 1f;
		return speedMultiplier(owner) / ext / DLY;
	}

	@Override
	public int reachFactor(Char owner) {
		int reach = RCH;
		if (owner instanceof Hero && RingOfForce.fightingUnarmed((Hero) owner)){
			reach = 1; //brawlers stance benefits from enchantments, but not innate reach
			if (!RingOfForce.unarmedGetsWeaponEnchantment((Hero) owner)){
				return reach;
			}
		}
		if (owner instanceof Hero && owner.buff(AscendedForm.AscendBuff.class) != null){
			reach += 2;
		}
		if (hasEnchant(Projecting.class, owner)){
			return reach + Math.round(Enchantment.genericProcChanceMultiplier(owner));
		} else {
			return reach;
		}
	}

	public int STRReq(){
		if (forcedSTR > 0) return forcedSTR; //沉重石板：强制力量需求
		return STRReq(level());
	}

	public abstract int STRReq(int lvl);

	protected static int STRReq(int tier, int lvl){
		lvl = Math.max(0, lvl);

		//strength req decreases at +1,+3,+6,+10,etc.
		return (8 + tier * 2) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
	}

	@Override
	public int level() {
		int level = super.level();
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}
	
	@Override
	public Item upgrade() {
		return upgrade(false);
	}
	
	@SuppressWarnings({"unchecked"})
	public Item upgrade(boolean enchant ) {

		if (enchant){
			if (enchantment == null){
				enchant(Enchantment.randomFor(this));
			}
		} else if (enchantment != null) {
			//chance to lose harden buff is 10/20/40/80/100% when upgrading from +6/7/8/9/10
			if (enchantHardened){
				if (level() >= 6 && Random.Float(10) < Math.pow(2, level()-6)){
					enchantHardened = false;
				}

			//chance to remove curse is a static 33%
			} else if (hasCurseEnchant()) {
				if (Random.Int(3) == 0) enchant(null);

			//otherwise chance to lose enchant is 10/20/40/80/100% when upgrading from +4/5/6/7/8
			} else if (level() >= 4 && Random.Float(10) < Math.pow(2, level()-4)){
				enchant(null);
			}

			//if we still have a crystal enchant, repair it (just like thrown weapon repair)
			if (enchantment instanceof Crystal){
				((Crystal) enchantment).repair(this, false, 100);
			}
		}
		
		cursed = false;

		return super.upgrade();
	}
	
	@Override
	public String name() {
		if (isEquipped(Dungeon.hero) && !hasCurseEnchant() && Dungeon.hero.buff(HolyWeapon.HolyWepBuff.class) != null
			&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || enchantment == null)){
				return Messages.get(HolyWeapon.class, "ench_name", super.name());
			} else {
				return enchantment != null && (cursedKnown || !enchantment.curse()) ? enchantment.name(super.name()) : super.name();

		}
	}
	
	@SuppressWarnings({"unchecked"})
	@Override
	public Item random() {
		//+0: 75% (3/4)
		//+1: 20% (4/20)
		//+2: 5%  (1/20)
		int n = 0;
		if (Random.Int(4) == 0) {
			n++;
			if (Random.Int(5) == 0) {
				n++;
			}
		}
		level(n);

		//we use a separate RNG here so that variance due to things like parchment scrap
		//does not affect levelgen
		Random.pushGenerator(Random.Long());

			//30% chance to be cursed
			//10% chance to be enchanted
			float effectRoll = Random.Float();
			//观察者模式设定（2026-10-07）：出现的物品都不带诅咒 —— 跳过随机诅咒掷点，附魔掷点照旧
			if (!SpectatorMode.active && effectRoll < 0.3f * ParchmentScrap.curseChanceMultiplier()) {
				enchant(Enchantment.randomCurseFor(this));
				cursed = true;
			} else if (effectRoll >= 1f - (0.1f * ParchmentScrap.enchantChanceMultiplier())){
				enchant();
			}

		Random.popGenerator();

		return this;
	}
	
	public Weapon enchant( Enchantment ench ) {
		if (ench == null || !ench.curse()) curseInfusionBonus = false;
		enchantment = ench;
		updateQuickslot();
		if (ench != null && isIdentified() && Dungeon.hero != null
				&& Dungeon.hero.isAlive() && Dungeon.hero.belongings.contains(this)){
			Catalog.setSeen(ench.getClass());
			Statistics.itemTypesDiscovered.add(ench.getClass());
		}
		return this;
	}

	@SuppressWarnings({"unchecked"})
	public Weapon enchant() {

		Class<? extends Enchantment> oldEnchantment = enchantment != null ? enchantment.getClass() : null;
		Enchantment ench = Enchantment.randomFor( this, oldEnchantment );

		return enchant( ench );
	}

	public boolean hasEnchant(Class<?extends Enchantment> type, Char owner) {
		if (owner.buff(MagicImmune.class) != null) {
			return false;
		} else if (enchantment != null
				&& !enchantment.curse()
				&& owner instanceof Hero
				&& isEquipped((Hero) owner)
				&& owner.buff(HolyWeapon.HolyWepBuff.class) != null
				&& ((Hero) owner).subClass != HeroSubClass.PALADIN) {
			return false;
		} else if (owner.buff(BodyForm.BodyFormBuff.class) != null
				&& owner.buff(BodyForm.BodyFormBuff.class).enchant() != null
				&& owner.buff(BodyForm.BodyFormBuff.class).enchant().getClass().equals(type)){
			return true;
		} else if (enchantment != null) {
			return enchantment.getClass() == type;
		} else {
			return false;
		}
	}
	
	//these are not used to process specific enchant effects, so magic immune doesn't affect them
	public boolean hasGoodEnchant(){
		return enchantment != null && !enchantment.curse();
	}

	public boolean hasCurseEnchant(){
		return enchantment != null && enchantment.curse();
	}

	private static ItemSprite.Glowing HOLY = new ItemSprite.Glowing( 0xFFFF00 );

	@Override
	public ItemSprite.Glowing glowing() {
		if (isEquipped(Dungeon.hero) && !hasCurseEnchant() && Dungeon.hero.buff(HolyWeapon.HolyWepBuff.class) != null
				&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || enchantment == null)){
			return HOLY;
		} else {
			return enchantment != null && (cursedKnown || !enchantment.curse()) ? enchantment.glowing() : null;
		}
	}

	public static abstract class Enchantment implements Bundlable {
		public static final Class<?>[] common = new Class<?>[]{
				Blazing.class, Chilling.class, Kinetic.class, Shocking.class, TetanusBlade.class, Venomous.class
		};

		public static final Class<?>[] uncommon = new Class<?>[]{
				Blocking.class, Blooming.class, Eldritch.class, Elastic.class,
				Lucky.class, Projecting.class, SharpEdge.class, Unstable.class, Vorpal.class
		};

		public static final Class<?>[] rare = new Class<?>[]{
				Ascension.class, Corrupting.class, Crystal.class, Grim.class, NightBlade.class, SamadhiFire.class, Vampiric.class
		};

		public static final float[] typeChances = new float[]{
				50, //10% each
				40, //5%  each
				10  //2% each
		};

		public static final Class<?>[] curses = new Class<?>[]{
				Annoying.class, Blunting.class, Displacing.class, Dazzling.class, Explosive.class, Friendly.class,
				IronChainCurse.class, Polarized.class, Pressurized.class, Sacrificial.class, Wayward.class, Wondrous.class
		};

		//投掷物专属附魔池：仅投掷物系武器（MissileWeapon/精灵弓）可附
		//（幽灵穿透/弱效穿透/德莱文/多重射击；德莱文仅斧类投掷物可抽到，见 randomThrown）
		public static final Class<?>[] thrownEnchants = new Class<?>[]{
				GhostPiercing.class, WeakPiercing.class, Draven.class, MultiShot.class
		};

		//投掷物专属诅咒池：仅投掷物系武器可附（爆破/滑溜）
		public static final Class<?>[] thrownCurses = new Class<?>[]{
				Blasting.class, Slippery.class
		};

		public abstract int proc( Weapon weapon, Char attacker, Char defender, int damage );

		/**
		 * 该附魔是否兼容指定武器（随机附魔时过滤用；夜刃等限定武器类型的附魔覆写此方法）。
		 * 默认全兼容。
		 */
		public boolean compatibleWith( Weapon wep ) {
			return true;
		}

		//是否为投掷物专属附魔/诅咒（附魔卷轴选项保底、图鉴注册等处用于过滤）
		public boolean thrownOnly() {
			return false;
		}

		//是否投掷物系武器：投掷物本体或精灵弓（弓本体的专属附魔/诅咒经箭共享生效）
		public static boolean isThrownWeapon( Weapon wep ){
			return wep instanceof MissileWeapon || wep instanceof SpiritBow;
		}

		protected float procChanceMultiplier( Char attacker ){
			return genericProcChanceMultiplier( attacker );
		}

		public static float genericProcChanceMultiplier( Char attacker ){
			float multi = RingOfArcana.enchantPowerMultiplier(attacker)
					* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.enchantBoostWeapon();
			Berserk rage = attacker.buff(Berserk.class);
			if (rage != null) {
				multi = rage.enchantFactor(multi);
			}

			if (attacker.buff(RunicBlade.RunicSlashTracker.class) != null){
				multi += attacker.buff(RunicBlade.RunicSlashTracker.class).boost;
				attacker.buff(RunicBlade.RunicSlashTracker.class).detach();
			}

			if (attacker.buff(Smite.SmiteTracker.class) != null){
				multi += 3f;
			}

			if (attacker.buff(ElementalStrike.DirectedPowerTracker.class) != null){
				multi += attacker.buff(ElementalStrike.DirectedPowerTracker.class).enchBoost;
				attacker.buff(ElementalStrike.DirectedPowerTracker.class).detach();
			}

			if (attacker.buff(Talent.SpiritBladesTracker.class) != null
					&& ((Hero)attacker).pointsInTalent(Talent.SPIRIT_BLADES) == 4){
				multi += 0.1f;
			}
			if (attacker.buff(Talent.StrikingWaveTracker.class) != null
					&& ((Hero)attacker).pointsInTalent(Talent.STRIKING_WAVE) == 4){
				multi += 0.2f;
			}

			//多段攻击的额外段（蟹钳攻击第二击）：附魔等概率型攻击特效按系数缩放（0.3/0.5）。
			//默认系数 1，其它攻击完全不受影响。
			if (attacker != null){
				multi *= attacker.procScale();
			}

			return multi;
		}

		public String name() {
			if (!curse())
				return name( Messages.get(this, "enchant"));
			else
				return name( Messages.get(Item.class, "curse"));
		}

		public String name( String weaponName ) {
			return Messages.get(this, "name", weaponName);
		}

		public String desc() {
			return Messages.get(this, "desc");
		}

		public boolean curse() {
			return false;
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
		}
		
		public abstract ItemSprite.Glowing glowing();
		
		@SuppressWarnings("unchecked")
		public static Enchantment random( Class<? extends Enchantment> ... toIgnore ) {
			switch(Random.chances(typeChances)){
				case 0: default:
					return randomCommon( toIgnore );
				case 1:
					return randomUncommon( toIgnore );
				case 2:
					return randomRare( toIgnore );
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Enchantment randomCommon( Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(common));
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Enchantment randomUncommon( Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(uncommon));
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Enchantment randomRare( Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(rare));
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		//批量移除与武器不兼容的附魔类（夜刃等限定武器类型附魔的随机过滤辅助）
		@SuppressWarnings("unchecked")
		private static ArrayList<Class<?>> filterCompatible( ArrayList<Class<?>> enchants, Weapon wep ) {
			if (wep == null) return enchants;
			ArrayList<Class<?>> result = new ArrayList<>();
			for (Class<?> c : enchants) {
				Enchantment e = (Enchantment) Reflection.newInstance( c );
				if (e != null && e.compatibleWith( wep )) {
					result.add( c );
				}
			}
			return result;
		}

		/**
		 * 按「武器兼容性」过滤的随机附魔：抽取前先移除 !compatibleWith(weapon) 的附魔，
		 * 确保夜刃等限定武器类型的附魔只出现在指定武器上。
		 */
		public static Enchantment randomFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			switch(Random.chances(typeChances)){
				case 0: default:
					return randomCommonFor( weapon, toIgnore );
				case 1:
					return randomUncommonFor( weapon, toIgnore );
				case 2:
					return randomRareFor( weapon, toIgnore );
			}
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomCommonFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = filterCompatible( new ArrayList<>(Arrays.asList(common)), weapon );
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomUncommonFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = filterCompatible( new ArrayList<>(Arrays.asList(uncommon)), weapon );
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomRareFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = filterCompatible( new ArrayList<>(Arrays.asList(rare)), weapon );
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomCurse( Class<? extends Enchantment> ... toIgnore ){
			ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(curses));
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		/**
		 * 按武器兼容性过滤的随机诅咒：钝化等限定近战武器的诅咒只会出现在兼容武器上。
		 */
		@SuppressWarnings("unchecked")
		public static Enchantment randomCurseFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ){
			ArrayList<Class<?>> enchants = filterCompatible( new ArrayList<>(Arrays.asList(curses)), weapon );
			enchants.removeAll(Arrays.asList(toIgnore));
			if (enchants.isEmpty()) {
				return random();
			} else {
				return (Enchantment) Reflection.newInstance(Random.element(enchants));
			}
		}

		//投掷物随机附魔：50% 概率从投掷物专属池抽（德莱文仅斧类投掷物可抽到），否则走通用池
		@SuppressWarnings("unchecked")
		public static Enchantment randomThrown( Weapon wep, Class<? extends Enchantment> ... toIgnore ) {
			//炸弹弩（2026-11-22）：只允许多重射击/幽灵穿透，其余附魔一律过滤
			if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BombCrossbow){
				ArrayList<Class<?>> allowed = new ArrayList<>();
				allowed.add(MultiShot.class);
				allowed.add(GhostPiercing.class);
				allowed.removeAll(Arrays.asList(toIgnore));
				if (allowed.isEmpty()) return new GhostPiercing();
				return (Enchantment) Reflection.newInstance(Random.element(allowed));
			}
			if (wep != null && Random.Int(2) == 0){
				ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(thrownEnchants));
				enchants.removeAll(Arrays.asList(toIgnore));
				if (!com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrownAxeFuncs.isAxeThrown( wep )){
					enchants.remove( Draven.class );
				}
				if (!enchants.isEmpty()){
					return (Enchantment) Reflection.newInstance(Random.element(enchants));
				}
			}
			Enchantment ench = random( toIgnore );
			//登神长阶仅限近战武器；投掷物抽到则排除后重抽（保留夜刃等其它附魔）
			if (ench instanceof Ascension){
				Class<? extends Enchantment>[] ignores = Arrays.copyOf(toIgnore, toIgnore.length + 1);
				ignores[toIgnore.length] = Ascension.class;
				ench = random( ignores );
			}
			return ench;
		}

		//投掷物随机诅咒：50% 概率从投掷物专属诅咒池抽，否则走通用诅咒池
		@SuppressWarnings("unchecked")
		public static Enchantment randomThrownCurse( Weapon wep, Class<? extends Enchantment> ... toIgnore ) {
			//炸弹弩（2026-11-22）：只允许滑溜诅咒
			if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BombCrossbow){
				return new Slippery();
			}
			if (wep != null && Random.Int(2) == 0){
				ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(thrownCurses));
				enchants.removeAll(Arrays.asList(toIgnore));
				if (!enchants.isEmpty()){
					return (Enchantment) Reflection.newInstance(Random.element(enchants));
				}
			}
			return randomCurseFor( wep, toIgnore );
		}

	}
}
