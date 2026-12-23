package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.utils.DeviceCompat;

/** Shared workshop chrome. All dimensions are in game UI pixels. */
abstract class WorkshopWindow extends Window {
	static final int GOLD=0xFFCD79, INK=0xB8C9D0, MINT=0x92E7BD, WARN=0xFF997F, PAPER=0xFFF1D0;
	final boolean wide = PixelScene.uiCamera.width >= 210;
	final int w = Math.min(wide ? 214 : 154, PixelScene.uiCamera.width - 16);
	final int h = Math.min(wide ? 136 : 194, PixelScene.uiCamera.height - 16);
	final int header = wide ? 13 : 21;
	final int row = (h-header-19)/5;

	static String msg(String key, Object... args){
		return Messages.get(WorkshopWindow.class, key, args);
	}

	WorkshopWindow(String title){
		resize(w,h);
		bar(1,header-2,w-2,1,0xFF826443);
		label(title,8,3,(header-10)/2,GOLD);
	}

	ColorBlock bar(float x, float y, float width, float height, int color){
		ColorBlock block = new ColorBlock(width,height,color);
		block.x=x; block.y=y;
		add(block);
		return block;
	}

	RenderedTextBlock label(String value, int size, float x, float y, int color){
		RenderedTextBlock t = PixelScene.renderTextBlock(value,size);
		t.hardlight(color);
		t.setPos(x,y);
		add(t);
		return t;
	}

	static void fit(RenderedTextBlock t, float space){
		float zoom = 1f / Math.round(PixelScene.defaultZoom * DeviceCompat.getRealPixelScaleX());
		t.zoom(zoom);
		if (t.width() > space){
			t.zoom(zoom * space / t.width());
		}
	}

	void alignRight(RenderedTextBlock t, float edge){
		fit(t, edge - 47);
		t.setPos(edge-t.width(), t.top());
	}

	/** The three new glyphs are workshop-only; other icons follow the actual item. */
	static Image resultIcon(Recipe recipe){
		int frame;
		switch (recipe){
			case WATER_PURIFIER: frame = 0; break;
			case WOODEN_SNARE: frame = 1; break;
			case SPIKE_TRAP: frame = 2; break;
			default: return new ItemSprite(EngineerCraft.createProduct(recipe));
		}
		return new Image("sprites/engineer/workshop_products.png", frame*16, 0, 16, 16);
	}

	void center(Image icon, float x, float y, float width, float height){
		icon.origin.set(0);
		icon.x = PixelScene.align(x+(width-icon.width())/2f);
		icon.y = PixelScene.align(y+(height-icon.height())/2f);
		add(icon);
	}

	void card(int index, Image icon, String name, String detail, String state, int accent, Runnable action){
		int y = header+index*row;
		int size = row-3;
		ColorBlock panel = bar(1,y,w-2,row-1,0xFF222B35);
		bar(1,y,1,row-1,0xFF000000|accent);
		bar(3,y+1,size,size,0xFF151C26);
		float scale = Math.min(1f,Math.min((size-1)/icon.width(),(size-1)/icon.height()));
		icon.scale.set(scale);
		center(icon,3,y+1,size,size);
		int x=size+6;
		RenderedTextBlock title=label(name,wide?8:7,x,y+(row-17)/2,PAPER);
		RenderedTextBlock flag = label(state,6,0,y+(row-17)/2+1,accent);
		alignRight(flag,w-4);
		fit(title,flag.left()-x-2);
		fit(label(detail,6,x,y+(row-17)/2+10,INK),w-x-4);
		Button b = new Button(){
			@Override protected void onPointerDown(){ panel.brightness(1.5f); }
			@Override protected void onPointerUp(){ panel.resetColor(); }
			@Override protected void onClick(){ if (WorkshopWindow.this.parent!=null) action.run(); }
		};
		b.setRect(1,y,w-2,row-1);
		add(b);
	}

	RedButton button(String title, int x, int y, int width, int height, Runnable action){
		RedButton button=new RedButton(title,7){
			@Override protected void onClick(){ if (WorkshopWindow.this.parent!=null) action.run(); }
		};
		button.setRect(x,y,width,height);
		add(button);
		return button;
	}

	void footer(String note){
		int bx=w-(wide?44:34);
		RenderedTextBlock hint=label(note,6,2,h-13,INK);
		hint.maxWidth(bx-5);
		hint.setPos(2,h-10-hint.height()/2);
		button(msg("back"),bx,h-18,w-bx-1,17,this::hide);
	}
}
