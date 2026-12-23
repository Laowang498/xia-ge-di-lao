package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

/**
 * 独立模式入口。各模式仍由原有标题页选择新局或续档。
 */
public class OtherModesScene extends PixelScene {

	@Override
	public void create(){
		super.create();

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= (int)(insets.left + insets.right);
		h -= (int)(insets.top + insets.bottom);

		RenderedTextBlock title = renderTextBlock( Messages.get( this, "title" ), 14 );
		title.hardlight( 0xFFFF00 );
		add( title );

		RenderedTextBlock sub = renderTextBlock( Messages.get( this, "choose" ), 7 );
		sub.hardlight( 0xaaaaaa );
		add( sub );


		StyledButton btnSpectator = new StyledButton( Chrome.Type.GREY_BUTTON_TR, Messages.get( this, "spectator" ) ){
			@Override
			protected void onClick(){
				SpectatorMode.enter();
				ShatteredPixelDungeon.switchNoFade( SpectatorTitleScene.class );
			}
		};
		btnSpectator.icon( Icons.get( Icons.RANKINGS ) );

		StyledButton btnChess = new StyledButton( Chrome.Type.GREY_BUTTON_TR, Messages.get( this, "chess" ) ){
			@Override
			protected void onClick(){
				com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.enter();
				ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
			}
		};
		btnChess.icon( Icons.get( Icons.CATALOG ) );

		StyledButton btnTrial = new StyledButton( Chrome.Type.GREY_BUTTON_TR, Messages.get( this, "trial" ) ){
			@Override
			protected void onClick(){
				com.shatteredpixel.shatteredpixeldungeon.TrialMode.enter();
				ShatteredPixelDungeon.switchNoFade( TrialTitleScene.class );
			}
		};
		btnTrial.icon( Icons.get( Icons.ENTER ) );

		StyledButton btnPokemon = new StyledButton( Chrome.Type.GREY_BUTTON_TR, Messages.get( this, "pokemon" ) ){
			@Override
			protected void onClick(){
				PokemonMode.enter();
				ShatteredPixelDungeon.switchNoFade( PokemonTitleScene.class );
			}
		};
		btnPokemon.icon( Icons.get( Icons.ENTER ) );

		StyledButton btnBack = new StyledButton( Chrome.Type.GREY_BUTTON_TR, Messages.get( this, "back" ) ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( TitleScene.class );
			}
		};

		// 竖屏保持单列；矮屏用两列，确保最后的入口与返回键不被安全区遮住。
		StyledButton[] buttons = { btnSpectator, btnChess, btnTrial, btnPokemon, btnBack };
		int cols = w >= 188 && h < 214 ? 2 : 1;
		int rows = (buttons.length + cols - 1) / cols;
		float gap = h < 214 ? 4 : 6;
		float header = title.height() + 5 + sub.height() + 10;
		float btnW = Math.min( cols == 1 ? 220 : 132, (w - 16 - gap * (cols - 1)) / cols );
		float btnH = Math.min( 22, (float)Math.floor( (h - 8 - header - gap * (rows - 1)) / rows ) );
		float left = insets.left + (w - btnW * cols - gap * (cols - 1)) / 2f;
		float top = insets.top + (h - header - btnH * rows - gap * (rows - 1)) / 2f;
		title.setPos( insets.left + (w - title.width()) / 2f, top );
		align( title );
		sub.setPos( insets.left + (w - sub.width()) / 2f, title.bottom() + 5 );
		align( sub );
		for (int i = 0; i < buttons.length; i++){
			buttons[i].setRect( left + i % cols * (btnW + gap),
					top + header + i / cols * (btnH + gap), btnW, btnH );
			align( buttons[i] );
			add( buttons[i] );
		}
	}

	@Override
	protected void onBackPressed(){
		ShatteredPixelDungeon.switchNoFade( TitleScene.class );
	}
}
