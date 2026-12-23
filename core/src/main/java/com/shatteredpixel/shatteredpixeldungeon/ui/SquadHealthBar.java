/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeSquadMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;

/**
 * 天狗剧情：正义小队合计血条（参照BossHealthBar渲染）。
 * 显示场上全部存活 JusticeSquadMob 的 HP总和/HT总和；
 * 天狗与骷髅不计入。
 * 显示由"场上存在小队单位"驱动：建场（开战）显示、全灭（胜利）隐藏、演出期间（未建场）隐藏。
 */
public class SquadHealthBar extends Component {

	private Image bar;
	private Image hp;
	private BitmapText hpText;

	private static String asset = Assets.Interfaces.BOSSHP;

	public SquadHealthBar() {
		super();
		//注意：active 必须保持默认 true —— Group.update() 只更新 active 成员，
		//若构造置 false 则 update() 永不被调用、visible 永为 false（血条永不出现）
	}

	@Override
	protected void createChildren() {
		bar = new Image( asset, 0, 0, 64, 16 );
		add( bar );

		width = bar.width;
		height = bar.height;

		hp = new Image( asset, 71, 0, 47, 4 );
		add( hp );

		hpText = new BitmapText( PixelScene.pixelFont );
		hpText.alpha( 0.6f );
		add( hpText );
	}

	@Override
	protected void layout() {
		bar.x = x;
		bar.y = y;

		hp.x = bar.x + 15;
		hp.y = bar.y + 3;

		hpText.scale.set( PixelScene.align( 0.5f ) );
		hpText.x = hp.x + 1;
		hpText.y = hp.y + (hp.height - (hpText.baseLine() + hpText.scale.y)) / 2f;
		hpText.y -= 0.001f;
		PixelScene.align( hpText );
	}

	@Override
	public void update() {
		super.update();

		//统计场上存活小队成员的HP/HT总和（骷髅/天狗不计入）
		int sumHP = 0;
		int sumHT = 0;
		//【并发崩溃修复 v2】本 HUD 在渲染线程每帧 update，而 actor 线程会同时增删 Dungeon.level.mobs
		//（护送追击波生成、怪物死亡、村民离场等）。v1 用 toArray 快照 + 捕获 CME，但**安卓上无效**：
		//Android 的 HashSet.toArray 内部走 HashMap.keysToArray，它不做 modCount 校验——并发"增长"时
		//不抛 CME，而是在写入越界时抛 ArrayIndexOutOfBoundsException（实机 FATAL: SHPD Render Thread /
		//SquadHealthBar.update，length=8; index=8），CME 捕获抓不到。
		//v2：改为直接迭代（迭代器带 modCount 校验，并发修改必抛 CME），并统一兜 RuntimeException
		//（CME 与 AIOOBE 均覆盖）。纯表现层，命中则本帧直接返回、保留上一帧显示，下一帧重算，绝不崩溃。
		if (Dungeon.level != null && Dungeon.level.mobs != null) {
			try {
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof JusticeSquadMob && m.isAlive()) {
						sumHP += m.HP;
						sumHT += m.HT;
					}
				}
			} catch (RuntimeException race) {
				return;
			}
		}

		if (sumHT <= 0) {
			visible = false;
			return;
		}

		visible = true;

		float healthPercent = sumHP / (float) sumHT;
		hp.scale.x = Math.max( 0, Math.min( 1, healthPercent ) );

		hpText.text( sumHP + "/" + sumHT );
		hpText.measure();
		hpText.x = hp.x + (hp.width() - hpText.width()) / 2f;
	}
}
