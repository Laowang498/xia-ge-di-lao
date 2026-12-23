/*
 * 宝可梦模式·独立主页面
 *
 * 玩家口径（2026-11-10）：宝可梦模式要有自己的主页，而不是直接进 StartScene。
 * 本页只做导航，不改任何战斗/存档逻辑：
 *   继续冒险 → StartScene（宝可梦 95 号槽）
 *   新的冒险 → HeroSelectScene（已有存档时二次确认覆盖）
 *   图鉴     → WndPokemonCodex
 *   返回主菜单 → TitleScene（由 TitleScene.create 复位 PokemonMode.exit）
 *
 * 美术：复用 TitleBackground 与现有图标，零新增资源。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPokemonCodex;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

public class PokemonTitleScene extends PixelScene {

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

		RenderedTextBlock title = PixelScene.renderTextBlock( "宝可梦模式", 16 );
		title.hardlight( 0xFFFF00 );
		title.setPos( insets.left + (w - title.width()) / 2f, insets.top + h * 0.16f );
		align( title );
		add( title );

		RenderedTextBlock sub = PixelScene.renderTextBlock( "驯兽师与宠物的地牢冒险", 8 );
		sub.hardlight( 0xaaaaaa );
		sub.setPos( insets.left + (w - sub.width()) / 2f, title.bottom() + 6 );
		add( sub );

		//多存档（2026-11-10）：4 个槽 92–95；列出全部，按最近游玩取「继续」目标
		int saveCount = 0;
		int latestSlot = -1;
		long latestTime = -1;
		int latestDepth = 1;
		int latestLevel = 1;
		for (int slot : PokemonMode.SAVE_SLOTS){
			GamesInProgress.Info info = GamesInProgress.check( slot );
			if (info != null){
				saveCount++;
				if (info.lastPlayed >= latestTime){
					latestTime = info.lastPlayed;
					latestSlot = slot;
					latestDepth = info.depth;
					latestLevel = info.level;
				}
			}
		}
		final boolean hasSave = saveCount > 0;
		final int continueSlot = latestSlot;

		RenderedTextBlock desc = PixelScene.renderTextBlock(
				"投出驯兽球收服怪物，让宠物代替你战斗。\n"
						+ "收服、培养、组队，带着伙伴一路向下。", 7 );
		desc.maxWidth( (int)(w - 24) );
		desc.hardlight( 0xcccccc );
		desc.setPos( insets.left + (w - desc.width()) / 2f, sub.bottom() + 10 );
		add( desc );

		//存档摘要：存档数量 + 最近一局的层数/等级
		RenderedTextBlock saveInfo = PixelScene.renderTextBlock(
				hasSave
						? "存档 " + saveCount + "/" + PokemonMode.SAVE_SLOT_COUNT
								+ " · 最近：第 " + latestDepth + " 层 · 等级 " + latestLevel
						: "暂无存档", 6 );
		saveInfo.hardlight( hasSave ? 0xFFD37F : 0x888888 );
		saveInfo.setPos( insets.left + (w - saveInfo.width()) / 2f, desc.bottom() + 8 );
		add( saveInfo );

		final int BTN_H = 20;
		final int GAP = 5;
		float btnW = Math.min( 220, w - 24 );
		float left = insets.left + (w - btnW) / 2f;
		float top = saveInfo.bottom() + 12;

		StyledButton btnContinue = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "继续冒险" ){
			@Override
			protected void onClick(){
				startGame( continueSlot );
			}
		};
		btnContinue.icon( Icons.get( Icons.ENTER ) );
		btnContinue.enable( hasSave );
		btnContinue.setRect( left, top, btnW, BTN_H );
		add( btnContinue );

		StyledButton btnNew = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "新的冒险" ){
			@Override
			protected void onClick(){
				startNewGame();
			}
		};
		btnNew.icon( Icons.get( Icons.PLUS ) );
		btnNew.setRect( left, btnContinue.bottom() + GAP, btnW, BTN_H );
		add( btnNew );

		StyledButton btnCodex = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "图鉴" ){
			@Override
			protected void onClick(){
				addToFront( new WndPokemonCodex() );
			}
		};
		btnCodex.icon( Icons.get( Icons.CATALOG ) );
		btnCodex.setRect( left, btnNew.bottom() + GAP, btnW, BTN_H );
		add( btnCodex );

		StyledButton btnRanking = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "排行榜" ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade(
						com.shatteredpixel.shatteredpixeldungeon.scenes.PokemonRankingsScene.class );
			}
		};
		btnRanking.icon( Icons.get( Icons.RANKINGS ) );
		btnRanking.setRect( left, btnCodex.bottom() + GAP, btnW, BTN_H );
		add( btnRanking );

		StyledButton btnBack = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "返回主菜单" ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( TitleScene.class );
			}
		};
		btnBack.setRect( left, btnRanking.bottom() + GAP, btnW, BTN_H );
		add( btnBack );

		ExitButton btnExit = new ExitButton();
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		fadeIn();
	}

	/** 继续冒险：与原版一样进入读档列表（列出 92–95 全部存档）。 */
	private void startGame( int slot ){
		PokemonMode.enter();
		GamesInProgress.curSlot = slot > 0 ? slot : PokemonMode.SAVE_SLOT;
		ShatteredPixelDungeon.switchNoFade( StartScene.class );
	}

	/** 新的冒险：占用第一个空槽；4 个槽全满时提示先删档。 */
	private void startNewGame(){
		PokemonMode.enter();
		com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.beginNewRun();
		int slot = GamesInProgress.firstEmpty();
		if (slot == -1){
			addToFront( new WndOptions( "存档已满",
					"宝可梦模式的 4 个存档槽都已被占用。\n请先在「继续冒险」里删除一个存档，或覆盖其中一个。",
					"取消", "读取存档" ){
				@Override
				protected void onSelect( int index ){
					if (index == 1){
						startGame( PokemonMode.SAVE_SLOT );
					}
				}
			} );
			return;
		}
		GamesInProgress.selectedClass = null;
		GamesInProgress.curSlot = slot;
		ShatteredPixelDungeon.switchScene( HeroSelectScene.class );
	}

	@Override
	protected void onBackPressed(){
		ShatteredPixelDungeon.switchNoFade( TitleScene.class );
	}
}
