/*
 * 虾哥地牢 —— 观察者模式·超级AI·盗贼：半血隐身+镜像的冷却（150 回合）
 *
 * 纯计时器：由 SpectatorMode.onHeroDamaged 施加，冷却期内不再触发。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class SuperAIRogueStealthCd extends FlavourBuff {

	{
		type = buffType.NEUTRAL;
	}
}
