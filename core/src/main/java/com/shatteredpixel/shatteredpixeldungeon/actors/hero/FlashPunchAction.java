/*
 * 虾哥地牢 · 闪身拳反击动作（2026-11-20）
 * 纯闪避后延迟极短时间执行一次 30% 伤害的反击，不额外消耗英雄回合。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FlashPunchFx;

public class FlashPunchAction extends Actor {

	private final Hero hero;
	private final Char attacker;

	public FlashPunchAction( Hero hero, Char attacker ){
		this.hero = hero;
		this.attacker = attacker;
		actPriority = HERO_PRIO + 1;
	}

	@Override
	protected boolean act(){
		if (hero != null && attacker != null && hero.isAlive() && attacker.isAlive()
				&& Dungeon.level != null
				&& Dungeon.level.distance(hero.pos, attacker.pos) <= 1){
			if (hero.sprite != null) hero.sprite.attack(attacker.pos);
			FlashPunchFx.play(hero, attacker);
			//30% 伤害，走完整攻击链路（附魔/词条/攻击特效正常触发）
			hero.attack(attacker, 0.30f, 0f, 1f);
		}
		Actor.remove(this);
		return true;
	}
}
