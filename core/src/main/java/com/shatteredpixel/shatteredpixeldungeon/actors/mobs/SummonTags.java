/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 「召唤怪物」判定中枢（SummonTags）—— 内部口径，不在任何 UI / 图鉴 / 描述里显示。
 * 玩家口径 2026-10-10：传奇天赋「心之钢」对召唤怪物不生效 —— 击杀召唤怪物不叠层。
 *
 * ============ 定义清单（哪些算「召唤怪物」）============
 * ① 现有信号（属性 / 标记 buff，生成时由各召唤方自行挂上）：
 *    · Property.BOSS_MINION：古神（Yog-Dzewa）幼虫/教徒/眼/蝎系、矮人王全部召唤物、Pylon
 *    · SummonTimeout        ：古神词条模式周期召唤（存在 40 回合自动消失那类）
 *    · BossSummonBoost      ：词条「召唤物增幅」覆盖的被召唤单位
 *    · BossMirrorBuff       ：词条「镜像分裂」的镜像复制体（BossAffixFuncs.isMirror）
 *    · MagisterSummonMark   ：矮人魔导师召唤的元素援军（火/冰/电元素）
 *    · SnakeIllusionTimer   ：蛇王受击召唤的幻象蛇（Snake 本体是自然怪，靠此 buff 区分）
 *    · SummonedMark         ：本工程通用隐藏标记 —— 挂在没有上述现成信号的召唤生成点：
 *                             召唤陷阱 SummoningTrap / 扭曲陷阱 DistortionTrap /
 *                             守护陷阱 GuardianTrap 生成的守护者 /
 *                             超巨型史莱姆 2 格内召唤的史莱姆与更强模式分裂的巨大史莱姆 /
 *                             词条挑战·精英守卫（BossAffixFuncs.spawnEliteGuards）/
 *                             古神词条模式「25% 血量·四角召唤」的稀有怪（YogDzewa.tryQuarterSummon）
 * ② 专有召唤类（只会由召唤/战斗生成、关卡自然刷怪不会出现）：
 *    · YogFist 全系（古神巨手，仓库里就叫 fistSummons；不是 BOSS_MINION，另列）
 *    · Necromancer.NecroSkeleton（敌方死灵法师召唤的骷髅）
 *    · QueenZombie / BoomZombie（亡灵女王四角僵尸 / Boom 僵尸）
 *    · StorySkeleton（天狗剧情·正义小队亡灵术士召唤的骷髅）
 *    · VaultGuardPhantom / ChaosElementalVault（库房哨兵战斗中生成的幻影矛 / 混沌元素球）
 *    · CorpseDust.DustWraith（尸尘生成的幽魂；福星系统口径 2026-10-16 明确算召唤物）
 *
 * ③ 2026-10-18「补全召唤物名单」：给以下**生成的是普通类**（按类名一刀切会误伤自然刷怪）的落点
 *    统一补挂通用隐藏标记 SummonedMark —— 见 markSummoned(Char)，调用点写在各自的生成处：
 *    · 巨人僵尸 GiantZombie 扔出的 Zombie
 *    · 幽灵亡灵法师 SpectralNecromancer 召唤的 Wraith
 *    · 雪原千足虫 SnowCentipede 的分身节
 *    · 食尸鬼 Ghoul 的子体
 *    · 普通巨型史莱姆 GiantSlime 的分裂体、火焰史莱姆 FlameSlime 死亡分裂出的史莱姆
 *    · 蜂群 Swarm 的分裂体、拟态 MimicDoppel 分身
 *    · 恶魔生成器 DemonSpawner 生成的裂魔、时间领主 TimeLord 的四维镜像
 *    · 疯狂炸弹人 RZBBoss 的电元素 / 炸弹小人、矮人王 DwarfKing 反射召唤的援军
 *    （本就自带现成信号的**不重复挂**：猎头蟹 HeadCrab 的古神幼虫继承 YogDzewa.Larva 的 BOSS_MINION；
 *      蛇王 SnakeKing 的幻象蛇挂 SnakeIllusionTimer。）
 *
 * ============ 明确「不算」（照常叠层）============
 * 关卡自然刷怪与击杀补刷、BOSS 本体、观察者模式放的怪、花园/事件跟随单位、NPC/中立/友方单位。
 * （友方召唤物无需在此排除：心之钢的击杀入口 onHeroAlignedKill 只统计 ENEMY 阵营。）
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagisterSummonMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnakeIllusionTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimeout;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossMirrorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossSummonBoost;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;

public final class SummonTags {

	private SummonTags(){
		//工具类：禁止实例化
	}

	/** 标记类 buff 清单（挂在召唤物实例上）。 */
	private static final Class<?>[] MARK_BUFFS = new Class<?>[]{
			SummonTimeout.class,        //古神词条周期召唤
			BossSummonBoost.class,      //词条「召唤物增幅」覆盖的召唤物
			BossMirrorBuff.class,       //词条「镜像分裂」的镜像
			MagisterSummonMark.class,   //矮人魔导师元素援军
			SnakeIllusionTimer.class,   //蛇王幻象
			SummonedMark.class,         //通用隐藏标记（陷阱/BOSS召唤/词条精英守卫/超巨史莱姆等）
	};

	/** 专有召唤类清单（关卡自然刷怪不会出现）。 */
	private static final Class<?>[] SUMMON_CLASSES = new Class<?>[]{
			YogFist.class,                    //古神巨手全系
			Necromancer.NecroSkeleton.class,  //敌方死灵法师的骷髅
			QueenZombie.class,                //亡灵女王四角僵尸
			BoomZombie.class,                 //亡灵女王 Boom 僵尸
			StorySkeleton.class,              //天狗剧情小队召唤的骷髅
			VaultGuardPhantom.class,          //库房哨兵幻影矛
			ChaosElementalVault.class,        //库房哨兵混沌元素球
			CorpseDust.DustWraith.class,      //尸尘生成的幽魂（福星系统口径：算召唤物，击杀不叠层）
	};

	/**
	 * 这个单位是不是「召唤怪物」（心之钢：击杀不叠层）。
	 * 只做纯判定，不改变任何其它行为；非召唤物返回 false（照常叠层）。
	 */
	public static boolean isSummoned(Char ch){
		if (ch == null) return false;
		//① 属性与标记 buff（写法照抄 SummonRingFuncs.isSummon：遍历实例 buff 逐类比对）
		if (Char.hasProp(ch, Char.Property.BOSS_MINION)) return true;
		for (Buff b : ch.buffs()){
			for (Class<?> cls : MARK_BUFFS){
				if (cls.isInstance(b)) return true;
			}
		}
		//② 专有召唤类
		for (Class<?> cls : SUMMON_CLASSES){
			if (cls.isInstance(ch)) return true;
		}
		return false;
	}

	/**
	 * 给「运行期被召唤/生成出来的怪物」补挂通用隐藏标记 SummonedMark。
	 * 适用于**生成的是普通类**（关卡自然刷怪也会出现）的召唤落点 —— 按类名一刀切会误伤自然刷怪，
	 * 只有把标记挂在实例上才精确。生成处调用一次即可；带本标记的单位在 isSummoned() 里返回 true。
	 *
	 * 消费者：心之钢/福星叠层（击杀召唤物不叠层）、混沌地牢（召唤物不掉落任何物品）。
	 * 不重复挂：本身已带 BOSS_MINION / SummonTimeout / BossSummonBoost / MagisterSummonMark /
	 * SnakeIllusionTimer 等现成信号的单位无需调用本方法（调了也无害）。
	 */
	public static void markSummoned(Char ch){
		if (ch == null) return;
		if (ch.buff(SummonedMark.class) != null) return;
		Buff.affect(ch, SummonedMark.class);
	}
}