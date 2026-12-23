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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 变怪物挑战——怪物天赋页（替换 WndHero 天赋页；口径对齐原版 TalentsPane 的视觉）：
 *   顶部=可用/总点数；每阶=分阶标题 + 星行（原版星行口径：亮=可加点、灰=已投、黑=其余容量）
 *   + 一行图标按钮（原版 TalentButton 外观，等距居中）；
 *   点击按钮 → 说明窗（两档效果全文 + 升级按钮）；按钮底部进度条显示当前档位/2。
 * 总点数 = max(0, 等级-1)（2级起每级1点）；变形时已投点数全额退还（MobForm.transformTo 侧处理）。
 * 星行语义（点数池为全阶共用）：亮星=当前可用点数（不超过该阶剩余容量）；灰星=该阶已投点数；
 * 黑星=该阶剩余未投入容量（该阶天赋数 × 2 为该阶容量，与原版"未获得点数"黑星同视觉）。
 */
public class MobTalentsPane extends ScrollPane {

	private static final float GAP = 3;

	/** 按显示顺序排列的全部子块（页头/分阶区/尾注）。 */
	private final ArrayList<Component> items = new ArrayList<>();
	private final ArrayList<MobTierPane> tiers = new ArrayList<>();
	private RenderedTextBlock header;
	private RenderedTextBlock footer;

	public MobTalentsPane(){
		super( new Component() );
		build();
	}

	private void build(){
		Hero hero = Dungeon.hero;

		header = PixelScene.renderTextBlock( 7 );
		header.hardlight( Window.TITLE_COLOR );
		content().add( header );
		items.add( header );

		MobKind kind = hero == null ? null : MobForm.currentKind( hero );
		if (kind != null){
			for (int tier = 1; tier <= 2; tier++){
				//显示用天赋树：骷髅被动达成时「格挡」显示为「德莱文」
				List<MobTalent> list = MobTalent.displayTreeFor( hero, kind, tier );
				if (list.isEmpty()){
					continue;
				}
				MobTierPane pane = new MobTierPane( tier, list );
				content().add( pane );
				items.add( pane );
				tiers.add( pane );
			}
		}

		footer = PixelScene.renderTextBlock( 6 );
		footer.hardlight( 0x888888 );
		content().add( footer );
		items.add( footer );

		refresh();
	}

	/** 按当前点数刷新页头与尾注。 */
	private void refresh(){
		Hero hero = Dungeon.hero;
		MobKind kind = hero == null ? null : MobForm.currentKind( hero );
		int total = MobForm.totalPoints( hero );
		int available = Math.max( 0, MobForm.unspentPoints( hero ) );

		if (kind == null){
			header.text( "尚未变形：请先选择变形怪物" );
			footer.text( "" );
		} else {
			header.text( "「" + kind.cnName + "」怪物天赋：可用点数 " + available + " / 总点数 " + total );
			footer.text( "点击天赋查看说明并升级；每档消耗1点；变形时已投点数全额退还" );
		}
	}

	/** 加点后刷新整页（页头/星行/按钮进度/布局/滚动条）。 */
	private void refreshAll(){
		refresh();
		for (MobTierPane pane : tiers){
			pane.setupStars();
			for (MobTalentButton b : pane.buttons){
				b.refreshPoints();
			}
		}
		layout();
	}

	@Override
	protected void layout(){
		super.layout();

		float top = 2;
		int maxW = Math.max( 40, (int)width - 4 );
		for (Component c : items){
			if (c instanceof MobTierPane){
				MobTierPane pane = (MobTierPane)c;
				pane.setRect( 2, top, width - 4, 0 );	//高度由分阶区自算
				top = pane.bottom() + GAP;
			} else {
				RenderedTextBlock tb = (RenderedTextBlock)c;
				tb.maxWidth( maxW );
				tb.setPos( 2, top );
				top = tb.bottom() + GAP;
			}
		}

		content().setSize( width, Math.max( height, top + 2 ) );

		//内容总高已更新，再跑一次基础布局以修正滚动条长度
		super.layout();
	}

	/** 单阶天赋区：分阶标题 + 星行（口径同原版 TalentTierPane）+ 一行按钮（等距居中）。 */
	private class MobTierPane extends Component {

		/** 星行每行最多星数（当前各阶容量上限为8，单行放得下；超出行数时按原版口径换行）。 */
		private static final int STARS_PER_ROW = 8;

		final ArrayList<MobTalentButton> buttons = new ArrayList<>();
		private final RenderedTextBlock title;
		private final List<MobTalent> talents;
		private final ArrayList<Image> stars = new ArrayList<>();

		MobTierPane( int tier, List<MobTalent> list ){
			title = PixelScene.renderTextBlock( tier == 1 ? "一阶天赋" : "二阶天赋", 9 );
			title.hardlight( Window.TITLE_COLOR );
			add( title );

			talents = list;
			for (MobTalent t : list){
				MobTalentButton btn = new MobTalentButton( t, MobTalentsPane.this::refreshAll );
				buttons.add( btn );
				add( btn );
			}

			setupStars();
		}

		/** 按当前点数刷新星行（原版 setupStars 视觉口径）：
		 *  亮星=可用点数（不超过该阶剩余容量）；灰星=该阶已投点数；黑星=该阶剩余未投入容量。 */
		void setupStars(){
			for (Image im : stars){
				im.killAndErase();
			}
			stars.clear();

			Hero hero = Dungeon.hero;
			int spentHere = 0;
			for (MobTalent t : talents){
				spentHere += MobTalentFuncs.levelOf( hero, t );
			}
			int capacity = talents.size() * 2;
			int open = Math.min( Math.max( 0, MobForm.unspentPoints( hero ) ),
					Math.max( 0, capacity - spentHere ) );

			for (int i = 0; i < capacity; i++){
				Image im = new Speck().image( Speck.STAR );
				stars.add( im );
				add( im );
				if (i >= open && i < open + spentHere){
					im.tint( 0.75f, 0.75f, 0.75f, 0.9f );
				} else if (i >= open + spentHere){
					im.tint( 0f, 0f, 0f, 0.9f );
				}
			}
		}

		@Override
		protected void layout(){
			super.layout();

			//标题 + 星行作为整体居中（原版 TalentTierPane 同款口径）
			float titleWidth = title.width();
			titleWidth += 2 + Math.min( stars.size(), STARS_PER_ROW ) * 6;
			title.setPos( x + (width - titleWidth) / 2f, y );
			PixelScene.align( title );

			float left = title.right() + 2;
			float starTop = title.top();
			if (STARS_PER_ROW < stars.size()){
				starTop -= 2;
			}
			int inRow = STARS_PER_ROW;
			for (Image star : stars){
				star.x = left;
				star.y = starTop;
				PixelScene.align( star );
				left += 6;
				inRow--;
				if (inRow == 0){
					starTop += 6;
					left = title.right() + 2;
					inRow = STARS_PER_ROW;
				}
			}

			float gap = (width - buttons.size() * MobTalentButton.WIDTH) / (buttons.size() + 1);
			left = x + gap;
			for (MobTalentButton btn : buttons){
				btn.setPos( left, title.bottom() + 4 );
				PixelScene.align( btn );
				left += btn.width() + gap;
			}

			height = buttons.get(0).bottom() - y;
		}
	}
}