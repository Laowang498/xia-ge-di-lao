/*
 * 虾哥地牢 · 机关师：常驻「建造」按钮。
 *
 * 挂载于 HeroClass.initEngineer，提供 ActionIndicator 主动按钮：
 *   点击 → 打开选塔面板 → 选塔 → 选格建造。
 * M5：仅建筑师（非机甲驾驶员）可用；材料由背包木材/石材与全局炼金能量提供，
 *     不再有零件击杀/楼层奖励。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTowerSelect;
import com.watabou.noosa.Visual;

public class EngineerBuildBuff extends Buff implements ActionIndicator.Action {

	{
		revivePersists = true;
	}

	@Override
	public boolean act(){
		if (!(target instanceof Hero) || !EngineerBuild.canUseBuild( (Hero)target )){
			ActionIndicator.clearAction( this );
			detach();
			return true;
		}
		ActionIndicator.setAction( this );
		spend( TICK );
		return true;
	}

	@Override
	public void detach(){
		ActionIndicator.clearAction( this );
		super.detach();
	}

	@Override
	public void doAction(){
		if (!(target instanceof Hero)){
			return;
		}
		Hero hero = (Hero) target;
		if (hero.heroClass != HeroClass.ENGINEER || !EngineerBuild.canUseBuild( hero )){
			return;
		}
		GameScene.show( new WndTowerSelect( hero ) );
	}

	// ==================== ActionIndicator.Action ====================

	@Override
	public String actionName(){
		return "建造";
	}

	@Override
	public int actionIcon(){
		//TODO(M8)：正式建造图标审核通过后替换占位图标
		return HeroIcon.WEAPON_SWAP;
	}

	@Override
	public int indicatorColor(){
		return 0xCCAA33;
	}

	@Override
	public Visual secondaryVisual(){
		return null;
	}
}
