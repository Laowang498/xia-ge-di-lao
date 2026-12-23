/*
 * 怪物词条（原「更难的词条挑战」改造）：非 BOSS / 非次级BOSS 的普通 · 稀有敌对怪
 * 在「词条挑战」模式 + 设置勾选时随机携带 2~6 条词条。
 *
 * 数值口径（2026-10-06 用户裁决）：
 *  - 先按各自区间掷出基础值，再乘以楼层缩放系数得到实际生效值（见 MobAffixFuncs.scaleForDepth）；
 *  - 双值词条（攻击力/防御/魔抗 增幅）：最小端与最大端各掷一个值（v1/v2 分别加到区间两端）；
 *  - 反向词条（单次限伤/水晶限伤）：数值越低越强，缩放向"弱"端（高百分比）靠拢，颜色越强越亮；
 *  - 元素附伤为三条独立词条（火/毒/电），可同时出现。
 *
 * 文案键：mobaffix.<key>_name（见 messages/misc/misc_zh.properties）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public enum MobAffix {

	//字段：编号、键、v1下限、v1上限、v2下限、v2上限（单值时 v2=0）、是否百分比、是否反向（越低越强）
	/**
	 * ① 生命增幅：最大生命值 +X%。
	 * 掷 1~50；另有 50% 概率（纯随机）改走「百分比口径」——掷 20~120，**仍乘楼层系数**
	 * （见 MobAffixFuncs.applyOnFirstAdd）。该口径优先，不与「突破层数限制」叠加。
	 */
	HEALTH			(1,  "health",			1, 50,	0, 0,	true,  false),
	/** ② 攻击力增幅：最小伤害 +v1、最大伤害 +v2（双值）。 */
	ATTACK			(2,  "attack",			1, 5,	3, 15,	false, false),
	/** ③ 攻速增幅：攻击延迟 ÷(1+X%)。 */
	ATTACK_SPEED	(3,  "attack_speed",	10, 100,0, 0,	true,  false),
	/** ④ 移速增幅：移动速度 ×(1+X%)。 */
	MOVE_SPEED		(4,  "move_speed",		10, 100,0, 0,	true,  false),
	/** ⑤ 防御增幅：最小减免 +v1、最大减免 +v2（双值）。 */
	DEFENSE			(5,  "defense",			1, 6,	2, 20,	false, false),
	/** ⑥ 魔抗增幅：魔法减伤下限 +v1、上限 +v2（双值）。 */
	MAGIC_RESIST	(6,  "magic_resist",	1, 3,	3, 15,	false, false),
	/** ⑦ 伤害减免：受到的所有伤害 ×(1-X%)。 */
	DMG_REDUCE		(7,  "dmg_reduce",		5, 50,	0, 0,	true,  false),
	/** ⑧ 元素伤害减免：受到的元素类伤害 ×(1-X%)。 */
	ELEM_RESIST		(8,  "elem_resist",		5, 40,	0, 0,	true,  false),
	/** ⑨ 火元素附伤：命中附加火元素伤害（固定值）。 */
	FIRE_BONUS		(9,  "fire_bonus",		1, 9,	0, 0,	false, false),
	/** ⑩ 毒元素附伤：命中附加毒元素伤害（固定值）。 */
	POISON_BONUS	(10, "poison_bonus",	1, 9,	0, 0,	false, false),
	/** ⑪ 电元素附伤：命中附加电元素伤害（固定值）。 */
	SHOCK_BONUS		(11, "shock_bonus",		1, 9,	0, 0,	false, false),
	/** ⑫ 闪避加成：闪避 ×(1+X%)。 */
	EVASION			(12, "evasion",			10, 100,0, 0,	true,  false),
	/** ⑬ 命中加成：命中 ×(1+X%)。 */
	ACCURACY		(13, "accuracy",		10, 100,0, 0,	true,  false),
	/** ⑭ 单次限伤：单次受到的伤害上限为最大生命的 X%（越低越强；附伤不计入）。 */
	HIT_CAP			(14, "hit_cap",			20, 80,	0, 0,	true,  true),
	/** ⑮ 水晶限伤：单回合受到的最大伤害上限为最大生命的 X%（越低越强）；出现概率额外 -50%。 */
	CRYSTAL_CAP		(15, "crystal_cap",		25, 90,	0, 0,	true,  true),
	/** ⑯ 盾牌增幅：护盾/盾牌值 ×(1+X%)（仅带盾牌/护盾的单位）。 */
	SHIELD_BOOST	(16, "shield_boost",	20, 200,0, 0,	true,  false),
	/** ⑰ 负面状态免疫：受到负面状态时按 X% 概率免疫。 */
	DEBUFF_IMMUNE	(17, "debuff_immune",	5, 80,	0, 0,	true,  false),
	/** ⑱ 虚弱给予：命中时按 X% 概率施加虚弱 2 回合。 */
	WEAKNESS_HIT	(18, "weakness_hit",	2, 50,	0, 0,	true,  false),
	/** ⑲ 易伤给予：命中时按 X% 概率施加易伤 2 回合。 */
	VULNERABLE_HIT	(19, "vulnerable_hit",	2, 40,	0, 0,	true,  false),
	/** ⑳ 吸血：按实际造成的血量损失 ×X% 回复自身（只会远程的单位不会获得）。 */
	LIFESTEAL		(20, "lifesteal",		10, 150,0, 0,	true,  false),
	/** ㉑ 重伤给予：命中时按 X% 概率施加 2 层重伤 4 回合。 */
	GRIEVOUS_HIT	(21, "grievous_hit",	20, 100,0, 0,	true,  false),
	/** ㉒ 物品击落：命中时按 X% 概率击落背包中 1 件未装备物品；概率比其他词条低 20%，小偷/劫掠者 +35%。 */
	ITEM_KNOCK		(22, "item_knock",		20, 100,0, 0,	true,  false),
	/** ㉓ 治疗护盾增幅：治疗量与护盾获取 ×(1+X%)（仅带盾牌/护盾的单位）。 */
	HEAL_SHIELD_BOOST (23, "heal_shield_boost",	10, 150,0, 0,	true,  false),
	/**
	 * ㉔ 物理伤害减免：受到的**物理伤害** ×(1-X%)。
	 * 与「伤害减免」(⑦) **互斥，不会同时出现**（掷词条阶段双向移除，写法同单次限伤⇄水晶限伤）。
	 * 「物理」口径（2026-10-18 用户裁决策略A）：与 BOSS 词条「适应」/水晶巨蝎同款分桶 ——
	 * 排除 火/毒/电/冰 与 魔法(AntiMagic.RESISTS) 后，剩下的「近战/远程/投掷等 Char 攻击 + 投掷武器弹道」算物理；
	 * 陷阱、坠落、炸弹等归各自桶，不受本词条减免。
	 */
	PHYS_REDUCE		(24, "phys_reduce",		15, 80,	0, 0,	true,  false);

	private final int id;
	private final String key;
	private final int min1, max1, min2, max2;
	private final boolean percent;
	private final boolean inverted;

	MobAffix(int id, String key, int min1, int max1, int min2, int max2, boolean percent, boolean inverted){
		this.id = id;
		this.key = key;
		this.min1 = min1;
		this.max1 = max1;
		this.min2 = min2;
		this.max2 = max2;
		this.percent = percent;
		this.inverted = inverted;
	}

	public int id(){ return id; }
	public String key(){ return key; }
	public int min1(){ return min1; }
	public int max1(){ return max1; }
	public int min2(){ return min2; }
	public int max2(){ return max2; }
	public boolean percent(){ return percent; }
	public boolean inverted(){ return inverted; }

	/** 双值词条（攻击力/防御/魔抗 增幅：区间两端各掷一个值）。 */
	public boolean dual(){ return max2 > 0; }

	/** 生效值绝对上限（0 = 无上限）。规则：怪物吸血效果最高 50%。 */
	public int cap(){
		return this == LIFESTEAL ? 50 : 0;
	}

	/** 词条显示名。 */
	public String displayName(){
		return Messages.get("mobaffix." + key + "_name");
	}

	/** 数值显示（带颜色标记的统一文本；cap 类不带 + 号）。 */
	public String valueText(int v1, int v2){
		if (dual()){
			return "+" + v1 + "~+" + v2;
		}
		if (inverted){
			//cap 类显示纯百分比（如 80%），不带符号
			return v1 + "%";
		}
		return "+" + v1 + (percent ? "%" : "");
	}

	/**
	 * 颜色分级（与常规词条一致）：白→绿→蓝→橙→红，越强越亮。
	 * 双值取"最大端"比例；反向词条按强度（1-比例）计算。
	 */
	public char colorTag(int v1, int v2){
		int v = dual() ? v2 : v1;
		int lo = dual() ? min2 : min1;
		int hi = dual() ? max2 : max1;
		//有绝对上限的词条（吸血）按封顶后的区间上色，保证封顶值也能到最高档
		if (cap() > 0) hi = Math.min(hi, cap());
		int span = hi - lo;
		float ratio = span <= 0 ? 1f : (v - lo) / (float) span;
		if (inverted) ratio = 1f - ratio;
		if (ratio < 0.2f) return 'w';
		if (ratio < 0.4f) return 'g';
		if (ratio < 0.6f) return 'b';
		if (ratio < 0.8f) return 'o';
		return 'r';
	}

	private static final MobAffix[] BY_ID;
	static {
		MobAffix[] all = values();
		int max = 0;
		for (MobAffix a : all) max = Math.max(max, a.id);
		BY_ID = new MobAffix[max + 1];
		for (MobAffix a : all) BY_ID[a.id] = a;
	}

	/** 按编号取词条（非法编号返回 null）。 */
	public static MobAffix byId(int id){
		if (id < 0 || id >= BY_ID.length) return null;
		return BY_ID[id];
	}
}
