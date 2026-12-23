/*
 * 虾哥地牢 - 繁花世界精灵「希洛尔」（2026-10-25 魅力系统）
 *
 * 用户口径：
 *  - 繁花地带（16、17 层）必定出现一个；
 *  - 有魅力点数且为男角色时可长按进入对话（每局一次机会）；
 *  - 成功走与魅魔相同的黑屏/榨干流程；失败后她留下、本局不能再试；
 *  - 复用现有 ElfLeaderSprite，不新增美术资源。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfLeaderSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHiloTalk;

public class Hilo extends Mob {

	{
		spriteClass = ElfLeaderSprite.class;

		alignment = Alignment.ALLY;
		intelligentAlly = false;
		state = PASSIVE;

		HP = HT = 30;
		EXP = 0;
		maxLvl = 0;
	}

	@Override
	public String name(){
		return Messages.get( this, "name" );
	}

	@Override
	public void damage( int dmg, Object src ){
		//友好NPC：玩家无法伤害（其余来源正常结算）
		if (src == Dungeon.hero) return;
		super.damage( dmg, src );
	}

	@Override
	protected boolean act(){
		spend( TICK );
		return true;
	}

	/** 长按入口（CellSelector 调用）。 */
	public void openTalk(){
		if (!isAlive()) return;
		WndHiloTalk.show( this );
	}
}
