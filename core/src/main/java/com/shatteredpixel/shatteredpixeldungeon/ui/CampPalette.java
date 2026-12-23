/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.utils.DeviceCompat;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.input.PointerEvent;
import com.watabou.utils.PointF;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.RectF;

/** Only camp and garden. No texture allocations, saved state or gameplay RNG. */
public final class CampPalette {
	private static final CampPalette[] STYLES = {
		new CampPalette(0x171D2C, 0x45362D, 0xF4BF68, 0xFFE7AC, 0xFFA646, 0xF5F5F6,
				"  +  ", " +++ ", " +#++", "++##+", " +++ "),
		new CampPalette(0x0A192B, 0x163853, 0x55D2EB, 0xC7F9FF, 0x81E7FF, 0xC1E5F6,
				"  #  ", " +## ", "+##++", " ++# ", "  +  "),
		new CampPalette(0x231419, 0x542623, 0xFF8046, 0xFFE0A0, 0xFF5E35, 0xFFC99B,
				"#   #", "+# #+", " +++ ", " +#+ ", "  +  "),
		new CampPalette(0x0D211F, 0x1E4536, 0x6EDF9A, 0xE0FFC0, 0xC1FF7D, 0xD8FAD8,
				"   +#", " ++#+", "+##+ ", "+#+  ", "#    "),
		new CampPalette(0x181228, 0x37264B, 0x9C84D8, 0xBCFFE7, 0x57FFC7, 0x92ADB0,
				"  +  ", " +++ ", "+# #+", " +++ ", "  +  ")
	};
	public final int ink, fill, edge, text, spark, grass;
	private final String[] symbol;

	private CampPalette(int ink, int fill, int edge, int text, int spark, int grass, String... symbol){
		this.ink = ink;
		this.fill = fill;
		this.edge = edge;
		this.text = text;
		this.spark = spark;
		this.grass = grass;
		this.symbol = symbol;
	}

	public static CampPalette of(int id){
		return STYLES[id >= 0 && id < STYLES.length ? id : 0];
	}

	public static CampPalette current(){
		return of(MetaProgress.titleSkin());
	}

	public static RectF safe(){
		return Game.scene() instanceof PixelScene ? ((PixelScene)Game.scene()).getCommonInsets() : new RectF();
	}

	public static int windowWidth(int preferred){
		RectF i = safe();
		return Math.min(preferred, (int)(Camera.main.width - i.left - i.right - 18));
	}

	public static int windowHeight(){
		RectF i = safe();
		return (int)(Camera.main.height - i.top - i.bottom - 18);
	}

	public static ColorBlock block(Group g, float x, float y, float w, float h, int argb){
		ColorBlock b = new ColorBlock(w, h, argb);
		b.x = PixelScene.align(x);
		b.y = PixelScene.align(y);
		g.add(b);
		return b;
	}

	/** Pixel-stepped silhouette, lit lip and a recessed lower edge. Passive visuals only. */
	public void plate(Group g, float x, float y, float w, float h, boolean lit){
		int base = 0xF1000000 | (lit ? fill : ink);
		int lip = 0xFF000000 | (lit ? edge : fill);
		block(g,x+1,y+2,w-2,h-1,0x8503060C);
		block(g,x+1,y,w-2,h,base);
		block(g,x,y+1,1,h-2,base);
		block(g,x+w-1,y+1,1,h-2,base);
		block(g,x+1,y,w-2,1,lip);
		block(g,x+1,y+h-1,w-2,1,0xB0000000 | fill);
	}

	public void rim(Group g, ColorBlock panel){
		float x = panel.x, y = panel.y, w = panel.width(), h = panel.height();
		panel.color(0xFB000000 | ink);
		block(g,x+1,y+1,w-2,1,0xFF000000 | fill);
		block(g,x+1,y+h-2,w-2,1,0xFF000000 | fill);
		for (float dx : new float[]{x+1,x+w-2}){
			block(g,dx,y+2,1,h-4,0xFF000000 | fill);
			block(g,dx,y+1,1,4,0xFF000000 | edge);
			block(g,dx,y+h-5,1,4,0xFF000000 | edge);
			block(g,dx == x+1 ? dx : dx-4,y+1,5,1,0xFF000000 | edge);
			block(g,dx == x+1 ? dx : dx-4,y+h-2,5,1,0xFF000000 | edge);
		}
		block(g,x+w/2-5,y+1,10,1,0xFF000000 | edge);
		block(g,x+w/2-1,y,2,3,0xFF000000 | text);
	}

	/** 5 × 5 crest: hearth, shard, drake, leaf, eye. */
	public void crest(Group g, float cx, float cy, int unit){
		for (int y=0;y<symbol.length;y++) for (int x=0;x<symbol[y].length();x++){
			char c=symbol[y].charAt(x);
			if (c!=' ') block(g,cx+(x-2.5f)*unit,cy+(y-2.5f)*unit,unit,unit,
					0xFF000000 | (c=='#' ? text : edge));
		}
	}

	public static void fit(RenderedTextBlock text, float maxW, float maxH){
		float z = 1f / Math.max(1, Math.round(PixelScene.defaultZoom * DeviceCompat.getRealPixelScaleX()));
		text.zoom(z);
		if (text.width() > maxW || text.height() > maxH){
			text.zoom(z * Math.min(maxW/Math.max(text.width(),1),maxH/Math.max(text.height(),1)));
		}
	}

	public static void center(RenderedTextBlock text, float cx, float cy, float maxW, float maxH){
		fit(text,maxW,maxH);
		text.setPos(PixelScene.align(cx-text.width()/2),PixelScene.align(cy-text.height()/2));
	}

	/** Drags over a control scroll the list; they must never purchase/equip on release. */
	public static class Shelf extends ScrollPane {
		public Shelf(Component rows){ super(rows); }
		@Override protected void createChildren(){
			controller = new PointerController(){
				@Override protected void onDrag(PointerEvent event){
					super.onDrag(event);
					Button button = Button.pressedButton;
					if (button != null && button.parent == content
							&& PointF.distance(event.current,event.start)>PixelScene.defaultZoom*8)
						button.clickReady=false;
				}
			};
			add(controller);
			thumb=new ColorBlock(1,1,0xFF000000 | current().edge);
			thumb.am=THUMB_ALPHA;
			add(thumb);
		}
	}

	/** Preserve the native click, disabled and scroll behaviour but adapt labels to the measured space. */
	public static class Action extends StyledButton {
		public Action(Chrome.Type type, String label){ this(type,label,8); }
		public Action(Chrome.Type type, String label, int size){
			super(type,label,size);
			textColor(current().text);
		}

		@Override protected void layout(){
			super.layout();
			if (width() < 5 || height() < 5 || text == null) return;
			bg.hardlight(current().text);
			if (icon == null) {
				// Fit modest overflow on one line; only wrap when it really improves readability.
				if (text.width() > (width()-4)*1.22f && height() >= 18) text.maxWidth((int)width()-5);
				center(text,x+width()/2,y+height()/2,width()-4,height()-3);
			}
		}

		@Override protected void onPointerUp(){
			super.onPointerUp();
			bg.hardlight(current().text);
		}
	}

	/** Fixed-size, deterministic field: no per-frame allocations and no game random draws. */
	public static class Air extends Group {
		private final int skin;
		private final float w,h;
		private final ColorBlock[] dust;
		private float clock;

		public Air(int skin, float width, float height){
			this.skin=skin;
			w=width;
			h=height;
			dust=new ColorBlock[Math.min(40,12+(int)(width*height/5500))];
			for (int i=0;i<dust.length;i++){
				boolean longEmber=skin==TitleSkin.DRAGON && i%3==0;
				boolean leaf=skin==TitleSkin.INTERACTIVE && i%3==0;
				dust[i]=block(this,0,0,leaf?2:1,longEmber?3:1,0xFF000000 | (i%4==0?of(skin).text:of(skin).spark));
			}
			position();
		}

		@Override public void update(){
			super.update();
			clock+=Game.elapsed;
			position();
		}

		private void position(){
			for (int n=0;n<dust.length;n++){
				float fx = (n*37%101)/101f, fy=(n*61%97)/97f;
				float drift = (float)Math.sin(clock*0.85f+n)*5;
				float speed = skin==TitleSkin.DRAGON ? 0.22f : skin==TitleSkin.CRYSTAL ? 0.01f : 0.068f;
				float age=(fy+clock*speed*(1+n%4*.16f))%1f;
				float u = skin==TitleSkin.CLASSIC ? .5f+(fx-.5f)*(.2f+.55f*age) : fx;
				float v = skin==TitleSkin.INTERACTIVE ? age : 1-age;
				dust[n].x=Math.round(w*u+drift+(skin==TitleSkin.DRAGON ? age*18:0));
				dust[n].y=Math.round(h*(.08f+.72f*v));
				dust[n].alpha((float)Math.sin(age*Math.PI)*(.53f+.31f*(float)Math.sin(2.5f*clock+n)));
			}
		}
	}
}
