/*
 * 虾哥地牢：斧类投掷物注册表。
 *
 * 德莱文附魔（限斧类投掷物）等斧类判定统一走这里：
 * 新增斧类投掷物时，在下方静态注册表中追加一行（或调用 register()），无需改动附魔逻辑。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;

import java.util.ArrayList;

public class ThrownAxeFuncs {

	//斧类投掷物注册表（并行开发线新增斧类投掷物时在此追加）
	private static final ArrayList<Class<? extends MissileWeapon>> AXE_CLASSES = new ArrayList<>();

	static {
		//4阶飞斧（战斧投掷物）
		AXE_CLASSES.add(Tomahawk.class);
		//后续斧类投掷物示例：AXE_CLASSES.add(XxxAxe.class);
	}

	public static void register( Class<? extends MissileWeapon> axeClass ){
		if (axeClass != null && !AXE_CLASSES.contains(axeClass)){
			AXE_CLASSES.add(axeClass);
		}
	}

	/** 该物品是否为斧类投掷物（德莱文附魔等限斧类效果共用）。 */
	public static boolean isAxeThrown( Item item ){
		if (item == null){
			return false;
		}
		for (Class<? extends MissileWeapon> c : AXE_CLASSES){
			if (c.isInstance(item)){
				return true;
			}
		}
		return false;
	}
}
