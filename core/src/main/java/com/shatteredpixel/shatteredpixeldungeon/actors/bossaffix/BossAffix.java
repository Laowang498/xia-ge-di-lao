/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条定义表。
 * BOSS 在「词条挑战」模式下随机获得 3 条不重复的 BOSS 词条，效果见各枚举注释；
 * 词条随 BOSS 存档（存于 BossAffixBuff），并显示在其「查看描述」中。
 *
 * 文案键：bossaffix.<key>_name / bossaffix.<key>_desc（见 messages/misc）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;

import java.util.ArrayList;

public enum BossAffix {

	/** 适应：受到同类伤害时，后续同类伤害每次累加 -40%（换类归零）。 */
	ADAPT		(1, "adapt"),
	/** 愤怒：每损失 5% 生命值，自身造成伤害 +2%。 */
	RAGE		(2, "rage"),
	/** 召唤物增幅：BOSS 召唤的战斗单位 +100% 生命、+50% 攻击。 */
	SUMMON		(3, "summon"),
	/** 精英守卫：战斗开始时在 BOSS 旁边生成本层 2 个精英。 */
	ELITE_GUARD	(4, "elite_guard"),
	/** 更强的免疫：防御力翻倍。 */
	IMMUNE		(5, "immune"),
	/** 精准翻倍：命中率 ×2。 */
	ACCURACY	(6, "accuracy"),
	/** 真实刀刃：攻击伤害的 25% 转为真实伤害（无视护甲）。 */
	TRUE_BLADE	(7, "true_blade"),
	/** 泣血：攻击造成伤害后回复其 50%。 */
	LIFESTEAL	(8, "lifesteal"),
	/** 能量护盾：开局获最大生命 25% 的永续护盾；血量低于 50% 时，每次受伤按实际掉血值获护盾，持续 2 回合（刷新取高）。 */
	ENERGY_SHIELD	(9, "energy_shield"),
	/** 毒雾弥漫：免疫中毒；战斗开始后第 4 回合起每 10 回合在自身四周打碎毒药水（毒雾持续 6 回合；BOSS 死亡后 2 回合内消散，见 BossToxicGas）。 */
	POISON_FOG	(10, "poison_fog"),
	/** 陷阱大师：战斗开始时在所在房间的可放置地面铺满陷阱；自身不会触发陷阱。 */
	TRAP_MASTER	(11, "trap_master"),
	/** 镜像分裂：血量低于 50% 时生成 1 个继承 50% 属性的镜像（最后一次Boss由巨手触发，详见说明）。 */
	MIRROR_SPLIT	(12, "mirror_split"),
	/** 水银：战斗开始后的前 20 回合内免疫大部分负面效果（含诅咒/中毒/流血/眩晕等，命中免疫飘"免疫"；死亡笔记/灵魂束缚不可免除）。 */
	QUICKSILVER	(13, "quicksilver"),
	/** 落石：每 8 回合标记玩家所在的一排空格（每第 3 次为一排+左右两列），下回合降下落石造成 20~40 物理（命中 50）。 */
	ROCKFALL	(14, "rockfall"),
	/** 增援：战斗第 8 回合起在房间四角刷新本层随机怪物（12% 精英），之后每 8 回合一波；总波数 = BOSS 当前阶段数（一阶段 1 波、二阶段 2 波，血量口径）。无掉落，BOSS 死亡后全部死亡。不会出现在古神身上。 */
	REINFORCEMENT	(15, "reinforcement");

	private final int id;
	private final String key;

	BossAffix(int id, String key){
		this.id = id;
		this.key = key;
	}

	public int id(){
		return id;
	}

	public String key(){
		return key;
	}

	/** 词条显示名。 */
	public String displayName(){
		return Messages.get("bossaffix." + key + "_name");
	}

	/** 词条效果说明（显示在 BOSS 描述中）。 */
	public String desc(){
		return Messages.get("bossaffix." + key + "_desc");
	}

	private static final BossAffix[] BY_ID;
	static {
		BossAffix[] all = values();
		int max = 0;
		for (BossAffix a : all) max = Math.max(max, a.id);
		BY_ID = new BossAffix[max + 1];
		for (BossAffix a : all) BY_ID[a.id] = a;
	}

	/** 按编号取词条（非法编号返回 null）。 */
	public static BossAffix byId(int id){
		if (id < 0 || id >= BY_ID.length) return null;
		return BY_ID[id];
	}

	/** 随机取 3 条不重复词条，返回 id 数组（词条池固定 15 条，必然可满 3 条）。 */
	public static int[] random3(){
		return random3( java.util.Collections.<Integer>emptyList() );
	}

	/**
	 * 随机取 3 条不重复词条，并排除给定集合中的词条 id（null / 空集合 = 不排除）。
	 * 逐 BOSS 的排除规则可能有 1 条以上（如矮人王排能量护盾、古神排增援、终结机器人排陷阱大师），故用集合而非单个 id。
	 */
	public static int[] random3( java.util.Collection<Integer> excludeIds ){
		ArrayList<Integer> ids = new ArrayList<>();
		for (BossAffix a : values()) {
			if (excludeIds != null && excludeIds.contains( a.id )) continue;
			ids.add( a.id );
		}
		Random.shuffle( ids );
		return new int[]{ ids.get( 0 ), ids.get( 1 ), ids.get( 2 ) };
	}
}
