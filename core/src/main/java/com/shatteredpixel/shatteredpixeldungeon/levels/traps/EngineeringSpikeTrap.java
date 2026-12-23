/*
 * 虾哥地牢 —— 机关师「地刺」放置后的陷阱实体（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：
 *  - 放置 1 回合；可被火焰/爆炸摧毁；铲子可挖回；
 *  - 经过单位受 5~10 真实伤害（直接扣血，不经过护甲/DR）；
 *  - 对飞行无效。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public class EngineeringSpikeTrap extends Trap {

	{
		color = GREY;
		shape = CROSSHAIR;
		canBeHidden = false;
		playerLaid = true;
	}

	@Override
	public void activate() {
		Char ch = Actor.findChar(pos);
		if (ch == null || !ch.isAlive()) {
			return;
		}
		if (ch.flying) {
			return;
		}
		trueDamage(ch, Random.NormalIntRange(5, 10));
	}

	/** 真实伤害：直接扣血，不经过护甲/DR；死亡流程复用 Char.die。 */
	private static void trueDamage(Char ch, int dmg) {
		ch.HP -= dmg;
		if (ch.sprite != null) {
			ch.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
		}
		if (ch.HP <= 0) {
			ch.HP = 0;
			ch.die(EngineeringSpikeTrap.class);
		}
	}
}
