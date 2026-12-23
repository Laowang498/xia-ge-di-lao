/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·装甲主动技【混沌爆发】T4 天赋效果集合：
 * - 魔法屏障 EF_BURST_SHIELD：元素反应触发时获得可叠加护盾（持续5回合，之后每回合衰减）；
 * - 魔抗削弱 EF_BURST_PIERCE：敌人每有一个负面状态，其受到的魔法伤害提升（Char.damage 钩子）；
 * - 魔液强化 EF_BURST_POTION：饮用（不含投掷）药水获得的增益 BUFF 时长增加（Potion.drink 钩子）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.elf;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;

import java.util.ArrayList;

public class ElfArmorFuncs {

	private ElfArmorFuncs(){
		//工具类：禁止实例化
	}

	private static boolean isElf( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ELEMENTAL_ELF;
	}

	// ==================================================================
	// T4 混沌爆发·天赋1：魔法屏障（元素反应触发 → 可叠加护盾）
	// ==================================================================

	/**
	 * 元素反应触发时调用（蒸发/金伐木/水奶守卫/金赋守卫命中）。
	 * 护盾值 2/3/4/5，持续5回合；5回合后进入衰减期，每回合衰减 2/3/4/5 点。
	 */
	public static void onElementReaction( Hero hero ) {

		if (!isElf( hero )) return;

		int pts = hero.pointsInTalent( Talent.EF_BURST_SHIELD );
		if (pts <= 0) return;

		int amount = 2 + (pts - 1);	//2/3/4/5

		ArmorShieldBuff shield = Buff.affect( hero, ArmorShieldBuff.class );
		if (shield != null && shield.target == hero){
			shield.addBlock( amount, true, 5f, amount );
		}
	}

	// ==================================================================
	// T4 混沌爆发·天赋2：魔抗削弱（敌人每有一个负面状态 → 受到的魔法伤害提升）
	// ==================================================================

	/**
	 * 英雄对敌魔法伤害统一钩子（Char.damage 在魔法装备增幅后调用）。
	 * 口径与珠光护手/戒指一致（MagicBoostFuncs.isHeroMagicDamage）；
	 * 每 1 个负面状态 +4%/6%/8%/10%（乘算），无负面状态/非法术伤害时原样返回。
	 */
	public static int onMagicVulnerability( Char victim, int dmg, Object src ) {

		if (dmg <= 0 || victim == null) return dmg;
		if (victim.alignment != Char.Alignment.ENEMY) return dmg;

		Hero hero = Dungeon.hero;
		if (!isElf( hero )) return dmg;

		int pts = hero.pointsInTalent( Talent.EF_BURST_PIERCE );
		if (pts <= 0) return dmg;

		if (!MagicBoostFuncs.isHeroMagicDamage( src )) return dmg;

		int debuffs = 0;
		for (Buff b : victim.buffs()){
			if (b != null && b.type == Buff.buffType.NEGATIVE) debuffs++;
		}
		if (debuffs <= 0) return dmg;

		float per = pts >= 4 ? 0.10f : pts == 3 ? 0.08f : pts == 2 ? 0.06f : 0.04f;
		return Math.max( 0, Math.round( dmg * (1f + per * debuffs) ) );
	}

	// ==================================================================
	// T4 混沌爆发·天赋3：魔液强化（饮用药水获得的增益 BUFF 时长增加）
	// ==================================================================

	/** 饮用前记录已有 buff；未点天赋/非元素精灵 → 返回 null（调用方原样传入 onPotionDrunk）。 */
	public static ArrayList<Buff> preDrinkBuffs( Hero hero ) {

		if (!isElf( hero )) return null;
		if (hero.pointsInTalent( Talent.EF_BURST_POTION ) <= 0) return null;

		return new ArrayList<>( hero.buffs() );
	}

	@SuppressWarnings({"unchecked"})
	/**
	 * 本次饮用新增的正向 FlavourBuff 时长延长 20%/50%/80%/110%。
	 * 与「药水狂欢」同口径：先除自身抗性抵消 prolong 内部乘法，延长量恰为新 BUFF 当前时长的对应比例。
	 */
	public static void onPotionDrunk( Hero hero, ArrayList<Buff> preBuffs ) {

		if (!isElf( hero ) || preBuffs == null) return;

		int pts = hero.pointsInTalent( Talent.EF_BURST_POTION );
		if (pts <= 0) return;

		float ratio = pts >= 4 ? 1.1f : pts == 3 ? 0.8f : pts == 2 ? 0.5f : 0.2f;

		for (Buff b : hero.buffs()){
			if (b == null || preBuffs.contains( b )) continue;
			if (!(b instanceof FlavourBuff)) continue;
			if (b.type != Buff.buffType.POSITIVE) continue;
			if (b.cooldown() <= 0f) continue;

			float resist = hero.resist( b.getClass() );
			resist = resist <= 0 ? 1f : resist;
			Buff.prolong( hero, (Class<? extends FlavourBuff>) b.getClass(), (ratio * b.cooldown()) / resist );
		}
	}
}