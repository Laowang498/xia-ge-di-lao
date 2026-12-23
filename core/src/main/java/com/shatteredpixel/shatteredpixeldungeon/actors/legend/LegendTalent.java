/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom Legend talent selection system.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 自定义"传奇天赋"池。
 *
 * 首次进入第 2 层时，从该池随机抽取 3 个供玩家选择（3 选 1，每个槽位可刷新）。
 * 每个天赋拥有独立显示名与描述。效果实现在各游戏事件钩子处
 * （Char.move / Char.attack / 击杀逻辑），通过 Dungeon.chosenLegendTalent 判断。
 */
public enum LegendTalent {

	/** 万能的钱（原移动生钱）：每移动 1 格 +1 金币；战斗开始时获得 金币×0.013 的护盾（上限 200），4 回合后每回合衰竭 20%（最少 3 点；作弊模式无效）。 */
	MOVE_CASH("万能的钱", "每移动 1 格 +1 金币\n战斗开始时获得 金币×0.013 的护盾（上限 200），持续 4 回合后每回合衰竭 20%（最少 3 点）\n（作弊模式无效）", "sprites/legend_talents/move_cash.jpg"),

	/** 护盾猛击：具有护盾时，攻击额外造成 1~5 物理伤害，并按护盾值 20% 追加物理伤害。 */
	SHIELD_BASH("护盾猛击", "带有护盾时攻击额外造成 1~5 + 护盾值×0.2 点物理伤害", "sprites/legend_talents/shield_bash.jpg"),

	/** 金币掠夺者：攻击生命低于 50% 的目标附加 1~5 物理伤害；击杀敌人 50% 概率掉落 5~100 金币。 */
	GOLD_LOOTER("金币掠夺者", "攻击生命低于 50% 的单位造成 1～5 点额外物理伤害，击杀敌人有 50% 概率掉落 5～100 金币", "sprites/legend_talents/gold_looter.jpg"),

	// ———— 第二期（预留逻辑，本期不生效） ————
	SWIFT_STEPS("迅捷步伐", "移动每格充能 1 层、发起攻击充能 10 层（无需命中）；累计 100 层后，下次攻击命中获得迅捷持续 15 回合，并恢复 6% 已损生命值（至少为 2）", "sprites/legend_talents/swift_steps.jpg"),
	DARK_HARVEST("黑暗收割", "对生命低于 50% 单位造成伤害后对其追加 3+层数/3 点物理伤害（每个单位只触发一次）；若该伤害击杀敌人，则叠加 1 层；直接击杀敌人（秒杀）也叠加 1 层\n每楼层至多叠加 10 层，本层叠满后图标变灰，进入新楼层后恢复", "sprites/legend_talents/dark_harvest.jpg"),
	AERIE("艾黎", "法杖/远程攻击命中后，发射一道小光波对其造成 1~2 点魔法伤害\n每次对自身施加护盾/治疗时，额外获得 +3（固定值）", "sprites/legend_talents/aerie.jpg"),
	COMET("彗星", "远程命中后，对其造成 2+[等级] 点魔法伤害\n冷却：18 回合", "sprites/legend_talents/comet.jpg"),
	UNYIELDING("坚毅不倒", "当受到伤害导致血量低于 10% 时，该伤害降为 1；你获得 15% 伤害增幅，直到血量高于 15%", "sprites/legend_talents/unyielding.jpg"),
	//原名「守护者」，2026-10-07 改名「大地守护」并移入花园领悟解锁池（枚举常量名不能改，旧档存的是它）
	GUARDIAN("大地守护", "受到将要导致生命值损失的伤害时，获得 5+[等级x2] 点护盾，在 2 回合后每回合衰竭 1 点\n冷却：40+等级×1.5 回合（向上取整）", "sprites/legend_talents/guardian.jpg"),

	// ———— 第三期 ————
	LONGSHOT("远射手", "远程武器命中敌人时，你的位置每距离敌人 1 格就造成 1 点额外物理伤害", "sprites/legend_talents/longshot.jpg"),
	DYING_COUNTER("濒死反击", "受到致死伤害时抵消该伤害，净化所有状态效果，当前血量设为 1，获得最大生命值点护盾（每回合衰减 5 点）。\n护盾彻底消失前无法获得任何治疗；护盾消失后若再受致死伤害则死亡（除非击杀敌人）\n冷却：5 个新楼层", "sprites/legend_talents/dying_counter.jpg"),
	BOUNTIFUL("丰盛地牢", "每层必定刷新一个小份食物\n食用食物时立即恢复 5+3%已损生命值 点血量和 1 层装备武器充能（法杖/武技）", "sprites/legend_talents/bountiful.jpg"),
	CLEAR_MIND("清晰头脑", "每击杀 5 个单位获得充能 20 回合（不叠加）\n进入 BOSS 楼层时恢复所有充能法杖", "sprites/legend_talents/clear_mind.jpg"),
	AMBUSH("偷袭", "对未发现玩家的单位发起的第一次近战/远程攻击额外造成 30% 真实伤害（最少 2）\n对处于沉睡状态的单位则改为 50% 额外真实伤害（最少 3），且该攻击必定命中", "sprites/legend_talents/ambush.jpg"),
	FORGE("锻造器", "立刻获得 1 升级卷轴\n击败 BOSS 后额外获得 1 升级卷轴，随后该天赋失效", "sprites/legend_talents/forge.jpg"),
	COMBO_STRIKE("连打", "对同一目标近战攻击命中 6 次后，其受到 3+其最大生命值 4% 的物理伤害（BOSS 为 0.5%）\n并使其受到所有来源的伤害提高 12%，持续至战斗结束 2 回合后\n切换目标时计数清零", "sprites/legend_talents/combo_strike.jpg"),
	SILVER_FORGE("白银锻炉", "你下次打开的宝箱是空的\n你下 3 次获得的任意装备等级 +1", "sprites/legend_talents/silver_forge.jpg"),
	RELIC_BOX("遗物宝盒", "立即获得 2 件随机装备和 2 瓶随机药水\n装备阶数随章节提升：第 1~5 层 1~2 阶，6~10 层 2~3 阶，11~15 层 3~4 阶，16 层起 4~5 阶", "sprites/legend_talents/relic_box.jpg"),
	GREED("贪婪", "随机一个武器或防具被附魔随机诅咒\n获得 2000 金币和 100 炼金能量", "sprites/legend_talents/greed.jpg"),

	// ———— 第四期：职业专属天赋（仅对应职业才会概率刷新） ————
	/** 破隐打击：盗贼专属。以近战攻击结束隐身时，该次攻击造成 50% 额外伤害，有 25% 概率施加流血 6 回合。 */
	STEALTH_BREAK("破隐打击", "以近战攻击结束隐身时，该次攻击造成 50% 额外伤害，并有 25% 概率施加流血 6 回合", "sprites/legend_talents/stealth_break.jpg", HeroClass.ROGUE),
	/** 偷窃手套：盗贼专属。触发伏击时，额外眩晕非 BOSS 敌人 1 回合；25% 概率偷窃单位的物品。 */
	STEAL_GLOVES("偷窃手套", "触发伏击时，额外眩晕非BOSS敌人 1 回合\n且有 25% 概率偷窃单位的物品", "sprites/legend_talents/steal_gloves.jpg", HeroClass.ROGUE),
	/** 鬼魂操控：亡灵术士专属。击杀任意单位时，有 50% 概率将其重新唤起并强化为你战斗，持续 180 回合。
	 *  （召唤物增幅、攻击随楼层成长、闪避随楼层成长等强化数值不在描述中显示） */
	GHOST_POSSESS("鬼魂操控", "击杀任意单位都会召唤强化鬼魂", "sprites/legend_talents/ghost_possess.jpg", HeroClass.NECROMANCER),
	/** 灾厄打击：亡灵术士专属。法杖/仪式匕首近战命中时，敌人每 5 层诅咒额外造成 1 点物理伤害；若不足 5 层则附加 1 层诅咒 3 回合。 */
	DOOM_STRIKE("灾厄打击", "使用法杖/仪式匕首进行近战攻击命中时，敌人身上每 5 层诅咒额外造成 1 点物理伤害\n若敌人诅咒不足 5 层，则附加 1 层诅咒 3 回合", "sprites/legend_talents/doom_strike.jpg", HeroClass.NECROMANCER),

	// ———— 第五期：仅第 2 层天赋选择出现 ————
	/** 变化（2026-11-09 调整）：第 2/7/16 层均可出现；按阶段失去 5/10/15 最大生命、嬗变上限 3/4/5 阶。 */
	CHANGE("变化", "失去 5/10/15 点最大生命值（基于当前阶段）\n随机嬗变背包与装备栏中的 2 个装备，并将其力量需求调整为你当前的力量值\n不会嬗变出 3/4/5 阶以上的装备（基于当前阶段）\n可用装备仅 1 件时只嬗变 1 件（仍按阶段扣除最大生命值）", "sprites/legend_talents/change.jpg"),
	/** 沉重石板：背负受伤诅咒 6 层楼（最大生命值 -15%、自然恢复效率 -25%），随机获得 1 个 3 阶武器与 1 个 2 阶投掷武器，力量需求改为当前力量值。 */
	HEAVY_SLATE("沉重石板", "背负受伤诅咒 6 层楼（进入 6 个新楼层后解除）：最大生命值 -15%，自然恢复效率 -25%\n随机获得 1 个 3 阶武器与 1 个 2 阶投掷武器，其力量需求改为你当前的力量值", "sprites/legend_talents/heavy_slate.jpg", true),

	// ———— 第六期：仅第 16 层（第三次）天赋选择出现 ————
	/** 矮人王的宝藏：立即获得 250 金币、50 炼金能量、1 张驱邪卷轴、1 张升级卷轴与 2 瓶随机药水。 */
	DWARF_KING_TREASURE("矮人王的宝藏", "获得 250 金币、50 炼金能量、1 张驱邪卷轴、1 张升级卷轴、2 瓶随机药水", "sprites/legend_talents/dwarf_king_treasure.jpg", false, true),
	/** 破碎时钟：你对每个敌人的首次攻击不消耗回合。 */
	CRACKED_CLOCK("破碎时钟", "首次对每个敌人的攻击不消耗回合", "sprites/legend_talents/cracked_clock.jpg", false, true),
	/** 永恒燃烧：免疫灼烧状态；受到小于 5 点的火焰伤害时转化为治疗；攻击命中（除法杖远程飞弹）附带灼烧 7 回合。 */
	ETERNAL_FLAME("永恒燃烧", "免疫灼烧状态\n受到小于 5 点的火焰伤害时，伤害转化为治疗\n除法杖远程攻击外的攻击命中附带灼烧 7 回合", "sprites/legend_talents/eternal_flame.jpg", false, true),
	/** 启迪的宝藏：每个新楼层额外刷新 1 个金宝箱与金钥匙，两旁刷新两只增强的活化石象（不掉落、开箱索敌不丢视野，其一拥有一次性锁链技）。 */
	ENLIGHTENED_TREASURE("启迪的宝藏", "每个新楼层额外刷新 1 个金宝箱与金钥匙，旁有两只增强的活化石象守护\n石象不掉落物品；开箱时索敌且不丢失视野\n宝箱必含 1 件装备，并掉落 100~300 金币、随机道具与金宝箱可掉落的物品，小概率掉落神器", "sprites/legend_talents/enlightened_treasure.jpg", false, true),

	// ———— 第七期：通用传说天赋 ————
	/** 净化：受到负面状态或状态伤害时，获得净化屏障 20 回合（立即清除已有负面状态，期间免疫新负面状态、状态伤害归零）；冷却 500 回合，进入新楼层冷却重置。 */
	PURIFY("净化", "受到负面状态或状态伤害时，获得净化屏障 20 回合：立即清除已有负面状态，期间免疫新负面状态、状态伤害归零\n冷却：500 回合，每次进入新楼层冷却重置", "sprites/legend_talents/purify.jpg"),
	/** 弹射物屏障：生成屏障护盾吸收所有远程弹道攻击与效果；血量 20+楼层数×3，每次进入新楼层刷新。 */
	PROJECTILE_BARRIER("弹射物屏障", "生成一个屏障护盾保护你，吸收所有远程弹道攻击与效果\n血量：20+楼层数×3，每次进入新楼层刷新", "sprites/legend_talents/projectile_barrier.jpg"),
	/** 折扣卡：每个商店的首次刷新商品免费（商店本身每层限刷一次）；出售物品价格提高50%（不高于该物品商店标价）。 */
	DISCOUNT_CARD("折扣卡", "你在商人处刷新商品是免费的\n（每个商店仅可刷新一次）\n同时你出售物品的价格提高 50%（不会高于其售价）", "sprites/legend_talents/discount_card.jpg"),

	// ———— 第九期：战士职业专属传说天赋（第 2/7/16 层均可出现） ————
	/** 愤怒：战士专属。每损失 10% 生命值，伤害提升 5%（作用于英雄造成的所有对敌伤害）。 */
	WRATH("愤怒", "每损失 10% 生命值，伤害提升 5%（作用于所有对敌伤害）", "sprites/legend_talents/wrath.jpg", HeroClass.WARRIOR),
	/** 燃烧之血：战士专属。到达新楼层时恢复 6+15%已损生命值 的生命值。 */
	BURNING_BLOOD("燃烧之血", "到达新楼层时，恢复 6+15%已损生命值 的生命值", "sprites/legend_talents/burning_blood.jpg", HeroClass.WARRIOR),

	// ———— 第八期：通用传说天赋（第 2/7/16 层均可出现） ————
	/** 神秘人的宝藏：选择后立刻在周围刷新 2 个金宝箱与金钥匙；之后每个新楼层都会生成一间隐藏密室（普通宝箱+随机药水+金币），非 BOSS 楼层刷新神秘人刺客。 */
	MYSTERY_TREASURE("神秘人的宝藏", "选择后立刻在你周围刷新 2 个金宝箱与金钥匙\n之后每个新楼层都会出现一间隐藏密室，内含普通宝箱、随机药水与金币\n非 BOSS 楼层将出现神秘人刺客", "sprites/legend_talents/mystery_treasure.jpg"),

	// ———— 第十期：通用传说天赋（第 2/7/16 层均可出现） ————
	/** 美食家：累积恢复 800 饥饿度时下次攻击额外造成 2~5 伤害并回复 5 血量；击杀非鬼魂/BOSS 敌人 15% 掉神秘的肉、15% 掉破碎蜂蜜罐。 */
	GOURMET("美食家", "累积恢复 800 饥饿度时，下次攻击额外造成 2~5 点伤害并恢复自身 5 点血量\n击杀任意非鬼魂、非首领的敌人时，有 15% 概率获得一份神秘的肉，15% 概率获得一罐破碎蜂蜜罐", "sprites/legend_talents/gourmet.jpg"),
	/** 余震：受到近战攻击开始蓄力（至多 2 层，每层 +1 范围），受击后防御提升 50% 并在 6 回合内逐渐衰减；跳过回合可提前释放，至多 5 回合后自动释放，对范围内敌人造成 1+等级+最低防御~4+等级+最高防御 物理伤害；冷却 60 回合。 */
	AFTERSHOCK("余震", "受到近战攻击时开始蓄力，每蓄力 1 层 +1 范围（初始 3×3，至多蓄力 2 层）\n受击后防御提升 50%，在 6 回合内逐渐衰减\n跳过回合可提前结束蓄力，蓄力至多持续 5 回合\n结束蓄力后对范围内敌人造成 1+等级+最低防御~4+等级+最高防御 的物理伤害\n冷却：60 回合", "sprites/legend_talents/aftershock.jpg"),
	/** 狂徒之心：不再自然恢复血量；非饥饿状态时每 10 回合恢复 1% 最大生命值（低于 50% 提升至 2%，低于 25% 提升至 5%）；受到麻痹、眩晕或缠绕时立刻恢复 10% 最大生命值，冷却 150 回合。 */
	BERSERKER_HEART("狂徒之心", "你不再能自然恢复血量\n非饥饿状态时，每 10 回合恢复 1% 最大生命值的血量\n生命值低于 50% 时提升至 2%，低于 25% 时提升至 5%\n受到麻痹、眩晕或缠绕（含蛛网）时，立刻恢复 10% 最大生命值的血量\n冷却：150 回合", "sprites/legend_talents/berserker_heart.jpg"),
	/** 神秘卷轴：直接解锁全部原版卷轴的鉴定，并获得 4 个相同的随机卷轴。 */
	MYSTERY_SCROLL("神秘卷轴", "立刻解锁所有卷轴的鉴定\n获得 4 个相同的随机卷轴\n据说它是宗门秘典里遗漏出来的", "sprites/legend_talents/mystery_scroll.jpg"),

	// ———— 第十一期：新天赋（第 2 层专属 / 第 7 层地图专属 / 通用 / 宠物专属） ————
	/** 微型帐篷：原地连续跳过 200 回合且未受到伤害后恢复所有生命值；休整完成可为武器升级（2026-11-14 新增）。仅第 2 层。 */
	MINI_TENT("微型帐篷", "原地连续跳过 200 回合且没有受到伤害后，恢复所有生命值\n休整完成时可为 1 件 4 阶以下且 2 级以下的武器提升 1 级（每局至多 3 次）\n移动或受到伤害会重置计数\n饥饿时无法休整，饥饿伤害会打断休整", "sprites/legend_talents/mini_tent.jpg", true),
	/** 微型锻炉：选择 2 个可升级且等级低于 5 的物品，将其等级 +1。仅第 2 层。 */
	MINI_FORGE("微型锻炉", "选择 2 个可升级且等级低于 5 的物品，将其等级 +1", "sprites/legend_talents/mini_forge.jpg", true),
	/** 牢笼：首次攻击命中英雄的非BOSS单位禁锢 7 回合（2026-11-14 强化）。仅第 7 层监狱。 */
	CAGE("牢笼", "首次攻击命中你的非BOSS单位，将其禁锢 7 回合：无法移动、防御值归零、无法释放主动技能\n若其在禁锢期间死亡，剩余效果转移到 4 格内最近可见的非BOSS敌人\n（每个单位仅触发一次）", "sprites/legend_talents/cage.jpg", Site.P7_PRISON),
	/** DM-100之眼：远程命中后发射电流（二次命中判定），冷却 15 回合。仅第 7 层监狱。描述动态显示实际数值。 */
	DM100_EYE("DM-100之眼", "远程攻击命中后，对其发射电流（命中等于你当前命中率）\n冷却：15 回合", "sprites/legend_talents/dm100_eye.jpg", Site.P7_PRISON),
	/** 破败之咒：近战/投掷命中额外造成当前生命值百分比物理伤害。仅第 7 层破败城市。 */
	RUINED_CURSE("破败之咒", "近战/投掷攻击命中时，额外造成敌人 8% 当前生命值的物理伤害（对BOSS为 3%）", "sprites/legend_talents/ruined_curse.jpg", Site.P7_RUINED_CITY),
	/** 生命之泉：生命值低于 25% 时触发饮用生命药水效果，冷却 1 个新楼层。仅第 7 层破败城市。 */
	LIFE_SPRING("生命之泉", "生命值低于 25% 时，自动触发饮用生命药水的效果\n冷却：1 个新楼层（经过 1 个新楼层后冷却完毕）", "sprites/legend_talents/life_spring.jpg", Site.P7_RUINED_CITY),
	/** 变废为宝：销毁 3 个武器/装备，阶数之和≥9 时获得 2 个升级卷轴。仅在第三次（第 16 层）天赋选择出现。 */
	RECYCLE_TREASURE("变废为宝", "选择 3 个武器/装备销毁：若三件装备的阶数之和 ≥9，则获得 2 个升级卷轴\n（可销毁近战武器、投掷武器与护甲）", "sprites/legend_talents/recycle_treasure.jpg", false, true),
	/** 巨人化：宠物获得 30 最大生命、25% 伤害增幅、50% 攻速。仅有宠物时才会出现。 */
	GIANTIZE("巨人化", "你的宠物获得 30 点最大生命值、25% 伤害增幅、50% 攻速加成\n宠物死亡后复活仍保留该加成", "sprites/legend_talents/giantize.jpg"),

	// ———— 新增：大地苏醒（位移爆炸） ————
	/** 大地苏醒：位移/传送/瞬移时标记起点到终点的路径，下回合在标记格爆炸，造成 10+[等级x0.5]~15+[等级] 点物理伤害；3 回合内连续触发 4 次进入 90 回合冷却。 */
	EARTH_WAKE("大地苏醒", "当你进行位移/传送/瞬间移动时，下回合在原位置到当前位置的路径上产生爆炸\n爆炸造成 10+[等级x0.5]~15+[等级] 点物理伤害（仅对敌方单位）\n若 3 回合内连续触发 4 次，则进入 90 回合冷却", "sprites/legend_talents/earth_wake.jpg"),

	// ———— 第十二期：新天赋 ————
	/** 回归基本功：无法使用护甲主动技与 4~5 阶武器/防具；获得 35% 伤害/治疗/护盾增幅。 */
	BACK_TO_BASICS("回归基本功", "无法使用护甲主动技\n无法使用 4~5 阶武器与防具（已装备的会被强制卸下）\n你获得 35% 伤害增幅、治疗增幅、护盾增幅", "sprites/legend_talents/back_to_basics.jpg"),
	/** 珠光护手：魔法伤害可暴击造成 150% 伤害，+25% 暴击率；所有背包内每级法杖 +4%（上限 100%）。 */
	PEARL_GAUNTLET("珠光护手", "你的魔法伤害可以暴击，造成 150% 的伤害\n获得 25% 暴击率\n你所有背包中每有 1 级法杖，额外提升 4% 暴击率（上限 100%）", "sprites/legend_talents/pearl_gauntlet.jpg"),
	/** 骸骨镀层：下 3 次物理攻击伤害 -（2+楼层数×0.3，四舍五入）；抵挡 3 次后进入 70 回合冷却。 */
	BONE_PLATING("骸骨镀层", "下 3 次受到的物理伤害 -（2+楼层数×0.3，四舍五入）\n抵挡 3 次后进入 70 回合冷却", "sprites/legend_talents/bone_plating.jpg"),
	/** 生命之水：水袋上限 +20；满袋可"净化"（消耗全部水，鉴定并清除一个物品的诅咒）；击杀 25% 掉露水（水上 50%）。 */
	WATER_OF_LIFE("生命之水", "你的水袋上限提升 20\n水袋满时可以使用\"净化\"：消耗全部水，鉴定并清除一个物品上的诅咒\n击杀敌人时有 50% 概率掉落露水（敌人在水上死亡时提升至 100%）", "sprites/legend_talents/water_of_life.jpg"),
	/** 灵视（2026-11-09 调整）：最近 8 个敌人血量设为 1 并显示位置，同时显型该层所有陷阱；被灵视单位最大生命 -10%、伤害 -10%（每单位限一次）。 */
	TRUE_SIGHT("灵视", "敌人始终对你显示详细属性\n接下来进入的一个非BOSS楼层，将距离入口最近的 8 个敌人生命值削弱为 1，并始终显示其位置\n触发时同时显型该层的所有陷阱\n被灵视的非BOSS单位最大生命值 -10%、造成的伤害 -10%（每个单位限一次，不叠加）", "sprites/legend_talents/true_sight.jpg"),
	/** 启迪圣典：选择获得蜕变秘卷，或使第 1~3 层中的一层天赋点 +1（可突破该层上限）。 */
	ENLIGHTENMENT_CODEX("启迪圣典", "选择获得 1 张蜕变秘卷\n或选择使第 1~3 层中的一层天赋点 +1（可突破该层上限）", "sprites/legend_talents/enlightenment_codex.jpg"),
	/** 先攻：命中敌人后 3 回合内其受到你的攻击伤害 +15%；到期获得你造成伤害 50% 的金币；冷却 150 回合。 */
	FIRST_STRIKE("先攻", "当你攻击命中敌人时触发：该敌人受到你的攻击伤害 +15%，持续 3 回合\n3 回合后你获得其在此期间受到你伤害的 50% 的金币\n冷却：50 回合", "sprites/legend_talents/first_strike.jpg"),

	// ———— 第十三期：新天赋（第 2/7/16 层均可出现） ————
	/** 全能卷轴：直接解锁全部原版卷轴的鉴定，并保留三类卷轴的联动效果。 */
	ALL_PURPOSE_SCROLL("全能卷轴", "立刻解锁全部卷轴鉴定\n获得 2 个随机卷轴\n升级/鉴定/祛邪卷轴互相附带效果", "sprites/legend_talents/all_purpose_scroll.jpg"),
	/** 橡胶手臂：使用投掷武器命中敌人后，接下来 2 次近战攻击 +1 距离和 50% 命中率。 */
	RUBBER_ARM("橡胶手臂", "当你使用投掷武器命中敌人后，接下来 2 次近战攻击 +1 距离和 50% 命中率", "sprites/legend_talents/rubber_arm.jpg"),
	/** 开火：每 30 回合，下次投掷/远程攻击额外造成 3~(8+等级×0.4) 物理伤害（冷却受充能速度属性减少，含弓箭）；50% 概率爆炸波及周围敌人（爆炸伤害受炸弹增幅词条加成）。 */
	OPEN_FIRE("开火", "每 30 回合，你的下次投掷/远程攻击额外造成 3~(8+等级×0.4) 点物理伤害\n50% 概率产生爆炸，对目标 1 格范围内的敌人造成本次伤害 50% 的伤害（受炸弹增幅词条加成）\n冷却受到充能速度属性减少（含弓箭）", "sprites/legend_talents/open_fire.jpg"),
	/** 樱桃炸弹：扔出的炸弹爆炸时再留下一个相同类型炸弹（仅 50% 伤害，不连锁）；每层保底刷新 1 个炸弹（BOSS 层除外）；踩草 2% 掉炸弹。 */
	CHERRY_BOMB("樱桃炸弹", "你扔出的炸弹爆炸时，会再留下一个相同类型的炸弹，但只造成 50% 的伤害\n每层至少刷新 1 个炸弹（BOSS 层除外）\n踩踏草丛时有 2% 概率掉落炸弹", "sprites/legend_talents/cherry_bomb.jpg"),
	/** 再生种子：选中时随机获得 3 个种子，并将背包内所有种子堆数量翻倍。 */
	REGROWING_SEED("再生种子", "随机获得 3 个种子\n然后翻倍背包中所有种子的数量", "sprites/legend_talents/regrowing_seed.jpg"),
	/** 牺牲：仅有宠物时可能出现；血量低于 50% 时受到的 20% 伤害转移给宠物；受到伤害跌破 12% 时宠物死亡并恢复 10 血量。 */
	SACRIFICE("牺牲", "仅当你有宠物时才可能刷新\n当你生命值低于 50% 时，你受到的 20% 伤害转移给宠物承担\n当你受到伤害导致生命值低于 12% 时，你存活的 1 个宠物死亡，你恢复 10 点生命值", "sprites/legend_talents/sacrifice.jpg"),

	// ———— 第十四期：花园领悟解锁池（只在花园用天赋种子领悟，稀有度登记在下面的 GARDEN_POOL 里） ————
	//注意：这一批的图还没画，image() 的路径先摆着——hasArt() 会兜底，别直接 new Image(image())
	/** 食用种子：消耗 1 回合吃一颗种子获得其效果 + 100 饱食度；种子掉率 +5%。精灵不会刷到它（精灵本来就会吃种子）。 */
	SEED_EATER("食用种子", "消耗 1 回合吃掉一颗种子，获得该种子的效果并恢复 100 点饱食度\n种子掉率 +5%", "sprites/legend_talents/seed_eater.jpg"),
	/** 种子暴击：暴击率 +35%；敌人触发你的植物时，该植物的伤害也能暴击，并按你的暴击倍率结算。 */
	SEED_CRIT("种子暴击", "暴击率 +35%\n敌人踩中你种下的植物时，该植物的伤害也可以暴击，并按你的暴击倍率结算", "sprites/legend_talents/seed_crit.jpg"),
	/** 食人花：立刻获得 1 只随机宠物食人花（基础攻 5~12）；吞噬成长；种子掉率 +10%。 */
	MAN_EATER("食人花", "立刻获得 1 只随机宠物食人花（普通/大嘴各 50%），基础攻击 5~12，随你升级\n它每吞噬一个敌人，永久 +2 最大生命（至多叠加 20 层）\n种子掉率 +10%", "sprites/legend_talents/man_eater.jpg"),
	/** 丛林之心：局外稀有花园天赋，强化静谧花园的食人花刷新并加入远程丛林之心变种。 */
	JUNGLE_HEART("丛林之心", "静谧花园刷新食人花概率 +7%\n食人花刷新时有 20% 概率替换为丛林之心", "sprites/legend_talents/jungle_heart.jpg"),
	/** 基础培养基：只在花园生效（局外永久），所有种子成长速度 +15%。 */
	BASIC_MEDIUM("基础培养基", "花园里所有种子的成长速度 +15%\n（只在花园生效的局外天赋，不占本局天赋位）", "sprites/legend_talents/basic_medium.jpg"),
	/** 土地改革：只在花园生效（局外一次性），立刻解锁一块还没开发的硬土。 */
	LAND_REFORM("土地改革", "立刻在花园里解锁一块还没开发的硬土\n（只在花园生效的局外天赋，不占本局天赋位）", "sprites/legend_talents/land_reform.jpg"),
	/** 雨天：只在花园生效（局外永久）。每 2 小时有概率下雨 5 分钟，一天至多一次；所有植物立刻满层浇水；雨中每 30 秒露水 +1。 */
	RAINY_DAY("雨天", "每 2 小时有 25% 概率下一场 5 分钟的雨，每天至多一次\n下雨时所有植物立刻浇满 3 层水，且雨中每 30 秒露水 +1\n离线时下雨，回到花园会提示「昨天下雨了」，并散落 2~5 颗露珠\n（只在花园生效的局外天赋，不占本局天赋位）", "sprites/legend_talents/rainy_day.jpg"),
	/** 私房钱：可叠加、可重复获得。每层开局 +20 金币。 */
	POCKET_MONEY("私房钱", "开局立刻获得 20 金币\n可叠加、可重复获得（每多一层就多 20）", "sprites/legend_talents/pocket_money.jpg"),
	/** 大道至简：保留旧枚举名 ENERGY_REPAY 以兼容旧存档。 */
	ENERGY_REPAY("大道至简", "每消耗 40 点炼金能量，使 1 件随机原版武器或防具添加 3 个词条", "sprites/legend_talents/great_simplicity.jpg"),
	/** 惊喜种子：每消耗 10 颗种子抽一次奖，每触发 2 次该天赋升 1 级。 */
	SURPRISE_SEED("惊喜种子", "每消耗 10 颗种子就随机抽一次奖\n奖励：20% 随机武器/防具（带词条）、50% 10~300 金币、20% 1~10 炼金能量、5% 神器或戒指、5% 1500 金币并触发「大奖」金币雨\n每触发 2 次，该天赋升 1 级（等级越高奖励越好）", "sprites/legend_talents/surprise_seed.jpg"),
	/** 植物分担：受到攻击伤害时，1 格范围内的植物或草丛替你抵挡至多 50+[等级] 点伤害（被消耗）。 */
	PLANT_SHARE("植物分担", "你受到攻击伤害时，若 1 格范围内有植物或草丛，则由其替你抵挡至多 50+[等级] 点伤害\n植物/草丛会被消耗，超出的伤害照常承受", "sprites/legend_talents/plant_share.jpg"),
	/** 根系连接（2026-11-04 重做）：处在草坪中时受到的伤害 -30%（原「周围植物减伤+植物触发回血」已删除）。 */
	ROOT_CONNECT("根系连接", "你处在草坪中时，你的防御 +30%", "sprites/legend_talents/root_connect.jpg"),
	/** 扎根（原「根系感知」，2026-10-30 玩家口径替换；2026-10-31 改为每回合 +1、基数 3、跳过回合 +2）：
	 *  原地不动时每回合最大防御 +1，主动跳过回合则该回合 +2，至多提升至 3+等级×0.35 点；移动时清零。
	 *  枚举名保留 ROOT_SENSE 以兼容旧档存档。 */
	ROOT_SENSE("扎根", "你在原地不动时，每回合最大防御 +1\n主动跳过回合时，该回合改为 +2\n至多提升至 _3+等级×0.35_ 点\n移动时加成失效并重新累积", "sprites/legend_talents/root_sense.jpg"),
	/** 露珠飞弹：水袋新增「发射」，消耗 1 露珠并选择敌人发射，命中造成 1~5+[等级] 物理伤害，并使敌人 3 回合内每回合受到 8 点魔法伤害。 */
	DEW_MISSILE("露珠飞弹", "水袋新增「发射」：消耗 1 点露水，选择一名敌人发射，命中造成 1~5+[等级] 点物理伤害\n命中后，敌人在 3 回合内持续受到 8 点魔法伤害（受治疗增幅、法术增幅与珠光护手影响）", "sprites/legend_talents/dew_missile.jpg"),
	/** 露珠神器：水袋新增「吸取」，地图上所有露珠飞向你；水袋上限 +20；满 40 露水可用「祝福」，把一把 8 级以下的武器提升 1 级。 */
	DEW_ARTIFACT("露珠神器", "水袋新增「吸取」：地图上所有露珠飞向你\n水袋上限提升 20\n露水达到 40 时可以使用「祝福」：把一把 8 级以下的武器提升 1 级（消耗 40 露水）", "sprites/legend_talents/dew_artifact.jpg"),

	// ———— 第十二期：仅第 16 层（第三次）天赋选择出现 ————
	/** 赌徒：50% 概率立刻获得 9999 金币（受金币增幅影响的完整「大奖」演出），50% 概率什么也得不到。 */
	GAMBLER("赌徒", "有 50% 概率立刻获得 9999 金币（受金币增幅影响，触发完整的「大奖」金币雨）\n另外 50% 概率什么也得不到", "sprites/legend_talents/gambler.jpg", false, true),

	// ———— 第十五期：花园领悟池新增（普通 COMMON / 稀有 RARE，均在下方 GARDEN_POOL 登记） ————
	/** 健康资本：满血时近战伤害 +10%、减伤 +5%；自然回血溢出转化为临时最大生命值（至多 10+等级 点，战斗开始 2 回合后每回合 -1）。 */
	HEALTH_CAPITAL("健康资本", "满血时，你的近战伤害 +10%、受到的伤害 -5%\n自然回血溢出的治疗值会转化为临时最大生命值（至多 +10+等级 点）\n战斗开始 2 回合后，每回合衰减 1 点", "sprites/legend_talents/health_capital.jpg"),
	/** 船锚：进入战斗后第 2 次受到近战攻击伤害时，提供 15 点护盾持续 3 回合。 */
	ANCHOR("船锚", "战斗中第 2 次受到近战攻击伤害时，为你提供 15+等级 点护盾，持续 3 回合\n（每次战斗触发一次，脱战后重新计数）", "sprites/legend_talents/anchor.jpg"),
	/** 虚空宝箱：敌人死于虚空时在玩家附近生成黑暗宝箱，每层最多 2 个。 */
	VOID_CHEST("虚空宝箱", "敌人死于虚空时，在你附近生成 1 个黑暗宝箱\n每层至多生成 2 个", "sprites/legend_talents/void_chest.jpg"),
	/** 地形杀：将单位推入悬崖击杀后回血并获得增幅/减免，随后按回合衰减至消失。 */
	TERRAIN_KILL("地形杀", "当你将单位推入悬崖击杀后，恢复 25 点血量\n获得 50% 伤害增幅与 50% 伤害减免\n50 回合后开始衰减，100 回合后降至 12%，150 回合后消失", "sprites/legend_talents/terrain_kill.jpg"),
	/** 心之钢：击杀叠层，每 8 层下次近战/投掷命中造成额外物理伤害，并将该伤害的一半永久加到最大生命值。 */
	HEARTSTEEL("心之钢", "每击杀 1 个单位叠加 1 层\n每 8 层，你的下次近战/投掷攻击命中造成 2 + 自身最大生命值 5% 的额外物理伤害\n触发后，永久把此次额外伤害的 50% 增加到你的最大生命值", "sprites/legend_talents/heartsteel.jpg"),
	/** 荆棘护甲：为 2 件护甲附魔荆棘刻印（护甲不足 2 件时改为下 2 件获得的护甲自动附魔）；荆棘刻印受击反弹 25%（上限80%）魔法伤害。 */
	THORNS_ARMOR("荆棘护甲", "选择 2 个已鉴定且无诅咒的护甲，为其附魔荆棘刻印（已有刻印则覆盖）\n若当前背包与装备栏的护甲合计不超过 1 件，则改为：接下来获得的 2 件护甲自动附魔该刻印\n荆棘附魔还会在自身受到近战/远程攻击伤害时反弹 25% 受到的物理伤害（受附魔刻印效果增幅词条增强，但至多 80%）\n反弹的伤害为魔法伤害（会触发珠光护手）\n反弹计算的是被防御/伤害减免前的伤害", "sprites/legend_talents/thorns_armor.jpg"),
	/** 土豆？土豆！：局外天赋，获得即生效；非观察者模式下花园事件房刷 1~3 个土豆。 */
	POTATO_POTATO("土豆？土豆！", "接下来的非观察者模式中，花园事件房会刷新 1~3 个土豆\n（获得即生效的局外天赋，不占本局天赋位）", "sprites/legend_talents/potato_potato.jpg"),

	// ———— 第十六期：通用传说天赋（第 2/7/16 层均可出现） ————
	/** 明智消费：商店购买获得经验；商店概率出现 1~3 级武器/防具。词条模式不出现（见 isAvailableToCurrentHero）。 */
	WISE_CONSUMPTION("明智消费", "商店购买时获得 消耗金币×0.3+当前楼层数×2 的经验值\n现在商店有概率出现 1~3 级的武器/防具", "sprites/legend_talents/wise_consumption.jpg"),
	/** 升级咯：立刻提升 1 级；每次获得经验额外 +2；等级上限提升至 50。 */
	LEVEL_UP_TIME("升级咯", "立刻提升 1 级等级，每次获得经验时额外获得 2 点\n你的等级上限提升至 50", "sprites/legend_talents/level_up.jpg"),
	/** 混沌召唤：选中即质变——立刻获得 2 个随机天赋（质变*前缀），自身消失（不会质变出混沌召唤与花园天赋）。 */
	CHAOS_SUMMON("混沌召唤", "选中后立即质变为 2 个随机天赋\n（不会质变出混沌召唤与花园天赋）", "sprites/legend_talents/chaos_summon.jpg"),
	/** 终极刷新：装甲主动技释放后立刻重置冷却；该天赋每层限触发 1 次。 */
	//2026-10-14 新设定：终极刷新只在第三次选择传说天赋时出现（仅第16层/混沌第11层可刷出，
	//由 randomPool/refresh 的 onlyThirdSelection 过滤机制统一生效）
	ULTIMATE_REFRESH("终极刷新", "你的装甲主动技释放后立刻重置冷却\n冷却：1 楼层", "sprites/legend_talents/ultimate_refresh.jpg", false, true),
	/** 鼠符咒：获得 1 个鼠符咒道具，可复活雕像为随从（见 items/talisman/RatTalisman）。 */
	RAT_TALISMAN("鼠符咒", "你获得 1 个鼠符咒，他可以复活死物变为活物", "sprites/legend_talents/rat_talisman.jpg"),

	// ———— 第十七期：攻击特效类 ————
	/** 秘术冲拳：仅当职业自带主动天赋技（亡灵术士/狂热信徒/决斗家/元素精灵/剑仙）时才会出现。
	 *  每次攻击命中减少 12% 主动技能剩余冷却；同一回合内重复触发时，后续每次递减 5 个百分点（12%→7%→2%→0）。 */
	ARCANE_RUSH("秘术冲拳", "仅当职业拥有主动天赋技，或已获得「空手道精神」时才会出现\n每次攻击命中减少 12% 主动技能剩余冷却\n同一回合内重复触发时，后续每次递减 5%（12% -> 7% -> 2% -> 0）", "sprites/legend_talents/arcane_rush.jpg"),

	// ———— 第十九期：大魔法师之帽 ————
	/** 大魔法师之帽：选择一个护甲将其力量需求变为10；之后力量永久固定为10（LegendTalentFuncs 溢出转法术增幅）。
	 *  隐藏机制（不写入描述文本）：身上有法杖时进池权重 ×1.15（提高15%），否则 ×0.4（降低60%）；
	 *  身上没有任何护甲时自动提供 1 件三阶护甲（力量需求改为10）。 */
	GREAT_MAGE_HAT("大魔法师之帽", "选择一个护甲将其力量需求变为10，之后你的力量永久被固定为10\n每1点溢出力量为你提供12%法术增幅", "sprites/legend_talents/great_mage_hat.jpg"),

	// ———— 第二十期：词条模式专属传说天赋（仅 Challenges.AFFIX_CHALLENGE 开启时出现） ————
	/** 新华字典：立即获得 1 本新华字典；击杀终结机器人时额外获得 1 本（每局一次）。 */
	XINHUA_DICTIONARY("新华字典", "立即获得 1 本新华字典\n击杀终结机器人时额外获得 1 本（每局一次）", "sprites/legend_talents/xinhua_dictionary.jpg"),
	/** 词缀添加：选择一个可添加词缀的物品，其词缀数上限永久 -1，然后随机添加 2 个词缀。 */
	AFFIX_ADD("词缀添加", "选择一个可添加词缀的物品，其词缀数上限永久 -1\n然后随机添加 2 个词缀（若减少后上限只剩 1，则只添加 1 个）", "sprites/legend_talents/affix_add.jpg"),
	/** 修改现实：仅第 2 次天赋选择出现。战斗开始时，手中无等级的近战武器等级临时变为背包中最高等级近战武器的等级，持续到脱战；等级来源与受益目标均排除成长型武器（不可用升级卷轴升级者）。 */
	REALITY_ALTER("修改现实", "战斗开始时，你手中无等级（+0）的近战武器等级临时变为背包中最高等级近战武器的等级\n持续到脱战\n（成长型武器不计入，也不会被提升）", "sprites/legend_talents/reality_alter.jpg"),

	// ———— 第二十一期：机甲变身（第 2/7/16 层均可出现） ————
	/** 机甲变身：立即获得 1 个随机机械核心（机械核心 / 终结者机械核心）；机甲变身（守卫机器人 / 终结者机器人）持续时长翻倍。 */
	MECH_MORPH("机甲变身", "立即获得 1 个随机机械核心（机械核心 / 终结者机械核心）\n你的机甲变身（守卫机器人 / 终结者机器人）持续时长翻倍", "sprites/legend_talents/mech_morph.jpg"),

	// ———— 第二十二期：福星系统（2026-10-16 新增） ————
	/**
	 * 福星：击杀非召唤物敌人时叠加 3 层福星层数（HP≤40% 时额外 +5），
	 * 每 100/500/1500/2500 层可选择「继续」或「收菜」领取奖励，4000 层自动收菜，每层至多叠加 200 层。
	 * 仅本局没有福星剑时才会出现（与福星剑互斥）。
	 */
	LUCKY_STAR("福星", "你击杀敌人时叠加 3 层福星层数，每 100/500/1500/2500 层时可选择继续或收菜，4000 层时自动收菜，根据层数获得奖励\n收菜后可重新叠层反复领取（无尽模式下每层仅可收菜一次）\n血量 ≤40% 时击杀敌人额外叠加 5 层\n每层至多叠加 200 层", "sprites/legend_talents/lucky_star.jpg"),

	/**
	 * 加码：立刻叠加 100 层福星层数；每层叠加上限提升至 280；每次击杀额外叠加 2 层；
	 * 血量 ≤25% 时击杀敌人额外叠加 5 层。
	 * 仅持有福星剑或已选「福星」时出现，且仅在第三次（第 16 层）天赋选择出现。
	 */
	RAISE_STAKES("加码", "立刻叠加 100 层福星层数\n每层叠加上限提升至 280\n每次击杀敌人额外叠加 2 层\n血量 ≤25% 时击杀敌人额外叠加 5 层", "sprites/legend_talents/raise_stakes.jpg", false, true),

	/**
	 * 福气临门：手持福星剑时，最小伤害 +（2 + 当前层数×0.02），最大伤害 +（5 + 当前层数×0.04）。
	 * 仅持有福星剑或已选「福星」时出现。
	 */
	FORTUNE_ARRIVES("福气临门", "福星剑的最小伤害提升 2+当前层数×0.02，最大伤害提升 5+当前层数×0.04\n（当前层数=福星层数；仅手持福星剑时生效）", "sprites/legend_talents/fortune_arrives.jpg"),

	// ———— 第二十三期：通用传说天赋（第 2/7/16 层均可出现；剑仙不刷出） ————
	/**
	 * 亮剑：攻击距离固定为 1，无法对 2 格外的单位造成伤害；
	 * 基于「选取瞬间已损失的攻击距离」获得额外属性（不实时演算）。
	 * 基础：攻击力 +20%、攻速 +12%、移速 +25%、吸血 +10%。
	 * 隐藏成长（不写入描述）：每损失 1 点攻击距离额外 +10% 攻击力 / +10% 攻速 / +15% 移速 / +6% 吸血。
	 */
	BRIGHT_SWORD("亮剑", "你的攻击距离被固定为 1，无法对 2 格外的单位造成伤害\n基于你已损失的攻击距离获得额外属性\n攻击力 +20%，攻速 +12%，移速 +25%，吸血 +10%", "sprites/legend_talents/bright_sword.jpg"),

	// ———— 第二十四期：通用传说天赋（第 2/7/16 层均可出现） ————
	/**
	 * 双重麻烦：背包里存在与已装备武器/防具完全同款的另一件装备时，
	 * 该件与同款另一件同时获得加成：最小攻击力/抵挡值 +（1+楼层×0.3），最大 +（2+楼层×0.5），向下取整。
	 * 判定为"同类相同"（同一武器类/护甲类，忽略等级/附魔/刻印/词条）；副手武器槽视为背包；多件同款不叠加。
	 * 效果结算在 KindOfWeapon.min()/max() 与 Armor.DRMin()/DRMax()（面板与实战同源）。
	 */
	DOUBLE_TROUBLE("双重麻烦", "若你的背包里有与你装备的武器/防具相同的装备，则这两件装备同时获得加成\n最小攻击力/抵挡值 +1+楼层数×0.3\n最大攻击力/抵挡值 +2+楼层数×0.5\n（向下取整；副手武器视为背包；多件同款不叠加）", "sprites/legend_talents/double_trouble.jpg"),

	// ———— 第二十五期：通用传说天赋（第 2/7/16 层均可出现；饮血剑仅第 2 次选择） ————
	/** 吸血之牙：治疗药水效果 -25%；击杀怪物恢复 3+等级×0.4 血量，冷却 30 回合、每层至多 3+楼层数×0.3 次（隐藏：受治疗增幅；与血球互斥）。 */
	VAMPIRIC_FANG("吸血之牙", "治疗药水的效果 -25%\n击杀怪物时恢复 3+等级×0.4 点生命值\n冷却：30 回合（每层至多触发 3+楼层数×0.3 次，四舍五入）", "sprites/legend_talents/vampiric_fang.jpg"),
	/** 暴上加暴：每次攻击命中怪物叠 1% 暴击率，超过 100% 的溢出按 1:1 转为暴击倍率（至多 +25%）；
	 *  离开楼层清零（隐藏：属于攻击特效，多段攻击特效可多次叠加；封顶仅作用于本天赋自身）。 */
	CRIT_ON_CRIT("暴上加暴", "每次攻击命中怪物时叠加 1% 暴击率，超过 100% 的溢出暴击率按 1:1 转为暴击倍率（至多 +25%）\n离开楼层时该天赋叠加的暴击率清除", "sprites/legend_talents/crit_on_crit.jpg"),
	/** 血球：击杀怪物掉落血色露珠，拾取后 3 回合内共恢复 5+8%已损生命值；每层至多掉 5 个
	 *  （隐藏：受治疗增幅；与吸血之牙互斥）。 */
	BLOOD_ORB("血球", "击杀怪物时，其会掉落一个血色的露珠\n拾取后在 3 回合内恢复自身 5+8%已损生命值 的血量\n每层至多掉落 5 个", "sprites/legend_talents/blood_orb.jpg"),
	/** 饮血剑：仅第 2 次选择出现；每层前 4 场战斗每场首次攻击恢复 2+10%最小攻击力，满血转护盾持续到战斗结束；
	 *  选取时 50% 概率为变种：治疗药水效能减半 + 选 2 件武器加吸血 15% 词条 + 吸血溢出转护盾（至多 10% 最大生命）。
	 *  （隐藏：受治疗增幅；吸血属攻击特效可被多段触发。） */
	DRINK_BLOOD_SWORD("饮血剑", "在进入新楼层的前 4 场战斗，你每场战斗的首次攻击恢复自身 2+[10%最小攻击力] 的血量\n血量已满则转化为护盾，持续到战斗结束", "sprites/legend_talents/blood_drink_sword.jpg"),

	// ———— 第二十六期：回本溯源 / 盘龙决（第 2/7/16 层均可出现；2026-11-09 新增） ————
	/**
	 * 回本溯源：基础权重 0.5，背包每件 3 阶以下的武器/防具再使权重 +5%（隐藏机制，不写入描述）；
	 * 进入新楼层时，有 50% 概率随机一件已装备的3阶及以下可升级武器或护甲 +1 级（成长类跳过，永久可叠加）；
	 * 若在第 2/3 次天赋选择时选中，可立即选择 1 件 3 阶及以下装备：1~2 阶 +3 级，3 阶 +2 级。
	 */
	RETURN_TO_ORIGIN("回本溯源", "进入新楼层时，有 50% 概率随机使一件已装备的3阶及以下非成长类武器或护甲提升1级（法师之杖、黑暗权杖、成长型武器除外）\n若在第2次或第3次天赋选择时选中：可立即选择1件3阶及以下的装备，1~2阶提升3级，3阶提升2级（同上排除）", "sprites/legend_talents/return_to_origin.jpg"),
	/**
	 * 盘龙决：基础权重 0.25，背包每件 3 阶以下的武器/防具再使权重 +10%（隐藏机制，不写入描述）；
	 * 装备纯近战武器时获得武技「盘龙决」（2026-11-11 起：混合武器除外，独立按钮，可与自带武技共存）：
	 * 穿过目标造成两段伤害（第二段 50%），1 回合内结算，仅触发 1 次大地苏醒。
	 */
	PANLONG_DECREE("盘龙决", "装备纯近战武器时，该武器获得武技「盘龙决」（可近战又可投掷/发射魔弹的混合武器除外，可与武器自带的武技共存）\n盘龙决：初始充能2层，选择近战范围内可见的敌人，穿过其造成 3+[总等级×0.5]~(8+[最大攻击力15%]+总等级) 点物理伤害，再穿回造成50%伤害（均在1回合内，可暴击）\n总等级=你携带的3阶及以下、可升级近战武器的等级之和\n视作位移技能，触发1次大地苏醒", "sprites/legend_talents/panlong_decree.jpg"),

	// ———— 第二十七期：通用传说天赋（第 2/7/16 层均可出现；2026-11-10 新增） ————
	/**
	 * 巨人杀手：移速 +25%；仅武器攻击（近战/投掷/弓）对怪物按双方【最大生命值差】增/减伤：
	 * 敌人高 1200 时 +18%（封顶），持平 +1%，敌人低 50 时 -10%（封底），中间线性插值。
	 * 空手、法杖、技能、药水等非武器攻击不生效；对建筑与友军不生效。
	 */
	GIANT_SLAYER("巨人杀手", "移动速度 +25%\n你的武器攻击对最大生命值高于你的敌人造成 1%~18% 额外伤害\n对最大生命值低于你的敌人减少 1%~10% 伤害\n敌人最大生命值比你高 1200 时增伤达到最大，比你低 50 时减伤达到最大", "sprites/legend_talents/giant_slayer.jpg"),
	/**
	 * 当心蛋糕：每个新楼层随机生成 1~3 个蛋糕（含 BOSS 层），选择天赋当层立刻生成。
	 * 任何单位踩到即吃掉：恢复 10% 已损生命值；英雄额外 +5% 已损、25~50 金币、150 饱食度；
	 * 敌对怪物额外 +10 最大生命值（永久可叠加）；友方单位只回血。
	 * 本层蛋糕全部被吃掉后，每 400 回合在当前楼层随机位置刷新 1 个。
	 */
	CAKE_ALERT("当心蛋糕", "地图上会随机出现 1~3 个蛋糕（每个新楼层，含 BOSS 层）\n任何单位经过蛋糕都会将其吃掉，恢复 10% 已损生命值\n你吃掉时额外恢复 5% 已损生命值，获得 25~50 金币，恢复 150 饱食度\n怪物吃掉时额外获得 10 点最大生命值（永久，可叠加）\n本层蛋糕全部被吃掉后，每 400 回合在当前楼层刷新 1 个", "sprites/legend_talents/cake_alert.jpg"),

	// ———— 第二十八期：2026-11-19 新增传说天赋 ————
	/**
	 * 我独自升级：仅第 1 次（第 2 层）与第 3 次（第 16 层）选择出现，两阶段效果不同。
	 * 第 1 次：选择 1 件近战/特殊武器；玩家经验转为武器经验，武器最高 +10，满级恢复玩家经验。
	 * 第 3 次：清除背包近战/特殊武器，每 3 件使武器槽武器 +1 级；新近战武器销毁并继续计数，上限 +20。
	 */
	SOLO_LEVELING("我独自升级", "第1次选择：选择 1 件近战武器或特殊武器\n此后你的经验改为由该武器获取，武器升级至 +10 后恢复你的经验获取\n\n第3次选择：清除背包内所有近战武器与特殊武器，每清除 3 件使武器槽武器 +1 级\n此后新获得的近战武器会被销毁，每销毁 3 件同样使武器槽武器 +1 级（上限 +20）", "sprites/legend_talents/solo_leveling.jpg", true, true),

	/**
	 * 空手道精神：连续 3 个楼层未装备任何武器时才进入可选池。
	 * +15% 空手伤害；解锁主动技能 饥渴难耐 / 给我砸；可作为秘术冲拳的出现条件。
	 * 技能详细不写入天赋描述，只显示技能名。
	 */
	KARATE_SPIRIT("空手道精神", "空手伤害 +15%\n获得主动技能：饥渴难耐、给我砸\n使秘术冲拳可被选择（不计入自带效果）\n（连续 3 个楼层未装备武器时才可能出现）", "sprites/legend_talents/karate_spirit.jpg"),

	/**
	 * 悟心之拳：空手伤害 +3~9；初始 4 选 1 领悟，10/20/30/40 级各追加 1 项。
	 * 装备任意武器后永久失效。4 项领悟齐 + 50 级 + 不杀初始怪下楼 → 隐藏解锁空无之拳。
	 */
	MIND_FIST("悟心之拳", "空手伤害 +3~9\n选择 1 项领悟，此后每 10 级可再从剩余领悟中选择 1 项\n装备任意武器后，该天赋与已领悟效果永久失效\n（已解锁效果会显示在下方）", "sprites/legend_talents/mind_fist.jpg"),

	// ———— 第二十九期：2026-12-02 新增传说天赋 ————
	/**
	 * 延迟等待：获得 1 瓶小型治疗药水与（200+阶段数×100）金币；
	 * 本次选择不获得传说天赋，把这次选择机会移动到下个阶段开始时；
	 * 第三次选择时改为额外随机升级 1 件武器/护甲/神器 1 级。
	 * 描述在 desc() 中按当前阶段动态显示实际金币/第三次选择文案。
	 */
	DELAY_WAIT("延迟等待", "获得 1 瓶小型治疗药水与 300 金币\n本次选择不会获得传说天赋\n将本次选择机会移动到下个阶段开始时\n第三次选择：额外随机升级背包/装备栏中 1 件武器/护甲/神器 1 级", "sprites/legend_talents/delay_wait.jpg");

	private final String name;
	private final String desc;
	private final String imagePath;
	/** 限定职业：null 表示所有职业可刷新；非 null 表示仅该职业可刷新。 */
	private final HeroClass requiresClass;
	/** 仅第 2 层（第一次）天赋选择可刷新，第 7 层不出现。 */
	private final boolean onlyFirstSelection;
	/** 仅第 16 层（第三次）天赋选择可刷新，第 2/7 层不出现。 */
	private final boolean onlyThirdSelection;
	/** 出现站点限制（第 7 层地图风格专属）。 */
	private final Site site;

	/** 出现站点：ANY=不限制；P7_PRISON=仅第 7 层监狱；P7_RUINED_CITY=仅第 7 层破败城市。 */
	public enum Site {
		ANY, P7_PRISON, P7_RUINED_CITY
	}

	/** 花园领悟池里的稀有度分档（旧天赋不在池内，不参与分档）。 */
	public enum Rarity {
		COMMON, RARE
	}

	/**
	 * 花园「领悟」解锁池：只有登记在这里的天赋才需要先在花园领悟解锁、才进层内三选一池；
	 * 值是该天赋的稀有度，决定星辰花/悲恸苔/地根草领悟时按哪一档掷点。
	 * <p>
	 * 用集中登记而不是再给枚举加构造参数——这个枚举已经有 6 个构造重载，66 个常量再各加两个参数
	 * 纯属自找麻烦。未登记的天赋（旧 55 个）一律不需要解锁、不分稀有度，行为保持原样。
	 */
	private static final Map<LegendTalent,Rarity> GARDEN_POOL = new HashMap<>();
	static {
		GARDEN_POOL.put( SEED_EATER,      Rarity.COMMON );
		GARDEN_POOL.put( SEED_CRIT,       Rarity.COMMON );
		GARDEN_POOL.put( MAN_EATER,       Rarity.COMMON );
		GARDEN_POOL.put( JUNGLE_HEART,    Rarity.RARE );
		GARDEN_POOL.put( BASIC_MEDIUM,    Rarity.COMMON );
		GARDEN_POOL.put( LAND_REFORM,     Rarity.COMMON );
		GARDEN_POOL.put( RAINY_DAY,       Rarity.COMMON );
		GARDEN_POOL.put( POCKET_MONEY,    Rarity.COMMON );
		GARDEN_POOL.put( ENERGY_REPAY,    Rarity.COMMON );
		//已实装的两颗老天赋也在这个池子里（它们的数值早就在 LegendTalentFuncs 里跑着了）
		GARDEN_POOL.put( CHERRY_BOMB,     Rarity.COMMON );
		GARDEN_POOL.put( REGROWING_SEED,  Rarity.COMMON );
		GARDEN_POOL.put( SURPRISE_SEED,   Rarity.RARE );
		GARDEN_POOL.put( PLANT_SHARE,     Rarity.RARE );
		GARDEN_POOL.put( ROOT_CONNECT,    Rarity.RARE );
		GARDEN_POOL.put( ROOT_SENSE,      Rarity.RARE );
		GARDEN_POOL.put( DEW_MISSILE,     Rarity.RARE );
		GARDEN_POOL.put( DEW_ARTIFACT,    Rarity.RARE );
		GARDEN_POOL.put( GUARDIAN,        Rarity.RARE );
		//第十五期：普通五 + 稀有二
		GARDEN_POOL.put( HEALTH_CAPITAL,  Rarity.COMMON );
		GARDEN_POOL.put( ANCHOR,          Rarity.COMMON );
		GARDEN_POOL.put( VOID_CHEST,      Rarity.COMMON );
		GARDEN_POOL.put( TERRAIN_KILL,    Rarity.COMMON );
		GARDEN_POOL.put( POTATO_POTATO,   Rarity.COMMON );
		GARDEN_POOL.put( HEARTSTEEL,      Rarity.RARE );
		GARDEN_POOL.put( THORNS_ARMOR,    Rarity.RARE );
	}

	/**
	 * 获得即生效的局外天赋：不占本局天赋位、也不进层内三选一池（进去就是个纯占位的废选项）。
	 * 前三种的效果挂在花园那边（成长速度 / 硬土 / 天气），解锁即生效；
	 * 土豆？土豆！的效果挂在地牢（非观察者模式的花园事件房刷土豆），同样解锁即生效、不进池。
	 */
	public boolean isGardenOnly() {
		return this == BASIC_MEDIUM || this == LAND_REFORM || this == RAINY_DAY
				|| this == POTATO_POTATO || this == JUNGLE_HEART;
	}

	/**
	 * 可叠加、可重复获得：解锁之后还会留在花园的抽奖池里，可以反复抽到、一层一层叠上去。
	 * 局内三选一拿不到第二次（{@code Dungeon.canChooseLegendTalent} 会挡已拥有的），
	 * 所以重复来源只有花园。
	 */
	public boolean isStackable() {
		return this == POCKET_MONEY;
	}

	/**
	 * 问答房「替换传说天赋」是否能把这个天赋换出（2026-11-08 修复）。
	 * <p>换出只做两件事：从已选集合删名字 + 发一个新天赋。所有"选中即兑现成永久收益"的
	 * （已发的物品/金币、已加的等级与词条、已扣的词缀上限、已挂的诅咒、已生成的宝箱与密室、
	 * 已改的装备力量需求、已永久加到最大生命的部分）都不会回退——换出等于凭空多拿一个天赋。
	 * <p>只靠 {@code Dungeon.hasLegendTalent} 动态判定的被动天赋（等级上限、力量固定、增伤/减伤等）
	 * 删名字即失效，可以安全换出。
	 */
	public boolean canBeSwappedOut() {
		switch (this) {
			case LEVEL_UP_TIME:          //已立刻 +1 级
			case SILVER_FORGE:           //后续装备 +1 已兑现
			case RELIC_BOX:              //已发装备与药水
			case GREED:                  //已发金币 + 已下诅咒
			case FORGE:                  //已发升级卷轴
			case DWARF_KING_TREASURE:    //已发金币/能量/卷轴/药水
			case MINI_FORGE:             //已加的物品等级
			case RECYCLE_TREASURE:       //已销毁装备 + 已发卷轴
			case CHANGE:                 //已嬗变装备 + 已扣最大生命
			case HEAVY_SLATE:            //已发武器 + 已挂受伤诅咒
			case MYSTERY_SCROLL:         //已鉴定 + 已发 5 张卷轴
			case RAT_TALISMAN:           //已发道具
			case THORNS_ARMOR:           //已附魔的刻印
			case MAN_EATER:              //已发的宠物
			case ENLIGHTENED_TREASURE:   //已生成的宝箱与石象
			case MYSTERY_TREASURE:       //已生成的宝箱与密室
			case GAMBLER:                //已发金币
			case MECH_MORPH:             //已发的机械核心
			case XINHUA_DICTIONARY:      //已发的字典
			case AFFIX_ADD:              //已加词缀 + 已扣词缀上限
			case GREAT_MAGE_HAT:         //已发护甲 + 已改的装备力量需求
			case HEARTSTEEL:             //已永久加到最大生命的部分
			case ENLIGHTENMENT_CODEX:    //已加的天赋点
			case RETURN_TO_ORIGIN:       //已进层提升的装备等级 + 选中时立即 +3/+2 级
			case RAISE_STAKES:           //已叠加的 100 层福星
			case ENERGY_REPAY:           //大道至简的词条收益不可回退
			case SOLO_LEVELING:          //已选武器/已清除与销毁武器不可回退
			case KARATE_SPIRIT:          //已解锁主动技能与楼层计数不可回退
			case MIND_FIST:              //已领悟效果与永久失效标记不可回退
				return false;
			default:
				return true;
		}
	}

	/** 有没有配图。缺图时 {@code new Image(path)} 会直接抛异常，所以调用方必须先问这一句。 */
	public boolean hasArt() {
		Boolean c = ART_CACHE.get( imagePath );
		if (c == null) {
			//exists() 每次都要问文件系统（安卓上是查 APK 的资源表），缓存起来：这个结果一局之内不会变
			c = Gdx.files.internal( imagePath ).exists();
			ART_CACHE.put( imagePath, c );
		}
		return c;
	}
	private static final Map<String,Boolean> ART_CACHE = new HashMap<>();

	/** 是否属于花园领悟解锁池（需要先解锁才进层内三选一池） */
	public boolean requiresGardenUnlock() {
		return GARDEN_POOL.containsKey( this );
	}

	/** 稀有度；非池内天赋（旧天赋）一律按 COMMON 报，供通用界面兜底 */
	public Rarity rarity() {
		Rarity r = GARDEN_POOL.get( this );
		return (r == null) ? Rarity.COMMON : r;
	}

	/**
	 * 花园领悟的候选池：还没解锁的，加上「可叠加」那些已经解锁过的（私房钱 / 能量代还靠它反复叠）。
	 */
	public static ArrayList<LegendTalent> gardenPool() {
		ArrayList<LegendTalent> list = new ArrayList<>();
		for (LegendTalent t : values()) {
			if (!t.requiresGardenUnlock()) {
				continue;
			}
			if (!MetaProgress.isTalentUnlocked( t.name() ) || t.isStackable()) {
				list.add( t );
			}
		}
		return list;
	}

	/** 解锁池里还没解锁的（花园领悟的候选）；空表示池子抽干了 */
	public static ArrayList<LegendTalent> lockedPool() {
		ArrayList<LegendTalent> list = new ArrayList<>();
		for (LegendTalent t : values()) {
			if (t.requiresGardenUnlock() && !MetaProgress.isTalentUnlocked( t.name() )) {
				list.add( t );
			}
		}
		return list;
	}

	/** 解锁池里已经解锁的（花园「已解锁天赋表」用，按枚举顺序） */
	public static ArrayList<LegendTalent> unlockedPool() {
		ArrayList<LegendTalent> list = new ArrayList<>();
		for (LegendTalent t : values()) {
			if (t.requiresGardenUnlock() && MetaProgress.isTalentUnlocked( t.name() )) {
				list.add( t );
			}
		}
		return list;
	}

	/**
	 * 花园「领悟」出哪个天赋：在还没解锁的池子里挑一个该稀有度的。
	 * <p>
	 * 只管挑，不管「出不出货」——那一步要走保底计数（{@link GardenData#rollUnlock(float)}），
	 * 由调用方先判完再指名要哪一档。
	 * 该档抽干了就退到另一档出（宁可给个别的，也别让人白轮空一次）；池子真空了返回 null。
	 */
	public static LegendTalent rollGarden( Rarity want ) {
		ArrayList<LegendTalent> stays = new ArrayList<>();
		ArrayList<LegendTalent> other = new ArrayList<>();
		for (LegendTalent t : gardenPool()) {
			if (t.rarity() == want) {
				stays.add( t );
			} else {
				other.add( t );
			}
		}
		if (stays.isEmpty()) {
			stays = other;
		}
		if (stays.isEmpty()) {
			return null;   //池子真的空了
		}
		return stays.get( Random.Int( stays.size() ) );
	}


	LegendTalent(String name, String desc, String imagePath) {
		this(name, desc, imagePath, null, false);
	}

	LegendTalent(String name, String desc, String imagePath, HeroClass requiresClass) {
		this(name, desc, imagePath, requiresClass, false);
	}

	LegendTalent(String name, String desc, String imagePath, boolean onlyFirstSelection) {
		this(name, desc, imagePath, null, onlyFirstSelection, false);
	}

	/** 仅第 16 层专属天赋：onlyFirstSelection 传 false，onlyThirdSelection 传 true。 */
	LegendTalent(String name, String desc, String imagePath, boolean onlyFirstSelection, boolean onlyThirdSelection) {
		this(name, desc, imagePath, null, onlyFirstSelection, onlyThirdSelection);
	}

	LegendTalent(String name, String desc, String imagePath, HeroClass requiresClass, boolean onlyFirstSelection) {
		this(name, desc, imagePath, requiresClass, onlyFirstSelection, false);
	}

	/** 第 7 层地图专属天赋：仅在该地图风格的第七层可刷新（其余层与另一种风格均不出现）。 */
	LegendTalent(String name, String desc, String imagePath, Site site) {
		this.name = name;
		this.desc = desc;
		this.imagePath = imagePath;
		this.requiresClass = null;
		this.onlyFirstSelection = false;
		this.onlyThirdSelection = false;
		this.site = site;
	}

	LegendTalent(String name, String desc, String imagePath, HeroClass requiresClass, boolean onlyFirstSelection, boolean onlyThirdSelection) {
		this.name = name;
		this.desc = desc;
		this.imagePath = imagePath;
		this.requiresClass = requiresClass;
		this.onlyFirstSelection = onlyFirstSelection;
		this.onlyThirdSelection = onlyThirdSelection;
		this.site = Site.ANY;
	}

	public String title() {
		//混沌召唤·质变：经质变获得的天赋显示名前加"质变*"前缀（效果与同名天赋一致）
		if (Dungeon.isLegendTalentMutated(this)) {
			return "质变*" + name;
		}
		return name;
	}

	public String desc() {
		//大魔法师之帽：实时显示"溢出力量点数/法术增幅%"（未持有/无英雄时按 0/0 显示）
		if (this == GREAT_MAGE_HAT) {
			int points = LegendTalentFuncs.greatMageHatOverflow();
			return desc + "\n当前法术增幅：" + points + "/" + (points * LegendTalentFuncs.GREAT_MAGE_HAT_AMP_PER_POINT);
		}
		//DM-100之眼：描述显示当前等级的实际伤害数值（非公式）；英雄不存在时按 1 级显示兜底
		if (this == DM100_EYE) {
			int lvl = (Dungeon.hero != null) ? Math.max(1, Dungeon.hero.lvl) : 1;
			int min = Math.round(2 + lvl * 0.5f);
			int max = 5 + lvl;
			return "远程攻击命中后，对其发射电流（命中等于你当前命中率）\n命中造成 " + min + "~" + max + " 点电流伤害\n冷却：15 回合";
		}
		//我独自升级：已选后按当前阶段显示；未选时显示两阶段说明
		if (this == SOLO_LEVELING) {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker t =
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker.get( Dungeon.hero );
			if (t != null) {
				return t.desc();
			}
		}
		//悟心之拳：显示已解锁的领悟效果名
		if (this == MIND_FIST) {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker t =
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.get( Dungeon.hero );
			if (t != null && !t.insights.isEmpty()) {
				return desc + "\n已领悟：" + t.unlockedEffectNames();
			}
		}
		//延迟等待：按当前阶段显示实际金币；第三次选择显示装备升级文案
		if (this == DELAY_WAIT) {
			int stage = LegendTalentFuncs.currentLegendStage();
			int gold = 200 + stage * 100;
			if (stage >= 3) {
				return "获得 1 瓶小型治疗药水与 " + gold + " 金币\n本次选择不会获得传说天赋\n"
						+ "第三次选择：额外随机升级背包/装备栏中 1 件武器/护甲/神器 1 级";
			}
			return "获得 1 瓶小型治疗药水与 " + gold + " 金币\n本次选择不会获得传说天赋\n"
					+ "将本次选择机会移动到下个阶段开始时";
		}
		//骸骨镀层：显示当前楼层实际减伤值
		if (this == BONE_PLATING) {
			int reduction = LegendTalentFuncs.bonePlatingReduction();
			return "下 3 次受到的物理伤害 -" + reduction + " 点（2+当前楼层×0.3，四舍五入）\n"
					+ "抵挡 3 次后进入 70 回合冷却";
		}
		//吸血之牙：显示当前楼层实际每层上限次数
		if (this == VAMPIRIC_FANG) {
			int uses = LegendTalentFuncs.vampiricFangUsesPerFloor();
			return "治疗药水的效果 -25%\n击杀怪物时恢复 3+等级×0.4 点生命值\n"
					+ "冷却：30 回合（当前楼层每层至多触发 " + uses + " 次）";
		}
		return desc;
	}

	/** 天赋专属图标在 assets 中的资源路径。 */
	public String image() {
		return imagePath;
	}

	/**
	 * 限定条件短文案（传说天赋图鉴用红字显示）。
	 * 无任何限定则返回 null。
	 */
	public String restrictionText() {
		if (isAffixModeOnly()) {
			return (this == REALITY_ALTER) ? "词条模式专属 · 第2次选择" : "词条模式专属";
		}
		//饮血剑（2026-11-04）：仅第 2 次选择出现
		if (this == DRINK_BLOOD_SWORD) {
			return "第2次选择专属";
		}
		//我独自升级：第1/3次选择专属（两阶段效果不同）
		if (this == SOLO_LEVELING) {
			return "第1/3次选择专属";
		}
		//空手道精神：连续 3 层未装备武器才出现
		if (this == KARATE_SPIRIT) {
			return "连续3层未装备武器";
		}
		//福星系统（2026-10-16）：限定文案
		if (this == LUCKY_STAR) {
			return "仅本局没有福星剑时";
		}
		if (this == RAISE_STAKES) {
			return "第16层专属 · 仅持有福星剑/已选福星时";
		}
		if (this == FORTUNE_ARRIVES) {
			return "仅持有福星剑且未选福星时";
		}
		if (requiresClass != null) {
			return requiresClass.title() + "专属";
		}
		if (onlyFirstSelection) {
			return "第2层专属";
		}
		if (onlyThirdSelection) {
			return "第16层专属";
		}
		if (site == Site.P7_PRISON) {
			return "第7层·监狱专属";
		}
		if (site == Site.P7_RUINED_CITY) {
			return "第7层·破败城市专属";
		}
		return null;
	}

	/** 该天赋是否对当前英雄职业开放（null 表示全职业）。 */
	public boolean isAvailableToCurrentHero() {
		if (requiresClass != null && (Dungeon.hero == null || Dungeon.hero.heroClass != requiresClass)){
			return false;
		}
		//硬性去重（2026-10-17 修复）：已拥有的天赋一律不进任何候选池（三选一 / 刷新 / 混沌召唤质变 / 花园额外选择）。
		//此前去重只靠各调用方传入的 exclude 列表（Dungeon.chosenLegendTalents 换算），
		//任何一处漏传/漏建 exclude 都会让已选天赋重新刷出（玩家口径：已选「福星」后仍出现「福星」）。
		//本方法是全部池构建（randomPool/refresh/randomFromPool/refreshFromPool）唯一的共同过滤入口，
		//在这里兜死可覆盖所有入口且与「局内三选一拿不到第二次」的既有口径一致。
		//可叠加天赋（私房钱）豁免：它的重复来源是花园领悟（gardenPool/rollGarden，不经本方法），
		//保持原有叠层行为不变。
		if (!isStackable() && Dungeon.hasLegendTalent( this )){
			return false;
		}
		//空手道精神：必须连续 3 个楼层未装备任何武器才进入候选池（2026-11-19）
		if (this == KARATE_SPIRIT && !com.shatteredpixel.shatteredpixeldungeon.actors.legend
				.KarateSpiritTracker.isEligible( Dungeon.hero )){
			return false;
		}
		//变化：背包与装备栏没有任何可嬗变装备时，该天赋不会出现
		if (this == CHANGE && LegendTalentFuncs.countTransmutableEquipment() <= 0){
			return false;
		}
		//巨人化：仅在拥有宠物时（拥有过，含待复活/场上有存活宠物）才会出现
		if (this == GIANTIZE && !LegendTalentFuncs.hasPet()){
			return false;
		}
		//微型锻炉：可升级且等级低于 5 的装备不足 2 件时不会出现
		if (this == MINI_FORGE && LegendTalentFuncs.countUpgradableUnder5() < 2){
			return false;
		}
		//变废为宝：可销毁的武器/护甲不足 3 件时不会出现
		if (this == RECYCLE_TREASURE && LegendTalentFuncs.countDestroyable() < 3){
			return false;
		}
		//牺牲：仅当拥有宠物时才可能出现
		if (this == SACRIFICE && !LegendTalentFuncs.hasPet()){
			return false;
		}
		//秘术冲拳：仅当职业自带"主动释放的天赋技"时才可能刷新（不看是否已点出对应天赋）
		if (this == ARCANE_RUSH && !LegendTalentFuncs.classHasActiveTalent()){
			return false;
		}
		//经济类天赋（移动生钱/金币掠夺者/贪婪）：玩家金币 >5000 时不再出现
		if (isEconomy() && Dungeon.gold > 5000){
			return false;
		}
		//花园领悟池：没解锁过就不进层内三选一（旧天赋不在池里，不受影响）
		if (requiresGardenUnlock() && !MetaProgress.isTalentUnlocked( name() )){
			return false;
		}
		//只在花园生效的局外天赋：进了三选一也只是个占位的废选项，直接挡掉
		if (isGardenOnly()){
			return false;
		}
		//私房钱：效果由「花园领悟层数」在每局开局结算（见 LegendTalentFuncs.grantPocketMoney），
		//局内选中无任何即时/后续效果（开局已过、也不叠层）——按"废选项不算"口径直接挡掉（2026-10-13 审计）
		if (this == POCKET_MONEY){
			return false;
		}
		//食用种子照搬了精灵的天赋：精灵本来就会吃种子，再抽到等于白占一个天赋位
		if (this == SEED_EATER && Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ELEMENTAL_ELF){
			return false;
		}
		//混沌召唤：全局限一次——质变后永久退池，任何入口（三选一/刷新/质变抽取/花园）都不再刷出。
		//（它"选中即质变"时会从 chosenLegendTalents 移除，只靠"已拥有"集合挡不住重复选择，
		//  必须用独立的消费标记；2026-10-13 多选漏洞修复）
		if (this == CHAOS_SUMMON && Dungeon.isChaosSummonConsumed()){
			return false;
		}
		//明智消费：词条模式不出现（词条模式下商店/经济体系已被词条改造）
		if (this == WISE_CONSUMPTION && Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)){
			return false;
		}
		//词条模式专属天赋（新华字典/词缀添加/修改现实）：非词条模式不出现
		if (isAffixModeOnly() && !Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)){
			return false;
		}
		//词条模式排除名单：迅捷步伐 / 橡胶手臂
		//（开火已于 2026-10-22 解除排除：其爆炸伤害需要与「炸弹增幅」词条联动）
		if ((this == SWIFT_STEPS || this == RUBBER_ARM)
				&& Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)){
			return false;
		}
		//福星（2026-10-16）：仅本局没有福星剑时出现（福星剑由种子判定是否生成，二者互斥）
		if (this == LUCKY_STAR && Dungeon.luckyStarSwordSpawned()){
			return false;
		}
		//加码（2026-10-16）：仅持有福星剑或已选「福星」天赋时出现
		if (this == RAISE_STAKES
				&& !Dungeon.hasLegendTalent(LUCKY_STAR)
				&& !LegendTalentFuncs.heroHoldsLuckyStarSword()){
			return false;
		}
		//福气临门（2026-10-21 新设定）：已选「福星」天赋后不再出现（与福星互斥，
		//避免玩家同时拿两个福星系天赋）；仍需持有福星剑（其效果只作用于福星剑）。
		if (this == FORTUNE_ARRIVES
				&& (Dungeon.hasLegendTalent(LUCKY_STAR)
					|| !LegendTalentFuncs.heroHoldsLuckyStarSword())){
			return false;
		}
		//亮剑：剑仙不会刷新到该天赋（含蜕变秘卷转职获得剑仙天赋者）
		if (this == BRIGHT_SWORD && Dungeon.hero != null
				&& Dungeon.hero.isClassOrMeta(HeroClass.JIANXIAN)){
			return false;
		}
		//血球 ↔ 吸血之牙（2026-11-04）：双向互斥，选了其一另一个退池（玩家口径）
		if (this == BLOOD_ORB && Dungeon.hasLegendTalent(VAMPIRIC_FANG)){
			return false;
		}
		if (this == VAMPIRIC_FANG && Dungeon.hasLegendTalent(BLOOD_ORB)){
			return false;
		}
		return true;
	}

	/** 是否为经济类传说天赋（移动生钱/金币掠夺者/贪婪/赌徒）。玩家金币 >5000 后不再进入抽取池。 */
	public boolean isEconomy() {
		return this == MOVE_CASH || this == GOLD_LOOTER || this == GREED || this == GAMBLER;
	}

	/**
	 * 站点限制是否满足：非第 7 层专属天赋恒满足；
	 * P7_PRISON=仅第 7 层普通监狱；P7_RUINED_CITY=仅第 7 层破败城市。
	 */
	private boolean siteAllowed() {
		if (site == Site.ANY) return true;
		if (Dungeon.depth != 7 || Dungeon.level == null) return false;
		boolean ruined = Dungeon.level instanceof RuinedCityLevel;
		if (site == Site.P7_PRISON) return !ruined;
		return ruined; //P7_RUINED_CITY
	}

	/** 是否仅在第 2 层（第一次）天赋选择中可刷新。 */
	public boolean onlyFirstSelection() {
		return onlyFirstSelection;
	}

	/** 是否仅在第 16 层（第三次）天赋选择中可刷新。 */
	public boolean onlyThirdSelection() {
		return onlyThirdSelection;
	}

	/** 是否仅在第 2 次天赋选择（普通第 7 层 / 混沌第 6 层）中可刷新。 */
	public boolean onlySecondSelection() {
		return this == REALITY_ALTER || this == DRINK_BLOOD_SWORD;
	}

	/** 是否仅在词条模式（Challenges.AFFIX_CHALLENGE）下出现。 */
	public boolean isAffixModeOnly() {
		return this == XINHUA_DICTIONARY || this == AFFIX_ADD || this == REALITY_ALTER;
	}

	/** 完整天赋池（所有已定义天赋）。 */
	public static ArrayList<LegendTalent> pool() {
		ArrayList<LegendTalent> list = new ArrayList<>();
		Collections.addAll(list, values());
		return list;
	}

	/**
	 * 按枚举名解析天赋。存档使用稳定的枚举名（而非序号）作为标识，
	 * 这样在枚举中插入/调整顺序时，旧存档不会错位。
	 * 未找到返回 null。
	 */
	public static LegendTalent byName(String name) {
		if (name == null) return null;
		for (LegendTalent t : values()) {
			if (t.name().equals(name)) return t;
		}
		return null;
	}

	/**
	 * 刷新权重：权重越低，出现在选择池中的概率越低。
	 * 弹射物屏障：第 2 层概率略低（权重 0.5），第 7 层及以后为正常值（1.0）。
	 */
	public float weight() {
		//空手道精神（2026-11-19）：满足连续 3 层未装备武器时，自身权重 1.2，
		//所有其他可选天赋权重 ×0.8。仅在它还没被选中时生效，避免选完后长期压制其他天赋。
		if (this == KARATE_SPIRIT) {
			return 1.2f;
		}
		if (!Dungeon.hasLegendTalent( KARATE_SPIRIT )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend
						.KarateSpiritTracker.isEligible( Dungeon.hero )) {
			return 0.8f;
		}
		//秘术冲拳·剑仙：第一次选择（普通第 2 层/混沌第 1 层）概率 +5%；
		//第三次选择（普通第 16 层/混沌第 11 层）且为千万剑决专精时概率 +12%
		if (this == ARCANE_RUSH && Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.JIANXIAN) {
			boolean chaos = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON);
			if (Dungeon.depth == (chaos ? 1 : 2)) return 1.05f;
			if (Dungeon.depth == (chaos ? 11 : 16)
					&& Dungeon.hero.subClass == HeroSubClass.JX_FORMATION) return 1.12f;
		}
		//弹射物屏障：首次选择楼层概率略低（普通=第 2 层；混沌地牢首次选择提前到第 1 层，口径同步）
		if (this == PROJECTILE_BARRIER
				&& Dungeon.depth == (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2)) {
			return 0.5f;
		}
		//升级咯：第一次天赋选择（普通=第 2 层；混沌地牢=第 1 层）出现概率降低 20%（权重 0.8）
		if (this == LEVEL_UP_TIME
				&& Dungeon.depth == (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2)) {
			return 0.8f;
		}
		//珠光护手：法师/牧师出现概率提高，其他职业略微降低
		if (this == PEARL_GAUNTLET && Dungeon.hero != null) {
			if (Dungeon.hero.heroClass == HeroClass.MAGE || Dungeon.hero.heroClass == HeroClass.CLERIC) {
				return 2f;
			}
			return 0.75f;
		}
		//大地苏醒：职业套装不含位移技能的职业（猎手/大力士）出现概率降至 10%
		if (this == EARTH_WAKE && Dungeon.hero != null
				&& (Dungeon.hero.heroClass == HeroClass.HUNTRESS
					|| Dungeon.hero.heroClass == HeroClass.STRONGMAN)) {
			return 0.1f;
		}
		//远射手：女猎手出现概率 ×1.1（隐藏机制，按用户口径不写入描述/图鉴/任何文本）
		if (this == LONGSHOT && Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.HUNTRESS) {
			return 1.1f;
		}
		//大魔法师之帽：身上有法杖时权重 ×1.15（提高15%刷新概率），否则 ×0.4（降低60%）（隐藏机制，不写入任何文本）
		if (this == GREAT_MAGE_HAT) {
			return LegendTalentFuncs.heroHasStaff() ? 1.15f : 0.4f;
		}
		//双重麻烦：第一次选择（普通=第 2 层；混沌地牢首次选择=第 1 层）出现概率降低为 20%（权重 0.2）
		if (this == DOUBLE_TROUBLE
				&& Dungeon.depth == (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2)) {
			return 0.2f;
		}
		//回本溯源 / 盘龙决（2026-11-09）：基础权重降低，背包每件 3 阶以下武器/防具小幅回补
		if (this == RETURN_TO_ORIGIN) {
			return 0.5f * (1f + 0.05f * LegendTalentFuncs.backpackTierBelow3GearCount());
		}
		if (this == PANLONG_DECREE) {
			return 0.25f * (1f + 0.10f * LegendTalentFuncs.backpackTierBelow3GearCount());
		}
		return 1f;
	}

	/** 按权重从池中随机抽取一个天赋的下标（权重 0.5→50 份、1.0→100 份扩展后抽取）。
	 *  扩展倍数取 100：1.12（+12%）等 0.01 粒度权重可精确表达；既有权重（1/0.5/2/0.75/0.1/1.1/1.05/1.15）全部为整数份，概率不变。 */
	private static int weightedIndex(ArrayList<LegendTalent> pool) {
		ArrayList<LegendTalent> weighted = new ArrayList<>();
		for (LegendTalent t : pool) {
			int copies = Math.max(1, Math.round(t.weight() * 100f));
			for (int c = 0; c < copies; c++) {
				weighted.add(t);
			}
		}
		return pool.indexOf(weighted.get(Random.Int(weighted.size())));
	}

	/**
	 * 从完整池中随机抽取 count 个互不重复的天赋。
	 */
	public static ArrayList<LegendTalent> randomPool(int count) {
		return randomPool( count, null );
	}

	/**
	 * 荒芜之地挑战（NO_HERBALISM）下不出现的传说天赋（玩家口径 2026-10-30）：
	 * 再生种子 / 根系连接（都依赖种子与植物，荒芜下种子不能种）与露珠神器。
	 * 食人花已改为直接赠送宠物，不再依赖种子，因此不再剔除。
	 * 只影响「三选一候选」，已选中的旧档保留（玩家口径：旧存档不管）。
	 */
	public boolean blockedByChallenges(){
		//午夜惊魂（2026-11-08 修复）：帐篷效果已由挑战全局提供，天赋退池。
		//此前这条只写在 randomPool 的池构建里，「刷新」按钮走的是 refresh()，仍能刷出这个废选项。
		//统一收进本方法：四个池构建口（randomPool/refresh/randomFromPool/refreshFromPool）都调用它，口径自然一致。
		if (Dungeon.isChallenged(Challenges.MIDNIGHT_HORROR) && this == MINI_TENT){
			return true;
		}
		return Dungeon.isChallenged(Challenges.NO_HERBALISM)
				&& (this == REGROWING_SEED
					|| this == ROOT_CONNECT || this == DEW_ARTIFACT);
	}

	/**
	 * 从完整池中随机抽取 count 个互不重复的天赋，排除 {@code exclude} 中的天赋。
	 * 职业专属天赋仅对对应职业刷新。
	 */
	public static ArrayList<LegendTalent> randomPool(int count, ArrayList<LegendTalent> exclude) {
		return randomPool( count, exclude, false );
	}

	/**
	 * 从完整池中随机抽取 count 个互不重复的天赋。
	 * @param excludeGardenPool true=把「花园领悟池」天赋全部排除（含已解锁的）——混沌召唤质变专用：
	 *                          玩家口径「不会随机到花园里的天赋」（只出常规传奇天赋）。
	 */
	public static ArrayList<LegendTalent> randomPool(int count, ArrayList<LegendTalent> exclude, boolean excludeGardenPool) {
		ArrayList<LegendTalent> pool = pool();
		if (exclude != null && !exclude.isEmpty()){
			pool.removeAll( exclude );
		}
		pool.removeIf( t -> !t.isAvailableToCurrentHero() );
		//花园天赋排除（2026-11-22 修正）：仅「混沌召唤质变」这类显式要求常规池的分支排除花园池。
		//已在花园解锁的花园天赋与常规传说天赋一样参与主选择随机，不再因「花园天赋全部解锁」
		//而整体退出随机池（此前会导致花园满解锁后，除第 1 层额外选择外再也刷不到任何花园天赋）。
		//已拥有的去重仍由 isAvailableToCurrentHero + exclude 兜底。
		if (excludeGardenPool){
			pool.removeIf( LegendTalent::requiresGardenUnlock );
		}
		//词条模式（2026-10-14）：正常选择必定排除花园池（不受花园是否全解锁影响），例外保留「心之钢」
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)){
			pool.removeIf( t -> t.requiresGardenUnlock() && t != LegendTalent.HEARTSTEEL );
		}
		//第 7 层地图专属天赋：仅在对应地图风格的第 7 层可刷新
		pool.removeIf( t -> !t.siteAllowed() );
		//挑战类排除：荒芜之地的种子/植物/露珠神器、午夜惊魂的微型帐篷
		pool.removeIf( LegendTalent::blockedByChallenges );
		//仅第 16 层专属天赋：只在第 16 层（第三次）天赋选择时刷新；混沌地牢第三次选择提前到第 11 层
		int thirdFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 11 : 16;
		if (Dungeon.depth != thirdFloor){
			pool.removeIf( LegendTalent::onlyThirdSelection );
		}
		//仅第 2 层专属天赋：只在第 2 层（混沌地牢第 1 层）天赋选择时刷新——混沌召唤质变也走本方法，
		//不滤会导致非第 2 层质变出"变化/沉重石板/微型帐篷/微型锻炉"（2026-10-13 修复）
		int firstFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2;
		if (Dungeon.depth != firstFloor){
			pool.removeIf( LegendTalent::onlyFirstSelection );
		}
		//仅第 2 次选择专属天赋：只在第 7 层（混沌第 6 层）天赋选择时刷新
		int secondFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 6 : 7;
		if (Dungeon.depth != secondFloor){
			pool.removeIf( LegendTalent::onlySecondSelection );
		}
		ArrayList<LegendTalent> result = new ArrayList<>();
		for (int i = 0; i < count && !pool.isEmpty(); i++) {
			result.add(pool.remove(weightedIndex(pool)));
		}
		return result;
	}

	/**
	 * 刷新：从池中随机取一个，排除 {@code exclude} 中已出现的天赋。
	 * 返回 null 表示无可选（通常不会发生）。
	 */
	public static LegendTalent refresh(ArrayList<LegendTalent> exclude) {
		ArrayList<LegendTalent> pool = pool();
		if (exclude != null && !exclude.isEmpty()){
			pool.removeAll(exclude);
		}
		pool.removeIf( t -> !t.isAvailableToCurrentHero() );
		//花园天赋（2026-11-22 修正）：刷新池与 randomPool 口径一致，已解锁的花园天赋正常参与刷新，
		//不再因「花园全解锁」整体排除；已拥有/本次已出现仍由 isAvailableToCurrentHero + exclude 去重。

		//词条模式（2026-10-14）：刷新池与 randomPool 口径一致，排除花园池（例外保留「心之钢」）
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)){
			pool.removeIf( t -> t.requiresGardenUnlock() && t != LegendTalent.HEARTSTEEL );
		}
		//第 7 层地图专属天赋：仅在对应地图风格的第 7 层可刷新
		pool.removeIf( t -> !t.siteAllowed() );
		//荒芜之地挑战：种子/植物类与露珠神器不出现（与 randomPool 口径一致）
		pool.removeIf( LegendTalent::blockedByChallenges );
		//仅第 16 层专属天赋：只在第 16 层（第三次）天赋选择时刷新；混沌地牢第三次选择提前到第 11 层
		int thirdFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 11 : 16;
		if (Dungeon.depth != thirdFloor){
			pool.removeIf( LegendTalent::onlyThirdSelection );
		}
		//仅第 2 层专属天赋：只在第 2 层（混沌地牢第 1 层）刷新（2026-10-13 与 randomPool 口径对齐）
		int firstFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2;
		if (Dungeon.depth != firstFloor){
			pool.removeIf( LegendTalent::onlyFirstSelection );
		}
		//仅第 2 次选择专属天赋：只在第 7 层（混沌第 6 层）刷新
		int secondFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 6 : 7;
		if (Dungeon.depth != secondFloor){
			pool.removeIf( LegendTalent::onlySecondSelection );
		}
		if (pool.isEmpty()) {
			return null;
		}
		return pool.get(weightedIndex(pool));
	}

	// ==================== 指定候选池抽取（花园全解锁后的第 1 层额外选择用） ====================

	/**
	 * 从「指定候选池」按权重抽取 count 个互不重复的天赋（应用与完整池相同的过滤规则）。
	 * 供花园全解锁后第 1 层额外选择使用——池子限定为花园领悟池里已解锁的天赋。
	 */
	public static ArrayList<LegendTalent> randomFromPool(ArrayList<LegendTalent> source, int count, ArrayList<LegendTalent> exclude) {
		ArrayList<LegendTalent> pool = new ArrayList<>(source);
		if (exclude != null && !exclude.isEmpty()){
			pool.removeAll( exclude );
		}
		pool.removeIf( t -> !t.isAvailableToCurrentHero() );
		pool.removeIf( t -> !t.siteAllowed() );
		//荒芜之地挑战：种子/植物类与露珠神器不出现（指定候选池同口径）
		pool.removeIf( LegendTalent::blockedByChallenges );
		int thirdFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 11 : 16;
		if (Dungeon.depth != thirdFloor){
			pool.removeIf( LegendTalent::onlyThirdSelection );
		}
		//仅第 2 层专属天赋过滤（2026-10-13 与 randomPool 口径对齐）
		int firstFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2;
		if (Dungeon.depth != firstFloor){
			pool.removeIf( LegendTalent::onlyFirstSelection );
		}
		//仅第 2 次选择专属天赋过滤：只在第 7 层（混沌第 6 层）
		int secondFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 6 : 7;
		if (Dungeon.depth != secondFloor){
			pool.removeIf( LegendTalent::onlySecondSelection );
		}
		ArrayList<LegendTalent> result = new ArrayList<>();
		for (int i = 0; i < count && !pool.isEmpty(); i++) {
			result.add(pool.remove(weightedIndex(pool)));
		}
		return result;
	}

	/** 从「指定候选池」刷新一个天赋（排除 exclude 中已出现的）。 */
	public static LegendTalent refreshFromPool(ArrayList<LegendTalent> source, ArrayList<LegendTalent> exclude) {
		ArrayList<LegendTalent> pool = new ArrayList<>(source);
		if (exclude != null && !exclude.isEmpty()){
			pool.removeAll( exclude );
		}
		pool.removeIf( t -> !t.isAvailableToCurrentHero() );
		pool.removeIf( t -> !t.siteAllowed() );
		//荒芜之地挑战：种子/植物类与露珠神器不出现（指定候选池同口径）
		pool.removeIf( LegendTalent::blockedByChallenges );
		int thirdFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 11 : 16;
		if (Dungeon.depth != thirdFloor){
			pool.removeIf( LegendTalent::onlyThirdSelection );
		}
		//仅第 2 层专属天赋过滤（2026-10-13 与 randomPool 口径对齐）
		int firstFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2;
		if (Dungeon.depth != firstFloor){
			pool.removeIf( LegendTalent::onlyFirstSelection );
		}
		//仅第 2 次选择专属天赋过滤：只在第 7 层（混沌第 6 层）
		int secondFloor = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 6 : 7;
		if (Dungeon.depth != secondFloor){
			pool.removeIf( LegendTalent::onlySecondSelection );
		}
		if (pool.isEmpty()) {
			return null;
		}
		return pool.get(weightedIndex(pool));
	}
}
