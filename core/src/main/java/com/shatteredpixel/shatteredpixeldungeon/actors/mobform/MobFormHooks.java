/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;

/**
 * 变怪物挑战——核心挂钩面（被 Hero / HeroSprite 等核心文件调用）。
 *
 * 硬门槛：全部方法内建"挑战激活 && 已变形"判定，非本挑战/未变形一律返回无影响默认值，
 * 保证非本挑战运行时零行为变化（本项目观察者/传说天赋的既有口径）。
 */
public class MobFormHooks {

	private MobFormHooks(){}

	/** updateHT 基础式替换：变形时=怪物基础血量+(等级-1)×(5+成长修正)+永久加成；未变形返回 fallback（英雄原式）。
	 *  永久加成含：已记录的 bonusHT（超爱吃甜等）＋BOSS之心（+10/+20）＋腐蚀吞噬临时最大生命。 */
	public static int baseHT( Hero hero, int fallback ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == null){
			return fallback;
		}
		return kind.baseHp + (hero.lvl - 1) * (5 + kind.htGrowth)
				+ MobFormTracker.bonusHT( hero )
				+ MobTalentFuncs.heartHTBonus( hero )
				+ MobTalentFuncs.tempHTBonus( hero )
				+ MobTalentFuncs.toughHTBonus( hero )
				+ MobTalentFuncs.spikeHTBonus( hero );
	}

	/** defenseSkill 基值加区（巨蛇：基值 5 → 25，即 +20；蛇王：基础 5 + 25 = 30；
	 *  战斗中每闪避 -2、最多 -15，脱战 2 回合恢复）。 */
	public static int dodgeBaseBonus( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.SNAKE && kind != MobKind.SNAKE_KING){
			return 0;
		}
		return (kind.dodgeBase - 5) - MobFormTracker.snakeDecay( hero );
	}

	/** 闪避乘区（蝇群 -15%；鼠·灵活闪避 +15%/+25%；蝇群·急速闪避虚影期 ×1.8/×2.5）。 */
	public static float dodgeMultiplier( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == null){
			return 1f;
		}
		float mult = kind.dodgeMul;
		//鼠·灵活闪避：+15%/+25%（与刺客轻甲 ×1.15 同口径）
		int agile = MobTalentFuncs.levelOf( hero, MobTalent.RAT_AGILE_DODGE );
		if (agile > 0){
			mult *= (agile >= 2 ? 1.25f : 1.15f);
		}
		//蝇群·急速闪避：虚影状态期间闪避乘区（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.swarmShadowDodgeMultiplier( hero );
		//矮人武僧·空手道+2：空手时闪避 +15%（2026-10-15）
		mult *= MobTalentFuncs.monkDodgeMultiplier( hero );
		return mult;
	}

	/** STR() 加区（蝇群 -1）。 */
	public static int strMod( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		return kind == null ? 0 : kind.strMod;
	}

	/** 近战/投掷伤害乘区（蝇群 -20% / 超巨型史莱姆 -25%；鼠王·殉职狂暴按层数 +8%/+10%）。 */
	public static float meleeDamageMultiplier( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == null){
			return 1f;
		}
		return kind.dmgMul * MobTalentFuncs.martyrDamageMultiplier( hero )
				* MobTalentFuncs.satiatedAttackMultiplier( hero );   //雪山大脚怪·食肉者：饱腹 +15%/+25%
	}

	/** 仅近战/空手的伤害乘区（狙击守卫 −25%；开拓者机器人 −10%；蕴魔机器人 −15%；投掷/弓不受影响）。 */
	public static float meleeOnlyDamageMultiplier( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == MobKind.SNIPER_GUARD){
			return 0.75f;
		}
		if (kind == MobKind.PIONEER_ROBOT){
			return 0.9f;
		}
		if (kind == MobKind.MAGIC_ROBOT){
			return 0.85f;
		}
		if (kind == MobKind.VAMPIRE_BAT){
			return 0.9f;
		}
		return 1f;
	}

	/**
	 * 投掷物伤害乘区（2026-10-19 冰霜史莱姆形态被动：**你造成的投掷物伤害 −15%**；
	 * 2026-11-16 吸血蝙蝠形态：−40%）。
	 * 仅在 `AttackPower` 的 THROWN 作用域下生效；其余形态/非本挑战 = 1f。
	 */
	public static float thrownDamageMultiplier( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == MobKind.FROST_SLIME){
			return 0.85f;
		}
		if (kind == MobKind.VAMPIRE_BAT){
			return 0.6f;
		}
		return 1f;
	}

	/** 移动速度乘区（蟹水中 +100%；蛇·蛇行脱战3回合 +50%/+100%；寄居蟹·缩壳 ×0.5；DM-300·超频过载 ×0.5；默认 1）。 */
	public static float moveSpeedMultiplier( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == null){
			return 1f;
		}
		//寄居蟹·缩壳：移速 -50%（与其它乘区相乘；硬门槛在实现内）
		float shell = MobTalentFuncs.shellMoveSpeedMultiplier( hero );
		//DM-300·超频：速度效果结束后的移速 -50%（仅移动速度；硬门槛在实现内）
		shell *= MobTalentFuncs.overclockSlowMultiplier( hero );
		//黄金老鼠守卫·英勇号角：击杀后移速加成（硬门槛在实现内；无=1）
		shell *= MobTalentFuncs.heroicHornMoveMultiplier( hero );
		//黑暗骑士兽人·幽患之径：自身站在黑雾中的移速乘区（硬门槛在实现内；无=1）
		shell *= MobTalentFuncs.darkPathSpeedMultiplier( hero );
		//冰霜史莱姆·霜花之路：自身站在冰场格内时的移速乘区（硬门槛在实现内；无=1）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs.FrostField frostField =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs.FrostField.class );
		if (frostField != null){
			shell *= frostField.speedMultiplier( hero );
		}
		//开拓者机器人：常驻 +10% 移速；过载期间再 ×2（与其它乘区相乘）
		if (kind == MobKind.PIONEER_ROBOT){
			return 1.1f * (MobTalentFuncs.pioneerOverloaded( hero ) ? 2f : 1f) * shell;
		}
		//吸血蝙蝠：超音速飞行/后遗症移速乘区（非本形态=1）
		if (kind == MobKind.VAMPIRE_BAT){
			return MobTalentFuncs.vampireMoveMultiplier( hero ) * shell;
		}
		//蕴魔机器人·过载+2：过载期间 +50% 移速（硬门槛在实现内；无=1）
		if (kind == MobKind.MAGIC_ROBOT){
			return MobTalentFuncs.robotMoveMultiplier( hero ) * shell;
		}
		//蟹：水中移速 +100%
		if (kind == MobKind.CRAB
				&& Dungeon.level != null && hero.pos >= 0 && hero.pos < Dungeon.level.length()
				&& Dungeon.level.water[hero.pos]){
			return 2f * shell;
		}
		//巨钳螃蟹·水上极行：站在水上 +25%/+50%（硬门槛在实现内；无=1）
		float greatCrabWater = MobTalentFuncs.crabWaterSpeedMultiplier( hero );
		if (greatCrabWater != 1f){
			return greatCrabWater * shell;
		}
		//蛇·蛇行：脱战3回合后 +50%/+100%
		int move = MobTalentFuncs.levelOf( hero, MobTalent.SNAKE_MOVE );
		if (move > 0 && MobFormTracker.sinceCombatOf( hero ) >= 3){
			return (move >= 2 ? 2f : 1.5f) * shell;
		}
		//蝇群·快速飞行：脱战4/3回合后 +50%/+100%（硬门槛在实现内；无=1）
		float swarm = MobTalentFuncs.swarmFlightSpeedMultiplier( hero );
		if (swarm > 1f){
			return swarm * shell;
		}
		return shell;
	}

	/** 缩壳：是否处于缩壳状态（攻击封锁判定；非本挑战/非本形态恒 false）。 */
	public static boolean inShell( Hero hero ){
		return MobTalentFuncs.inShell( hero );
	}

	/** 防御加成掷点（Hero.drRoll 调用）：在基础防御掷点之外叠加 最小/最大 加成区间（寄居蟹被动/缩壳/强化外壳 + 鼠王·殉职狂暴防御）。 */
	public static int rollDrBonus( Hero hero ){
		int martyr = MobTalentFuncs.martyrDefenseBonus( hero );
		int pioneer = MobTalentFuncs.pioneerAdaptDefenseBonus( hero );
		int spiderMin = MobTalentFuncs.spiderWebDefenseMin( hero );
		int spiderMax = MobTalentFuncs.spiderWebDefenseMax( hero );
		int mn = MobTalentFuncs.heroDrMinBonus( hero ) + martyr + pioneer + spiderMin;
		int mx = Math.max( mn, MobTalentFuncs.heroDrMaxBonus( hero ) + martyr + pioneer + spiderMax );
		if (mn <= 0 && mx <= 0){
			return 0;
		}
		if (mx <= mn){
			return mn;
		}
		return com.watabou.utils.Random.NormalIntRange( mn, mx );
	}

	/** 最大防御加成（Hero.drMaxValue 调用；供"以防御上限为基准"的结算）。 */
	public static int maxDrBonus( Hero hero ){
		int martyr = MobTalentFuncs.martyrDefenseBonus( hero );
		int pioneer = MobTalentFuncs.pioneerAdaptDefenseBonus( hero );
		int spider = MobTalentFuncs.spiderWebDefenseMax( hero );
		int mn = MobTalentFuncs.heroDrMinBonus( hero ) + martyr + pioneer;
		int mx = MobTalentFuncs.heroDrMaxBonus( hero ) + martyr + pioneer + spider;
		return Math.max( mn, mx );
	}

	/** 魔抗加值（Char.damage 魔法结算调用；开拓者机器人·适应性 / 蕴魔机器人·禁魔石；其余形态=0）。 */
	public static int magicResistBonus( Hero hero ){
		return MobTalentFuncs.pioneerAdaptMagicResist( hero )
				+ MobTalentFuncs.magicStoneMagicResist( hero );
	}

	/** 攻速乘区（蛇·灵巧之蛇：每层 +10%/+12%，至多10层；粘咕/史莱姆王·愤怒：+15%/+25%；attackDelay ÷= 本值；默认 1）。 */
	public static float attackSpeedMultiplier( Hero hero ){
		float mult = 1f;
		int stacks = MobFormTracker.nimbleStacks( hero );
		int lv = MobTalentFuncs.levelOf( hero, MobTalent.SNAKE_NIMBLE );
		if (stacks > 0 && lv > 0){
			float per = (lv >= 2) ? 0.12f : 0.10f;
			mult = 1f + stacks * per;
		}
		//粘咕/史莱姆王·愤怒：血量低于50%期间攻速加成（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.angerAttackSpeedMultiplier( hero );
		//黄金老鼠守卫·英勇号角：击杀后攻速加成（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.heroicHornAttackMultiplier( hero );
		//鼠王·殉职狂暴：召唤物阵亡后按层数叠加攻速加成（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.martyrAttackSpeedMultiplier( hero );
		//矮人武僧·空手道+2：空手时攻速 +25%（2026-10-15）
		mult *= MobTalentFuncs.monkAttackSpeedMultiplier( hero );
		//开拓者机器人·过载：攻速 ×2（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.pioneerAttackSpeedMultiplier( hero );
		//吸血蝙蝠·音速攻击/后遗症攻速（硬门槛在实现内；无=1）
		mult *= MobTalentFuncs.vampireAttackSpeedMultiplier( hero );
		return mult;
	}

	/** 当前形态的“基础+等级成长”最大生命（不含额外加成）；未变形=0。 */
	public static int baseHpForLevel( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind == null || hero == null){
			return 0;
		}
		return kind.baseHp + (hero.lvl - 1) * (5 + kind.htGrowth);
	}

	/**
	 * 最终最大生命修正（Hero.updateHT 末尾调用）：
	 * 吸血蝙蝠“额外获得的最大生命值-20%”——只削减基础+等级成长之外的部分；
	 * 切到其它形态时本方法返回原值，扣除的生命自动返还。
	 */
	public static int adjustFinalHT( Hero hero, int ht, int baseHt ){
		if (hero == null || ht <= 0){
			return ht;
		}
		if (MobForm.currentKind( hero ) != MobKind.VAMPIRE_BAT || baseHt <= 0){
			return ht;
		}
		//已被其它效果压到基础值以下时不再改动（避免反向抬高最大生命）
		if (ht <= baseHt){
			return ht;
		}
		int extra = ht - baseHt;
		return Math.max( 1, baseHt + Math.round( extra * 0.8f ) );
	}

	// ———————— 被动挂钩（T12/T13；被 Hero.damage 调用） ————————

	/** 永久飞行（蝇群；由 MobFormTracker 每回合同步 hero.flying）。 */
	public static boolean permanentFlying( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		return kind != null && kind.flying;
	}

	/** 史莱姆形态·伤害软化：仅物理伤害，伤害 ≥5 时压缩为 4+(√(8(d-4)+1)-1)/2（与 Slime.damage 同式）。 */
	public static int softenDamage( Hero hero, int dmg, Object src ){
		if (dmg <= 0){
			return dmg;
		}
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.SLIME){
			return dmg;
		}
		//仅物理伤害会被软化：魔法/元素(DOT、饥饿等)按护甲破损同口径排除
		if (!BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		float scaled = dmg;
		if (scaled >= 5){
			scaled = 4 + (float)(Math.sqrt( 8 * (scaled - 4) + 1 ) - 1) / 2;
		}
		return (int)scaled;
	}

	/** 老鼠守卫形态·盾牌格挡（近战/投掷按盾池吸收；远程弹道减伤50%）。 */
	public static int guardShield( Hero hero, int dmg, Object src ){
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.RAT_GUARD && kind != MobKind.GOLD_RAT_GUARD){
			return dmg;
		}
		return MobFormTracker.guardAbsorb( hero, dmg, src );
	}

	/**
	 * 远程弹道伤害判定（沿用传奇天赋"弹射物屏障"既有口径）：
	 * 投掷物 / 法杖 / 陷阱 / 反魔法注册的魔法弹，或非相邻单位的攻击。
	 */
	public static boolean isRangedProjectile( Object src, Char target ){
		if (src instanceof MissileWeapon || src instanceof Wand || src instanceof Trap){
			return true;
		}
		if (src != null && AntiMagic.RESISTS.contains( src.getClass() )){
			return true;
		}
		if (src instanceof Char && target != null
				&& Dungeon.level != null && target.pos >= 0 && target.pos < Dungeon.level.length()){
			Char attacker = (Char) src;
			return attacker.pos >= 0 && attacker.pos < Dungeon.level.length()
					&& !Dungeon.level.adjacent( attacker.pos, target.pos );
		}
		return false;
	}

	// ———————— 冲突守护（T11；DESIGN §10） ————————

	/** 机械核心禁用：本挑战已锁定变形形态，与机器人变身互斥（挑战激活即禁用）。 */
	public static boolean blockMorphCore( Hero hero ){
		return MobForm.isActive();
	}

	/** 子职业禁用（天狗面具等；挑战激活即禁用）。 */
	public static boolean blockSubclass( Hero hero ){
		return MobForm.isActive();
	}

	/** 禁投掷：仅超巨型史莱姆（史莱姆王）形态禁用投掷武器；其余形态/非本挑战照常。 */
	public static boolean blockThrowing( Hero hero ){
		return MobForm.currentKind( hero ) == MobKind.SUPER_SLIME;
	}

	/**
	 * 是否为「哥布林」形态（2026-10-18 雪原哥布林三形态：投石/木棒/长矛）。
	 * 供新武器「木棒」的持有者特判使用：哥布林持有 → 力量需求 10 且最低伤害 +3。
	 * 非本挑战/未变形/非哥布林形态 → false（新武器退化为常规数值）。
	 */
	public static boolean isGoblinForm( Hero hero ){
		MobKind kind = MobForm.currentKind( hero );
		return kind == MobKind.SNOW_GOBLIN_SLING
				|| kind == MobKind.SNOW_GOBLIN_CLUB
				|| kind == MobKind.SNOW_GOBLIN_SPEAR;
	}

	/** 是否为冰霜史莱姆形态（2026-10-19 新形态；非本挑战/未变形 → false）。 */
	public static boolean isFrostSlimeForm( Hero hero ){
		return MobForm.currentKind( hero ) == MobKind.FROST_SLIME;
	}

	/** 是否为雪山大脚怪形态（2026-10-19 新形态；非本挑战/未变形 → false）。 */
	public static boolean isBigfootForm( Hero hero ){
		return MobForm.currentKind( hero ) == MobKind.SNOW_MOUNTAIN_BIGFOOT;
	}
}