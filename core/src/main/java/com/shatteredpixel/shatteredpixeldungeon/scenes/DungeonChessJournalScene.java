package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChessJournal;
import com.watabou.noosa.Camera;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.RectF;

/**
 * 地牢之奕全屏专属图鉴场景（2026-12-10）。
 *
 * 参考原版 JournalScene 结构：顶部标题 + 中央大面板 + 底部双标签页（怪物图鉴 / 武器装备图鉴），
 * 右上角退出与返回键均回到 DungeonChessTitleScene。
 */
public class DungeonChessJournalScene extends PixelScene {

	public static final int WIDTH_P = 126;
	public static final int WIDTH_L = 216;

	private static int lastIdx = 0;

	@Override
	public void create(){
		super.create();

		Music.INSTANCE.playTracks(
				new String[]{ Assets.Music.THEME_1, Assets.Music.THEME_2 },
				new float[]{ 1, 1 },
				false );

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		TitleBackground bg = new TitleBackground( w, h );
		add( bg );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		float top = 20;

		IconTitle title = new IconTitle( Icons.JOURNAL.get(), "地牢之弈 · 棋局图鉴" );
		title.setSize( 200, 0 );
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (top - title.height()) / 2f
		);
		align( title );
		add( title );

		NinePatch panel = Chrome.get( Chrome.Type.TOAST );
		int pw = (landscape() ? WIDTH_L : WIDTH_P) + panel.marginHor();
		int ph = h - 50 + panel.marginVer();

		panel.size( pw, ph );
		panel.x = insets.left + (w - pw) / 2f;
		panel.y = insets.top + top;
		add( panel );

		if (lastIdx == 1){
			WndChessJournal.ChessGearTab gearTab = new WndChessJournal.ChessGearTab();
			add( gearTab );
			gearTab.setRect(
					panel.x + panel.marginLeft(),
					panel.y + panel.marginTop(),
					panel.width() - panel.marginHor(),
					panel.height() - panel.marginVer() );
			gearTab.updateList();
		} else {
			WndChessJournal.ChessMonsterTab monsterTab = new WndChessJournal.ChessMonsterTab();
			add( monsterTab );
			monsterTab.setRect(
					panel.x + panel.marginLeft(),
					panel.y + panel.marginTop(),
					panel.width() - panel.marginHor(),
					panel.height() - panel.marginVer() );
			monsterTab.updateList();
		}

		float tabW = (pw - 2) / 2f;
		StyledButton btnMonsters = new StyledButton(
				lastIdx == 0 ? Chrome.Type.GREY_BUTTON_TR : Chrome.Type.GREY_BUTTON, "怪物图鉴", 7 ){
			@Override
			protected void onClick(){
				if (lastIdx != 0){
					lastIdx = 0;
					ShatteredPixelDungeon.seamlessResetScene();
				}
			}
		};
		btnMonsters.icon( new ItemSprite( ItemSpriteSheet.MOB_HOLDER ) );
		if (lastIdx == 0) btnMonsters.textColor( Window.TITLE_COLOR );
		btnMonsters.setRect( panel.x, panel.y + panel.height() + 2, tabW, 22 );
		add( btnMonsters );

		StyledButton btnGear = new StyledButton(
				lastIdx == 1 ? Chrome.Type.GREY_BUTTON_TR : Chrome.Type.GREY_BUTTON, "武器图鉴", 7 ){
			@Override
			protected void onClick(){
				if (lastIdx != 1){
					lastIdx = 1;
					ShatteredPixelDungeon.seamlessResetScene();
				}
			}
		};
		btnGear.icon( new ItemSprite( ItemSpriteSheet.WEAPON_HOLDER ) );
		if (lastIdx == 1) btnGear.textColor( Window.TITLE_COLOR );
		btnGear.setRect( btnMonsters.right() + 2, panel.y + panel.height() + 2, tabW, 22 );
		add( btnGear );

		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		fadeIn();
	}

	@Override
	protected void onBackPressed(){
		ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
	}
}
