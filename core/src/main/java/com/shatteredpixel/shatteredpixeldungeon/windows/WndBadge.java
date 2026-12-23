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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.effects.BadgeBanner;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;

public class WndBadge extends Window {
	
	private static final int MAX_WIDTH = 125;
	private static final int MARGIN = 4;

	/** 详情窗里的徽章图标与对应成就（琉光卡用于持续星闪） */
	private Image badgeIcon;
	private Badges.Badge badge;
	private boolean unlocked;
	
	public WndBadge( Badges.Badge badge, boolean unlocked ) {
		this( badge, unlocked, false );
	}

	public WndBadge( Badges.Badge badge, boolean unlocked, boolean runUnobtainable ) {
		
		super();

		this.badge = badge;
		this.unlocked = unlocked;
		
		Image icon = BadgeBanner.image( badge.image );
		badgeIcon = icon;
		icon.scale.set( 2 );
		if (!unlocked) icon.brightness(0.4f);
		add( icon );

		RenderedTextBlock title = PixelScene.renderTextBlock( badge.title(), 9 );
		title.maxWidth(MAX_WIDTH - MARGIN * 2);
		title.align(RenderedTextBlock.CENTER_ALIGN);
		title.hardlight(TITLE_COLOR);
		if (!unlocked) title.hardlight( 0x888822 );
		add(title);

		String desc = badge.desc();
		String unlock = Badges.showCompletionProgress(badge);

		if (unlock != null){
			desc += unlock;
		}

		RenderedTextBlock info = PixelScene.renderTextBlock( desc, 6 );
		info.maxWidth(MAX_WIDTH - MARGIN * 2);
		info.align(RenderedTextBlock.CENTER_ALIGN);
		if (!unlocked) {
			info.hardlight( 0x888888 );
			info.setHightlighting( true, 0x888822 );
		}
		add(info);

		//本局已无法解锁提示（仅未解锁的徽章，且仅局内·全局页传入）
		RenderedTextBlock runText = null;
		if (runUnobtainable && !unlocked) {
			runText = PixelScene.renderTextBlock( Messages.get( Badges.class, "run_unobtainable" ), 6 );
			runText.maxWidth(MAX_WIDTH - MARGIN * 2);
			runText.align(RenderedTextBlock.CENTER_ALIGN);
			runText.hardlight( 0xFF3B30 );   //红色
			add(runText);
		}

		//成就解锁提示（未解锁=与描述同灰，已解锁=橙色）
		String unlockLabel = Badges.unlockInfo( badge );
		boolean hundredAffix = badge == Badges.Badge.HUNDRED_AFFIX;
		boolean canToggle = hundredAffix && unlocked && Badges.isUnlocked(badge);
		if (hundredAffix && !canToggle) {
			unlockLabel += "\n" + Messages.get(Badges.class, "hundred_effect_locked");
		}
		RenderedTextBlock unlockText = null;
		if (unlockLabel != null) {
			unlockText = PixelScene.renderTextBlock( unlockLabel, 6 );
			unlockText.maxWidth(MAX_WIDTH - MARGIN * 2);
			unlockText.align(RenderedTextBlock.CENTER_ALIGN);
			unlockText.hardlight( unlocked ? 0xFF8800 : 0x888888 );
			add(unlockText);
		}
		
		float w = Math.max( icon.width(), Math.max(title.width(), info.width()) );
		if (runText != null) w = Math.max( w, runText.width() );
		if (unlockText != null) w = Math.max( w, unlockText.width() );
		w = hundredAffix ? MAX_WIDTH : w + MARGIN * 2;
		
		icon.x = (w - icon.width()) / 2f;
		icon.y = MARGIN;
		PixelScene.align(icon);

		title.setPos((w - title.width()) / 2, icon.y + icon.height() + MARGIN);
		PixelScene.align(title);

		info.setPos((w - info.width()) / 2, title.bottom() + MARGIN);
		PixelScene.align(info);

		float bottom = info.bottom();
		if (runText != null) {
			runText.setPos((w - runText.width()) / 2, bottom + MARGIN);
			PixelScene.align(runText);
			bottom = runText.bottom();
		}
		if (unlockText != null) {
			unlockText.setPos((w - unlockText.width()) / 2, bottom + MARGIN);
			PixelScene.align(unlockText);
			bottom = unlockText.bottom();
		}
		resize( (int)w, (int)(bottom + MARGIN) );
		
		if (unlocked) BadgeBanner.highlight( icon, badge.image );

		PointerArea blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add(blocker);

		// 在整屏关闭区之后注册，锁定时也吞掉开关上的点击，避免穿透或误关详情。
		if (hundredAffix) {
			CheckBox toggle = new CheckBox(Messages.get(Badges.class, "hundred_effect")) {
				{
					hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;
					if (!canToggle) bg.brightness(0.45f);
				}

				@Override
				protected void onClick() {
					if (!canToggle || !Badges.isUnlocked(badge)) return;
					super.onClick();
					SPDSettings.hundredAffixEffect(checked());
				}
			};
			toggle.checked(canToggle && SPDSettings.hundredAffixEffect());
			toggle.setRect(MARGIN, MARGIN, (int)icon.x - 2 * MARGIN, 18);
			toggle.enable(canToggle);
			add(toggle);
		}
	}

	@Override
	public void update() {
		super.update();
		//琉光卡（我即是神 / 终焉霸神）：详情窗内持续星闪
		if (unlocked && badgeIcon != null && badgeIcon.parent != null
				&& Badges.isLustreCard( badge )
				&& Random.Float() < Game.elapsed * 1.2f) {
			BadgeBanner.highlight( badgeIcon, badge.image );
		}
	}
}
