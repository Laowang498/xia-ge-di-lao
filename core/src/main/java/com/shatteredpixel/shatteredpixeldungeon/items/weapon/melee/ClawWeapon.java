/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 爪类武器基类：普通铁琥(2阶) / 多爪铁琥(3阶) 共用。
 * 共同特性：
 *  - 每次近战命中额外结算 2 段（各段=武器全额伤害；后两段不触发攻击特效，仅按 extraAffixPct
 *    结算词条附伤）——多段逻辑见 Hero.attack（suppressAttackProc 抑制 proc）。
 *  - 对持盾单位减伤 shieldPenalty()（普通铁琥 80% / 多爪铁琥 50%）——见 Char.attack。
 *  - 武技「兽爪连击」：连续攻击 3 次（约 0.5s 间隔、均带攻击特效）并施加流血 3 回合；
 *    每次对同一敌人施放后，该敌人永久累积 1 层「爪痕」，后续每段 +2 伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ClawComboTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public abstract class ClawWeapon extends MeleeWeapon {

	public abstract float shieldPenalty();

	public abstract float extraAffixPct();

	/** 对无防御敌人的伤害加成百分比（0 表示无此特性）。普通铁琥 0 / 多爪铁琥 30% / 抚慰之爪 50%。 */
	public abstract float noDefenseBonusPct();

	/** 命中无防御敌人时施加的流血回合数（0 表示不施加）。普通铁琥 0 / 多爪铁琥 3 / 抚慰之爪 3。 */
	public abstract float bleedTurns();

	public boolean pendingNoDefense = false;

	/**
	 * 命中结算：无防御命中且 bleedTurns()>0 时施加流血（由 Char.attack 置位 pendingNoDefense）。
	 * 各爪的“对无防御加成”在 Char.attack 中按 noDefenseBonusPct() 结算，此处只负责流血。
	 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		if (attacker == null || defender == null) return damage;
		if (defender.alignment == attacker.alignment) return damage;

		boolean noDefense = pendingNoDefense;
		pendingNoDefense = false;

		float turns = bleedTurns();
		if (noDefense && turns > 0f && defender.isAlive()){
			BloodCutBuff b = Buff.affect(defender, BloodCutBuff.class);
			if (b != null){
				b.setLeft( turns );
			}
		}
		return damage;
	}

	public static ClawWeapon equippedClaw(Hero hero){
		if (hero == null) return null;
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof ClawWeapon ? (ClawWeapon) wep : null;
	}

	public static boolean isShieldBearer(Char ch){
		if (!(ch instanceof Mob)) return false;
		ShieldPool p = ((Mob) ch).shieldPool();
		return p != null && !p.broken();
	}

	public static void shatterShield(Char ch){
		if (ch instanceof Mob){
			ShieldPool p = ((Mob) ch).shieldPool();
			if (p != null && !p.broken()){
				p.shatter();
			}
		}
	}

	public static void applyScaledAffix(Char enemy, com.shatteredpixel.shatteredpixeldungeon.items.Item wep, float pct){
		if (enemy == null || !enemy.isAlive() || wep == null || pct <= 0f) return;
		//护盾完全格挡：该段攻击的附伤同样不造成（2026-10-27 玩家设定）
		if (enemy instanceof Mob && ((Mob) enemy).shieldPool() != null
				&& ((Mob) enemy).shieldPool().meleeBlockedThisAttack()) return;
		int fire = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireBonus(wep);
		if (fire > 0){
			int v = Math.round(fire * pct);
			if (v > 0) enemy.damage(v, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource());
		}
		if (enemy.isAlive()){
			int poison = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonBonus(wep);
			if (poison > 0){
				int v = Math.round(poison * pct);
				if (v > 0) enemy.damage(v, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonDamageSource());
			}
		}
	}

	public static int stacksOf(Char enemy){
		if (enemy == null) return 0;
		ClawComboTracker t = enemy.buff(ClawComboTracker.class);
		return t == null ? 0 : t.stacks;
	}

	@Override
	public String targetingPrompt(){
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target){
		if (hero == null || Dungeon.level == null) return;
		if (target == null) return;
		Char enemy = Actor.findChar(target);
		if (enemy == null || enemy == hero || hero.isCharmedBy(enemy) || !Dungeon.level.heroFOV[target]){
			GLog.w(Messages.get(this, "ability_no_target"));
			return;
		}
		if (!hero.canAttack(enemy)){
			GLog.w(Messages.get(this, "ability_target_range"));
			return;
		}
		beforeAbilityUsed(hero, enemy);
		ClawComboFuncs.runClawCombo(hero, this, enemy);
	}

	@Override
	public String abilityInfo(){
		return Messages.get(this, "ability_desc", ClawComboFuncs.HITS,
				ClawComboTracker.BONUS_PER_STACK, Math.round(ClawComboFuncs.BLEED_TURNS));
	}

	@Override
	public String upgradeAbilityStat(int level){
		return "+" + ClawComboTracker.BONUS_PER_STACK + "/段";
	}

	public void finishClawAbility(Hero hero){
		afterAbilityUsed(hero);
	}
}