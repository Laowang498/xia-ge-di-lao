/*
 * 虾哥地牢 —— 机关师制作：放入数量选择（M5 重制 F3a）
 *
 * 从背包选中一种可堆叠材料后弹出。用 -5 / -1 / +1 / +5 步进调到任意数量，
 * 便于把两堆材料凑成「镐子 13 木材」这类非整数倍需求。
 * 选择结果通过回调交给 WndCrafting；本窗口不移动物品（取消天然无损失）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

public class WndCraftQuantity extends Window {

	public interface Listener {
		void onQuantity( int quantity );
	}

	private static final int WIDTH = 118;
	private static final int MARGIN = 2;
	private static final int BTN_HEIGHT = 16;

	private final int max;
	private int qty = 1;

	private RenderedTextBlock qtyText;

	public WndCraftQuantity( Item item, int max, final Listener listener ){
		super();
		this.max = Math.max( 1, max );

		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock( WorkshopWindow.msg("quantity"), 9 );
		title.hardlight( TITLE_COLOR );
		title.maxWidth( WIDTH - MARGIN * 2 );
		title.setPos( MARGIN, pos );
		add( title );
		pos = title.bottom() + MARGIN;

		RenderedTextBlock info = PixelScene.renderTextBlock(
				WorkshopWindow.msg("available", WorkshopWindow.msg(EngineerCraft.kindOf(item).name()), this.max), 6 );
		info.maxWidth( WIDTH - MARGIN * 2 );
		info.setPos( MARGIN, pos );
		add( info );
		pos = info.bottom() + MARGIN * 2;

		qtyText = PixelScene.renderTextBlock( 8 );
		qtyText.hardlight( 0xFFFF88 );
		add( qtyText );
		updateQtyText();
		qtyText.setPos(
				PixelScene.align( (WIDTH - qtyText.width()) / 2f ),
				pos );
		pos = qtyText.bottom() + MARGIN * 2;

		int btnW = (WIDTH - MARGIN * 2 - 6) / 4;
		addStepButton( "-5", -5, MARGIN, pos, btnW );
		addStepButton( "-1", -1, MARGIN + (btnW + 2), pos, btnW );
		addStepButton( "+1", +1, MARGIN + (btnW + 2) * 2, pos, btnW );
		addStepButton( "+5", +5, MARGIN + (btnW + 2) * 3, pos, btnW );
		pos += BTN_HEIGHT + 2;

		int halfW = (WIDTH - MARGIN * 2 - 2) / 2;
		RedButton confirm = new RedButton( WorkshopWindow.msg("ok") ){
			@Override
			protected void onClick(){
				hide();
				listener.onQuantity( qty );
			}
		};
		confirm.setRect( MARGIN, pos, halfW, BTN_HEIGHT );
		add( confirm );

		RedButton cancel = new RedButton( WorkshopWindow.msg("cancel") ){
			@Override
			protected void onClick(){
				hide();
			}
		};
		cancel.setRect( MARGIN + halfW + 2, pos, halfW, BTN_HEIGHT );
		add( cancel );
		pos += BTN_HEIGHT + MARGIN;

		resize( WIDTH, (int)Math.ceil( pos ) );
	}

	private void addStepButton( String label, final int delta, float x, float y, int w ){
		RedButton btn = new RedButton( label ){
			@Override
			protected void onClick(){
				setQty( qty + delta );
			}
		};
		btn.setRect( x, y, w, BTN_HEIGHT );
		add( btn );
	}

	private void setQty( int value ){
		qty = Math.max( 1, Math.min( max, value ) );
		updateQtyText();
		qtyText.setPos(
				PixelScene.align( (WIDTH - qtyText.width()) / 2f ),
				qtyText.top() );
	}

	private void updateQtyText(){
		qtyText.text( WorkshopWindow.msg("quantity_label",qty,max) );
	}
}
