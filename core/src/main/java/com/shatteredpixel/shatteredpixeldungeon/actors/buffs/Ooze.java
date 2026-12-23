/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Ooze extends Buff implements Buff.DOTbuff {

	public static final float DURATION = 20f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	private float left;
	private boolean acted = false; //whether the debuff has done any damage at all yet

	//惊天大变（观察者防守）：这坨淤泥是**玩家埋的淤泥陷阱**挂上的。
	//buff 本身不记来源，而它每回合跳的伤害 src 就是这坨 Ooze 自己（act() 里 damage(n, this)），
	//所以只能在这儿留个记号，让 SpectatorMode.onHeroDamaged 认得出「这笔伤害算玩家的」。
	//ponytail: 只记「最近一次是被玩家陷阱挂的」—— 淤泥是同一个实例被复用/续期的
	//（Buff.affect 已有就返回旧的），所以粘咕续过的同一坨也算玩家的。要分得更细就得分来源计数。
	public boolean byPlayerTrap = false;
	public int chessSourceSide = -1;

	private static final String LEFT	= "left";
	private static final String ACTED   = "acted";
	private static final String PLAYER_TRAP = "byPlayerTrap";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( ACTED, acted );
		bundle.put( PLAYER_TRAP, byPlayerTrap );
		if (chessSourceSide >= 0) bundle.put("chess_source_side", chessSourceSide);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
		acted = bundle.getBoolean(ACTED);
		chessSourceSide = bundle.contains("chess_source_side") ? bundle.getInt("chess_source_side") : -1;
		if (bundle.contains(PLAYER_TRAP)){
			byPlayerTrap = bundle.getBoolean(PLAYER_TRAP);
		}
	}
	
	@Override
	public int icon() {
		return BuffIndicator.OOZE;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - left) / DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}
	
	public void chessRefresh(int duration){
        if(left<duration){ left=duration; if(target!=null) target.needsIncomingDOTUpdate=true; }
    }

    public void set(float left){
		this.left = chessDuration(target, left);
		acted = false;
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	public void extend( float duration ) {
		left += chessDuration(target, duration);
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	/**
	 * 粘咕新设定专用：立即结算指定回合数的腐蚀淤泥效果。
	 * - 伤害按本 buff 自身每回合口径累计（与 act() 完全一致：深层 1+深度/5；第5层 1；下水道层每2回合1点）；
	 * - 同时从剩余时长中扣除已结算的回合数，扣完（或目标死亡）即溶解消失；
	 * - 剩余时长不足 turns 时按剩余回合结算。
	 * @return 实际结算的回合数（0 = 未结算/目标已死亡）
	 */
	public int settleTurns( int turns ) {
		if (target == null || turns <= 0) return 0;
		if (!target.isAlive()) {
			detach();
			return 0;
		}

		int settle = Math.min( turns, (int)Math.ceil( Math.max( 0f, left ) ) );
		if (settle <= 0) {
			detach();
			return 0;
		}

		int total = 0;
		for (int i = 0; i < settle; i++) {
			if (Dungeon.scalingDepth() > 5) {
				total += 1 + Dungeon.scalingDepth() / 5;
			} else if (Dungeon.scalingDepth() == 5) {
				total += 1;
			} else if ((int)(left - i) % 2 == 0) {
				total += 1;
			}
		}

		left -= settle;

		if (total > 0) {
			target.damage( total, this );
		}

		if (!target.isAlive() && target == Dungeon.hero) {
			Dungeon.fail( this );
			GLog.n( Messages.get(this, "ondeath") );
		}

		if (!target.isAlive() || left <= 0) {
			detach();
		} else {
			target.needsIncomingDOTUpdate = true;
		}
		return settle;
	}

	@Override
	public boolean act() {
		//washing away happens before debuff effects if debuff has gotten to act
		if (acted && Dungeon.level.water[target.pos] && !target.flying){
			detach();
		} else if (target.isAlive()) {

			acted = true;
			if (Dungeon.scalingDepth() > 5) {
				target.damage(1 + Dungeon.scalingDepth() / 5, this);
			} else if (Dungeon.scalingDepth() == 5){
				target.damage(1, this); //1 dmg per turn vs Goo
			} else if ((int)left % 2 == 0) {
				target.damage(1, this); //0.5 dmg per turn in sewers
			}

			if (!target.isAlive() && target == Dungeon.hero) {
				Dungeon.fail( this );
				GLog.n( Messages.get(this, "ondeath") );
			}
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci.envTickDelay( TICK ) );
			left -= TICK;
			if (left <= 0){
				detach();
			}
		} else {
			detach();
		}
		if (Dungeon.level.water[target.pos] && !target.flying){
			detach();
		}
		target.needsIncomingDOTUpdate = true;
		return true;
	}

	@Override
	public void detach() {
		target.needsIncomingDOTUpdate = true;
		super.detach();
	}

	@Override
	public int totalIncomingDMG() {
		if (Dungeon.scalingDepth() > 5) {
			int dmg = 1 + Dungeon.scalingDepth() / 5;
			return (int)(Math.ceil(left)*dmg);
		} else if (Dungeon.scalingDepth() == 5){
			return (int)(Math.ceil(left));
		} else {
			return (int)(Math.ceil(left)/2);
		}
	}
}
