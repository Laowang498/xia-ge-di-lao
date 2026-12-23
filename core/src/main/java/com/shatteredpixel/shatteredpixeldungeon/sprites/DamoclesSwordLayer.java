/*
 * 虾哥地牢 —— 达克摩斯之剑「头顶悬剑」渲染图层（HeroSprite 子挂载）
 *
 * 玩家口径（2026-10-29）：
 *  - 复用黑暗之剑一阶图标（ItemSpriteSheet.DARK_SWORD_FORM1），不新增图集；
 *  - 剑尖垂直朝下：图标原生是右上 45° 斜放（剑尖朝上），旋转 180° 后即剑尖朝下（angle = 135°）；
 *  - 悬在英雄头顶上方，轻微上下浮动；英雄死亡时淡出；
 *  - 是否显示只看「背包里是否持有该剑」，读档后自动恢复，不存独立布尔值。
 *
 * 结构照抄 JianXianSwordLayer（同一套子挂载约定）：由 HeroSprite.draw() 在本体之后绘制。
 * 坐标系：host.width()/host.height() 已是宿主显示尺寸（含缩放），普通角色 16px、剑仙 27px 都适用。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword;
import com.watabou.noosa.Game;

class DamoclesSwordLayer {

	/** 悬剑显示缩放（16px 图标缩到约 13px） */
	private static final float SWORD_SCALE = 0.8f;

	/** 剑尖朝下的旋转角：图标原生右上 45°（剑尖朝上），再转 180° 即竖直朝下 */
	private static final float DOWN_ANGLE = 135f;

	/** 剑底边距英雄头顶的间隙（显示像素） */
	private static final float HOVER_GAP = 7f;

	/** 上下浮动幅度与速度 */
	private static final float BOB_AMP = 1.2f;
	private static final float BOB_SPEED = 2.2f;

	/** 死亡淡出速度（每秒衰减比例） */
	private static final float FADE_SPEED = 2.5f;

	private final ItemSprite sword;
	private float fade = 1f;

	DamoclesSwordLayer() {
		sword = new ItemSprite( ItemSpriteSheet.DARK_SWORD_FORM1 );
		//绕剑中心旋转：朝下姿态必须以中心为轴，否则会甩出半个剑身
		sword.originToCenter();
	}

	/**
	 * 每帧摆位。
	 *
	 * @return 本帧是否该画；未持剑 / 宿主不可见 / 死亡淡出完毕返回 false
	 */
	synchronized boolean follow( CharSprite host ) {
		if (host == null || !host.visible) {
			return false;
		}
		if (Dungeon.hero == null || DamoclesSword.carriedBy( Dungeon.hero ) == null) {
			fade = 1f;
			return false;
		}

		if (host.ch != null && !host.ch.isAlive()) {
			fade = Math.max( 0f, fade - Game.elapsed * FADE_SPEED );
			if (fade <= 0f) {
				return false;
			}
		} else {
			fade = 1f;
		}

		float w = host.width();
		float h = host.height();
		float cx = host.x + w * 0.5f;
		float cy = host.y + h * 0.5f;
		float bob = (float) Math.sin( Game.timeTotal * BOB_SPEED ) * BOB_AMP;

		sword.visible = true;
		sword.camera = host.camera();
		sword.scale.set( SWORD_SCALE );
		sword.alpha( fade );
		//翻转会把旋转方向带偏，因此固定不翻转，剑锋始终垂直朝下
		sword.flipHorizontal = false;
		sword.angle = DOWN_ANGLE;
		//width()/height() 已含缩放，居中不能再乘 scale
		sword.x = cx - sword.width() * 0.5f;
		sword.y = cy - h * 0.5f - HOVER_GAP + bob - sword.height() * 0.5f;

		return true;
	}

	void draw() {
		sword.draw();
	}
}
