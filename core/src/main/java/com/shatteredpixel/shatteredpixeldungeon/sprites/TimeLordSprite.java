/*
 * 时间领主精灵（24×24，贴图 time_lord.png 480×24 / 20 帧）。
 * 帧布局：idle 0-3 / run 4-7 / attack 8-10 / zap(施法) 11-13 / skill 14-15 / die 16-19。
 * 另支持 introForm()：进层演出期间临时切换为 矮人国王/矮人武僧/邪恶矮人战士/监狱守卫/骷髅 的现成贴图
 * （仅换贴图+重建帧，不改动任何现有精灵类）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;

public class TimeLordSprite extends MobSprite {

	//强化普攻预告：头顶红色上下漂浮的镰刀（与亡灵女王同款）
	private ItemSprite sickleMark = null;
	private float markTime = 0f;

	/** 强化普攻预告：下一次攻击将是强化普攻时，头顶显示红色漂浮战镰。 */
	public void showScytheMark( boolean show ) {
		if (show) {
			if (sickleMark == null && parent != null) {
				sickleMark = new ItemSprite( ItemSpriteSheet.WAR_SCYTHE, null );
				sickleMark.hardlight( 0xFF5555 );
				parent.add( sickleMark );
				markTime = 0f;
			}
		} else if (sickleMark != null) {
			sickleMark.killAndErase();
			sickleMark = null;
		}
	}

	@Override
	public void update() {
		super.update();
		//战镰预告：上下略微漂浮
		if (sickleMark != null) {
			markTime += Game.elapsed;
			sickleMark.x = x + width() * 0.5f - 8f;
			sickleMark.y = y - 14f + (float)Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	@Override
	public void kill() {
		showScytheMark( false );
		super.kill();
	}

	// 演出形态
	public static final int FORM_KING     = 0;
	public static final int FORM_MONK     = 1;
	public static final int FORM_WARRIOR  = 2;
	public static final int FORM_GUARD    = 3;
	public static final int FORM_SKELETON = 4;
	public static final int FORM_LORD     = 5;

	public TimeLordSprite() {
		super();
		buildLord();
	}

	/** 恢复为时间领主本体的四组动画。 */
	private void buildLord() {
		texture( Assets.Sprites.TIME_LORD );
		TextureFilm frames = new TextureFilm( texture, 24, 24 );

		idle = new Animation( 10, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 14, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10 );

		zap = new Animation( 10, false );
		zap.frames( frames, 11, 12, 13 );

		die = new Animation( 10, false );
		die.frames( frames, 16, 17, 18, 19 );

		play( idle );
	}

	/** 演出形态切换：换贴图 + 重建 idle（其余动画复用 idle，木偶只播待机）。 */
	public void introForm( int form ) {
		String path;
		int fw, fh;
		Integer[] idleFrames;
		switch (form) {
			case FORM_KING:     path = Assets.Sprites.KING;              fw = 16; fh = 16; idleFrames = new Integer[]{0, 1, 2}; break;
			case FORM_MONK:     path = Assets.Sprites.MONK;              fw = 15; fh = 14; idleFrames = new Integer[]{1, 0, 1, 2}; break;
			case FORM_WARRIOR:  path = Assets.Sprites.EVIL_DWARF_WARRIOR;fw = 16; fh = 16; idleFrames = new Integer[]{0, 1, 2, 3}; break;
			case FORM_GUARD:    path = Assets.Sprites.GUARD;             fw = 12; fh = 16; idleFrames = new Integer[]{0, 0, 0, 1}; break;
			case FORM_SKELETON: path = Assets.Sprites.SKELETON;          fw = 12; fh = 15; idleFrames = new Integer[]{0, 0, 0, 0, 1, 2, 3}; break;
			default:            buildLord(); return;
		}

		texture( path );
		TextureFilm frames = new TextureFilm( texture, fw, fh );
		idle = new Animation( 10, true ).frames( frames, (Object[]) idleFrames );
		run = idle;
		attack = idle;
		zap = idle;
		//die 必须是独立对象：CharSprite.play 会因 curAnim==die 而拒绝播放新动画，
		//木偶形态下若与 idle 共用同一对象会导致形态切换后动画不刷新（表现为贴图不动/空白）。
		die = new Animation( 10, false ).frames( frames, (Object[]) idleFrames );
		play( idle, true );
	}
}