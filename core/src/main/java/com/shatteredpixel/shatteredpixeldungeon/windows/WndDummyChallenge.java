/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木桩挑战房：训练木偶的 5 档挑战对话框（A~E）。
 * 选择后关闭对话框并激活木偶（转为敌方、按档位设定生命值、开始 3 回合倒计时）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrainingDummy;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;

public class WndDummyChallenge extends WndOptions {

	//选项文字比默认字号（9）小一档，避免长中文选项过大
	private static final int OPTION_TEXT_SIZE = 7;

	private final TrainingDummy dummy;

	public WndDummyChallenge( TrainingDummy dummy ) {
		super( Messages.get( WndDummyChallenge.class, "title" ),
				Messages.get( WndDummyChallenge.class, "body" ),
				Messages.get( WndDummyChallenge.class, "option_a" ),
				Messages.get( WndDummyChallenge.class, "option_b" ),
				Messages.get( WndDummyChallenge.class, "option_c" ),
				Messages.get( WndDummyChallenge.class, "option_d" ),
				Messages.get( WndDummyChallenge.class, "option_e" ) );

		this.dummy = dummy;
	}

	//正文照旧（字号6）；选项改用更小字号，并让按钮按需增高，避免长选项溢出按钮
	@Override
	protected void layoutBody( float pos, String message, String... options ) {
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		RenderedTextBlock tfMessage = PixelScene.renderTextBlock( message, 6 );
		tfMessage.maxWidth( width );
		tfMessage.setPos( 0, pos );
		add( tfMessage );

		pos = tfMessage.bottom() + 2*MARGIN;

		for (int i=0; i < options.length; i++) {
			final int index = i;
			RedButton btn = new RedButton( options[i], OPTION_TEXT_SIZE ) {
				@Override
				protected void onClick() {
					hide();
					onSelect( index );
				}
			};
			btn.multiline = true;
			btn.setSize( width, BUTTON_HEIGHT );
			float h = Math.max( BUTTON_HEIGHT, btn.reqHeight() );
			btn.setRect( 0, pos, width, h );
			add( btn );

			pos += h + MARGIN;
		}

		resize( width, (int)(pos - MARGIN) );
	}

	@Override
	protected void onSelect( int index ) {
		if (dummy != null) {
			dummy.activate( index );
		}
	}
}