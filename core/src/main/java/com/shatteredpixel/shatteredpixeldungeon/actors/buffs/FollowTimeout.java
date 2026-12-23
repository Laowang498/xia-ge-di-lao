/*
 * 事件跟随单位限时：500 回合后离场（移除自身并终结目标单位）。
 * 用于成就「精灵救世主」奖励下的每层跟随单位；换层时该层单位不保留（自然随层离场）。
 * 沿用 SummonTimeout 范式：FlavourBuff 只按时长单次调度，act() 到期即触发一次。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class FollowTimeout extends FlavourBuff {

	/** 跟随单位存活回合数（用户设定：500 回合） */
	public static final float DURATION = 500f;

	@Override
	public boolean act() {
		if (target != null && target.isAlive()) {
			target.die( null );
		}
		detach();
		return true;
	}
}