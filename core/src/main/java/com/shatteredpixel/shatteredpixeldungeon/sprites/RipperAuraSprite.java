/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 恶魔撕裂者变种外观：在基础撕裂者精灵上挂一圈常驻粒子光环。
 * - Claw（利爪撕裂者）：红色粒子（复用 BOSS 词条「愤怒」的怒气粒子）
 * - Precise（精准撕裂者）：白色粒子（复用绒光粒子）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RageParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.WoolParticle;
import com.watabou.noosa.particles.Emitter;

public abstract class RipperAuraSprite extends RipperSprite {

	protected abstract Emitter.Factory aura();

	@Override
	public void linkVisuals(Char ch) {
		super.linkVisuals(ch);
		//无场景（如图鉴实例化）时 emitter() 为 null，直接跳过
		Emitter e = emitter();
		if (e != null) e.pour(aura(), 0.12f);
	}

	public static class Claw extends RipperAuraSprite {
		@Override
		protected Emitter.Factory aura() {
			return RageParticle.UP;
		}
	}

	public static class Precise extends RipperAuraSprite {
		@Override
		protected Emitter.Factory aura() {
			return WoolParticle.FACTORY;
		}
	}
}
