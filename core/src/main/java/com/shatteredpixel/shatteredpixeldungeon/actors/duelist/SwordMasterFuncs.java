/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师（决斗家子职业）专属功能函数：
 * - 免费回合（液蕴机敏：击破破绽的攻击不消耗回合）
 * - 防守反击（格挡姿态：双击自身进入，免疫伤害/硬控，反弹首次攻击，反击眩晕）
 * - 剑的艺术（击破破绽后下次攻击概率暴击）
 * - 快速觉察（搜索免回合）
 * - 公平决斗（八方向破绽全部击破生成治疗圈，见 DuelOpeningTracker/DuelHealZone）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.duelist;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DuelOpeningTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FeintGuardBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KeenEdgeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryStanceBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwordArtBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class SwordMasterFuncs {

	//液蕴机敏免费攻击标记（击破破绽时 arm，attackDelay 中 consume；同回合内生效，无需持久化）
	private static boolean freeAttackArmed = false;

	public static void armFreeAttack() {
		freeAttackArmed = true;
	}

	public static void resetFreeAttack() {
		freeAttackArmed = false;
	}

	/** 只读查询（无尽模式循环时判断能否安全读取 attackDelay，避免误消费免费攻击）。 */
	public static boolean isFreeAttackArmed() {
		return freeAttackArmed;
	}

	/** Hero.attackDelay 顶部调用：返回 true 则本次攻击不消耗回合 */
	public static boolean consumeFreeAttack() {
		if (freeAttackArmed) {
			freeAttackArmed = false;
			GLog.p("液蕴机敏：击破破绽的攻击不消耗回合！");
			return true;
		}
		return false;
	}

	/** 是否具备破绽能力（持有破绽打击天赋或剑术大师子职业）
	 *  强化石·决斗家方向：破绽打击被炫技/闪避打击替换后不再提供破绽能力（剑术大师子职业本体保留） */
	public static boolean hasOpeningPower(Hero hero) {
		boolean talentPower = hero.hasTalent(Talent.PATIENT_STRIKE)
				&& !DuelistStoneFuncs.patientStrikeReplaced(hero);
		return talentPower || hero.subClass == HeroSubClass.SWORD_MASTER;
	}

	/** 破绽真伤百分比档位（剑术大师未点破绽打击时按 +1 档计算；天赋被方向替换后不再计入点数） */
	public static int openingPts(Hero hero) {
		int pts = DuelistStoneFuncs.patientStrikeReplaced(hero) ? 0 : hero.pointsInTalent(Talent.PATIENT_STRIKE);
		if (pts == 0 && hero.subClass == HeroSubClass.SWORD_MASTER) pts = 1;
		return pts;
	}

	/** 是否处于格挡状态（防守反击姿态或刺剑武技位移） */
	public static boolean isGuarding(Hero hero) {
		return hero.buff(ParryStanceBuff.class) != null || hero.buff(FeintGuardBuff.class) != null;
	}

	/** 获取生效中的格挡 buff（buff 查找为精确类匹配，需两种都查） */
	private static ParryStanceBuff guardBuff(Hero hero) {
		ParryStanceBuff stance = hero.buff(ParryStanceBuff.class);
		if (stance == null) stance = hero.buff(FeintGuardBuff.class);
		return stance;
	}

	/**
	 * Char.damage 顶部钩子：格挡姿态/武技位移期间免疫一切伤害。
	 * 返回 0 表示已完全格挡（调用方直接 return）。
	 */
	public static int onHeroDamaged(Hero hero, int dmg, Object src) {
		ParryStanceBuff stance = guardBuff(hero);
		if (stance == null || dmg <= 0) return dmg;

		Char attacker = src instanceof Char ? (Char) src : null;
		stance.lastAttacker = attacker;

		//格挡音效（E:\AI\dilao\音效\格挡.mp3，2026-10-10 补齐）
		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK);

		//落石（2026-10-31）：整块挡下，改为下回合沿来源方向前方 6 格落石反弹
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RockfallParry.isRockfall()) {
			if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "格挡!");
			GLog.p("防守反击：格挡了落石！");
			if (!stance.reflected) {
				stance.reflected = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RockfallParry
						.reflect( hero, attacker, dmg );
			}
			return 0;
		}

		if (attacker != null && attacker.isAlive() && !stance.reflected) {
			//格挡首次攻击：反弹原伤害
			stance.reflected = true;
			attacker.damage(dmg, hero);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, "格挡!");
			}
			GLog.p("防守反击：格挡并反弹了 " + dmg + " 点伤害！");
		} else {
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, "格挡!");
			}
			GLog.p("防守反击：格挡了 " + dmg + " 点伤害！");
		}
		return 0;
	}

	/**
	 * Char.add 钩子：格挡期间免疫硬控（麻痹/魅惑/冰冻/缠绕/眩晕/沉睡），
	 * 并反击最近攻击者眩晕 2/4/4 回合。返回 true 表示阻断该状态。
	 */
	public static boolean onHardControlBlocked(Hero hero) {
		ParryStanceBuff stance = guardBuff(hero);
		if (stance == null) return false;

		int pts = hero.pointsInTalent(Talent.DU_COUNTER_GUARD);
		int stun = pts >= 2 ? 4 : 2;

		//格挡音效（同伤害格挡，2026-10-10 补齐）
		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK);

		if (stance.lastAttacker != null && stance.lastAttacker.isAlive()) {
			Buff.affect(stance.lastAttacker, Vertigo.class, stun);
			GLog.w("防守反击：格挡了硬控，并使 " + stance.lastAttacker.name() + " 眩晕 " + stun + " 回合！");
		} else {
			GLog.w("防守反击：格挡了硬控效果！");
		}

		//新增效果（2026-10-11）：成功格挡状态类效果 → 返还 50% 剩余冷却
		onStatusEffectBlocked(hero);
		return true;
	}

	/**
	 * 新增效果（2026-10-11，玩家设定）：成功格挡"状态类效果"时，返还防守反击 50% 的剩余冷却。
	 * 适用：格挡附带的眩晕/麻痹等硬控（Char.add 钩子）、魂锁之链等被格挡弹回的状态（SoulBind 弹回分支）。
	 * 冷却未启动（无 ParryCooldownBuff）时不触发。
	 */
	public static void onStatusEffectBlocked( Hero hero ) {
		if (hero == null) return;
		ParryCooldownBuff cd = hero.buff( ParryCooldownBuff.class );
		if (cd == null) return;
		float left = cd.visualcooldown();
		if (left <= 0f) return;

		float refund = left * 0.5f;
		cd.reduceCooldownBy( refund );
		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "冷却返还!" );
		}
		GLog.p( "防守反击：成功格挡状态类效果，返还 50% 剩余冷却（-" + (int) Math.ceil( refund ) + " 回合）" );
	}

	/**
	 * BOSS冲撞技能被【防守反击】格挡（2026-10-25 新增设定）：
	 * 完全免疫本次冲撞伤害、把原伤害反弹给BOSS、BOSS被眩晕（麻痹）2回合，英雄不会被击退。
	 * 返回 true 表示已格挡：调用方应跳过对该目标的伤害与击退结算，并终止BOSS本轮的冲撞位移。
	 */
	public static boolean tryParryBossCharge( Char boss, Char target, int dmg ) {
		if (boss == null || !boss.isAlive() || !(target instanceof Hero)) return false;
		Hero hero = (Hero) target;
		if (!hero.isAlive() || !isGuarding( hero )) return false;

		ParryStanceBuff stance = guardBuff( hero );
		if (stance != null) {
			stance.lastAttacker = boss;
			//本次冲撞在此单独反弹，标记掉「首次攻击反弹」避免 Char.damage 钩子重复结算
			stance.reflected = true;
		}

		Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK );
		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
		}

		//先反弹、后上眩晕：避免麻痹被这次反弹伤害按 Paralysis.processDamage 缩短
		if (dmg > 0) boss.damage( dmg, hero );
		if (boss.isAlive()) Buff.prolong( boss, Paralysis.class, 2f );

		GLog.p( "防守反击：格挡了" + boss.name() + "的冲撞，反弹 " + dmg + " 点伤害"
				+ (boss.isAlive() ? "，并使其眩晕 2 回合！" : "！") );
		return true;
	}

	/**
	 * 双击自身（CellSelector）：进入格挡姿态。
	 * 返回 true 表示本次双击已处理（拦截随后的普通 select）。
	 */
	public static boolean tryEnterParry(Hero hero) {
		if (hero == null || hero.subClass != HeroSubClass.SWORD_MASTER) return false;
		int pts = hero.pointsInTalent(Talent.DU_COUNTER_GUARD);
		if (pts <= 0) return false;

		if (hero.buff(ParryCooldownBuff.class) != null) {
			GLog.w("防守反击：冷却中（剩余 " + (int) Math.ceil(hero.buff(ParryCooldownBuff.class).visualcooldown()) + " 回合）");
			return true;
		}
		if (!hero.isAlive() || hero.paralysed > 0) return false;

		float cd = pts >= 3 ? 120f : (pts >= 2 ? 140f : 150f);
		//冰霜法典：本局内永久削减冷却（下限1，reduce==0 时与原版一致）
		cd = Math.max( 1f, cd - hero.talentCooldownReduce() );

		Buff.affect(hero, ParryStanceBuff.class, 2f);
		ParryCooldownBuff cooldown = Buff.affect(hero, ParryCooldownBuff.class, cd);
		cooldown.totalCooldown = cd;

		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, "格挡姿态");
		}
		Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK); //格挡音效（E:\AI\dilao\音效\格挡.mp3）
		GLog.p("防守反击：进入格挡姿态！本轮免疫一切伤害与硬控。");

		hero.spendAndNext(1f);
		return true;
	}

	/**
	 * Char.attack 伤害加成钩子（命中结算前）：
	 * 液蕴机敏额外伤害 + 剑的艺术暴击。
	 */
	public static int onAttackDamageBonus(Hero hero, int dmg) {
		if (dmg <= 0) return dmg;

		KeenEdgeBuff keen = hero.buff(KeenEdgeBuff.class);
		if (keen != null) {
			dmg += keen.dmgPerUse;
			keen.uses--;
			if (keen.uses <= 0) keen.detach();
		}

		SwordArtBuff art = hero.buff(SwordArtBuff.class);
		if (art != null) {
			art.detach();
			if (Random.Int(2) == 0) {
				dmg = Math.round(dmg * art.critMultiplier());
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.POSITIVE, "暴击!");
				}
				GLog.p("剑的艺术：暴击！");
			}
		}
		return dmg;
	}

	/**
	 * 击破破绽时触发（DuelistTalentFuncs.onOpeningStrike 中调用）：
	 * - 液蕴机敏：本次攻击不消耗回合 + 下次攻击加伤（可叠加）
	 * - 剑的艺术：下次攻击概率暴击
	 * - 公平决斗：全部破绽击破 → 治疗圈
	 */
	public static void onOpeningBroken(Hero hero, Char enemy, boolean allBroken) {
		//液蕴机敏（强化石方向：该天赋被替换为药水攻速/护盾，不再走破绽免费回合）
		int pts = DuelistStoneFuncs.directionChosen(hero) ? 0 : hero.pointsInTalent(Talent.LIQUID_AGILITY);
		if (pts > 0) {
			armFreeAttack();
			int uses = pts >= 2 ? 2 : 1;
			int dmg = pts >= 2 ? 4 : 2;
			KeenEdgeBuff keen = hero.buff(KeenEdgeBuff.class);
			if (keen != null) {
				keen.stack(uses, dmg);
			} else {
				keen = Buff.affect(hero, KeenEdgeBuff.class, 100f);
				keen.uses = uses;
				keen.dmgPerUse = dmg;
			}
		}

		//剑的艺术
		int art = hero.pointsInTalent(Talent.DU_SWORD_ART);
		if (art > 0) {
			SwordArtBuff b = Buff.affect(hero, SwordArtBuff.class, 100f);
			b.pts = art;
		}

		//公平决斗：全部破绽击破（击破最后一击同时杀死目标时同样判定成功，治疗圈以目标位置为中心）
		if (allBroken) {
			DuelOpeningTracker tracker = hero.buff(DuelOpeningTracker.class);
			if (tracker != null && tracker.targetId == enemy.id()) {
				tracker.succeed(enemy.pos);
			}
		}
	}

	/** 快速觉察：搜索是否免回合（剑术大师 + 持有快速觉察） */
	public static boolean freeSearch(Hero hero) {
		return hero.subClass == HeroSubClass.SWORD_MASTER && hero.hasTalent(Talent.DU_SWIFT_AWARENESS);
	}

	/** 快速觉察：搜索额外揭露的目标数（+2 额外 1 敌 / +3 额外 2 敌） */
	public static int swiftSearchTargets(Hero hero) {
		if (hero.subClass != HeroSubClass.SWORD_MASTER || !hero.hasTalent(Talent.DU_SWIFT_AWARENESS)) return 0;
		int pts = hero.pointsInTalent(Talent.DU_SWIFT_AWARENESS);
		if (pts >= 3) return 2;
		if (pts >= 2) return 1;
		return 0;
	}

	/** 快速觉察：搜索范围 +1（仅 +3） */
	public static boolean swiftSearchRangeBonus(Hero hero) {
		return hero.subClass == HeroSubClass.SWORD_MASTER
				&& hero.pointsInTalent(Talent.DU_SWIFT_AWARENESS) >= 3;
	}

	/** 刺剑武技（Feint）位移开始：挂格挡效果 */
	public static void onFeintJump(Hero hero) {
		if (hero != null && hero.subClass == HeroSubClass.SWORD_MASTER
				&& hero.hasTalent(Talent.DU_COUNTER_GUARD)) {
			Buff.affect(hero, FeintGuardBuff.class, 3f);
		}
	}

	/** 刺剑武技（Feint）位移落地：移除格挡效果 */
	public static void onFeintLand(Hero hero) {
		if (hero == null) return;
		FeintGuardBuff guard = hero.buff(FeintGuardBuff.class);
		if (guard != null) guard.detach();
	}
}
