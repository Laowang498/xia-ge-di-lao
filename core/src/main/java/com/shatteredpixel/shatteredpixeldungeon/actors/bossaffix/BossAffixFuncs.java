/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条统一入口（所有战斗挂钩单点）。
 *
 * 生效条件：Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)。
 * - 血量：bossHp()（在 BOSS 初始化器内按"初始血量×倍率 + 更强BOSS增量"计算）；
 * - 词条：applyToBoss()（BOSS 生成时掷 3 条不重复词条并挂 BossAffixBuff）；
 * - 战斗：drMultiplier / accuracyMultiplier / rageMultiplier / trueBladePart /
 *         applyTrueDamage / onBossLifesteal / onBossDamaged / onBossBattleStart / onSummon；
 * - 魔抗：bossMagicResistRoll()（绝命头目/词条挑战开启时，所有 BOSS 随楼层获得魔抗，每次受魔法伤害掷点）；
 * - 显示：descriptionAddon()（供 Mob.info 追加）。
 *
 * 注意（BUG 记忆）：BOSS 的 damage() 常被阶段无敌/护盾/锁血拦截，吸血按"实际掉血"结算，
 * 不得假定 damage 一定扣血。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BossToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathMarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CityBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DelayedRockFall;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SuperGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayDeque;
import java.util.ArrayList;

public class BossAffixFuncs {

	// ==================== 生成 ====================

	/**
	 * 计算 BOSS 最终血量：初始血量 × 倍率 + 更强BOSS增量（加法叠加、不复合乘）。
	 * 倍率：depth 5 → 1.5（首个BOSS）；其余 BOSS 层 → 2.0。非 BOSS 层/未开挑战时退回原值。
	 */
	public static int bossHp(int base, int strongerDelta){
		int stronger = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? strongerDelta : 0;
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && Dungeon.bossLevel()){
			float m = (Dungeon.depth == 5) ? 1.5f : 2.0f;
			return Math.round(base * m) + stronger;
		}
		return base + stronger;
	}

	/** BOSS 生成时掷词条（幂等：已有 BossAffixBuff 则跳过；未开挑战或对弈关卡内不挂）。 */
	public static void applyToBoss(Mob boss){
		if (boss == null || boss.chessUnit != null
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) return;
		if (!Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) return;
		if (boss.buff(BossAffixBuff.class) != null) return;
		BossAffixBuff b = Buff.affect(boss, BossAffixBuff.class);
		// 逐 BOSS 的词条排除规则（用户设定）：
		// 矮人王二阶段护盾固定为 HT，额外护盾会打破"下一波召唤阈值"的数值平衡 → 排除能量护盾词条
		// 古神（Yog-Dzewa）排除「增援」（用户设定：增援不会出现在古神身上）
		// 终结机器人（RZB-YQ60）排除「陷阱大师」（用户设定 2026-10-15：终结机器人不会出现陷阱大师词条）
		// 克苏鲁排除「陷阱大师」（用户设定 2026-10-29）
		// 克苏鲁排除「适应」：祂自带自身适应（同类 -40%、4 回合），再挂词条适应会顶掉自身适应（用户设定 2026-10-30）
		ArrayList<Integer> exclude = new ArrayList<>();
		if (boss instanceof CityBoss) exclude.add(BossAffix.ENERGY_SHIELD.id());
		if (boss instanceof YogDzewa) exclude.add(BossAffix.REINFORCEMENT.id());
		if (boss instanceof RZBBoss) exclude.add(BossAffix.TRAP_MASTER.id());
		if (boss instanceof Cthulhu) {
			exclude.add(BossAffix.TRAP_MASTER.id());
			exclude.add(BossAffix.ADAPT.id());
		}
		if (boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci) {
			exclude.add(BossAffix.ADAPT.id());
		}

		//2026-10-25 魅力·神秘商人「未来BOSS」：优先消费预掷并锁定的 3 条词条。
		//预掷结果只在本层 BOSS 生成时消费一次；若与本 BOSS 的排除项冲突则剔除并补足。
		int[] preview = null;
		if (Dungeon.charmBossPreviewDepth == Dungeon.depth
				&& Dungeon.charmBossPreviewAffixIds != null
				&& Dungeon.charmBossPreviewAffixIds.length >= 3){
			preview = Dungeon.charmBossPreviewAffixIds;
			Dungeon.charmBossPreviewDepth = -1;
			Dungeon.charmBossPreviewAffixIds = null;
		}

		if (preview != null){
			ArrayList<Integer> ids = new ArrayList<>();
			for (int id : preview){
				if (exclude.contains(id)) continue;
				if (BossAffix.byId(id) == null) continue;
				if (!ids.contains(id)) ids.add(id);
			}
			if (ids.size() < 3){
				for (int id : BossAffix.random3(exclude)){
					if (!ids.contains(id)) ids.add(id);
					if (ids.size() >= 3) break;
				}
			}
			if (ids.size() >= 3){
				b.setIds(new int[]{ids.get(0), ids.get(1), ids.get(2)});
			} else {
				//兜底：预掷词条全部被本 BOSS 排除，退回完全随机
				b.setIds(BossAffix.random3(exclude));
			}
		} else {
			b.setIds(BossAffix.random3(exclude));
		}
	}

	/** 该单位是否带有指定 BOSS 词条。 */
	public static boolean has(Char ch, BossAffix affix){
		if (ch == null || (ch instanceof Mob && ((Mob) ch).chessUnit != null)
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) {
			return false;
		}
		BossAffixBuff b = ch.buff(BossAffixBuff.class);
		return b != null && b.has(affix);
	}

	// ==================== 防御 / 命中 ====================

	/** 更强的免疫：防御翻倍。 */
	public static float drMultiplier(Char ch){
		return has(ch, BossAffix.IMMUNE) ? 2f : 1f;
	}

	/** 精准翻倍。 */
	public static float accuracyMultiplier(Char ch){
		return has(ch, BossAffix.ACCURACY) ? 2f : 1f;
	}

	// ==================== 攻击方（BOSS/召唤物）====================

	/**
	 * 愤怒：每损失 5% 生命值，造成伤害 +2%。
	 * 寒意（冰冻药水造成的冻伤 Chill）：**暂时中断**愤怒增伤（倍率回 1）；寒意结束后自动按当前
	 * 已损失生命重新计算、恢复增伤（无需额外恢复逻辑）。
	 */
	public static float rageMultiplier(Mob boss){
		if (boss == null || !has(boss, BossAffix.RAGE)) return 1f;
		if (boss.buff(Chill.class) != null) return 1f; //寒意中断
		int lostPct = (int)((boss.HT - boss.HP) * 100f / Math.max(1, boss.HT));
		int tiers = lostPct / 5;
		if (tiers <= 0) return 1f;
		return 1f + 0.02f * tiers;
	}

	/** 愤怒当前生效层数（每损失 5% 生命 1 层，0~20）；寒意期间中断返回 0。 */
	public static int rageTiers(Mob boss){
		if (boss == null || !has(boss, BossAffix.RAGE)) return 0;
		if (boss.buff(Chill.class) != null) return 0; //寒意中断：粒子同步停止
		int lostPct = (int)((boss.HT - boss.HP) * 100f / Math.max(1, boss.HT));
		int tiers = lostPct / 5;
		return Math.max(0, Math.min(20, tiers));
	}

	/**
	 * 刷新 BOSS 身上的愤怒粒子密度（层数越高越密，0 层停止）：
	 * 未带愤怒词条（或非 Mob）时静默置 0；sprite 未挂接时跳过。
	 */
	public static void refreshRageVisual(Char ch){
		if (ch == null || ch.sprite == null) return;
		if (!ch.isAlive() || !(ch instanceof Mob)){
			ch.sprite.setRageStacks( 0 );
			return;
		}
		ch.sprite.setRageStacks( rageTiers( (Mob) ch ) );
	}

	/**
	 * 真实刀刃：返回本次攻击应追加的真实伤害数值（预护甲伤害的 25%；无词条返回 0）。
	 * 口径：追加真实伤害（同项目既有"牢笼 30% 真实伤害"写法）——该部分在 attack 内加在护甲结算之后，
	 * 因此不经过护甲；其余正常伤害仍照常受护甲减免。
	 */
	public static int trueBladePart(Mob boss, float preArmorDmg){
		if (boss == null || preArmorDmg <= 0f) return 0;
		if (!has(boss, BossAffix.TRUE_BLADE)) return 0;
		return Math.max(1, Math.round(preArmorDmg * 0.25f));
	}

	/** 召唤物增幅：被增幅的召唤物攻击 ×1.5。 */
	public static float summonDamageMultiplier(Char attacker){
		if (attacker == null) return 1f;
		return attacker.buff(BossSummonBoost.class) != null ? 1.5f : 1f;
	}

	/** 泣血：按对英雄造成的实际掉血回复 50%。 */
	public static void onBossLifesteal(Mob boss, int hpLost){
		if (boss == null || hpLost <= 0) return;
		if (!has(boss, BossAffix.LIFESTEAL)) return;
		int heal = Math.round(hpLost * 0.5f);
		if (heal > 0) boss.heal(heal);
	}

	// ==================== 防守方（BOSS 受伤）====================

	/**
	 * 适应：效果最长持续的 BOSS 回合数。
	 * 新设定 2026-10-18（用户口径："适应现在改为效果最多持续 4 回合，4 回合后恢复正常"）：
	 * 计时只在 BOSS 回合推进（见 onBossBattleTurn），同类受击的累加**不会刷新**计时，
	 * 因此窗口绝不会被延长 —— 到 4 回合必定归零恢复正常。
	 */
	private static final int ADAPT_MAX_TURNS = 4;

	/** 适应：同类伤害每次累加 -40%（换类归零），复用 CrystalScorpion 的分桶口径。 */
	public static int onBossDamaged(Char victim, int dmg, Object src){
		if (victim == null || dmg <= 0 || victim.trueDamageFloat) return dmg;
		BossAffixBuff b = victim.buff(BossAffixBuff.class);
		if (b == null || !b.has(BossAffix.ADAPT)) return dmg;

		String type = damageType(src);
		if (type.equals(b.adaptType())){
			b.setAdaptReduction(Math.min(1f, b.adaptReduction() + 0.4f));
		} else {
			b.setAdaptType(type);
			b.setAdaptReduction(0f);
			//换类 = 重新开始一段适应：计时窗口一并归零（新设定 2026-10-18）
			b.setAdaptTurns(0);
		}
		return applyAdaptation(b, dmg);
	}

	/** Grim contributes to the same hit: reuse its resistance without ticking/resetting ADAPT. */
	public static int adaptSameHit(Char victim, int bonus, Object src){
		if (bonus <= 0 || victim.trueDamageFloat) return bonus;
		BossAffixBuff b = victim.buff(BossAffixBuff.class);
		if (b == null || !b.has(BossAffix.ADAPT) || !damageType(src).equals(b.adaptType())) return bonus;
		return applyAdaptation(b, bonus);
	}

	private static int applyAdaptation(BossAffixBuff b, int dmg) {
		return b.adaptReduction() > 0f ? Math.round(dmg * (1f - b.adaptReduction())) : dmg;
	}

	/**
	 * 「适应 ADAPT」是否已把当前伤害类型累加到满（= 对该类型完全免疫）。
	 *
	 * 迁因（2026-10-15 用户口径）：原先累加到 100% 时靠 `Math.round(dmg * 0)` 把伤害**静默减到 0**。
	 * 这种"静默 0 化"没有任何语义标记，极易被下游机制误判为"这次伤害已经正常结算"——
	 * 矮人王二阶段的削盾保底（`damage(shielding(), KingDamager)`）就因此条件恒真、同帧死循环卡死
	 * （见 BUG-20261015-13 / BUG 026 同型）。现改为**显式的「无敌」语义**：
	 * 由 Char.damage 走与 `isInvulnerable` 完全相同的规范分支（飘「无敌」+ 整段跳过伤害结算）。
	 *
	 * 机制豁免（口径与「水银」immuneNegative 完全一致）：伤害延缓 `Viscosity.DeferedDamage` 是
	 * 矮人王三阶段的自身机制载体（把本回合伤害延后结算），若被"无敌"拦截会让其三阶段伤害凭空消失，
	 * 故不参与本判定。（矮人王二阶段的削盾通道 `KingDamager` 已在 DwarfKing.damage 内直达处理，不经此处。）
	 */
	public static boolean adaptImmune(Char victim, Object src){
		if (victim == null || src == null) return false;
		//真实伤害(trueDamageFloat 通道)豁免：与 onBossDamaged / magicWard / 水晶限伤等同款口径
		//（否则"完全适应"会把本想绕过减免的真实伤害也一并挡掉 = 回归）。
		if (victim.trueDamageFloat) return false;
		if (src instanceof Viscosity.DeferedDamage) return false;
		BossAffixBuff b = victim.buff(BossAffixBuff.class);
		if (b == null || !b.has(BossAffix.ADAPT)) return false;
		return b.adaptReduction() >= 1f;
	}

	/**
	 * 自适应伤害分桶（与 CrystalScorpion 同口径）：火/毒/电/冰/魔法/物理/其他。
	 * 元素判定必须先于魔法判定——两把法杖本身也在 AntiMagic.RESISTS 集合内。
	 */
	private static String damageType(Object src){
		if (src == null) return "other";
		if (src instanceof Burning) return "fire";
		if (src instanceof Poison || src instanceof Corrosion) return "poison";
		if (src instanceof WandOfLightning) return "shock";
		if (src instanceof WandOfFrost) return "ice";
		if (AntiMagic.RESISTS.contains(src.getClass())) return "magic";
		if (src instanceof Char || src instanceof MissileWeapon) return "physical";
		return "other";
	}

	// ==================== 水银（战斗前 20 回合免疫大部分负面效果） ====================

	/**
	 * 水银：战斗开始后的前 20 回合内免疫大部分负面效果（由 Buff.append / Buff.attachTo 调用）。
	 * 命中免疫返回 true（调用方不附加该 Buff；append 侧以"设 target 不入列表"的幽灵实例返回，
	 * 与「负面状态免疫」同款防崩溃范式），并飘一次「免疫」字样。
	 * 窗口口径：battleTurn ≤ 20（战斗开始后按 BOSS 自身行动回合计数；第 21 回合起恢复）。
	 * 机制豁免：矮人王三阶段的「伤害延缓」（Viscosity.DeferedDamage）为其自身机制载体
	 * （玩家无法向 BOSS 施加该类），若被拦截会令其三阶段伤害凭空消失，故不免疫。
	 */
	public static boolean immuneNegative(Char ch, Class<?> buffClass){
		if (ch == null) return false;
		if (buffClass != null && Viscosity.DeferedDamage.class.isAssignableFrom(buffClass)) return false;
		//不可免除（玩家口径 2026-10-13）：死亡笔记（DeathMarkBuff，已改为可净化的负面类型，这里显式放行水银免疫）
		//与灵魂束缚（SoulBind）——窗口内须照常施加（如剑术大师「防守反击」把魂锁链弹回 BOSS 时）。
		if (buffClass != null && (DeathMarkBuff.class.isAssignableFrom(buffClass)
				|| SoulBind.class.isAssignableFrom(buffClass))) return false;
		BossAffixBuff b = ch.buff(BossAffixBuff.class);
		if (b == null || !b.has(BossAffix.QUICKSILVER)) return false;
		if (b.battleTurn() > 20) return false;
		if (ch.sprite != null){
			ch.sprite.showStatus(CharSprite.POSITIVE, "免疫");
		}
		return true;
	}

	// ==================== 战斗回合（落石 / 增援 计时） ====================

	/** 增援：每只独立 12% 概率为精英（随机 ChampionEnemy，同「精英守卫」）。 */
	private static final float REINFORCE_ELITE_CHANCE = 0.12f;

	/**
	 * BOSS 当前阶段数（通用血量口径，用户确认）：生命值 &gt; 50% 为 1 阶段，≤ 50% 为 2 阶段。
	 * 用于「增援」波数上限：一阶段至多 1 波、二阶段至多 2 波（矮人王等内部多阶段 BOSS 仍按此口径，至多 2 波）。
	 */
	private static int bossPhaseCount(Mob boss){
		return (boss.HP * 2 <= boss.HT) ? 2 : 1;
	}

	/**
	 * 战斗回合推进（BossAffixBuff.act() 内调用，战斗开始后每 BOSS 行动回合 +1）：
	 * - 落石：每 8 回合标记一次（第 8、16、24… 回合，下回合落石）；
	 * - 增援：首波第 8 回合，之后每 8 回合一波（16、24…）；
	 *   总波数 = BOSS 当前阶段数（1 阶段至多 1 波、2 阶段至多 2 波；中途进入 2 阶段则从下一个 8 回合节点补发）；
	 * - 适应：本段适应已持续回合数 +1，满 {@link #ADAPT_MAX_TURNS} 回合后减免归零、恢复正常（新设定 2026-10-18）。
	 */
	public static void onBossBattleTurn(Char boss, int turn){
		if (boss == null || Dungeon.level == null) return;
		if (!(boss instanceof Mob)) return;
		Mob m = (Mob) boss;
		if (m.HP <= 0) return;
		BossAffixBuff b = m.buff(BossAffixBuff.class);
		if (b == null) return;

		//落石：每 8 回合标记一次（感叹号预警，下回合落石）
		if (b.has(BossAffix.ROCKFALL) && turn > 0 && turn % 8 == 0){
			markRockfall(m, b);
		}

		//增援：首波第 8 回合，之后每 8 回合一波；总波数上限 = 当前阶段数
		if (b.has(BossAffix.REINFORCEMENT) && turn % 8 == 0){
			if (b.reinforceWaves() < bossPhaseCount(m)){
				spawnReinforcementWave(m, b);
			}
		}

		//适应（新设定 2026-10-18）：效果"最多持续 4 回合，4 回合后恢复正常"。
		//只在回合推进时计时；同类受击的累加不会刷新它 → 到点必归零（类型与减免一并清空，回到未适应状态）。
		if (b.has(BossAffix.ADAPT) && (b.adaptReduction() > 0f || b.adaptTurns() > 0)){
			int t = b.adaptTurns() + 1;
			if (t >= ADAPT_MAX_TURNS){
				b.setAdaptTurns(0);
				b.setAdaptType(null);
				b.setAdaptReduction(0f);
			} else {
				b.setAdaptTurns(t);
			}
		}
	}

	// ==================== 落石 ====================

	/** 落石：标记格过滤（可通行、非实心；墙/悬崖/关闭门自然被截断）。 */
	private static boolean rockfallMarkable(int cell){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell] && !Dungeon.level.solid[cell];
	}

	/**
	 * 落石：标记玩家所在的一排（横向整行）全部可通行空格为感叹号预警；
	 * 每第 3 次触发（第 3、6、9… 次）额外加入玩家所在列左右相邻的两整列（十字带）。
	 * 下回合由 RockfallRockfall（延迟落石，挂 BOSS、delay=1）对其中玩家阵营单位结算 20~40 物理。
	 */
	private static void markRockfall(Mob boss, BossAffixBuff b){
		if (Dungeon.hero == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int px = Dungeon.hero.pos % w;
		int py = Dungeon.hero.pos / w;

		int trig = b.incrementRockfallTriggers();
		boolean strong = trig % 3 == 0; //每触发 2 次，下一次（第 3、6、9… 次）为强化形态

		ArrayList<Integer> cells = new ArrayList<>();
		for (int x = 0; x < w; x++){
			int c = py * w + x;
			if (rockfallMarkable(c)) cells.add(c);
		}
		if (strong){
			for (int dx = -1; dx <= 1; dx += 2){
				int cx = px + dx;
				if (cx < 0 || cx >= w) continue;
				for (int y = 0; y < h; y++){
					int c = y * w + cx;
					if (cells.contains(c)) continue;
					if (rockfallMarkable(c)) cells.add(c);
				}
			}
		}
		if (cells.isEmpty()) return;

		for (int c : cells){
			GameScene.targetedCell(c, 1f); //落石式感叹号预警
		}
		Buff.append(boss, RockfallRockfall.class, 1f).setRockPositions(cells);
	}

	/**
	 * 落石延迟结算：挂 BOSS、delay=1，下回合逐格落石。
	 * 格上玩家阵营单位（英雄/友军）按固定命中 50 骰法判定；命中后 20~40 物理（过目标防御减免），
	 * 伤害源＝BOSS（本 buff 的 target）；BOSS 自身/敌方/中立不受影响。BOSS 死亡则随 buff 清除、不发落石。
	 */
	public static class RockfallRockfall extends DelayedRockFall {

		@Override
		public void affectChar(Char ch){
			if (ch == null || !ch.isAlive()) return;
			if (target == null) return;
			//只打玩家阵营（英雄/友军）；BOSS 自身与敌方/中立单位安全
			if (ch != Dungeon.hero && ch.alignment != Char.Alignment.ALLY) return;

			//命中判定：固定命中 50 骰法（与 BoomZombie「命中 20」同款；含升阶挑战缩放）
			float statMod = AscensionChallenge.statModifier(target);
			float acuRoll = Random.Float(50f) * statMod;
			if (acuRoll < Random.Float(Math.max(0, ch.defenseSkill(target)))
					* AscensionChallenge.statModifier(ch)){
				return; //未命中
			}
			int dmg = Math.max(0, Random.NormalIntRange(20, 40) - ch.drRoll());
			ch.damage(dmg, target);
			//英雄致死：记录死因（同 DM300 落石口径）
			if (ch == Dungeon.hero && !ch.isAlive()){
				Dungeon.fail( target );
			}
		}
	}

	// ==================== 增援 ====================

	/**
	 * 增援：在 BOSS 房四角各刷新 1 只本层随机怪（同波同种、每只 12% 精英、视作召唤物）。
	 * 无掉落无经验（EXP=0 + clearLoot + BossReinforcementTag 跳过 rollToDropLoot 三重保险）；
	 * 受「召唤物增幅」词条增幅（onSummon）；成功刷出 ≥1 只才计一波，池为空/四角不可用则跳过不计数。
	 */
	private static void spawnReinforcementWave(Mob boss, BossAffixBuff b){
		ArrayList<Class<? extends Mob>> pool = MobSpawner.getMobRotation(Dungeon.depth, Dungeon.level);
		if (pool == null || pool.isEmpty()){
			pool = MobSpawner.rareMobPool(Dungeon.depth); //兜底：稀有池
		}
		if (pool == null || pool.isEmpty()) return;

		Class<? extends Mob> type = Random.element(pool);
		if (type == null) return;
		ArrayList<Integer> corners = roomCornerCells(boss);
		if (corners.isEmpty()) return;

		boolean spawned = false;
		for (int cell : corners){
			if (Actor.findChar(cell) != null) continue;
			Mob m = Reflection.newInstance(type);
			if (m == null) continue;
			m.pos = cell;
			m.state = m.HUNTING;
			m.EXP = 0;
			m.maxLvl = 0;
			m.clearLoot();
			//12% 概率随机精英效果（同「精英守卫」）
			if (Random.Float(1f) < REINFORCE_ELITE_CHANCE){
				Buff.affect(m, Random.element(CHAMPIONS));
			}
			GameScene.add(m);
			Dungeon.level.occupyCell(m);
			//召唤物标记（隐藏）+ 增援标记（BOSS 死亡清场 / 零掉落判定）
			Buff.affect(m, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark.class);
			Buff.affect(m, BossReinforcementTag.class);
			//召唤物增幅（BOSS 带「召唤物增幅」时 +100% 生命、+50% 攻击）
			onSummon(boss, m);
			spawned = true;
		}
		if (spawned) b.incrementReinforceWaves();
	}

	/**
	 * 增援落点：BOSS 房四角（房间内缩 1 格；无标准房间/自定义竞技场退化为 BOSS 连通域外接矩形四角），
	 * 各角取最近可用空格；角位不可用/被占/重复则跳过该角（不刷不崩）。
	 */
	private static ArrayList<Integer> roomCornerCells(Mob boss){
		ArrayList<Integer> result = new ArrayList<>();
		int w = Dungeon.level.width();

		int minX = -1, minY = -1, maxX = -1, maxY = -1;

		//优先：BOSS 所在房间（RegularLevel）的矩形四角
		if (Dungeon.level instanceof RegularLevel){
			int bx = boss.pos % w;
			int by = boss.pos / w;
			Room room = null;
			for (Room r : ((RegularLevel) Dungeon.level).rooms()){
				if (bx >= r.left && bx <= r.right && by >= r.top && by <= r.bottom){
					room = r;
					break;
				}
			}
			if (room != null){
				minX = room.left;
				minY = room.top;
				maxX = room.right;
				maxY = room.bottom;
			}
		}

		//退化：BOSS 所在可通行连通域的外接矩形（BFS 限 200 格，防极端地图卡顿）
		if (minX < 0){
			int len = Dungeon.level.length();
			boolean[] seen = new boolean[len];
			ArrayDeque<Integer> queue = new ArrayDeque<>();
			int count = 0;
			int sx = boss.pos % w, sy = boss.pos / w;
			minX = maxX = sx;
			minY = maxY = sy;
			seen[boss.pos] = true;
			queue.add(boss.pos);
			while (!queue.isEmpty() && count < 200){
				int c = queue.poll();
				count++;
				int cx = c % w, cy = c / w;
				minX = Math.min(minX, cx); maxX = Math.max(maxX, cx);
				minY = Math.min(minY, cy); maxY = Math.max(maxY, cy);
				for (int i : PathFinder.NEIGHBOURS4){
					int n = c + i;
					if (n < 0 || n >= len || seen[n]) continue;
					if (Math.abs((n % w) - cx) > 1) continue; //防止左右边界串行
					if (!Dungeon.level.passable[n] || Dungeon.level.solid[n]) continue;
					seen[n] = true;
					queue.add(n);
				}
			}
		}

		//四角各内缩 1 格（过小矩形夹紧到中心线）
		int l = minX + 1, t = minY + 1, r = maxX - 1, bt = maxY - 1;
		if (l > r){ l = r = (minX + maxX) / 2; }
		if (t > bt){ t = bt = (minY + maxY) / 2; }

		int[][] anchors = { {l, t}, {r, t}, {l, bt}, {r, bt} };
		for (int[] a : anchors){
			int c = nearestFreeCell(a[0], a[1], boss);
			if (c >= 0 && !result.contains(c)) result.add(c);
		}
		return result;
	}

	/** 从锚点环形扩散（半径≤5）找最近可用空格：可通行非实心、非门、非传送/入口出口、无角色、非未开门锁房。 */
	private static int nearestFreeCell(int x0, int y0, Mob boss){
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		for (int rad = 0; rad <= 5; rad++){
			for (int dy = -rad; dy <= rad; dy++){
				for (int dx = -rad; dx <= rad; dx++){
					if (Math.max(Math.abs(dx), Math.abs(dy)) != rad) continue; //只取该半径的环
					int x = x0 + dx, y = y0 + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = y * w + x;
					if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
					int terrain = Dungeon.level.map[c];
					if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR) continue;
					if (c == boss.pos) continue;
					if (Dungeon.hero != null && c == Dungeon.hero.pos) continue;
					if (Actor.findChar(c) != null) continue;
					if (c == Dungeon.level.entrance || c == Dungeon.level.exit) continue;
					if (isTransitionCell(c)) continue;
					if (Dungeon.level.isInUnopenedLockedRoom(c)) continue;
					return c;
				}
			}
		}
		return -1;
	}

	/** 增援：BOSS 死亡后，场上全部存活增援一并死亡（无掉落无经验；无 BossAffixBuff，不会触发二次清场）。 */
	private static void killReinforcements(Mob boss){
		if (Dungeon.level == null || Dungeon.level.mobs == null) return;
		//先拷贝再逐个击杀（mobs 为 HashSet，die() 会改动它，迭代中直接删会 CME）
		ArrayList<Mob> toKill = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs){
			if (m == null || m == boss || !m.isAlive()) continue;
			if (m.buff(BossReinforcementTag.class) != null) toKill.add(m);
		}
		for (Mob m : toKill){
			if (m.isAlive()) m.die(boss);
		}
	}

	// ==================== 精英守卫 ====================

	@SuppressWarnings("unchecked")
	private static final Class<?extends ChampionEnemy>[] CHAMPIONS = new Class[]{
			ChampionEnemy.Blazing.class,
			ChampionEnemy.Projecting.class,
			ChampionEnemy.AntiMagic.class,
			ChampionEnemy.Giant.class,
			ChampionEnemy.Blessed.class,
			ChampionEnemy.Growing.class,
	};

	/**
	 * 战斗开始（BOSS 首次上血条）时调用：处理全部「开局型」词条。
	 * - 能量护盾：挂永续护盾（最大生命 25%），仅发放一次；
	 * - 毒雾弥漫：开始回合计时（第 4 回合首触发）；
	 * - 陷阱大师：在 BOSS 所在房间约 55% 的可放置地面布置陷阱（默认全部显型；仅「绝命头目」下 20% 隐藏；BOSS 死亡后消失）；
	 * - 精英守卫：在 BOSS 相邻空格生成 2 个稀有单位（图鉴稀有怪物）+ 随机精英效果。
	 */
	public static void onBossBattleStart(Mob boss){
		if (boss == null) return;
		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b == null) return;

		// 水银/落石/增援：战斗回合计数启动（幂等；读档后再次上血条不会重置）
		b.markBattleStarted();

		// 能量护盾：开局最大生命 25% 的永续护盾
		if (b.has(BossAffix.ENERGY_SHIELD) && !b.shieldInitialized()){
			b.markShieldInitialized();
			BossEnergyShieldBuff shield = Buff.affect(boss, BossEnergyShieldBuff.class);
			shield.setShield(Math.max(1, Math.round(boss.HT * 0.25f)));
		}

		// 毒雾弥漫：开始计时
		if (b.has(BossAffix.POISON_FOG) && !b.poisonFogStarted()){
			b.markPoisonFogStarted();
		}

		// 陷阱大师：布置陷阱
		if (b.has(BossAffix.TRAP_MASTER) && !b.trapsSpawned()){
			b.markTrapsSpawned();
			placeTraps(boss);
		}

		// 精英守卫（既有）
		if (b.has(BossAffix.ELITE_GUARD) && !b.guardsSpawned()){
			b.markGuardsSpawned();
			spawnEliteGuards(boss);
		}
	}

	private static void spawnEliteGuards(Mob boss){
		if (Dungeon.level == null) return;

		//精英守卫：召唤稀有单位（图鉴稀有怪物，按楼层过滤）+ 随机精英效果
		ArrayList<Class<? extends Mob>> pool = MobSpawner.rareMobPool(Dungeon.depth);
		if (pool == null || pool.isEmpty()){
			//兜底：稀有池为空时回退本层普通刷怪池
			pool = MobSpawner.getMobRotation(Dungeon.depth, Dungeon.level);
		}
		if (pool == null || pool.isEmpty()) return;

		ArrayList<Integer> cells = adjacentFreeCells(boss.pos);
		if (cells.isEmpty()) return;

		for (int i = 0; i < 2 && !cells.isEmpty(); i++){
			int cell = Random.element(cells);
			cells.remove((Integer) cell);

			Mob m = Reflection.newInstance(Random.element(pool));
			if (m == null) continue;
			m.pos = cell;
			m.state = m.HUNTING;
			Buff.affect(m, Random.element(CHAMPIONS));
			GameScene.add(m);
			//召唤物标记（隐藏）：心之钢·击杀召唤怪物不叠层（口径见 actors/mobs/SummonTags）
			Buff.affect(m, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark.class);
			Dungeon.level.occupyCell(m);
		}
	}

	private static ArrayList<Integer> adjacentFreeCells(int pos){
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null) return cells;
		for (int i : PathFinder.NEIGHBOURS8){
			int c = pos + i;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (Dungeon.level.passable[c] && Actor.findChar(c) == null) cells.add(c);
		}
		return cells;
	}

	// ==================== 毒雾弥漫 ====================

	/**
	 * 毒雾弥漫：在 BOSS 相邻 8 格（排除实心格）各生成一团毒气（体积 1000，等同毒气药水碎裂）。
	 * 2026-10-10：改用 BossToxicGas —— 毒雾固定存在 6 回合后整雾清除（重复播种刷新计时）；
	 * BOSS 死亡时由 onBossDeath 触发 2 回合内逐渐消散。
	 */
	public static void poisonFogTick(Char boss, int turn){
		if (boss == null || boss.HP <= 0) return;
		if (Dungeon.level == null) return;
		if (!has(boss, BossAffix.POISON_FOG)) return;

		int w = Dungeon.level.width();
		int px = boss.pos % w;
		int py = boss.pos / w;

		BossToxicGas gas = null;
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = boss.pos + i;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Math.abs((cell % w) - px) > 1 || Math.abs((cell / w) - py) > 1) continue;
			if (Dungeon.level.solid[cell]) continue;
			gas = Blob.seed(cell, 1000, BossToxicGas.class);
			GameScene.add(gas);
		}
		if (gas != null) gas.refreshLife();
	}

	// ==================== 陷阱大师 ====================

	/**
	 * 陷阱池：排除会扰乱关卡结构/生成单位的陷阱（传送/扭曲/召唤/传送门等），
	 * 并排除「即死陷阱」（GrimTrap）与「诅咒陷阱」（CursingTrap）——玩家设定 2026-10-15：
	 * 陷阱大师不会出现即死陷阱、诅咒陷阱（解离/塌方等同样可致死的陷阱也未列入池内）。
	 */
	@SuppressWarnings("unchecked")
	private static final Class<? extends Trap>[] TRAP_POOL = new Class[]{
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap.class,
	};

	/**
	 * 陷阱大师：以 BOSS 为中心的「可通行连通域」（= 所在房间/竞技场）中，
	 * 随机选取约 55% 的可放置格布置陷阱（例：可放置格 100 个 → 布置 55 个；玩家设定 2026-10-15：由 70% 削弱至 55%）。
	 * 显型规则（玩家设定 2026-10-15）：**默认全部显型**；仅开启「绝命头目」挑战（Challenges.STRONGER_BOSSES）
	 * 时保留 20% 隐藏（其余 80% 仍显型），隐藏陷阱统一为 SECRET_TRAP，可被「探地卷轴」显型。
	 * 排除 BOSS/英雄所在格、门、入口/出口/传送格、已有陷阱/植物/物品堆/单位格；
	 * 陷阱类型取自 TRAP_POOL（已排除即死陷阱/诅咒陷阱）。
	 * 放置的格子与原地形会记录到词条 Buff，供 BOSS 死亡时清除（见 onBossDeath）。
	 */
	public static void placeTraps(Mob boss){
		if (boss == null || Dungeon.level == null) return;

		int len = Dungeon.level.length();
		int w = Dungeon.level.width();

		// BFS 收集连通域（上限 200 格，防止极端地图卡顿）
		boolean[] seen = new boolean[len];
		ArrayList<Integer> area = new ArrayList<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		if (boss.pos < 0 || boss.pos >= len) return;
		seen[boss.pos] = true;
		queue.add(boss.pos);
		while (!queue.isEmpty() && area.size() < 200){
			int c = queue.poll();
			area.add(c);
			for (int i : PathFinder.NEIGHBOURS4){
				int n = c + i;
				if (n < 0 || n >= len || seen[n]) continue;
				if (!Dungeon.level.passable[n] || Dungeon.level.solid[n]) continue;
				if (Math.abs((n % w) - (c % w)) > 1) continue; // 防止左右边界串行
				seen[n] = true;
				queue.add(n);
			}
		}

		// 过滤可放置格
		ArrayList<Integer> valid = new ArrayList<>();
		for (int c : area){
			if (c == boss.pos) continue;
			if (Dungeon.hero != null && c == Dungeon.hero.pos) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Dungeon.level.traps.get(c) != null) continue;
			if (Dungeon.level.plants.get(c) != null) continue;
			if (Dungeon.level.heaps.get(c) != null) continue;
			if (Actor.findChar(c) != null) continue;
			if (Dungeon.level.map[c] == Terrain.DOOR || Dungeon.level.map[c] == Terrain.OPEN_DOOR) continue;
			if (c == Dungeon.level.entrance || c == Dungeon.level.exit) continue;
			if (isTransitionCell(c)) continue;
			valid.add(c);
		}

		Random.shuffle(valid);
		// 55% 的地块（玩家设定 2026-10-15：由 70% 削弱至 55%）
		int count = Math.round(valid.size() * 0.55f);
		// 显型规则：默认全部显型；仅「绝命头目」挑战下保留 20% 隐藏（valid 已洗牌 ⇒ 取前 20% 即随机）
		int hideCount = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? Math.round(count * 0.2f) : 0;
		int[] placedCells = new int[count];
		int[] placedTerrains = new int[count];
		int placed = 0;
		for (int i = 0; i < count; i++){
			int cell = valid.get(i);
			Trap trap = Reflection.newInstance(Random.element(TRAP_POOL));
			if (trap == null) continue;
			if (i < hideCount){
				// 绝命头目：20% 隐藏（pos 尚未落位，避免 hide() 内部 updateMap 打到 0 号格）
				trap.visible = false;
			} else {
				// 其余全部显型
				trap.visible = true;
			}
			Dungeon.level.setTrap(trap, cell);
			placedCells[placed] = cell;
			placedTerrains[placed] = Dungeon.level.map[cell]; // 先记录原地形，再改为陷阱地形
			placed++;
			Dungeon.level.map[cell] = trap.visible ? Terrain.TRAP : Terrain.SECRET_TRAP;
			// 标记为可发现，确保「探地卷轴」能显型隐藏陷阱
			Dungeon.level.discoverable[cell] = true;
			Dungeon.level.updateCellFlags(cell);
			GameScene.updateMap(cell);
		}

		// 记录到词条 Buff，供 BOSS 死亡时清除
		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b != null){
			b.setTrapCells(java.util.Arrays.copyOf(placedCells, placed), java.util.Arrays.copyOf(placedTerrains, placed));
		}
	}

	// ==================== 陷阱大师：BOSS 死亡清理 ====================

	/**
	 * BOSS 死亡清理：
	 * - 毒雾弥漫：场上 BossToxicGas 进入 2 回合逐渐消散（每回合减半，2026-10-10 玩家设定）；
	 * - 陷阱大师：清除布置的全部陷阱，并还原各格原地形。
	 * 只处理本词条记录的格子（不会误删关卡原有陷阱）；已被触发/解除（地形已非陷阱）的格子跳过，避免误改地形。
	 * 镜像复制体死亡不触发（由调用方保证）。
	 */
	public static void onBossDeath(Mob boss){
		if (boss == null || Dungeon.level == null) return;
		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b == null) return;

		//毒雾弥漫：BOSS 死亡 → 毒雾 2 回合内逐渐消失
		if (b.has(BossAffix.POISON_FOG)){
			Blob stored = Dungeon.level.blobs.get(BossToxicGas.class);
			if (stored instanceof BossToxicGas) ((BossToxicGas) stored).startDissipating();
		}

		//增援：BOSS 死亡 → 场上全部存活增援一并死亡（用户设定）
		if (b.has(BossAffix.REINFORCEMENT)){
			killReinforcements(boss);
		}

		if (!b.has(BossAffix.TRAP_MASTER)) return;

		int[] cells = b.trapCells();
		int[] terrains = b.trapTerrains();
		for (int i = 0; i < cells.length; i++){
			int cell = cells[i];
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			int cur = Dungeon.level.map[cell];
			// 该格已不是陷阱（被触发/解除/改地形）：跳过，避免误还原
			if (cur != Terrain.TRAP && cur != Terrain.SECRET_TRAP && cur != Terrain.INACTIVE_TRAP) continue;
			if (Dungeon.level.traps.get(cell) != null){
				Dungeon.level.traps.remove(cell);
			}
			Dungeon.level.map[cell] = (i < terrains.length && terrains[i] > 0) ? terrains[i] : Terrain.EMPTY;
			Dungeon.level.updateCellFlags(cell);
			GameScene.updateMap(cell);
		}
		b.clearTrapCells();
	}

	private static boolean isTransitionCell(int cell){
		if (Dungeon.level == null || Dungeon.level.transitions == null) return false;
		for (LevelTransition t : Dungeon.level.transitions){
			if (t.cell() == cell) return true;
		}
		return false;
	}

	/** 陷阱大师：带该词条的 BOSS 踩中陷阱时不触发（英雄/召唤物等照常）。 */
	public static boolean trapImmune(Char ch){
		return ch != null && has(ch, BossAffix.TRAP_MASTER);
	}

	// ==================== 镜像分裂 ====================

	/** 该单位是否为「镜像分裂」产生的镜像。 */
	public static boolean isMirror(Char ch){
		return ch != null && ch.buff(BossMirrorBuff.class) != null;
	}

	/** BOSS 受伤钩子：能量护盾（<50% 受击按掉血获盾）+ 镜像分裂（首次 <50% 分裂一次）。 */
	public static void onBossDamageTaken(Mob boss, int hpLost){
		if (boss == null) return;
		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b == null) return;

		//愤怒粒子：受伤后按新的已损失生命刷新密度（层数变化即时反映）
		refreshRageVisual(boss);

		if (hpLost > 0 && b.has(BossAffix.ENERGY_SHIELD) && boss.HP < boss.HT / 2f){
			ArmorShieldBuff shield = Buff.affect(boss, ArmorShieldBuff.class);
			shield.setBlock(hpLost, false, 2f);
		}

		if (b.has(BossAffix.MIRROR_SPLIT)){
			trySplit(boss);
		}
	}

	/**
	 * 镜像分裂：首次 HP < 50% 时在相邻空格生成 1 个继承 50% 属性的镜像（仅一次）。
	 * - 普通 BOSS（Tengu/DM300/矮人王）：生成只普攻的 BossMirrorMob；
	 * - 史莱姆王/粘咕：生成本体类真实克隆（可使用技能）；
	 * - Yog-Dzewa：本体不分裂（由巨手触发 onFistSummoned）。
	 */
	public static void trySplit(Mob boss){
		if (boss == null || Dungeon.level == null) return;
		if (isMirror(boss)) return;
		if (boss instanceof YogDzewa) return;

		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b == null || !b.has(BossAffix.MIRROR_SPLIT) || b.mirrorSplit()) return;
		if (boss.HP >= boss.HT / 2f) return;

		ArrayList<Integer> cells = adjacentFreeCells(boss.pos);
		if (cells.isEmpty()) return;
		int cell = Random.element(cells);

		Mob mirror;
		if (boss instanceof Goo || boss instanceof SuperGiantSlime){
			mirror = Reflection.newInstance(boss.getClass());
		} else {
			BossMirrorMob m = new BossMirrorMob();
			Char foe = Dungeon.hero;
			m.init(boss.spriteClass, boss.name(),
					Math.max(1, boss.HT / 2), Math.max(1, boss.HT / 2),
					Math.max(1, boss.attackSkill(foe) / 2),
					Math.max(1, boss.damageRoll() / 2),
					Math.max(0, boss.defenseSkill(foe) / 2),
					Math.max(0, boss.drRoll() / 2));
			mirror = m;
		}
		if (mirror == null) return;

		b.markMirrorSplit(); // 仅在成功创建后置位（无空格时下次受伤可重试）

		mirror.HT = Math.max(1, boss.HT / 2);
		mirror.HP = mirror.HT;
		mirror.pos = cell;
		mirror.state = mirror.HUNTING;
		mirror.EXP = 0;
		mirror.maxLvl = 0;
		mirror.clearLoot();
		//真实克隆（Goo/超级史莱姆）的构造器会调用 applyToBoss 随机到一组词条，必须移除
		Buff.detach(mirror, BossAffixBuff.class);
		Buff.affect(mirror, BossMirrorBuff.class);

		GameScene.add(mirror);
		Dungeon.level.occupyCell(mirror);
	}

	/**
	 * Yog-Dzewa 每召唤 1 个巨手时调用：若带「镜像分裂」，在该巨手相邻空格额外生成 1 个镜像巨手
	 * （本体类真实克隆、可用技能；不计入 Yog 阶段/无敌判定，且不链式再分裂）。
	 */
	public static void onFistSummoned(YogDzewa yog, YogFist fist){
		if (yog == null || fist == null || Dungeon.level == null) return;
		if (isMirror(fist)) return;
		if (!has(yog, BossAffix.MIRROR_SPLIT)) return;

		ArrayList<Integer> cells = adjacentFreeCells(fist.pos);
		if (cells.isEmpty()) return;
		int cell = Random.element(cells);

		Mob mirror = Reflection.newInstance(fist.getClass());
		if (mirror == null) return;

		mirror.HT = Math.max(1, fist.HT / 2);
		mirror.HP = mirror.HT;
		mirror.pos = cell;
		mirror.state = mirror.HUNTING;
		mirror.EXP = 0;
		mirror.maxLvl = 0;
		mirror.clearLoot();
		Buff.detach(mirror, BossAffixBuff.class);
		Buff.affect(mirror, BossMirrorBuff.class);

		GameScene.add(mirror);
		Dungeon.level.occupyCell(mirror);
	}

	// ==================== 召唤物增幅 ====================

	/** BOSS 召唤出战斗单位后调用：生命 +100%（挂 buff 时一次性应用），攻击 +50%（伤害时乘算）。 */
	public static void onSummon(Mob boss, Mob summon){
		if (boss == null || summon == null) return;
		if (!has(boss, BossAffix.SUMMON)) return;
		if (summon.buff(BossSummonBoost.class) != null) return;

		Buff.affect(summon, BossSummonBoost.class).markHpApplied();
		summon.HT = Math.max(1, summon.HT * 2);
		summon.HP = summon.HT;
	}

	// ==================== 困难词条挑战：魔能屏障（BOSS 受魔法伤害后 4 回合 -30% 魔法伤害） ====================

	/**
	 * 魔法伤害源判定：与「适应」damageType 的 magic 桶同口径（AntiMagic.RESISTS 集合）。
	 * 法杖直击/奥术爆炸卷轴/神圣飞镖/元素爆发/诅咒魔杖特效等算魔法；燃烧/中毒等 DOT 不算。
	 */
	public static boolean isMagicDamageSrc(Object src){
		return src != null && AntiMagic.RESISTS.contains( src.getClass() );
	}

	/** 困难词条挑战开关：词条挑战开启 + 设置勾选「更难的词条挑战」（口径同时间领主/古神 harderAffix）。
	 *  2026-11-14 新增设定：无尽模式本局自动视为困难词条挑战开启（词条挑战位已在 Dungeon.init 置入，
	 *  此处再对「更难」层面做无尽豁免，不依赖设置页勾选）。 */
	public static boolean harderAffixChallenge(){
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) return false;
		if (Dungeon.endless) return true;
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && SPDSettings.harderAffixChallenge();
	}

	/**
	 * 绝命头目 / 词条挑战：所有 BOSS 随楼层获得的魔抗（每次受到魔法伤害时区间掷点）。
	 * 区间：1 + 楼层×0.1 ~ 3 + 楼层×0.4；困难词条挑战下基础值额外 +1~3。
	 * 与「怪物词条·魔抗增幅」加法叠加；法术穿透按 Char.damage 既有口径削减该合计值。
	 */
	public static int bossMagicResistRoll(Char ch){
		if (ch == null || (ch instanceof Mob && ((Mob) ch).chessUnit != null)
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) return 0;
		if (!Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				&& !Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )){
			return 0;
		}
		if (!(ch instanceof Mob) || !Char.hasProp( ch, Char.Property.BOSS )) return 0;

		float lo = 1f + Dungeon.depth * 0.1f;
		float hi = 3f + Dungeon.depth * 0.4f;
		if (harderAffixChallenge()){
			int bonus = Random.NormalIntRange( 1, 3 );
			lo += bonus;
			hi += bonus;
		}
		return Math.max( 0, Math.round( Random.Float( lo, hi ) ) );
	}

	/**
	 * 魔能屏障触发（Char.damage 实际掉血后调用）：BOSS（Property.BOSS）受到魔法伤害后，
	 * 获得/刷新 4 回合「魔能屏障」（隐藏 buff；不叠加——减伤恒 30%，重复触发仅把时长刷新回 4 回合）。
	 * 触发那一击本身不减免（字面口径：受到魔法伤害后获得）。
	 */
	public static void onBossMagicDamageTaken(Mob boss, Object src){
		if (isMagicDamageSrc(src)) onBossMagicDamageTaken(boss);
	}

	/** Also used when the magic share of already-mitigated damage actually costs HP. */
	public static void onBossMagicDamageTaken(Mob boss){
		if (boss == null || !boss.isAlive()) return;
		if (!Char.hasProp( boss, Char.Property.BOSS )) return;
		if (!harderAffixChallenge()) return;
		Buff.detach( boss, BossMagicWardBuff.class );           //不叠加：先移除旧屏障
		Buff.append( boss, BossMagicWardBuff.class, 4f );       //再挂全新 4 回合（时长刷新）
	}

	/**
	 * 魔能屏障减伤结算（Char.damage 内、「适应」之后调用）：有屏障时魔法伤害 ×0.7
	 * （Math.round，与「适应」同口径）。真实伤害（trueDamageFloat 标记）不受影响。
	 */
	public static int onBossMagicWard(Char victim, int dmg, Object src){
		if (dmg <= 0 || victim == null || victim.buff( BossMagicWardBuff.class ) == null) return dmg;
		if (victim.trueDamageFloat) return dmg;
		if (!harderAffixChallenge()) return dmg;
		if (!(victim instanceof Mob) || !Char.hasProp( victim, Char.Property.BOSS )) return dmg;
		if (!isMagicDamageSrc( src )) return dmg;
		return Math.round( dmg * 0.70f );
	}

	/**
	 * 困难词条挑战·次级BOSS（Char.Property.MINIBOSS，本模组即库房守卫机器人 / 亡灵女王）强化：
	 * 本次伤害的额外减免。两项，**只对物理伤害**（非 AntiMagic.RESISTS 魔法源）生效，
	 * 真实伤害（victim.trueDamageFloat）豁免，与「适应 / 魔能屏障」同口径。
	 * <p>
	 * ① 额外 20% 物理减免（Math.round，与魔能屏障的 0.70 同款写法）；
	 * ②「受到 30 点以上伤害时，每 5 点伤害 -3」：按 ① 之后的数值判 {@code >= 30}，
	 *    再减免 {@code (d/5)*3}，结果保底 0。
	 * <p>
	 * 注：①之后 d ≥ round(dmg*0.8) ≥ 1，而 (d/5)*3 ≤ 0.6d &lt; d，故**不会把伤害减到 0**
	 * —— 不制造「0 伤害假信号」污染下游（教训见 BUG-20261015-13）。
	 */
	public static int onMiniBossHarderDamage(Char victim, int dmg, Object src){
		if (victim == null || dmg <= 0 || victim.trueDamageFloat) return dmg;
		if (!harderAffixChallenge()) return dmg;
		if (!(victim instanceof Mob) || !Char.hasProp( victim, Char.Property.MINIBOSS )) return dmg;
		if (isMagicDamageSrc( src )) return dmg;			//只对物理伤害生效

		int d = Math.round( dmg * 0.80f );					//① 额外 20% 物理减免
		if (d >= 30){										//② 30 点以上：每 5 点再 -3
			d -= (d / 5) * 3;
		}
		return Math.max( 0, d );
	}

	/**
	 * 魔能屏障：隐藏 buff（POSITIVE、无图标、无描述追加，BOSS 血条/buff 栏均不显示）。
	 * 时长由挂载时的 delay（4f）控制，FlavourBuff 到期自动 detach。
	 */
	public static class BossMagicWardBuff extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}
	}

	// ==================== 描述 ====================

	/** BOSS 描述追加文本（3 条词条；无词条返回 null）。 */
	public static String descriptionAddon(Mob boss){
		if (boss == null) return null;
		BossAffixBuff b = boss.buff(BossAffixBuff.class);
		if (b == null) return null;
		int[] ids = b.ids();
		if (ids == null || ids.length == 0) return null;

		StringBuilder sb = new StringBuilder();
		sb.append(Messages.get("bossaffix.header"));
		for (int id : ids){
			BossAffix a = BossAffix.byId(id);
			if (a == null) continue;
			sb.append("\n\n_").append(a.displayName()).append("_\n").append(a.desc());
		}
		return sb.toString();
	}
}
