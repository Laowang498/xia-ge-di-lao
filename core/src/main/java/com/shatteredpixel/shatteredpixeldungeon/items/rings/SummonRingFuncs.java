/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 召唤物戒指效果中枢（SummonRingFuncs）：
 * - 召唤物识别（战斗型召唤物白名单口径，见 isSummon）；
 * - 攻击增幅钩子（Char.attack / PetSlime 跳砸调用；先于护甲结算）；
 * - 生命光环与脱战恢复的挂载管理（生成时附着 / 装备切换时扫描 / 读档兜底）。
 * 说明：召唤物本体生命同步由 SummonRingBoost 每回合自愈，这里只负责"何时挂上/摘下"。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnakeIllusionTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonRingBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventAllyMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SiegeAllyMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;

public final class SummonRingFuncs {

	private SummonRingFuncs(){
		//工具类：禁止实例化
	}

	/**
	 * 是否为"战斗型召唤物"（召唤物戒指作用范围；已获用户裁决）。
	 * 纳入：指挥型召唤（宠物史莱姆/雅克布/玫瑰幽魂/猎鹰/暗影分身/狂热分身/力量之众盟友）、
	 *       围攻与协助友军、蛇王幻象、召唤标记白名单（亡灵召唤/精灵召唤/森伴/召唤元素）。
	 * 排除：镜影/棱影、羊、被转化敌人（Corruption/Enthralled）、任务NPC、变身老鼠。
	 */
	public static boolean isSummon(Char ch){
		if (ch == null || !ch.isAlive()) return false;
		if (ch == Dungeon.hero || ch.alignment != Char.Alignment.ALLY) return false;
		//哨卫法杖的哨卫（Wand / WardSentry）不是战斗型召唤物：不吃召唤物增幅 / 召唤物戒指
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward) return false;
		//腐莓触手：词条「藤蔓打击」(52) 召唤的战斗型召唤物（机制 M7，受召唤物增幅）
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril) return true;
		//炸弹工厂·炸弹小人：普攻召唤的战斗型召唤物（受召唤物增幅 / 召唤物戒指）
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BombMinion) return true;
		//永野一夏彩蛋·友方前女友：复用 DirectableAlly 跨层跟随，但**不算召唤物**（不吃召唤物增幅/戒指）。
		//注意：本判定必须排在下面的 DirectableAlly 分支之前。
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriendAlly) return false;
		//变怪物挑战·蝇群分裂体：复用 DirectableAlly 跟随，但**不算召唤物**（不吃召唤物增幅/戒指）。
		//注意：本判定同样必须排在下面的 DirectableAlly 分支之前。
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobSwarmClone) return false;
		if (ch instanceof DirectableAlly) return true;
		//事件跟随单位（成就「精灵救世主」奖励）虽继承 SiegeAllyMob，但**不算召唤物**（不吃召唤物增幅/戒指）
		if (ch instanceof EventAllyMob) return false;
		if (ch instanceof SiegeAllyMob) return true;
		//亡灵灯笼·亡灵召唤：召唤物（攻击增幅走 Char.attack 钩子，生命光环由 onSummonSpawned 挂载）
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LanternSummon) return true;
		if (ch.buff(SnakeIllusionTimer.class) != null) return true;
		for (Buff b : ch.buffs()){
			if (b.getClass() == NecromancerAlly.class
					|| b.getClass() == ElementalGuardAlly.class
					|| b.getClass() == ElfTalentFuncs.ForestCompanionAlly.class
					|| b.getClass() == SummonElemental.InvisAlly.class){
				return true;
			}
		}
		return false;
	}

	/** 召唤物是否处于"脱战"（无索敌目标/目标已死）。 */
	public static boolean isOutOfCombat(Char ch){
		if (!(ch instanceof Mob)) return true;
		Char enemy = ((Mob) ch).enemyTarget();
		return enemy == null || !enemy.isAlive();
	}

	/**
	 * 召唤物攻击增幅（倍率乘算；同时提升最小/最大伤害 —— 在伤害 roll 后、护甲结算前调用）。
	 * 增幅来源统一调取（召唤物戒指 + 词条"召唤物增幅" + 石巨人玩偶平攻击）；非召唤物 / 无任何增幅 / 伤害非正 → 原样返回。
	 */
	public static float applyAttackBonus(Char attacker, float dmg){
		if (dmg <= 0f) return dmg;
		if (!isSummon(attacker)) return dmg;
		int flat = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll.summonAttackBonus();
		float mult = SummonRing.attackAmplification();
		//强化石·战士×狂战士「愤怒」：召唤物伤害增幅（3%/层，封顶15%）
		mult *= com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
				.summonAmp( Dungeon.hero );
		if (flat == 0 && mult == 1f) return dmg;
		return (dmg + flat) * mult;
	}

	/** 是否存在任意召唤物增幅来源（戒指佩戴 / 词条召唤物增幅 / 石巨人玩偶平生命）。 */
	public static boolean boostActive(){
		return SummonRing.isWorn()
				|| com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.summonBoost() > 0f
				|| com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll.summonHpBonus() > 0;
	}

	/** 新召唤物生成时（GameScene.add / 读档恢复）：有任一增幅来源则挂上生命光环与脱战恢复。 */
	public static void onSummonSpawned(Char ch){
		if (ch == null) return;
		if (!boostActive()) return;
		if (!isSummon(ch)) return;
		Buff.affect(ch, SummonRingBoost.class);
	}

	/** 戒指装备/卸下时：为现有召唤物附着或解除光环（SummonRing.Summon 的 attach/detach 调用）。 */
	public static void onRingToggled(){
		if (Dungeon.level == null || Dungeon.hero == null) return;
		boolean worn = boostActive();
		for (Char ch : Actor.chars()){
			if (!isSummon(ch)) continue;
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant) {
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant) ch).refreshReassemblyPermission();
			}
			if (worn){
				Buff.affect(ch, SummonRingBoost.class);
			} else {
				SummonRingBoost b = ch.buff(SummonRingBoost.class);
				if (b != null) b.detach();   // detach 内会先还原生命加成
			}
		}
	}
}