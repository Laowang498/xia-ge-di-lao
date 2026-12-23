/*
 * 家园药水：火焰护盾的环绕粒子占位视觉（纯代码，不新增图集资源）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

public class FlameShieldFx extends Group {

	private static final int COLOR = 0xFF7A2A;
	private static final float RADIUS = DungeonTilemap.SIZE * 0.75f;
	private static final int EMITTERS = 8;
	//1 格范围火焰粒子场：覆盖目标所在格及周围 8 格（3×3）
	private static final int FIELD_CELLS = 9;

	private final Char target;
	private final Halo halo;
	private final Emitter[] flames = new Emitter[EMITTERS];
	private final Emitter[] fieldFlames = new Emitter[FIELD_CELLS];

	private boolean closed = false;

	public static FlameShieldFx show( Char target ){
		if (target == null || target.sprite == null) return null;
		FlameShieldFx fx = new FlameShieldFx( target );
		GameScene.floorEffect( fx );
		return fx;
	}

	private FlameShieldFx( Char target ){
		this.target = target;

		halo = new Halo( DungeonTilemap.SIZE * 1.05f, COLOR, 0.18f );
		add( halo );

		for (int i = 0; i < EMITTERS; i++){
			Emitter e = new Emitter();
			e.autoKill = false;
			e.pour( FlameParticle.FACTORY, 0.22f );
			flames[i] = e;
			add( e );
		}

		for (int i = 0; i < FIELD_CELLS; i++){
			Emitter field = new Emitter();
			field.autoKill = false;
			field.pour( FlameParticle.FACTORY, 0.18f );
			fieldFlames[i] = field;
			add( field );
		}
		updatePosition();
	}

	@Override
	public void update(){
		super.update();
		if (target == null || !target.isAlive() || target.sprite == null
				|| target.sprite.parent == null){
			close();
			return;
		}
		updatePosition();
	}

	private void updatePosition(){
		PointF center = target.sprite.center();
		halo.point( center.x, center.y );
		for (int i = 0; i < EMITTERS; i++){
			double angle = Math.PI * 2.0 * i / EMITTERS;
			flames[i].pos( (float)(center.x + Math.cos( angle ) * RADIUS),
					(float)(center.y + Math.sin( angle ) * RADIUS) );
		}
		//3×3 地面粒子场：以目标格中心为原点按整格偏移，覆盖半径 1
		int idx = 0;
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				fieldFlames[idx++].pos( center.x + dx * DungeonTilemap.SIZE,
						center.y + dy * DungeonTilemap.SIZE );
			}
		}
	}

	public void close(){
		if (closed) return;
		closed = true;
		killAndErase();
		destroy();
	}
}
