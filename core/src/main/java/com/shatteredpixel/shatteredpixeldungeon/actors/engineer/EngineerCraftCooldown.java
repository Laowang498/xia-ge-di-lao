/*
 * 虾哥地牢 —— 机关师「能工巧匠」制作冷却（M5 重制 F3a）
 *
 * 制作成功后挂 40 回合；冷却期间制作按钮不可用并显示剩余回合。
 * 取消制作界面时由 EngineerCraft.clearCooldown 清空。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class EngineerCraftCooldown extends FlavourBuff {

	//冷却总时长（用于图标渐隐）
	public float totalCooldown = EngineerCraft.COOLDOWN_TURNS;

	@Override
	public int icon(){
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.55f, 0.45f, 0.2f );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0, Math.min( 1f, visualcooldown() / Math.max( 1f, totalCooldown ) ) );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( (int)Math.ceil( visualcooldown() ) );
	}

	@Override
	public String toString(){
		return "制作冷却";
	}

	@Override
	public String name(){
		return toString();
	}

	@Override
	public String desc(){
		return "能工巧匠：制作冷却中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合。";
	}
}
