/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·真结局场景
 *
 * 由第31层「终焉之门」（FinaleGate）交互进入：
 *  - 黑底 + 终焉文案 + 「结束」按钮，音乐使用 THEME_FINALE；
 *  - 结束后按胜利结算（Dungeon.win）、删档、进排行榜；
 *  - 与 AmuletScene 的正常通关口径一致：正常局 +1 护符货币（作弊局/种子局不发），
 *    并补上胜利/挑战者成就校验。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FinaleGate;
import com.shatteredpixel.shatteredpixeldungeon.effects.BadgeBanner;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.tweeners.Delayer;

public class FinaleEndingScene extends PixelScene {

	private static final int BTN_WIDTH  = 120;
	private static final int BTN_HEIGHT = 20;

	{
		inGameScene = true;
	}

	private StyledButton btnEnd;
	private boolean ended = false;

	@Override
	public void create() {
		super.create();

		Music.INSTANCE.play(Assets.Music.THEME_FINALE, false);

		float width = Camera.main.width;
		float height = Camera.main.height;

		RenderedTextBlock title = renderTextBlock(Messages.get(this, "title"), 12);
		title.hardlight(0xB02A34);
		title.maxWidth((int) (width * 0.8f));
		title.setPos((width - title.width()) / 2f, height * 0.20f);
		align(title);
		add(title);

		ColorBlock line = new ColorBlock(1, 1, 0x5A1620);
		line.size(Math.min(160, width * 0.5f), 1);
		line.x = (width - line.width()) / 2f;
		line.y = title.top() + title.height() + 10;
		align(line);
		add(line);

		RenderedTextBlock body = renderTextBlock(Messages.get(this, "text"), 6);
		body.maxWidth(PixelScene.landscape() ? 200 : 130);
		body.setPos((width - body.width()) / 2f, line.y + 14);
		align(body);
		add(body);

		btnEnd = new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(this, "end")) {
			@Override
			protected void onClick() {
				finishEnding();
			}
		};
		btnEnd.setSize(BTN_WIDTH, BTN_HEIGHT);
		btnEnd.setPos((width - btnEnd.width()) / 2f, Math.min(height - BTN_HEIGHT - 12, body.top() + body.height() + 16));
		align(btnEnd);
		add(btnEnd);

		//与正常通关（AmuletScene）对齐：进结局即校验胜利/挑战者成就
		Badges.validateVictory();
		Badges.validateChampion(Challenges.activeChallenges());

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		finishEnding();
	}

	private void finishEnding() {
		if (ended) {
			return;
		}
		ended = true;

		if (btnEnd != null) {
			btnEnd.enable(false);
		}

		//护符口径 2026-10-27：击败克苏鲁 = 底档（12+ 3 / 9+ 2 / 其余 1）+ 克苏鲁加成（9+ +2 / 3+ +1）；
		//作弊局（开过控制台）与种子局不发放。
		MetaProgress.loadGlobal();
		if (!Dungeon.consoleCheated && Dungeon.customSeedText.isEmpty()){
			MetaProgress.addYendorCharm( MetaProgress.victoryCharmAmount( true ),
					"通关终焉之地（" + Challenges.activeChallenges() + "挑战）" );
			MetaProgress.saveGlobal( true );
		}

		Dungeon.win(FinaleGate.class);
		Dungeon.deleteGame(GamesInProgress.curSlot, true);
		Badges.saveGlobal();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_2, Assets.Music.THEME_1},
				new float[]{1, 1},
				false);

		add(new Delayer(0.1f) {
			@Override
			protected void onComplete() {
				if (BadgeBanner.isShowingBadges()) {
					FinaleEndingScene.this.add(new Delayer(3f) {
						@Override
						protected void onComplete() {
							Game.switchScene(RankingsScene.class);
						}
					});
				} else {
					Game.switchScene(RankingsScene.class);
				}
			}
		});
	}
}
