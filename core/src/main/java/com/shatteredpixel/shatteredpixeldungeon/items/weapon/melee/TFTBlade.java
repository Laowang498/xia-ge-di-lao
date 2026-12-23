/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 投击者之刃（3阶近战·2026-11-03）：
 *  - 数值：0级 1~11 / 13力；每级+1最大伤害（最小伤害恒为1）；
 *    力量需求首次升级-1、此后每2级-1（下限10）。
 *  - 金币：攻击命中非召唤物时 2%+1.5%×等级 概率（封顶10%）掉落 10+5×等级 ~ 35+10×等级 金币；
 *    只统计该武器自身特效生成的金币（掉落时立即累计，随存档持久化）。
 *  - 攻速：每累计100金币提高10%攻速，上限600%（速度倍率最高7.0）。
 *  - 词条附伤结算比例：该武器所带火/毒/诅咒附伤固定按 50% 结算，不随等级提升
 *    （见 Weapon.affixDamageSettle；不影响自身金币掉落，也不影响附魔触发）。
 *  - 武术家武技：潜行突击（同匕首：传送至5格内目标格+隐身2+强化等级回合）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class TFTBlade extends MeleeWeapon {

	{
		image = ItemSpriteSheet.TFT_BLADE;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;

		tier = 3;
	}

	public static final int GOLD_MIN_BASE = 10;             //金币掉落最小值（0级）
	public static final int GOLD_MAX_BASE = 35;             //金币掉落最大值（0级）
	public static final float COIN_CHANCE_BASE = 0.02f;     //金币掉落基础概率2%
	public static final float COIN_CHANCE_PER_LVL = 0.015f; //每级+1.5%
	public static final float COIN_CHANCE_CAP = 0.10f;      //概率封顶10%
	public static final float AFFIX_SETTLE_BASE = 0.50f;    //词条附伤结算比例固定50%（不随等级提升）
	public static final float SPEED_PER_100_GOLD = 0.10f;   //每100金币+10%攻速
	public static final int MAX_STACKS = 60;                //攻速上限600%

	/** 该武器自身特效生成的金币累计（驱动攻速，随存档持久化）。 */
	public int goldGained = 0;

	private static final String GOLD_GAINED = "gold_gained";

	@Override
	public int min( int lvl ) {
		return 1;                                       //最小伤害恒为1
	}

	@Override
	public int max( int lvl ) {
		return 11 + Math.max(0, lvl);                   //每级+1最大伤害
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 13;
		if (lvl >= 1) req -= 1 + lvl / 2;               //首次升级-1，此后每2级-1
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	/** 金币掉落概率：2% + 1.5%×等级，封顶10%。 */
	public static float coinChanceForLevel( int lvl ) {
		return Math.min( COIN_CHANCE_CAP, COIN_CHANCE_BASE + COIN_CHANCE_PER_LVL * Math.max(0, lvl) );
	}

	public float coinChance() {
		return coinChanceForLevel( level() );
	}

	/** 词条附伤结算比例：固定50%，不随等级提升（供 Weapon.affixDamageSettle 钩子调用）。 */
	public static float affixSettleForLevel( int lvl ) {
		return AFFIX_SETTLE_BASE;
	}

	@Override
	public float affixDamageSettle() {
		return affixSettleForLevel( level() );
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		if (attacker == null || defender == null || !defender.isAlive()) return damage;
		if (attacker != Dungeon.hero) return damage;                    //仅英雄本人攻击触发
		if (defender.alignment == attacker.alignment) return damage;    //敌对目标
		if (SummonRingFuncs.isSummon( defender )) return damage;        //非召唤物

		if (Random.Float() < coinChance()) {
			int lvl = Math.max(0, level());
			int gold = Random.IntRange( GOLD_MIN_BASE + 5 * lvl, GOLD_MAX_BASE + 10 * lvl );
			Dungeon.level.drop( new Gold( gold ), defender.pos ).sprite.drop();
			goldGained += gold;     //只统计自己生成的金币（掉落时立即累计）
		}
		return damage;
	}

	/** 当前攻速倍率加成：1 + 10%×min(60, 累计金币/100)，最高7.0（+600%）。 */
	public float speedBonus() {
		return 1f + SPEED_PER_100_GOLD * Math.min( MAX_STACKS, goldGained / 100 );
	}

	@Override
	protected float speedMultiplier( Char owner ) {
		float multi = super.speedMultiplier( owner );
		multi *= speedBonus();
		return multi;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLD_GAINED, goldGained );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		goldGained = bundle.getInt( GOLD_GAINED );
	}

	@Override
	public String statsInfo() {
		int lvl = Math.max(0, level());
		String info = Messages.get( this, "stats_desc",
				Math.round( coinChance() * 100f ),
				GOLD_MIN_BASE + 5 * lvl,
				GOLD_MAX_BASE + 10 * lvl,
				Math.round( affixDamageSettle() * 100f ) );
		//动态行：金币累计与当前攻速（带参数 → 字面百分号写 %%）
		info += "\n" + Messages.get( this, "stats_speed",
				goldGained,
				Math.round( (speedBonus() - 1f) * 100f ) );
		return info;
	}

	// ==================== 武术家武技：潜行突击（同匕首） ====================

	@Override
	public String targetingPrompt() {
		return Messages.get( this, "prompt" );
	}

	public boolean useTargeting() {
		return false;
	}

	@Override
	protected void duelistAbility( Hero hero, Integer target ) {
		Dagger.sneakAbility( hero, target, 5, 2 + buffedLvl(), this );
	}

	@Override
	public String abilityInfo() {
		if (levelKnown) {
			return Messages.get( this, "ability_desc", 2 + buffedLvl() );
		} else {
			return Messages.get( this, "typical_ability_desc", 2 );
		}
	}

	@Override
	public String upgradeAbilityStat( int level ) {
		return Integer.toString( 2 + level );
	}
}
