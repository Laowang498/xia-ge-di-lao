/*
 * 家园卷轴：与原版卷轴替换关系标记。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;

public interface HomeScrollVariant {

	/** 对应原版卷轴类（如图书馆配置格绑定）。 */
	Class<? extends Scroll> baseClass();

	/** 配置面板/图鉴图标索引。 */
	int configIcon();
}
