package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

import java.util.Arrays;

/**
 * 地牢之奕·腐蚀史莱姆「腐蚀喷吐」专属单格不扩散毒雾（2026-12-11）。
 * - 严格保持 1 格范围，不向周围扩散；
 * - cur[cell] 表示该格剩余持续回合（2/3/4），每回合减 1；
 * - 按格记录独立强度与施法者 ID，仅伤害敌方参战棋子；
 * - 类名包含 "Gas"，波末由 DungeonChessEventController.clearBattleGas() 自动清空。
 */
public abstract class ChessCorrosiveGas extends Blob {

	private int[] cellStrength;
	private int[] cellCasterId;

	private static final String CELL_STRENGTH = "cell_strength";
	private static final String CELL_CASTER_ID = "cell_caster_id";

	protected abstract int targetSide();

	private void ensureArrays(int length) {
		if (cellStrength == null || cellStrength.length != length) {
			cellStrength = new int[length];
		}
		if (cellCasterId == null || cellCasterId.length != length) {
			cellCasterId = new int[length];
		}
	}

	/** 在指定单格投放持续 duration 回合、每回合伤害 strength 的腐蚀毒雾。 */
	public void seedCell(int cell, int duration, int strength, Mob caster) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length() || duration <= 0 || strength <= 0) {
			return;
		}
		if (cur == null || cur.length != Dungeon.level.length()) {
			super.seed(Dungeon.level, cell, 0);
		}
		ensureArrays(Dungeon.level.length());
		int prev = cur[cell];
		int next = Math.max(prev, duration);
		cur[cell] = next;
		volume += (next - prev);
		area.union(cell % Dungeon.level.width(), cell / Dungeon.level.width());
		cellStrength[cell] = Math.max(cellStrength[cell], strength);
		cellCasterId[cell] = caster != null ? caster.id() : 0;
	}

	@Override
	protected void evolve() {
		Level l = Dungeon.level;
		if (l == null) return;
		ensureArrays(l.length());

		boolean battleActive = DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE;
		for (int i = area.left; i < area.right; i++) {
			for (int j = area.top; j < area.bottom; j++) {
				int cell = i + j * l.width();
				int turns = cur[cell];
				if (turns <= 0) {
					off[cell] = 0;
					cellStrength[cell] = 0;
					cellCasterId[cell] = 0;
					continue;
				}
				if (battleActive) {
					Char ch = Actor.findChar(cell);
					if (ch instanceof Mob) {
						Mob target = (Mob) ch;
						if (target.isAlive() && target.dueling && target.chessUnit != null
								&& !target.chessShopDisplay && !target.chessIntro
								&& target.chessUnit.side == targetSide()
								&& !target.isImmune(CorrosiveGas.class)
								&& !target.isImmune(this.getClass())) {
							int dmg = Math.max(1, cellStrength[cell]);
							Actor casterActor = cellCasterId[cell] > 0 ? Actor.findById(cellCasterId[cell]) : null;
							Mob caster = casterActor instanceof Mob ? (Mob) casterActor : null;
							if (caster != null) {
								ChessKit.recordCombatDamage(caster, target);
							}
							Char prev = target.lastHitAttacker;
							if (caster != null) target.lastHitAttacker = caster;
							try {
								target.damage(dmg, this);
							} finally {
								if (caster != null) {
									target.lastHitAttacker = prev == caster ? null : prev;
								}
							}
						}
					}
					off[cell] = turns - 1;
				} else {
					off[cell] = 0;
				}
				if (off[cell] <= 0) {
					cellStrength[cell] = 0;
					cellCasterId[cell] = 0;
				}
				volume += off[cell];
			}
		}
	}

	@Override
	public void clear(int cell) {
		super.clear(cell);
		if (cellStrength != null && cell >= 0 && cell < cellStrength.length) {
			cellStrength[cell] = 0;
		}
		if (cellCasterId != null && cell >= 0 && cell < cellCasterId.length) {
			cellCasterId[cell] = 0;
		}
	}

	@Override
	public void fullyClear() {
		super.fullyClear();
		if (cellStrength != null) Arrays.fill(cellStrength, 0);
		if (cellCasterId != null) Arrays.fill(cellCasterId, 0);
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(Speck.factory(Speck.CORROSION), 0.4f);
	}

	@Override
	public String tileDesc() {
		return Messages.get(CorrosiveGas.class, "desc");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (volume > 0 && cellStrength != null && cellCasterId != null) {
			bundle.put(CELL_STRENGTH, cellStrength);
			bundle.put(CELL_CASTER_ID, cellCasterId);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(CELL_STRENGTH)) {
			cellStrength = bundle.getIntArray(CELL_STRENGTH);
		}
		if (bundle.contains(CELL_CASTER_ID)) {
			cellCasterId = bundle.getIntArray(CELL_CASTER_ID);
		}
	}

	/** 红方腐蚀史莱姆喷吐：仅伤害蓝方参战棋子。 */
	public static class RedChessCorrosiveGas extends ChessCorrosiveGas {
		@Override
		protected int targetSide() {
			return ChessUnit.SIDE_BLUE;
		}
	}

	/** 蓝方腐蚀史莱姆喷吐：仅伤害红方参战棋子。 */
	public static class BlueChessCorrosiveGas extends ChessCorrosiveGas {
		@Override
		protected int targetSide() {
			return ChessUnit.SIDE_RED;
		}
	}
}
