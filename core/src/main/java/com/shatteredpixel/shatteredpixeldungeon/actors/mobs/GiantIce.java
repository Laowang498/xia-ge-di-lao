/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨冰（GiantIce）—— 雪原章节特殊事件房「巨冰房」中心的 4×4 巨型冰块。
 *
 * 玩家口径（2026-10-18，已批准）：
 *  - 一整块 4×4，**合计 150 血**（16 个 1×1 冰格单元拼成，共用同一血池）；
 *  - 每格携带 1 件物品（透过半透明冰壳可见），其中随机 1 格携带宝箱（碎裂瞬间才掉落）；
 *  - 首次受击起 **30 回合**倒计时（不重置），满则"彻底冻住"：免疫一切非火焰/非爆炸伤害；
 *  - 火焰与爆炸伤害**恒定 −50%**：炸弹对冰块固定 150 → 对巨冰 75/炸 → **两个炸弹正好炸开**；火焰 20 → 10；
 *  - 其余伤害沿用冰块口径（爪1/拳套·空手3/剑5/斧10/投掷5/法杖15/其他4）。
 *
 * 为什么是"16 格共用血池"而不是单一实体：
 *  见 CONSENSUS/DESIGN——SPD 的 Char 只占一个格子，跨格实体需要改通行数组并自定义精灵绘制偏移，
 *  炸弹判定/索敌边界情况更易出 bug；而"16 格同步血池"与现有 IceBlock/IceBlockSprite 完全同构。
 *
 * 关键实现点：
 *  - 血池同步：任一格受击走正常 Char.damage（飘字出现在**受击格**），未碎则把同一数值写给其余 15 格；
 *  - 整块同碎：血池 ≤0 时受击格先 die()，die() 内显式对其余格调用 die()，杜绝"HP=0 但仍存活"的僵尸格；
 *  - 宝箱后置：生成期**不**放宝箱堆。Hero.actOpenChest 允许 distance(pos,heap)<=1 开箱，
 *    若生成期就放，玩家站环道即可隔冰开箱 → 必须等碎裂瞬间再 drop。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SnowChest;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantIceSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GiantIce extends IceBlock {

	/**
	 * 血池上限（16 格共用同一数值）。150 = 原设计口径（2026-11-05 修复：代码曾误为 40，
	 * 与本类注释及炸弹平衡"炸弹150→−50%=75，两颗正好炸开"不一致）。
	 * 效果：单发对冰块固定伤害 ≥7 的手段（法杖15/斧10/火焰10/炸弹75）可打碎；
	 * ≤7（剑5/投掷5/其他4/爪1/拳套3）在 30 回合冻结倒计时内打不完 150 血。
	 * 火焰与爆炸照样可摧毁（−50% 恒定减免，免冻结免疫）。
	 */
	public static final int POOL_HP = 150;

	/** 本格在 4×4 中的序号（0~15，行优先），供精灵取 64×64 贴图的对应象限帧。 */
	private int cellIndex = 0;

	/** 本格是否携带宝箱（碎裂瞬间才掉落）。 */
	private boolean hasChest = false;

	/** 该宝箱是否为水晶宝箱（生成期 1% 判定）。 */
	private boolean crystalChest = false;

	/**
	 * 碎裂重入保护（transient，不入档）：
	 * 本格 once 进入 die() 的碎裂流程后置 true；breakSiblings 跳过 dying 的格子，
	 * 杜绝 "A.die → B.die → A.die → …" 的 16 格互调无限递归（StackOverflowError）。
	 */
	private transient boolean dying = false;

	{
		spriteClass = GiantIceSprite.class;
		HP = HT = POOL_HP;
	}

	private static final String CELL_INDEX    = "cell_index";
	private static final String HAS_CHEST     = "has_chest";
	private static final String CRYSTAL_CHEST = "crystal_chest";

	public int cellIndex() {
		return cellIndex;
	}

	/**
	 * 生成入口：指定象限序号、内容物、是否携带宝箱。
	 * 内容物直接落到 IceBlock 的"生成期已确定内容"字段，使冰壳外观能显示该物品（同 IceBlock.withContents）。
	 */
	public static GiantIce create( int cellIndex, Item loot, boolean hasChest, boolean crystalChest ) {
		GiantIce ice = new GiantIce();
		ice.cellIndex = cellIndex;
		ice.forcedItem = loot;
		ice.content = loot;
		ice.dewCount = 1;
		ice.contentDetermined = true;
		ice.hasChest = hasChest;
		ice.crystalChest = crystalChest;
		return ice;
	}

	//===== 受击：火/爆 −50%、冻住后免疫非火/爆、16 格共用同一 150 血池 =====

	@Override
	public void damage( int dmg, Object src ) {
		//"受到攻击后"开始倒计时：任意一次受击都触发（幂等，已开始则不重置）
		SnowfieldLevel.startGiantIceCountdown();

		int applied = mapDamage( dmg, src );
		if (applied <= 0) {
			//彻底冻住后免疫非火焰/爆炸伤害：不扣血，仅在受击格飘字提示
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( GiantIce.class, "immune" ) );
			}
			return;
		}

		super.damage( applied, src );     // → IceBlock.damage → applyFixedDamage → Char.damage（飘字在受击格）
		if (isAlive()) {
			syncOthers( HP );             // 未碎 → 把同一血池值写给其余 15 格
		}
	}

	/**
	 * 伤害映射（巨冰口径）：
	 *  - 火焰 / 爆炸：恒定 −50%（炸弹 150 → 75，火焰 20 → 10）；
	 *  - 彻底冻住后且非火焰/爆炸：0（完全免疫）；
	 *  - 其余：沿用冰块固定扣血表。
	 * 注意：本方法只依赖 src，不依赖传入 dmg，因此被 IceBlock.damage 二次调用时结果一致（幂等）。
	 */
	@Override
	protected int mapDamage( int dmg, Object src ) {
		int base = fixedDamage( src );
		if (isFireOrExplosion( src )) {
			return Math.max( 1, Math.round( base * 0.5f ) );
		}
		if (SnowfieldLevel.giantIceFrozen()) {
			return 0;
		}
		return base;
	}

	/** 火焰/爆炸来源名单（与 IceBlock.fixedDamage 的火焰名单同口径，另加炸弹本体）。 */
	private static boolean isFireOrExplosion( Object src ) {
		return src instanceof Bomb
				|| src instanceof Burning
				|| src instanceof ElementalStoneFuncs.FireDamage
				|| src instanceof WandOfFireblast;
	}

	/** 把血池值同步给所有巨冰格（含本格），保证"打任意一格都扣同一个池"。 */
	private void syncOthers( int hp ) {
		if (hp < 0) hp = 0;
		if (Dungeon.level == null) return;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof GiantIce) {
				m.HP = hp;
			}
		}
	}

	//===== 计时：每回合推进（同帧去重交给 SnowfieldLevel） =====

	@Override
	public boolean act() {
		SnowfieldLevel.tickGiantIceTicker();
		return super.act();
	}

	//===== 碎裂：整块同碎 + 本格宝箱 =====

	@Override
	public void die( Object cause ) {
		//重入保护：本格已被别的格拉进碎裂流程 / 已被二次调用 → 只完成本体结算，不再向外扩散
		if (dying) {
			super.die( cause );
			return;
		}
		dying = true;                //先标记，再扩散；使 breakSiblings 不会再回捞本格
		breakSiblings( cause );      //先把其余 15 格一并打碎（各自掉各自的内容物）
		super.die( cause );          //再走冰块标准死亡：掉本格内容物 + 破冰音效 + 移除
		if (hasChest && Dungeon.level != null && pos >= 0) {
			dropChest();
		}
	}

	/**
	 * 把其余巨冰格一并打碎。
	 * 先在 mobs 列表上做**快照**再逐个 die()，避免 die() 过程中改动 mobs 引发并发修改异常；
	 * 且只挑选"未在碎裂流程中（!dying）"的格子 —— 这是杜绝 16 格互调递归的关键（见 dying 字段）。
	 */
	private void breakSiblings( Object cause ) {
		if (Dungeon.level == null) return;
		ArrayList<Mob> others = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m != this && m instanceof GiantIce) {
				GiantIce g = (GiantIce) m;
				if (!g.dying && m.isAlive()) {
					others.add( m );
				}
			}
		}
		for (Mob m : others) {
			m.die( cause );          //其 die() 入口会先置 dying=true，从而不会被后续回捞
		}
	}

	/**
	 * 掉落宝箱：只在**碎裂瞬间**产生宝箱堆（普通宝箱；生成期 1% 判定的水晶宝箱则用 CRYSTAL_CHEST）。
	 * 依据见类注释"宝箱后置"。
	 */
	private void dropChest() {
		// 生成期 1% 判定的水晶宝箱优先；非水晶时 50% 替换为雪宝箱
		//（雪宝箱 = 普通宝箱内容 + 额外 3% 冰霜法典 / 10% 雪球 1~5；仓库入口唯一，雪人事件房复用）
		if (crystalChest) {
			Heap heap = Dungeon.level.drop( Generator.random(), pos );
			heap.type = Heap.Type.CRYSTAL_CHEST;
			Dungeon.level.drop( new Gold( Random.IntRange( 80, 160 ) ), pos );   // 并入同一堆
			if (heap.sprite != null) {
				heap.sprite.drop( pos );
			}
		} else if (Random.Float() < 0.5f) {
			SnowChest.drop( pos );
		} else {
			Heap heap = Dungeon.level.drop( Generator.random(), pos );
			heap.type = Heap.Type.CHEST;
			Dungeon.level.drop( new Gold( Random.IntRange( 80, 160 ) ), pos );   // 并入同一堆
			if (heap.sprite != null) {
				heap.sprite.drop( pos );
			}
		}
	}

	//===== 存档 =====

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CELL_INDEX, cellIndex );
		bundle.put( HAS_CHEST, hasChest );
		bundle.put( CRYSTAL_CHEST, crystalChest );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺键 → 保持默认（0 / false / false）
		if (bundle.contains( CELL_INDEX ))   cellIndex = bundle.getInt( CELL_INDEX );
		if (bundle.contains( HAS_CHEST ))    hasChest = bundle.getBoolean( HAS_CHEST );
		if (bundle.contains( CRYSTAL_CHEST )) crystalChest = bundle.getBoolean( CRYSTAL_CHEST );
	}
}
