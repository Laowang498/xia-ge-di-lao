/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2023 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 主界面皮肤背景：整屏 cover 铺满 + 程序化暗角 + 氛围粒子。
 * 仅用于皮肤 A/B；经典皮肤继续使用 {@link TitleBackground}。
 */
public class TitleSkinBackground extends Component {

	/** 暗角纹理全局缓存（64×64，一次生成，所有场景实例共用） */
	private static SmartTexture vignetteTex;
	/** 暗角在屏幕上的覆盖 Image 由各实例持有，纹理不随实例销毁 */
	private static final int VIG_SIZE = 64;

	private final int skin;

	private final ArrayList<ColorBlock> particles = new ArrayList<>();
	private final ArrayList<Float> speeds = new ArrayList<>();
	private final ArrayList<Float> phases = new ArrayList<>();
	private final ArrayList<Float> baseAlpha = new ArrayList<>();

	public TitleSkinBackground( int width, int height, int skin ){
		super();
		x = y = 0;
		this.width = width;
		this.height = height;
		this.skin = skin;

		boolean landscape = width > height;

		//背景：cover 缩放，保证铺满且不变形
		Image backdrop = new Image( TitleSkin.background( skin, landscape ) );
		float sc = Math.max( width / backdrop.width, height / backdrop.height );
		backdrop.scale.set( sc );
		backdrop.x = (width - backdrop.width())/2f;
		backdrop.y = (height - backdrop.height())/2f;
		add( backdrop );

		//暗角：径向渐变，压暗四周、突出中央
		Image vignette = new Image( vignetteTexture() );
		vignette.scale.set( width / (float)VIG_SIZE, height / (float)VIG_SIZE );
		vignette.x = 0;
		vignette.y = 0;
		add( vignette );

		setupParticles( width, height );
	}

	/** 一次性构建 64×64 径向暗角纹理（中心透明 → 边缘黑） */
	private static SmartTexture vignetteTexture(){
		if (vignetteTex == null){
			Pixmap pm = new Pixmap( VIG_SIZE, VIG_SIZE, Pixmap.Format.RGBA8888 );
			pm.setColor( 0, 0, 0, 0 );
			pm.fill();
			for (int y = 0; y < VIG_SIZE; y++){
				for (int x = 0; x < VIG_SIZE; x++){
					float dx = (x + 0.5f) / VIG_SIZE * 2f - 1f;
					float dy = (y + 0.5f) / VIG_SIZE * 2f - 1f;
					float d = (float)Math.sqrt( dx*dx + dy*dy );
					float t = (d - 0.55f) / 0.55f;
					float a = t <= 0 ? 0 : Math.min( 1f, t * t );
					pm.setColor( 0f, 0f, 0f, a * 0.78f );
					pm.drawPixel( x, y );
				}
			}
			vignetteTex = new SmartTexture( pm, Texture.LINEAR, Texture.CLAMP, false );
		}
		return vignetteTex;
	}

	private void setupParticles( int width, int height ){
		int count = (int)(width * height / 26000f);
		count = Math.max( 16, Math.min( 34, count ) );

		for (int i = 0; i < count; i++){
			float size;
			int color;
			if (skin == TitleSkin.DRAGON){
				//火星：偏红、略大、快速上浮
				size = Random.Float( 1.8f, 3.6f );
				color = Random.Float() < 0.35f ? 0xFFD08A : 0xFF7A3C;
			} else if (skin == TitleSkin.INTERACTIVE){
				//萤火：翠绿偏白，中等大小，缓慢飘动
				size = Random.Float( 1.4f, 3.0f );
				color = Random.Float() < 0.45f ? 0xB6F0D8 : 0x62E0B0;
			} else if (skin == TitleSkin.CTHULHU){
				//青绿孢子/余烬：介于 A 的慢与 B 的快之间
				size = Random.Float( 1.2f, 2.8f );
				color = Random.Float() < 0.55f ? 0xB6F0D8 : 0x63E8C8;
			} else {
				//青尘：偏青白、细小、缓慢上浮
				size = Random.Float( 1.2f, 2.8f );
				color = Random.Float() < 0.4f ? 0xB2E8EE : 0x78D2DC;
			}
			ColorBlock p = new ColorBlock( size, size, 0xFF000000 | color );
			p.x = Random.Float( 0, width );
			p.y = Random.Float( 0, height );
			float a = Random.Float( 0.25f, 0.62f );
			p.alpha( a );
			baseAlpha.add( a );
			particles.add( p );
			speeds.add( skin == TitleSkin.DRAGON ? Random.Float( 26f, 62f )
					: (skin == TitleSkin.CTHULHU ? Random.Float( 10f, 26f ) : Random.Float( 7f, 18f )) );
			phases.add( Random.Float( 0, 6.283f ) );
			add( p );
		}
	}

	@Override
	public void update(){
		super.update();
		float dt = Game.elapsed;
		float t = Game.timeTotal;

		for (int i = 0; i < particles.size(); i++){
			ColorBlock p = particles.get( i );
			//上浮 + 轻微横向飘移
			p.y -= speeds.get( i ) * dt;
			p.x += (skin == TitleSkin.DRAGON ? 6f : 2.5f) * dt * (float)Math.sin( t * 0.6f + phases.get( i ) );
			if (p.y < -8){
				p.y = height + Random.Float( 0, 24 );
				p.x = Random.Float( 0, width );
			}
			if (p.x < -8) p.x = width + 4;
			if (p.x > width + 8) p.x = -4;

			//闪烁：亮度呼吸感
			float flick = 0.55f + 0.45f * (float)Math.sin( t * 1.6f + phases.get( i ) );
			p.alpha( baseAlpha.get( i ) * flick );
		}
	}
}
