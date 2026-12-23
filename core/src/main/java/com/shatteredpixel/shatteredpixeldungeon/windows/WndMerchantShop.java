/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 营地商人购买窗口：上下两栏，中间以分割线隔开。
 * - 上栏「购买初始物品」：固定商品（购买后进入待交付清单，下一局开局背包发放一次；每个刷新周期内每件只能买一次）
 *   + 下方至多 5 栏随机商品（每完成一局刷新、每栏只能买一次）；整栏可按住下滑查看下方随机商品。
 * - 下栏「解锁武器」：默认不进随机掉落池，解锁后按原掉落逻辑出现（永久生效）；
 *   整栏同样为滚动区，只显示 4 行，其余按住下滑查看。
 * 布局复刻 WndQuestBoard：固定行数平铺、操作后重建窗口刷新状态。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class WndMerchantShop extends Window {

	private static final int ROW_HEIGHT = 29, BTN_WIDTH = 34, BTN_HEIGHT = 21;
	private static final int DIVIDER_COLOR = 0xFF7B8073;
	private final ScrollPane shelf;

	public WndMerchantShop(){ this(0); }

	private WndMerchantShop(float savedY){
		int width=CampPalette.windowWidth(206);
		CampPalette palette=CampPalette.current();
		RenderedTextBlock title=PixelScene.renderTextBlock(Messages.get(CampScene.class,"merchant"),9);
		title.hardlight(palette.text);
		title.setPos(4,2);
		add(title);
		RenderedTextBlock balance=PixelScene.renderTextBlock(
				Messages.get(CampScene.class,"balance",MetaProgress.bankedGold()),7);
		balance.hardlight(0xFFCF67);
		float header=title.bottom()+4;
		if(title.width()+balance.width()+12>width){
			CampPalette.center(balance,width/2f,header+4,width-4,9);
			header=balance.bottom()+4;
		} else balance.setPos(width-balance.width()-3,3);
		add(balance);

		// One shelf: on a short display the unlock stock must remain reachable.
		Component rows=new Component();
		shelf=new CampPalette.Shelf(rows);
		add(shelf);
		int rowW=width-4;
		float y=sectionHeader(rows,"merchant_buy_section",0,rowW);
		for(CampMerchant.Good good: CampMerchant.GOODS){
			buildGoodRow(rows,good,y,rowW);
			y+=ROW_HEIGHT;
		}
		y=sectionHeader(rows,"merchant_random_section",y,rowW);
		ArrayList<CampMerchant.Slot> slots=CampMerchant.currentSlots();
		for(int i=0;i<slots.size();i++){
			buildSlotRow(rows,slots.get(i),i,y,rowW);
			y+=ROW_HEIGHT;
		}
		boolean first=true;
		for(CampMerchant.Unlock unlock: CampMerchant.UNLOCKS){
			if(CampMerchant.isUnlocked(unlock.cls)) continue;
			if(first) y=sectionHeader(rows,"merchant_unlock_section",y,rowW);
			first=false;
			buildUnlockRow(rows,unlock,y,rowW);
			y+=ROW_HEIGHT;
		}
		rows.setSize(rowW,y);

		float view=Math.min(y,Math.min(226,CampPalette.windowHeight()-header-BTN_HEIGHT-5));
		int height=(int)Math.ceil(header+view+BTN_HEIGHT+4);
		resize(width,height);
		shelf.setRect(0,header,width,view);
		shelf.scrollTo(0,savedY);
		RedButton close=new RedButton(Messages.get(CampScene.class,"close")){
			@Override protected void onClick(){ hide(); }
		};
		close.setRect(1,height-BTN_HEIGHT-1,width-2,BTN_HEIGHT);
		add(close);
	}

	private float sectionHeader(Component rows,String key,float y,int width){
		RenderedTextBlock label=PixelScene.renderTextBlock(Messages.get(CampScene.class,key),7);
		label.maxWidth(width-8);
		label.hardlight(CampPalette.current().text);
		CampPalette.block(rows,0,y,width,label.height()+6,0xFF000000 | CampPalette.current().fill);
		label.setPos(4,y+3);
		rows.add(label);
		return label.bottom()+4;
	}

	private void reopen(){
		float y=shelf.content().camera.scroll.y;
		hide();
		ShatteredPixelDungeon.scene().addToFront(new WndMerchantShop(y));
	}


	private void addDivider( Group parent, int width, float y ){
		ColorBlock line = new ColorBlock(width, 1, DIVIDER_COLOR);
		line.x = 0;
		line.y = y;
		parent.add(line);
	}

	/** 刷新营地场景底栏余额（购买/解锁后实时更新；窗口自身重建时刷新上栏余额） */
	private static void refreshCampBalance(){
		if (ShatteredPixelDungeon.scene() instanceof CampScene){
			((CampScene)ShatteredPixelDungeon.scene()).refreshBalance();
		}
	}

	/** 上栏固定商品行：图标 + 名称（含待交付数量）+ 价格 + 购买按钮（本周期已购时置灰显示「已购买」） */
	private void buildGoodRow( Component content, final CampMerchant.Good good, float y, int width ){

		boolean sold = MetaProgress.isGoodSold(good.key);

		//图标（实例化只用于展示，不进入背包）
		Item sample = Reflection.newInstance(good.cls);
		if (sample != null){
			ItemSprite icon = new ItemSprite(sample);
			icon.x = 1;
			icon.y = y + 5;
			content.add(icon);
		}

		//名称（+ 待交付数量提示）
		int pending = MetaProgress.pendingCount(good.key);
		String name = sample != null ? sample.name() : good.key;
		if (pending > 0){
			name += " " + Messages.get(CampScene.class, "merchant_pending", pending);
		}
		RenderedTextBlock label = PixelScene.renderTextBlock(name, 6);
		label.maxWidth(width - BTN_WIDTH - 23);
		CampPalette.fit(label,width-BTN_WIDTH-23,15);
		label.setPos(20,y+1);
		if (sold){
			label.hardlight(0x888888);
		} else if (pending > 0){
			label.hardlight(0x00FF00);
		}
		content.add(label);

		//价格
		RenderedTextBlock price = PixelScene.renderTextBlock(good.price + "", 6);
		price.hardlight(sold
				? 0x888888
				: (MetaProgress.bankedGold() >= good.price ? 0xFFD700 : 0xFF5555));
		price.setPos(20,y+18);
		content.add(price);

		//购买按钮
		RedButton btn = new RedButton(Messages.get(CampScene.class,
				sold ? "merchant_slot_sold" : "merchant_buy")){
			@Override
			protected void onClick(){
				if (sold){
					return;
				}
				if (CampMerchant.buy(good)){
					Sample.INSTANCE.play(Assets.Sounds.ITEM);
					GLog.p(Messages.get(CampScene.class, "merchant_bought",
							MetaProgress.pendingCount(good.key)));
				} else {
					GLog.w(Messages.get(CampScene.class, "merchant_no_gold"));
				}
				//重建窗口以刷新余额与待交付数量（同时刷新营地底栏余额）
				refreshCampBalance();
				reopen();
			}
		};
		btn.setRect(width-BTN_WIDTH,y+3,BTN_WIDTH,BTN_HEIGHT);
		addDivider(content,width,y+ROW_HEIGHT-1);
		if (sold || !CampMerchant.canAfford(good.price)){
			btn.enable(false);
		}
		btn.allowScrollDrag();
		content.add(btn);
	}

	/** 随机商品行：图标 + 名称（含件数）+ 价格 + 购买按钮（已购栏置灰显示「已购买」） */
	private void buildSlotRow( Component content, final CampMerchant.Slot slot, final int idx, float y, int width ){

		Item sample = slot.sample();
		if (sample != null){
			ItemSprite icon = new ItemSprite(sample);
			icon.x = 1;
			icon.y = y + 5;
			content.add(icon);
		}

		String name = slot.displayName();
		if (slot.quantity > 1){
			name += " " + Messages.get(CampScene.class, "merchant_qty", slot.quantity);
		}
		RenderedTextBlock label = PixelScene.renderTextBlock(name, 6);
		label.maxWidth(width - BTN_WIDTH - 23);
		CampPalette.fit(label,width-BTN_WIDTH-23,15);
		label.setPos(20,y+1);
		if (slot.sold){
			label.hardlight(0x888888);
		}
		content.add(label);

		RenderedTextBlock price = PixelScene.renderTextBlock(slot.price + "", 6);
		price.hardlight(slot.sold
				? 0x888888
				: (CampMerchant.canAfford(slot.price) ? 0xFFD700 : 0xFF5555));
		price.setPos(20,y+18);
		content.add(price);

		RedButton btn = new RedButton(Messages.get(CampScene.class,
				slot.sold ? "merchant_slot_sold" : "merchant_buy")){
			@Override
			protected void onClick(){
				if (slot.sold){
					return;
				}
				if (CampMerchant.buySlot( idx )){
					Sample.INSTANCE.play(Assets.Sounds.ITEM);
					GLog.p(Messages.get(CampScene.class, "merchant_slot_bought"));
				} else {
					GLog.w(Messages.get(CampScene.class, "merchant_no_gold"));
				}
				//重建窗口以刷新余额与已购状态（同时刷新营地底栏余额）
				refreshCampBalance();
				reopen();
			}
		};
		btn.setRect(width-BTN_WIDTH,y+3,BTN_WIDTH,BTN_HEIGHT);
		addDivider(content,width,y+ROW_HEIGHT-1);
		if (slot.sold || !CampMerchant.canAfford(slot.price)){
			btn.enable(false);
		}
		btn.allowScrollDrag();
		content.add(btn);
	}

	/** 下栏解锁行：图标 + 名称 + 价格 + 解锁按钮（已解锁时置灰）；在滚动内容组件内绘制 */
	private void buildUnlockRow( Component content, final CampMerchant.Unlock unlock, float y, int width ){

		Item sample = (Item)Reflection.newInstance(unlock.cls);
		if (sample != null){
			ItemSprite icon = new ItemSprite(sample);
			icon.x = 1;
			icon.y = y + 5;
			content.add(icon);
		}

		boolean unlocked = CampMerchant.isUnlocked(unlock.cls);

		RenderedTextBlock label = PixelScene.renderTextBlock(
				sample != null ? sample.name() : unlock.key, 6);
		label.maxWidth(width - BTN_WIDTH - 23);
		CampPalette.fit(label,width-BTN_WIDTH-23,15);
		label.setPos(20,y+1);
		if (unlocked){
			label.hardlight(0x00FF00);
		}
		content.add(label);

		RenderedTextBlock price = PixelScene.renderTextBlock(unlock.price + "", 6);
		price.hardlight(unlocked || MetaProgress.bankedGold() >= unlock.price ? 0xFFD700 : 0xFF5555);
		price.setPos(20,y+18);
		content.add(price);

		RedButton btn = new RedButton(Messages.get(CampScene.class,
				unlocked ? "merchant_unlocked" : "merchant_unlock")){
			@Override
			protected void onClick(){
				if (unlocked){
					return;
				}
				if (CampMerchant.unlock(unlock)){
					Sample.INSTANCE.play(Assets.Sounds.ITEM);
					GLog.p(Messages.get(CampScene.class, "merchant_unlocked_log",
							sample != null ? sample.name() : unlock.key));
				} else {
					GLog.w(Messages.get(CampScene.class, "merchant_no_gold"));
				}
				//重建窗口 + 刷新营地底栏余额
				refreshCampBalance();
				reopen();
			}
		};
		btn.setRect(width-BTN_WIDTH,y+3,BTN_WIDTH,BTN_HEIGHT);
		addDivider(content,width,y+ROW_HEIGHT-1);
		if (unlocked || !CampMerchant.canAfford(unlock.price)){
			btn.enable(false);
		}
		btn.allowScrollDrag();
		content.add(btn);
	}
}