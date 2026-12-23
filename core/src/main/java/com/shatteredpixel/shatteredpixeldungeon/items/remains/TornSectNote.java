/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 残破的宗门笔记（狂热信徒遗骸掉落物）：
 * 使用后挂 TomeNoteBuff 标记，下一次阅读的卷轴效果将重复一次
 * （延迟1回合由 SectNoteReplay 重放；不可重复升级/鉴定/驱邪卷轴，标记保留）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TomeNoteBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;

public class TornSectNote extends RemainsItem {

	{
		image = ItemSpriteSheet.SECT_NOTE;
	}

	@Override
	protected void doEffect(Hero hero) {
		Buff.affect( hero, TomeNoteBuff.class );
		Sample.INSTANCE.play( Assets.Sounds.READ );
		//提示：下次读卷轴会重复一次
		String msg = Messages.get( TornSectNote.class, "ready" );
		if (!msg.isEmpty()) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i( msg );
		}
	}

}