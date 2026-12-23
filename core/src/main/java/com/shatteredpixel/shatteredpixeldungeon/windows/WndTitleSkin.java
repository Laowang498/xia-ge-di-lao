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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleSkin;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

/**
 * 主界面皮肤选择窗（营地隐士入口）：
 * 五张预览卡（缩略图 + 名称 + 状态），已解锁的点击立即切换并落盘；
 * 未解锁的点击弹出解锁条件（通关时开启的挑战数 / 击败克苏鲁）。
 * 第 4 张「精灵之森」为互动皮肤：隐藏 UI 后可进入精灵术士小游戏。
 * 第 5 张「克苏鲁王座」为击败克苏鲁解锁。
 */
public class WndTitleSkin extends Window {

	private static final int MARGIN = 3;
	private final SkinCard[] cards = new SkinCard[TitleSkin.COUNT];
	private final int originalSkin=MetaProgress.titleSkin();
	private Group portraitPreview;

	public WndTitleSkin(){
		int width=CampPalette.windowWidth(232);
		int tall=CampPalette.windowHeight();
		if(Camera.main.width<Camera.main.height && tall>=135 && width>=112){
			portrait(width,tall);
			return;
		}
		int columns=width>=209 ? 2 : 1;
		RenderedTextBlock title=PixelScene.renderTextBlock(Messages.get(this,"title"),9);
		title.hardlight(CampPalette.current().text);
		title.maxWidth(width-6);
		title.setPos(MARGIN,MARGIN);
		add(title);
		RenderedTextBlock desc=PixelScene.renderTextBlock(
				Messages.get(this,"desc",MetaProgress.bestWonChallenges()),7);
		desc.maxWidth(width-6);
		desc.setPos(MARGIN,title.bottom()+3);
		add(desc);
		float pos=desc.bottom()+4;
		float cardW=(width-4-(columns-1)*MARGIN)/(float)columns;
		float cardH=38;
		Component content=new Component();
		ScrollPane pane=new CampPalette.Shelf(content);
		add(pane);
		for(int id=0;id<cards.length;id++){
			final int skinId=id;
			SkinCard card=new SkinCard(id,cardW,()->onCardClick(skinId));
			card.setRect((id%columns)*(cardW+MARGIN),(id/columns)*(cardH+MARGIN),cardW,cardH);
			card.allowScrollDrag();
			content.add(card);
			cards[id]=card;
		}
		int rows=(cards.length+columns-1)/columns;
		float contentH=rows*(cardH+MARGIN)-MARGIN;
		content.setSize(width-4,contentH);

		float view=Math.min(contentH,CampPalette.windowHeight()-pos-26);
		resize(width,(int)Math.ceil(pos+view+25));
		pane.setRect(1,pos,width-2,view);
		pane.scrollTo(0,Math.max(0,cards[originalSkin].bottom()-view));
		RedButton close=new RedButton(Messages.get(this,"close")){
			@Override protected void onClick(){ hide(); }
		};
		close.setRect(1,pos+view+3,width-2,21);
		add(close);
	}


	/** Approved portrait view; existing switch/lock and back semantics are unchanged. */
	private void portrait(int w, int h) {
		final int header = Math.max(23,Math.min(30,(int)Math.ceil(48f*Game.density/Math.max(1,PixelScene.defaultZoom))));
		final int rowH = Math.max(27,header);
		resize(w,h);
		CampPalette.block(this,0,0,w,h,0xFF0B1A24);
		CampPalette.block(this,0,0,w,header,0xFF142532);
		CampPalette.block(this,0,header-1,w,1,0xFFAA8958);
		IconButton back = new IconButton(Icons.LEFTARROW.get()){
			@Override protected void onClick(){ hide(); }
		};
		back.setRect(0,0,header,header);
		add(back);
		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(CampScene.class,"wardrobe_theme_title"),10);
		title.hardlight(0xFFE8AD);
		CampPalette.fit(title,w*.48f-header*.15f,12);
		title.setPos(PixelScene.align(header+1),PixelScene.align((header-title.height())/2f));
		add(title);
		currency(Icons.GOLD.get(),MetaProgress.bankedGold(),w*.71f,header/2f,w*.22f);
		currency(new Image(Assets.Sprites.AMULET),MetaProgress.yendorCharms(),w*.91f,header/2f,w*.16f);
		int artH = Math.min(106,Math.max(63,h-header-(rowH+3)*5-5));
		portraitPreview = new Group();
		add(portraitPreview);
		previewTheme(portraitPreview,w,header,artH);
		int contentY=header+artH+3;
		Component content=new Component();
		ScrollPane pane=new CampPalette.Shelf(content);
		add(pane);
		for(int id=0;id<cards.length;id++){
			final int skinId=id;
			SkinCard card=new SkinCard(id,w-4,()->{
				int old=MetaProgress.titleSkin();
				onCardClick(skinId);
				if (old!=MetaProgress.titleSkin()) {
					remove(portraitPreview);
					portraitPreview.destroy();
					portraitPreview=new Group();
					add(portraitPreview);
					previewTheme(portraitPreview,w,header,artH);
				}
			});
			card.portrait=true;
			card.thumb.texture(skinId==TitleSkin.CLASSIC?"splashes/title/archs.png":TitleSkin.background(skinId,true));
			card.refresh();
			card.setRect(0,id*(rowH+3),w-4,rowH);
			card.allowScrollDrag();
			content.add(card);
			cards[id]=card;
		}
		int fullH=cards.length*(rowH+3)-3;
		content.setSize(w-4,fullH);
		int view=Math.min(fullH,Math.max(rowH,h-contentY-1));
		pane.setRect(2,contentY,w-4,view);
		pane.scrollTo(0,Math.max(0,cards[originalSkin].bottom()-view));
	}

	private void currency(Image icon, int value, float x, float y, float w) {
		String n=String.valueOf(value);
		RenderedTextBlock text=PixelScene.renderTextBlock(n,8);
		text.hardlight(0xF5D189);
		CampPalette.fit(text,Math.max(5,w-10),11);
		float left=x-(text.width()+10)/2f;
		SkinShopDisplay.image(this,icon,left+4,y,8,9);
		text.setPos(PixelScene.align(left+10),PixelScene.align(y-text.height()/2f));
		add(text);
	}

	private void previewTheme(Group group,int w,int y,int h){
		int id=MetaProgress.titleSkin();
		Image art=SkinShopDisplay.cover(TitleSkin.background(id,true),w,h);
		if(art!=null){
			art.x=0;
			art.y=y;
			group.add(art);
		}
		CampPalette.block(group,0,y+h-29,w,29,0xE60B1A24);
		CampPalette.block(group,0,y+h-1,w,1,0xFF987944);
		RenderedTextBlock best=PixelScene.renderTextBlock(Messages.get(this,"best_short",MetaProgress.bestWonChallenges()),7);
		best.hardlight(0xFFE8AD);
		CampPalette.fit(best,w-14,10);
		CampPalette.block(group,4,y+4,best.width()+7,11,0xF1122932);
		best.setPos(7,y+4);
		group.add(best);
		RenderedTextBlock name=PixelScene.renderTextBlock(Messages.get(CampScene.class,"theme_name_"+id),10);
		name.hardlight(0xFFE8AD);
		CampPalette.fit(name,w*.60f,13);
		name.setPos(6,y+h-25);
		group.add(name);
		SkinShopDisplay.label(group,Messages.get(this,"in_use"),7,0xFFA9E5CC,w-25,y+h-19,45,11);
		RenderedTextBlock hint=PixelScene.renderTextBlock(id==TitleSkin.INTERACTIVE
				? Messages.get(this,"interactive_short") : Messages.get(CampScene.class,"theme_req_"+id),7);
		hint.hardlight(0xC9DCE0);
		CampPalette.fit(hint,w-12,10);
		hint.setPos(6,y+h-11);
		group.add(hint);
	}

	@Override public void hide(){
		super.hide();
		if (originalSkin != MetaProgress.titleSkin() && ShatteredPixelDungeon.scene() instanceof CampScene)
			ShatteredPixelDungeon.switchScene(CampScene.class);
	}


	private void onCardClick( int skinId ){
		if (MetaProgress.isSkinUsable( skinId )){
			MetaProgress.setTitleSkin( skinId );
			refreshCards();
		} else {
			ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
					Icons.get( Icons.INFO ),
					Messages.get( WndTitleSkin.class, "locked_title" ),
					Messages.get( WndTitleSkin.class, "locked_desc",
							Messages.get(CampScene.class,"theme_req_"+skinId),
							MetaProgress.bestWonChallenges() ) ) );
		}
	}

	private void refreshCards(){
		for (SkinCard card : cards){
			if (card != null){
				card.refresh();
			}
		}
	}

	/** 单张皮肤预览卡 */
	private static class SkinCard extends Button {

		private final int skinId;
		private final ColorBlock border;
		private final ColorBlock bg;
		private final Image thumb;
		private final RenderedTextBlock name;
		private final RenderedTextBlock status;
		private final Runnable clickAction;
		private boolean portrait;
		private RenderedTextBlock chip;

		SkinCard( int skinId, float width, Runnable onClick ){
			this.skinId = skinId;
			this.clickAction = onClick;

			border = new ColorBlock( 1, 1, 0xFF2E3A40 );
			add( border );

			bg = new ColorBlock( 1, 1, 0xFF141A1E );
			add( bg );

			thumb = new Image( TitleSkin.background( skinId, false ) );
			add( thumb );

			name = PixelScene.renderTextBlock( Messages.get(CampScene.class,"theme_name_"+skinId), 9 );
			add( name );

			status = PixelScene.renderTextBlock( 6 );
			status.maxWidth( Math.max( 20, (int)width - 40 ) );
			add( status );

			refresh();
		}

		@Override
		protected void onClick(){
			if (clickAction != null){
				clickAction.run();
			}
		}

		/** 依据当前解锁/选中状态刷新文字与高亮 */
		void refresh(){
			boolean unlocked = MetaProgress.isSkinUsable( skinId );
			boolean current = MetaProgress.titleSkin() == skinId;

			border.color( 0xFF000000 | (current ? CampPalette.of(skinId).edge : CampPalette.of(skinId).fill) );
			bg.color( 0xFF000000 | CampPalette.of(skinId).ink );

			thumb.alpha( unlocked ? 1f : 0.35f );

			String statusText;
			if(portrait){
				name.hardlight(current?0xFFE8AD:0xF6F0E5);
				status.hardlight(unlocked?0xA9DBCD:0xB9C9D1);
				status.text(Messages.get(CampScene.class,"theme_req_"+skinId));
				if(chip==null){chip=PixelScene.renderTextBlock(7);add(chip);}
				chip.text(Messages.get(WndTitleSkin.class,current?"in_use":unlocked?"switch_short":"locked_short"));
				chip.hardlight(current?0xA9DBCD:unlocked?0xF5D189:0xC5CCD0);
				border.color(current?0xFFE5BC74:0xFF53636B);
				bg.color(current?0xFF17343D:0xFF152832);
				layout();
				return;
			}
			if (current){
				statusText = Messages.get( WndTitleSkin.class, "in_use" );
			} else if (unlocked){
				statusText = Messages.get( WndTitleSkin.class, "usable" );
			} else {
				statusText = Messages.get( WndTitleSkin.class, "locked", Messages.get(CampScene.class,"theme_req_"+skinId) );
			}
			status.text( statusText );

			if (unlocked){
				name.hardlight( current ? 0xFFFFFF : 0xDDDDDD );
				status.hardlight( 0x99C8D0 );
			} else {
				name.hardlight(CampPalette.of(skinId).text);
				status.hardlight(0xC8B9AD);
			}
			layout();
		}

		@Override
		protected void layout(){
			super.layout();

			border.x = x;
			border.y = y;
			border.size(width,height);
			bg.x = x + 1;
			bg.y = y + 1;
			bg.size(width-2,height-2);

			//缩略图：按卡片高度等比缩放（最小 8px 高，防止极矮卡片出现负尺寸）
			float th = Math.max( 8f, height - 8 );
			if(portrait){
				int sw=thumb.texture.width, sh=thumb.texture.height;
				int tw=Math.max(15,Math.min(43,(int)(width*.26f)));
				float z=Math.max(tw/(float)sw,th/sh);
				int cw=Math.max(1,Math.min(sw,(int)(tw/z))), ch=Math.max(1,Math.min(sh,(int)(th/z)));
				thumb.frame((sw-cw)/2,(sh-ch)/2,cw,ch);
				thumb.scale.set(tw/thumb.width,th/thumb.height);
			}else thumb.scale.set(th / thumb.height);
			thumb.x = x + 4;
			thumb.y = y + 4;

			//文字：卡片够高时沿用原 6/22 双行；矮卡片压缩为 3 起始、单倍行距
			float tx = thumb.x + thumb.width() + 5;
			if(width<20 || height<20) return;
			if(portrait && chip!=null){
				float side=Math.max(18,Math.min(38,width*.23f));
				CampPalette.center(chip,x+width-side/2-2,y+height/2,side-2,11);
				int body=(int)Math.max(20,x+width-tx-side-5);
				CampPalette.fit(name,body,11);
				name.setPos(tx,y+3);
				status.maxWidth(body);
				CampPalette.fit(status,body,height-14);
				status.setPos(tx,y+13);
				return;
			}
			CampPalette.fit(name,x+width-tx-3,10);
			name.setPos(tx,y+4);
			status.maxWidth((int)(x+width-tx-3));
			CampPalette.fit(status,x+width-tx-3,height-17);
			status.setPos(tx,y+15);
		}
	}
}
