/*
 * 宝可梦模式·驯兽球捕获演出
 *
 * 只复用项目现有的粒子与音效，不新增任何美术/音频资源。
 *  - success：能量粒子向落点收拢，表现「吸入 / 收服」；
 *  - fail：烟雾向外喷散，表现怪物挣脱；
 *  - release：静态火花，表现放出 / 换宠。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.watabou.noosa.audio.Sample;

public class PokemonCaptureFx {

	public static void success( int cell ){
		CellEmitter.center( cell ).burst( EnergyParticle.FACTORY, 12 );
		Sample.INSTANCE.play( Assets.Sounds.MELD );
	}

	public static void fail( int cell ){
		CellEmitter.center( cell ).burst( SmokeParticle.SPEW, 8 );
		Sample.INSTANCE.play( Assets.Sounds.MISS );
	}

	public static void release( int cell ){
		CellEmitter.center( cell ).burst( SparkParticle.STATIC, 10 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}
}
