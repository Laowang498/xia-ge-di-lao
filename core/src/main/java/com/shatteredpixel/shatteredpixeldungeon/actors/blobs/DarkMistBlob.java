package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StrongBlindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkElemental;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/**
 * 黑雾（黑暗元素攻击生成 3×3）：进入其中的敌人受到 3 回合强失明。
 */
public class DarkMistBlob extends Blob {

	@Override
	protected void evolve() {
		super.evolve();
		for (int i = area.left; i < area.right; i++) {
			for (int j = area.top; j < area.bottom; j++) {
				int cell = i + j * Dungeon.level.width();
				if (cur[cell] > 0) {
					Char ch = Actor.findChar(cell);
					if (ch != null && ch.isAlive() && !(ch instanceof DarkElemental)) {
						Buff.prolong(ch, StrongBlindness.class, 3f);
					}
				}
			}
		}
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(ShadowParticle.UP, 0.35f);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
