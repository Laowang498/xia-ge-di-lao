/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「新华字典」（词条模式专属）的一次性加成标记。
 * 存在时：击杀终结机器人（RZBBoss）额外获得 1 本新华字典；触发后 detach（加成消失，每局仅一次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;

/** 新华字典：等待击杀终结机器人额外获得 1 本；触发后消失。无状态栏图标。 */
public class XinhuaDictBossBonus extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public String toString() {
		return "新华字典";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "击杀终结机器人时额外获得 1 本新华字典，随后该加成失效。";
	}
}
