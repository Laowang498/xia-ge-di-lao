/*
 * 骑士·盾牌血量条（头顶显示）。
 *
 * 用户实机反馈：
 *  - 旧版条挂在角色帧顶部，离头顶太远、且是纯白色一根线，不美观；
 *  - 横向以角色帧（含剑）居中，导致条整体右偏。
 * 现改为：以「所在格中心」横向居中，纵向贴近头盔上沿；
 * 深色描边 + 深底 + 金色填充 + 顶部高光，宽度缩短到 14px。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;

public class KnightShieldBar extends Group {

	/** 条内容宽度（不含描边）。 */
	private static final float WIDTH = 14f;
	private static final float HEIGHT = 3f;
	private static final float BORDER = 1f;

	private static KnightShieldBar instance;

	private ColorBlock border;
	private ColorBlock bg;
	private ColorBlock fill;
	private ColorBlock shine;

	private KnightShieldBar() {
		super();
		border = new ColorBlock( WIDTH + BORDER * 2f, HEIGHT + BORDER * 2f, 0xFF12100E );
		add( border );
		bg = new ColorBlock( WIDTH, HEIGHT, 0xFF3A2C22 );
		add( bg );
		fill = new ColorBlock( WIDTH, HEIGHT, 0xFFD8A63C );
		add( fill );
		shine = new ColorBlock( WIDTH, 1f, 0xFFF7E3A2 );
		add( shine );
	}

	/** 确保当前场景里存在一条盾牌条（换层/读档后自动重挂）。 */
	public static void ensure() {
		if (!(com.watabou.noosa.Game.scene() instanceof GameScene)) return;
		if (instance == null || instance.parent == null) {
			instance = new KnightShieldBar();
			//自定义 Gizmo 需挂到 GameScene 实例上（GameScene.effect 仅接受 Visual）
			((GameScene) com.watabou.noosa.Game.scene()).add( instance );
		}
	}

	public static void removeBar() {
		if (instance != null) {
			instance.killAndErase();
			instance = null;
		}
	}

	@Override
	public void update() {
		super.update();

		Hero hero = Dungeon.hero;
		KnightShieldBuff buff = hero == null ? null : hero.buff( KnightShieldBuff.class );
		if (hero == null || buff == null || buff.isBroken() || buff.hp <= 0
				|| hero.sprite == null || !hero.sprite.visible) {
			visible = false;
			return;
		}
		visible = true;

		//横向：以所在格中心对齐，避免角色帧含剑导致的整体右偏
		PointF c = DungeonTilemap.raisedTileCenterToWorld( hero.pos );
		float x = c.x - (WIDTH + BORDER * 2f) / 2f;

		//纵向：贴近头盔上沿（骑士帧美术顶部约在 sprite.y+11），巨大化时按缩放补偿
		float scaleUp = Math.max( 0f, hero.sprite.scale.y - 1f );
		float y = hero.sprite.y + 4f - 20f * scaleUp;

		int max = buff.max( hero );
		float pct = max <= 0 ? 0f : Math.min( 1f, buff.hp / (float) max );
		float w = Math.max( 1f, WIDTH * pct );

		border.x = x;
		border.y = y;
		bg.x = x + BORDER;
		bg.y = y + BORDER;
		fill.x = x + BORDER;
		fill.y = y + BORDER;
		fill.size( w, HEIGHT );
		shine.x = fill.x;
		shine.y = fill.y;
		shine.size( w, 1f );
	}
}
