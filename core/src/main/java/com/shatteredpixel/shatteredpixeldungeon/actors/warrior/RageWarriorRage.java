/*
 * 虾哥地牢 · 狂暴战士·主动技「狂暴」。
 *
 * 常驻挂载于狂暴战士（见 Talent.initSubclassTalents），提供可点击的主动技按钮：
 *   点击 → 进入"狂暴"（= 狂暴药剂效果，12 回合），随后进入 60 回合冷却。
 * 冷却期间按钮灰显并显示剩余回合数；"狂暴"状态是天赋「忍痛+1」延迟伤害的判定载体。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.warrior;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Visual;
import com.watabou.utils.Bundle;

public class RageWarriorRage extends Buff implements ActionIndicator.Action {

	/** "狂暴"持续回合数。 */
	private static final int DURATION = 12;
	/** 主动技冷却回合数。 */
	private static final int COOLDOWN = 60;

	/** 剩余冷却回合（0 = 可用）。 */
	public int cooldown = 0;

	{
		revivePersists = true;
	}

	private static final String COOLDOWN_KEY = "cooldown";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( COOLDOWN_KEY, cooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		cooldown = bundle.getInt( COOLDOWN_KEY );
	}

	@Override
	public boolean act(){
		if (!(target instanceof Hero) || ((Hero) target).subClass != HeroSubClass.RAGE_WARRIOR){
			ActionIndicator.clearAction( this );
			detach();
			return true;
		}
		Hero hero = (Hero) target;

		if (cooldown > 0) cooldown--;

		boolean raging = RageWarriorFuncs.isRaging( hero );
		if (cooldown <= 0 && !raging){
			ActionIndicator.setAction( this );
		} else {
			ActionIndicator.clearAction( this );
			ActionIndicator.refresh();
		}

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
		Hero hero = (Hero) target;
		if (cooldown > 0){
			GLog.w( "狂暴尚在冷却（剩余 " + cooldown + " 回合）" );
			return;
		}
		if (RageWarriorFuncs.isRaging( hero )){
			GLog.w( "你已处于狂暴状态" );
			return;
		}

		//进入"狂暴"＝狂暴药剂效果（期间无法主动操控、自动攻击最近可达敌人）
		ZealotTalentFuncs.PotionBerserk pb = Buff.affect( hero, ZealotTalentFuncs.PotionBerserk.class );
		pb.left = DURATION;
		cooldown = COOLDOWN;

		ActionIndicator.clearAction( this );
		GLog.p( "狂暴战士进入狂暴！" );
	}

	// ==================== ActionIndicator.Action ====================

	@Override
	public String actionName(){
		return "狂暴";
	}

	@Override
	public int actionIcon(){
		return HeroIcon.BERSERK;
	}

	@Override
	public int indicatorColor(){
		return 0xCC2222;
	}

	@Override
	public Visual secondaryVisual(){
		if (cooldown > 0){
			BitmapText txt = new BitmapText( PixelScene.pixelFont );
			txt.text( Integer.toString( cooldown ) );
			txt.hardlight( 0xFFFFFF );
			txt.measure();
			return txt;
		}
		return null;
	}
}
