/*
 * 虾哥地牢 —— 剑仙护甲主动技【虾哥之英灵】的 15 回合状态「英灵附体」。
 *
 * 金光环绕期间，悬浮飞剑（剑力掌控齐射等走 fireFloatingSword 的飞剑）会对
 * 飞行路径上的敌人各造成一次伤害；越过主目标后可继续穿透若干格。
 *
 * T4 词条（均由本类提供）：
 *  - 处斩：飞剑每次命中为英雄回复 2/3/4/5 生命。
 *  - 无尽之刃：悬浮飞剑暴击率 +20/25/30/35%，超过 100% 的部分转为暴击伤害。
 *  - 传奇飞剑：飞剑越过目标后继续穿透 1/3/5/100 格。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.HashSet;

public class SpiritBlade extends Buff {

	/** 持续回合 */
	public static final int DURATION = 15;

	private int turnsLeft = DURATION;

	{
		type = buffType.POSITIVE;
		announced = true;
		revivePersists = true;
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		if (target.sprite != null) {
			CellEmitter.get( target.pos ).burst( Speck.factory( Speck.LIGHT ), 2 );
		}
		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	public int turnsLeft() {
		return turnsLeft;
	}

	/** 重复释放时刷新为满持续时间 */
	public void refresh() {
		turnsLeft = DURATION;
	}

	/**
	 * 一把悬浮飞剑飞向 primary 时：对路径上（及穿透部分）的每个敌人各命中一次。
	 * 主目标本身由调用方的 hero.shoot 结算，这里跳过。
	 */
	public void swordPath( Weapon sword, Char primary, float mult ) {
		if (!(target instanceof Hero) || primary == null || sword == null) return;
		Hero hero = (Hero) target;
		if (!primary.isAlive()) return;

		HashSet<Integer> hit = new HashSet<>();
		ArrayList<Integer> cells = new ArrayList<>(
				new Ballistica( hero.pos, primary.pos, Ballistica.PROJECTILE ).path );
		cells.addAll( beyond( hero.pos, primary.pos, pierce( hero ) ) );

		//沿途命中也属于「副剑命中」：附伤 ×0.2 / 诅咒不触发 / 概率类 ×0.2，
		//与主目标结算口径保持一致（主剑射出去时不置位，仍全效）。
		boolean subSword = !JianXianTalentFuncs.isMainSwordAttack( hero, sword );

		for (int c : cells) {
			if (c == hero.pos || c == primary.pos) continue;
			Char ch = Actor.findChar( c );
			if (ch == null || ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (!hit.add( ch.id() )) continue;
			if (subSword) JianXianTalentFuncs.subSwordHitBegin();
			try {
				if (hero.shoot( ch, sword, mult, 0f, 1f )) onHit( hero );
			} finally {
				if (subSword) JianXianTalentFuncs.subSwordHitEnd();
			}
		}
	}

	/** 处斩：每次飞剑命中回血 */
	public void onHit( Hero hero ) {
		int p = hero.pointsInTalent( Talent.JX_SP_EXECUTE );
		if (p <= 0) return;
		int[] heal = {2, 3, 4, 5};
		hero.heal( heal[Math.min( p, 4 ) - 1] );
	}

	/** 传奇飞剑：从主目标继续沿同一方向穿透的格数（0/1/3/5/100）。 */
	private static int pierce( Hero hero ) {
		int p = hero.pointsInTalent( Talent.JX_SP_LEGEND );
		if (p <= 0) return 0;
		int[] cells = {1, 3, 5, 100};
		return cells[Math.min( p, 4 ) - 1];
	}

	private static ArrayList<Integer> beyond( int from, int to, int cells ) {
		ArrayList<Integer> out = new ArrayList<>();
		if (cells <= 0) return out;

		int w = Dungeon.level.width();
		int dx = (int) Math.signum( to % w - from % w );
		int dy = (int) Math.signum( to / w - from / w );
		if (dx == 0 && dy == 0) return out;

		int cur = to;
		for (int i = 0; i < cells; i++) {
			int x = cur % w + dx;
			int y = cur / w + dy;
			if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) break;
			int next = y * w + x;
			if (Dungeon.level.solid[next]) break;
			out.add( next );
			cur = next;
		}
		return out;
	}

	/**
	 * 无尽之刃：英灵附体期间，悬浮飞剑额外获得的暴击率。
	 * 返回 0 表示本次攻击不享受该词条。
	 */
	public static float critBonus( Hero hero, Item attacking ) {
		if (hero == null || attacking == null) return 0f;
		if (hero.buff( SpiritBlade.class ) == null) return 0f;
		int p = hero.pointsInTalent( Talent.JX_SP_ENDLESS );
		if (p <= 0) return 0f;
		if (!(attacking instanceof MeleeWeapon)) return 0f;

		boolean floating = false;
		for (MeleeWeapon w : JianXianTalentFuncs.floatingSwords( hero )) {
			if (w == attacking) {
				floating = true;
				break;
			}
		}
		if (!floating) return 0f;

		float[] bonus = {0.20f, 0.25f, 0.30f, 0.35f};
		return bonus[Math.min( p, 4 ) - 1];
	}

	@Override
	public int icon() {
		return BuffIndicator.BLESS;
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", turnsLeft );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( turnsLeft );
	}

	private static final String TURNS_LEFT = "turns_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turnsLeft = bundle.getInt( TURNS_LEFT );
	}
}
