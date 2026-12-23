/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGameInProgress;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.RectF;

import java.util.ArrayList;

public class StartScene extends PixelScene {
	
	private static final int SLOT_WIDTH = 120;
	private static final int SLOT_HEIGHT = 22;
	/**
	 * 剑仙存档槽：40×40 专属立绘需要 48 高、160 宽。
	 * 只对剑仙槽生效；其他职业仍走 120×22，布局完全不变。
	 */
	private static final int JX_SLOT_WIDTH = 160;
	private static final int JX_SLOT_HEIGHT = 48;

	/** 剑仙槽加宽（160），其他职业保持 120。 */
	private static int slotWidth( GamesInProgress.Info info ){
		return info != null
				&& info.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
				? JX_SLOT_WIDTH : SLOT_WIDTH;
	}

	/** 剑仙槽加高（48），其他职业保持 22。 */
	private static int slotHeight( GamesInProgress.Info info ){
		return info != null
				&& info.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
				? JX_SLOT_HEIGHT : SLOT_HEIGHT;
	}
	
	@Override
	public void create() {
		super.create();
		
		Badges.loadGlobal();
		Journal.loadGlobal();
		
		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground(w, h);
		add( BG );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;
		
		ExitButton btnExit = new ExitButton();
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );
		
		IconTitle title = new IconTitle( Icons.ENTER.get(), Messages.get(this, "title"));
		title.setSize(200, 0);
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f
		);
		align(title);
		add(title);
		
		//惊天大变（观察者防守）：本模式只认第 99 槽 —— 既看不到原版存档，原版也扫不到它。
		//下面整段的「列存档 / 点开继续或删除」与原版同一套代码，只是数据源和槽号换掉。
		//地牢之弈（2026-10-29）：同样只认自己的 97 号槽，与观察者共用下面这套「列存档」逻辑。
		//试炼之地（2026-10-31）：只认自己的 96 号槽（独立存档系统）。
		final boolean chess = com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active;
		final boolean trial = com.shatteredpixel.shatteredpixeldungeon.TrialMode.active;
		final boolean pokemon = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
		final boolean spectator = SpectatorMode.active || trial;
		final int modeSlot = (trial
					? com.shatteredpixel.shatteredpixeldungeon.TrialMode.SAVE_SLOT
					: (pokemon
						? com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SAVE_SLOT
						: SpectatorMode.SAVE_SLOT));
		//宝可梦模式：4 个存档槽（92–95），与原版一样列出全部进行中的存档
		final int slotMax = chess ? com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.SAVE_SLOTS.length : spectator ? 1
				: (pokemon ? com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SAVE_SLOT_COUNT
						: GamesInProgress.MAX_SLOTS);

		ArrayList<GamesInProgress.Info> games = new ArrayList<>();
		if (spectator){
			GamesInProgress.Info modeSave = GamesInProgress.check(modeSlot);
			if (modeSave != null) games.add(modeSave);
		} else {
			games = GamesInProgress.checkAll();
		}

		int slotCount = Math.min(slotMax, games.size()+1);
		int slotGap = 10 - slotCount;
		int slotsHeight = 14;
		for (GamesInProgress.Info game : games) slotsHeight += slotHeight(game);
		if (games.size() < slotMax) slotsHeight += SLOT_HEIGHT;
		slotsHeight += (slotCount-1)* slotGap;

		while (slotGap >= 2 && slotsHeight > (h-title.bottom()-2)){
			slotGap--;
			slotsHeight -= slotCount-1;
		}
		
		float yPos = insets.top + (h - slotsHeight + title.bottom() + 2)/2f - 4;
		yPos = Math.max(yPos, title.bottom()+2);
		float slotLeft = insets.left + (w - SLOT_WIDTH) / 2f;
		
		for (GamesInProgress.Info game : games) {
			SaveSlotButton existingGame = new SaveSlotButton();
			existingGame.set(game.slot);
			int sw = slotWidth(game);
			int sh = slotHeight(game);
			existingGame.setRect(insets.left + (w - sw) / 2f, yPos, sw, sh);
			yPos += sh + slotGap;
			align(existingGame);
			add(existingGame);
			
		}
		
		if (games.size() < slotMax && (spectator || GamesInProgress.firstEmpty() > 0)){
			SaveSlotButton newGame = new SaveSlotButton();
			newGame.set(spectator ? modeSlot : GamesInProgress.firstEmpty());
			newGame.setRect(slotLeft, yPos, SLOT_WIDTH, SLOT_HEIGHT);
			yPos += SLOT_HEIGHT + slotGap;
			align(newGame);
			add(newGame);
		}
		
		GamesInProgress.curSlot = 0;

		String sortText = "";
		switch (SPDSettings.gamesInProgressSort()){
			case "level":
				sortText = Messages.get(this, "sort_level");
				break;
			case "last_played":
				sortText = Messages.get(this, "sort_recent");
				break;
		}

		StyledButton btnSort = new StyledButton(Chrome.Type.TOAST_TR, sortText, 6){
			@Override
			protected void onClick() {
				super.onClick();

				if (SPDSettings.gamesInProgressSort().equals("level")){
					SPDSettings.gamesInProgressSort("last_played");
				} else {
					SPDSettings.gamesInProgressSort("level");
				}

				ShatteredPixelDungeon.seamlessResetScene();
			}
		};
		btnSort.textColor(0xCCCCCC);

		if (yPos + 10 > Camera.main.height) {
			btnSort.setRect(slotLeft - btnSort.reqWidth() - 6, Camera.main.height - 14, btnSort.reqWidth() + 4, 12);
		} else {
			btnSort.setRect(slotLeft, yPos, btnSort.reqWidth() + 4, 12);
		}
		if (games.size() >= 2) add(btnSort);

		fadeIn();

		//自动跑局：跳过这一页，等价于点 99 槽那个「新游戏」按钮 → 直奔配装界面。
		if (SpectatorMode.autoRunActive()) {
			GamesInProgress.selectedClass = null;
			GamesInProgress.curSlot = SpectatorMode.SAVE_SLOT;
			ShatteredPixelDungeon.switchNoFade( SpectatorLoadoutScene.class );
		}
	}

	@Override
	protected void onBackPressed() {
		//观察者模式：回**模式主页面**（玩家口径 2026-10-10）；主模式回主菜单（= 退出模式）不变。
		//地牢之弈（2026-10-29）：同上，回本模式主页。
		//试炼之地（2026-10-31）：同上，回本模式主页。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) {
			ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
		} else if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
			ShatteredPixelDungeon.switchNoFade( TrialTitleScene.class );
		} else if (SpectatorMode.active) {
			ShatteredPixelDungeon.switchNoFade( SpectatorTitleScene.class );
		} else {
			ShatteredPixelDungeon.switchNoFade( TitleScene.class );
		}
	}
	
	private static class SaveSlotButton extends Button {
		
		private NinePatch bg;
		
		private Image hero;
		private RenderedTextBlock name;
		private RenderedTextBlock lastPlayed;
		
		private Image steps;
		private BitmapText depth;
		private Image classIcon;
		private BitmapText level;
		
		private int slot;
		private boolean newGame;
		
		@Override
		protected void createChildren() {
			super.createChildren();
			
			bg = Chrome.get(Chrome.Type.TOAST_TR);
			add( bg );
			
			name = PixelScene.renderTextBlock(9);
			add(name);

			lastPlayed = PixelScene.renderTextBlock(6);
			add(lastPlayed);
		}
		
		public void set( int slot ){
			this.slot = slot;
			GamesInProgress.Info info = GamesInProgress.check(slot);
			newGame = info == null;
			if (newGame){
				name.text( Messages.get(StartScene.class, "new"));
				
				if (hero != null){
					remove(hero);
					hero = null;
					remove(steps);
					steps = null;
					remove(depth);
					depth = null;
					remove(classIcon);
					classIcon = null;
					remove(level);
					level = null;
				}
			} else {
				
				if (info.subClass != HeroSubClass.NONE){
					name.text(Messages.titleCase(info.subClass.title()));
				} else {
					name.text(Messages.titleCase(info.heroClass.title()));
				}
				
				if (hero == null){
					hero = heroImage(info);
					add(hero);
					
					steps = new Image(Icons.get(Icons.STAIRS));
					add(steps);
					depth = new BitmapText(PixelScene.pixelFont);
					add(depth);
					
					classIcon = new Image(Icons.get(info.heroClass));
					add(classIcon);
					level = new BitmapText(PixelScene.pixelFont);
					add(level);
				} else {
					hero.copy(heroImage(info));
					
					classIcon.copy(Icons.get(info.heroClass));
				}

				long diff = Game.realTime - info.lastPlayed;
				if (diff > 99L * 30 * 24 * 60 * 60_000){
					lastPlayed.text(" "); //show no text for >99 months ago
				} else if (diff < 60_000){
					lastPlayed.text(Messages.get(StartScene.class, "one_minute_ago"));
				} else if (diff < 2 * 60 * 60_000){
					lastPlayed.text(Messages.get(StartScene.class, "minutes_ago", diff / 60_000));
				} else if (diff < 2 * 24 * 60 * 60_000){
					lastPlayed.text(Messages.get(StartScene.class, "hours_ago", diff / (60 * 60_000)));
				} else if (diff < 2L * 30 * 24 * 60 * 60_000){
					lastPlayed.text(Messages.get(StartScene.class, "days_ago", diff / (24 * 60 * 60_000)));
				} else {
					lastPlayed.text(Messages.get(StartScene.class, "months_ago", diff / (30L * 24 * 60 * 60_000)));
				}
				
				depth.text(Integer.toString(info.chessWave > 0 ? info.chessWave : info.depth));
				depth.measure();
				
				level.text(Integer.toString(info.level));
				level.measure();
				
				if (info.challenges > 0){
					name.hardlight(Window.TITLE_COLOR);
					lastPlayed.hardlight(Window.TITLE_COLOR);
					depth.hardlight(Window.TITLE_COLOR);
					level.hardlight(Window.TITLE_COLOR);
				} else {
					name.resetColor();
					lastPlayed.resetColor();
					depth.resetColor();
					level.resetColor();
				}

				if (info.daily){
					if (info.dailyReplay){
						steps.hardlight(1f, 0.5f, 2f);
					} else {
						steps.hardlight(0.5f, 1f, 2f);
					}
				} else if (!info.customSeed.isEmpty()){
					steps.hardlight(1f, 1.5f, 0.67f);
				}
				
			}
			
			layout();
		}
		
		/** 存档槽位角色预览图：骑士/剑仙/机关师图集帧位与普通英雄不同，必须走专属头像裁切。 */
		private Image heroImage( GamesInProgress.Info info ){
			if (info.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT
					|| info.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
					|| info.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER){
				//剑仙走 avatarSave：40×40 专属立绘；骑士/机关师回退到 16×16 头像。
				return HeroSprite.avatarSave(info.heroClass, info.armorTier);
			}
			return new Image(info.heroClass.spritesheet(), HeroSprite.displayOffsetX(info.heroClass), 15*info.armorTier, 12, 15);
		}

		@Override
		protected void layout() {
			super.layout();
			
			bg.x = x;
			bg.y = y;
			bg.size( width, height );
			
			if (hero != null){
				hero.x = x+8;
				hero.y = y + (height - hero.height())/2f;
				align(hero);
				
				name.setPos(
						hero.x + hero.width() + 6,
						y + (height - name.height() - lastPlayed.height() - 2)/2f
				);
				align(name);

				lastPlayed.setPos(
						hero.x + hero.width() + 6,
						name.bottom()+2
				);
				
				classIcon.x = x + width - 24 + (16 - classIcon.width())/2f;
				classIcon.y = y + (height - classIcon.height())/2f;
				align(classIcon);
				
				level.x = classIcon.x + (classIcon.width() - level.width()) / 2f;
				level.y = classIcon.y + (classIcon.height() - level.height()) / 2f + 1;
				align(level);
				
				steps.x = x + width - 40 + (16 - steps.width())/2f;
				steps.y = y + (height - steps.height())/2f;
				align(steps);
				
				depth.x = steps.x + (steps.width() - depth.width()) / 2f;
				depth.y = steps.y + (steps.height() - depth.height()) / 2f + 1;
				align(depth);
				
			} else {
				name.setPos(
						x + (width - name.width())/2f,
						y + (height - name.height())/2f
				);
				align(name);
			}
			
			
		}
		
		@Override
		protected void onClick() {
			if (newGame) {
				//宝可梦模式：只有真正选空槽开新局才启用开放地图；
				//续档/读档由下面 else 分支复位，旧档无队伍容器时也不会被误判成新局。
				if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
					com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.beginNewRun();
				}
				GamesInProgress.selectedClass = null;
				GamesInProgress.curSlot = slot;
				//观察者模式（玩家口径 2026-10-10）：新建档先走**配装界面**，配完再进选职业；
				//续档（下面的 else 分支）不经过配装，用存档里那套，旧档背包不会被新配装改掉。
				//非模式保持原样，直奔选职业。
				if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) {
					//地牢之弈（2026-12-02 重置）：不再走旧配装/布置界面，直接选职业进入棋盘。
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
				} else if (SpectatorMode.active) {
					ShatteredPixelDungeon.switchScene(SpectatorLoadoutScene.class);
				} else {
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
				}
			} else {
				if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
					com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.prepareResume();
				}
				ShatteredPixelDungeon.scene().add( new WndGameInProgress(slot));
			}
		}
	}
}
