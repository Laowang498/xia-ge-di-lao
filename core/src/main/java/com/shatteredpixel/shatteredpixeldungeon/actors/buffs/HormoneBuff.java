/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 矮人魔导师·激素（HormoneBuff）：
 * 由矮人魔导师的"激素给予"技能施加于其召唤物（2 回合）。
 * 效果：立即回复 10 点生命、攻击速度 +25%（攻击间隔 ÷1.25）、闪避 +25%。
 *
 * 攻速 / 闪避为跨怪通用效果，按项目既有 StoneEmpoweredBuff 先例，
 * 分别在 Mob.attackDelay() 与 Char.hit() 的结算点读取本 buff。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class HormoneBuff extends Buff {

	/** 持续回合 */
	public static final int DURATION = 2;
	/** 立即回复生命值 */
	public static final int HEAL = 10;
	/** 攻速倍率（攻击间隔 ÷ 该值） */
	public static final float ATTACK_SPEED_MULT = 1.25f;
	/** 闪避倍率 */
	public static final float EVASION_MULT = 1.25f;

	{
		type = buffType.POSITIVE;
	}

	private int left = DURATION;

	/** 给予召唤物激素：回复生命并施加 2 回合增益。 */
	public static void applyTo( Mob mob ) {
		if (mob == null) return;
		int before = mob.HP;
		mob.HP = Math.min( mob.HT, mob.HP + HEAL );
		if (mob.sprite != null) {
			if (mob.HP > before) {
				mob.sprite.showStatus( CharSprite.POSITIVE, "+" + (mob.HP - before) );
			}
			mob.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
		}
		Buff.affect( mob, HormoneBuff.class ).set( DURATION );
	}

	/** 闪避加成（由 Char.hit 调用）：+25% */
	public static float applyEvasion( Char ch, float skill ) {
		if (ch == null || skill <= 0) return skill;
		if (ch.buff( HormoneBuff.class ) == null) return skill;
		return skill * EVASION_MULT;
	}

	public void set( int turns ) {
		left = turns;
	}

	public int left() {
		return left;
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HASTE;
	}

	@Override
	public void tintIcon( Image icon ) {
		//毒绿：元素激素
		icon.hardlight( 0.55f, 1f, 0.45f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, left / (float) DURATION );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left );
	}

	@Override
	public String toString() {
		return "激素";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "元素激素：攻击速度 +25%、闪避 +25%（剩余 " + left + " 回合）。";
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
	}
}