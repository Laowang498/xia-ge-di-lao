/*
 * 自爆铠甲 / 高爆铠甲·延迟爆炸 BUFF（2026-11-18）
 *
 * 充能满且受到敌方攻击伤害后挂载，下个英雄回合在英雄周围爆炸：
 * 只伤害 ENEMY，不伤害英雄/友军/宠物；伤害吃炸弹增幅；高爆铠甲半径 +1 并留下 5 回合余波。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class BlastArmorExplosion extends Buff {

	private int dmgMin = 10;
	private int dmgMax = 20;
	private int radius = 1;
	private boolean highExplosive = false;

	private static final String DMG_MIN = "bae_min";
	private static final String DMG_MAX = "bae_max";
	private static final String RADIUS = "bae_radius";
	private static final String HIGH = "bae_high";

	public void set( int dmgMin, int dmgMax, int radius, boolean highExplosive ){
		this.dmgMin = dmgMin;
		this.dmgMax = dmgMax;
		this.radius = radius;
		this.highExplosive = highExplosive;
	}

	@Override
	public boolean act() {
		if (!(target instanceof Char)){
			detach();
			return true;
		}
		Char hero = target;
		int cell = hero.pos;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (Dungeon.level != null && Dungeon.level.heroFOV[cell]){
			CellEmitter.center( cell ).burst( BlastParticle.FACTORY, 30 );
		}

		float mult = AffixStats.bombMultiplier();
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.trueDistance( cell, ch.pos ) > radius) continue;
			int dmg = Math.round( Random.IntRange( dmgMin, dmgMax ) * mult );
			if (dmg < 1) dmg = 1;
			ch.damage( dmg, this );
			if (Dungeon.level.heroFOV[ch.pos]){
				CellEmitter.get( ch.pos ).burst( SmokeParticle.FACTORY, 4 );
			}
		}

		if (highExplosive){
			BlastArmorAftermath.refresh( hero );
		}

		detach();
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DMG_MIN, dmgMin );
		bundle.put( DMG_MAX, dmgMax );
		bundle.put( RADIUS, radius );
		bundle.put( HIGH, highExplosive );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		dmgMin = bundle.getInt( DMG_MIN );
		dmgMax = bundle.getInt( DMG_MAX );
		radius = bundle.getInt( RADIUS );
		highExplosive = bundle.getBoolean( HIGH );
	}
}
