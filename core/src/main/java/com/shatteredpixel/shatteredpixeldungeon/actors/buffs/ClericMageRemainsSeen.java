/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 牧师×法师英雄残骸特殊剧情“本局已触发”标记：
 * 静默 BUFF（无图标、无回合行为），随英雄存档持久化，进宝库/安卡复活时保留。
 * 仅用于保证同一局游戏内特殊剧情只播放一次。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class ClericMageRemainsSeen extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public String heroMessage() {
		return null;
	}
}
