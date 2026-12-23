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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialChallenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public class WndChallenges extends Window {

	private static final int WIDTH		= 120;
	private static final int TTL_HEIGHT = 16;
	private static final int BTN_HEIGHT = 16;
	private static final int GAP        = 1;

	private boolean editable;
	private ArrayList<CheckBox> boxes;

	/**
	 * 观察者模式专用挑战页（2026-10-28 玩家口径：双重困难与现有挑战并列，但观察者模式原本一个挑战都选不了，
	 * 所以这一页**只列它一项**）。普通模式的构造走下面那个重载，行为一个字节都不变。
	 */
	private boolean spectatorOnly;
	private final boolean trial;
	private RenderedTextBlock trialTitle;

	private void refreshTrialTitle() {
		if (!trial) return;
		trialTitle.text( Messages.get(WndChallenges.class, "trial_count",
				rookieSelectedCount(), masks.length) );
		trialTitle.setPos( (WIDTH - trialTitle.width()) / 2, (TTL_HEIGHT - trialTitle.height()) / 2 );
		PixelScene.align(trialTitle);
	}

	private String[] keys;
	private int[] masks;

	// ── 菜鸟模式（2026-11-11 玩家口径）────────────────────────────────────────
	/** 菜鸟挑战上限生效中：可编辑 + 普通挑战页 + 菜鸟模式有效（观察者页/只读视图不生效）。 */
	private boolean rookieLimit;
	/** 菜鸟模式顶部提示行（仅 rookieLimit 时创建） */
	private RenderedTextBlock rookieHint;

	/** 菜鸟模式复选框：选满 7 个后拒绝再勾选未选项（配合置灰双保险）。 */
	private class RookieCheckBox extends CheckBox {
		RookieCheckBox( String label ){ super( label ); }
		@Override
		protected void onClick() {
			if (!checked() && rookieSelectedCount() >= Challenges.ROOKIE_MAX_CHALLENGES){
				return;	//已满 7 个：不再勾选
			}
			super.onClick();
			refreshRookieActive();
		}
	}

	private int rookieSelectedCount(){
		int count = 0;
		for (CheckBox cb : boxes){
			if (cb.checked()) count++;
		}
		return count;
	}

	/** 菜鸟模式：满 7 个后未勾选项全部置灰，取消一个即恢复可点。 */
	private void refreshRookieActive(){
		if (!rookieLimit) return;
		boolean full = rookieSelectedCount() >= Challenges.ROOKIE_MAX_CHALLENGES;
		for (CheckBox cb : boxes){
			cb.active = editable && (!full || cb.checked());
		}
	}

	public WndChallenges( int checked, boolean editable ) {
		this( checked, editable, false, !editable && TrialMode.active );
	}

	public WndChallenges( int checked, boolean editable, boolean spectatorOnly ) {
		this( checked, editable, spectatorOnly, false );
	}

	public WndChallenges( int checked, boolean editable, boolean spectatorOnly, boolean trial ) {

		super();

		this.editable = editable;
		this.spectatorOnly = spectatorOnly;
		this.trial = trial && !spectatorOnly;

		//菜鸟模式（2026-11-11）：总挑战数 ≤ 7；只挂普通挑战页的可编辑视图（游戏设置/开局选挑战），
		//观察者专属页与局内只读视图一字不变
		rookieLimit = editable && !spectatorOnly && !this.trial && SPDSettings.rookieActive();

		//观察者模式：只渲染「双重困难 / 超级AI」两项。普通挑战的 keys/masks 照原样用。
		keys  = spectatorOnly ? new String[]{ "double_hard", "super_ai" } : Challenges.NAME_IDS;
		masks = spectatorOnly ? new int[]{ Challenges.DOUBLE_HARD, Challenges.SUPER_AI } : Challenges.MASKS;

		if (this.trial) {
			masks = TrialChallenges.masks();
			keys = TrialChallenges.names();
		}
		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get(this, "title"), this.trial ? 9 : 12 );
		if (this.trial) trialTitle = title;
		title.hardlight( TITLE_COLOR );
		title.setPos(
				(WIDTH - title.width()) / 2,
				(TTL_HEIGHT - title.height()) / 2
		);
		PixelScene.align(title);
		add( title );

		//菜鸟模式：标题下方加一行提示
		float header = TTL_HEIGHT;
		if (rookieLimit){
			rookieHint = PixelScene.renderTextBlock( Messages.get(this, "rookie_hint"), 8 );
			rookieHint.hardlight( 0xE8C86A );
			rookieHint.setPos( (WIDTH - rookieHint.width()) / 2, header );
			PixelScene.align(rookieHint);
			add( rookieHint );
			header += 12;
		}

		boxes = new ArrayList<>();

		//挑战数量增至 12 项后，横屏下限（160px）单列会超出屏幕：列表改为滚动容器，窗高按小屏可用高度截断
		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );

		float pos = 0;
		for (int i=0; i < keys.length; i++) {

			final String challenge = keys[i];

			String label = Messages.titleCase(Messages.get(Challenges.class, challenge));
			CheckBox cb = rookieLimit ? new RookieCheckBox(label)
					: this.trial ? new CheckBox(label) {
						@Override
						protected void onClick() {
							super.onClick();
							refreshTrialTitle();
						}
					} : new CheckBox(label);
			cb.checked( (checked & masks[i]) != 0 );
			cb.active = editable;
			//滚动列表内按钮不吞指针事件，否则手机端从按钮上拖动无法滚动（TalentButton 同款）
			cb.allowScrollDrag();

			if (i > 0) {
				pos += GAP;
			}
			cb.setRect( 0, pos, WIDTH-16, BTN_HEIGHT );

			pane.content().add( cb );
			boxes.add( cb );

			IconButton info = new IconButton(Icons.get(Icons.INFO)){
				@Override
				protected void onClick() {
					super.onClick();
					ShatteredPixelDungeon.scene().add(
							new WndMessage(Messages.get(Challenges.class, challenge+"_desc"))
					);
				}
			};
			info.setRect(cb.right(), pos, 16, BTN_HEIGHT);
			info.allowScrollDrag();	//同上：滚动列表内按钮不吞指针事件
			pane.content().add( info );

			pos = cb.bottom();
		}
		pane.content().setSize( WIDTH, (int)pos );
		refreshTrialTitle();

		//菜鸟模式：初始勾选可能已超过 7 个（旧设置遗留），先置灰多余项
		refreshRookieActive();

		//可用高度按"最小屏"口径（含全屏UI模式）并扣除标题（及菜鸟提示行）与窗口边框，保证任意屏幕不溢出
		float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
				: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
		float availHeight = minHeight - header - chrome.marginVer() - 4;
		float viewHeight = Math.min( pos, availHeight );

		//先确定窗口尺寸（resize 会重定位窗口相机），再设定滚动区：
		//ScrollPane.layout 会用窗口相机把内容相机定位到屏幕坐标，顺序反了会让列表整体偏移、溢出窗口（同 BUG 048）
		resize( WIDTH, (int)(header + viewHeight) );
		pane.setRect( 0, header, WIDTH, viewHeight );
	}

	@Override
	public void onBackPressed() {

		if (editable) {
			//两页各写各的键、互不覆盖：观察者页只写双重困难的独立开关，
			//普通页**与原版逐字一致**地只用复选框重建普通挑战位（不再「保住」那个高位 ——
			//玩家反馈的「普通模式取消勾选无效」就是它：普通页看不到也点不掉那一位）。
			if (spectatorOnly) {
				SPDSettings.doubleHard( boxes.size() > 0 && boxes.get( 0 ).checked() );
				SPDSettings.superAI( boxes.size() > 1 && boxes.get( 1 ).checked() );
			} else {
				int value = 0;
				//菜鸟模式（2026-11-11）：存回时兜底只保留前 7 个勾选位（按 MASKS 顺序）
				int kept = 0;
				for (int i=0; i < boxes.size(); i++) {
					if (boxes.get( i ).checked()) {
						if (rookieLimit && kept >= Challenges.ROOKIE_MAX_CHALLENGES) break;
						value |= masks[i];
						kept++;
					}
				}
				if (trial) TrialChallenges.select(value);
				else SPDSettings.challenges( value );
			}
		}

		super.onBackPressed();
	}
}