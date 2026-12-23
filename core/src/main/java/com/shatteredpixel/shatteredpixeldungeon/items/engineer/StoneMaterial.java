/*
 * 虾哥地牢 —— 机关师材料「石头」（M5 重制 F0）
 *
 * 局内可堆叠物品：stackable = true，初始即鉴定，无买卖价值。
 * 设定上单格最多叠加 99；图标先复用矿石类物品图集常量占位。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class StoneMaterial extends Item {

	{
		image = ItemSpriteSheet.STONE_MATERIAL_ICON; // 复用家园石头图标（32→16）
		stackable = true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
