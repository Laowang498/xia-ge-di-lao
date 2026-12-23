/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宇宙斗篷：5阶护甲（星夜斗篷经「升级套件」转化而来；不会掉落）。
 * - 抵挡 4~10（每级 最大+5、最小+1），力量需求 17（首次-1，每 2 级再-1，下限 13）
 * - 穿着时提升魔法伤害：2~5 起步（每 2 级 +1 最大、每 3 级 +1 最小）
 * - 百分比充能（0~100，物品栏显示 N%）：每 7 回合 +1%（持有充能 buff 时 +3%）
 * - 主动技【星光之力】（充能满才可释放，释放清空充能）：下回合起 3 回合无敌；
 *   无敌持续期间你造成的魔法伤害 → 回复 100% 实际伤害的血，并从左右各发射一枚
 *   魔法飞弹（3+lvl ~ 5+2×lvl 点魔法伤害）。
 * 防连锁：斗篷飞弹使用专属伤害源标记（MagicBoostFuncs.CloakBolt），不再触发本窗口效果。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicCloakCharger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class CosmicCloak extends Armor implements MagicBoostFuncs.MagicDamageBonusProvider {

	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;
	/** 充能速率：每 CHARGE_TURNS 回合恢复 CHARGE_GAIN 点（持有充能 buff 时为 CHARGE_GAIN_BUFF） */
	public static final int CHARGE_TURNS = 7;
	public static final int CHARGE_GAIN = 1;
	public static final int CHARGE_GAIN_BUFF = 3;

	/** 当前充能（0~100，整数值显示；小数累积在 chargePartial） */
	public int chargePct = 0;
	public float chargePartial = 0f;

	{
		image = ItemSpriteSheet.COSMIC_CLOAK;
	}

	public CosmicCloak() {
		super( 5 );
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	// ==================== 面板数值 ====================

	@Override
	public int DRMax( int lvl ) {
		return 10 + 5 * lvl;   //每级 +5 最大抵挡
	}

	@Override
	public int DRMin( int lvl ) {
		return 4 + Math.max( 0, lvl );   //基础 4，每级 +1 最小抵挡
	}

	@Override
	public int STRReq( int lvl ) {
		//首次-1，每 2 级再-1，下限 13；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 17 : Math.max( 13, 17 - 1 - Math.max( 0, lvl ) / 2 ) );
	}

	// ==================== 魔法伤害提升 ====================

	public static int magicBonusMin( int lvl ){
		return 2 + Math.max( 0, lvl ) / 3;    //基础 2，每 3 级 +1 最小
	}

	public static int magicBonusMax( int lvl ){
		return 5 + Math.max( 0, lvl ) / 2;    //基础 5，每 2 级 +1 最大
	}

	@Override
	public int magicBonusMin(){
		return magicBonusMin( buffedLvl() );
	}

	@Override
	public int magicBonusMax(){
		return magicBonusMax( buffedLvl() );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 2.0f );
	}

	// ==================== 百分比充能 ====================

	/** 由 MagicCloakCharger 每回合调用：每 7 回合 +1%（有充能 buff 时 +3%） */
	public void tickCharge( Hero hero ){
		if (chargePct >= MAX_CHARGE) return;
		boolean recharging = hero.buff( Recharging.class ) != null || hero.buff( ArtifactRecharge.class ) != null;
		chargePartial += (recharging ? CHARGE_GAIN_BUFF : CHARGE_GAIN) / (float)CHARGE_TURNS;
		while (chargePartial >= 1f && chargePct < MAX_CHARGE){
			chargePartial -= 1f;
			chargePct++;
		}
		if (chargePct >= MAX_CHARGE){
			chargePct = MAX_CHARGE;
			chargePartial = 0f;
		}
		updateQuickslot();
	}

	//物品格角标：护甲自身充能进度（英雄甲时与主动技充能并存显示，见 Armor.status()）
	@Override
	protected String ownStatus() {
		if (!isIdentified()) return super.ownStatus();
		return chargePct + "%";
	}

	// ==================== 主动技：星光之力（下回合起 3 回合无敌） ====================

	private static final String AC_RELEASE = "RELEASE";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )
				&& chargePct >= MAX_CHARGE
				&& hero.buff( CosmicWindow.class ) == null
				&& hero.buff( CosmicArming.class ) == null){
			actions.add( AC_RELEASE );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_RELEASE )) {
			curUser = hero;
			if (!isEquipped( hero )) {
				GLog.w( Messages.get( this, "need_equip" ) );
				return;
			}
			if (chargePct < MAX_CHARGE
					|| hero.buff( CosmicWindow.class ) != null
					|| hero.buff( CosmicArming.class ) != null){
				return;
			}
			chargePct = 0;
			chargePartial = 0f;
			//下回合起：3 回合无敌 + 宇宙斗篷窗口（用原版无敌 BUFF，不新增）
			Buff.affect( hero, CosmicArming.class, 1f );
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			GLog.p( Messages.get( this, "release_ok" ) );
			updateQuickslot();
			hero.spendAndNext( 1f );
		}
	}

	/** 引爆前的待机（1 回合）：到点后挂无敌与窗口 */
	public static class CosmicArming extends FlavourBuff {
		{
			announced = false;
		}

		@Override
		public boolean act() {
			if (target instanceof Hero){
				Hero hero = (Hero) target;
				Buff.affect( hero, Invulnerability.class, 3f );
				Buff.affect( hero, CosmicWindow.class, 3f );
				GLog.p( Messages.get( CosmicCloak.class, "invuln_start" ) );
			}
			detach();
			return true;
		}
	}

	/** 宇宙斗篷窗口（= 无敌持续期间）：英雄造成魔法伤害 → 回血 100% + 左右各 1 枚飞弹 */
	public static class CosmicWindow extends FlavourBuff {
		{
			announced = false;
		}
	}

	/**
	 * 英雄造成魔法伤害（敌人实际掉血）钩子：由 Char.damage 扣血后经 MagicBoostFuncs 转发。
	 * 回血 = 实际伤害 100%（上限 HT）；左右各发射 1 枚魔法飞弹（3+lvl ~ 5+2×lvl）。
	 */
	public static void onHeroDealtActualMagic( Hero hero, Char victim, int actual, Object src ){
		if (hero == null || victim == null || actual <= 0) return;
		if (hero.buff( CosmicWindow.class ) == null) return;
		if (hero.belongings == null || !(hero.belongings.armor instanceof CosmicCloak)) return;
		if (!MagicBoostFuncs.isHeroMagicDamage( src )) return;

		CosmicCloak cloak = (CosmicCloak) hero.belongings.armor;

		//回血：实际魔法伤害的 100%（与项目其它治疗统一：被"濒死反击"护盾阻断时跳过）
		if (hero.HP < hero.HT
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield.healingBlocked(hero)){
			int heal = Math.min( actual, hero.HT - hero.HP );
			if (heal > 0){
				//词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
				heal = Math.max(1, Math.round(heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
				heal = Math.min( heal, hero.HT - hero.HP );
				hero.HP += heal;
				if (hero.sprite != null){
					hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}

		//左右各 1 枚魔法飞弹（各自独立伤害 roll）
		int lvl = Math.max( 0, cloak.buffedLvl() );
		MagicBoostFuncs.fireCloakBolt( hero, victim, 3 + lvl, 5 + 2 * lvl );
		MagicBoostFuncs.fireCloakBolt( hero, victim, 3 + lvl, 5 + 2 * lvl );
	}

	// ==================== 装备挂载（充能计时） ====================

	@Override
	public boolean doEquip( Hero hero ) {
		if (super.doEquip( hero )){
			Buff.affect( hero, MagicCloakCharger.class );
			return true;
		}
		return false;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )){
			MagicCloakCharger charger = hero.buff( MagicCloakCharger.class );
			if (charger != null) charger.detach();
			return true;
		}
		return false;
	}

	// ==================== 描述 ====================

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				magicBonusMin( buffedLvl() ), magicBonusMax( buffedLvl() ) );
		info += "\n" + Messages.get( this, "charge_rule", CHARGE_GAIN, CHARGE_TURNS, CHARGE_GAIN_BUFF );
		return info;
	}

	// ==================== 持久化 ====================

	private static final String CHARGE_PCT = "charge_pct";
	private static final String CHARGE_PARTIAL = "charge_partial";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHARGE_PCT, chargePct );
		bundle.put( CHARGE_PARTIAL, chargePartial );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chargePct = Math.max( 0, Math.min( MAX_CHARGE, bundle.getInt( CHARGE_PCT ) ) );
		chargePartial = bundle.getFloat( CHARGE_PARTIAL );
	}
}
