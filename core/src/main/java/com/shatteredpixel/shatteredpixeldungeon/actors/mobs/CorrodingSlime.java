/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.ChessAcidBlast;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CorrodingSlimeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 腐蚀史莱姆：外形同史莱姆，颜色偏棕。
 * 血量20、攻击2~6、防御1~4、命中12、闪避9、经验5。
 * 特性：攻击命中额外附带1点腐蚀伤害；死亡时打碎一瓶腐蚀药水产生腐蚀酸雾（延迟1回合触发）。
 * 掉落：20% 概率掉一瓶腐蚀酸雾药剂。
 */
public class CorrodingSlime extends Slime implements MobDeathEffect {

	{
		spriteClass = CorrodingSlimeSprite.class;

		HP = HT = 20;
		defenseSkill = 9;

		EXP = 5;
		maxLvl = 10;

		lootChance = 1f;
	}

	// ---------------- 地牢之奕「腐蚀喷吐」（2026-12-11，仅棋局生效） ----------------
	public static final int CHESS_SPIT_RANGE = 2;
	public static final int CHESS_SPIT_CD = 7;
	private int chessSpitCd = 0;

	public static int chessSpitBaseStrength( int star ) {
		return star >= 3 ? 4 : star == 2 ? 3 : 2;
	}

	public static int chessSpitDuration( int star ) {
		return star >= 3 ? 4 : star == 2 ? 3 : 2;
	}

	public static int chessSpitStrength( int star, int magicAmpPct ) {
		return Math.max( 1, chessSpitBaseStrength( star ) + Math.max( 0, magicAmpPct / 10 ) );
	}

	public int chessSpitCooldownRemaining() {
		return Math.max( 0, chessSpitCd );
	}

	@Override
	public void makeChessUnit( ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			chessSpitCd = 0;
		}
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling && Dungeon.level != null) {
			boolean silenced = Silence.isSilenced( this );
			if (chessSpitCd > 0 && !silenced) {
				chessSpitCd--;
			}
			if (chessSpitCd <= 0 && !silenced) {
				Mob furthest = findFurthestChessTarget();
				if (furthest != null) {
					castChessCorrosiveSpit( furthest );
					chessSpitCd = chessCastCooldown(CHESS_SPIT_CD);
					spend( TICK );
					return true;
				}
			}
		}
		return super.act();
	}

	private Mob findFurthestChessTarget() {
		if (Dungeon.level == null) return null;
		Mob best = null;
		int bestDist = -1;
		for (Mob m : Dungeon.level.mobs) {
			if (!isChessOpponent( m ) || !m.isAlive() || chessLockBlocks(m)) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d <= CHESS_SPIT_RANGE && d > bestDist) {
				bestDist = d;
				best = m;
			}
		}
		return best;
	}

	private void castChessCorrosiveSpit( Mob target ) {
		int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
		ChessKit kit = ChessKit.of( this );
		int magicPct = kit != null ? kit.stats( chessUnit, this, false ).magicBonus() : 0;
		int strength = chessSpitStrength( star, magicPct );
		int duration = chessSpitDuration( star );

		if (ChessAcidBlast.wand(chessUnit)) {
			ChessAcidBlast.spit(this, target.pos, duration, strength);
		} else {
			Class<? extends ChessCorrosiveGas> gasClass = chessUnit.side == ChessUnit.SIDE_RED
					? ChessCorrosiveGas.RedChessCorrosiveGas.class
					: ChessCorrosiveGas.BlueChessCorrosiveGas.class;
			ChessCorrosiveGas gas = Blob.seed( target.pos, 0, gasClass );
			if (gas != null) {
				gas.seedCell( target.pos, duration, strength, this );
				GameScene.add( gas );
			}
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.WARNING, "腐蚀喷吐" );
			if (sprite.parent != null) {
				MagicMissile.boltFromChar( sprite.parent, MagicMissile.CORROSION, sprite, target.pos, null );
			}
		}
		if (Dungeon.level.heroFOV[target.pos]) {
			CellEmitter.get( target.pos ).burst( Speck.factory( Speck.CORROSION ), 8 );
		}
	}

	private static final String CHESS_SPIT_CD_KEY = "chess_spit_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if (chessUnit != null) {
			bundle.put( CHESS_SPIT_CD_KEY, chessSpitCd );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( CHESS_SPIT_CD_KEY )) {
			chessSpitCd = Math.max( 0, bundle.getInt( CHESS_SPIT_CD_KEY ) );
		}
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 6 );
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 1, 4 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public float lootChance() {
		return 1f;
	}

	//20%：腐蚀酸雾药剂；其余不掉落
	@Override
	public Item createLoot() {
		if (Random.Float() < 0.20f) {
			return new PotionOfCorrosiveGas();
		} else {
			return null;
		}
	}

	// 保留原攻击者作为伤害来源，区分同一次攻击中的腐蚀附伤和物理普攻。
	private boolean applyingCorrosion;

	public boolean applyingChessCorrosion() {
		return applyingCorrosion;
	}

	//攻击命中额外附带腐蚀伤害（棋局按星级 1/2/4；主线固定 1）
	@Override
	public int attackProc( Char enemy, int damage ) {
		if (enemy != null && enemy.isAlive() && (chessUnit == null || isChessOpponent( enemy ))) {
			int extra = chessUnit == null ? 1 : (chessUnit.star >= 3 ? 4 : chessUnit.star == 2 ? 2 : 1);
			applyingCorrosion = chessUnit != null;
			try {
				enemy.damage(extra, this);
			} finally {
				applyingCorrosion = false;
			}
		}
		return super.attackProc( enemy, damage );
	}

	//死亡时在自身位置打碎一瓶腐蚀药水，产生腐蚀酸雾（延迟1回合触发，避免酸雾立刻蔓延）
	@Override
	public void onDeath( Object cause ) {
		if (Dungeon.level == null) return;
		if (Dungeon.level.insideMap( pos )) {
			final int deathPos = pos;
			final boolean enhanced = ChessAcidBlast.wand(chessUnit);
			final int wave = enhanced ? DungeonChessEventController.wave() : 0;
			final com.shatteredpixel.shatteredpixeldungeon.levels.Level level = Dungeon.level;
			final int chessMagicPct = chessUnit != null && chessUnit.kit != null
					? chessUnit.kit.stats(chessUnit, this, false).magicBonus() : 0;
			final int chessGasStrength = chessUnit == null ? -1
					: ((chessUnit.star >= 3 ? 5 : chessUnit.star == 2 ? 3 : 2) + Math.max(0, chessMagicPct / 10));
			final int chessGasVolume = 60; // 原 40 基础上延长酸雾持续约 2 回合
			Actor.addDelayed(new Actor() {
				@Override
				protected boolean act() {
					if (enhanced) {
						if (Dungeon.level == level && DungeonChessEventController.wave() == wave) {
							ChessAcidBlast.naturalGas(deathPos, chessGasVolume, chessGasStrength);
						}
					} else if (chessGasStrength > 0) {
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(
								com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
										deathPos, chessGasVolume, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class )
										.setStrength( chessGasStrength, CorrodingSlime.class ) );
					} else {
						new PotionOfCorrosiveGas().shatter( deathPos );
					}
					Actor.remove( this );
					return true;
				}
			}, 1f);
		}
	}

}
