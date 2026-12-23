/*
 * 怪物词条统一入口（原「更难的词条挑战」改造，2026-10-06 用户批准）。
 *
 * 生效条件：本局开启「词条挑战」挑战模式 + 设置勾选「更难的词条挑战」（描述已改为"怪物也可以出现词条"）。
 * 作用对象：图鉴 REGIONAL/RARE 且为敌对（ENEMY）；排除 BOSS / MINIBOSS / BOSS召唤物 / 中立 / NPC /
 *          通用怪 / 玩家召唤物（沿用原资格判定口径）。
 *
 * 数值口径：每条词条先按各自区间掷出基础值，再乘以楼层缩放系数（见 scaleForDepth）得到生效值；
 *          双值词条（攻击力/防御/魔抗 增幅）在区间两端各掷一个值；反向词条（限伤类）向"弱"端缩放。
 *
 * 本类为唯一数据源：结算与灵视面板显示均从此取值，保证"面板=实际"。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class MobAffixFuncs {

	private MobAffixFuncs(){
	}

	//元素附伤来源：复用玩家词条同款来源对象（火/毒），电使用 Electricity 团块作来源标识
	private static final Object FIRE_SOURCE = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource();
	private static final Object POISON_SOURCE = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonDamageSource();
	private static final Object SHOCK_SOURCE = new com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity();

	public static Object fireSource(){ return FIRE_SOURCE; }
	public static Object poisonSource(){ return POISON_SOURCE; }
	public static Object shockSource(){ return SHOCK_SOURCE; }

	// ================= 楼层缩放（1~4按层线性10%~20%；5~10=20%；11~14=50%；15~18=80%；19+=100%） =================

	public static float scaleForDepth(int depth){
		if (depth <= 4){
			int d = Math.max(1, depth);
			return 0.10f + (d - 1) * (0.10f / 3f); //1层0.10 → 4层0.20
		}
		if (depth <= 10) return 0.20f;
		if (depth <= 14) return 0.50f;
		if (depth <= 18) return 0.80f;
		return 1.00f;
	}

	// ================= 生命增幅·百分比口径与出现概率（用户 2026-10-16 裁决） =================

	/** 改走「百分比口径」的概率（纯随机对半；用户口径"概率值全随机"）。 */
	private static final float HEALTH_NEW_FORM_CHANCE = 0.5f;
	/** 百分比口径的掷值区间（仍乘楼层系数，用户确认"会受到楼层系数影响"）。 */
	private static final int HEALTH_NEW_MIN = 20;
	private static final int HEALTH_NEW_MAX = 120;
	/** 生命增幅出现概率：11 层起每层 +2%（在 1.2 基线上线性叠加，上限 ×2.0）。 */
	private static final int HEALTH_BONUS_START_DEPTH = 11;
	private static final float HEALTH_BONUS_PER_DEPTH = 0.02f;
	private static final float HEALTH_BONUS_CAP = 2.0f;

	// ================= 资格判定 =================

	/** 普通/稀有（图鉴 REGIONAL/RARE）且为敌对；排除 BOSS/次级BOSS/BOSS召唤物、非主线关卡与特殊怪物。 */
	public static boolean isEligible(Mob mob){
		if (mob == null) return false;
		//2026-12-11：地牢对弈（咕璐璐对弈事件与独立棋局）环境完全独立，棋子不吃词条挑战
		if (mob.chessUnit != null
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()){
			return false;
		}
		if (mob.alignment != Char.Alignment.ENEMY) return false;
		//特殊区域不带词条：支线/宝库/围攻事件等非主线关卡（branch≠0）
		//试炼之地（2026-10-31）：挑战需要正常生效，放行试炼分支；其余非主线分支仍排除。
		if (Dungeon.branch != 0
				&& !(com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
					&& Dungeon.branch == com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH)) {
			return false;
		}
		if (Char.hasProp(mob, Char.Property.BOSS)
				|| Char.hasProp(mob, Char.Property.MINIBOSS)
				|| Char.hasProp(mob, Char.Property.BOSS_MINION)){
			return false;
		}
		//特殊怪物不带词条：宝箱怪/雕像怪/宝库守卫等（特殊房间、陷阱、事件来源）
		if (isSpecialMob(mob)) return false;
		return isNormalOrRare(mob.getClass());
	}

	/** 特殊怪物（特殊房间/陷阱/事件来源）：不再获得词条。 */
	private static final Class<?>[] SPECIAL_EXCLUDE = new Class[]{
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot.class,
	};

	private static boolean isSpecialMob(Mob mob){
		for (Class<?> c : SPECIAL_EXCLUDE){
			if (c.isInstance(mob)) return true;
		}
		return false;
	}

	private static boolean isNormalOrRare(Class<?> cls){
		for (Class<?> c = cls; c != null && c != Mob.class; c = c.getSuperclass()){
			if (Bestiary.REGIONAL.entities().contains(c) || Bestiary.RARE.entities().contains(c)){
				return true;
			}
		}
		return false;
	}

	// ================= 首次入库：掷词条 =================

	/**
	 * 怪物首次入库（Mob.onAdd，firstAdded 语义）时调用一次：
	 * 判定「词条挑战 + 设置勾选 + 普通/稀有资格」→ 随机 2~6 条不重复词条并写入 Buff，同时应用生命增幅。
	 * 1~10层（一阶段/二阶段）另有 25% 概率「突破层数限制」：随机 1~2 条词条改用 0.20~0.40 系数。
	 * 11层及以后另有 50% 概率「突破层数限制」：随机 1~2 条（16层及以上为 1~4 条）词条改为
	 *          「原始区间完全随机」——不乘楼层系数（等效 scale=1.0）。
	 * 读档/上下楼往返由 firstAdded=false 保证不重算（词条从存档恢复）。
	 */
	public static void applyOnFirstAdd(Mob mob){
		if (mob == null) return;
		if (!Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) return;
		if (!SPDSettings.harderAffixChallenge()) return;
		//新手楼层调整（2026-11-05）：新手期 6~9 / 11~14 层不生成精英怪（怪物词条精英化跳过）
		if (com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked()) return;
		if (mob.buff(MobAffixBuff.class) != null) return;
		if (!isEligible(mob)) return;

		float scale = scaleForDepth(Dungeon.depth);

		ArrayList<MobAffix> pool = new ArrayList<>();
		for (MobAffix a : MobAffix.values()){
			if (allowedFor(mob, a)) pool.add(a);
		}
		if (pool.isEmpty()) return;

		int want = Random.IntRange(2, 6);
		ArrayList<MobAffix> chosen = new ArrayList<>();
		while (chosen.size() < want && !pool.isEmpty()){
			MobAffix pick = weightedPick(mob, pool);
			if (pick == null) break;
			chosen.add(pick);
			pool.remove(pick);
			//单次限伤 与 水晶限伤 互斥
			if (pick == MobAffix.HIT_CAP) pool.remove(MobAffix.CRYSTAL_CAP);
			if (pick == MobAffix.CRYSTAL_CAP) pool.remove(MobAffix.HIT_CAP);
			//物理伤害减免 与 伤害减免 互斥（用户口径 2026-10-18：两条不会同时出现）
			if (pick == MobAffix.PHYS_REDUCE) pool.remove(MobAffix.DMG_REDUCE);
			if (pick == MobAffix.DMG_REDUCE) pool.remove(MobAffix.PHYS_REDUCE);
		}
		if (chosen.isEmpty()) return;

		//黑暗兽人小骑士：必定携带「物理伤害减免」（用户口径 2026-10-22）。
		//与「伤害减免」互斥——若已抽到伤害减免则原位替换；否则替换最后一条（保持 2~6 条总数）。
		if (mob instanceof DarkOrcSquire){
			int idx = chosen.indexOf(MobAffix.DMG_REDUCE);
			if (idx >= 0){
				chosen.set(idx, MobAffix.PHYS_REDUCE);
			} else if (!chosen.contains(MobAffix.PHYS_REDUCE)){
				if (chosen.size() >= 2){
					chosen.set(chosen.size() - 1, MobAffix.PHYS_REDUCE);
				} else {
					chosen.add(MobAffix.PHYS_REDUCE);
				}
			}
		}

		int n = chosen.size();

		//生命增幅：纯随机决定是否改走「百分比口径（掷 20~120，仍乘楼层系数）」
		int healthIdx = -1;
		for (int i = 0; i < n; i++){
			if (chosen.get(i) == MobAffix.HEALTH){ healthIdx = i; break; }
		}
		boolean healthNewForm = healthIdx >= 0 && Random.Float(1f) < HEALTH_NEW_FORM_CHANCE;

		//【突破层数限制】困难词条挑战；描述与灵视面板读的就是 v1/v2，故提升后的数值自动显示，无需改 UI。
		float[] sc = new float[n];
		for (int i = 0; i < n; i++) sc[i] = scale;
		if (Dungeon.depth <= 10){
			//一阶段/二阶段（1~10层，本层系数仅 0.10~0.20）：每怪 25% 概率突破，
			//随机挑 1~2 条词条改用 0.20~0.40 系数（绕过 scaleForDepth），其余词条照旧用本层系数。
			if (Random.Float(1f) < 0.25f){
				int first = Random.Int(n);
				sc[first] = Random.Float(0.20f, 0.40f);
				if (n >= 2 && Random.Float(1f) < 0.5f){
					int second = Random.Int(n - 1); //在剩余 n-1 条里取，保证不与 first 重合
					if (second >= first) second++;
					sc[second] = Random.Float(0.20f, 0.40f);
				}
			}
		} else {
			//11层及以后（本层系数 0.50~1.00）：每怪 50% 概率突破，
			//随机挑 1~2 条（16层及以上为 1~4 条）词条改为「原始区间完全随机」
			//——不乘楼层系数（等效 scale=1.0，即取词条定义原始 min~max 区间）。
			if (Random.Float(1f) < 0.50f){
				int maxBreak = Math.min(Dungeon.depth >= 16 ? 4 : 2, n);
				int k = Random.IntRange(1, maxBreak);
				ArrayList<Integer> idxs = new ArrayList<>();
				for (int i = 0; i < n; i++) idxs.add(i);
				for (int j = 0; j < k && !idxs.isEmpty(); j++){
					sc[idxs.remove(Random.Int(idxs.size()))] = 1.0f;
				}
			}
		}

		//生命增幅·百分比口径优先：不被「突破层数限制」叠加（保留本层系数）
		if (healthNewForm) sc[healthIdx] = scale;

		int[] ids = new int[n];
		int[] v1 = new int[n];
		int[] v2 = new int[n];
		for (int i = 0; i < n; i++){
			MobAffix a = chosen.get(i);
			ids[i] = a.id();
			//生命增幅·百分比口径（纯随机）：掷 20~120，仍乘楼层系数
			int rollLo = a.min1(), rollHi = a.max1();
			if (a == MobAffix.HEALTH && healthNewForm){ rollLo = HEALTH_NEW_MIN; rollHi = HEALTH_NEW_MAX; }
			v1[i] = effective(a, Random.NormalIntRange(rollLo, rollHi), sc[i]);
			//绝对上限（规则：怪物吸血效果最高 50%）：封顶后描述与灵视显示即实际生效值
			if (a.cap() > 0 && v1[i] > a.cap()) v1[i] = a.cap();
			//黑暗兽人小骑士：物理伤害减免的生效值不低于 20%（楼层缩放后仍保证下限）
			if (a == MobAffix.PHYS_REDUCE && mob instanceof DarkOrcSquire
					&& v1[i] < DarkOrcSquire.MIN_PHYS_REDUCE){
				v1[i] = DarkOrcSquire.MIN_PHYS_REDUCE;
			}
			v2[i] = a.dual() ? effective(a, Random.NormalIntRange(a.min2(), a.max2()), sc[i]) : 0;
			//双值词条：区间两端各自区间有重叠（如攻击 最小+1~5 / 最大+3~15），
			//规范化保证"上限端 ≥ 下限端"，避免描述显示成 "+5~+3" 这类倒挂
			if (a.dual() && v2[i] < v1[i]) v2[i] = v1[i];
		}

		MobAffixBuff b = Buff.affect(mob, MobAffixBuff.class);
		b.set(ids, v1, v2, scale);

		applyHealthBoost(mob, b);
		applyShieldBoost(mob, b);
	}

	/** 生效值：普通词条 = 掷值×缩放；反向（限伤）词条 = 向"弱"端靠拢（保持越低越强）。 */
	private static int effective(MobAffix a, int rolled, float scale){
		if (a.inverted()){
			int hi = a.max1();
			return Math.round(hi - (hi - rolled) * scale);
		}
		return Math.round(rolled * scale);
	}

	private static boolean allowedFor(Mob mob, MobAffix a){
		switch (a){
			case LIFESTEAL:
				return !isRangedOnly(mob); //只会远程的单位不会获得吸血
			case SHIELD_BOOST:
				return hasShield(mob);     //仅带盾牌/护盾的单位
			case HEAL_SHIELD_BOOST:
				return hasShield(mob);     //仅带盾牌/护盾的单位（治疗护盾增幅）
			default:
				return true;
		}
	}

	/** 加权抽取：水晶限伤权重×0.5；物品击落权重×0.8（小偷/劫掠者再×1.35）；生命/防御增幅权重×1.2（概率提升20%）。 */
	private static MobAffix weightedPick(Mob mob, ArrayList<MobAffix> pool){
		float total = 0f;
		float[] w = new float[pool.size()];
		for (int i = 0; i < pool.size(); i++){
			MobAffix a = pool.get(i);
			float wt = 1f;
			if (a == MobAffix.CRYSTAL_CAP) wt *= 0.5f;
			if (a == MobAffix.ITEM_KNOCK){
				wt *= 0.8f;
				if (isThief(mob)) wt *= 1.35f;
			}
			//生命增幅 / 防御增幅：出现概率额外 +20%（权重 ×1.2）
			if (a == MobAffix.HEALTH || a == MobAffix.DEFENSE) wt *= 1.2f;
			//生命增幅：11 层起每层再 +2%（在 1.2 基线上线性叠加，上限 ×2.0）
			if (a == MobAffix.HEALTH && Dungeon.depth >= HEALTH_BONUS_START_DEPTH){
				wt = Math.min(HEALTH_BONUS_CAP,
						1.2f + HEALTH_BONUS_PER_DEPTH * (Dungeon.depth - (HEALTH_BONUS_START_DEPTH - 1)));
			}
			w[i] = wt;
			total += wt;
		}
		if (total <= 0f) return pool.isEmpty() ? null : pool.get(0);
		float r = Random.Float(total);
		for (int i = 0; i < pool.size(); i++){
			r -= w[i];
			if (r <= 0f) return pool.get(i);
		}
		return pool.get(pool.size() - 1);
	}

	private static void applyHealthBoost(Mob mob, MobAffixBuff b){
		if (!b.has(MobAffix.HEALTH)) return;
		int pct = b.value1(MobAffix.HEALTH);
		if (pct <= 0) return;
		float percent = mob.HP / (float) mob.HT;
		mob.HT = Math.max(1, Math.round(mob.HT * (1f + pct / 100f)));
		mob.HP = Math.max(1, Math.round(mob.HT * percent));
	}

	/** 盾牌/治疗护盾增幅：初始实体护盾池也要同时放大。 */
	private static void applyShieldBoost(Mob mob, MobAffixBuff b){
		if (b.shieldBoosted()) return;
		if (!b.has(MobAffix.SHIELD_BOOST) && !b.has(MobAffix.HEAL_SHIELD_BOOST)) return;
		ShieldPool pool = mob.shieldPool();
		if (pool != null && !pool.broken()){
			pool.boostMax( shieldAcquireMultiplier(mob) );
			b.markShieldBoosted();
		}
	}

	/** 护盾值的词条增幅倍率（供 ShieldBuff 发放护盾时放大；无词条返回 1）。 */
	public static float shieldBoostMultiplier(Char ch){
		MobAffixBuff b = buff(ch);
		if (b == null || !b.has(MobAffix.SHIELD_BOOST)) return 1f;
		int pct = b.value1(MobAffix.SHIELD_BOOST);
		if (pct <= 0) return 1f;
		return 1f + pct / 100f;
	}

	/** 治疗护盾增幅倍率：治疗量与护盾获取 ×(1+X/100)（无词条返回 1）。 */
	public static float healShieldBoostMultiplier(Char ch){
		float base = 1f;
		MobAffixBuff b = buff(ch);
		if (b != null && b.has(MobAffix.HEAL_SHIELD_BOOST)){
			int pct = b.value1(MobAffix.HEAL_SHIELD_BOOST);
			if (pct > 0) base = 1f + pct / 100f;
		}
		//宝可梦模式·性格：只作用于对自己施加的治疗/护盾
		return base * com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.healShieldMultiplier(ch);
	}

	/** 护盾获取总倍率：盾牌增幅(16) × 治疗护盾增幅(23)（供 ShieldBuff 发放护盾时统一放大）。 */
	public static float shieldAcquireMultiplier(Char ch){
		return shieldBoostMultiplier(ch) * healShieldBoostMultiplier(ch);
	}

	// ================= 查询（结算/显示同源） =================

	private static MobAffixBuff buff(Char ch){
		return ch == null ? null : ch.buff(MobAffixBuff.class);
	}

	public static boolean has(Char ch, MobAffix a){
		MobAffixBuff b = buff(ch);
		return b != null && b.has(a);
	}

	private static int val1(Char ch, MobAffix a){
		MobAffixBuff b = buff(ch);
		return b == null ? 0 : b.value1(a);
	}

	/** 攻击力增幅：本次攻击额外伤害掷点（区间最小/最大端之间）。 */
	public static int attackBonusRoll(Char ch){
		MobAffixBuff b = buff(ch);
		if (b == null || !b.has(MobAffix.ATTACK)) return 0;
		int lo = Math.min(b.value1(MobAffix.ATTACK), b.value2(MobAffix.ATTACK));
		int hi = Math.max(b.value1(MobAffix.ATTACK), b.value2(MobAffix.ATTACK));
		return Random.NormalIntRange(lo, hi);
	}

	public static int attackBonusMin(Char ch){ return val1(ch, MobAffix.ATTACK); }
	public static int attackBonusMax(Char ch){
		MobAffixBuff b = buff(ch);
		return b == null ? 0 : b.value2(MobAffix.ATTACK);
	}

	/** 防御区间增幅下限/上限（DR）。 */
	public static int defenseBonusMin(Char ch){ return val1(ch, MobAffix.DEFENSE); }
	public static int defenseBonusMax(Char ch){
		MobAffixBuff b = buff(ch);
		return b == null ? 0 : b.value2(MobAffix.DEFENSE);
	}

	public static int defenseBonusRoll(Char ch){
		MobAffixBuff b = buff(ch);
		if (b == null || !b.has(MobAffix.DEFENSE)) return 0;
		int lo = Math.min(b.value1(MobAffix.DEFENSE), b.value2(MobAffix.DEFENSE));
		int hi = Math.max(b.value1(MobAffix.DEFENSE), b.value2(MobAffix.DEFENSE));
		return Random.NormalIntRange(lo, hi);
	}

	/** 魔抗增幅掷点（区间上下限随机）。 */
	public static int magicResistRoll(Char ch){
		int personal = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.magicResistRoll(ch);
		//黑蛋宠物：固定 5~10 点魔抗（每次受到魔法伤害掷点），先于怪物词条
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBlackEgg){
			return Random.NormalIntRange(5, 10) + personal;
		}
		MobAffixBuff b = buff(ch);
		if (b == null || !b.has(MobAffix.MAGIC_RESIST)) return personal;
		int lo = Math.min(b.value1(MobAffix.MAGIC_RESIST), b.value2(MobAffix.MAGIC_RESIST));
		int hi = Math.max(b.value1(MobAffix.MAGIC_RESIST), b.value2(MobAffix.MAGIC_RESIST));
		return Random.NormalIntRange(lo, hi) + personal;
	}

	public static float attackSpeedMultiplier(Char ch){
		if (!has(ch, MobAffix.ATTACK_SPEED)) return 1f;
		return 1f + val1(ch, MobAffix.ATTACK_SPEED) / 100f;
	}

	public static float moveSpeedMultiplier(Char ch){
		if (!has(ch, MobAffix.MOVE_SPEED)) return 1f;
		return 1f + val1(ch, MobAffix.MOVE_SPEED) / 100f;
	}

	public static float accuracyMultiplier(Char ch){
		if (!has(ch, MobAffix.ACCURACY)) return 1f;
		return 1f + val1(ch, MobAffix.ACCURACY) / 100f;
	}

	public static float evasionMultiplier(Char ch){
		if (!has(ch, MobAffix.EVASION)) return 1f;
		return 1f + val1(ch, MobAffix.EVASION) / 100f;
	}

	/** 伤害减免倍率（所有伤害）。 */
	public static float damageReductionMultiplier(Char ch){
		if (!has(ch, MobAffix.DMG_REDUCE)) return 1f;
		return 1f - Math.min(0.95f, val1(ch, MobAffix.DMG_REDUCE) / 100f);
	}

	/** 元素伤害减免倍率。 */
	public static float elemResistMultiplier(Char ch){
		if (!has(ch, MobAffix.ELEM_RESIST)) return 1f;
		return 1f - Math.min(0.95f, val1(ch, MobAffix.ELEM_RESIST) / 100f);
	}

	/** 物理伤害减免倍率（仅物理伤害 ×(1-X%)；与「伤害减免」互斥，不会同时出现）。 */
	public static float physReduceMultiplier(Char ch){
		if (!has(ch, MobAffix.PHYS_REDUCE)) return 1f;
		return 1f - Math.min(0.95f, val1(ch, MobAffix.PHYS_REDUCE) / 100f);
	}

	/**
	 * 是否「物理伤害」源 —— 与 BOSS 词条「适应」(BossAffixFuncs.damageType) / 水晶巨蝎同款分桶，顺序也一致：
	 * 先排除 火(Burning) / 毒(Poison、Corrosion) / 电(WandOfLightning) / 冰(WandOfFrost) / 魔法(AntiMagic.RESISTS)，
	 * 剩下的「Char 来源攻击（近战/远程/投掷）」与「MissileWeapon 弹道」算物理。
	 * 陷阱、坠落、炸弹等既非元素也非魔法的伤害源归"其它"桶，**不算物理**（用户裁决策略A，2026-10-18）。
	 */
	public static boolean isPhysicalSource(Object src){
		if (src == null) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(src.getClass())) return false;
		return src instanceof Char
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
	}

	/** 本词条附伤是否为该来源（用于"附伤不算限伤"判定）。 */
	public static boolean isAffixBonusSource(Object src){
		return src == FIRE_SOURCE || src == POISON_SOURCE || src == SHOCK_SOURCE;
	}

	/**
	 * 受伤限伤结算（在最终扣血前调用）：
	 * - 单次限伤：本次伤害上限 = 最大生命 × X%（附伤来源不计入）；
	 * - 水晶限伤：本回合累计伤害上限 = 最大生命 × X%，超出部分无效（附伤来源不计入）。
	 */
	public static int applyDamageCaps(Mob mob, int dmg, Object src){
		return applyDamageCaps(mob, dmg, src, true);
	}

	/** Remaining allowance for the WHOLE hit. A preview must not spend the turn pool. */
	public static int availableDamage(Mob mob, Object src){
		return applyDamageCaps(mob, Integer.MAX_VALUE, src, false);
	}

	private static int applyDamageCaps(Mob mob, int dmg, Object src, boolean record){
		if (dmg <= 0) return dmg;
		if (isAffixBonusSource(src)) return dmg; //附伤不算
		MobAffixBuff b = buff(mob);
		if (b == null) return dmg;

		if (b.has(MobAffix.HIT_CAP)){
			int pct = b.value1(MobAffix.HIT_CAP);
			if (pct > 0){
				int cap = Math.max(1, Math.round(mob.HT * pct / 100f));
				if (dmg > cap) dmg = cap;
			}
		}
		if (b.has(MobAffix.CRYSTAL_CAP)){
			int pct = b.value1(MobAffix.CRYSTAL_CAP);
			if (pct > 0){
				int cap = Math.max(1, Math.round(mob.HT * pct / 100f));
				int remaining = Math.max(0, cap - b.crystalUsed());
				if (dmg > remaining) dmg = remaining;
				if (record) b.addCrystalUsed(dmg);
			}
		}
		return dmg;
	}

	// ================= 攻击命中后：附伤 / 吸血 / 状态给予 / 物品击落 =================

	/**
	 * 怪物（携带词条）攻击命中后调用：
	 * - 火/毒/电 元素附伤（独立 damage 调用，不计入限伤）；
	 * - 吸血（按实际掉血回复）；
	 * - 虚弱/易伤/重伤 给予（概率）；
	 * - 物品击落（概率击落英雄背包 1 件未装备物品）。
	 */
	public static void onMobHit(Mob attacker, Char enemy, int dealtDamage, int hpLost){
		MobAffixBuff b = buff(attacker);
		if (b == null || enemy == null) return;

		//元素附伤
		int fire = b.has(MobAffix.FIRE_BONUS) ? b.value1(MobAffix.FIRE_BONUS) : 0;
		if (fire > 0 && enemy.isAlive()) enemy.damage(fire, FIRE_SOURCE);
		int poison = b.has(MobAffix.POISON_BONUS) ? b.value1(MobAffix.POISON_BONUS) : 0;
		if (poison > 0 && enemy.isAlive()) enemy.damage(poison, POISON_SOURCE);
		int shock = b.has(MobAffix.SHOCK_BONUS) ? b.value1(MobAffix.SHOCK_BONUS) : 0;
		if (shock > 0 && enemy.isAlive()) enemy.damage(shock, SHOCK_SOURCE);

		//吸血（按实际掉血）
		if (b.has(MobAffix.LIFESTEAL) && hpLost > 0){
			int heal = Math.round(hpLost * b.value1(MobAffix.LIFESTEAL) / 100f);
			heal = HeavyWound.reduceHeal(attacker, heal);
			//治疗护盾增幅：吸血回血同样乘算
			heal = Math.round(heal * healShieldBoostMultiplier(attacker));
			if (heal > 0 && attacker.HP < attacker.HT){
				attacker.HP = Math.min(attacker.HT, attacker.HP + heal);
				if (attacker.sprite != null){
					attacker.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
				}
			}
		}

		if (!enemy.isAlive()) return;

		//虚弱给予（2回合）
		if (b.has(MobAffix.WEAKNESS_HIT) && Random.Float() < b.value1(MobAffix.WEAKNESS_HIT) / 100f){
			Buff.affect(enemy, Weakness.class, 2f);
		}
		//易伤给予（2回合）
		if (b.has(MobAffix.VULNERABLE_HIT) && Random.Float() < b.value1(MobAffix.VULNERABLE_HIT) / 100f){
			Buff.affect(enemy, Vulnerable.class, 2f);
		}
		//重伤给予（2层4回合）
		if (b.has(MobAffix.GRIEVOUS_HIT) && Random.Float() < b.value1(MobAffix.GRIEVOUS_HIT) / 100f){
			Buff.affect(enemy, HeavyWound.class).wound(2, 4f);
		}
		//物品击落（仅对英雄背包）
		if (b.has(MobAffix.ITEM_KNOCK) && enemy == Dungeon.hero
				&& Random.Float() < b.value1(MobAffix.ITEM_KNOCK) / 100f){
			knockOffItem();
		}
	}

	private static void knockOffItem(){
		Hero h = Dungeon.hero;
		if (h == null || h.belongings == null || Dungeon.level == null) return;
		Item toDrop = h.belongings.randomUnequipped();
		if (toDrop == null) return;
		Item dropped = toDrop.detach(h.belongings.backpack);
		if (dropped == null) return;
		GLog.w(Messages.get("mobaffix.knock_off", (Object) dropped.name()));
		Dungeon.level.drop(dropped, h.pos).sprite.drop(h.pos);
	}

	// ================= 负面状态免疫 =================

	/**
	 * 负面状态免疫：受到负面状态时按 X% 概率免疫（由 Buff.append 在创建实例后调用）。
	 * 命中免疫返回 true，调用方不附加该 Buff。
	 */
	public static boolean tryResistDebuff(Char target){
		MobAffixBuff b = buff(target);
		if (b == null || !b.has(MobAffix.DEBUFF_IMMUNE)) return false;
		int pct = b.value1(MobAffix.DEBUFF_IMMUNE);
		if (pct <= 0) return false;
		if (Random.Float() < pct / 100f){
			if (target.sprite != null){
				target.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "免疫");
			}
			return true;
		}
		return false;
	}

	// ================= 描述 =================

	/** 怪物描述追加文本（2~6 条词条；无词条返回 null）。 */
	public static String descriptionAddon(Mob mob){
		MobAffixBuff b = buff(mob);
		if (b == null) return null;
		int[] ids = b.ids();
		if (ids == null || ids.length == 0) return null;

		StringBuilder sb = new StringBuilder();
		sb.append(Messages.get("mobaffix.header"));
		for (int id : ids){
			MobAffix a = MobAffix.byId(id);
			if (a == null) continue;
			int v1 = b.value1(a);
			int v2 = b.value2(a);
			sb.append("\n").append(a.displayName()).append(' ')
					.append('{').append(a.colorTag(v1, v2)).append(':')
					.append(a.valueText(v1, v2)).append('}');
		}
		return sb.toString();
	}

	// ================= 特征判定（用于词条池过滤） =================

	/** 职业特性上战斗中必然获得护盾的怪物（供"盾牌增幅/治疗护盾增幅"资格判定；
	 *  首次入库分配词条时护盾 Buff 尚未挂载，须按类型判定）。 */
	private static final Class<?>[] SHIELDED_BY_TRAIT = new Class[]{
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer.class,	//豺狼重盾手：能量护盾+护盾转移
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute.class,				//暴徒（含全甲暴徒等子类）：狂暴护盾
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkBot.class,				//黑暗行走机器人：机械护盾
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSwordGuard.class,		//巨剑守卫
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle.class,			//尖刺龟
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StoneColossus.class,		//石巨像
	};

	/** 是否带盾牌/护盾（供"盾牌增幅/治疗护盾增幅"仅出现于带盾单位）。 */
	private static boolean hasShield(Mob mob){
		if (mob.shieldPool() != null) return true;
		if (mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.class) != null) return true;
		if (mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff.class) != null) return true;
		for (Class<?> c : SHIELDED_BY_TRAIT){
			if (c.isInstance(mob)) return true;
		}
		return false;
	}

	/** 是否小偷/劫掠者（供"物品击落"概率提升）。 */
	private static boolean isThief(Mob mob){
		return mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
	}

	/** 只会远程的单位（供"吸血"排除）。 */
	@SuppressWarnings("unchecked")
	private static final Class<? extends Mob>[] RANGED_ONLY = new Class[]{
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMagister.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot.class,
	};

	private static boolean isRangedOnly(Mob mob){
		for (Class<? extends Mob> c : RANGED_ONLY){
			if (c.isInstance(mob)) return true;
		}
		return false;
	}
}
