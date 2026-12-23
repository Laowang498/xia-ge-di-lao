/*
 * 调试版·界面跳转窗口（2026-11-11）
 *
 * 仅调试版可用（DebugFlags.ACTIVE 门禁，入口在 WndConsole 的「跳转」格）。
 * 提供：
 * - 场景跳转：主标题 / 存档选择 / 宝可梦标题 / 宝可梦排行 / 主排行 / 图鉴日志 / 营地 / 花园
 * - 营地 NPC 界面直开：商人 / 任务板 / 称号皮肤 / 英雄皮肤店
 * - 局内界面：宝可梦队伍面板（需在局内）
 * 局内跳往菜单场景前先 Dungeon.saveGame 防丢档；
 * 每次跳转输出 GLog 提示 + DebugLog 检测口锚点（tag=SPD_DEBUG）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.DebugFlags;
import com.shatteredpixel.shatteredpixeldungeon.DebugLog;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GardenScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.JournalScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PokemonRankingsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PokemonTitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.RankingsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

public class WndDebugJump extends Window {

	private static final int WIDTH = 130;
	private static final int GAP = 2;
	private static final int ROW_H = 16;

	public WndDebugJump(){
		super();

		if (!DebugFlags.ACTIVE){
			//防御：正常版不应到达这里
			hide();
			return;
		}

		RenderedTextBlock title = com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.renderTextBlock( 9 );
		title.text( "调试跳转" );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width())/2f, 0 );
		add( title );

		RenderedTextBlock hint = com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.renderTextBlock( 6 );
		hint.text( "局内跳菜单前自动存档；营地窗口非营地场景打开时奖励特效自动降级。" );
		hint.maxWidth( WIDTH );
		hint.setPos( 0, title.bottom() + 2 );
		add( hint );

		float y = hint.bottom() + GAP;

		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );

		float pos = 0;
		pos = addRow( pane, pos, "主标题页", () -> jumpScene( TitleScene.class, true ) );
		pos = addRow( pane, pos, "存档选择页", () -> jumpScene( StartScene.class, true ) );
		pos = addRow( pane, pos, "宝可梦标题页", () -> jumpScene( PokemonTitleScene.class, true ) );
		pos = addRow( pane, pos, "宝可梦排行榜", () -> jumpScene( PokemonRankingsScene.class, false ) );
		pos = addRow( pane, pos, "主排行榜", () -> jumpScene( RankingsScene.class, false ) );
		pos = addRow( pane, pos, "图鉴/日志", () -> jumpScene( JournalScene.class, true ) );
		pos = addRow( pane, pos, "营地", () -> jumpScene( CampScene.class, true ) );
		pos = addRow( pane, pos, "营地·商人", () -> showWindow( new WndMerchantShop() ) );
		pos = addRow( pane, pos, "营地·任务板", () -> showWindow( new WndQuestBoard() ) );
		pos = addRow( pane, pos, "营地·称号皮肤", () -> showWindow( new WndTitleSkin() ) );
		pos = addRow( pane, pos, "营地·英雄皮肤店", () -> showWindow( new WndHeroSkinShop() ) );
		pos = addRow( pane, pos, "花园", () -> jumpScene( GardenScene.class, true ) );
		pos = addRow( pane, pos, "家园", () -> jumpScene( HomeScene.class, true ) );
		pos = addRow( pane, pos, "传说天赋选择（预览）", () -> showLegendTalentPreview() );
		pos = addRow( pane, pos, "宝可梦队伍面板(局内)", () -> showPartyPanel() );
		if (DebugFlags.ACTIVE && PokemonMode.active){
			pos = addRow( pane, pos, "宝可梦阶段开放层", () -> jumpPokemonStage( false ) );
			pos = addRow( pane, pos, "宝可梦 BOSS 层", () -> jumpPokemonStage( true ) );
		}

		pane.content().setSize( WIDTH, (int)pos );

		//滚动区高度按最小屏幕预留（同 WndLegendTalentList 口径）
		float minHeight = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.interfaceSize() > 0
				? com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.MIN_HEIGHT_FULL
				: (com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.landscape()
					? com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.MIN_HEIGHT_L
					: com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.MIN_HEIGHT_P);
		float avail = minHeight - y - chrome.marginVer() - 4;
		float viewH = Math.min( pos, Math.max( ROW_H * 4, avail ) );

		resize( WIDTH, (int)(y + viewH) );
		pane.setRect( 0, y, WIDTH, viewH );
	}

	/** 添加一行跳转按钮，返回下一行 y */
	private float addRow( ScrollPane pane, float pos, String label, Runnable action ){
		DebugRow row = new DebugRow( label, action );
		row.setRect( 0, pos, WIDTH, ROW_H );
		pane.content().add( row );
		return row.bottom() + GAP;
	}

	/** 场景跳转：inRunSave = 局内时先存档 */
	private void jumpScene( Class<? extends com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene> scene, boolean inRunSave ){
		DebugLog.anchor( "debug_jump_scene", scene.getSimpleName() + " inRunSave=" + inRunSave );
		if (inRunSave){
			saveIfInRun();
		}
		GLog.p( "调试：跳转 " + scene.getSimpleName() );
		hide();
		ShatteredPixelDungeon.switchNoFade( scene );
	}

	/** 场景内窗口直开：局内走 GameScene.show，菜单场景走 scene().add */
	private void showWindow( Window w ){
		DebugLog.anchor( "debug_jump_window", w.getClass().getSimpleName() );
		GLog.p( "调试：打开 " + w.getClass().getSimpleName() );
		hide();
		if (ShatteredPixelDungeon.scene() instanceof GameScene){
			GameScene.show( w );
		} else {
			ShatteredPixelDungeon.scene().add( w );
		}
	}

	/** 宝可梦队伍面板：仅局内可用 */
	private void showPartyPanel(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
			GLog.w( "调试：不在局内，无法打开队伍面板。" );
			return;
		}
		DebugLog.anchor( "debug_jump_window", "WndTamedParty" );
		hide();
		GameScene.show( new WndTamedParty() );
	}

	/** 打开不改动正式选择机会的传说天赋卡片预览。 */
	private void showLegendTalentPreview(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
			GLog.w( "调试：不在存活局内，无法打开传说天赋预览。" );
			return;
		}
		DebugLog.anchor( "debug_jump_window", "WndChooseTalent.preview" );
		GLog.p( "调试：打开传说天赋选择预览" );
		hide();
		GameScene.show( WndChooseTalent.debugPreview() );
	}

	/** 宝可梦阶段跳转：开放层 = 5n-4，BOSS 层 = 5n；走现有 InterlevelScene RETURN 安全路径。 */
	private void jumpPokemonStage( boolean boss ){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null){
			GLog.w( "调试：不在存活局内，无法跳转。" );
			return;
		}
		if (!Dungeon.interfloorTeleportAllowed()){
			GLog.w( "调试：当前无法传送（锁定楼层或特殊区域）。" );
			return;
		}

		int stage = PokemonMapRoute.stageOf( Dungeon.depth );
		int depth = boss
				? PokemonMapRoute.bossDepth( stage )
				: PokemonMapRoute.stageStartDepth( stage );
		DebugLog.anchor( "debug_jump_pokemon_level",
				(boss ? "boss" : "open") + " stage=" + stage + " depth=" + depth );
		GLog.p( "调试：跳转宝可梦第 " + stage + " 阶段"
				+ (boss ? " BOSS 层" : "开放层") + "（第 " + depth + " 层）。" );

		hide();
		Level.beforeTransition();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = 0;
		InterlevelScene.returnPos = -1;
		Game.switchScene( InterlevelScene.class );
	}

	/** 局内先存档（与控制台呼出口径一致，MenuPane 同款） */
	private void saveIfInRun(){
		if (Dungeon.hero != null && Dungeon.hero.isAlive() && GamesInProgress.curSlot > 0){
			try {
				Dungeon.saveGame( GamesInProgress.curSlot );
				DebugLog.anchor( "debug_jump_save", "slot=" + GamesInProgress.curSlot );
			} catch (Throwable t){
				//存档失败不阻断跳转，记录即可
				DebugLog.anchor( "debug_jump_save_failed", t.toString() );
			}
		}
	}

	/** 滚动容器内行按钮：不吞指针事件（allowScrollDrag，拖动滚动不误触） */
	private class DebugRow extends RedButton {

		private final Runnable action;

		DebugRow( String label, Runnable action ){
			super( label, 7 );
			this.action = action;
			allowScrollDrag();
		}

		@Override
		protected void onClick(){
			action.run();
		}
	}
}
