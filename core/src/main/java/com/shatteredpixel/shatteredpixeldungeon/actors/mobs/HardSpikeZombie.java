/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 硬甲尖刺僵尸（HardSpikeZombie）：破败城市中经特化的重甲尖刺僵尸。
 * - 属性：生命70、防御2~11、命中13、闪避12、攻击3~16、经验5、移速1、不死。
 * - 特性1 尖刺反伤：每次受到来自1格的近战伤害时，反弹该次实际伤害的一定比例
 *   （反弹为物理伤害，先经攻击者护甲 DR 减免）。基础70%，原地未移动≥1回合后升为100%。
 *   按「单次伤害」结算：那一击打死它，也照该次伤害值反弹（不受剩余血量限制）。
 *   无尽模式：每层无尽层数 +10%（比例可超 100%）。
 * - 特性2 站桩强化：连续未移动回合数 stillTurns 累积（睡眠不计数，移动即归零）。
 *   未移动≥1回合起防御改为 5~12（替代基础2~11，移动后换回）；
 *   同时反伤比例由 70% 提升至 100%。
 * - 掉落：15%概率掉落 2~3阶、0~2级、携带荆棘刻印的随机护甲（不诅咒）。
 * 帧布局：0-3 待机 4-7 拖步 8-11 攻击 12-15 死亡（见 HardSpikeZombieSprite）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HardSpikeZombieSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class HardSpikeZombie extends NaturalZombie {

	{
		spriteClass = HardSpikeZombieSprite.class;

		HP = HT = 70;
		defenseSkill = 12;

		EXP = 5;
		maxLvl = 10;

		lootChance = 0.15f;

		properties.add( Property.UNDEAD );
	}

	//连续未移动回合数（站桩强化；随存档持久化）
	private int stillTurns = 0;

	//瞬态：本次 damage() 是否由"相邻近战"引发（不入存档，跨回合清空）
	private transient Char pendingMeleeAttacker = null;

	private static final String STILL_TURNS = "stillTurns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STILL_TURNS, stillTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stillTurns = bundle.getInt( STILL_TURNS );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 16 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 13;
	}

	/**
	 * 防御力：移动后为基础 2~11；站桩（未移动≥1回合）改为 5~12（特性2，替代式）。
	 * 纯读取 stillTurns，无副作用（drRoll 会被查看属性面板等只读调用）。
	 */
	@Override
	public int drRoll() {
		if (chessUnit != null) {
			int dr = super.drRoll();
			if (stillTurns >= 1) {
				int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
				int min = star >= 3 ? 4 : star == 2 ? 2 : 1;
				int max = star >= 3 ? 7 : star == 2 ? 4 : 2;
				dr += Random.NormalIntRange( min, max );
			}
			return dr;
		}
		return super.drRoll() + (stillTurns >= 1
				? Random.NormalIntRange( 5, 12 )
				: Random.NormalIntRange( 2, 11 ));
	}

	/**
	 * 尖刺反伤比例：基础70%；原地未移动≥1回合（stillTurns≥1）后升为100%。
	 * 地牢之奕（2026-12-10）：按 1/2/3 星成长为 移动 50%/75%/100%、站桩 75%/100%/130%。
	 * 无尽模式（玩家口径 2026-11-01）：每层无尽层数再 +10%（叠在当前生效值上，站桩始终比移动高 30%）。
	 */
	private float thornsRatio() {
		if (chessUnit != null) {
			int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
			if (stillTurns >= 1) {
				return star >= 3 ? 1.30f : star == 2 ? 1.00f : 0.75f;
			}
			return star >= 3 ? 1.00f : star == 2 ? 0.75f : 0.50f;
		}
		float ratio = stillTurns >= 1 ? 1.0f : 0.7f;
		if (Dungeon.endless) ratio += 0.1f * Dungeon.endlessLoops;
		return ratio;
	}

	@Override
	protected boolean act() {
		int startPos = pos;
		pendingMeleeAttacker = null; //清空瞬态标记，防止跨回合误用

		boolean result = super.act();

		if (pos != startPos) {
			stillTurns = 0;                 //移动即归零
		} else if (buff( Sleep.class ) == null) {
			stillTurns++;                   //未移动则累积（睡眠状态不计入）
		}
		return result;
	}

	//近战判定：defenseProc 仅由 Char.attack()（近战/投掷流程）调用
	@Override
	public int defenseProc( Char enemy, int damage ) {
		pendingMeleeAttacker = isValidMeleeAttacker( enemy ) ? enemy : null;
		return super.defenseProc( enemy, damage );
	}

	/**
	 * 反伤入口：damage() 收到的是已经过本怪护甲减免后的"实际伤害"（需求口径）。
	 * 用 pendingMeleeAttacker 与 src 比对，命中才是本次近战那一下；
	 * 魔法/毒/陷阱/投掷武器等为独立 damage() 调用，标记为 null 或不匹配，天然不触发。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		Char attacker = (pendingMeleeAttacker != null && pendingMeleeAttacker == src)
				? pendingMeleeAttacker
				: null;
		pendingMeleeAttacker = null;

		super.damage( dmg, src );

		if (attacker != null && dmg > 0 && attacker.isAlive()) {
			reflectThorns( attacker, dmg );
		}
	}

	/**
	 * 近战合法性：不同阵营 + 位于相邻1格 + 非投掷武器（英雄投掷走 Hero.shoot→attack 流程）。
	 * 法杖/魔杖飞弹与各类技能伤害走独立 damage() 路径，不经过 defenseProc，无需在此排除。
	 */
	private boolean isValidMeleeAttacker( Char enemy ) {
		if (enemy == null || enemy == this) return false;
		if (enemy.alignment == alignment) return false;
		if (Dungeon.level == null || !Dungeon.level.adjacent( enemy.pos, pos )) return false;

		if (enemy instanceof Hero) {
			KindOfWeapon wep = ((Hero) enemy).belongings.attackingWeapon();
			if (wep instanceof MissileWeapon) return false; //投掷不算近战
		}
		return true;
	}

	/** 反弹：按比例取整 → 经攻击者护甲 DR 减免（反弹为物理伤害）→ 结算并显示数值 */
	private void reflectThorns( Char attacker, int dealtDamage ) {
		if (chessUnit != null && !isChessOpponent( attacker )) return;
		int reflected = Math.round( dealtDamage * thornsRatio() );
		reflected = Math.max( 0, reflected - attacker.drRoll() );
		if (reflected <= 0) return;

		attacker.damage( reflected, this );
		if (attacker.sprite != null) {
			attacker.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( reflected ) );
		}
	}

	/** 掉落：2~3阶、0~2级、带荆棘刻印的随机护甲（不诅咒） */
	@Override
	public Item createLoot() {
		//Random.Int 上限排除：Int(1,3)={1,2} → T2/T3；Int(0,3)={0,1,2} → +0~+2
		Armor armor = (Armor)Reflection.newInstance( Generator.pickArmorClass( Random.Int( 1, 3 ) ) );
		armor.level( Random.Int( 0, 3 ) );
		armor.inscribe( new Thorns() );
		armor.cursed = false;
		return armor;
	}

	/**
	 * 新增掉落（2026-11-03 玩家口径）：治疗药水——本局首次击杀 40% 概率，
	 * 后续击杀 20% 概率，全局（本局）至多掉落 2 个。计数器入 Statistics 随存档持久化，
	 * 与原有 15% 荆棘护甲掉落相互独立。
	 */
	@Override
	public void die( Object cause ) {
		super.die( cause );

		if (Statistics.hardSpikePotionDrops < 2
				&& Random.Float() < (Statistics.hardSpikeKills == 0 ? 0.40f : 0.20f)) {
			Statistics.hardSpikePotionDrops++;
			Dungeon.level.drop( new PotionOfHealing(), pos ).sprite.drop();
		}
		Statistics.hardSpikeKills++;
	}
}