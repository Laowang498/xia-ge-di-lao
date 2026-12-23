/*
 * 骷髅自爆兵爆炸特效（2026-11-28）。
 *
 * 圆形冲击环 + 火球，从爆心逐渐扩大到 1 格半径后淡出，
 * 贴图全部运行时 Pixmap 代码绘制（画法复用 MechaSelfDestructFx 的环/渐变），不占美术资源。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

public class HomeExplosionFx extends Group {

	private static final int SIZE = 64;   //贴图边长
	private static final int RAD = 28;    //贴图内圆半径
	private static final float LIFE = 0.45f;

	private static SmartTexture ringTex;
	private static SmartTexture glowTex;

	private final Image glow, ring, skeleton;
	private final float radius;
	private float t;
	/** 播完置 true，由场景回收。 */
	public boolean done;

	/** cx/cy = 爆心世界坐标（像素），radius = 1 格半径（像素）。 */
	public HomeExplosionFx( float cx, float cy, float radius ){
		this( cx, cy, radius, false );
	}

	public HomeExplosionFx( float cx, float cy, float radius, boolean skeletonBurst ){
		this.radius = radius;
		skeleton = skeletonBurst ? new Image( "environment/home_skeleton_burst.png" ) : null;
		if (skeleton != null){
			glow = ring = null;
			skeleton.texture.filter( Texture.NEAREST, Texture.NEAREST );
			float scale = radius / 24f;
			skeleton.scale.set( scale );
			skeleton.x = cx - 38f * scale;
			skeleton.y = cy - 36f * scale;
			skeletonFrame( 0 );
			add( skeleton );
			return;
		}
		glow = centered( glowSheet(), cx, cy );
		ring = centered( ringSheet(), cx, cy );
		add( glow );
		add( ring );
	}

	public void update( float dt ){
		t += dt;
		if (skeleton != null){
			done = t >= 0.75f;
			if (!done) skeletonFrame( (int)(t * 20f) );
			return;
		}
		float u = Math.min( 1f, t / LIFE );

		//火球：快速膨胀，后半程淡出
		glow.scale.set( 0.2f + (float)Math.sqrt( u ) * (radius * 1.9f / SIZE) );
		glow.alpha( 0.9f * (1f - u * u) );

		//冲击环：扩散到正好 1 格半径
		ring.scale.set( 0.15f + u * (radius * 2f / (RAD * 2f)) );
		ring.alpha( 0.95f * (1f - u) );

		if (t >= LIFE) done = true;
	}

	private void skeletonFrame( int frame ){
		skeleton.frame( skeleton.texture.uvRect( frame % 4 * 76, frame / 4 * 58,
				(frame % 4 + 1) * 76, (frame / 4 + 1) * 58 ) );
	}

	private static Image centered( SmartTexture tex, float cx, float cy ){
		Image img = new Image( tex );
		img.origin.set( tex.width / 2f, tex.height / 2f );
		img.x = cx - tex.width / 2f;
		img.y = cy - tex.height / 2f;
		return img;
	}

	/** 冲击环：金白内圈 → 橙 → 深橙描边，中心透明。 */
	private static SmartTexture ringSheet(){
		if (ringTex == null){
			Pixmap pixmap = new Pixmap( SIZE, SIZE, Pixmap.Format.RGBA8888 );
			int c = SIZE / 2;
			for (int y = 0; y < SIZE; y++){
				for (int x = 0; x < SIZE; x++){
					float d = (float)Math.sqrt( (x - c) * (x - c) + (y - c) * (y - c) );
					if (d > RAD) continue;
					float u = d / RAD;
					if (u > 0.86f){
						pixmap.setColor( 0.62f, 0.20f, 0.06f, (u - 0.86f) / 0.14f * 0.75f );
					} else if (u > 0.66f){
						pixmap.setColor( 1f, 0.55f, 0.16f, 0.9f );
					} else if (u > 0.48f){
						pixmap.setColor( 1f, 0.82f, 0.38f, 0.95f );
					} else if (u > 0.36f){
						pixmap.setColor( 1f, 0.97f, 0.82f, (0.48f - u) / 0.12f );
					} else {
						continue; //内圈透明
					}
					pixmap.drawPixel( x, y );
				}
			}
			ringTex = new SmartTexture( pixmap );
		}
		return ringTex;
	}

	/** 火球：白热核心 → 金 → 橙红外焰的径向渐变圆。 */
	private static SmartTexture glowSheet(){
		if (glowTex == null){
			Pixmap pixmap = new Pixmap( SIZE, SIZE, Pixmap.Format.RGBA8888 );
			int c = SIZE / 2;
			for (int y = 0; y < SIZE; y++){
				for (int x = 0; x < SIZE; x++){
					float d = (float)Math.sqrt( (x - c) * (x - c) + (y - c) * (y - c) ) / (SIZE / 2f);
					if (d > 1f) continue;
					float a = 1f - d;
					if (d < 0.32f){
						pixmap.setColor( 1f, 1f, 0.95f, a );
					} else if (d < 0.62f){
						pixmap.setColor( 1f, 0.86f, 0.42f, a * 0.95f );
					} else {
						pixmap.setColor( 1f, 0.45f, 0.12f, a * 0.75f );
					}
					pixmap.drawPixel( x, y );
				}
			}
			glowTex = new SmartTexture( pixmap );
		}
		return glowTex;
	}
}
