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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.effects.BadgeBanner;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBadge;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndLockedBosses;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndLockedSwords;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BadgesGrid extends Component {

	ArrayList<BadgeButton> badgeButtons;

	/** 是否显示「本局已无法解锁」的红色叉（仅局内·全局页传入 true；主菜单/结算界面为 false）。 */
	private boolean showRunFeasibility;

	public BadgesGrid( boolean global ){
		this( global, false );
	}

	public BadgesGrid( boolean global, boolean showRunFeasibility ){
		super();
		this.showRunFeasibility = showRunFeasibility;
		//「鉴查百剑」：建格子前先按收集进度兜底重扫一次（已集齐但徽章还没亮时当场补发），
		//否则玩家会看到"18/18 却仍显示未解锁"，要等换层/重开才刷新
		if (global) Badges.recheckSwordCollector();
		badgeButtons = new ArrayList<>();

		for (Badges.Badge badge : Badges.filterReplacedBadges( global )) {

			if (badge.type == Badges.BadgeType.HIDDEN) {
				continue;
			}

			BadgeButton button = new BadgeButton( badge, true, false );
			add( button );
			badgeButtons.add(button);
		}

		if (global) {

			ArrayList<Badges.Badge> lockedBadges = new ArrayList<>();
			for (Badges.Badge badge : Badges.Badge.values()) {
				if (badge.type != Badges.BadgeType.HIDDEN && !Badges.isUnlocked(badge)) {
					lockedBadges.add(badge);
				}
			}
			Badges.filterBadgesWithoutPrerequisites(lockedBadges);

			for (Badges.Badge badge : lockedBadges) {
				BadgeButton button = new BadgeButton( badge, false,
						showRunFeasibility && Badges.isRunUnobtainable( badge ) );
				add(button);
				badgeButtons.add(button);
			}

		}

	}

	@Override
	protected void layout() {
		super.layout();

		//determines roughly how much space each badge will get ideally, determines columns based on that
		float badgeArea = (float) Math.sqrt(width * height / badgeButtons.size());
		int nCols = Math.round(width / badgeArea);

		int nRows = (int) Math.ceil(badgeButtons.size()/(float)nCols);

		float badgeWidth = width()/nCols;
		float badgeHeight = height()/nRows;

		for (int i = 0; i < badgeButtons.size(); i++){
			int row = i / nCols;
			int col = i % nCols;
			BadgeButton button = badgeButtons.get(i);
			float cellTop = top() + row * badgeHeight;
			button.setPos(
					left() + col * badgeWidth + (badgeWidth - button.width()) / 2,
					cellTop + (badgeHeight - button.height()) / 2);
			PixelScene.align(button);
			//按"格子框"重排图标与「鉴查百剑」的两行小字（保证落在格内、不被挤出去或裁掉）
			button.layoutIn( cellTop, badgeHeight );
		}
	}

	private static class BadgeButton extends Button {

		private Badges.Badge badge;
		private boolean unlocked;
		/** 本局已无法解锁（仅局内·全局页对未解锁徽章可能为 true） */
		private boolean runUnobtainable;

		private Image icon;
		/** 命中「本局已无法解锁」时叠加的红色叉 */
		private Image cross;
		/** 「鉴查百剑」专属：图标下方的进度行与提示行（其它徽章为 null，零变化） */
		private RenderedTextBlock progress;
		private RenderedTextBlock hint;

		public BadgeButton( Badges.Badge badge, boolean unlocked, boolean runUnobtainable ) {
			super();

			this.badge = badge;
			this.unlocked = unlocked;
			this.runUnobtainable = runUnobtainable;

			icon = BadgeBanner.image(badge.image);
			if (!unlocked) {
				icon.brightness(0.4f);
			}
			add(icon);

			if (runUnobtainable) {
				cross = Icons.get( Icons.CLOSE );
				cross.hardlight( 0xFF3B30 );   //红色
				add(cross);
			}

			//「鉴查百剑」/「百战屠神」：徽章格下方额外两行（进度 + 点击提示），仅这两枚徽章
			//已集齐（徽章已解锁）后不再显示进度与"点击查看未解锁"提示（用户 2026-10-20 口径）
			if ((badge == Badges.Badge.SWORD_COLLECTOR || badge == Badges.Badge.BOSS_HUNTER) && !unlocked) {
				String progressText;
				String hintText;
				if (badge == Badges.Badge.BOSS_HUNTER){
					progressText = Messages.get( Badges.class, "boss_hunter_progress",
							Badges.bossesSlainCount(), Badges.bossesTargetCount() );
					hintText = Messages.get( Badges.class, "boss_hunter_hint" );
				} else {
					progressText = Messages.get( Badges.class, "sword_collector_progress",
							Badges.swordsCollectedCount(), Badges.swordsTargetCount() );
					hintText = Messages.get( Badges.class, "sword_collector_hint" );
				}
				progress = PixelScene.renderTextBlock( progressText, 6 );
				progress.hardlight( 0xE8C86A );    //暖金：与徽章标题一致
				add( progress );

				hint = PixelScene.renderTextBlock( hintText, 5 );
				hint.hardlight( 0xAAAAAA );
				add( hint );
			}

			setSize( icon.width(), icon.height()
					+ (progress != null ? (2 + progress.height() + hint.height()) : 0) );
		}

		@Override
		protected void layout() {
			super.layout();
			//无格子信息时（如场景重建前的初次布局）：按按钮自身高度自居中
			layoutIn( y, height );
		}

		/**
		 * 把图标 + 两行小字整体压在 [boxTop, boxTop+boxH] 内。
		 * 网格 layout 会把当前**格子框**传进来，保证「鉴查百剑」的进度/提示行一定落在格内
		 * （否则按钮因多两行变高、被网格按按钮高度排版时会被挤出格或被上层滚动区裁掉）。
		 */
		void layoutIn( float boxTop, float boxH ) {
			float textH = progress != null ? (2 + progress.height() + hint.height()) : 0;
			float iconTop = boxTop + Math.max( 0, (boxH - icon.height() - textH) / 2f );

			icon.x = x + (width - icon.width()) / 2;
			icon.y = iconTop;

			if (progress != null) {
				progress.setPos( x + (width - progress.width()) / 2f, icon.y + icon.height() + 2 );
				PixelScene.align( progress );
				hint.setPos( x + (width - hint.width()) / 2f, progress.bottom() );
				PixelScene.align( hint );
			}

			if (cross != null) {
				//叉按图标尺寸等比缩放并居中（BadgeBanner 图标 16×16，Icons.CLOSE 为 11×11）
				float s = width / 18f;
				cross.scale.set( s );
				cross.x = x + (width - cross.width() * s) / 2;
				cross.y = icon.y + (icon.height() - cross.height() * s) / 2;
			}
		}

		@Override
		public void update() {
			super.update();

			if (unlocked) {
				//琉光卡（我即是神 / 终焉霸神）：星闪频率显著提高，突出特殊卡面
				float sparkleChance = Badges.isLustreCard( badge )
						? Game.elapsed * 0.9f
						: Game.elapsed * 0.1f;
				if (Random.Float() < sparkleChance) {
					BadgeBanner.highlight( icon, badge.image );
				}
			}
		}

		@Override
		protected void onClick() {
			Sample.INSTANCE.play( Assets.Sounds.CLICK, 0.7f, 0.7f, 1.2f );
			//「鉴查百剑」：未集齐时点击徽章图标 → 未解锁剑清单弹窗（用户 2026-10-19 口径）；
			//「百战屠神」：未集齐时点击 → 未击杀 BOSS 清单弹窗（2026-11-04 口径，与百剑同款交互）；
			//已集齐（已解锁）后不再给未解锁清单入口，改为与其它徽章一样进详情窗（用户 2026-10-20 口径）
			if (badge == Badges.Badge.SWORD_COLLECTOR && !unlocked) {
				Game.scene().addToFront( new WndLockedSwords() );
			} else if (badge == Badges.Badge.BOSS_HUNTER && !unlocked) {
				Game.scene().addToFront( new WndLockedBosses() );
			} else {
				Game.scene().addToFront( new WndBadge( badge, unlocked, runUnobtainable ) );
			}
		}

		@Override
		protected String hoverText() {
			return badge.title();
		}
	}

}