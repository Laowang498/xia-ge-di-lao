/*
 * 虾哥地牢 · 机关师：防御塔精灵基类（复用「精灵保卫战」自绘塔身）。
 *
 * 帧规则（参考工程 ElfDefenseAssets）：每级 = 1 帧待机 + N 帧攻击，
 * 等级偏移 = (level-1) * (1+N)。源图按连续帧号整排打包，行宽与每级帧数
 * 并不一致，所以偏移必须按连续帧号算，不能按行切。
 * 塔身静态时 N = 0，每级只有 1 帧。
 *
 * 塔不转向（turnTo 空实现）；升级后由 update() 按 Tower.level 原地换帧。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.TextureFilm;

public class ElfTowerSprite extends MobSprite {

	/** 每级固定 1 帧待机。 */
	private static final int IDLE_FRAMES = 1;
	/** 塔视觉高度约 1.6 格（格子基准 16px，与参考工程 towerScale 的 1.6 格口径一致）。 */
	private static final float VISUAL_HEIGHT = DungeonTilemap.SIZE * 1.6f;
	/** 死亡帧停留：1 帧动画播完后由 MobSprite 走淡出。 */
	private static final int DIE_FPS = 10;

	protected final TextureFilm frames;
	private final int attackFrames;
	private final float attackFps;
	protected int appliedLevel = -1;

	protected ElfTowerSprite( String file, int frameW, int frameH, int attackFrames, float attackFps ){
		super();

		this.attackFrames = attackFrames;
		this.attackFps = attackFps;

		texture( file );
		//源图是高分辨率手绘，缩到 16px 格子用线性过滤，避免近邻采样出现锯齿
		texture.filter( Texture.LINEAR, Texture.LINEAR );

		frames = new TextureFilm( texture, frameW, frameH );

		float s = VISUAL_HEIGHT / frameH;
		scale.set( s, s );

		applyFrames( 1 );
		play( idle );
	}

	/** 塔等级；非塔角色按 1 级处理，避免取到越界帧。 */
	protected int levelOf( Char ch ){
		return ch instanceof Tower ? ((Tower)ch).level : 1;
	}

	protected final int clampedLevel( Char ch ){
		return Math.max( 1, Math.min( 3, levelOf( ch ) ) );
	}

	/** 按等级重建整套动画（升级后原地换外观）。 */
	protected final void applyFrames( int level ){
		int lv = Math.max( 1, Math.min( 3, level ) );
		int offset = (lv - 1) * (IDLE_FRAMES + attackFrames);

		idle = new Animation( 1, true );
		idle.frames( frames, offset );

		run = idle.clone();

		if (attackFrames > 0){
			zap = new Animation( Math.round( attackFps ), false );
			Object[] seq = new Object[attackFrames];
			for (int i = 0; i < attackFrames; i++){
				seq[i] = offset + IDLE_FRAMES + i;
			}
			zap.frames( frames, seq );
			attack = zap.clone();

			//死亡：停在攻击末帧（参考工程塔没有独立倒地帧）
			die = new Animation( DIE_FPS, false );
			die.frames( frames, offset + attackFrames );
		} else {
			//静态塔身：攻击/死亡都保持当前等级那一帧
			zap = idle.clone();
			attack = idle.clone();
			die = new Animation( DIE_FPS, false );
			die.frames( frames, offset );
		}

		appliedLevel = lv;
	}

	@Override
	public void link( Char ch ){
		int lv = clampedLevel( ch );
		if (lv != appliedLevel){
			applyFrames( lv );
		}
		super.link( ch );
		play( idle );
	}

	@Override
	public void update(){
		if (ch != null){
			int lv = clampedLevel( ch );
			if (lv != appliedLevel){
				applyFrames( lv );
				play( idle );
			}
		}
		super.update();
	}

	@Override
	public void onComplete( Animation anim ){
		super.onComplete( anim );
		//攻击只播一遍，收招后回到待机
		if (anim == zap){
			play( idle );
		}
	}

	@Override
	public void turnTo( int from, int to ){
		//防御塔不转向
	}
}
