/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 暴击命中特效：物理 / 法术各一套 32x32 × 8 帧图集（A 组手绘素材）
 * 尺寸随伤害线性放大：1.0 格（低伤害）→ 2.5 格（1000 伤害封顶）。
 * 纯表现，不参与任何数值结算，播放完毕自行销毁。
 * 物理暴击由 Char.attack 的 affixCrit 命中处触发；法术暴击由「珠光护手」判定处触发。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;

public class CritFx extends MovieClip {

	private static final int FW = 32;
	private static final int FH = 32;
	private static final int FPS = 18;

	/**
	 * 特效边长（格）：最小 1.0 格，1000 点伤害时达到最大 2.5 格。
	 * 2026-10-30 玩家口径：物理/法术两套暴击特效都太小，基础尺寸整体放大（原 0.6~1.5 格）。
	 */
	private static final float MIN_TILES = 1.0f;
	private static final float MAX_TILES = 2.5f;
	private static final float FULL_DAMAGE = 1000f;

	private static TextureFilm physFilm;
	private static Animation physAnim;
	private static TextureFilm magicFilm;
	private static Animation magicAnim;

	public CritFx( boolean magic ){
		super( magic ? Assets.Sprites.CRIT_MAGIC : Assets.Sprites.CRIT_PHYS );
		if (magic){
			if (magicFilm == null){
				magicFilm = new TextureFilm( texture, FW, FH );
				magicAnim = new Animation( FPS, false ).frames( magicFilm, 0, 1, 2, 3, 4, 5, 6, 7 );
			}
			play( magicAnim, true );
		} else {
			if (physFilm == null){
				physFilm = new TextureFilm( texture, FW, FH );
				physAnim = new Animation( FPS, false ).frames( physFilm, 0, 1, 2, 3, 4, 5, 6, 7 );
			}
			play( physAnim, true );
		}
	}

	@Override
	public void update(){
		super.update();
		if (finished){
			killAndErase();
		}
	}

	private void init( Visual target, int damage ){
		revive();
		float tiles = MIN_TILES + (MAX_TILES - MIN_TILES)
				* Math.min( 1f, Math.max( 0, damage ) / FULL_DAMAGE );
		scale.set( tiles * 16f / FW );
		point( target.center( this ) );
	}

	/**
	 * 在目标身上播放一次暴击特效。
	 *
	 * @param ch     受击目标（需要已经在场景里，否则不播放）
	 * @param damage 本次暴击的实际伤害值，用于决定特效大小
	 * @param magic  true = 法术暴击（紫青法阵），false = 物理暴击（金白刀光）
	 */
	public static void show( Char ch, int damage, boolean magic ){
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		Group parent = ch.sprite.parent;
		CritFx fx = new CritFx( magic );
		fx.init( ch.sprite, damage );
		parent.add( fx );
		parent.bringToFront( fx );
	}
}
