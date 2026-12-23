/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木板陷阱的「目录占位类」（玩家需求 2026-10-31）。
 *
 * 为什么要有这个空壳：观察者模式的陷阱目录（SpectatorTrapItem.trap）字段类型是
 * Class<? extends Trap>，而解锁表（SpectatorUnlock）、掉落池（SpectatorDrop）、
 * 配装/图鉴界面（SpectatorLoadoutScene / SpectatorCodexScene / SpectatorIcons）
 * 全都按 `it.trap` 这个**类**做键。木板真正的实体是 Mob（actors/mobs/WoodenPlank），
 * 但若把 trap 填成 null，上面那一串界面与解锁逻辑会全部空指针 / 永不显示。
 *
 * 所以这里给木板配一个「只会被当成键」的陷阱类：
 *   · SpectatorSpawn 一看到它，走的是放 Mob 的那条路（见 beginTrap 里的木板分支），
 *     永远不会把这个类实例化落到地上；
 *   · 万一别处（象棋）真把它当前陷阱踩中了，activate() 什么都不做。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

public class WoodenPlankTrap extends Trap {

	{
		//只在图鉴/背包里当占位图标用；实际图标由 SpectatorIcons.trapIcon 特判成木栅栏贴图
		color = WHITE;
		shape = LARGE_DOT;

		canBeHidden = false;
		canBeSearched = false;
	}

	@Override
	public void activate() {
		//观察者模式里木板是 Mob（WoodenPlank），本类永远不会落在地图上
	}

	@Override
	public String name() {
		return "木板";
	}

	@Override
	public String desc() {
		return "放下后被当成一只「怪物」：占一格、阻挡通行、有 100 点血量（放下时只有 20，3 回合内长满），"
				+ "英雄要砸开才能过去。可以放在出口上，把下楼的路堵死。";
	}
}
