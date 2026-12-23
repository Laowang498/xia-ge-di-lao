/*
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

/**
 * 变怪物挑战·怪物天赋说明窗（口径对齐原版 WndInfoTalent）：
 * 图标 + 名称 + 两档效果全文（规则13：+1/+2 常显）+ 升级按钮（满档/点数不足时只读提示）。
 */
public class WndMobTalentInfo extends Window {

	private static final int WIDTH		= 120;
	private static final int BTN_HEIGHT	= 16;
	private static final float GAP		= 2;

	public WndMobTalentInfo( MobTalent talent, Runnable onChanged ){
		super();

		//德莱文：骷髅被动（背包≥3把飞斧）自动获得——单档说明，无升级按钮
		if (talent == MobTalent.DRAVEN){
			TalentIcon dIcon = new TalentIcon( talent.icon() );
			dIcon.x = 0;
			dIcon.y = 0;
			add( dIcon );

			RenderedTextBlock dTitle = PixelScene.renderTextBlock( talent.cnName, 9 );
			dTitle.hardlight( TITLE_COLOR );
			dTitle.maxWidth( WIDTH - 20 );
			dTitle.setPos( dIcon.width() + GAP, (dIcon.height() - dTitle.height()) / 2f );
			PixelScene.align( dTitle );
			add( dTitle );

			RenderedTextBlock dDesc = PixelScene.renderTextBlock( 7 );
			dDesc.text( talent.desc1, WIDTH );
			dDesc.setPos( 0, Math.max( dIcon.height(), dTitle.bottom() ) + GAP + 1 );
			add( dDesc );

			RenderedTextBlock dNote = PixelScene.renderTextBlock( 6 );
			dNote.text( "骷髅被动：背包里拥有 3 把飞斧后，「格挡」永久变为本天赋（自动获得，无需点数）", WIDTH );
			dNote.hardlight( 0x888888 );
			dNote.setPos( 0, dDesc.bottom() + GAP );
			add( dNote );

			resize( WIDTH, (int)(dNote.bottom() + 2) );
			return;
		}

		//图标（与原版说明窗一致的左上角图标）
		TalentIcon icon = new TalentIcon( talent.icon() );
		icon.x = 0;
		icon.y = 0;
		add( icon );

		RenderedTextBlock title = PixelScene.renderTextBlock( talent.cnName, 9 );
		title.hardlight( TITLE_COLOR );
		title.maxWidth( WIDTH - 20 );
		title.setPos( icon.width() + GAP, (icon.height() - title.height()) / 2f );
		PixelScene.align( title );
		add( title );

		//两档效果全文（+1/+2 常显）
		RenderedTextBlock desc = PixelScene.renderTextBlock( 7 );
		desc.text( "+1档：" + talent.desc1 + "\n\n+2档：" + talent.desc2, WIDTH );
		desc.setPos( 0, Math.max( icon.height(), title.bottom() ) + GAP + 1 );
		add( desc );

		int level = MobTalentFuncs.levelOf( Dungeon.hero, talent );
		int available = Math.max( 0, MobForm.unspentPoints( Dungeon.hero ) );

		float y = desc.bottom() + GAP;

		if (level >= 2){
			RenderedTextBlock done = PixelScene.renderTextBlock( "已满级（" + talent.cnName + " +2）", 7 );
			done.hardlight( 0x888888 );
			done.maxWidth( WIDTH );
			done.setPos( 0, y );
			add( done );
			y = done.bottom() + GAP;
		} else if (available > 0){
			RedButton upgrade = new RedButton( "升级（消耗 1 点）" ){
				@Override
				protected void onClick(){
					if (MobTalentFuncs.tryUpgrade( Dungeon.hero, talent )){
						if (onChanged != null){
							onChanged.run();
						}
					}
					hide();
				}
			};
			upgrade.setRect( 0, y, WIDTH, BTN_HEIGHT );
			add( upgrade );
			y = upgrade.bottom() + GAP;
		} else {
			RenderedTextBlock no = PixelScene.renderTextBlock( "点数不足，无法升级", 7 );
			no.hardlight( 0x888888 );
			no.maxWidth( WIDTH );
			no.setPos( 0, y );
			add( no );
			y = no.bottom() + GAP;
		}

		resize( WIDTH, (int)(y + 1) );
	}
}