/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木偶交互窗：带走 / 取消 / 重置血量和伤害显示数字 / 设置防御值 / 设置魔抗值 / 设置元素抗性。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;

public class WndPuppet extends WndOptions {

	//选项文字比默认字号（9）小一档，避免长中文选项过大
	private static final int OPTION_TEXT_SIZE = 7;

	private final WoodenPuppet puppet;

	public WndPuppet( WoodenPuppet puppet ) {
		super( Messages.get( WndPuppet.class, "title" ),
				Messages.get( WndPuppet.class, "body" ),
				Messages.get( WndPuppet.class, "option_a" ),
				Messages.get( WndPuppet.class, "option_b" ),
				Messages.get( WndPuppet.class, "option_c" ),
				Messages.get( WndPuppet.class, "option_d" ),
				Messages.get( WndPuppet.class, "option_e" ),
				Messages.get( WndPuppet.class, "option_f" ) );

		this.puppet = puppet;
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
		if (puppet == null) return;

		switch (index) {
			case 0: //带走
				puppet.takeAway();
				break;
			case 1: //取消
				break;
			case 2: //重置血量和伤害显示数字
				puppet.resetStats();
				break;
			case 3: //设置防御值
				GameScene.show( new WndPuppetStats( puppet, WndPuppetStats.TYPE_DEF ) );
				break;
			case 4: //设置魔抗值
				GameScene.show( new WndPuppetStats( puppet, WndPuppetStats.TYPE_MR ) );
				break;
			case 5: //设置元素抗性
				GameScene.show( new WndPuppetStats( puppet, WndPuppetStats.TYPE_ELEM ) );
				break;
		}
	}
}