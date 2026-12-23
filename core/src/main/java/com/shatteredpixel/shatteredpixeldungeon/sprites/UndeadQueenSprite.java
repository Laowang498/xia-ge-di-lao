/*
 * 亡灵女王精灵：576x24 贴图，24x24/帧，共24帧（面朝右，底对齐）。
 *   0-3 待机（灯笼光呼吸）  4-7 移动（漂浮）  8-11 近战砸击（举杖→砸下→收势）
 *   12-13 远程施法（鬼火弹道，zap）  14-15 技能施法（亡灵召唤/毒雾）
 *   16-19 死亡（黯淡→熄灭→倒杖→残骸）  20-23 敞开斗篷（强化攻击：三爪撕扯）
 * 效果：
 * - 灯笼头叠加暖光粒子（持续散发）
 * - 强化攻击待发时头顶显示红色上下漂浮的战镰标记（showScytheMark）
 * - 落石感叹号预警（warnRockCells/clearRockWarn，参照 DelayedRockFall；毒雾与万籁俱寂共用）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class UndeadQueenSprite extends MobSprite {

	//CharSprite 未定义的额外动画（技能施法 / 敞开斗篷强化攻击）
	protected Animation cast;
	protected Animation open;

	//灯笼头持续暖光粒子
	private Emitter lampGlow = null;

	//强化攻击预告：头顶红色漂浮战镰标记
	private ItemSprite scytheMark = null;
	private float markTime = 0f;

	//落石预警发射器（毒雾 / 万籁俱寂共用）
	private ArrayList<Emitter> rockEmitters = new ArrayList<>();

	public UndeadQueenSprite() {
		super();

		texture( Assets.Sprites.UNDEAD_QUEEN );

		TextureFilm frames = hdFilm(24, 24, 2);

		idle = new Animation( 4, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10, 11 );

		zap = new Animation( 10, false );
		zap.frames( frames, 12, 13 );

		cast = new Animation( 8, false );
		cast.frames( frames, 14, 15 );

		die = new Animation( 10, false );
		die.frames( frames, 16, 17, 18, 19 );

		open = new Animation( 8, false );
		open.frames( frames, 20, 21, 22, 23 );

		play( idle );
	}

	//远程鬼火弹道（幽绿魂火）：视觉由弹道承担，伤害在弹道命中回调结算
	@Override
	public void zap( int cell ) {

		super.zap( cell );

		MagicMissile.boltFromChar( parent,
				MagicMissile.POISON,
				this,
				cell,
				new Callback() {
					@Override
					public void call() {
						((UndeadQueen)ch).onZapComplete();
					}
				} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	//技能施法动画（亡灵召唤 / 毒雾）
	public void playCast() {
		play( cast );
	}

	//敞开斗篷·三爪撕扯（强化攻击专用）
	public void playOpen(int target) {
		if (ch != null) turnTo(ch.pos, target);
		play( open );
		com.shatteredpixel.shatteredpixeldungeon.effects.DragonQueenFx.hands(this, target);
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == cast || anim == open || anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}

	/** 强化攻击预告：头顶红色上下略微漂浮的战镰。 */
	public void showScytheMark( boolean show ) {
		if (show) {
			if (scytheMark == null && parent != null) {
				scytheMark = new ItemSprite( ItemSpriteSheet.WAR_SCYTHE, null );
				scytheMark.hardlight( 0xFF5555 );
				parent.add( scytheMark );
				markTime = 0f;
			}
		} else if (scytheMark != null) {
			scytheMark.killAndErase();
			scytheMark = null;
		}
	}

	/** 落石感叹号预警：对标记格倾泻落石式下坠粒子（毒雾 / 万籁俱寂共用）。 */
	public void warnRockCells( Iterable<Integer> cells ) {
		WarnFx.pourRock( rockEmitters, cells, EarthParticle.FALLING, 0.1f );
	}

	public void clearRockWarn() {
		WarnFx.clear( rockEmitters );
	}

	@Override
	public void update() {
		super.update();

		//灯笼头暖光粒子（跟随精灵）
		if (ch != null && ch.isAlive() && visible && parent != null) {
			if (lampGlow == null) {
				lampGlow = new Emitter();
				lampGlow.autoKill = false;
				lampGlow.pos( x + 8f, y, 8f, 6f );
				//关键：必须先设置 factory，再允许 on 为真。
				//Emitter.update 只要 on 为真就会直接调用 factory.emit(...)，
				//factory 为空将导致渲染线程 NPE（创建后首帧未命中随机 burst、
				//或切屏恢复/精灵重建后的首帧必崩）。pour 同时设置 factory 与 on，
				//是原版 CharSprite（燃烧粒子）的安全范式。
				lampGlow.pour( FlameParticle.FACTORY, 0.06f );
				parent.add( lampGlow );
			}
			lampGlow.on = true;
			lampGlow.pos( x + 8f, y, 8f, 6f );
			if (Random.Float() < 0.25f) {
				lampGlow.burst( FlameParticle.FACTORY, 1 );
			}
		} else if (lampGlow != null) {
			lampGlow.on = false;
		}

		//战镰预告：上下略微漂浮
		if (scytheMark != null) {
			markTime += Game.elapsed;
			scytheMark.x = x + width() * 0.5f - 8f;
			scytheMark.y = y - 14f + (float)Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	@Override
	public int blood() {
		return 0xFF9A6FD0; //幽紫魂血
	}

	@Override
	public void kill() {
		showScytheMark( false );
		clearRockWarn();
		if (lampGlow != null) {
			lampGlow.killAndErase();
			lampGlow = null;
		}
		super.kill();
	}
}