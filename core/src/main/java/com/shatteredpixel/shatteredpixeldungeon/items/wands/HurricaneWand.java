/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 飓风法杖（HurricaneWand，自定义法杖）：
 * - 发射魔法飞弹，在落点生成一股持续 10 回合的飓风
 * - 飓风沿「施法者 → 落点」的主轴方向外扩，每 0.5 回合移动 1 格；每 4 格体积 +10%
 * - 3×3 范围内吸取草丛/门/地面物品/气体，并携带敌人与英雄（BOSS/次级 BOSS 免疫）
 * - 被卷起的单位（英雄与敌人）都无法主动移动（仍可攻击/施法）
 * - 每回合结算一次气体效果；若吸取的是毒气，按等级结算 N 次即时伤害
 * - 充能：基础 1 层，每级 +1，封顶 5；气体伤害次数 N = min(5, 2 + 等级/2)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hurricane;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class HurricaneWand extends Wand {

	/** 基础充能层数。 */
	private static final int BASE_CHARGES = 1;
	/** 充能上限。 */
	private static final int CHARGE_CAP = 5;

	/** 本次施放落点非法时，下一次 wandUsed 不扣充能（由 onZap 置位）。 */
	private boolean refundPending = false;

	{
		image = ItemSpriteSheet.HURRICANE_WAND;
	}

	@Override
	public int initialCharges() {
		return BASE_CHARGES;
	}

	@Override
	public int maxChargeCap() {
		return CHARGE_CAP;
	}

	@Override
	public void updateLevel() {
		maxCharges = Math.min( initialCharges() + level(), CHARGE_CAP ) + affixChargeCapBonus();
		curCharges = Math.min( curCharges, maxCharges );
	}

	/** 毒气结算次数：2 + 等级/2，封顶 5。 */
	public static int gasHits( int level ) {
		return Math.min( 5, 2 + Math.max( 0, level ) / 2 );
	}

	@Override
	public void onZap( Ballistica bolt ) {

		int cell = bolt.collisionPos;

		if ( !spawnable( cell ) ) {
			//沿弹道回溯找第一个合法格（最差也能落在施法者脚下）
			for ( int i = bolt.path.size() - 1; i >= 0; i-- ) {
				int c = bolt.path.get( i );
				if ( spawnable( c ) ) {
					cell = c;
					break;
				}
			}
		}

		if ( !spawnable( cell ) ) {
			GLog.w( Messages.get( this, "no_space" ) );
			refundPending = true;
			return;
		}

		//主轴方向：横向差 ≥ 纵向差 走水平，否则走垂直
		int w = Dungeon.level.width();
		int dx = (cell % w) - (curUser.pos % w);
		int dy = (cell / w) - (curUser.pos / w);
		int dirX = 0, dirY = 0;
		if ( Math.abs( dx ) >= Math.abs( dy ) ) {
			dirX = Integer.signum( dx );
		} else {
			dirY = Integer.signum( dy );
		}

		Hurricane.spawn( cell, dirX, dirY, buffedLvl(), curUser.pos );
	}

	private boolean spawnable( int cell ) {
		if ( cell < 0 || !Dungeon.level.insideMap( cell ) ) return false;
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.solid[cell]
				&& Dungeon.level.map[cell] != Terrain.CHASM;
	}

	@Override
	public void wandUsed() {
		if ( refundPending ) {
			refundPending = false;
			//先补 1 层，父类随即扣 1 层，净消耗 0
			curCharges++;
		}
		super.wandUsed();
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
		//内嵌为魔杖时无额外近战效果
	}

	@Override
	public String statsDesc() {
		return Messages.get( this, "stats_desc", gasHits( level() ) );
	}

	@Override
	public String upgradeStat1( int level ) {
		return Messages.get( this, "upgrade_stat_1", gasHits( level ) );
	}

	@Override
	public void staffFx( MagesStaff.StaffParticle particle ) {
		particle.color( 0x7FF0FF );
		particle.am = 0.4f;
		particle.setLifespan( 1f );
		particle.speed.polar( Random.Float( PointF.PI2 ), 2f );
		particle.setSize( 1f, 2f );
		particle.radiateXY( 0.5f );
	}
}
