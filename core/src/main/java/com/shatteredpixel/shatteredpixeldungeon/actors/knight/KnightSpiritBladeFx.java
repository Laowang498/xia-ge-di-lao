/*
 * 骑士·圣骑士之英灵 / 巨大化的光刃拖尾特效。
 *
 * 用户参考图：黄色月牙形光刃，向右飞行并留下拖尾。
 * 本类不依赖外部美术文件，运行时用 Pixmap 生成 24×24 月牙纹理，
 * 沿 Ballistica 路径飞行，并周期性生成逐渐淡出的残影形成拖尾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.Iterator;

public class KnightSpiritBladeFx extends Group {

	private static final int TEX_SIZE = 32;
	private static final float DURATION = 0.26f;
	private static final float TRAIL_INTERVAL = 0.028f;
	private static final float TRAIL_LIFE = 0.20f;

	private static SmartTexture texture;

	private final ArrayList<PointF> points = new ArrayList<>();
	private final ArrayList<Image> trail = new ArrayList<>();
	private final ArrayList<Float> trailAge = new ArrayList<>();

	private Image blade;
	private final SmartTexture oriel;
	private float elapsed = 0f;
	private float trailTimer = 0f;
	private int color;
	private boolean finishedBlade = false;
	/** 真实时间延迟（秒）：多段剑光在同一场景特效里错开起飞，避免 Actor 回合时间导致完全重叠。 */
	private float startDelay = 0f;
	private boolean launched = false;
	private boolean playLaunchSound = false;

	/** 光刃经过的格子：飞到该格时才结算伤害（不再在攻击瞬间一次性结算）。 */
	private ArrayList<Integer> hitCells;
	private HitListener hitListener;
	private int hitIndex = 0;
	private Callback onFinished;
	private boolean finishedCallback = false;

	public interface HitListener {
		void onHit( int cell );
	}

	private KnightSpiritBladeFx( ArrayList<PointF> path, int color, CharSprite source ) {
		super();
		this.points.addAll( path );
		this.color = color;

		oriel = KnightOrielFx.enabled(source) ? KnightOrielFx.art(color == 0xFFFFCC ? "giant_blade" : "spirit_blade") : null;
		blade = new Image(oriel == null ? texture() : oriel);
		blade.origin.set( blade.width() / 2f, blade.height() / 2f );
		if (oriel == null) blade.hardlight( color );
		add( blade );
		placeBlade( 0f );
	}

	private static SmartTexture texture() {
		if (texture == null) {
			Pixmap pixmap = new Pixmap( TEX_SIZE, TEX_SIZE, Pixmap.Format.RGBA8888 );
			pixmap.setColor( 0xFFFFFFFF );
			float cx = 16f, cy = 16f;
			for (int y = 0; y < TEX_SIZE; y++) {
				for (int x = 0; x < TEX_SIZE; x++) {
					float dx = x + 0.5f - cx;
					float dy = y + 0.5f - cy;
					float r = (float) Math.sqrt( dx * dx + dy * dy );
					double ang = Math.atan2( dy, dx );
					// 右侧月牙：半径 10~15.5、角度 ±66°，像素风弧带
					if (r >= 10f && r <= 15.5f && Math.abs( ang ) <= 1.15) {
						pixmap.drawPixel( x, y );
					}
				}
			}
			texture = new SmartTexture( pixmap );
		}
		return texture;
	}

	private PointF pointAt( float t ) {
		if (points.isEmpty()) return new PointF();
		if (points.size() == 1) return points.get( 0 );
		float pos = t * (points.size() - 1);
		int idx = Math.min( (int) Math.floor( pos ), points.size() - 2 );
		float frac = pos - idx;
		PointF a = points.get( idx );
		PointF b = points.get( idx + 1 );
		return new PointF( a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac );
	}

	private float angleAt( float t ) {
		if (points.size() < 2) return 0f;
		float pos = t * (points.size() - 1);
		int idx = Math.min( (int) Math.floor( pos ), points.size() - 2 );
		PointF a = points.get( idx );
		PointF b = points.get( idx + 1 );
		return (float) (Math.atan2( b.y - a.y, b.x - a.x ) * 180 / Math.PI);
	}

	private void placeBlade( float t ) {
		PointF p = pointAt( t );
		blade.x = p.x - blade.width() / 2f;
		blade.y = p.y - blade.height() / 2f;
		blade.angle = angleAt( t );
	}

	private void spawnTrail( float t ) {
		PointF p = pointAt( t );
		Image ghost = new Image( oriel == null ? texture() : oriel );
		ghost.origin.set( ghost.width() / 2f, ghost.height() / 2f );
		if (oriel == null) ghost.hardlight( color );
		ghost.x = p.x - ghost.width() / 2f;
		ghost.y = p.y - ghost.height() / 2f;
		ghost.angle = angleAt( t );
		ghost.alpha( 0.75f );
		add( ghost );
		trail.add( ghost );
		trailAge.add( 0f );
	}

	@Override
	public void update() {
		super.update();

		float dt = Game.elapsed;

		// 延迟起飞：等待期间整段特效不绘制，时间到后从头播放
		if (!launched) {
			if (startDelay > 0f) {
				startDelay -= dt;
				if (startDelay > 0f) return;
			}
			launched = true;
			blade.visible = true;
			//每发射一次光刃播放一次发射音效（多段光斩各自独立）
			if (playLaunchSound) {
				Sample.INSTANCE.play( Assets.Sounds.RAY, 0.7f, 1.35f );
			}
		}

		if (!finishedBlade) {
			elapsed += dt;
			float t = Math.min( 1f, elapsed / DURATION );
			placeBlade( t );

			//光刃飞到某一格时结算该格伤害（有飞行间隔，命中才生效）
			if (hitCells != null && hitListener != null) {
				while (hitIndex < hitCells.size()
						&& t >= (hitIndex + 1f) / hitCells.size() - 0.0001f) {
					int cell = hitCells.get( hitIndex++ );
					hitListener.onHit( cell );
				}
			}

			trailTimer += dt;
			while (trailTimer >= TRAIL_INTERVAL) {
				trailTimer -= TRAIL_INTERVAL;
				spawnTrail( t );
			}

			if (t >= 1f) {
				finishedBlade = true;
				blade.visible = false;
			}
		}

		// 残影老化：逐渐透明、略微放大，形成拖尾
		Iterator<Image> it = trail.iterator();
		Iterator<Float> ageIt = trailAge.iterator();
		while (it.hasNext()) {
			Image ghost = it.next();
			float age = ageIt.next() + dt;
			if (age >= TRAIL_LIFE) {
				it.remove();
				ageIt.remove();
				ghost.killAndErase();
			} else {
				int idx = trail.indexOf( ghost );
				trailAge.set( idx, age );
				float k = age / TRAIL_LIFE;
				ghost.alpha( 0.75f * (1f - k) );
				float s = 0.9f + 0.5f * k;
				ghost.scale.set( s, s );
			}
		}

		if (finishedBlade && trail.isEmpty()) {
			if (!finishedCallback) {
				finishedCallback = true;
				if (onFinished != null) onFinished.call();
			}
			killAndErase();
		}
	}

	/** 沿弹道格序列播放一次光刃拖尾。 */
	public static void show( CharSprite source, ArrayList<Integer> cells, int color ) {
		if (source == null || source.parent == null || cells == null || cells.isEmpty()) return;

		ArrayList<PointF> pts = pathPoints( source, cells );
		if (pts.size() < 2) return;

		KnightSpiritBladeFx fx = new KnightSpiritBladeFx( pts, color, source );
		source.parent.add( fx );
	}

	/** 延迟 delay 秒后发射一次带伤害判定的光刃：每飞过一格才结算该格，音效每发射一次播一次。 */
	public static void launchWave( CharSprite source, ArrayList<Integer> cells, int color,
			float delay, HitListener listener, Callback onFinished ) {
		launchWave( source, null, cells, color, delay, listener, onFinished );
	}

	/** 指定起点（传奇之刃反弹时从墙面格起飞），其余同 launchWave。 */
	public static void launchWave( CharSprite source, PointF start, ArrayList<Integer> cells, int color,
			float delay, HitListener listener, Callback onFinished ) {
		if (source == null || source.parent == null || cells == null || cells.isEmpty()) return;

		ArrayList<Integer> valid = new ArrayList<>();
		ArrayList<PointF> pts = new ArrayList<>();
		pts.add( start != null ? start : source.center() );
		for (int cell : cells) {
			if (cell < 0 || cell >= com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.length()) continue;
			valid.add( cell );
			pts.add( DungeonTilemap.tileCenterToWorld( cell ) );
		}
		if (pts.size() < 2) return;

		KnightSpiritBladeFx fx = new KnightSpiritBladeFx( pts, color, source );
		fx.hitCells = valid;
		fx.hitListener = listener;
		fx.onFinished = onFinished;
		fx.playLaunchSound = true;
		if (delay > 0f) {
			fx.startDelay = delay;
			fx.blade.visible = false;
		}
		source.parent.add( fx );
	}

	private static ArrayList<PointF> pathPoints( CharSprite source, ArrayList<Integer> cells ) {
		ArrayList<PointF> pts = new ArrayList<>();
		pts.add( source.center() );
		for (int cell : cells) {
			if (cell < 0 || cell >= com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.length()) continue;
			pts.add( DungeonTilemap.tileCenterToWorld( cell ) );
		}
		return pts;
	}
}