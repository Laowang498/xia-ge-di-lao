/*
 * 虾哥地牢 · 战士第三专精「狂暴战士」逻辑集中类。
 *
 * 常驻被动：每损失 5% 生命 → +2% 伤害增幅（与"愤怒词条"取较大值）且 +3% 攻速；生命<30% 额外 10% 吸血。
 * 天赋（T3，各 3 级）：
 *   RW_ENDURE 忍痛：+1 狂暴期间受伤害延迟（同粘稠刻印）；+2/+3 狂暴期间减伤 10%/20%。
 *   RW_DECAP_FEAR 重振精神：击杀敌人时移除自身一个负面效果（不可移除灵魂锁链/死亡倒计时）；
 *                  +2/+3 额外在 5 回合内恢复「与该怪物战斗中损失的 HP」的 10%/18%；冷却 15 回合。
 *   RW_BLOOD_RAGE 血怒：近战命中同一敌人 6 次 → 易伤（+3 4回合/+1+2 3回合）+ 攻击力+力量×0.2/0.3/0.4（持续到战斗结束）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.warrior;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCountdown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public final class RageWarriorFuncs {

	private RageWarriorFuncs(){
		//工具类：禁止实例化
	}

	/** 是否为本专精（狂暴战士）。 */
	public static boolean isRageWarrior( Hero hero ){
		return hero != null && hero.subClass == HeroSubClass.RAGE_WARRIOR;
	}

	/** 已损失生命百分比（0~100）。 */
	private static int lostPct( Hero hero ){
		int ht = Math.max( 1, hero.HT );
		int lost = ht - hero.HP;
		if (lost <= 0) return 0;
		return Math.min( 100, (int)(lost * 100f / ht) );
	}

	// ==================== 常驻被动 ====================

	/** 伤害增幅：每损失 5% 生命 +2%（与"愤怒词条"取较大值，接入 DamageAmpStats）。 */
	public static float damageAmpBonus( Hero hero ){
		if (!isRageWarrior( hero )) return 0f;
		int tiers = lostPct( hero ) / 5;
		return tiers <= 0 ? 0f : 0.02f * tiers;
	}

	/** 攻速：每损失 5% 生命 +3%（缩短攻击间隔）。 */
	public static float attackDelayMultiplier( Hero hero, float delay ){
		if (!isRageWarrior( hero )) return delay;
		int tiers = lostPct( hero ) / 5;
		if (tiers <= 0) return delay;
		return delay / (1f + 0.03f * tiers);
	}

	/** 低血吸血：生命 < 30% 时，10% 吸血（与词条吸血同一入口，受吸血疲劳限制）。 */
	public static void onMeleeLifesteal( Hero hero, int hpLost ){
		if (hpLost <= 0 || !isRageWarrior( hero )) return;
		if (hero.HP * 100 >= hero.HT * 30) return;	//需 生命 < 30%
		int heal = Math.round( hpLost * 0.10f );
		if (heal <= 0) return;
		int healed = LifestealFatigue.heal( hero, heal );
		if (healed > 0 && hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
		}
	}

	// ==================== 狂暴状态判定 ====================

	/** 是否处于"狂暴"（狂暴药剂效果：无操控、自动攻击最近敌人）。 */
	public static boolean isRaging( Hero hero ){
		return hero != null && hero.buff( ZealotTalentFuncs.PotionBerserk.class ) != null;
	}

	// ==================== 忍痛（RW_ENDURE）====================

	/** 忍痛 +2/+3：狂暴期间伤害减免 10% / 20%（作用于所有伤害类型）。由 Char.damage 调用。 */
	public static float applyEndureDR( Hero hero, float damage ){
		if (damage <= 0 || !isRageWarrior( hero ) || !isRaging( hero )) return damage;
		int pts = hero.pointsInTalent( Talent.RW_ENDURE );
		if (pts < 2) return damage;
		float cut = (pts >= 3) ? 0.20f : 0.10f;
		return damage * (1f - cut);
	}

	/**
	 * 忍痛 +1：狂暴期间受到的伤害延迟造成（同粘稠刻印）。
	 * 由 Char.attack 在命中结算前调用；返回延迟后立即生效的伤害。
	 */
	public static int deferIncomingAttack( Hero hero, int dmg ){
		if (dmg <= 0 || !isRageWarrior( hero ) || !isRaging( hero )) return dmg;
		if (hero.pointsInTalent( Talent.RW_ENDURE ) < 1) return dmg;

		int level = (hero.belongings.armor() != null) ? Math.max( 0, hero.belongings.armor().buffedLvl() ) : 0;
		float percent = (level + 1) / (float)(level + 6);	//同粘稠刻印的延迟比例公式
		int amount = (int)Math.ceil( dmg * percent );
		if (amount <= 0) return dmg;

		Viscosity.DeferedDamage deferred = Buff.affect( hero, Viscosity.DeferedDamage.class );
		deferred.extend( amount );
		return dmg - amount;
	}

	// ==================== 重振精神（RW_DECAP_FEAR）====================

	/** 重振精神触发后的冷却回合数。 */
	public static final int REVIVE_COOLDOWN = 15;
	/** 重振精神回血持续回合数。 */
	public static final int REVIVE_HEAL_TURNS = 5;

	/**
	 * 击杀敌人时触发「重振精神」：
	 *   +1：移除自身一个负面效果（排除灵魂锁链 {@link SoulBind} 与死亡倒计时 {@link DeathCountdown}）；
	 *   +2/+3：额外在 5 回合内恢复「与该怪物战斗中损失的 HP」的 10%/18%；
	 *   触发后进入 {@link #REVIVE_COOLDOWN} 回合冷却（冷却期间不再触发）。
	 * 由 Mob.die 的英雄阵营击杀记账处调用。
	 */
	public static void onHeroKill( Hero hero, Char killed ){
		if (hero == null || killed == null || !isRageWarrior( hero )) return;
		int pts = hero.pointsInTalent( Talent.RW_DECAP_FEAR );
		if (pts < 1) return;

		ReviveSpiritTracker t = Buff.affect( hero, ReviveSpiritTracker.class );
		//本场战斗掉血记账：无论是否处于冷却，都先清掉已阵亡怪物的记录，避免长期残留
		Integer lostObj = t.lostHp.remove( killed.id() );
		int lostHp = (lostObj == null) ? 0 : lostObj;

		if (t.cooldown > 0) return;	//冷却中：本次不触发

		//+1：移除一个随机可移除的负面效果
		removeOneNegative( hero );

		//+2/+3：按与该怪物战斗中损失的 HP 的 10%/18%，在 5 回合内恢复
		if (pts >= 2 && lostHp > 0){
			float pct = (pts >= 3) ? 0.18f : 0.10f;
			int total = Math.max( 1, Math.round( lostHp * pct ) );
			Buff.affect( hero, ReviveSpiritHeal.class ).setup( total );
		}

		t.cooldown = REVIVE_COOLDOWN;	//进入冷却
	}

	/** 移除英雄身上一个随机可移除的负面效果（排除灵魂锁链与死亡倒计时）。 */
	private static void removeOneNegative( Hero hero ){
		ArrayList<Buff> candidates = new ArrayList<>();
		for (Buff b : hero.buffs()){
			if (b.type != Buff.buffType.NEGATIVE) continue;
			if (b instanceof SoulBind) continue;		//不可移除：灵魂锁链
			if (b instanceof DeathCountdown) continue;	//不可移除：死亡倒计时
			if (b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff) continue;	//不可移除：斗篷渴血计时
			candidates.add( b );
		}
		if (candidates.isEmpty()) return;
		candidates.get( Random.Int( candidates.size() ) ).detach();
		GLog.p( "重振精神：净化了一个负面效果" );
	}

	/**
	 * 英雄「实际掉血」记账（由 Char.damage 在扣除 HP 后调用）。
	 * 仅统计「敌对 Char 来源」对英雄造成的实际掉血，按来源 id 累计，
	 * 供击杀该怪物时按比例恢复（重振精神 +2/+3）。
	 */
	public static void onHeroHpLost( Hero hero, Object src, int hpLost ){
		if (hero == null || hpLost <= 0 || !isRageWarrior( hero )) return;
		if (!(src instanceof Char)) return;
		Char attacker = (Char) src;
		if (attacker == hero || attacker.alignment != Char.Alignment.ENEMY) return;
		if (hero.pointsInTalent( Talent.RW_DECAP_FEAR ) < 1) return;

		ReviveSpiritTracker t = Buff.affect( hero, ReviveSpiritTracker.class );
		int prev = t.lostHp.containsKey( attacker.id() ) ? t.lostHp.get( attacker.id() ) : 0;
		t.lostHp.put( attacker.id(), prev + hpLost );
	}

	/** 重振精神：本场战斗「各怪物对英雄造成的累计实际掉血」+ 触发冷却。 */
	public static class ReviveSpiritTracker extends Buff {

		/** 怪物 id → 该怪物在战斗中累计对英雄造成的实际掉血。 */
		public final HashMap<Integer,Integer> lostHp = new HashMap<>();
		/** 剩余冷却回合（0 = 可触发）。 */
		public int cooldown = 0;

		{
			revivePersists = true;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero) || ((Hero) target).subClass != HeroSubClass.RAGE_WARRIOR){
				lostHp.clear();
				detach();
				return true;
			}
			if (cooldown > 0) cooldown--;
			spend( TICK );
			return true;
		}

		private static final String LOST_IDS  = "lost_ids";
		private static final String LOST_VALS = "lost_vals";
		private static final String COOLDOWN  = "cooldown";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			int n = lostHp.size();
			int[] ids = new int[n];
			int[] vals = new int[n];
			int i = 0;
			for (Map.Entry<Integer,Integer> e : lostHp.entrySet()){
				ids[i] = e.getKey();
				vals[i] = e.getValue();
				i++;
			}
			bundle.put( LOST_IDS, ids );
			bundle.put( LOST_VALS, vals );
			bundle.put( COOLDOWN, cooldown );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			lostHp.clear();
			int[] ids = bundle.getIntArray( LOST_IDS );
			int[] vals = bundle.getIntArray( LOST_VALS );
			if (ids != null && vals != null && ids.length == vals.length){
				for (int j = 0; j < ids.length; j++) lostHp.put( ids[j], vals[j] );
			}
			cooldown = bundle.getInt( COOLDOWN );
		}
	}

	/** 重振精神：5 回合内分摊恢复（每回合 perTurn，末回合补足余数）。 */
	public static class ReviveSpiritHeal extends Buff {

		private int remaining = 0;
		private int perTurn = 0;
		private int lastExtra = 0;

		{
			type = buffType.POSITIVE;
		}

		/** 设定本次需恢复的总量（在 {@link #REVIVE_HEAL_TURNS} 回合内分摊）。 */
		public void setup( int total ){
			remaining = REVIVE_HEAL_TURNS;
			perTurn = total / REVIVE_HEAL_TURNS;
			lastExtra = total - perTurn * REVIVE_HEAL_TURNS;
		}

		@Override
		public boolean act(){
			int heal = perTurn + (remaining <= 1 ? lastExtra : 0);
			remaining--;
			if (heal > 0 && target.isAlive() && target.HP < target.HT){
				int actual = Math.min( heal, target.HT - target.HP );
				target.HP += actual;
				if (target.sprite != null){
					target.sprite.showStatus( CharSprite.POSITIVE, "+" + actual );
				}
			}
			if (remaining <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "重振精神";
		}

		private static final String REMAINING  = "remaining";
		private static final String PER_TURN   = "per_turn";
		private static final String LAST_EXTRA = "last_extra";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( REMAINING, remaining );
			bundle.put( PER_TURN, perTurn );
			bundle.put( LAST_EXTRA, lastExtra );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			remaining = bundle.getInt( REMAINING );
			perTurn = bundle.getInt( PER_TURN );
			lastExtra = bundle.getInt( LAST_EXTRA );
		}
	}

	// ==================== 血怒（RW_BLOOD_RAGE）====================

	/** 近战命中：累计对同一敌人的命中数；第 6 次触发易伤 + 攻击力加成。由 Hero.attackProc 调用。 */
	public static void onMeleeHit( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		int pts = hero.pointsInTalent( Talent.RW_BLOOD_RAGE );
		if (pts < 1) return;

		BloodRageTracker t = hero.buff( BloodRageTracker.class );
		if (t == null) t = Buff.affect( hero, BloodRageTracker.class );
		t.addHit( enemy.id(), pts );
	}

	/** 羊刀触发命中的那一次：血怒计数器额外 +1。由 Hero.attackProc 的羊刀分支调用。 */
	public static void onGoatBladeTrigger( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		int pts = hero.pointsInTalent( Talent.RW_BLOOD_RAGE );
		if (pts < 1) return;

		BloodRageTracker t = hero.buff( BloodRageTracker.class );
		if (t == null) t = Buff.affect( hero, BloodRageTracker.class );
		t.addHit( enemy.id(), pts );
	}

	/** 血怒攻击力加成（平加在本次近战伤害上；未触发时为 0）。由 Hero.attackProc 调用。 */
	public static int attackBonus( Hero hero ){
		if (hero == null) return 0;
		BloodRageTracker t = hero.buff( BloodRageTracker.class );
		return (t == null) ? 0 : Math.round( t.attackBonus );
	}
}
