/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条掷点器（AffixRoller）：
 * - 仅词条挑战开启时生效（Challenges.AFFIX_CHALLENGE）；
 * - 数量模型 A1：保底 = 物品阶数条，每多 1 条概率减半（上限 5 条，同一件不重复）；
 * - 神器：数量等概率 1~3，数值"仅减最大值"（普通词条上限 = floor(mixMax×0.5)，专属词条不再减半）；
 * - 数值模型 B1：每条词条先按阶数概率 q(t) 决定是否进入高值区间 [mixMin, mixMax]，否则基础区间；区间内均匀掷点；
 * - 池划分（用户裁决）：
 *     投掷物  = 1,6,13,15,16 + 21,22,23 + 27,28,33（火/毒附伤、诅咒附加）+ 40（破甲）、44（穿透，30% 入池）
 *     弓类    = 同"投掷物"池（灵能弓 SpiritBow / 强化灵能弓 EnhancedSpiritBow；用户 2026-10-19 要求
 *               **只出投掷物词条**——16 投掷物额外耐久 / 26 投掷物返回 在弓上是哑词条，仍排除）
 *     近战武器 = 除投掷专属、护甲专属、空手、仅护甲/神器词条、以及条件入池词条（41/42/43/44）外的全部
 *                + 40（破甲，斧类额外加权 ×3）
 *                + 41 砍倒/42 破盾（仅斧类）；42 破盾（剑类 30% 入池）；43 眩晕（仅锤类）
 *     护甲    = 除投掷专属、武器专属（暴击/吸血/火毒附伤/诅咒/破甲/砍倒/破盾/眩晕/穿透）、仅神器词条外的全部
 *               + 39（护甲额外耐久，仅"有耐久机制的护甲"追加）
 *               （2026-10-16：移除 精准(13)/穿甲增幅(6)/力量(18)；新增 63~70 防具技能词条）
 *     神器    = 幸运/伤害减免/充能速度/法术增幅/附魔刻印增幅/治疗护盾增幅/充能上限/空手/召唤/暴击倍数
 *               + 70（负面效果免疫，独立概率）
 *               + 仅神器专属 34~38
 *     法杖    = 火/毒元素附伤、充能速度、充能上限、法伤(45)、法术穿透(46)、双重飞弹(47)、双重施法(48)
 *               （纯魔杖 Wand + 可近战的法师之杖/黑暗权杖；这两件已从近战池移出，见 isWandLike）
 * - 法杖词条数量上限 = 普通上限 - 1（5→4 / 6→5 / 7→6，见 maxCountFor）；
 * - 鞭打(57) 仅鞭类武器（poolFor 内条件入池，同砍倒/破盾/眩晕口径）；
 * - 附魔刻印增幅（30）只对有附魔的武器 / 有刻印的护甲开放；
 * - 被诅咒武器：诅咒附加（33）额外加权（≈2× 概率），且层数更高、持续可达 8 回合；
 * - 破甲(40)与穿甲(6)互斥（生成/锻造师/新华字典三条路径统一拦截，见 prepareCandidates）；
 * - 破甲(40)/砍倒(41) 的 90~100 / 35~50 为稀有区（仅高值区间再 15% 概率进入，见 rollValue）；
 * - 2026-10-13 用户调整：护甲池移除攻击距离(14)；神器池补入暴击倍数(22)（按神器规则上限减半 = 5~50）；
 *   力量(18) ≥2 数值权重 ×0.6；空手伤害(20) 改双区间打包掷点；新增反伤(59)（护甲专属，近战池排除）；
 * - 2026-10-16 用户调整：近战武器池移除元素抗性(9)（新增武器不再掷出；旧档已携带者保留读取）；
 *   近战武器池移除「防御力增幅」(2)（改由神器池出现、相对权重 ×0.75；护甲池维持不变；旧档已携带者保留读取）；
 *   新增近战武器专属词条「格挡」(71)（数值打包存储，效果复用原版武器格挡管线，见 Hero.drRoll/AffixStats）；
 * - tryAffix 幂等：已有词条 / 类型不适用 / 挑战未开 / 投掷子体 → 直接跳过（可在多个生成出口安全重复调用）。
 * - 2026-11-20：暴击率(21)/暴击倍数(22) 上限改为 70%/50%；新增 79~81 空手专属护甲词条，
 *   基础保留权重 0.80，随连续空手回合提升至 0.88（见 UnarmedStreakTracker）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantBroadsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SwordOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TransmutationSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumSet;

public final class AffixRoller {

	private AffixRoller(){
		//工具类：禁止实例化
	}

	/** 高值区间概率 q(t)：T1 10% / T2 20% / T3 35% / T4 55% / T5 80%。 */
	private static final float[] HIGH_CHANCE = {0.10f, 0.20f, 0.35f, 0.55f, 0.80f};

	/**
	 * 高值区间概率（含「更好词条」74 加成）：基础 q(t) + X 个百分点，封顶 100%。
	 * 只影响**之后**新掷出的词条；已有物品不回溯。
	 */
	private static float highChance(int tier){
		float q = HIGH_CHANCE[Math.max(0, Math.min(HIGH_CHANCE.length - 1, tier - 1))];
		return Math.min(1f, Math.max(0f, q + AffixStats.betterAffixBoost()));
	}

	/**
	 * 词条数量上限：
	 *  - 默认 5；
	 *  - 已解锁且启用「百词斩」+1；
	 *  - 神秘商人本局解锁 +1，切换成就不消耗或重复计算商人奖励。
	 * 供所有生成路径（掷点/巨魔锻造师添加词条）统一复用。
	 */
	public static int maxAffixCount(){
		int base = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isHundredAffixActive() ? 6 : 5;
		return base + (Dungeon.affixSixthUnlocked || Dungeon.affixSeventhUnlocked ? 1 : 0);
	}

	/** 神器词条数量上限 = 普通上限 - 2（5→3 / 6→4 / 7→5），下限 1。 */
	public static int artifactMaxCount(){
		return Math.max(1, maxAffixCount() - 2);
	}

	/** 法杖词条数量上限 = 普通上限 - 1（5→4 / 6→5 / 7→6），下限 1（用户裁决：至多 4，可解锁到 5/6）。 */
	public static int wandMaxCount(){
		return Math.max(1, maxAffixCount() - 1);
	}

	/**
	 * 该物品的词条数量上限。
	 * 神器走 artifactMaxCount()；法杖（纯魔杖 + 法师之杖/黑暗权杖）走 wandMaxCount()；其余走 maxAffixCount()。
	 * 生成掷点 / 巨魔锻造师加词条 / 新华字典判空位 三条路径共用，避免上限口径分裂。
	 */
	public static int maxCountFor(Item item){
		int base = (item instanceof Artifact) ? artifactMaxCount()
				: (isWandLike(item) ? wandMaxCount() : maxAffixCount());
		//传奇天赋「词缀添加」：该物品的词缀数上限的永久减少量（下限 1）
		return Math.max(1, base - item.affixCapPenalty());
	}

	/** 法杖口径（用户裁决）：纯魔杖 Wand，以及"既能近战又能远程"的法师之杖/黑暗权杖。 */
	public static boolean isWandLike(Item item){
		return item instanceof Wand || item instanceof MagesStaff || item instanceof DarkStaff;
	}

	/** 投掷物词条池（用户指定 5 条 + 暴击/暴击倍数/吸血 + 投掷物返回 + 火/毒附伤 + 诅咒附加 + 破甲 + 穿透
	 *  + 新增 6 条战斗特效词条，见 MISSILE_STRIKE_AFFIXES）。 */
	public static final EnumSet<Affix> MISSILE_POOL = EnumSet.of(
			Affix.ATTACK, Affix.ARMOR_PEN, Affix.ACCURACY, Affix.THROW_DMG, Affix.THROW_DURABILITY,
			Affix.CRIT_CHANCE, Affix.CRIT_MULT, Affix.LIFESTEAL, Affix.THROW_RETURN,
			Affix.FIRE_BONUS, Affix.POISON_BONUS, Affix.CURSE_ON_HIT,
			Affix.ARMOR_BREAK, Affix.PIERCE, Affix.KILL_HEAL,
			Affix.FIRE_STRIKE, Affix.ICE_SLASH, Affix.VINE_STRIKE,
			Affix.LASER_STRIKE, Affix.HOLY_SWORD_STRIKE, Affix.BLOOD_SLASH);

	/**
	 * 投掷物新增的战斗特效词条（用户 2026-10-16 设定）：
	 * 火焰打击/冰冻斩击/藤蔓打击/激光打击/圣剑打击/血色斩击 也可出现在投掷物上并正常触发；
	 * 刷出概率比法杖侧低 30%（见 prepareCandidates 的 70% 保留），数值掷点与法杖一致。
	 */
	public static final EnumSet<Affix> MISSILE_STRIKE_AFFIXES = EnumSet.of(
			Affix.FIRE_STRIKE, Affix.ICE_SLASH, Affix.VINE_STRIKE,
			Affix.LASER_STRIKE, Affix.HOLY_SWORD_STRIKE, Affix.BLOOD_SLASH);

	/**
	 * 近战武器词条池（排除投掷专属、护甲专属、空手、仅护甲/神器词条、条件入池词条）。
	 * 条件入池（由 poolFor 追加）：砍倒/破盾（斧类）、破盾（剑类 30%）、眩晕（锤类）。
	 */
	public static final EnumSet<Affix> WEAPON_POOL = EnumSet.complementOf(EnumSet.of(
			Affix.THROW_DMG, Affix.THROW_DURABILITY, Affix.ARMOR_DURABILITY, Affix.UNARMED, Affix.THROW_RETURN,
			Affix.DMG_REDUCE, Affix.HEAL_SHIELD_BOOST, Affix.CHARGE_CAP,
			Affix.DEW_DROP, Affix.POTION_BOOST, Affix.HUNGER_SLOW, Affix.NATURAL_REGEN, Affix.BOMB_BOOST,
			Affix.FELL, Affix.SHIELD_BREAK, Affix.STUN, Affix.PIERCE,
			//法杖专属：法术穿透 / 鞭打（鞭打由 poolFor 对鞭类条件入池）
			Affix.MAGIC_PEN, Affix.WHIP_LASH,
			//2026-10-13：反伤(59)为护甲专属（用户指定"护甲词条新增"），近战武器不得掷出
			Affix.THORNS,
			//第二期：法杖专属（45/47/48）与仅神器（55）；击杀回充(56)由 poolFor 条件入池
			Affix.MAGIC_DAMAGE, Affix.DOUBLE_BOLT, Affix.DOUBLE_CAST, Affix.CHARGE_RESET,
			//2026-10-16 用户要求：新增武器不再出现「元素抗性」(9)；旧档已携带者按原口径保留读取（AffixStats.elemResist 不变）
			Affix.ELEM_RESIST,
			//2026-10-16 新增「防具技能词条」(63~70)：护甲专属，近战武器不得掷出（负面免疫仅额外进神器池）
			Affix.ARMOR_SPIKE, Affix.INVINCIBLE, Affix.ANGER, Affix.ELECTRO_BURST,
			Affix.INFERNO_SEA, Affix.POISON_ARMOR, Affix.ROCKFALL_ARMOR, Affix.NEGATIVE_IMMUNE,
			//2026-10-16 用户要求：近战武器不再掷出「防御力增幅」(2)（改由神器池出现，见 ARTIFACT_POOL）；
			//旧档已携带者保留读取（AffixStats.defenseBonus 不变）
			Affix.DEFENSE,
			//2026-10-25 新增「魅力」(72)：仅神器专属，武器/投掷物/护甲/法杖均不得掷出
			Affix.CHARM,
			//2026-10-25 用户要求：「魔抗增幅」(5) 移出近战武器池、改由神器池掷出（护甲池保留）；
			//旧档已携带者保留读取（AffixStats.magicResist 不变）
			Affix.MAGIC_RESIST,
			//2026-10-25 新增神器稀有词条(73~75)：仅神器专属，近战武器不得掷出
			Affix.MATRYOSHKA, Affix.BETTER_AFFIX, Affix.INSECT_SPECIMEN,
			//2026-10-29 精灵魔法石解锁词条：法杖/神器专属
			Affix.GROWTH_MAGIC, Affix.NATURE_HEALING, Affix.PET_GROWTH,
			//2026-11-20 空手专属词条(79~81)：仅护甲池，近战武器不得掷出
			Affix.PIERCING_FIST, Affix.FLASH_PUNCH, Affix.GHOST_STEP));

	/** 护甲词条池（排除投掷专属、武器专属、仅神器词条；护甲额外耐久由有耐久护甲在 poolFor 中追加）。 */
	public static final EnumSet<Affix> ARMOR_POOL = EnumSet.complementOf(EnumSet.of(
			Affix.THROW_DMG, Affix.THROW_DURABILITY, Affix.ARMOR_DURABILITY,
			Affix.CRIT_CHANCE, Affix.CRIT_MULT, Affix.LIFESTEAL,
			Affix.FIRE_BONUS, Affix.POISON_BONUS, Affix.CURSE_ON_HIT, Affix.CHARGE_CAP,
			Affix.DEW_DROP, Affix.POTION_BOOST, Affix.HUNGER_SLOW, Affix.NATURAL_REGEN, Affix.BOMB_BOOST,
			Affix.ARMOR_BREAK, Affix.FELL, Affix.SHIELD_BREAK, Affix.STUN, Affix.PIERCE,
			//法杖/鞭子专属
			Affix.MAGIC_PEN, Affix.WHIP_LASH,
			//第二期：法杖专属(45/47/48) / 仅神器(55) / 仅武器与法杖(56) 一律不进护甲池
			Affix.MAGIC_DAMAGE, Affix.DOUBLE_BOLT, Affix.DOUBLE_CAST, Affix.CHARGE_RESET, Affix.CHARGE_ON_KILL,
			//2026-10-30 新增「击杀回血」(58)：仅武器/投掷物，护甲池不得掷出
			Affix.KILL_HEAL,
			//第三期战斗词条（49~53，仅近战+魔杖双池）
			Affix.METEOR, Affix.FIRE_STRIKE, Affix.ICE_SLASH, Affix.VINE_STRIKE, Affix.TAUNT,
			//2026-10-14 新增战斗词条（60~62，仅近战+魔杖双池）
			Affix.LASER_STRIKE, Affix.HOLY_SWORD_STRIKE, Affix.BLOOD_SLASH,
			//2026-10-13 用户要求：护甲不再出现「攻击距离」(14)；反伤(59)为护甲专属（见 WEAPON_POOL 排除）
			Affix.REACH,
			//2026-10-16 用户要求：护甲池移除「精准」(13) / 「穿甲增幅」(6) / 「力量」(18)
			//（旧档已携带者保留读取，见 docs\防具技能词条与装备描述改造 CONSENSUS C1）
			Affix.ACCURACY, Affix.ARMOR_PEN, Affix.STRENGTH,
			//2026-10-16 新增「格挡」(71)：近战武器专属，护甲池不得掷出
			Affix.BLOCK,
			//2026-10-25 新增「魅力」(72)：仅神器专属，护甲池不得掷出
			Affix.CHARM,
			//2026-10-25 新增神器稀有词条(73~75)：仅神器专属，护甲池不得掷出
			//（魔抗增幅(5) 仍保留在护甲池，只有近战武器池被移除）
			Affix.MATRYOSHKA, Affix.BETTER_AFFIX, Affix.INSECT_SPECIMEN,
			//2026-10-29 精灵魔法石解锁词条：法杖/神器专属
			Affix.GROWTH_MAGIC, Affix.NATURE_HEALING, Affix.PET_GROWTH));

	/**
	 * 法杖词条池。第二期补入法伤(45)/双重飞弹(47)/双重施法(48)。
	 * 第三期补入战斗词条 49~53（近战池同样有，近战侧权重 ×0.2，见 prepareCandidates）。
	 * 45/47/48 三条均需按法杖本体再筛，见 poolFor：
	 * - 45 仅 DamageWand（"只限能造成伤害的法杖"）；
	 * - 47 / 48 互斥，单体弹走 47、范围直线走 48；
	 * - 56 击杀回充仅第 15 层条件入池（不入本表）。
	 */
	public static final EnumSet<Affix> WAND_POOL = EnumSet.of(
			Affix.FIRE_BONUS, Affix.POISON_BONUS, Affix.CHARGE_SPEED, Affix.CHARGE_CAP,
			Affix.MAGIC_PEN, Affix.MAGIC_DAMAGE, Affix.DOUBLE_BOLT, Affix.DOUBLE_CAST,
			Affix.METEOR, Affix.FIRE_STRIKE, Affix.ICE_SLASH, Affix.VINE_STRIKE, Affix.TAUNT,
			Affix.LASER_STRIKE, Affix.HOLY_SWORD_STRIKE, Affix.BLOOD_SLASH,
			Affix.GROWTH_MAGIC);

	/**
	 * 神器词条池（22 条）：2026-10-16 补入「防御力增幅」，2026-10-25 补入「魅力」，
	 * 并新增「魔抗增幅」与三条神器专属稀有词条（套娃宝箱/更好词条/昆虫标本）。
	 */
	public static final EnumSet<Affix> ARTIFACT_POOL = EnumSet.of(
			Affix.LUCK, Affix.DMG_REDUCE, Affix.CHARGE_SPEED, Affix.MAGIC,
			Affix.ENCHANT_BOOST, Affix.HEAL_SHIELD_BOOST, Affix.CHARGE_CAP,
			Affix.UNARMED, Affix.SUMMON,
			//2026-10-13 用户调整：暴击倍数(22)补入神器池（按神器规则上限减半 → 5~50；"效果降低一半"）
			Affix.CRIT_MULT,
			//2026-10-16 用户要求：「负面效果免疫」(70) 在神器池独立概率出现（防具池另有 ×0.30 权重）
			Affix.NEGATIVE_IMMUNE,
			//2026-10-16 用户要求：「防御力增幅」(2) 移出近战武器池、补入神器池（相对权重 ×0.75，见 prepareCandidates）
			Affix.DEFENSE,
			Affix.DEW_DROP, Affix.POTION_BOOST, Affix.HUNGER_SLOW, Affix.NATURAL_REGEN, Affix.BOMB_BOOST,
			//2026-10-25 新增「魅力」(72)：第 6 条神器专属词条（数值不减半，见 artifactOnly）
			Affix.CHARM,
			//2026-10-25 用户要求：「魔抗增幅」(5) 从近战武器池移入神器池（普通词条，数值仍减半）
			Affix.MAGIC_RESIST,
			//2026-10-25 用户新增神器专属稀有词条：套娃宝箱 / 更好词条 / 昆虫标本
			Affix.MATRYOSHKA, Affix.BETTER_AFFIX, Affix.INSECT_SPECIMEN,
			//2026-10-29 精灵魔法石解锁神器词条
			Affix.NATURE_HEALING, Affix.PET_GROWTH);

	/**
	 * 尝试为一件物品掷词条（幂等；不适用时静默跳过）。
	 * 供 Generator 各生成出口与特殊掉落点调用。
	 */
	public static void tryAffix(Item item){
		tryAffix(item, false);
	}

	/**
	 * 尝试为一件物品掷词条（带 force 版）。
	 * force=true 时无视「词条挑战」是否开启（控制台刷装备用，用户口径：无论挑战开没开都掷）。
	 */
	public static void tryAffix(Item item, boolean force){
		tryAffix(item, force, 0.5f);
	}

	/**
	 * 尝试为一件物品掷词条（可调「多 1 条」的追加概率）。
	 * escalation 为每条额外词条的追加概率：默认路径 0.5（原行为不变），
	 * 事件奖励（悲伤幽灵 / 护送村民）传 0.4，使 T1 出 3 条以上的概率由 25% 降到约 16%。
	 */
	public static void tryAffix(Item item, boolean force, float escalation){
		if (item == null) return;
		if (Dungeon.hero == null) return;
		if (!force && !Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) return;
		if (item.hasAffixes()) return;
		rollAffixes(item, -1, escalation);
	}

	/**
	 * 问答房高级奖励：无视挑战开关，强制掷满 count 条词条。
	 * 会先清空该物品已有词条（生成路径可能已掷过），再按词条数量上限收敛。
	 */
	public static void forceAffix(Item item, int count){
		if (item == null || count <= 0) return;
		if (Dungeon.hero == null) return;
		if (item.affixes() != null) item.affixes().clear();
		rollAffixes(item, count, 0f);
	}

	/** 追加随机词条，保留物品已有词条并遵守类型上限。 */
	public static void appendRandomAffixes(Item item, int count){
		if (item == null || count <= 0 || Dungeon.hero == null) return;
		EnumSet<Affix> pool = poolFor(item);
		if (pool == null || pool.isEmpty()) return;
		ArrayList<Affix> candidates = new ArrayList<>(pool);
		prepareCandidates(item, candidates);
		if (item.affixes() != null){
			for (int[] existing : item.affixes()){
				Affix old = Affix.byId(existing[0]);
				if (old != null) candidates.removeIf(a -> a == old);
			}
		}
		int existingCount = item.affixes() == null ? 0 : item.affixes().size();
		int slots = Math.min(count, Math.max(0, maxCountFor(item) - existingCount));
		for (int i = 0; i < slots && !candidates.isEmpty(); i++){
			Affix affix = candidates.remove(Random.Int(candidates.size()));
			item.addAffix(affix.id(), rollValue(affix, Math.max(1, tierOf(item))));
		}
	}

	/** 实际掷点与应用；forcedCount <= 0 时按原数量模型（阶数保底 + escalation 追加）。 */
	private static void rollAffixes(Item item, int forcedCount, float escalation){
		EnumSet<Affix> pool = poolFor(item);
		if (pool == null || pool.isEmpty()) return;

		//神器：数量等概率 1~3，数值另走神器口径（无阶数）
		if (item instanceof Artifact){
			rollArtifactAffixes((Artifact) item, pool);
			return;
		}

		int tier = tierOf(item);
		if (tier <= 0) return;

		ArrayList<Affix> candidates = new ArrayList<>(pool);
		//权重 / 稀有 / 互斥统一后处理（斧类破甲×3、剑类破盾30%、投掷物穿透30%、破甲↔穿甲互斥）
		prepareCandidates(item, candidates);
		//被诅咒武器：诅咒附加额外加权（候选列表再放入一次，≈2× 概率）
		if (item.cursed && candidates.contains(Affix.CURSE_ON_HIT)){
			candidates.add(Affix.CURSE_ON_HIT);
		}

		//数量模型 A1：保底 = 阶数；每多 1 条按 escalation 概率追加（上限按物品类型：法杖为 maxCountFor = 普通上限-1，不重复）
		int max = maxCountFor(item);
		int count = (forcedCount > 0)
				? Math.min(max, forcedCount)
				: Math.min(max, Math.max(1, tier));
		if (forcedCount <= 0) {
			while (count < max && Random.Float() < escalation) count++;
		}
		//按实际候选数收敛（prepareCandidates 可能剔除稀有/互斥项，防越界）
		count = Math.min(count, candidates.size());

		//先掷出全部词条（编号 + 正值）
		ArrayList<int[]> rolled = new ArrayList<>();
		for (int i = 0; i < count && !candidates.isEmpty(); i++){
			Affix affix = candidates.remove(Random.Int(candidates.size()));
			//清除同 id 的重复项（诅咒加权可能放入重复）
			candidates.removeIf(a -> a == affix);
			//破甲(40)与穿甲(6)互斥：同一次掷点内也不共存
			if (affix == Affix.ARMOR_BREAK) candidates.removeIf(a -> a == Affix.ARMOR_PEN);
			if (affix == Affix.ARMOR_PEN) candidates.removeIf(a -> a == Affix.ARMOR_BREAK);
			//充能速度(17)与充能上限(32)互斥（仅法杖）：同一次掷点内也不共存
			if (isWandLike(item)){
				if (affix == Affix.CHARGE_SPEED) candidates.removeIf(a -> a == Affix.CHARGE_CAP);
				if (affix == Affix.CHARGE_CAP) candidates.removeIf(a -> a == Affix.CHARGE_SPEED);
			}
			int value = (affix == Affix.CURSE_ON_HIT) ? rollCurseValue(item.cursed) : rollValue(affix, tier);
			rolled.add(new int[]{affix.id(), value});
		}

		//负数模式：上限 ≥6（神秘商人解锁第 6 / 成就「百词斩」默认 6 / 商人第 7）后，
		//按其它词条数值决定是否翻转 0~2 条为负
		if (maxAffixCount() >= 6){
			applyNegativeAffixes(tier, rolled);
		}

		for (int[] a : rolled){
			item.addAffix(a[0], a[1]);
			//额外耐久词条（投掷物16/护甲39）：上限与当前耐久同步 +value（负值不参与，白名单已排除）
			if (a[1] > 0 && item instanceof AffixDurabilityHolder
					&& (a[0] == Affix.THROW_DURABILITY.id() || a[0] == Affix.ARMOR_DURABILITY.id())){
				((AffixDurabilityHolder) item).extendDurabilityByAffix(a[1]);
			}
		}

		//神圣之剑：携带「圣剑打击」词条概率提升（form1 +5% / form2~4 +8%；受词条数量上限约束）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword){
			boolean hasHolyStrike = false;
			for (int[] a : item.affixes()){
				if (a[0] == Affix.HOLY_SWORD_STRIKE.id()){ hasHolyStrike = true; break; }
			}
			if (!hasHolyStrike && item.affixes().size() < maxCountFor(item)){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword hs =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword) item;
				float p = (hs.form == 1) ? 0.05f : 0.08f;
				if (Random.Float() < p){
					item.addAffix(Affix.HOLY_SWORD_STRIKE.id(), rollValue(Affix.HOLY_SWORD_STRIKE, tier));
				}
			}
		}
	}

	/**
	 * 词条挑战·负数模式：把已掷出的白名单词条中，按"其它词条数值占比"决定翻转 0~2 条为负值。
	 * 概率模型：基础 25%，随平均占比升高至多 70%；数量 1~2（随机，占比越高越易出 2 条）。
	 * 负值 = -(按原规则掷出的正值)，占用原词条位（不额外增加条数）。
	 */
	private static void applyNegativeAffixes(int tier, ArrayList<int[]> rolled){
		//eligible = 已掷出词条 ∩ 白名单
		ArrayList<int[]> eligible = new ArrayList<>();
		for (int[] a : rolled){
			Affix affix = Affix.byId(a[0]);
			if (affix != null && affix.canBeNegative()) eligible.add(a);
		}
		if (eligible.isEmpty()) return;

		//平均占比：每条词条在其 [baseMin, mixMax] 区间内的位置
		float sum = 0f;
		for (int[] a : eligible){
			Affix affix = Affix.byId(a[0]);
			int span = affix.mixMax() - affix.baseMin();
			float ratio = span <= 0 ? 1f : (a[1] - affix.baseMin()) / (float) span;
			sum += Math.max(0f, Math.min(1f, ratio));
		}
		float avgRatio = sum / eligible.size();

		float p = 0.25f + 0.45f * avgRatio; //∈[0.25, 0.70]
		if (Random.Float() >= p) return;

		int negCount = 1 + (Random.Float() < avgRatio ? 1 : 0);
		negCount = Math.min(negCount, eligible.size());

		//不重复地随机挑选 negCount 条
		ArrayList<int[]> tmp = new ArrayList<>(eligible);
		for (int i = 0; i < negCount && !tmp.isEmpty(); i++){
			int[] pick = tmp.remove(Random.Int(tmp.size()));
			Affix affix = Affix.byId(pick[0]);
			//负值 = -(按原规则掷出的正值)；0 值无语义，重掷至 >0（有限次兜底）
			int pos = 0;
			for (int t = 0; t < 20 && pos <= 0; t++){
				pos = rollValue(affix, tier);
			}
			if (pos <= 0) pos = 1;
			pick[1] = -pos;
		}
	}

	/** 神器掷词条：数量等概率 1~artifactMaxCount()，逐个不重复取，数值走 rollArtifactValue。 */
	private static void rollArtifactAffixes(Artifact artifact, EnumSet<Affix> pool){
		ArrayList<Affix> candidates = new ArrayList<>(pool);
		//神器同样过统一后处理（防御力增幅 ×0.75 权重；其余过滤项对神器天然不匹配，不会误伤）
		prepareCandidates(artifact, candidates);
		int count = Math.min(candidates.size(), Random.IntRange(1, artifactMaxCount()));
		for (int i = 0; i < count; i++){
			Affix affix = candidates.remove(Random.Int(candidates.size()));
			artifact.addAffix(affix.id(), rollArtifactValue(affix));
		}
	}

	/** 神器数值：普通词条"仅减最大值"（上限 = floor(mixMax×0.5)）；仅神器专属词条不再减半。public：巨魔锻造师刷新/添加词条复用。 */
	public static int rollArtifactValue(Affix affix){
		if (affix == Affix.CURSE_ON_HIT){
			return rollCurseValue(false);
		}
		//20 空手伤害：2026-10-13 起为双区间打包值，走专用掷点（神器版上限减半）
		if (affix == Affix.UNARMED){
			return rollUnarmedArtifactValue();
		}
		//22 暴击倍数：2026-11-20 词条上限改为 50% 后，神器侧仍保持 5~50（用户口径「神器原本就是 5~50，不变」）
		if (affix == Affix.CRIT_MULT){
			return Random.IntRange( affix.baseMin(), affix.mixMax() );
		}
		int min = affix.baseMin();
		int max = affix.artifactOnly() ? affix.mixMax() : Math.max(min, (int)Math.floor(affix.mixMax() * 0.5f));
		return Random.IntRange(min, max);
	}

	/** 诅咒附加打包值：value = 层数*100 + 持续回合。被诅咒武器层数更高、持续可达 8 回合。 */
	private static int rollCurseValue(boolean cursed){
		int magnitude, duration;
		if (cursed){
			magnitude = Random.IntRange(3, 4);
			duration = Random.IntRange(1, 8);
		} else {
			magnitude = Random.IntRange(1, 4);
			duration = Random.IntRange(1, 3);
		}
		return magnitude * 100 + duration;
	}

	/** 稀有区间出现概率：仅当进入高值区间后再掷一次（破甲 90~100 / 砍倒 35~50）。 */
	private static final float RARE_CHANCE = 0.15f;

	/**
	 * 词条的理论最高值（词条模式下词缀之剑自带词条必定出最高值用）。
	 * 口径与 rollValue 各特判分支一一对应：
	 * - 打包型词条按「分项各取最大」打包（value = 最小*100 + 最大）；
	 * - 破甲/砍倒取稀有区间上限（90~100 → 100 / 35~50 → 50）；
	 * - 其余词条取高值区间上限 mixMax()。
	 */
	public static int maxValue(Affix affix){
		if (affix == Affix.CURSE_ON_HIT) return 4 * 100 + 3;   //诅咒附加：层数4 + 持续3回合
		if (affix == Affix.MAGIC_DAMAGE) return 10 * 100 + 30; //法伤：最小10 / 最大30
		if (affix == Affix.UNARMED)      return 1 * 100 + 40;  //空手伤害：最小增量1 / 最大增量40
		if (affix == Affix.BLOCK)        return 3 * 100 + 12;  //格挡：最小3 / 最大12
		if (affix == Affix.ARMOR_BREAK)  return 100;           //破甲：稀有区上限
		if (affix == Affix.FELL)         return 50;            //砍倒：稀有区上限
		return affix.mixMax();
	}

	/** 数值模型 B1：按阶数概率选区间后均匀掷点（public：巨魔锻造师"添加词条/刷新词条"服务复用）。 */
	public static int rollValue(Affix affix, int tier){
		if (affix == Affix.CURSE_ON_HIT) return rollCurseValue(false);
		if (affix == Affix.MAGIC_DAMAGE) return rollMagicDamageValue(tier);
		//20 空手伤害：2026-10-13 起为双区间打包掷点（最小 0~1 + 最大 5~10/5~40，≥20 降权）
		if (affix == Affix.UNARMED) return rollUnarmedValue(tier);
		//71 格挡：最小 1~3 / 最大 4~12 分别掷点后打包（与阶数无关）
		if (affix == Affix.BLOCK) return rollBlockValue();
		float q = highChance(tier);
		//56 击杀回充：高值区间（3~4%）权重额外降低 80%
		if (affix == Affix.CHARGE_ON_KILL) q *= 0.2f;
		int min, max;
		if (Random.Float() < q){
			//破甲/砍倒：进入高值区间后再按 15% 概率进入稀有区（整体出现率约 1.5%~12%）
			if (affix == Affix.ARMOR_BREAK && Random.Float() < RARE_CHANCE){
				min = 90; max = 100;
			} else if (affix == Affix.FELL && Random.Float() < RARE_CHANCE){
				min = 35; max = 50;
			} else {
				min = affix.mixMin();
				max = affix.mixMax();
			}
		} else {
			min = affix.baseMin();
			max = affix.baseMax();
		}
		if (max < min){
			int t = min; min = max; max = t;
		}
		//23 吸血：区间内按三段加权（低段 ×1、>50%上限 ×0.75、>75%上限 ×0.5），值域不变、高值更稀有
		if (affix == Affix.LIFESTEAL){
			return rollLifestealValue(min, max);
		}
		//50 火焰打击：高值区间内 50~80 段额外压低（[40,49] 权重 1、[50,80] 权重 0.25），值域不变
		if (affix == Affix.FIRE_STRIKE){
			return rollFireStrikeValue(min, max);
		}
		//60/61/62 新增战斗词条：高值段整体权重 ×0.25（用户"50~80 / 50~70 / 25~50 区间概率额外降低"），值域不变
		if (affix == Affix.LASER_STRIKE || affix == Affix.HOLY_SWORD_STRIKE || affix == Affix.BLOOD_SLASH){
			if (max <= affix.mixMin()){
				return Random.IntRange(min, max);	//基础区间：无需压低
			}
			return rollWeightedAbove(min, max, affix.mixMin(), 0.25f);
		}
		//18 力量：≥2 的数值权重 ×0.6（"出现 2 以上数值概率降低 40%"，用户 2026-10-13）
		if (affix == Affix.STRENGTH){
			return rollStrengthValue(min, max);
		}
		return Random.IntRange(min, max);
	}

	/** ㊿ 火焰打击数值：高值区间内对 50~80 段加权压低（权 0.25）；基础区间 [5,40] 内仍均匀。 */
	private static int rollFireStrikeValue( int min, int max ){
		if (max <= Affix.FIRE_STRIKE.mixMin()){
			//未进入高值段（基础区间，最大到 40），无需压低
			return Random.IntRange(min, max);
		}
		int boundary = Affix.FIRE_STRIKE.mixMin() + 9;	//40~49 权重 1，50~80 权重 0.25（"50~80 段额外压低"）
		float[] weight = new float[max - min + 1];
		float total = 0f;
		for (int i = 0; i < weight.length; i++){
			int v = min + i;
			weight[i] = (v <= boundary) ? 1f : 0.25f;
			total += weight[i];
		}
		float r = Random.Float() * total;
		for (int i = 0; i < weight.length; i++){
			r -= weight[i];
			if (r < 0f) return min + i;
		}
		return max; //浮点兜底
	}

	/**
	 * ㉓ 吸血数值：在 [min, max] 内按权重掷点（用户 2026-10-06 裁决）。
	 * 分界按词条上限的比例算：上限 18% → 低段 ≤9、中段 10~13（权 0.75）、高段 14~18（权 0.5）。
	 * 注意口径：被降低的是这两段的**相对密度**，总概率仍归一到 1（低段保持权 1，不额外补偿）。
	 * 段内仍均匀；值域不变，故 18% 依旧出得来，只是明显更稀有。
	 * 负数模式（词条挑战翻负）按**绝对值**分档：-18% 与 +18% 同样稀有。
	 */
	private static int rollLifestealValue( int min, int max ){
		int cap = Affix.LIFESTEAL.mixMax();
		int b50 = cap / 2;
		int b75 = (int)Math.floor( cap * 0.75f );

		float[] weight = new float[max - min + 1];
		float total = 0f;
		for (int i = 0; i < weight.length; i++){
			int v = Math.abs(min + i);
			weight[i] = v <= b50 ? 1f : (v <= b75 ? 0.75f : 0.5f);
			total += weight[i];
		}

		float r = Random.Float() * total;
		for (int i = 0; i < weight.length; i++){
			r -= weight[i];
			if (r < 0f) return min + i;
		}
		return max; //浮点兜底
	}

	/**
	 * ㊺ 法伤数值：打包 value = 最小*100 + 最大（与 CURSE_ON_HIT 同法，不新增存档字段）。
	 * - 基础区间：最小 1~5 / 最大 2~15；
	 * - 高值区间：最小 6~10 / 最大 16~30；
	 * - 区间概率复用 HIGH_CHANCE，tier 即法杖等级（"法杖初始等级越高越容易获得高数值"）；
	 * - 两段**独立**掷点，故可能出现「最小 > 最大」的倒挂，此处交换修正（保证 min ≤ max）。
	 */
	private static int rollMagicDamageValue(int tier){
		float q = highChance(tier);
		int dmgMin, dmgMax;
		if (Random.Float() < q){
			dmgMin = Random.IntRange(6, 10);
			dmgMax = Random.IntRange(16, 30);
		} else {
			dmgMin = Random.IntRange(1, 5);
			dmgMax = Random.IntRange(2, 15);
		}
		if (dmgMax < dmgMin){
			int t = dmgMin; dmgMin = dmgMax; dmgMax = t;
		}
		return dmgMin * 100 + dmgMax;
	}

	//================ 2026-10-13 用户调整：力量降权 / 空手伤害双区间 ================

	/**
	 * ⑱ 力量数值：区间内 ≥2 的数值权重 ×0.6（"出现 2 以上数值概率降低 40%"）。
	 * 基础区间 [0,1] 不受影响；高值区间 [0,5] 中 2~5 明显更稀有（值域不变，5 仍出得来，只是更少见）。
	 */
	private static int rollStrengthValue( int min, int max ){
		return rollWeightedAbove( min, max, 2, 0.6f );
	}

	/**
	 * ⑳ 空手伤害数值（2026-10-13 双区间，打包 value = 最小增量*100 + 最大增量）：
	 * - 最小增量：0~1（上限 1，均匀掷点）；
	 * - 最大增量：按阶数概率 q(t) 进高值区间——基础区间 5~10 / 高值区间 5~40；≥20 权重 ×0.65（"一半数值以上降35%"）。
	 * 显示「1~5」等，见 Affix.valueText 的 unarmed_value 特判。
	 */
	private static int rollUnarmedValue( int tier ){
		float q = highChance(tier);
		int minInc = Random.IntRange(0, 1);
		int maxInc = Random.Float() < q
				? rollWeightedAbove(5, 40, 20, 0.65f)
				: Random.IntRange(5, 10);
		return minInc * 100 + maxInc;
	}

	/** 神器版空手伤害：按神器规则上限减半（最大增量 5~20，≥10 权重 ×0.65）；最小增量仍 0~1。 */
	private static int rollUnarmedArtifactValue(){
		int minInc = Random.IntRange(0, 1);
		int maxInc = rollWeightedAbove(5, 20, 10, 0.65f);
		return minInc * 100 + maxInc;
	}

	/**
	 * 71 格挡数值（用户 2026-10-16）：最小格挡 1~3 随机、最大格挡 4~12 随机，两数**分别**均匀掷点后打包
	 * value = 最小*100 + 最大（同空手伤害/法伤，不新增存档字段）。最大值下限 4 > 最小值上限 3，天然 min ≤ max，无需交换修正。
	 * 注意：实际减伤不在此处结算——复用原版既有武器格挡管线（Hero.drRoll / drMaxValue 的武器段），
	 * 读取见 AffixStats.blockMin / blockMax；本词条不新增任何格挡机制。
	 */
	private static int rollBlockValue(){
		int minBlock = Random.IntRange(1, 3);
		int maxBlock = Random.IntRange(4, 12);
		return minBlock * 100 + maxBlock;
	}

	/** 在 [min,max] 内按权重掷点：数值 ≥threshold 的权重为 highWeight，其余为 1（值域不变，仅改变密度）。 */
	private static int rollWeightedAbove( int min, int max, int threshold, float highWeight ){
		float[] weight = new float[max - min + 1];
		float total = 0f;
		for (int i = 0; i < weight.length; i++){
			weight[i] = (min + i >= threshold) ? highWeight : 1f;
			total += weight[i];
		}
		float r = Random.Float() * total;
		for (int i = 0; i < weight.length; i++){
			r -= weight[i];
			if (r < 0f) return min + i;
		}
		return max; //浮点兜底
	}

	/** 物品阶数（护甲/近战武器/投掷物均为 1~6；超出范围收敛，不可掷词条的类型返回 0）。 */
	public static int tierOf(Item item){
		int tier = 0;
		if (item instanceof MissileWeapon) tier = ((MissileWeapon) item).tier;
		else if (item instanceof Armor) tier = ((Armor) item).tier;
		else if (item instanceof MeleeWeapon) tier = ((MeleeWeapon) item).tier;
		//女猎手之弓：SpiritBow extends Weapon，既不是投掷物也不是近战武器，原本会落到 "其它 → 0"
		//⇒ 加词条路径全部早退（弓实际拿不到词条）。此处固定为 1 阶，让弓可正常掷词条。
		else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow) tier = 1;
		//法杖无阶数：用"升级等级"顶替（用户口径「法杖初始等级越高越容易获得高数值」）
		else if (item instanceof Wand) tier = ((Wand) item).level();
		else return 0;
		//上限放宽到 6：词缀之剑为 6 阶；rollValue 对高值区间概率索引已自行收敛到最高档
		return Math.max(1, Math.min(6, tier));
	}

	/** 类型 → 词条池；不参与的类型返回 null（public：巨魔锻造师服务复用）。 */
	public static EnumSet<Affix> poolFor(Item item){
		if (item instanceof MissileWeapon){
			//投掷子体（由本体投出时临时生成）不掷词条
			if (((MissileWeapon) item).spawnedForEffect) return null;
			return MISSILE_POOL;
		}
		//法杖（纯魔杖 + 法师之杖/黑暗权杖）：独立魔杖池，且不再掷近战词条（用户裁决）。
		//必须放在 Weapon 分支之前 —— MagesStaff/DarkStaff 是 MeleeWeapon 子类，否则会被近战分支截走。
		if (isWandLike(item)){
			EnumSet<Affix> pool = EnumSet.copyOf(WAND_POOL);
			//精灵魔法石未携带时，76 生长魔法不得进入常规法杖词条池
			if (!com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperElfStone.active()){
				pool.remove(Affix.GROWTH_MAGIC);
			}
			Wand core = coreWand(item);
			//45/47/48 三条都要"能造成伤害的法杖"才有结算本体：
			//45＝抬高伤害区间；47＝第二发取本杖掷点的 50%；48＝范围/直线法术再放一次（4 条全为 DamageWand）。
			//非 DamageWand（腐蚀/腐化/再生/锁链/传送链/死亡笔记/亡灵灯笼等）出这三条只会变成哑词条，故整体移除。
			if (!(core instanceof DamageWand)){
				pool.remove(Affix.MAGIC_DAMAGE);
				pool.remove(Affix.DOUBLE_BOLT);
				pool.remove(Affix.DOUBLE_CAST);
			} else {
				//47/48 互斥：单体弹 → 双重飞弹；范围/直线 → 双重施法
				pool.remove(isAreaWand(core) ? Affix.DOUBLE_BOLT : Affix.DOUBLE_CAST);
			}
			//56 击杀回充：仅第 15 层刷出
			if (isFifteenthFloor()){
				pool.add(Affix.CHARGE_ON_KILL);
			}
			//法师初始武器（法师魔杖 MagesStaff）与亡灵法师初始武器（黑暗权杖 DarkStaff）：
			//用户 2026-10-15 指定——**永不出「充能上限(32)」词条**（这两把杖就是职业初始武器本体，
			//按类型判定即可覆盖"初始那件"与后续获得/嬗变的同类杖）。
			//加词条的四条路径（生成掷点 tryAffix / 巨魔锻造师 addRandomAffixes / 新华字典重随 / 控制台 force）
			//全部经 poolFor 取池，故在此剔除即可全路径生效；纯魔杖（普通/连锁/传送连锁/元素/死亡笔记等）不受影响。
			if (item instanceof MagesStaff || item instanceof DarkStaff){
				pool.remove(Affix.CHARGE_CAP);
			}
			return pool;
		}
		if (item instanceof Armor){
			//附魔刻印增幅只对有刻印的护甲开放
			EnumSet<Affix> pool = (((Armor) item).glyph == null) ? withoutEnchantBoost(ARMOR_POOL) : EnumSet.copyOf(ARMOR_POOL);
			//护甲额外耐久：仅"有耐久机制的护甲"（实现 AffixDurabilityHolder）可刷到
			if (item instanceof AffixDurabilityHolder){
				pool.add(Affix.ARMOR_DURABILITY);
			}
			return pool;
		}
		if (item instanceof Weapon){
			//弓类（灵能弓 SpiritBow / 强化灵能弓 EnhancedSpiritBow）：用户 2026-10-19——
			//**只出「投掷物词条」**，替换 2026-10-16 的 "WEAPON_POOL ∪ {15,44}" 口径
			//（那套池会把武器/护甲类词条一并带出，如 4 生命增幅、10 幸运、11 移速、24/25 经验金币 等，
			//  与弓"远程投掷"的定位不符，用户报此 BUG）。
			//- 16 投掷物额外耐久 / 26 投掷物返回 仍排除：弓无耐久对象（不实现 AffixDurabilityHolder）、
			//  SpiritArrow.onThrow 覆写后不走 MissileWeapon.rangedHit ⇒ 不会返回，加进去就是哑词条；
			//- 必须在本分支最前直接返回：弓不是 MeleeWeapon，不参与斧/剑/锤/鞭的条件入池。
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow){
				EnumSet<Affix> bowPool = EnumSet.copyOf(MISSILE_POOL);
				bowPool.remove(Affix.THROW_DURABILITY);
				bowPool.remove(Affix.THROW_RETURN);
				return bowPool;
			}
			//附魔刻印增幅只对有附魔的武器开放；必须返回副本（条件增补不得污染静态池）
			EnumSet<Affix> pool = (((Weapon) item).enchantment == null)
					? withoutEnchantBoost(WEAPON_POOL)      // 已是副本
					: EnumSet.copyOf(WEAPON_POOL);
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre){
				pool.add(Affix.MAGIC_DAMAGE);
				pool.add(Affix.MAGIC);
			}
			//条件入池：斧类 = 砍倒 + 破盾；剑类 = 破盾（30% 稀少在候选层过滤）；锤类 = 眩晕；鞭类 = 鞭打
			if (item instanceof MeleeWeapon){
				if (isAxe(item)){
					pool.add(Affix.FELL);
					pool.add(Affix.SHIELD_BREAK);
				} else if (isSword(item)){
					pool.add(Affix.SHIELD_BREAK);
				}
				if (isHammer(item)){
					pool.add(Affix.STUN);
				}
				if (isWhip(item)){
					pool.add(Affix.WHIP_LASH);
				}
				//56 击杀回充：仅近战武器与法杖，仅第 15 层刷出
				if (isFifteenthFloor()){
					pool.add(Affix.CHARGE_ON_KILL);
				}
			}
			return pool;
		}
		if (item instanceof Artifact){
			return artifactPoolFor((Artifact) item);
		}
		return null;
	}

	/** 去掉"附魔刻印增幅"的池副本（无附魔/刻印时不参与）。 */
	private static EnumSet<Affix> withoutEnchantBoost(EnumSet<Affix> base){
		EnumSet<Affix> copy = EnumSet.copyOf(base);
		copy.remove(Affix.ENCHANT_BOOST);
		return copy;
	}

	/** 神器池：充能上限仅对"具数上限型"神器开放（百分比型 chargeCap==100 或 无上限 chargeCap<=0 移除）。 */
	private static EnumSet<Affix> artifactPoolFor(Artifact artifact){
		EnumSet<Affix> pool = EnumSet.copyOf(ARTIFACT_POOL);
		//精灵魔法石未携带时，77 自然疗愈 / 78 宠物生长不得进入常规神器词条池
		if (!com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperElfStone.active()){
			pool.remove(Affix.NATURE_HEALING);
			pool.remove(Affix.PET_GROWTH);
		}
		if (!artifact.hasNumericChargeCap()){
			pool.remove(Affix.CHARGE_CAP);
		}
		//55 充能重置：仅神器，仅第 15 层刷出
		if (isFifteenthFloor()){
			pool.add(Affix.CHARGE_RESET);
		}
		return pool;
	}

	//================ 第二期：法杖本体判定与楼层闸门 =================

	/** 取"法杖本体"：纯魔杖返回自身；法师之杖/黑暗权杖返回其内嵌魔杖（未装内嵌则 null）。 */
	private static Wand coreWand(Item item){
		if (item instanceof Wand) return (Wand) item;
		if (item instanceof MagesStaff) return ((MagesStaff) item).getWand();
		if (item instanceof DarkStaff) return ((DarkStaff) item).getWand();
		return null;
	}

	/** 范围/直线法杖（用户裁决 "48 = 火焰/爆裂/棱镜/裂解 4 条"）；其余单体弹归 47。 */
	private static boolean isAreaWand(Wand wand){
		return wand instanceof WandOfFireblast
				|| wand instanceof WandOfBlastWave
				|| wand instanceof WandOfPrismaticLight
				|| wand instanceof WandOfDisintegration;
	}

	/** 55/56 的"仅15楼层"闸门：只在第 15 层刷出（刷到后效果照常生效，不随楼层失效）。 */
	private static boolean isFifteenthFloor(){
		return Dungeon.depth == 15;
	}

	//================ 武器分类与候选后处理（40~44 新增词条）================

	/** 稀有入池概率：剑类破盾 / 投掷物穿透（30%）。 */
	private static final float RARE_POOL_CHANCE = 0.30f;

	/** 斧类：手斧 / 战斧 / 巨斧 / 巨型双刃斧（黄金变体为同类旗标，instanceof 全覆盖）。 */
	private static boolean isAxe(Item item){
		return item instanceof HandAxe || item instanceof BattleAxe
				|| item instanceof Greataxe || item instanceof GiantDoubleAxe;
	}

	/** 锤类：小锤 / 羊角锤 / 战锤 / 重锤（不含钉头锤/短棒）。 */
	private static boolean isHammer(Item item){
		return item instanceof SmallHammer || item instanceof ClawHammer
				|| item instanceof WarHammer || item instanceof HeavyHammer;
	}

	/** 鞭类：仅鞭子（鞭打(57) 专属）。 */
	private static boolean isWhip(Item item){
		return item instanceof Whip;
	}

	/** 剑类（标准剑族 15 件）：短剑族 / 长剑 / 巨剑 / 阔剑 / 刺剑 / 剑柄 / 圣剑 / 各特殊剑。 */
	private static boolean isSword(Item item){
		return item instanceof WornShortsword || item instanceof Shortsword || item instanceof Sword
				|| item instanceof Longsword || item instanceof Greatsword || item instanceof GiantBroadsword
				|| item instanceof Rapier || item instanceof BrokenSwordHilt || item instanceof HeroHolySword
				|| item instanceof MalaySword || item instanceof GodKingSword || item instanceof TenguMagicSword
				|| item instanceof SwordOfChange || item instanceof TransmutationSword || item instanceof WordSword;
	}

	/**
	 * 候选列表统一后处理（生成掷点 / 巨魔锻造师加词条 / 新华字典重随 三条路径共用）：
	 * 1) 互斥：破甲(40) ↔ 穿甲(6) 不共存（含物品已有词条的情形）；
	 * 2) 权重：斧类近战 且 候选含破甲 → 重复入列（合计 ×3）；
	 * 3) 稀有过滤：剑类破盾、投掷物（含弓类）穿透 → 仅 30% 概率保留在候选中；
	 * 4) 第三期战斗词条（49~53）：近战侧掷中权重 ×0.2（魔杖侧正常），按 20% 概率保留（期望等价）。
	 */
	public static void prepareCandidates(Item item, ArrayList<Affix> candidates){
		if (item == null || candidates == null || candidates.isEmpty()) return;

		//弓类（灵能弓/强化灵能弓）走投掷物池（见 poolFor），概率口径与投掷物一致：
		//穿透按 30% 稀有入池、战斗特效词条按 70% 保留。弓不是 MissileWeapon，故单独判定（用户 2026-10-19）。
		boolean projectileLike = item instanceof MissileWeapon
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;

		//1) 破甲 ↔ 穿甲 互斥（物品已持有任一条时，移除另一条）
		if (item.affixValue(Affix.ARMOR_BREAK.id()) != 0){
			candidates.removeIf(a -> a == Affix.ARMOR_PEN);
		}
		if (item.affixValue(Affix.ARMOR_PEN.id()) != 0){
			candidates.removeIf(a -> a == Affix.ARMOR_BREAK);
		}

		//1b) 充能速度(17) ↔ 充能上限(32) 互斥（仅法杖：两条都在法杖池，避免同时出现）
		if (isWandLike(item)){
			if (item.affixValue(Affix.CHARGE_SPEED.id()) != 0){
				candidates.removeIf(a -> a == Affix.CHARGE_CAP);
			}
			if (item.affixValue(Affix.CHARGE_CAP.id()) != 0){
				candidates.removeIf(a -> a == Affix.CHARGE_SPEED);
			}
		}

		//2) 破甲：斧类武器额外加权（再入列 2 次 → 合计 ×3）
		if (item instanceof MeleeWeapon && isAxe(item) && candidates.contains(Affix.ARMOR_BREAK)){
			candidates.add(Affix.ARMOR_BREAK);
			candidates.add(Affix.ARMOR_BREAK);
		}

		//3) 稀有过滤：剑类破盾 / 投掷物（含弓类）穿透
		if (item instanceof MeleeWeapon && isSword(item) && candidates.contains(Affix.SHIELD_BREAK)
				&& Random.Float() >= RARE_POOL_CHANCE){
			candidates.removeIf(a -> a == Affix.SHIELD_BREAK);
		}
		if (projectileLike && candidates.contains(Affix.PIERCE)
				&& Random.Float() >= RARE_POOL_CHANCE){
			candidates.removeIf(a -> a == Affix.PIERCE);
		}

		//4) 第三期战斗词条（49~53）：近战侧掷中权重 ×0.2（魔杖侧正常——魔杖走 poolFor 的 WAND_POOL
		//   分支，不经过 Weapon 分支，天然不受此过滤影响；此处的 MeleeWeapon 分支只会被纯近战走到）
		if (item instanceof MeleeWeapon){
			for (Affix e : E_GROUP_AFFIXES){
				if (candidates.contains(e) && Random.Float() >= 0.2f){
					candidates.removeIf(a -> a == e);
				}
			}
		}

		//4b) 投掷物 · 新增战斗特效词条（50/51/52/60/61/62）：刷出概率比法杖低 30%（按 70% 概率保留；数值掷点不变）
		//    弓类同口径（2026-10-19：弓走投掷物池后，特效词条概率与投掷物一致，而非近战侧 ×0.2）
		if (projectileLike){
			for (Affix e : MISSILE_STRIKE_AFFIXES){
				if (candidates.contains(e) && Random.Float() >= 0.7f){
					candidates.removeIf(a -> a == e);
				}
			}
		}

		//5) 防具技能词条（63~70）权重压低（仅护甲；用户 2026-10-16）
		//   字面「权重下降 X%」按**相对权重**实现：以概率 (1−X) 保留在候选中，期望等价（与 4) 同法）。
		if (item instanceof Armor){
			//电爆 ×0.90
			weightFilter(candidates, Affix.ELECTRO_BURST, 0.90f);
			//烈狱海（稀有）×0.75，再叠加稀有降权 ×0.30
			weightFilter(candidates, Affix.INFERNO_SEA, 0.75f * RARE_POOL_CHANCE);
			//落石甲（稀有）×0.85，再叠加稀有降权 ×0.30
			weightFilter(candidates, Affix.ROCKFALL_ARMOR, 0.85f * RARE_POOL_CHANCE);
			//负面效果免疫：防具池权重 ×0.30（神器池为独立概率，不受此过滤影响）
			weightFilter(candidates, Affix.NEGATIVE_IMMUNE, 0.30f);
			//空手专属词条（79~81）：仅护甲池，且只有英雄处于空手状态时才允许掷出；
			//非空手时直接从候选移除，避免持械时仍刷出只有空手才会出现的词条（2026-11-22 用户反馈）。
			boolean unarmed = Dungeon.hero != null
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker
							.hasWeapon( Dungeon.hero );
			if (unarmed){
				//基础保留 0.80，随空手持续时间提升至 0.88
				float unarmedRetention = 0.80f + com.shatteredpixel.shatteredpixeldungeon.actors.buffs
						.UnarmedStreakTracker.refreshBonus();
				weightFilter(candidates, Affix.PIERCING_FIST, unarmedRetention);
				weightFilter(candidates, Affix.FLASH_PUNCH, unarmedRetention);
				weightFilter(candidates, Affix.GHOST_STEP, unarmedRetention);
			} else {
				candidates.removeIf( a -> a == Affix.PIERCING_FIST
						|| a == Affix.FLASH_PUNCH
						|| a == Affix.GHOST_STEP );
			}
		}

		//6) 神器：防御力增幅(2) 相对权重 ×0.75（用户 2026-10-16「概率 -25%」；
		//   与 5) 同法：以 75% 概率保留在候选中，期望权重 ×0.75，等价"出现概率降低 25%"）
		if (item instanceof Artifact){
			weightFilter(candidates, Affix.DEFENSE, 0.75f);
		}

		//7) 稀有词条降权（2026-10-25 用户指定）：
		//   幸运/攻击距离/火元素附伤/诅咒附加/击杀回充 ×0.8；套娃 ×0.64；更好词条 ×0.60；昆虫标本 ×0.85。
		//   魔抗增幅只在**神器池**降权（护甲池保持原权重，近战武器池已移除）。
		//   「更好词条」(74) 生效时，所有稀有词条的保留概率再 +X 个百分点（封顶 100%）。
		float rareBoost = AffixStats.betterAffixBoost();
		for (Affix a : Affix.values()){
			if (!a.isRare()) continue;
			if (a == Affix.MAGIC_RESIST && !(item instanceof Artifact)) continue;
			weightFilter(candidates, a, Math.min(1f, rareWeight(a) + rareBoost));
		}
	}

	/** 稀有词条基础保留权重（相对权重）：值越大概率越低。 */
	private static float rareWeight(Affix affix){
		switch (affix){
			//「额外下降」按在稀有基础 0.8 上再乘：0.8×0.8 = 0.64
			case MATRYOSHKA:     return 0.64f;
			//0.8×0.75 = 0.60
			case BETTER_AFFIX:   return 0.60f;
			//「下降 15%」不额外叠乘
			case INSECT_SPECIMEN:return 0.85f;
			//幸运 / 攻击距离 / 火元素附伤 / 诅咒附加 / 击杀回充 / 魔抗增幅（神器侧）：-20%
			default:             return 0.80f;
		}
	}

	/** 相对权重过滤：候选含该词条时，以 prob 概率保留（否则移除）；prob ≥1 不动、≤0 直接移除。 */
	private static void weightFilter( ArrayList<Affix> candidates, Affix affix, float prob ){
		if (!candidates.contains( affix )) return;
		if (prob >= 1f) return;
		if (prob <= 0f || Random.Float() >= prob){
			candidates.removeIf( a -> a == affix );
		}
	}

	/** 第三期战斗词条集合（49~53，近战+魔杖双池；近战侧权重 ×0.2）。 */
	public static final EnumSet<Affix> E_GROUP_AFFIXES = EnumSet.of(
			Affix.METEOR, Affix.FIRE_STRIKE, Affix.ICE_SLASH, Affix.VINE_STRIKE, Affix.TAUNT,
			Affix.LASER_STRIKE, Affix.HOLY_SWORD_STRIKE, Affix.BLOOD_SLASH);
}
