/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗压迫：进入至暗领域后获得。领域内超过 50 回合后，每回合扣除 4 点生命，
 * 且领域内不会自然恢复生命。离开领域后 buff 消失、计时清零，付费门复位。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DarkOppression extends Buff {

	/** 基础安全回合：进入领域后的前 50 回合不扣血；暗之领域+2（NC_VEIL_DARKNESS≥2）延长 30 回合（新增设定 2026-10-11）。 */
	public static final int REST_TURNS = 50;

	public static int restTurns(){
		Hero hero = Dungeon.hero;
		if (hero != null && hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NC_VEIL_DARKNESS) >= 2){
			return REST_TURNS + 30;
		}
		return REST_TURNS;
	}

	/** 超过安全回合后，每回合扣除的生命值。 */
	public static final int DAMAGE_PER_TURN = 4;

	private int turns = 0;

	private static final String TURNS = "turns";

	@Override
	public boolean act() {
		//英雄离开领域：计时清零、复位付费门
		if (target == null || target.pos < 0 || !DarkShopkeeper.heroInDomain()){
			DarkShopkeeper.rearmGate();
			detach();
			return true;
		}

		turns++;
		//超过安全回合后每回合扣 4 血
		if (turns > restTurns() && target.isAlive()){
			target.damage(DAMAGE_PER_TURN, this);
		}

		spend(TICK);
		return true;
	}

	/** 是否身处至暗领域（用于拦截自然恢复）。 */
	public static boolean inRealm(){
		return Dungeon.hero != null && Dungeon.hero.buff(DarkOppression.class) != null;
	}

	/** 剩余安全回合数（用于角标倒计时）。 */
	public int turnsLeft(){
		return Math.max(0, restTurns() - turns);
	}

	@Override
	public int icon() {
		return BuffIndicator.DARK_OPPRESSION;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.42f, 0.28f, 0.62f);
	}

	//图标右上角显示剩余安全回合（实时倒计时）
	@Override
	public String iconTextDisplay() {
		return Integer.toString(turnsLeft());
	}

	@Override
	public String toString() {
		return "黑暗压迫";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", DAMAGE_PER_TURN, turnsLeft());
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turns = bundle.getInt(TURNS);
	}
}