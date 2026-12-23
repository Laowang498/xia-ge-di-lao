/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 成就「百战屠神」（Badges.Badge.BOSS_HUNTER）的**未击杀 BOSS 清单**弹窗。
 * 用户口径（2026-11-04）：点击成就页里该徽章图标弹出本窗，**只列当前尚未击杀的 BOSS**，带怪物贴图。
 * 数据来源：Badges.isBossSlain（按类简名，与击杀计数 countBossSlain 同口径）；
 * 本窗只读展示，实例仅用于取贴图/名称。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SuperGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class WndLockedBosses extends Window {

	private static final int WIDTH   = 144;
	private static final float GAP    = 2;
	private static final int ROW_H    = 20;
	private static final float ICON_SCALE = 0.9f;

	/**
	 * 目标 BOSS 清单的**展示顺序**（主线 → Yog之拳 → 替代）。
	 * 与 {@code Badges.BOSS_HUNTER_TARGETS} 是同一批 10 个（只统计 BOSS 标签，
	 * 不含事件BOSS/克苏鲁/次级BOSS）；进度判定仍走
	 * {@link Badges#isBossSlain(Class)} 的"类简名"口径，本列表只负责顺序与贴图。
	 */
	private static final Class<? extends Mob>[] BOSS_ORDER = new Class[]{
			Goo.class, Tengu.class, DM300.class, DwarfKing.class, YogDzewa.class,   //主线
			YogFist.class,                                                          //Yog之拳
			SuperGiantSlime.class, SnowMountainBigfoot.class, RZBBoss.class, TimeLord.class }; //替代

	public WndLockedBosses(){
		super();

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get( this, "title",
				Badges.bossesSlainCount(), Badges.bossesTargetCount() ), 6 );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width()) / 2f, 0 );
		PixelScene.align( title );
		add( title );

		float y = title.bottom() + GAP;

		ArrayList<Class<? extends Mob>> locked = new ArrayList<>();
		for (Class<? extends Mob> cls : BOSS_ORDER){
			if (!Badges.isBossSlain( cls )) locked.add( cls );
		}

		if (locked.isEmpty()){
			//已集齐：只给一行提示（徽章已解锁、奖励已发放）
			RenderedTextBlock done = PixelScene.renderTextBlock( Messages.get( this, "empty" ), 6 );
			done.maxWidth( WIDTH - 4 );
			done.align( RenderedTextBlock.CENTER_ALIGN );
			done.hardlight( 0x88FF88 );
			done.setPos( 2, y );
			PixelScene.align( done );
			add( done );
			resize( WIDTH, (int)(done.bottom() + 4) );
		} else {
			ScrollPane pane = new ScrollPane( new Component() );
			add( pane );

			float pos = 0;
			for (Class<? extends Mob> cls : locked){
				BossRow row = new BossRow( cls );
				row.setRect( 0, pos, WIDTH, ROW_H );
				pane.content().add( row );
				pos = row.bottom();
			}
			pane.content().setSize( WIDTH, (int)pos );

			float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
					: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
			float viewH = Math.min( pos, Math.max( ROW_H * 2, minHeight - y - 8 ) );

			//先确定窗口尺寸（resize 会重定位窗口相机），再设定滚动区（同 WndLockedSwords 口径）
			resize( WIDTH, (int)(y + viewH + GAP) );
			pane.setRect( 0, y, WIDTH, viewH );
		}

		//点窗外/返回键关闭（同 WndBadge 口径）
		PointerArea blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add( blocker );
	}

	/** 单行：怪物贴图 + 中文名（只读展示，实例仅用于取贴图；个别贴图创建失败时退化为纯文字行） */
	private static class BossRow extends Component {

		private final Image icon;
		private final RenderedTextBlock name;

		BossRow( Class<? extends Mob> cls ){
			Image img = null;
			try {
				Mob mob = Reflection.newInstance( cls );
				img = mob.sprite();
				img.scale.set( ICON_SCALE );
			} catch (Exception e){
				img = null;
			}
			icon = img;
			if (icon != null){
				add( icon );
			}

			name = PixelScene.renderTextBlock( Messages.get( cls, "name" ), 6 );
			add( name );
		}

		@Override
		protected void layout(){
			super.layout();

			float textX = x + 3;
			if (icon != null){
				icon.x = x + 3;
				icon.y = y + (height - icon.height()) / 2f;
				PixelScene.align( icon );
				textX = icon.x + icon.width() + 4;
			}

			name.setPos( textX, y + (height - name.height()) / 2f );
			PixelScene.align( name );
		}
	}
}
