/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗机器人·共用基类（DarkBot）：16~19 层稀有补位怪（各自 12% 独立判定，同层各至多 1 只）。
 * 共享机制：
 *  1) 免疫中毒、灼烧（不免疫腐蚀）；
 *  2) 出场护盾（行走 40 / 飞行 30）：满值、不衰减、被打空即永久失去（MachineShieldBuff）；
 *  3) 远程火焰粒子弹道：物理伤害（不注册 AntiMagic.RESISTS，正常吃护甲 DR）+ 命中灼烧；
 *  4) 掉落：20% 金币 100~200 + 12% 随机卷轴（两次独立判定，"过强不掉落"照原版）；
 *  5) 死亡"化为影子消失"：暗影粒子上升（数值与状态照常结算）。
 * 注意：护盾在子类的实例初始化块中挂载——此时 sprite 为 null，Buff.attachTo 内部有
 *      `if (target.sprite != null) fx(true)` 保护，不会 NPE；且 Char.shielding() 立刻为满值，
 *      玩家先手攻击也有盾。
 *      读档时初始化块会**先**挂一面全新护盾（此时 buffs 为空、shieldBroken 还没读出），
 *      Char.restoreFromBundle 再把存档里那面挂回来，而 Char.add 不做同类去重、
 *      Char.shielding() 又是把所有 ShieldBuff 求和 —— 于是读档即叠盾。
 *      故本类在 restoreFromBundle 里先摘掉构造期那面（见该方法注释）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MachineShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public abstract class DarkBot extends Mob {

	/** 远程火焰弹伤害来源标记：物理口径（不注册进 AntiMagic.RESISTS → 正常吃护甲 DR） */
	public static class FlameParticle {}

	/** 出场护盾上限（行走 40 / 飞行 30） */
	protected abstract int spawnShield();

	/** 护盾是否已被打空（永久失去，不再补挂）——序列化 */
	protected boolean shieldBroken = false;

	/** 命中口径切换（行走机器人：近战 25 / 远程 30；飞行机器人恒 30） */
	protected transient boolean aimingRanged = false;

	{
		//免疫中毒、灼烧（不免疫腐蚀）
		immunities.add( Poison.class );
		immunities.add( Burning.class );

		//掉落：20% 金币 100~200（createLoot）；12% 随机卷轴（rollToDropLoot 独立追加）
		lootChance = 0.20f;
	}

	// ------------------------------ 出场护盾 ------------------------------

	/** 出场护盾（幂等）：被打空后不再挂载；已有护盾时不重复挂载（同一次构造内重复调用场景） */
	public void ensureSpawnShield() {
		if (shieldBroken) return;
		if (buff( MachineShieldBuff.class ) != null) return;
		MachineShieldBuff shield = Buff.affect( this, MachineShieldBuff.class );
		shield.setShield( spawnShield() );
	}

	/** 护盾被打空回调（由 MachineShieldBuff.absorbDamage 调用） */
	public void onShieldBroken() {
		shieldBroken = true;
	}

	/** 供精灵 link() 使用：挂接后确保护盾存在（并触发护盾光环） */
	public boolean hasSpawnShield() {
		return buff( MachineShieldBuff.class ) != null;
	}

	// ------------------------------ 远程火焰弹 ------------------------------

	/** 近战命中口径 */
	protected abstract int meleeAccuracy();

	/** 远程命中口径 */
	protected abstract int rangedAccuracy();

	/** 当前远程最小伤害（含吸取加成，用于头顶标记判定） */
	public abstract int minDamage();

	/** 当前远程最大伤害（含吸取加成，用于头顶标记判定） */
	public abstract int maxDamage();

	/** 当前均伤 =（最小 + 最大）/ 2（浮点，用于头顶标记阈值判定） */
	public float avgDamage() {
		return (minDamage() + maxDamage()) / 2f;
	}

	/** 是否有存活的索敌目标（用于头顶标记显示） */
	public boolean hasCombatTarget() {
		return enemy != null && enemy.isAlive();
	}

	@Override
	public int attackSkill( Char target ) {
		return aimingRanged ? rangedAccuracy() : meleeAccuracy();
	}

	/** 远程火焰弹伤害（11~20 + 吸取加成，见 minDamage/maxDamage） */
	protected int rangedDamageRoll() {
		return Random.NormalIntRange( minDamage(), maxDamage() );
	}

	/**
	 * 远程火焰弹结算：命中 → 物理伤害 → 灼烧 → 死亡文案。
	 * 不含回合消耗与 next()，由调用方处理（照酸液僵尸/水晶巨蝎模式）。
	 */
	protected void fireBolt( Char enemy, int dmg, float burnTurns ) {

		//地牢之弈崩溃防护（2026-12-07）：弹道回调期间目标可能已被清空/死亡，
		//hit() 会对 null 受击方崩溃（与 Shaman/Warlock 同款）。
		if (enemy == null || !enemy.isAlive()) {
			return;
		}

		Invisibility.dispel( this );

		boolean hitRanged;
		aimingRanged = true;
		try {
			hitRanged = hit( this, enemy, false );
		} finally {
			aimingRanged = false;
		}

		if ( hitRanged ) {

			enemy.damage( dmg, new FlameParticle() );

			if ( enemy.isAlive() && burnTurns > 0f ) {
				Buff.affect( enemy, Burning.class ).reignite( enemy, burnTurns );
			}

			if ( !enemy.isAlive() && enemy == Dungeon.hero ) {
				Dungeon.fail( this );
				GLog.n( Messages.get( this, "bolt_kill" ) );
			}

		} else if ( enemy.sprite != null ) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	// ------------------------------ 掉落 ------------------------------

	//20% 金币 100~200
	@Override
	public Item createLoot() {
		return new Gold( Random.NormalIntRange( 100, 200 ) );
	}

	//12% 随机卷轴（与金币各自独立判定；"过强不掉落"照原版）
	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();
		if (Dungeon.hero.lvl > maxLvl + 2) return;
		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;
		if (Random.Float() < 0.12f) {
			Dungeon.level.drop( Generator.random( Generator.Category.SCROLL ), pos ).sprite.drop();
		}
	}

	// ------------------------------ 死亡：化为影子消失 ------------------------------

	@Override
	public void die( Object cause ) {
		//化为影子消失：暗影粒子上升（照"标记"状态的 ShadowParticle.UP）
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			CellEmitter.get( pos ).burst( ShadowParticle.UP, 8 );
		}
		super.die( cause );
	}

	// ------------------------------ 存档 ------------------------------

	private static final String SHIELD_BROKEN = "shield_broken";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHIELD_BROKEN, shieldBroken );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		//子类实例初始化块里的 ensureSpawnShield() 在构造期（Reflection.newInstance）就已经挂了一面
		//满值护盾 —— 那会儿 buffs 还是空的、shieldBroken 还没从存档读出，所以幂等条件拦不住。
		//先摘掉它，再让 super 把存档里的那面挂回来，否则读档后盾会翻倍（Char.shielding 求和所有 ShieldBuff）；
		//若存档里那面已被打空（shieldBroken=true、buff 已 detach），不摘就会凭空复活一面满盾。
		Buff.detach( this, MachineShieldBuff.class );
		super.restoreFromBundle( bundle );
		shieldBroken = bundle.getBoolean( SHIELD_BROKEN );
	}
}