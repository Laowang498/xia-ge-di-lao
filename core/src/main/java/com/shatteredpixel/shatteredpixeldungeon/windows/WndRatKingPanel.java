/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋·鼠符咒：鼠王随从的行为面板（长按鼠王弹出）。
 *   - 跟随：清除驻守点，立即跟随玩家；
 *   - 驻守标记点：进入选格模式，指定驻守点；
 *   - 拾取物品开关（默认开）：自动拾取自身格的物品交给玩家；
 *   - 召唤援军开关（默认开）：战斗时召唤老鼠守卫（持有召唤物戒指每 3 次出腐臭老鼠）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatKingAlly;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class WndRatKingPanel extends WndOptions {

	private final RatKingAlly king;

	public WndRatKingPanel( RatKingAlly king ) {
		super( "鼠王",
				"鼠符咒复活的随从（受召唤物增幅影响，始终驱散 2 格黑雾）\n"
						+ "血量：" + king.HP + "/" + king.HT + "\n\n"
						+ "当前设置：\n"
						+ "· 拾取物品：" + (king.pickupOn ? "开" : "关") + "\n"
						+ "· 召唤援军：" + (king.summonOn ? "开" : "关"),
				"跟随",
				"驻守标记点",
				king.pickupOn ? "拾取物品：开（点击关闭）" : "拾取物品：关（点击开启）",
				king.summonOn ? "召唤援军：开（点击关闭）" : "召唤援军：关（点击开启）" );
		this.king = king;
	}

	@Override
	protected void onSelect( int index ) {
		if (king == null || !king.isAlive()) return;

		switch (index) {
			case 0:
				//跟随：清除驻守点，立即跟玩家
				king.followHero();
				GLog.i( "鼠王：跟随你。" );
				break;

			case 1:
				//驻守标记点：进入选格模式，点地图一格指定驻守点
				GameScene.selectCell( new CellSelector.Listener() {
					@Override
					public void onSelect( Integer cell ) {
						if (cell == null || king == null || !king.isAlive()) return;
						if (cell < 0 || cell >= Dungeon.level.length()
								|| !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
								|| Dungeon.level.avoid[cell]) {
							GLog.w( "鼠王：无法驻守在那一格。" );
							return;
						}
						king.defendPos( cell );
						GLog.i( "鼠王：驻守在标记点。" );
					}

					@Override
					public String prompt() {
						return "选择一个格子作为鼠王的驻守点";
					}
				} );
				break;

			case 2:
				//拾取物品开关
				king.pickupOn = !king.pickupOn;
				GLog.i( "鼠王：自动拾取物品已" + (king.pickupOn ? "开启" : "关闭") + "。" );
				break;

			case 3:
				//召唤援军开关
				king.summonOn = !king.summonOn;
				GLog.i( "鼠王：召唤援军已" + (king.summonOn ? "开启" : "关闭") + "。" );
				break;
		}
	}
}
