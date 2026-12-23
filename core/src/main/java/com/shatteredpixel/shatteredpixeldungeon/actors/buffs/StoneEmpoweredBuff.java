/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 特异强化石·被强化怪物增益 Buff：
 * 由 SpecialStoneSpawner 在 70% 概率下附着于随机非 BOSS 怪物，提供
 * +20 最大生命 / +3~+6 攻击 / +20% 命中 / +20% 闪避，
 * 并随楼层线性提升至多再 +100%（1 层 = 1.0 倍，16 层及以上 = 2.0 倍封顶）。
 * 怪物死亡时掉落对应的特异强化石（纯净/混沌）。
 *
 * 命中/闪避/攻击的加成统一在 Char.hit() 与 Char.attack() 的结算点应用，
 * 不依赖各怪物自行覆写的 damageRoll()/attackSkill()/defenseSkill()，保证对全部怪物生效。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.ChaosSpecialStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.SpecialStone;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class StoneEmpoweredBuff extends Buff {

	{
		//不显示常规 buff 图标，改由金色粒子提示
		announced = false;
		type = buffType.POSITIVE;
	}

	/** 是否为纯净版（true=纯净，false=混沌）：死亡时决定掉落哪一版 */
	private boolean pure = false;

	/** 是否已应用过生命上限加成（防止读档重新挂载时重复叠加） */
	private boolean applied = false;

	// —— 持续金色粒子提示（按秒持续触发，非每回合一次） ——
	/** 独享的持续发射器（跟随目标 sprite；换 sprite/场景重建后自动重建）。 */
	private transient com.watabou.noosa.particles.Emitter glow;
	/** 当前发射器所挂的 sprite（用于识别 sprite 重建）。 */
	private transient com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite glowOn;
	/** 发射间隔（秒/颗）：0.08 ≈ 每秒 12.5 颗，持续喷发。 */
	private static final float GLOW_INTERVAL = 0.08f;

	/** 楼层缩放：1.0（第 1 层）→ 2.0（第 16 层及以上），线性至多再 +100% */
	public static float scale(){
		int d = Math.max( 1, Dungeon.depth );
		return 1f + Math.min( 1f, (d - 1) / 15f );
	}

	/** 强化指定怪物并标记其携带的石头版本 */
	public static void empower( Mob mob, boolean pure ){
		if (mob == null) return;
		StoneEmpoweredBuff b = Buff.affect( mob, StoneEmpoweredBuff.class );
		b.pure = pure;
	}

	@Override
	public boolean attachTo( Char target ) {
		if (!super.attachTo( target )){
			return false;
		}
		if (!applied){
			applied = true;
			int bonus = Math.round( 20 * scale() );
			target.HT += bonus;
			target.HP += bonus;
		}
		return true;
	}

	@Override
	public boolean act() {
		//携带强化石的怪物：持续金色粒子提示（按秒持续喷发；非每回合一次）
		ensureGlow();
		spend( TICK );
		return true;
	}

	@Override
	public void detach() {
		stopGlow();
		super.detach();
	}

	/**
	 * 保证"持续粒子发射器"存在并在喷发：
	 * sprite.emitter() = GameScene.emitter()（回收新建一个独享发射器）+ pos(sprite)，
	 * 因此粒子按 GLOW_INTERVAL 秒/颗持续发射并自动跟随怪物移动；换 sprite（换层/场景重建）后重建。
	 */
	private void ensureGlow() {
		com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite s =
				(target == null) ? null : target.sprite;
		if (s == null || s.parent == null) {
			stopGlow();
			return;
		}
		//已就绪且仍有效（同一 sprite、仍在场景中、仍开启）→ 无需重建
		if (glow != null && glowOn == s && glow.on && glow.parent != null) {
			return;
		}
		stopGlow();
		glow = s.emitter();
		if (glow != null) {
			glow.pour( Speck.factory( Speck.COIN ), GLOW_INTERVAL );
			glowOn = s;
		}
	}

	/** 停止发射器（置 off，由 Emitter.autoKill 回收），脱战移除/buff 结束时调用。 */
	private void stopGlow() {
		if (glow != null) {
			glow.on = false;
			glow = null;
		}
		glowOn = null;
	}

	//******** 统一结算点加成（由 Char.hit / Char.attack 调用） ********

	/** 命中加成：被强化怪物 +20%（随楼层至多再 +100%） */
	public static float applyAccuracy( Char ch, float skill ){
		if (ch == null || skill <= 0) return skill;
		if (ch.buff( StoneEmpoweredBuff.class ) == null) return skill;
		return skill * (1f + 0.20f * scale());
	}

	/** 闪避加成：被强化怪物 +20%（随楼层至多再 +100%） */
	public static float applyEvasion( Char ch, float skill ){
		if (ch == null || skill <= 0) return skill;
		if (ch.buff( StoneEmpoweredBuff.class ) == null) return skill;
		return skill * (1f + 0.20f * scale());
	}

	/** 攻击加成：被强化怪物额外 +3~+6 伤害（随楼层至多再 +100%） */
	public static float applyDamageBonus( Char ch, float dmg ){
		if (ch == null || dmg <= 0) return dmg;
		if (ch.buff( StoneEmpoweredBuff.class ) == null) return dmg;
		float s = scale();
		return dmg + Random.NormalIntRange( Math.round( 3 * s ), Math.round( 6 * s ) );
	}

	//******** 死亡掉落 ********

	/** 被强化怪物死亡：在尸点掉落对应版本的石头（由 Mob.die 调用） */
	public static void onMobDied( Mob mob ){
		if (mob == null || Dungeon.level == null) return;
		StoneEmpoweredBuff b = mob.buff( StoneEmpoweredBuff.class );
		if (b == null) return;

		Item stone = b.pure ? new SpecialStone() : new ChaosSpecialStone();
		Dungeon.level.drop( stone, mob.pos ).sprite.drop( mob.pos );
		b.detach();
	}

	private static final String PURE = "pure";
	private static final String APPLIED = "applied";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PURE, pure );
		bundle.put( APPLIED, applied );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		pure = bundle.getBoolean( PURE );
		applied = bundle.getBoolean( APPLIED );
	}
}