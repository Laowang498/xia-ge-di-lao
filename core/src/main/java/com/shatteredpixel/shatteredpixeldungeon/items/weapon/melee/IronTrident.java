/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 铁三叉戟：2 阶近战武器（可投掷）。
 * 基础伤害 3~10、力量需求 13；每级 +1 最小 / +2 最大，首次升级 -1 力量需求。
 *
 * 特性：
 *   - [三个尖刺]：对"无防御"的敌人（本次攻击判定护甲减免为 0，与成长之矛同判定）+10% 伤害，
 *     每级再 +5%。
 *   - 远程投掷较为精准（走原版投掷武器精准系数：贴身×0.5、远距×1.5），近战则反之（ACC 0.8）。
 *   - 这件武器不会损坏：投掷后本体落在落点地面（可拾取，不损毁、不黏附敌人）。
 *
 * 升级套件金化 → 金三叉戟：伤害 +2~3（直接加到面板、不额外显示），
 *   升级曲线变为每级 +1 最小 / +3 最大（同样不显示）；
 *   追加：近战/远程命中无防御的敌人有 50% 概率施加流血 3 回合（切割出血）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class IronTrident extends MeleeWeapon {

	{
		image = ItemSpriteSheet.IRON_TRIDENT;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 2;

		ACC = 0.8f; //投掷较精准，近战则反之（-20%）
	}

	//金三叉戟形态（升级套件强化，仅模型/面板数值改变 + 解锁流血效果）
	public boolean golden = false;

	//铁三叉戟是"可近战可投掷"的混合主手武器：
	//默认动作固定为投掷，使它能够放入快捷栏（QuickSlotButton 以 defaultAction()!=null 判定可放入），
	//并让快捷栏/背包点击时直接进入投掷瞄准；近战（主手点击敌人）不依赖 defaultAction，二者互不影响。
	//（不沿用 MeleeWeapon 的默认动作：武技按钮走 actions()，快捷栏默认动作保持投掷；
	//  避免在"急速装备"天赋下把默认动作变成武技。）
	@Override
	public String defaultAction() {
		return AC_THROW;
	}

	//盘龙决口径：近战+投掷混合武器，不属于纯近战
	@Override
	public boolean isPureMelee(){
		return false;
	}

	//装备在主手时也能直接投掷：先把手上的本体收回背包（不额外消耗回合，投掷流程本身会消耗），
	//否则投掷结算时从背包 detach 取不到本体，会"白扣一回合却投不出去"。
	@Override
	public void doThrow( Hero hero ) {
		if ( isEquipped( hero ) ) {
			//诅咒武器无法从手上取下（与原版装备规则一致）
			if ( cursed && hero.buff( MagicImmune.class ) == null ) {
				GLog.w( Messages.get( EquipableItem.class, "unequip_cursed" ) );
				return;
			}
			boolean second = hero.belongings.secondWep == this;
			if ( second ) {
				hero.belongings.secondWep = null;
			} else {
				hero.belongings.weapon = null;
			}
			if ( !collect( hero.belongings.backpack ) ) {
				//背包已满：还原装备状态并中止（不消耗回合）
				if ( second ) {
					hero.belongings.secondWep = this;
				} else {
					hero.belongings.weapon = this;
				}
				GLog.w( Messages.get( this, "throw_full" ) );
				return;
			}
			updateQuickslot();
		}
		super.doThrow( hero );
	}

	//对无防御敌人的基础加成与每级成长
	public static final float NO_DEFENSE_BASE = 0.10f;
	public static final float NO_DEFENSE_PER_LEVEL = 0.05f;

	//金化后：命中无防御敌人的流血概率与回合数
	public static final float BLEED_CHANCE = 0.50f;
	public static final float BLEED_TURNS = 3f;

	//本次攻击是否判定为"无防御"（由 Char.attack 置位，proc 结算后复位；只影响当次攻击）
	public boolean pendingNoDefense = false;

	@Override
	public int min( int lvl ) {
		//金化直接 +2（不额外显示）
		return (golden ? 5 : 3) + lvl;
	}

	@Override
	public int max( int lvl ) {
		//金化直接 +3，且升级曲线改为每级 +3（不额外显示）
		return (golden ? 13 : 10) + (golden ? 3 : 2) * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//13，首次升级 -1
		int req = 13 - (lvl >= 1 ? 1 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	//武技：原版Spear类「刺退」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(9+2*lvl) damage, roughly +83% base damage, +80% scaling
		int dmgBoost = augment.damageFactor(9 + Math.round(2f*buffedLvl()));
		Spear.spikeAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 9 + Math.round(2f*buffedLvl()) : 9;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 9 + Math.round(2f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	/** 当前对无防御敌人的伤害倍率（1 + 10% + 5%/级）。 */
	public float noDefenseMultiplier(){
		return 1f + NO_DEFENSE_BASE + NO_DEFENSE_PER_LEVEL * Math.max(0, level());
	}

	/** 当前攻击者是否在使用铁三叉戟（含投掷副本）；供 Char.attack 的无防御判定使用。 */
	public static IronTrident attackingTrident( Hero hero ){
		if (hero == null) return null;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep instanceof IronTrident){
			return (IronTrident) wep;
		}
		if (wep instanceof Thrown && ((Thrown) wep).trident != null){
			return ((Thrown) wep).trident;
		}
		return null;
	}

	//金三叉戟名称（保留附魔前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	/**
	 * 三个尖刺：命中"无防御"的敌人时有 50%（金三叉戟）概率施加流血 3 回合。
	 * 近战与投掷共用（投掷副本的 proc 会回调到这里）。
	 */
	public int onTridentHit( Char attacker, Char defender, int damage ){
		boolean noDefense = pendingNoDefense;
		pendingNoDefense = false;

		if (noDefense && golden && attacker == Dungeon.hero
				&& defender != null && defender.isAlive()
				&& attacker.alignment != defender.alignment
				&& Random.Float() < BLEED_CHANCE){
			BloodCutBuff bleed = Buff.affect( defender, BloodCutBuff.class );
			//免疫/阶段转换中的BOSS会拒绝附加buff（返回实例 target 为 null），跳过防NPE
			if (bleed != null && bleed.target != null){
				bleed.setLeft( BLEED_TURNS );
			}
		}
		return damage;
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		return onTridentHit( attacker, defender, damage );
	}

	//信息栏：速度/精准行 + 无防御增伤行（数值随等级）+ 金化新增效果
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n" + Messages.get(this, "no_defense_desc", Math.round((noDefenseMultiplier() - 1f) * 100f));
		} else {
			info += "\n" + Messages.get(this, "typical_no_defense_desc",
					Math.round(NO_DEFENSE_BASE * 100f));
		}
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	//===== 投掷：命中结算走原版投掷管线，本体落在落点地面 =====

	@Override
	protected void onThrow( int cell ) {
		Char enemy = Actor.findChar( cell );
		if (enemy != null && enemy != curUser && curUser != null && enemy.alignment != curUser.alignment){
			//命中敌人：用内部投掷副本走 Hero.shoot（命中判定/伤害/附魔/投掷类天赋），随后本体落地
			curUser.shoot( enemy, new Thrown( this ) );
		}
		//本体落在落点（不损坏、可拾取；与"这件武器不会损坏"一致）
		super.onThrow( cell );
	}

	/**
	 * 铁三叉戟的投掷副本：仅用于触发一次投掷攻击（spawnedForEffect，不落地、不参与背包/耐久）。
	 * 等级/附魔/打磨与本体一致，伤害直接复用本体 damageRoll。
	 */
	public static class Thrown extends MissileWeapon {

		public IronTrident trident;

		{
			image = ItemSpriteSheet.IRON_TRIDENT;
			spawnedForEffect = true;
			stackable = false;
			levelKnown = true;
			cursedKnown = true;
		}

		public Thrown(){
			this( null );
		}

		public Thrown( IronTrident trident ){
			this.trident = trident;
			if (trident != null){
				level( trident.level() );
				enchantment = trident.enchantment;
				masteryPotionBonus = trident.masteryPotionBonus;
			}
		}

		@Override
		public int defaultQuantity(){
			return 1;
		}

		@Override
		public int STRReq( int lvl ){
			return trident != null ? trident.STRReq( lvl ) : super.STRReq( lvl );
		}

		//投掷伤害与近战完全一致（含等级成长、力量加成与金化加成）
		@Override
		public int damageRoll( Char owner ) {
			return trident != null ? trident.damageRoll( owner ) : super.damageRoll( owner );
		}

		@Override
		public int proc( Char attacker, Char defender, int damage ) {
			//先走完整投掷管线（附魔/投掷类天赋等），再结算本体的"三个尖刺"效果
			damage = super.proc( attacker, defender, damage );
			if (trident != null){
				damage = trident.onTridentHit( attacker, defender, damage );
			}
			return damage;
		}

		@Override
		public String name(){
			return trident != null ? trident.name() : super.name();
		}

		@Override
		public Item random(){
			return this;
		}
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金三叉戟形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_TRIDENT;
		}
	}
}