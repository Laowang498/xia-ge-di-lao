/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋效果统一调度。仅作用于 Dungeon.hero（heroClass == STRONGMAN）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.strongman;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AgileDodgeCounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnchorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlitzTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChainTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RelentlessStacks;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SeriousPunchCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SledgeMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VanguardBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/**
 * 大力士 16 个专属天赋的效果实现，由各系统钩子调用：
 * 攻击加成（Talent.onAttackProc）、近战命中后（Char.attack）、
 * 休息（Hero.rest 及连续休息每回合）、回合开始（Hero.act）、
 * 负面状态获得（Char.add）。
 */
public final class StrongmanTalentFuncs {

	private StrongmanTalentFuncs(){
	}

	private static boolean isStrongman( Hero hero ){
		//本职业，或经"蜕变秘卷"获得大力士天赋的其他职业（各效果内部再按 hasTalent 判定）
		return hero != null && hero.isClassOrMeta( HeroClass.STRONGMAN );
	}

	/**
	 * 「无情连打」追加攻击执行中标记：
	 * 追加攻击如果附带攻击特效，会再次进入 onMeleeHit，此处防止它递归触发无情连打。
	 * 单英雄场景，静态标记即可。
	 */
	private static boolean inRelentlessStrike = false;

	/** 沙漠之鹰：连击段转子弹异步结算时沿用「追加攻击不再触发无情连打」守卫（读/写快照）。 */
	public static boolean isRelentlessGuard() {
		return inRelentlessStrike;
	}

	public static void setRelentlessGuard( boolean value ) {
		inRelentlessStrike = value;
	}

	private static boolean isMelee( Hero hero ){
		return !(hero.belongings.attackingWeapon() instanceof MissileWeapon);
	}

	/**
	 * 空手/拳套类攻击判定（玩家 2026-10-10 裁决）：
	 * 空手 = RingOfForce.fightingUnarmed（权威判定，含武僧能力/格斗架势）；
	 * 拳套类 = 仅 BoxingGloves（拳套）；Gloves（手套）不算。
	 */
	public static boolean isFistAttack( Hero hero ){
		if (hero == null || hero.belongings == null) return false;
		if (hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoxingGloves) {
			return true;
		}
		return com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed( hero );
	}

	/**
	 * 攻击伤害修正（近战与投掷通用，由 Talent.onAttackProc 调用）。
	 */
	public static int onAttackProc( Hero hero, Char enemy, int dmg ){

		if (!isStrongman( hero )) return dmg;
		boolean melee = isMelee( hero );

		//强壮：未饥饿时近战伤害 +30%/+50%（2026-10-27：只对近战生效，投掷与电磁枪不吃）
		if (hero.hasTalent( Talent.SM_STRONG ) && !hero.isStarving()
				&& isMelee( hero )
				&& !(hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun)){
			dmg = Math.round( dmg * (hero.pointsInTalent( Talent.SM_STRONG ) == 1 ? 1.3f : 1.5f) );
		}

		//恃强凌弱：对命中更低的敌人伤害 +1/+2（以 attackSkill 折算均攻）
		if (hero.hasTalent( Talent.SM_BULLY )
				&& enemy.alignment == Char.Alignment.ENEMY
				&& enemy.attackSkill( hero ) < hero.attackSkill( enemy )){
			dmg += hero.pointsInTalent( Talent.SM_BULLY );
		}

		//连打：同一单位连续命中，每次命中伤害递增 +1/+2（换目标或 5 回合重置）
		if (melee && hero.hasTalent( Talent.SM_CHAIN ) && enemy.isAlive()){
			ChainTracker chain = Buff.prolong( hero, ChainTracker.class, 5f );
			if (chain.object != enemy.id()){
				chain.object = enemy.id();
				chain.hits = 0;
			}
			chain.hits++;
			if (chain.hits >= 2){
				dmg += (chain.hits - 1) * hero.pointsInTalent( Talent.SM_CHAIN );
			}
		}

		//认真一拳：蓄力层数追加伤害（层数×3/×7，追加伤害封顶 999），必定命中
		if (melee && hero.subClass == HeroSubClass.ONE_PUNCH && hero.hasTalent( Talent.SM_SERIOUS_PUNCH )){
			SeriousPunchCharge charge = hero.buff( SeriousPunchCharge.class );
			if (charge != null && charge.stacks() > 0){
				long bonus = (long) charge.stacks()
						* (hero.pointsInTalent( Talent.SM_SERIOUS_PUNCH ) == 1 ? 3 : 7);
				dmg += (int) Math.min( 999, bonus );
			}
		}

		//无情连打：该敌人身上每层叠加，你近战伤害 +1（首次命中后叠层）
		if (melee && hero.hasTalent( Talent.SM_RELENTLESS ) && enemy.isAlive()){
			RelentlessStacks rs = enemy.buff( RelentlessStacks.class );
			if (rs != null){
				dmg += rs.stacks();
			}
			Buff.affect( enemy, RelentlessStacks.class ).gainStack( hero.pointsInTalent( Talent.SM_RELENTLESS ), enemy );
		}

		//重锤：偷袭命中施残废 5 回合；+2 额外眩晕 2 回合
		//同一目标只能被重锤生效一次（SledgeMark 永久标记）。2026-10-29 修复：只有拦不住「偷袭」判定，
		//目标被宠物控住时其视野/索敌持续失效，每次命中都算偷袭 → 眩晕无限续接
		if (hero.hasTalent( Talent.SM_SLEDGE )
				&& enemy instanceof Mob && ((Mob) enemy).surprisedBy( hero )
				&& enemy.isAlive()
				&& enemy.buff( SledgeMark.class ) == null){
			Buff.prolong( enemy, Cripple.class, 5f );
			if (hero.pointsInTalent( Talent.SM_SLEDGE ) >= 2){
				Buff.prolong( enemy, Paralysis.class, 2f );
			}
			Buff.affect( enemy, SledgeMark.class );
		}

		//极速/连打：命中后 20%/35%（或 20%/40%）概率本次攻击不消耗回合
		if (hero.hasTalent( Talent.SM_BLITZ )){
			if (Random.Int( 100 ) < (hero.pointsInTalent( Talent.SM_BLITZ ) == 1 ? 20 : 35)){
				Buff.affect( hero, BlitzTracker.class );
			}
		} else if (hero.hasTalent( Talent.SM_CHAIN )){
			if (Random.Int( 100 ) < (hero.pointsInTalent( Talent.SM_CHAIN ) == 1 ? 20 : 40)){
				Buff.affect( hero, BlitzTracker.class );
			}
		}

		return dmg;
	}

	/**
	 * 英雄近战攻击命中并造成伤害后调用（Char.attack 中，enemy.damage 之后）。
	 */
	public static void onMeleeHit( Char attacker, Char enemy, int baseDmg ){

		if (attacker != Dungeon.hero || !isStrongman( (Hero) attacker )) return;
		Hero hero = (Hero) attacker;
		if (!isMelee( hero )) return;

		//认真一拳：消耗全部层数并击退
		if (hero.subClass == HeroSubClass.ONE_PUNCH && hero.hasTalent( Talent.SM_SERIOUS_PUNCH )){
			SeriousPunchCharge charge = hero.buff( SeriousPunchCharge.class );
			if (charge != null && charge.stacks() > 0){
				int stacks = charge.stacks();
				charge.reset();
				if (enemy.isAlive() && !Char.hasProp( enemy, Char.Property.BOSS )){
					//沿英雄→敌人方向的弹道击退，满层 999 格
					Ballistica trajectory = new Ballistica( hero.pos, enemy.pos, Ballistica.STOP_TARGET );
					trajectory = new Ballistica( trajectory.collisionPos,
							trajectory.path.get( trajectory.path.size() - 1 ), Ballistica.PROJECTILE );
					int cells = stacks >= SeriousPunchCharge.MAX_STACKS / 3 ? 999
							: hero.pointsInTalent( Talent.SM_SERIOUS_PUNCH );
					WandOfBlastWave.throwChar( enemy, trajectory, cells, true, true, hero );
				}
				GLog.p( "认真一拳：消耗 " + stacks + " 层蓄力！" );
			}
		}

		//吸血之拳：空手/拳套类攻击命中恢复 1/2/2 点生命，溢出转化为护盾（+2 至多 10%、+3 至多 30% 最大生命）
		//受统一吸血限制：饥饿/吸血疲劳期间无法吸血，也不产生溢出护盾
		if (hero.hasTalent( Talent.SM_VAMPIRIC )
				&& isFistAttack( hero )
				&& !DyingCounterShield.healingBlocked(hero)
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.blocked(hero)){
			int pts = hero.pointsInTalent( Talent.SM_VAMPIRIC );
			int heal = pts == 1 ? 1 : 2;
			int missing = hero.HT - hero.HP;
			if (missing > 0){
				int healed = Math.min( heal, missing );
				//统一吸血入口：统计吸血治疗量
				int actual = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal( hero, healed );
				if (actual > 0 && hero.sprite != null){
					hero.sprite.showStatus( CharSprite.POSITIVE, Integer.toString( actual ) );
				}
				heal -= healed;
			}
			if (heal > 0){
				Barrier barrier = Buff.affect( hero, Barrier.class );
				int cap = Math.max( 1, Math.round( hero.HT * (pts >= 3 ? 0.30f : 0.10f) ) );
				int room = cap - barrier.shielding();
				if (room > 0){
					int added = Math.min( heal, room );
					barrier.incShield( added );
					if (hero.sprite != null){
						hero.sprite.showStatus( CharSprite.POSITIVE, "+" + added );
					}
				}
			}
		}

		//无情连打：命中后概率追加连击（+1 10%×1次20% / +2 15%×2次25% / +3 15%×3次30%）
		//空手/拳套类攻击时触发概率 +10%（玩家 2026-10-10）
		//2026-10-26 用户口径：追加攻击每段 20% 概率附带攻击特效；追加攻击不会再次触发无情连打。
		if (hero.hasTalent( Talent.SM_RELENTLESS )
				&& !inRelentlessStrike
				&& enemy.isAlive()){
			int pts = hero.pointsInTalent( Talent.SM_RELENTLESS );
			int chance = pts == 1 ? 10 : 15;
			if (isFistAttack( hero )){
				chance += 10;
			}
			int strikes = pts;
			float pct = pts == 1 ? 0.20f : (pts == 2 ? 0.25f : 0.30f);
			if (Random.Int( 100 ) < chance){
				GLog.p( "无情连打：追击 " + strikes + " 次！" );
				for (int i = 0; i < strikes && enemy.isAlive(); i++){
					//每次都走 Char 层攻击链（独立命中判定）；攻击特效（附魔/命中天赋/切割诅咒等
					//由 suppressAttackProc 统一门控的那一段）按 20% 概率附带。
					boolean withProc = Random.Float() < 0.20f;
					boolean prevSuppress = hero.suppressAttackProc;
					hero.suppressAttackProc = !withProc;
					inRelentlessStrike = true;
					try {
						hero.attackSegment( enemy, pct, 0f, 1f );
					} finally {
						inRelentlessStrike = false;
						hero.suppressAttackProc = prevSuppress;
					}
				}
			}
		}

		//眼疾手快：空手/拳套类攻击命中叠加攻速（3/4/5% 每层，持续 8 回合刷新，至多 100%）
		//攻速加成仅对空手/拳套类攻击生效（见 Hero.attackDelay）
		if (hero.hasTalent( Talent.SM_FAST_HANDS ) && isFistAttack( hero )){
			int pts = hero.pointsInTalent( Talent.SM_FAST_HANDS );
			int per = pts == 1 ? 3 : (pts == 2 ? 4 : 5);
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FastHandsSpeedTracker tracker =
					Buff.prolong( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FastHandsSpeedTracker.class, 8f );
			tracker.gainStack( per );
		}

		//挺住系天赋（基于近战命中后的当前敌人状态）
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class ) != null){
			//苦痛反击：挺住期间每次近战命中额外攻击
			if (hero.hasTalent( Talent.SM_COUNTER )){
				int pts = hero.pointsInTalent( Talent.SM_COUNTER );
				int strikes = pts == 4 ? 2 : 1;
				float pct = (pts >= 3) ? 0.65f : (pts == 2 ? 0.5f : 0.35f);
				int each = Math.max( 1, Math.round( baseDmg * pct ) );
				Char counterTarget = enemy;
				GLog.p( "苦痛反击：" + strikes + " 次额外攻击！" );
				for (int i = 0; i < strikes; i++){
					if (!counterTarget.isAlive()) break;
					counterTarget.damageFromPhysicalAttack( each, hero );
					if (counterTarget.sprite != null){
						counterTarget.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( each ) );
					}
				}
			}
		} else {
			//痛苦忍耐：窗口内下一次近战攻击结算存储伤害并治疗
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PainEndurance pe =
					hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PainEndurance.class );
			if (pe != null && pe.inWindow() && hero.hasTalent( Talent.SM_PAIN_ENDURANCE )){
				int pts = hero.pointsInTalent( Talent.SM_PAIN_ENDURANCE );
				float pct = (pts == 1) ? 0.5f : (pts == 2 ? 0.6f : (pts == 3 ? 0.7f : 0.85f));
				int extra = Math.round( pe.storedDmg * pct );
				if (extra > 0 && enemy.isAlive()){
					//记录实际造成的伤害，用于治疗
					int beforeHP = enemy.HP;
					enemy.damageFromPhysicalAttack( extra, hero );
					int dealt = Math.max( 0, beforeHP - enemy.HP );
					if (enemy.sprite != null){
						enemy.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( extra ) );
					}
					//+3 治疗30%实际伤害，+4 治疗50%实际伤害
					float healPct = pts == 4 ? 0.5f : (pts == 3 ? 0.3f : 0f);
					if (healPct > 0 && hero.isAlive() && !DyingCounterShield.healingBlocked(hero)){
						int heal = Math.round( dealt * healPct );
						int missing = hero.HT - hero.HP;
						if (missing > 0){
							int healed = Math.min( heal, missing );
							hero.heal( healed );
							if (hero.sprite != null){
								hero.sprite.showStatus( CharSprite.POSITIVE, Integer.toString( healed ) );
							}
							GLog.p("苦痛忍耐：治疗 " + healed + " 点生命");
						}
					}
				}
				pe.storedDmg = 0;
				pe.detach();
			}
		}
	}

	/**
	 * 英雄等待/休息时调用（Hero.rest 与连续休息的每回合）。
	 */
	public static void onRest( Hero hero ){
		if (!isStrongman( hero )) return;

		//防守：扎稳下盘，防御提高（武器均伤×0.17/0.22），持续到自己下个回合开始
		if (hero.hasTalent( Talent.SM_ANCHOR )){
			int bonus = 0;
			if (hero.belongings.weapon instanceof MeleeWeapon){
				MeleeWeapon wep = (MeleeWeapon) hero.belongings.weapon;
				int avg = Math.round( (wep.min( wep.buffedLvl() ) + wep.max( wep.buffedLvl() )) / 2f );
				bonus = Math.round( avg * (hero.pointsInTalent( Talent.SM_ANCHOR ) == 1 ? 0.17f : 0.22f) );
			}
			AnchorBuff anchor = Buff.affect( hero, AnchorBuff.class, 1f );
			anchor.bonus = Math.max( 1, bonus );
		}

		//认真一拳：跳过回合且周围1格内有敌人时，蓄力 +1 层
		if (hero.subClass == HeroSubClass.ONE_PUNCH && hero.hasTalent( Talent.SM_SERIOUS_PUNCH )){
			boolean enemyNear = false;
			for (int i : PathFinder.NEIGHBOURS8){
				Char ch = Actor.findChar( hero.pos + i );
				if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()){
					enemyNear = true;
					break;
				}
			}
			if (enemyNear){
				SeriousPunchCharge charge = Buff.affect( hero, SeriousPunchCharge.class );
				charge.gain( 1 );
				GLog.p( "认真一拳：蓄力 " + charge.stacks() + " 层" );
			}
		}
	}

	/**
	 * 英雄回合开始时调用（Hero.act 开头）。
	 */
	public static void onHeroAct( Hero hero ){
		if (!isStrongman( hero )) return;

		//战斗先锋：重算相邻敌人提供的临时最大生命
		if (hero.hasTalent( Talent.SM_VANGUARD )){
			VanguardBuff.recalc( hero );
		}

		//灵巧：挂载闪避计数器（每回合重置）
		if (hero.subClass == HeroSubClass.BOXER && hero.hasTalent( Talent.SM_AGILE )){
			Buff.affect( hero, AgileDodgeCounter.class );
		}
	}

	/**
	 * 专注：攻击命中后叠加 1 层（命中率提升）；+3 满层时额外附带 1 点真实伤害。
	 * 由 Char.attack 命中块调用（近战/投掷通用）。
	 */
	public static void onFocusHit( Hero hero, Char enemy ){
		if (!isStrongman( hero ) || !hero.hasTalent( Talent.SM_FOCUS )) return;
		if (enemy == null || !enemy.isAlive()) return;
		int pts = hero.pointsInTalent( Talent.SM_FOCUS );
		FocusTracker f = Buff.affect( hero, FocusTracker.class );
		f.gain( pts );
		if (f.isFull( pts )){
			enemy.damage( 1, hero );
			if (enemy.sprite != null){
				enemy.sprite.showStatus( CharSprite.NEUTRAL, "-1" );
			}
		}
	}

	/**
	 * 眼疾手快：格挡远程弹道攻击（+1 20% / +2 30% / +3 50%），只拦截投掷武器与法杖弹道。
	 * 由 Char.damage 对英雄伤害入口调用。
	 */
	public static int onFastHandsBlock( Hero hero, int dmg, Object src ){
		if (!isStrongman( hero ) || !hero.hasTalent( Talent.SM_FAST_HANDS ) || dmg <= 0) return dmg;
		//只拦截远程弹道：投掷武器 / 法杖
		boolean ranged = (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand);
		if (!ranged) return dmg;
		int pts = hero.pointsInTalent( Talent.SM_FAST_HANDS );
		int chance = pts == 1 ? 20 : (pts == 2 ? 30 : 50);
		if (Random.Int( 100 ) < chance){
			GLog.p( "眼疾手快：格挡了来袭的远程攻击！" );
			return 0;
		}
		return dmg;
	}

	/**
	 * 英雄获得负面状态时调用（Char.add）。护盾存在期间不重复触发。
	 */
	public static void onNegativeBuff( Hero hero ){
		if (!isStrongman( hero ) || !hero.hasTalent( Talent.SM_FEARLESS )) return;

		//无畏：获得 8/15 点护盾（护盾自然衰减，8点约20回合、15点约25回合）
		//注意：Char.buff(Class) 是「精确类匹配」(b.getClass()==c)，ShieldBuff 是抽象类 → 恒返回 null；
		//必须用 buffs(Class)（可赋值匹配）判断"已有护盾"，否则每次获得负面状态都会重置护盾
		boolean hasShield = false;
		for (ShieldBuff sb : hero.buffs( ShieldBuff.class )){
			if (sb.shielding() > 0){
				hasShield = true;
				break;
			}
		}
		if (!hasShield){
			int points = hero.pointsInTalent( Talent.SM_FEARLESS );
			Barrier barrier = Buff.affect( hero, Barrier.class );
			barrier.setShield( points == 1 ? 8 : 15 );
			GLog.p( "无畏：获得 " + (points == 1 ? 8 : 15) + " 点护盾！" );
		}
	}
}
