/*
 * Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 残破的宗门笔记 的状态标记：
 * 使用笔记后挂此Buff，标记"下一次阅读的卷轴效果将重复一次"。
 * 仅在 Scroll.readAnimation 内通过 TomeNoteBuff.onScrollRead 消费（法术/咒书投射不计入）。
 * 复活持久（笔记的叠加福利不应因往返楼层/复活丢失）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class TomeNoteBuff extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public boolean act() {
		spend( Float.MAX_VALUE );
		return true;
	}

	@Override
	public String toString() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	//阅读真实卷轴后调用：若标记存在且该卷轴可重复，则当回合已正常释放1次，
	//记录待重放卷轴类由 SectNoteReplay 下一回合重放，随后移除标记（一次性）。
	//不可重复的卷轴（升级/鉴定/驱邪等需选物品的卷轴，以及预知/注魔/变化/神秘等需弹窗的卷轴）
	//保留标记至下一次——它们无法在 actor 线程安全重放。
	public static void onScrollRead( Char user, Class<? extends Item> cls ){
		if (!(user instanceof Hero)) return;
		Hero hero = (Hero) user;

		TomeNoteBuff note = hero.buff( TomeNoteBuff.class );
		if (note == null) return;
		if (!SectNoteReplay.replayable( cls )) return;

		note.detach();
		SectNoteReplay.schedule( hero, cls );
		GLog.i( Messages.get(TomeNoteBuff.class, "duplicate") );
	}
}