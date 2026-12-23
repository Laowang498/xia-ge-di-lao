/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 精灵长矛：3 阶近战武器（可投掷）。
 * 基础伤害 2~11、力量需求 14；每级 +1 最小 / +3 最大，首次升级 -1 力量需求，其后每 3 级 -1（下限 10）。
 *
 * 特性：
 *   - 既可以近战（主手点击敌人）也可以扔出（点击快捷栏/背包进入投掷瞄准）；
 *     默认动作固定为投掷，使其可放入快捷栏（QuickSlotButton 以 defaultAction()!=null 判定）。
 *   - 远程投掷较为精准（走原版投掷武器距离系数：贴身×0.5、远距×1.5），近战则反之（ACC 0.8）。
 *   - 这件武器不会损坏：投掷后本体落在落点地面（可拾取、不损毁、不黏附敌人）。
 *   - [森林之力]：英雄自身处于高草中时，近战/投掷命中额外造成 3 ~ (5+2×等级) 点物理伤害。
 *
 * 使用【升级套件】可升级为【神树长矛】：基础伤害 3~14，
 *   [森林之力] 强化为 3 ~ (5+3×等级)；
 *   追加 [植物侵染]：英雄本人触发植物后，该武器下一次命中敌人附加
 *   min(8%, 3%+0.5%×等级) 最大生命值的魔法伤害（对 BOSS 减半）。
 *
 * 参考范式：IronTrident（近战+投掷+可进快捷栏）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SpiritSpear extends MeleeWeapon {

	{
		image = ItemSpriteSheet.SPIRIT_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 3;

		ACC = 0.8f; //投掷较精准，近战则反之（-20%）
	}

	//神树长矛形态（升级套件升级，仅模型/数值/解锁新被动）
	public boolean upgraded = false;

	//[植物侵染]：英雄触发植物后待发（仅 upgraded 有效），命中敌人一次后消耗
	public boolean plantCharge = false;

	//[森林之力]：草丛额外伤害基础值与每级成长上限
	public static final int GRASS_MIN = 3;
	public static final int GRASS_MAX_BASE = 5;
	public static final int GRASS_LVL_BASE = 2;   //精灵长矛 每级 +0~2
	public static final int GRASS_LVL_TREE = 3;   //神树长矛 每级 +0~3

	//[植物侵染]：最大生命值百分比
	public static final float PLANT_BASE_PCT = 3f;
	public static final float PLANT_LVL_PCT = 0.5f;
	public static final float PLANT_PCT_CAP = 8f;
	public static final float PLANT_BOSS_FACTOR = 0.5f;

	//基础伤害：精灵长矛 2~11 / 神树长矛 3~14（每级 +1~3）
	@Override
	public int min( int lvl ) {
		return (upgraded ? 3 : 2) + lvl;
	}

	@Override
	public int max( int lvl ) {
		return (upgraded ? 14 : 11) + 3 * lvl;
	}

	//力量需求 14；首次升级 -1，每 3 级 -1（下限 10）
	@Override
	public int STRReq( int lvl ) {
		int l = Math.max(0, lvl);
		int req = 14 - (l >= 1 ? 1 : 0) - (l / 3);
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

	//当前等级下的草丛额外伤害上界（下界恒为 GRASS_MIN）
	public int grassMax( int lvl ) {
		int per = upgraded ? GRASS_LVL_TREE : GRASS_LVL_BASE;
		return GRASS_MAX_BASE + per * Math.max(0, lvl);
	}

	//[森林之力]本次命中抽取的草丛额外物理伤害
	public int grassBonus() {
		return Random.IntRange( GRASS_MIN, grassMax( level() ) );
	}

	//[植物侵染]当前百分比（3% + 0.5%/级，上限 8%）
	public float plantPct( int lvl ) {
		return Math.min( PLANT_PCT_CAP, PLANT_BASE_PCT + PLANT_LVL_PCT * Math.max(0, lvl) );
	}

	//百分比文案（整数省略小数位）
	public static String pctText( float pct ) {
		if (Math.abs(pct - Math.round(pct)) < 0.001f){
			return Integer.toString(Math.round(pct));
		}
		return String.format(java.util.Locale.ENGLISH, "%.1f", pct);
	}

	//神树长矛名称
	@Override
	public String name() {
		if (upgraded) {
			String base = Messages.get(this, "name_tree");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	//精灵长矛是"可近战可投掷"的混合主手武器：
	//默认动作固定为投掷，使它能够放入快捷栏（QuickSlotButton 以 defaultAction()!=null 判定可放入），
	//并让快捷栏/背包点击时直接进入投掷瞄准；近战（主手点击敌人）不依赖 defaultAction，二者互不影响。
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

	//===== 命中结算（近战与投掷共用）=====

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		return onSpearHit( attacker, defender, damage );
	}

	/**
	 * [森林之力]：英雄自身处于高草中时，命中额外造成物理伤害。
	 * [植物侵染]（仅神树长矛）：待发状态下命中敌人附加目标最大生命值百分比的魔法伤害，命中一次消耗。
	 */
	public int onSpearHit( Char attacker, Char defender, int damage ) {

		if (defender == null || !defender.isAlive() || attacker == null
				|| defender.alignment == attacker.alignment){
			return damage;
		}

		//[森林之力]：自身所在格为高草
		if (attacker instanceof Hero && Dungeon.level != null
				&& attacker.pos >= 0 && attacker.pos < Dungeon.level.map.length
				&& Dungeon.level.map[attacker.pos] == Terrain.HIGH_GRASS){
			int extra = grassBonus();
			if (extra > 0){
				defender.damageFromPhysicalAttack( extra, this );
				if (defender.sprite != null){
					com.watabou.noosa.particles.Emitter e = defender.sprite.emitter();
					if (e != null) e.burst( LeafParticle.GENERAL, 5 );
				}
			}
		}

		//[植物侵染]：神树长矛待发状态
		if (upgraded && plantCharge){
			plantCharge = false;
			updateQuickslot();

			float pct = plantPct( level() );
			if (Char.hasProp(defender, Char.Property.BOSS)){
				pct *= PLANT_BOSS_FACTOR;
			}
			int magic = Math.max( 1, Math.round( defender.HT * pct / 100f ) );
			defender.damage( magic, new PlantInfectionMagic() );
			if (defender.sprite != null){
				com.watabou.noosa.particles.Emitter e = defender.sprite.emitter();
				if (e != null) e.burst( SparkParticle.FACTORY, 8 );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC );
		}

		return damage;
	}

	//英雄本人触发植物（踩踏/触碰）时，为其装备中的神树长矛充能
	public static void onHeroActivatedPlant( Hero hero ) {
		if (hero == null){
			return;
		}
		SpiritSpear spear = null;
		if (hero.belongings.weapon instanceof SpiritSpear){
			spear = (SpiritSpear) hero.belongings.weapon;
		} else if (hero.belongings.secondWep instanceof SpiritSpear){
			spear = (SpiritSpear) hero.belongings.secondWep;
		}
		if (spear != null && spear.upgraded && !spear.plantCharge){
			spear.plantCharge = true;
			Item.updateQuickslot();
		}
	}

	//===== 投掷：命中结算走原版投掷管线，本体落在落点地面 =====

	@Override
	protected void onThrow( int cell ) {
		Char enemy = Actor.findChar( cell );
		if (enemy != null && enemy != curUser && curUser != null && enemy.alignment != curUser.alignment){
			//命中敌人：用内部投掷副本走 Hero.shoot（命中判定/伤害/附魔/投掷类天赋），随后本体落地
			curUser.shoot( enemy, new Thrown( this ) );
		}
		//本体落在落点（不损坏、可拾取）
		super.onThrow( cell );
	}

	/**
	 * 精灵长矛的投掷副本：仅用于触发一次投掷攻击（spawnedForEffect，不落地、不参与背包/耐久）。
	 * 等级/附魔/打磨与本体一致，伤害与被动结算复用本体。
	 */
	public static class Thrown extends MissileWeapon {

		public SpiritSpear spear;

		{
			image = ItemSpriteSheet.SPIRIT_SPEAR;
			spawnedForEffect = true;
			stackable = false;
			levelKnown = true;
			cursedKnown = true;
		}

		public Thrown(){
			this( null );
		}

		public Thrown( SpiritSpear spear ){
			this.spear = spear;
			if (spear != null){
				level( spear.level() );
				enchantment = spear.enchantment;
				masteryPotionBonus = spear.masteryPotionBonus;
				image = spear.upgraded ? ItemSpriteSheet.TREE_SPEAR : ItemSpriteSheet.SPIRIT_SPEAR;
			}
		}

		@Override
		public int defaultQuantity(){
			return 1;
		}

		@Override
		public int STRReq( int lvl ){
			return spear != null ? spear.STRReq( lvl ) : super.STRReq( lvl );
		}

		//投掷伤害与近战完全一致（含等级成长与形态加成）
		@Override
		public int damageRoll( Char owner ) {
			return spear != null ? spear.damageRoll( owner ) : super.damageRoll( owner );
		}

		@Override
		public int proc( Char attacker, Char defender, int damage ) {
			//先走完整投掷管线（附魔/投掷类天赋等），再结算本体的被动
			damage = super.proc( attacker, defender, damage );
			if (spear != null){
				damage = spear.onSpearHit( attacker, defender, damage );
			}
			return damage;
		}

		@Override
		public String name(){
			return spear != null ? spear.name() : super.name();
		}

		@Override
		public Item random(){
			return this;
		}
	}

	/** [植物侵染] 魔法伤害标记类（注册于 AntiMagic.RESISTS，使飘字/减免/珠光护手口径一致）。 */
	public static class PlantInfectionMagic{}

	//说明栏：基础描述 + [森林之力] 动态数值（+ 神树长矛的 [植物侵染]）
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n" + Messages.get(this, "grass_desc", GRASS_MIN, grassMax( level() ));
		} else {
			info += "\n" + Messages.get(this, "typical_grass_desc", GRASS_MIN, GRASS_MAX_BASE);
		}
		if (upgraded){
			if (isIdentified()){
				info += "\n" + Messages.get(this, "plant_desc", pctText( plantPct( level() ) ));
			} else {
				info += "\n" + Messages.get(this, "typical_plant_desc", pctText( PLANT_BASE_PCT ));
			}
			//待发状态提示
			if (plantCharge){
				info += "\n" + Messages.get(this, "plant_ready");
			}
		}
		return info;
	}

	private static final String UPGRADED = "upgraded";
	private static final String PLANT_CHARGE = "plant_charge";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( UPGRADED, upgraded );
		bundle.put( PLANT_CHARGE, plantCharge );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		upgraded = bundle.getBoolean( UPGRADED );
		plantCharge = bundle.getBoolean( PLANT_CHARGE );
		if (upgraded){
			image = ItemSpriteSheet.TREE_SPEAR;
		}
	}
}
