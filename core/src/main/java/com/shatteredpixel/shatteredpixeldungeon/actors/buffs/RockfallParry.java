/*
 * 虾哥地牢 —— 落石格挡反弹（2026-10-31 玩家设定）。
 *
 * 剑仙「剑阵」与剑术大师「防守反击」的格挡姿态，可以把敌方落石整块挡下，
 * 并沿「英雄 → 落石来源」方向标记前方 6 格（绿色），下回合在该处落石，
 * 对格内每个敌方单位各造成一次「上次被格挡的落石伤害值」。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DelayedRockFall;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class RockfallParry {

	/** 反弹落石标记的前方格数 */
	public static final int SPREAD = 6;

	/** 本次伤害是否来自落石结算（由 DelayedRockFall.act 置位） */
	public static boolean isRockfall() {
		return DelayedRockFall.settling;
	}

	/**
	 * 整块挡下并预约下回合反弹。调用方负责消耗/结束自己的格挡姿态。
	 * @return 是否成功布下反弹标记
	 */
	public static boolean reflect( Hero hero, Char attacker, int dmg ) {
		if (hero == null || Dungeon.level == null || dmg <= 0) return false;

		ArrayList<Integer> cells = frontCells( hero, attacker );
		if (cells.isEmpty()) return false;

		for (int cell : cells){
			GameScene.targetedCell( cell, TargetedCell.COLOR_PLAYER, Actor.TICK );
		}

		ReflectedRockfall rock = Buff.append( hero, ReflectedRockfall.class, Actor.TICK );
		rock.dmg = dmg;
		rock.setRockPositions( cells );

		GLog.p( "落石被格挡反弹：下回合前方 " + cells.size() + " 格落石，各造成 " + dmg + " 点伤害！" );
		return true;
	}

	/**
	 * 前方 6 格：朝落石来源（攻击者）方向逐格取，撞墙/出界即截断。
	 * 无来源（伤害源不是角色）时按「剑仙前方」口径取最近的敌人方位；附近没有敌人则随机方向。
	 */
	private static ArrayList<Integer> frontCells( Hero hero, Char attacker ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int hx = hero.pos % w, hy = hero.pos / w;

		int dx = 0, dy = 0;
		Char ref = attacker;
		if (ref == null || ref.pos == hero.pos){
			ref = nearestEnemy( hero );
		}
		if (ref != null && ref.pos != hero.pos){
			dx = Integer.signum( ref.pos % w - hx );
			dy = Integer.signum( ref.pos / w - hy );
		} else {
			int d = Random.Int( 8 );
			dx = (d == 0 || d == 3 || d == 5) ? -1 : ((d == 2 || d == 4 || d == 7) ? 1 : 0);
			dy = (d == 1 || d == 4 || d == 6) ? -1 : ((d == 3 || d == 5 || d == 7) ? 1 : 0);
		}

		ArrayList<Integer> cells = new ArrayList<>();
		int x = hx, y = hy;
		for (int k = 0; k < SPREAD; k++){
			x += dx;
			y += dy;
			if (x < 0 || x >= w || y < 0 || y >= h) break;
			int cell = y * w + x;
			if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) break;
			cells.add( cell );
		}
		return cells;
	}

	private static Char nearestEnemy( Hero hero ) {
		Char best = null;
		float bestDist = Float.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			float d = Dungeon.level.trueDistance( hero.pos, ch.pos );
			if (d < bestDist){
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	/** 反弹落石：下回合逐格落下，格内每个敌方单位各吃一次被格挡的伤害值。 */
	public static class ReflectedRockfall extends DelayedRockFall {

		public int dmg;

		@Override
		public void affectChar( Char ch ) {
			if (ch == null || !ch.isAlive()) return;
			if (ch.alignment != Char.Alignment.ENEMY) return;
			ch.damage( dmg, Dungeon.hero );
		}

		private static final String DMG = "dmg";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DMG, dmg );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			dmg = bundle.getInt( DMG );
		}
	}
}
