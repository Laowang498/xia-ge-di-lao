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
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpriteFit;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

import static com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette.block;

/** Non-interactive wardrobe artwork. Never equip a skin or spawn an actor to preview it. */
final class SkinShopDisplay {
	private SkinShopDisplay(){}

	private static final int[] COLORS = {0xCED8E4, 0x93E78C, 0x81C1FA, 0xD59DFF, 0xFFBA54};

	static int rank(HeroSkin skin){
		return Math.max(0, Math.min(skin.quality, COLORS.length-1));
	}

	static int color(HeroSkin skin){
		return COLORS[rank(skin)];
	}

	// Trim the actual idle frame before fitting. Never use a neighbouring cell or an equipped skin.
	static Image model(HeroSkin skin){
		if (skin == null || skin.sheet == null) return null;
		try {
			if (!Gdx.files.internal(skin.sheet).exists()) return null;
			SmartTexture tex = TextureCache.get(skin.sheet);
			if (tex == null || tex.bitmap == null) return null;
			int x = 0, y = 0, w = 12, h = 15;
			if (skin.basicCell > 0){
				w = h = skin.basicCell;
			} else if (skin.isHd()){
				int index = skin.shopPreviewFrame;
				if (skin.cols < 1 || index < 0) return null;
				w = h = skin.frameSize;
				x = index % skin.cols * w;
				y = index / skin.cols * h;
			} else if (skin.heroClass == HeroClass.KNIGHT){
				x = 21;
				w = HeroSprite.KNIGHT_FRAME_WIDTH;
				h = HeroSprite.KNIGHT_FRAME_HEIGHT;
			}
			if (x < 0 || y < 0 || x+w > tex.width || y+h > tex.height) return null;
			int[] box = SpriteFit.artBounds(tex, x, y, w, h);
			if (box == null) return null;
			return new Image(tex, box[0], box[1], box[2]-box[0]+1, box[3]-box[1]+1);
		} catch (RuntimeException unavailable){
			return null;
		}
	}


	/** Center-crop using native pixel texture UVs, avoiding bleed beyond the preview rectangle. */
	static Image cover(String path, int w, int h){
		if (path == null || w<1 || h<1 || !Gdx.files.internal(path).exists()) return null;
		try {
			Image cover=new Image(path);
			int sw=(int)cover.width, sh=(int)cover.height;
			if(sw<1 || sh<1) return null;
			float scale=Math.max(w/(float)sw,h/(float)sh);
			int cropW=Math.min(sw,Math.max(1,Math.round(w/scale)));
			int cropH=Math.min(sh,Math.max(1,Math.round(h/scale)));
			cover.frame((sw-cropW)/2,Math.max(0,(sh-cropH)/4),cropW,cropH);
			cover.scale.set(w/(float)cropW,h/(float)cropH);
			return cover;
		} catch(RuntimeException unavailable){
			return null;
		}
	}

	static void image(Group parent, Image image, float cx, float cy, float maxW, float maxH){
		float scale = Math.min(maxW / image.width, maxH / image.height);
		// Snap enlargement to physical pixel multiples, not to coarse logical pixels.
		int zoom = Math.max(PixelScene.defaultZoom, 1);
		if (scale*zoom >= 4) scale = (float)Math.floor(scale*zoom)/zoom;
		image.scale.set(scale);
		image.x = PixelScene.align(cx-image.width()/2);
		image.y = PixelScene.align(cy-image.height()/2);
		parent.add(image);
	}

	static RenderedTextBlock label(Group parent, String value, int size, int color,
			float cx, float cy, float w, float h){
		RenderedTextBlock label = PixelScene.renderTextBlock(value, size);
		CampPalette.center(label, cx, cy, w, h);
		label.hardlight(color);
		parent.add(label);
		return label;
	}

	/** Stepped arch and a low stone dais; the hero is not dimmed for unowned outfits. */
	static void stage(Group parent, Image art, int x, int y, int w, int h, int light){
		CampPalette palette = CampPalette.current();
		int dark = 0xFF000000 | palette.ink;
		int rim = 0xFF000000 | palette.fill;
		int tint = 0xFF000000 | light;
		int cx = x + w/2, base = y + h - 5;
		block(parent,x,y,w,h,dark);
		block(parent,x+1,y+1,w-2,h-2,rim);
		block(parent,x+2,y+2,w-4,h-4,0xFF0D0E19);
		int half = Math.max(6,Math.min(w/2-5,h/2-3));
		int step = Math.max(1, half/6);
		for (int i=0; i<5; i++){
			int a = half-(4-i)*step, top = y+4+i*i*step/4;
			block(parent,cx-a,top,a*2,base-top,0x26000000 | light);
			block(parent,cx-a+1,top+1,2*a-2,base-top-1,dark);
		}
		block(parent,cx-half+1,y+5+step*4,2*half-2,Math.max(1,h-10-step*4),0x13000000 | light);
		for (int side : new int[]{-1,1}){
			int a = cx+side*half;
			block(parent,a-1,base-5,3,6,rim);
			block(parent,a-1,base-6,3,1,tint);
			block(parent,a,base-9,1,3,0xFFFFDB89);
			block(parent,a-1,base-8,3,1,0xAAFFAC58);
		}
		block(parent,cx-half,base+1,half*2,2,rim);
		block(parent,cx-half+3,base,half*2-6,1,0xAA000000 | light);
		block(parent,cx-half/2,base-1,half,2,0xB9000000);
		int maxH = Math.max(8,h-11), maxW = Math.max(8,w-9);
		if (art == null) {
			image(parent,Icons.INFO.get(),cx,y+h/2f,12,12);
		} else {
			float scale = Math.min(maxW / art.width, maxH / art.height);
			image(parent,art,cx,base-art.height*scale/2f,maxW,maxH);
		}
	}
}
