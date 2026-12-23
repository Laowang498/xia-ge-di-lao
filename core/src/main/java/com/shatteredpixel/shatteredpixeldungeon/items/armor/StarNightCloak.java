/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 星夜斗篷：4阶护甲（小魔法斗篷吸满3根法杖后经炼金釜15能量转化而来；不会掉落）。
 * - 抵挡 0~7（每级 +3 最大、每 2 级 +1 最小），力量需求 14（首次-1，每 3 级再-1，下限 11）
 * - 穿着时提升魔法伤害：1~2 起步（每 2 级 +1 最大、每 3 级 +1 最小）
 * - 百分比充能（0~100，物品栏显示 N%）：每 4 回合 +2%（持有充能 buff 时 +3%）
 * - 主动技【星光之力】（充能满才可释放，释放清空充能）：3 回合内受到伤害时，
 *   恢复实际伤害 25% 的血，并朝敌人发射一枚魔法飞弹造成 3+lvl ~ 7+2×lvl 点魔法伤害
 */
package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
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

public class StarNightCloak extends Armor implements MagicBoostFuncs.MagicDamageBonusProvider {

	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;
	/** 充能速率：每 CHARGE_TURNS 回合恢复 CHARGE_GAIN 点（持有充能 buff 时为 CHARGE_GAIN_BUFF） */
	public static final int CHARGE_TURNS = 4;
	public static final int CHARGE_GAIN = 2;
	public static final int CHARGE_GAIN_BUFF = 3;

	/** 当前充能（0~100，整数值显示；小数累积在 chargePartial） */
	public int chargePct = 0;
	public float chargePartial = 0f;

	{
		image = ItemSpriteSheet.STAR_NIGHT_CLOAK;
	}

	public StarNightCloak() {
		super( 4 );
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	// ==================== 面板数值 ====================

	@Override
	public int DRMax( int lvl ) {
		return 7 + 3 * lvl;   //每级 +3 最大抵挡
	}

	@Override
	public int DRMin( int lvl ) {
		return Math.max( 0, lvl ) / 2;   //每 2 级 +1 最小抵挡
	}

	@Override
	public int STRReq( int lvl ) {
		//首次-1，每 3 级再-1，下限 11；肌肉记忆合剂在原有下限之上再 -2
		if (lvl <= 0) return applyMasteryPotion( 14 );
		return applyMasteryPotion( Math.max( 11, 14 - 1 - Math.max( 0, lvl ) / 3 ) );
	}

	// ==================== 魔法伤害提升 ====================

	public static int magicBonusMin( int lvl ){
		return 1 + Math.max( 0, lvl ) / 3;    //基础 1，每 3 级 +1 最小
	}

	public static int magicBonusMax( int lvl ){
		return 2 + Math.max( 0, lvl ) / 2;    //基础 2，每 2 级 +1 最大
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
		return Pricing.unified( this, tier, 1.5f );
	}

	// ==================== 百分比充能 ====================

	/** 由 MagicCloakCharger 每回合调用：每 4 回合 +2%（有充能 buff 时 +3%） */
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

	// ==================== 主动技：星光之力 ====================

	private static final String AC_RELEASE = "RELEASE";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//仅装备中、充能满、窗口未开启时提供「释放星光之力」
		if (isEquipped( hero )
				&& chargePct >= MAX_CHARGE
				&& hero.buff( StarlightWindow.class ) == null){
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
			if (chargePct < MAX_CHARGE || hero.buff( StarlightWindow.class ) != null){
				return;
			}
			chargePct = 0;
			chargePartial = 0f;
			Buff.affect( hero, StarlightWindow.class, 3f );
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			GLog.p( Messages.get( this, "release_ok" ) );
			updateQuickslot();
			hero.spendAndNext( 1f );
		}
	}

	/** 星光之力窗口：3 回合内受到伤害 → 恢复实际伤害 25% 的血 + 朝敌人发射一枚魔法飞弹 */
	public static class StarlightWindow extends FlavourBuff {
		{
			announced = false;
		}
	}

	/**
	 * 英雄受伤钩子（由 Hero.damage 在算出 effectiveDamage 后调用）。
	 * 窗口内每次受伤都触发：回血 25%（四舍五入，上限 HT）+ 1 枚反击飞弹。
	 */
	public static void onHeroTookDamage( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0) return;
		if (hero.buff( StarlightWindow.class ) == null) return;
		if (hero.belongings == null || !(hero.belongings.armor instanceof StarNightCloak)) return;
		StarNightCloak cloak = (StarNightCloak) hero.belongings.armor;

		//回血：实际伤害的 25%（与项目其它治疗统一：被"濒死反击"护盾阻断时跳过）
		int heal = Math.round( dmg * 0.25f );
		if (heal > 0 && hero.HP < hero.HT
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield.healingBlocked(hero)){
			//词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
			heal = Math.max(1, Math.round(heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
			heal = Math.min( heal, hero.HT - hero.HP );
			hero.HP += heal;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}

		//反击飞弹：目标 = 伤害来源单位（敌方优先），来源非单位时取最近可见敌人；无敌人只回血
		Char target = MagicBoostFuncs.pickCounterTarget( hero, src );
		if (target != null){
			int lvl = Math.max( 0, cloak.buffedLvl() );
			MagicBoostFuncs.fireCloakBolt( hero, target, 3 + lvl, 7 + 2 * lvl );
		}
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
