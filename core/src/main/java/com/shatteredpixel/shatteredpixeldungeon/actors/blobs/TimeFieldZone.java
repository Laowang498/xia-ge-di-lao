/*
 * 时间地带（TimeFieldZone）：时间领主「每5次攻击」被动留下的地块效果。
 * 两个各自 3×3 的地块，持续 4 回合；范围内单位（含玩家）移速/攻速 -50%（挂 Slow）。
 * 说明：按玩家口径，本效果**不含**"清除投掷物/魔法飞弹"（该设定已取消），只做减速 + 表现。
 * 用 Blob 实现：自动随存档持久化，并由关卡统一管理粒子发射器（用完自动停止）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

public class TimeFieldZone extends Blob {

	//固定 4 回合寿命：不扩散，只逐回合递减（同 GooWarn 范式）
	@Override
	protected void evolve() {

		for (int i = area.left; i < area.right; i++) {
			for (int j = area.top; j < area.bottom; j++) {
				int cell = i + j * Dungeon.level.width();
				if (!Dungeon.level.insideMap(cell)) {
					off[cell] = 0;
					continue;
				}
				//本回合仍有效（cur>0）→ 对其上的单位施加减速
				if (cur[cell] > 0) {
					Char ch = Actor.findChar(cell);
					if (ch != null && ch.isAlive()) {
						//Slow：行动耗时 ×2 → 移速/攻速均减半；每回合刷新，离开后自然消退
						Buff.prolong(ch, Slow.class, 2f);
					}
				}
				off[cell] = cur[cell] > 0 ? cur[cell] - 1 : 0;
				if (off[cell] > 0) {
					volume += off[cell];
				}
			}
		}
	}

	//叠加播种（同 GooWarn），避免同格重复播种时把时长覆盖重置
	@Override
	public void seed(Level level, int cell, int amount) {
		if (cur == null) cur = new int[level.length()];
		if (off == null) off = new int[cur.length];

		cur[cell] += amount;
		volume += amount;

		area.union(cell % level.width(), cell / level.width());
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(Speck.factory(Speck.LIGHT), 0.12f);
	}

	@Override
	public String tileDesc() {
		return "时间地带：此处的时空被扭曲，其中的单位移动与攻击速度减半。";
	}
}