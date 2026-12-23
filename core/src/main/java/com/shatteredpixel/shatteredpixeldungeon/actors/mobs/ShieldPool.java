/*
 * 盾牌血量池（繁花/战火世界盾牌口径统一，2026-10-04 用户裁决）：
 *  - 近战格挡：本次伤害「全额」从盾牌血量中扣除；
 *  - 远程投掷物：仅 20% 的伤害作用于盾牌（即对远程有 80% 抗性），
 *    含投掷物附带的附加伤害（传入的 damage 已是该次结算总伤害）；
 *  - 盾牌血量归零即碎裂，格挡永久失效。
 *
 * 使用方：ShieldedGuard(50) / ShieldSkeleton(20) / FullArmorShieldBrute(30) / EvilDwarfWarrior(200)。
 * 各使用方自行处理「未索敌不格挡 / 真实伤害穿透 / 魔法飞弹不格挡 / 碎盾特效」。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BambooSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SmallThrowingAxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.watabou.utils.Bundle;

public class ShieldPool {

	/** 远程投掷物作用于盾牌的比例（20% → 80% 抗性） */
	public static final float RANGED_RATIO = 0.2f;

	private int max;
	private int hp;
	private boolean broken;

	public ShieldPool( int max ) {
		this.max = Math.max( 1, max );
		this.hp = this.max;
	}

	/** 棋局按星级重置盾牌上限（哥布林精英 25/37/49）。 */
	public void resetMax( int newMax ) {
		this.max = Math.max( 1, newMax );
		this.hp = this.max;
		this.broken = false;
		this.meleeBlocked = false;
	}

	public void addCapacity(int bonus) {
		if (bonus <= 0 || broken) return;
		max += bonus;
		hp += bonus;
	}

	public int max() {
		return max;
	}

	/**
	 * 怪物词条·盾牌增幅：按倍率放大盾牌血量上限（同时等比补足当前盾血）。
	 * 仅在盾牌未碎时生效；倍率 &lt;= 1 不处理。
	 */
	public void boostMax( float mult ) {
		if (mult <= 1f || broken) return;
		int newMax = Math.max(1, Math.round(max * mult));
		int delta = newMax - max;
		max = newMax;
		hp = Math.min(max, hp + delta);
	}

	public int hp() {
		return Math.max( 0, hp );
	}

	public boolean broken() {
		return broken;
	}

	/**
	 * 本次攻击是否被盾牌完全格挡（近战）。
	 * 2026-10-27 玩家设定：完全格挡时该次攻击的附伤/命中特效一律不结算。
	 * 由 Char.attack 在每次攻击的 defenseProc 之前重置，见 Weapon.proc。
	 */
	private boolean meleeBlocked;

	public boolean meleeBlockedThisAttack() {
		return meleeBlocked;
	}

	public void resetMeleeBlockThisAttack() {
		meleeBlocked = false;
	}

	/** 近战格挡：全额扣盾血 */
	public void absorbMelee( int damage ) {
		if (broken || damage <= 0) return;
		meleeBlocked = true;
		apply( damage );
	}

	/** 食人花近战对实体盾牌的伤害减半，溢出到生命的伤害仍由调用方按原值结算。 */
	public void absorbMelee( int damage, Object source ) {
		if (PiranhaPlant.isPiranhaSource( source )) {
			damage = Math.max( 1, Math.round( damage * 0.5f ) );
		}
		absorbMelee( damage );
	}

	/** 远程投掷物：仅 20% 扣盾血 */
	public void absorbRanged( int damage ) {
		if (broken || damage <= 0) return;
		apply( Math.max( 1, Math.round( damage * RANGED_RATIO ) ) );
	}

	/** 远程投掷物：按投掷物自定义比例扣盾血（小投斧「盾牌削减降低25%」等，见 rangedRatioFor） */
	public void absorbRanged( int damage, MissileWeapon m ) {
		if (broken || damage <= 0) return;
		apply( Math.max( 1, Math.round( damage * rangedRatioFor( m ) ) ) );
	}

	//==================== 2026-11-03 新增投掷武器（竹矛/小投斧/开天双刃巨斧） ====================

	/**
	 * 投掷物是否具备穿透能力（词条穿透 &gt; 0，或固有穿透武器如竹矛）。
	 * 具备穿透能力的投掷物同词条口径：持盾怪一律无法格挡。
	 */
	public static boolean missilePierceCapable( MissileWeapon m ) {
		return m != null && (AffixStats.pierceCount( m ) > 0
				|| m instanceof BambooSpear);
	}

	/** 投掷物对盾牌的实际作用比例：默认 20%；小投斧「盾牌对该武器的削减降低25%」（相对口径 0.2 → 0.4） */
	public static float rangedRatioFor( MissileWeapon m ) {
		return adjustRatio( RANGED_RATIO, m );
	}

	/** 按持盾怪自定义基础比例换算（DarkShieldArmor/GoblinElite/SnowShieldGoblin 等各自的 RANGED_REDUCTION） */
	public static float adjustRatio( float baseRatio, MissileWeapon m ) {
		if (m instanceof SmallThrowingAxe){
			//削减降低25%（相对口径）：削减 (1-ratio)×0.75，即作用比例升高
			return 1f - (1f - baseRatio) * 0.75f;
		}
		return baseRatio;
	}

	/**
	 * 开天双刃巨斧：对盾牌固定造成 amount 点伤害（无视投掷物削减比例）。
	 * @return 盾牌是否仍存活（false = 本次固定伤害已将盾牌打碎）
	 */
	public boolean applyFlatShieldDamage( int amount ) {
		if (broken) return false;
		if (amount <= 0) return true;
		apply( amount );
		return !broken;
	}

	/**
	 * 远程投掷物：按**自定义比例**扣盾血（供"减免 N%"类持盾怪使用）。
	 * 不改变 {@link #RANGED_RATIO} 与既有持盾怪行为。
	 */
	public void absorbRangedRatio( int damage, float ratio ) {
		if (broken || damage <= 0) return;
		apply( Math.max( 1, Math.round( damage * ratio ) ) );
	}

	/**
	 * 直接摧毁盾牌（打空 + 碎裂）：供华山力斧等命中持盾单位即摧毁盾牌的效果调用。
	 * 幂等：已碎裂则不做任何事。
	 */
	public void shatter() {
		if (broken) return;
		hp = 0;
		broken = true;
	}

	//==================== 远程物理弹道统一判定（2026-10-05 用户口径）====================

	/**
	 * 本次伤害是否为「远程物理弹道」（护盾怪远程格挡的对象）。
	 * 满足其一：
	 *  ① src 直接就是 MissileWeapon（投掷武器/箭/飞镖/宗门神器/精灵弓箭等）；
	 *  ② src 为英雄且本次 attackingWeapon 为 MissileWeapon（英雄投掷命中）；
	 *  ③ 飞镖陷阱（WornDartTrap / PoisonDartTrap，TenguDartTrap 继承后者）。
	 * 不含：法杖魔法弹(Wand)、激光(CrystalLaser)、闪电/电(WandOfLightning 等 AntiMagic 魔法弹)、
	 *      炸弹/药剂（非 MissileWeapon 物品）、非飞镖类陷阱。
	 */
	public static boolean isRangedPhysicalHit( Object src ) {
		if (src instanceof JungleHeart.PeaAttack) return true;
		//沙漠之鹰系（2026-11-02）：子弹按弹射物处理，持盾骷髅/老鼠守卫正常格挡
		if (src instanceof Hero
				&& ((Hero) src).belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle) {
			return true;
		}
		return rangedMissile( src ) != null
				|| src instanceof WornDartTrap
				|| src instanceof PoisonDartTrap;
	}

	/** 取本次伤害对应的投掷物实例（无实体投掷物时返回 null，如飞镖陷阱）。 */
	public static MissileWeapon rangedMissile( Object src ) {
		if (src instanceof MissileWeapon) return (MissileWeapon) src;
		if (src instanceof Hero) {
			KindOfWeapon wep = ((Hero) src).belongings.attackingWeapon();
			if (wep instanceof MissileWeapon) return (MissileWeapon) wep;
		}
		return null;
	}

	/** 是否为「英雄投掷命中」（Hero.shoot 期间 thrownWeapon 已置为该投掷物）。 */
	public static boolean isHeroThrownMissile( Object src ) {
		return src instanceof Hero && rangedMissile( src ) != null;
	}

	private void apply( int amount ) {
		hp -= amount;
		if (hp <= 0) {
			hp = 0;
			broken = true;
		}
	}

	private static final String MAX = "shield_max";
	private static final String HP = "shield_hp";
	private static final String BROKEN = "shield_broken_flag";

	public void store( Bundle bundle ) {
		bundle.put( MAX, max );
		bundle.put( HP, hp );
		bundle.put( BROKEN, broken );
	}

	public void restore( Bundle bundle ) {
		if (bundle.contains( MAX )) max = Math.max( 1, bundle.getInt( MAX ) );
		hp = bundle.getInt( HP );
		hp = Math.max( 0, Math.min( max, hp ) );
		broken = bundle.getBoolean( BROKEN );
	}

	/**
	 * 从宠物队伍数据恢复盾牌状态：
	 * hp 夹在 0..max；hp<=0 或明确 broken 时按碎裂处理。
	 * （宝可梦模式：召回/换宠后盾血继续，不重置为满盾）
	 */
	public void restoreState( int hp, boolean broken ) {
		this.hp = Math.max( 0, Math.min( max, hp ) );
		this.broken = broken || this.hp <= 0;
		if (this.broken) this.hp = 0;
	}

	/** 旧档迁移：由「已累计格挡点数 / 远程格挡次数 / 已碎标记」换算当前盾血 */
	public void restoreLegacy( int blockedPoints, int maxValue, boolean shattered ) {
		if (shattered) {
			hp = 0;
			broken = true;
		} else {
			hp = Math.max( 1, maxValue - Math.max( 0, blockedPoints ) );
			broken = false;
		}
	}
}
