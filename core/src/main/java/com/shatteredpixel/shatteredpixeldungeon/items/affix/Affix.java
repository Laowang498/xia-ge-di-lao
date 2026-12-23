/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条（Affix）定义表：词条挑战中，地牢内生成的装备/武器/投掷物按阶数概率附带随机词条。
 * - 编号 7 为空缺（用户列表原样保留）；
 * - 每条词条有两组区间：基础区间 [baseMin, baseMax] 与高值区间 [mixMin, mixMax]，
 *   由阶数决定进入高值区间的概率（见 AffixRoller）；
 * - 21~25 号用户只给了单区间，构造时按中点拆分为基础/高值两段（保持与老词条一致的概率模型）；
 * - percent=true 表示数值为百分比（显示带 %，结算时 /100）；
 * - 45~58 为「法杖词条与新增战斗词条」段（见 docs\法杖词条与新增词条；第一期只落地 46/57）：
 *   法杖词条池见 AffixRoller.WAND_POOL；其中 57 号内部 ×10 存储（valueText 特判，显示一位小数）。
 * - 2026-10-13 用户调整：⑭攻击距离上限 4→2 且移出护甲池；⑳空手伤害改双区间（最小*100+最大 打包）；
 *   ⑱力量 ≥2 数值权重 ×0.6；新增 59 号护甲词条「反伤」；神器池补入 ㉒暴击倍数（按神器规则上限减半）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public enum Affix {

	//名称（内部键）、基础区间、高值区间、是否百分比
	ATTACK			(1,  "attack",			0, 3,	5, 15,	false),
	DEFENSE			(2,  "defense",			0, 1,	3, 10,	false),
	MAGIC			(3,  "magic",			0, 5,	10, 50,	true),
	HEALTH			(4,  "health",			1, 10,	5, 40,	false),
	MAGIC_RESIST	(5,  "magic_resist",	0, 2,	3, 15,	false),
	ARMOR_PEN		(6,  "armor_pen",		0, 2,	0, 10,	false),
	SUMMON			(8,  "summon",			0, 5,	5, 80,	true),
	ELEM_RESIST		(9,  "elem_resist",		0, 10,	10, 50,	true),
	/** ⑩ 幸运：2026-10-28 用户调整上限 120% → 70%（神器池按普通词条减半 → 35%）。 */
	LUCK			(10, "luck",			5, 20,	20, 70,	true),
	MOVE_SPEED		(11, "move_speed",		5, 20,	20, 100,true),
	ATTACK_SPEED	(12, "attack_speed",	10, 30,	30, 100,true),
	ACCURACY		(13, "accuracy",		10, 30,	30, 100,true),
	/**
	 * ⑭ 攻击距离：近战额外 +X 格。上限 2（用户 2026-10-13 调整：原 mix 上限 4 → 2）；
	 * 同日护甲池已移除该词条（见 AffixRoller.ARMOR_POOL），仅武器/投掷物可出。
	 */
	REACH			(14, "reach",			0, 1,	0, 2,	false),
	THROW_DMG		(15, "throw_dmg",		1, 4,	1, 12,	false),
	THROW_DURABILITY(16, "throw_dura",		2, 5,	5, 100,	false),
	CHARGE_SPEED	(17, "charge_speed",	5, 10,	15, 100,true),
	/** ⑱ 力量：+X STR。区间内 ≥2 的数值权重 ×0.6（"出现 2 以上数值概率降低 40%"，用户 2026-10-13；见 AffixRoller.rollStrengthValue）。 */
	STRENGTH		(18, "strength",		0, 1,	0, 5,	false),
	EVASION			(19, "evasion",			5, 15,	5, 80,	true),
	/**
	 * ⑳ 空手伤害（用户 2026-10-13 改为双区间）：同时增加空手的最小与最大伤害，**打包存储**
	 * value = 最小增量*100 + 最大增量（与 CURSE_ON_HIT / MAGIC_DAMAGE 同法，不新增存档字段）。
	 * - 最小增量：0~1（上限 1，均匀掷点）；
	 * - 最大增量：基础区间 5~10 / 高值区间 5~40（高值概率沿用 q(t)），≥20 权重 ×0.65（"一半数值以上降35%"）。
	 * 本行 baseMin~mixMax 填的是**最大增量**区间 5~40，供 colorTag 按最大值取色（见 colorTag 特判）；
	 * 掷点走 AffixRoller.rollUnarmedValue / rollArtifactValue 特判。
	 */
	UNARMED			(20, "unarmed",			5, 10,	5, 40,	false),
	//以下 5 条为用户后加词条（单区间构造时按中点拆分基础/高值区间）
	//2026-11-20 用户调整：暴击率上限 70%、暴击倍数上限 50%
	CRIT_CHANCE		(21, "crit_chance",		5, 70,	true),
	CRIT_MULT		(22, "crit_mult",		5, 50,	true),
	/** ㉓ 吸血：区间 2~18%（原 2~20，用户 2026-10-06 裁决）；区间内高值加权见 AffixRoller.rollLifestealValue。 */
	LIFESTEAL		(23, "lifesteal",		2, 18,	true),
	EXP_GAIN		(24, "exp_gain",		10, 200,true),
	GOLD_GAIN		(25, "gold_gain",		10, 100,true),
	/** ㉖ 投掷物返回：投掷物命中时按概率返回（仅护甲与投掷物武器池可出）。 */
	THROW_RETURN	(26, "throw_return",	5, 100,	true),
	//以下 27~33 为用户新增词条
	/** ㉗ 火元素附伤：命中时附加火元素伤害（武器/投掷物）。 */
	FIRE_BONUS		(27, "fire_bonus",			1, 15,	false),
	/** ㉘ 毒元素附伤：命中时附加毒元素伤害（武器/投掷物）。 */
	POISON_BONUS	(28, "poison_bonus",		1, 15,	false),
	/** ㉙ 伤害减免：受到所有类型伤害 ×(1-X/100)，全身合计上限 50%（防具/神器）。 */
	DMG_REDUCE		(29, "dmg_reduce",			5, 30,	true),
	/** ㉚ 附魔刻印效果增幅：附魔/刻印强度 ×(1+X/100)，仅出现在有附魔的武器/防具（防具/神器/武器）。 */
	ENCHANT_BOOST	(30, "enchant_boost",		10, 100,true),
	/** ㉛ 治疗护盾增幅：治疗量与护盾获取 ×(1+X/100)（防具/神器）。 */
	HEAL_SHIELD_BOOST (31, "heal_shield_boost",	10, 100,true),
	/** ㉜ 充能上限：具数上限型神器充能上限 +X（仅非百分比充能型神器）。 */
	CHARGE_CAP		(32, "charge_cap",			1, 8,	false),
	/** ㉝ 诅咒附加：命中时叠加亡灵诅咒（打包 value = 层数*100 + 持续回合；仅武器）。 */
	CURSE_ON_HIT	(33, "curse_on_hit",		1, 4,	false),
	//以下 34~38 为仅神器可刷新的专属词条（上限不再减半）
	/** ㉞ 露水掉落率：高草露水掉落率 ×(1+X/100)（仅神器）。 */
	DEW_DROP		(34, "dew_drop",			5, 50,	true),
	/** ㉟ 药水效果增幅：药水效果 ×(1+X/100)（仅神器；力量药水与合剂除外）。 */
	POTION_BOOST	(35, "potion_boost",		10, 50,	true),
	/** ㊱ 饥饿速率降低：饥饿累积速率 ×(1-X/100)（仅神器）。2026-10-28 用户调整上限 80% → 50%。 */
	HUNGER_SLOW		(36, "hunger_slow",			5, 50,	true),
	/** ㊲ 自然生命恢复效率：自然恢复速度 ×(1+X/100)（仅神器）。2026-10-28 用户调整上限 200% → 100%。 */
	NATURAL_REGEN	(37, "natural_regen",		10, 100,true),
	/** ㊳ 炸弹增幅：所有炸弹伤害 ×(1+X/100)（仅神器）。 */
	BOMB_BOOST		(38, "bomb_boost",			20, 300,true),
	//以下 39 为"有耐久机制的护甲"专属词条（数值口径与投掷物额外耐久完全一致）
	/** ㊴ 护甲额外耐久：有耐久机制的护甲耐久上限 +X（仅 BreakableMail/BoulderArmor/OstanHeavyArmor）。 */
	ARMOR_DURABILITY(39, "armor_dura",		2, 5,	5, 100,	false),
	//以下 40~44 为用户新增词条（见 docs\新增词条40-44）
	/**
	 * ㊵ 破甲：本次武器攻击按 X% 无视目标防御（仅武器/投掷物；与穿甲(6)互斥）。
	 * 区间 [10,100]，90~100 为稀有区（仅高值区间再 15% 概率进入，见 AffixRoller.rollValue）。
	 */
	ARMOR_BREAK		(40, "armor_break",		10, 45,	45, 89,	true),
	/**
	 * ㊶ 砍倒：斧类专属，攻击命中时附加"持武器者最大生命值 × X%"的伤害。
	 * 区间 [1,50]，35~50 为稀有区（仅高值区间再 15% 概率进入）。
	 */
	FELL			(41, "fell",			1, 17,	17, 34,	true),
	/** ㊷ 破盾：斧类主池 + 剑类小概率（30% 入池）；对被护盾吸收量额外扣盾，绝不溢出本体。 */
	SHIELD_BREAK	(42, "shield_break",	10, 100,	true),
	/** ㊸ 眩晕：锤类专属，命中时按 X% 概率麻痹（BOSS/小BOSS 无效）。 */
	STUN			(43, "stun",			1, 30,	true),
	/** ㊹ 穿透：投掷物专属稀有（30% 入池），可额外穿透的目标数（0~3）。 */
	PIERCE			(44, "pierce",			0, 3,	false),
	//以下 45~58 为「法杖词条与新增战斗词条」（见 docs\法杖词条与新增词条）
	//第一期落地 46/57；第二期落地 45/47/48/55/56；第三期落地 49~53；54 与 58 待第四期
	/**
	 * ㊻ 法术穿透：本次法术伤害固定无视目标 X 点魔抗（口径同穿甲 6 号；百分比削减是另一类破甲词条）。
	 * 目标无魔抗来源时无效果；仅对「反魔法符文」通道的魔法伤害生效。
	 */
	MAGIC_PEN		(46, "magic_pen",		1, 4,	5, 8,	false),
	/**
	 * ㊼ 鞭打：鞭子专属，命中时造成目标最大生命值 × X% 的真实伤害。
	 * 2026-10-30 玩家口径：区间改为 0.1%~6.0%（内部 ×10 存储：1~60 ⇔ 0.1%~6.0%；基础 1~30 / 高值 30~60）；
	 * 对 BOSS 降低 93%（只保留 7% 效果，见 Weapon 命中结算处的 BOSS 折减）。
	 */
	WHIP_LASH		(57, "whip_lash",		1, 30,	30, 60,	false),
	/**
	 * ㊽ 击杀回血：武器/投掷物专属，英雄阵营击杀时恢复 1~5 点生命（受治疗增幅影响）。
	 * 基础 1~3 / 高值 3~5（内部即血量点数，不走 ×10）。
	 */
	KILL_HEAL		(58, "kill_heal",		1, 3,	3, 5,	false),
	/**
	 * ㊺ 法伤：法杖面板伤害加成，**仅 DamageWand**（"只限能造成伤害的法杖"）。
	 * 特殊打包 value = 最小*100 + 最大（与 CURSE_ON_HIT 同法，不新增存档字段）：
	 *   基础区间 最小 1~5 / 最大 2~15；高值区间 最小 6~10 / 最大 16~30（见 rollMagicDamageValue）。
	 * 注意：本条的 baseMin~mixMax 填的是**最大值**区间 2~30，供 colorTag 按最大值取色（见 colorTag 特判）。
	 */
	MAGIC_DAMAGE	(45, "magic_damage",	2, 15,	16, 30,	false),
	/** ㊼ 双重飞弹：单体弹法杖专属，释放时按 X% 概率追加一发魔法飞弹（第二发伤害 50%）。与 48 互斥。 */
	DOUBLE_BOLT		(47, "double_bolt",		15, 50,	50, 90,	true),
	/** ㊽ 双重施法：范围/直线法杖专属，释放时按 X% 概率再施放一次法术。与 47 互斥。 */
	DOUBLE_CAST		(48, "double_cast",		8, 28,	28, 50,	true),
	/** 55 号 充能重置：仅神器、仅第 15 层刷出；使用护甲主动技时按 X% 概率重置其充能。 */
	CHARGE_RESET	(55, "charge_reset",	1, 8,	8, 15,	true),
	/** 56 号 击杀回充：仅近战武器与法杖、仅第 15 层刷出；击杀时按 X% 概率回复护甲主动技充能（3~4 段权重额外降 80%）。 */
	CHARGE_ON_KILL	(56, "charge_on_kill",	1, 2,	3, 4,	true),
	//以下 49~53 为第三期新增战斗词条（近战+魔杖双池；近战侧掷中权重 ×0.2，见 AffixRoller.prepareCandidates）
	/**
	 * ㊾ 毁灭陨石：命中时按 X% 概率在全图标记 50 格（必有 18 格在自身 2 格内、9 格在命中单位 1 格内；
	 * 每格 40% 概率改标怪物所在格），下回合落石对格内敌人造成 40~100 物理伤害（受法术增幅）。
	 * 内置 50 回合冷却（见 AffixCombatFuncs）。
	 */
	METEOR			(49, "meteor",			5, 15,	15, 25,	true),
	/**
	 * ㊿ 火焰打击：命中时按 X% 概率在目标处播放火焰特效，造成 3~12 火焰伤害（受法术增幅）+ 每级 +2~4。
	 * 高值区间 50~80 段额外压低（见 AffixRoller.rollValue）。内置 4 回合冷却。
	 */
	FIRE_STRIKE		(50, "fire_strike",		5, 40,	40, 80,	true),
	/**
	 * ㊿ 冰冻斩击：命中时按 X% 概率播放蓝色斩击特效，造成 3~12 魔法伤害（受法术增幅）+ 每级 +1~3，
	 * 并施加冻伤 5 回合（已冻伤则改为冰冻 2 回合）。内置 8 回合冷却。
	 */
	ICE_SLASH		(51, "ice_slash",		5, 25,	25, 50,	true),
	/**
	 * ㊿ 藤蔓打击：命中时按 X% 概率束缚目标 3 回合，并在其周围召唤 2 个腐莓触手
	 * （受召唤物增幅，入 isSummon 白名单）持续 20 回合。内置 40 回合冷却。
	 */
	VINE_STRIKE		(52, "vine_strike",		5, 25,	25, 50,	true),
	/** ㊿ 嘲讽：命中时按 X% 概率对非 BOSS/小 BOSS 目标施加敌意符石效果（强制索敌英雄 20 回合）。无冷却。 */
	TAUNT			(53, "taunt",			5, 20,	20, 35,	true),
	//以下 59 为 2026-10-13 新增护甲词条（编号 54/58 已被"丛林祝福/处决"预留，7 号保持空缺，故取 59）
	/**
	 * ㊾ 反伤：护甲专属。受到物理攻击伤害后，向攻击者反弹**固定**物理伤害（数值即反弹量，
	 * 经攻击者护甲 DR 减免；陷阱/坠落/魔法/元素/持续伤害不触发）。见 AffixCombatFuncs.onHeroPhysicalHit。
	 * 区间 [0,15]，单区间构造拆分为基础 0~7 / 高值 7~15。
	 */
	THORNS			(59, "thorns",			0, 15,	false),
	//以下 60~62 为 2026-10-14 新增战斗词条（近战+魔杖双池；近战侧掷中权重 ×0.2，同 49~53）
	/**
	 * 60 激光打击：命中时朝目标发射一道穿透激光（自施术者沿直线贯穿至墙体，命中路径上所有敌人），
	 * 造成 5~12 魔法伤害（受法术增幅/珠光护手）+ 每级 +1 最低 / +3 最高。内置 5 回合冷却。
	 */
	LASER_STRIKE	(60, "laser_strike",		10, 50,	50, 80,	true),
	/**
	 * 61 圣剑打击：命中时自目标头顶落下炽天使之剑（剑锋朝下），落地爆十字圣光并飘散粒子，
	 * 造成 5~12 真实伤害（受法术增幅/珠光护手）+ 每级 +1 最低 / +3 最高；
	 * 延迟 1 秒后在十字范围（命中格 + 上下左右）重复一次。内置 5 回合冷却。
	 */
	HOLY_SWORD_STRIKE(61, "holy_sword_strike",	5, 50,	50, 70,	true),
	/**
	 * 62 血色斩击：命中时朝目标斩出一道穿透的血色刀光（贯穿路径上所有敌人），
	 * 造成 5~15 物理伤害（受攻击力增幅/暴击率/暴击倍数，**不受**法术增幅与珠光护手）+ 每级 +1 最低 / +3 最高；
	 * 造成实际伤害的 50% 回复自身血量，每个命中目标 50% 概率流血 5 回合。内置 5 回合冷却。
	 */
	BLOOD_SLASH		(62, "blood_slash",		10, 25,	25, 50,	true),
	//以下 63~70 为 2026-10-16 新增「防具技能词条」（8 条；仅进护甲池，负面免疫另进神器池）。
	//共同口径：词条值 = 触发概率（percent），除 68 毒甲的值为「回敬毒伤点数」；受击统一入口见 AffixArmorSkillFuncs.onDamaged。
	/**
	 * 63 地刺：受到物理攻击 → 环绕自身 8 格生成地刺，**生成即结算**；下回合半径 +1（上限 2）并对新覆盖敌人再结算，
	 * 共 2 回合后消失。范围敌人受 `5+最小DR ~ 12+最大DR` 物理伤害；自身免伤。无冷却。
	 */
	ARMOR_SPIKE		(63, "armor_spike",		10, 90,	true),
	/**
	 * 64 无敌：受到**攻击伤害**时按值% 概率获得原版无敌 2 回合（**只有敌人单位的攻击才算**——
	 * 环境地形(毒气/火焰/电场)、持续伤害、饥饿、陷阱坠落、英雄自身/友军一律不触发，
	 * 见 AffixArmorSkillFuncs.isAttackDamageSource）。
	 * **最大概率 25%**（2026-10-17 优化）：词条值区间收窄为 1~25，且结算处再夹取 ≤25%（见
	 * AffixArmorSkillFuncs.effectiveInvincibleChance）。**内置冷却 5 回合**（2026-10-18 新增，不显示）。
	 */
	INVINCIBLE		(64, "invincible",		1, 25,	true),
	/** 65 愤怒：每损失 5% 生命 → **全来源**对敌伤害 +值%（并入 DamageAmpStats 伤害增幅，见 LegendTalentFuncs.onRageDamage）。 */
	ANGER			(65, "anger",			1, 5,	true),
	/**
	 * 66 电爆：受击 → 十字（含自身格、自身免伤）`5~13` 电流伤害；
	 * 走电流元素通道（受法术增幅/珠光护手/伤害增幅 + 目标元素抗性）。内置 1 回合冷却（不显示）。
	 */
	ELECTRO_BURST	(66, "electro_burst",	10, 40,	true),
	/**
	 * 67 烈狱海（稀有）：受击 → 自身 3×3 起火，每回合扩 1 格至多 5 格；`10~20` 火焰 + 3 回合灼烧；自身免伤。
	 * 内置 5 回合冷却（不显示）。
	 */
	INFERNO_SEA		(67, "inferno_sea",		5, 30,	true),
	/**
	 * 68 毒甲：受击 → 回敬攻击者毒伤，**数值即回敬点数**（基础区间 1~3 / 高值区间 3~8）。
	 * 口径（用户 2026-10-16）：不叠中毒、不受任何增幅、**无视护甲**，但**仍走元素抗性通道**（毒元素）。
	 */
	POISON_ARMOR	(68, "poison_armor",	1, 3,	3, 8,	false),
	/**
	 * 69 落石甲（稀有）：受击 → 攻击者 3×3 打上落石标记，下回合落石 `8~12 + 最大生命×0.1` 物理 + **必定**眩晕 1 回合；
	 * 自身免伤。内置 10 回合冷却。
	 */
	ROCKFALL_ARMOR	(69, "rockfall_armor",	5, 35,	true),
	/**
	 * 70 负面效果免疫：受到原版负面 BUFF 时按值% 概率免疫（拦截点见 Buff.attachTo）。
	 * 防具池权重 ×0.30、神器池独立概率（用户 2026-10-16）。无冷却。
	 */
	NEGATIVE_IMMUNE	(70, "negative_immune",	10, 50,	true),
	//以下 71 为 2026-10-16 用户新增「格挡」词条（近战武器专属）；
	//注意：格挡 ≠ 防御（2 号「防御力增幅」是 +护甲减免 DR，效果与放置位置均不变，仅近战武器池移除、神器池补入）。
	/**
	 * 71 格挡：仅近战武器。数值「最小格挡 1~3 随机，最大格挡 4~12 随机」（两数分别掷点后**打包**：
	 * value = 最小*100 + 最大，与 UNARMED/CURSE_ON_HIT/法伤 同法，不新增存档字段）。
	 * 效果**完全复用原版既有武器格挡管线**（KindOfWeapon.defenseFactor / defenseRoll → Hero.drRoll 武器段），
	 * **不新增任何格挡机制/系统**；若武器自带格挡（defenseFactor(owner) > 0：圆盾/双节棍/武士刀/长棍/细剑/巨型盾牌等），
	 * 则该词条值 ×1.25（见 AffixStats.blockMin/blockMax）。
	 * 本行 baseMin~mixMax 填的是「最大格挡」区间 4~12，仅供 colorTag 按最大值取色（见 colorTag 特判）；
	 * 掷点走 AffixRoller.rollBlockValue 特判（与两区间模型无关）。
	 */
	BLOCK			(71, "block",			4, 8,	8, 12,	false),
	/**
	 * 72 魅力（2026-10-25 用户新增，第 6 条神器专属词条）：
	 * 仅神器可刷新；数值 10~100（显示为 +X，不带 %），不参与负数模式。
	 * 效果 = 提供「魅力点数」，解锁商人/军需官/魅魔/前女友/希洛尔/巨魔锻造师/神秘商人特殊互动，
	 * 成功率 = 魅力点数 / 100（见 AffixStats.charmPoints / CharmInteractions）。
	 * 神器专属词条不参与「普通词条上限减半」，见 artifactOnly()。
	 */
	CHARM			(72, "charm",			10, 100,	false),
	/**
	 * 73 套娃宝箱（2026-10-25 用户新增，神器专属稀有词条）：
	 * 开启普通宝箱后按词条值（5%~50%）的概率，在**原位置**再生成一个普通宝箱；
	 * 子宝箱带标记，永远不会再次触发本效果。读取见 AffixStats.matryoshkaChance()，
	 * 开箱触发见 Heap.open() / Heap.spawnMatryoshkaChild()。
	 */
	MATRYOSHKA		(73, "matryoshka",		5, 50,	true),
	/**
	 * 74 更好词条（2026-10-25 用户新增，神器专属稀有词条）：
	 * 数值 5%~20%。装备期间，**之后**新生成/新掷词的物品：
	 * - 高值区间概率 +X 个百分点；
	 * - 稀有词条保留权重 +X 个百分点（封顶 100%）。
	 * 只影响以后掷出的词条，不回溯已有物品；读取见 AffixStats.betterAffixBoost()。
	 */
	BETTER_AFFIX	(74, "better_affix",	5, 20,	true),
	/**
	 * 75 昆虫标本（2026-10-25 用户新增，神器专属稀有词条）：
	 * 数值 2%~15%。进入 BOSS 战（BOSS 首次上血条）时，BOSS 立刻受到
	 * 「最大生命 × X%」的物理伤害；每场 BOSS 战只触发一次（持久化标记）。
	 * 读取见 AffixStats.insectSpecimenPercent()，触发见 AffixCombatFuncs.onBossBattleStart()。
	 */
	INSECT_SPECIMEN	(75, "insect_specimen",	2, 15,	true),
	//以下 76~78 为超级饰品·精灵魔法石解锁的词条（2026-10-29）
	/** 76 生长魔法（法杖池）：魔弹命中时按值% 概率触发正/负植物。 */
	GROWTH_MAGIC	(76, "growth_magic",		30, 100,	true),
	/** 77 自然疗愈（神器池）：使用神器时按值% 概率获得 6 回合恢复（总 15% 已损生命）。 */
	NATURE_HEALING	(77, "nature_healing",	50, 100,	true),
	/** 78 宠物生长（神器池）：宠物/召唤物战斗中每回合按值% 概率获得 5 临时生命（上限为自身最大生命的 50%）。 */
	PET_GROWTH		(78, "pet_growth",		30, 100,	true),
	//以下 79~81 为 2026-11-20 新增「空手专属词条」（仅护甲池；仅空手状态可触发）
	/**
	 * 79 透体之拳：每累计 3 次空手攻击命中，下次攻击发射穿透拳风。
	 * 额外伤害 = 2 + (空手最小×0.12 + 等级×0.22) ~ 4 + (空手最大×0.3 + 等级×0.4)；
	 * 主目标全额，后方最多 3 格内每个敌人 50%；物理伤害，可暴击、吃攻击力增幅。
	 * 数值 1~10（基础 1~5 / 高值 6~10）；「等级」即词条数值。
	 */
	PIERCING_FIST	(79, "piercing_fist",	1, 5,	6, 10,	false),
	/**
	 * 80 闪身拳：纯闪避后，若攻击者在 1 格内，立即对其反击 30% 伤害并附带全部攻击特效；
	 * 不额外消耗回合。数值 1~10（当前仅用于词条等级展示与后续扩展）。
	 */
	FLASH_PUNCH		(80, "flash_punch",		1, 5,	6, 10,	false),
	/**
	 * 81 鬼影步：纯闪避后获得 3 回合移速 +50% + 等级×2%；期间踩中陷阱不触发（陷阱保留）。
	 * 数值 1~10（基础 1~5 / 高值 6~10）。
	 */
	GHOST_STEP		(81, "ghost_step",		1, 5,	6, 10,	false);

	private final int id;
	private final String key;
	private final int baseMin, baseMax, mixMin, mixMax;
	private final boolean percent;

	/** 双区间词条。 */
	Affix(int id, String key, int baseMin, int baseMax, int mixMin, int mixMax, boolean percent){
		this.id = id;
		this.key = key;
		this.baseMin = baseMin;
		this.baseMax = baseMax;
		this.mixMin = mixMin;
		this.mixMax = mixMax;
		this.percent = percent;
	}

	/** 单区间词条（21~25 号）：按中点拆分为基础区间 [min, mid] 与高值区间 [mid, max]。 */
	Affix(int id, String key, int min, int max, boolean percent){
		this.id = id;
		this.key = key;
		this.percent = percent;
		int mid = (min + max) / 2;
		this.baseMin = min;
		this.baseMax = mid;
		this.mixMin = mid;
		this.mixMax = max;
	}

	public int id(){
		return id;
	}

	public String key(){
		return key;
	}

	public boolean percent(){
		return percent;
	}

	public int baseMin(){ return baseMin; }
	public int baseMax(){ return baseMax; }
	public int mixMin(){ return mixMin; }
	public int mixMax(){ return mixMax; }

	/** 仅神器可刷新的专属词条（34~38 + 72 魅力 + 73~75 三条稀有词条；上限不再减半）。 */
	public boolean artifactOnly(){
		return (id >= DEW_DROP.id && id <= BOMB_BOOST.id)
				|| this == CHARM
				|| this == MATRYOSHKA
				|| this == BETTER_AFFIX
				|| this == INSECT_SPECIMEN
				|| this == NATURE_HEALING
				|| this == PET_GROWTH;
	}

	/**
	 * 稀有词条（2026-10-25 用户指定）：探险者手册中名称用橙色显示，掷点时按相对权重降低出现率。
	 * - 幸运(10)/攻击距离(14)/火元素附伤(27)/诅咒附加(33)/击杀回充(56)：基础保留权重 ×0.8（-20%）；
	 * - 魔抗增幅(5)：只在**神器池**按 ×0.8 降权（护甲池保持原权重，近战武器池已移除）；
	 * - 套娃宝箱(73)：×0.8 ×0.8 = ×0.64；更好词条(74)：×0.8 ×0.75 = ×0.60；
	 * - 昆虫标本(75)：×0.85。
	 * 具体权重见 AffixRoller.rareWeight()；本方法只负责“是不是稀有词条”的分类。
	 */
	public boolean isRare(){
		switch (this){
			case MAGIC_RESIST:
			case LUCK:
			case REACH:
			case FIRE_BONUS:
			case CURSE_ON_HIT:
			case CHARGE_ON_KILL:
			case MATRYOSHKA:
			case BETTER_AFFIX:
			case INSECT_SPECIMEN:
				return true;
			default:
				return false;
		}
	}

	/**
	 * 词条挑战·负数模式：该词条是否允许被翻转为负值（白名单）。
	 * 排除项（变负无语义或会崩溃）：
	 * - 投掷物额外耐久(16)：上限≤0 会使投掷物立即损坏/异常；
	 * - 投掷物返回(26)：变负只等于 0%，无语义；
	 * - 火/毒元素附伤(27/28)：负附伤使附伤逻辑异常；
	 * - 充能上限(32)：仅神器且负值致上限 ≤0，有崩溃风险；
	 * - 诅咒附加(33)：数值为打包值（层数×100+回合），取负会出错；
	 * - 护甲额外耐久(39)：上限≤0 会使护甲立即破碎，与投掷物同理；
	 * - 空手伤害(20)：2026-10-13 起为打包值（最小*100+最大），取负后高低位解析全错；
	 * - 反伤(59)：负值语义变为"给攻击者回血"，无意义，一并排除；
	 * - 砍倒(41)/破盾(42)/眩晕(43)/穿透(44)：负值无意义或会产生异常；
	 * - 鞭打(57)：负值会使"真伤"逻辑整段跳过，词条变哑。
	 * 破甲(40)允许负值（负值 = 目标防御提升）；法术穿透(46)同口径允许负值。
	 * 第二期新增：法伤(45)/双重飞弹(47)/双重施法(48)/充能重置(55)/击杀回充(56) 一律不允许负值
	 * —— 45 是打包值（取负后高低位解析全错）；47/48/55/56 是触发概率，取负只会让词条变哑。
	 * 第三期新增（49~53）：均为触发概率型词条，取负只会让词条变哑，一律不允许负值。
	 */
	public boolean canBeNegative(){
		switch (this){
			case THROW_DURABILITY:
			case ARMOR_DURABILITY:
			case THROW_RETURN:
			case FIRE_BONUS:
			case POISON_BONUS:
			case CHARGE_CAP:
			case CURSE_ON_HIT:
			case FELL:
			case SHIELD_BREAK:
			case STUN:
			case PIERCE:
			case WHIP_LASH:
			case MAGIC_DAMAGE:
			case UNARMED:
			case THORNS:
			case DOUBLE_BOLT:
			case DOUBLE_CAST:
			case CHARGE_RESET:
			case CHARGE_ON_KILL:
			case METEOR:
			case FIRE_STRIKE:
			case ICE_SLASH:
			case VINE_STRIKE:
			case TAUNT:
			case LASER_STRIKE:
			case HOLY_SWORD_STRIKE:
			case BLOOD_SLASH:
			//2026-10-16 新增「防具技能词条」(63~70)：63~67/69~70 为触发概率、68 为回敬点数，
			//取负只会让词条变哑或语义反转，一律排除出负数模式白名单。
			case ARMOR_SPIKE:
			case INVINCIBLE:
			case ANGER:
			case ELECTRO_BURST:
			case INFERNO_SEA:
			case POISON_ARMOR:
			case ROCKFALL_ARMOR:
			case NEGATIVE_IMMUNE:
			//2026-10-16 新增「格挡」(71)：打包值（最小*100+最大），取负会让高低位解析全错，排除出负数白名单
			case BLOCK:
			//2026-10-25 新增「魅力」(72)：负值会让成功率变负/语义反转，排除出负数白名单
			case CHARM:
			//2026-10-25 新增神器稀有词条(73~75)：均为触发概率/百分比，取负只会让词条变哑，排除
			case MATRYOSHKA:
			case BETTER_AFFIX:
			case INSECT_SPECIMEN:
			//2026-10-30 新增「击杀回血」(58)：负值语义反转（击杀扣血），排除出负数白名单
			case KILL_HEAL:
			//2026-11-20 新增空手专属词条(79~81)：数值为等级/触发等级，取负无语义，排除出负数白名单
			case PIERCING_FIST:
			case FLASH_PUNCH:
			case GHOST_STEP:
				return false;
			default:
				return true;
		}
	}

	/** 词条显示名（如"攻击力增幅"；注意不可覆写 Enum.name()）。 */
	public String displayName(){
		return Messages.get(Affix.class, key);
	}

	/** 数值显示文本（如 +7 / +15% / -12%）。CURSE_ON_HIT 特殊打包：value = 层数*100 + 持续回合；WHIP_LASH 内部 ×10。 */
	public String valueText(int value){
		if (this == CURSE_ON_HIT){
			return Messages.get(Affix.class, "curse_value", value / 100, value % 100);
		}
		//鞭打：内部 ×10 存储，显示一位小数（1~10 ⇔ +0.1%~+1.0%）
		if (this == WHIP_LASH){
			int v = Math.abs(value);
			return (value < 0 ? "-" : "+") + (v / 10) + "." + (v % 10) + "%";
		}
		//法伤：打包 value = 最小*100 + 最大 → 「最小 +x 最大 +y」
		if (this == MAGIC_DAMAGE){
			int v = Math.abs(value);
			return Messages.get(Affix.class, "magic_damage_value", v / 100, v % 100);
		}
		//空手伤害：2026-10-13 起同为打包 value = 最小增量*100 + 最大增量 → 「1~5」
		if (this == UNARMED){
			int v = Math.abs(value);
			return Messages.get(Affix.class, "unarmed_value", v / 100, v % 100);
		}
		//格挡：打包 value = 最小格挡*100 + 最大格挡 → 「1~3」
		if (this == BLOCK){
			int v = Math.abs(value);
			return Messages.get(Affix.class, "block_value", v / 100, v % 100);
		}
		//负数模式：负值显示负号（如 -12%）
		if (value < 0){
			return "-" + (-value) + (percent ? "%" : "");
		}
		return "+" + value + (percent ? "%" : "");
	}

	/**
	 * 词条挑战：按数值在整体区间中的位置给出颜色标记（词条数值越亮代表越高）。
	 * 白（&lt;20%）→ 绿（&lt;40%）→ 蓝（&lt;60%）→ 橙（&lt;80%）→ 红（≥80%）。
	 */
	public char colorTag(int value){
		//负数模式：负值一律红色（与数值高低无关）
		if (value < 0) return 'r';
		//打包值解析：CURSE_ON_HIT 取高两位（层数）；MAGIC_DAMAGE / UNARMED / BLOCK 取低两位（最大值）
		int v;
		if (this == CURSE_ON_HIT) v = value / 100;
		else if (this == MAGIC_DAMAGE || this == UNARMED || this == BLOCK) v = value % 100;
		else v = value;
		int span = mixMax - baseMin;
		float ratio = span <= 0 ? 1f : (v - baseMin) / (float) span;
		if (ratio < 0.2f) return 'w';
		if (ratio < 0.4f) return 'g';
		if (ratio < 0.6f) return 'b';
		if (ratio < 0.8f) return 'o';
		return 'r';
	}

	private static final Affix[] BY_ID;
	static {
		Affix[] all = values();
		int max = 0;
		for (Affix a : all) max = Math.max(max, a.id);
		BY_ID = new Affix[max + 1];
		for (Affix a : all) BY_ID[a.id] = a;
	}

	/** 按编号取词条（非法编号返回 null）。 */
	public static Affix byId(int id){
		if (id < 0 || id >= BY_ID.length) return null;
		return BY_ID[id];
	}
}