/*
 * 虾哥地牢 —— 机关师「木捕兽夹」放置后的陷阱实体（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：
 *  - 放置 1 回合；可被火焰/爆炸摧毁（走 Level.set 换地形时自动移除）；任意铲子可挖回；
 *  - 踩中受到所放近战武器伤害，并施加流血 4 回合、残废 4 回合；
 *  - 对飞行/机器类无效。
 *
 * 玩家放置的陷阱：playerLaid = true，便于其他系统区分；武器伤害随陷阱入档。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.watabou.utils.Bundle;

public class EngineeringSnareTrap extends Trap {

	/** 放置时记录的近战武器伤害；<=0 表示未记录，触发时按 5 点兜底。 */
	public int weaponDamage = 0;

	{
		color = GREY;
		shape = STARS;
		canBeHidden = false;
		playerLaid = true;
	}

	@Override
	public void activate() {
		Char ch = Actor.findChar(pos);
		if (ch == null || !ch.isAlive()) {
			return;
		}
		//对飞行/机器类无效
		if (ch.flying || ch.properties().contains(Char.Property.INORGANIC)) {
			return;
		}
		int dmg = weaponDamage > 0 ? weaponDamage : 5;
		ch.damage(dmg, this);
		if (ch.isAlive()) {
			//流血按强度 4 施加（DOT 循环约 4 回合），残废固定 4 回合
			Buff.affect(ch, Bleeding.class).set(4f);
			Buff.prolong(ch, Cripple.class, 4f);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("eng_snare_dmg", weaponDamage);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		weaponDamage = bundle.getInt("eng_snare_dmg");
	}
}
