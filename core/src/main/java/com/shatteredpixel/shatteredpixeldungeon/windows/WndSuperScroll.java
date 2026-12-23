/*
 * 超级卷轴·卷轴选择窗（二级窗口，范式同 WndDocument 的 ScrollingListPane 列表）：
 *   - 普通卷轴 12 种（Generator.Category.SCROLL 全量）；
 *   - 异化卷轴 12 种（ExoticScroll.exoToReg 全量）；
 *   - 行内显示卷轴本名（本卷轴"看一眼就能解锁世间的所有知识"，故即使该卷轴本局尚未鉴定
 *     也直接显示真名，仅作选择参考、不改变其鉴定状态）；
 *   - 点击行 → 关闭本窗口并交由 SuperScroll.castProxy 代理释放；返回键关闭 = 不消耗。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.utils.Reflection;

public class WndSuperScroll extends Window {

	public WndSuperScroll( final SuperScroll scroll, final Hero hero ) {

		ScrollingListPane list = new ScrollingListPane();
		add( list );

		list.addTitle( Messages.titleCase( Messages.get( SuperScroll.class, "name" ) ) );

		//普通卷轴 12 种
		list.addTitle( Messages.get( WndSuperScroll.class, "regular" ) );
		@SuppressWarnings("unchecked")
		Class<? extends Scroll>[] regular =
				(Class<? extends Scroll>[]) Generator.Category.SCROLL.classes;
		for (Class<? extends Scroll> cls : regular){
			addRow( list, cls, scroll, hero );
		}

		//异化卷轴 12 种
		list.addTitle( Messages.get( WndSuperScroll.class, "exotic" ) );
		for (Class<? extends ExoticScroll> cls : ExoticScroll.exoToReg.keySet()){
			addRow( list, cls, scroll, hero );
		}

		resize( 120, (int)Math.min( 160, list.content().height() ) );
		list.setRect( 0, 0, width, height );
	}

	//注意：必须为实例方法——匿名 ListItem 内需要调用本窗口的 hide()（静态上下文无法引用）
	private void addRow( ScrollingListPane list, final Class<? extends Scroll> cls,
			final SuperScroll scroll, final Hero hero ){

		final Scroll proxy = Reflection.newInstance( cls );

		ScrollingListPane.ListItem item = new ScrollingListPane.ListItem(
				new ItemSprite( proxy ), null,
				Messages.titleCase( Messages.get( cls, "name" ) ) ){
			@Override
			public boolean onClick( float x, float y ){
				if (inside( x, y )){
					hide();
					scroll.castProxy( hero, proxy );
					return true;
				}
				return false;
			}
		};
		list.addItem( item );
	}
}