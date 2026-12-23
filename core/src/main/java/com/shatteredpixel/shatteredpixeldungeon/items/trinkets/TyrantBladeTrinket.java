/*
 * 虾哥地牢 · 暴君之刃（饰品，2026-11-20）
 *
 * 效果：
 *  - 提供 +10% 暴击率，每提升 1 级额外 +10%（0~3 级：10%/20%/30%/40%）；
 *  - 暴击率溢出的部分（超过 100%）按 1% : 1% 转化为暴击伤害；
 *  - 非暴击攻击伤害 -10%，每级再 -5%（0~3 级：-10%/-15%/-20%/-25%）；
 *  - 转化所得暴击伤害不受词条暴击倍数 50% 上限限制。
 *
 * 读取入口：
 *  - AffixStats.critChance：词条暴击率 + 本饰品加成，封顶 100%；
 *  - AffixStats.critMultiplier：词条暴击倍数封顶 50%，再叠加本饰品的溢出转化；
 *  - Char.attack：非暴击时乘以 nonCritDamageMultiplier()。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class TyrantBladeTrinket extends Trinket {

	/** 暴击率溢出阈值：超过 100% 的部分才转化为暴击伤害。 */
	public static final float CRIT_CAP = 1.00f;

	{
		image = ItemSpriteSheet.TYRANT_BLADE_TRINKET;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int lvl = buffedLvl();
		int chance = Math.round( (0.10f + 0.10f * Math.max(0, lvl)) * 100f );
		float overflow = overflowCritChance( currentCarrier() );
		int overflowPct = Math.round( overflow * 100f );
		int penalty = Math.round( (0.10f + 0.05f * Math.max(0, lvl)) * 100f );
		if (isIdentified()) {
			return fmt( "stats_desc", chance, overflowPct, penalty );
		} else {
			return fmt( "typical_stats_desc", chance, penalty );
		}
	}

	/** 手动替换 %n$d / %%，避免部分环境下列格式化失败后原样显示占位符。 */
	private String fmt( String key, int... values ){
		String s = Messages.get( this, key );
		for (int i = 0; i < values.length; i++){
			s = s.replace( "%" + (i + 1) + "$d", Integer.toString( values[i] ) );
		}
		return s.replace( "%%", "%" );
	}

	/** 当前生效等级；未携带返回 -1。 */
	public static int installedLevel() {
		return trinketLevel( TyrantBladeTrinket.class );
	}

	public static boolean installed() {
		return installedLevel() >= 0;
	}

	/** 本饰品提供的暴击率加成（0~0.40）。 */
	public static float critChanceBonus() {
		int lvl = installedLevel();
		return lvl < 0 ? 0f : 0.10f + 0.10f * lvl;
	}

	/**
	 * 溢出暴击率：本次攻击所有暴击率之和超过 100% 的部分。
	 * 仅对英雄攻击载体生效；怪物/BOSS 调用本方法返回 0。
	 */
	public static float overflowCritChance( Item attacking ) {
		if (installedLevel() < 0 || !appliesTo( attacking )) {
			return 0f;
		}
		float raw = LegendTalentFuncs.rawPlayerCritChance( attacking );
		return Math.max( 0f, raw - CRIT_CAP );
	}

	/** 非暴击攻击伤害倍率：1 - (10% + 5% × 等级)，0~3 级为 90%/85%/80%/75%。 */
	public static float nonCritDamageMultiplier() {
		int lvl = installedLevel();
		if (lvl < 0) {
			return 1f;
		}
		return Math.max( 0f, 1f - (0.10f + 0.05f * lvl) );
	}

	/** 本次调取是否属于英雄攻击载体（怪物武器不享受本饰品）。 */
	public static boolean appliesTo( Item attacking ) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) {
			return false;
		}
		if (attacking == null || attacking == hero.belongings.attackingWeapon()) {
			return true;
		}
		//英雄投掷物本体/子体、女猎手之箭：允许
		return attacking instanceof MissileWeapon
				|| attacking instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.SpiritArrow;
	}

	private static Item currentCarrier() {
		Hero hero = Dungeon.hero;
		return hero == null || hero.belongings == null ? null : hero.belongings.attackingWeapon();
	}
}
