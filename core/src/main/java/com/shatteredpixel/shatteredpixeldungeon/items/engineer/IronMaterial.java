/*
 * 虾哥地牢 —— 机关师材料「铁」（M5 重制 F0）
 *
 * 局内可堆叠物品：stackable = true，初始即鉴定，无买卖价值。
 * 设定上单格最多叠加 99；图标先复用金属类物品图集常量占位。
 *
 * 2026-11-27：新增「升级机甲」动作——机甲驾驶员点了「构造物解析/机甲增幅」天赋后，
 * 满足数量（+1/+2/+3 → 10/8/6 个铁锭）时背包/快捷栏显示升级按钮，点击给机甲升级
 *（+10 最大生命 / +2 最大攻击力，至多 5 级，见 MechaTransform）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class IronMaterial extends Item {

	public static final String AC_UPGRADE_MECHA = "UPGRADE_MECHA";

	{
		image = ItemSpriteSheet.IRON_MATERIAL_ICON; // 复用 Minecraft 铁锭图标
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

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//机甲增幅：材料足够且机甲未满级时显示「升级机甲」动作（用户口径：不加升级窗口）
		if (hero != null && MechaTransform.canUpgradeMecha(hero)
				&& quantity() >= MechaTransform.mechaUpgradeIronCost(hero)){
			actions.add(AC_UPGRADE_MECHA);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_UPGRADE_MECHA.equals(action)){
			return "升级机甲";
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (AC_UPGRADE_MECHA.equals(action)){
			int cost = MechaTransform.mechaUpgradeIronCost(hero);
			if (cost <= 0 || !MechaTransform.canUpgradeMecha(hero)){
				GLog.w("当前无法升级机甲");
				return;
			}
			if (quantity() < cost){
				GLog.w("铁锭不足（需要 " + cost + " 个）");
				return;
			}
			//扣除铁锭（堆叠物品：先减数量再决定是否 detach）
			quantity(quantity() - cost);
			if (quantity() <= 0){
				detach(hero.belongings.backpack);
			}
			MechaTransform.doUpgradeMecha(hero);
		}
	}
}
