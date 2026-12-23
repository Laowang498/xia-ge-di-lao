/*
 * 虾哥地牢 —— 机关师材料「木材」（M5 重制 F0）
 *
 * 局内可堆叠物品：stackable = true，初始即鉴定，无买卖价值。
 * 设定上单格最多叠加 99；图标先复用木质类物品图集常量占位。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class WoodMaterial extends Item {

	{
		image = ItemSpriteSheet.WOOD_MATERIAL_ICON; // 复用家园木材图标（32→16）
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
