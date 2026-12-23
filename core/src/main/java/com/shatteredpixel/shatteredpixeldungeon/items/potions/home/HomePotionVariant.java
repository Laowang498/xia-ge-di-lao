/*
 * 家园药水配置：新药水与原版药水的兼容标记。
 * 新药水独立成类，但炼金台/快捷配方需要把它当作对应原版药水计数。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;

public interface HomePotionVariant {

	/** 对应原版药水类（如腐蚀药水 -> PotionOfToxicGas） */
	Class<? extends Potion> baseClass();

	/** 配置面板/图鉴使用的图标索引（items.png 主图集） */
	int configIcon();

}
