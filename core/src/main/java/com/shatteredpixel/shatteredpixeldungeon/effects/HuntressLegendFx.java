package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

/** 女猎手传说皮肤的装甲技。只消费已经确定的落点，不抽随机数、不接管战斗结算。 */
public final class HuntressLegendFx extends Image {

	// 6 列透明图集。锚点为图集内像素；动作按秒，跟随动画加速设置。
	private enum Clip {
		SUN( Assets.Effects.HUNTRESS_SUN, 188, 72, 18, 94, 36, 0.68f ),
		MARK( Assets.Effects.HUNTRESS_MARK, 156, 52, 18, 78, 26, 0.68f ),
		RAIN_HIT( Assets.Effects.HUNTRESS_RAIN_HIT, 64, 64, 12, 32, 32, 0.28f ),
		BLADE_HIT( Assets.Effects.HUNTRESS_BLADE_HIT, 72, 80, 12, 36, 40, 0.30f ),
		NATURE( Assets.Effects.HUNTRESS_NATURE, 208, 192, 36, 104, 126, 1.50f ),
		HAWK( Assets.Effects.HUNTRESS_HAWK, 208, 176, 30, 104, 85, 1.12f );

		final String path;
		final int w, h, count, ox, oy;
		final float duration;

		Clip( String path, int w, int h, int count, int ox, int oy, float duration ){
			this.path = path;
			this.w = w;
			this.h = h;
			this.count = count;
			this.ox = ox;
			this.oy = oy;
			this.duration = duration;
		}
	}

	private final Clip clip;
	private final Char follow;
	private final int cell;
	private float time;
	private int index;
	private final float duration;

	public static boolean enabled( Hero hero ){
		return hero != null && hero == Dungeon.hero && hero.heroClass == HeroClass.HUNTRESS
				&& hero.sprite instanceof HeroSprite && hero.sprite.parent != null
				&& Game.instance != null && Game.scene() instanceof GameScene && !Game.switchingScene()
				&& HeroSkin.huntressLegendEquipped()
				&& hero.sprite.texture == TextureCache.get( Assets.Sprites.HUNTRESS_SKIN_LEGEND );
	}

	private static boolean seen( int cell ){
		return Dungeon.level != null && Dungeon.level.heroFOV != null && cell >= 0
				&& cell < Dungeon.level.heroFOV.length && Dungeon.level.heroFOV[cell];
	}

	private HuntressLegendFx( Clip clip, float x, float y, float size, Char follow, int cell ){
		super( clip.path, 0, 0, clip.w, clip.h );
		this.clip = clip;
		this.follow = follow;
		this.cell = cell;
		// 箭雨的落箭和环阵共用原始落箭节奏，不能随英雄动作提前消失。
		duration = clip.duration / (clip != Clip.SUN && clip != Clip.MARK
				&& SPDSettings.snowfieldAnimSpeed() ? 2.857f : 1f);
		scale.set( size );
		at( x, y );
	}

	private void at( float cx, float cy ){
		x = cx - clip.ox * scale.x;
		y = cy - clip.oy * scale.y;
	}

	// 这些图层不会进回收池。仅从 Group 移除会把顶点缓冲留在全局列表中。
	private void finish(){
		killAndErase();
		destroy();
	}

	@Override
	public void update(){
		super.update();
		time += Game.elapsed;
		if (time >= duration || (cell >= 0 && !seen( cell ))){
			finish();
			return;
		}
		if (follow != null){
			if (follow.sprite == null || follow.sprite.parent == null || !follow.isAlive()){
				finish();
				return;
			}
			visible = follow.sprite.visible;
			at( follow.sprite.x + follow.sprite.width() / 2f, follow.sprite.y + follow.sprite.height() / 2f );
		}
		int next = Math.min( clip.count - 1, (int)(time * clip.count / duration) );
		if (next != index){
			index = next;
			frame( index % 6 * clip.w, index / 6 * clip.h, clip.w, clip.h );
		}
	}

	public static void nature( Hero hero ){
		if (!enabled( hero ) || !hero.sprite.visible) return;
		PointF c = hero.sprite.center();
		GameScene.effect( new HuntressLegendFx( Clip.NATURE, c.x, c.y, 0.40f, hero, -1 ) );
	}

	public static void hawk( Hero hero, Char ally ){
		if (!enabled( hero ) || !seen( ally.pos )) return;
		PointF c = DungeonTilemap.raisedTileCenterToWorld( ally.pos );
		GameScene.effect( new HuntressLegendFx( Clip.HAWK, c.x, c.y - 8, 0.36f, null, ally.pos ) );
	}

	static void sun( int center, int radius ){
		if (!seen( center )) return;
		PointF c = DungeonTilemap.tileCenterToWorld( center );
		float diameter = (2 * radius + 1) * DungeonTilemap.SIZE;
		GameScene.floorEffect( new HuntressLegendFx( Clip.MARK, c.x, c.y, diameter / 128f, null, center ) );
		GameScene.effect( new HuntressLegendFx( Clip.SUN, c.x, c.y - 51, diameter / 146f, null, center ) );
	}

	static void rainHit( PointF target ){
		GameScene.effect( new HuntressLegendFx( Clip.RAIN_HIT, target.x, target.y, 0.31f, null, -1 ) );
	}

	/** 复用原来的投射物、飞行时间、回调与回收机制。曲线只是绘制时的垂直偏移。 */
	public static final class Blade extends MissileSprite {
		private final Image blade = new Image( Assets.Effects.HUNTRESS_BLADE );
		private float startX, startY, dx, dy, len, bend;
		private int endCell;

		public Blade(){
			blade.origin.set( 66, 16 );
			blade.scale.set( 0.40f );
		}

		@Override
		public void reset( com.watabou.noosa.Visual from, int to, Item item, Callback listener ){
			endCell = to;
			PointF start = from.center();
			PointF end = DungeonTilemap.raisedTileCenterToWorld( to );
			startX = start.x;
			startY = start.y;
			dx = end.x - startX;
			dy = end.y - startY;
			len = Math.max( 1f, (float)Math.sqrt( dx * dx + dy * dy ) );
			bend = Math.min( 10f, len * 0.17f ) * (dy > 0 ? 1 : -1);
			super.reset( from, to, item, listener );
		}

		@Override
		public void draw(){
			float cx = x + width() * 0.5f;
			float cy = y + height() * 0.5f;
			float u = Math.max( 0, Math.min( 1, ((cx - startX) * dx + (cy - startY) * dy) / (len * len) ) );
			float arc = 4 * u * (1 - u) * bend / len;
			float slope = 4 * (1 - 2 * u) * bend / len;
			blade.x = cx - dy * arc - blade.origin.x;
			blade.y = cy + dx * arc - blade.origin.y;
			blade.angle = (float)Math.toDegrees( Math.atan2( dy + dx * slope, dx - dy * slope ) );
			blade.camera = camera();
			blade.draw();
		}

		@Override
		public void onComplete( Tweener tweener ){
			try {
				if (seen( endCell )){
					PointF hit = DungeonTilemap.raisedTileCenterToWorld( endCell );
					GameScene.effect( new HuntressLegendFx( Clip.BLADE_HIT, hit.x, hit.y, 0.40f, null, endCell ) );
				}
			} finally {
				super.onComplete( tweener );
			}
		}

		@Override
		public void destroy(){
			blade.destroy();
			super.destroy();
		}
	}
}
