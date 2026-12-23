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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;

public class TargetHealthIndicator extends HealthBar {
	
	public static TargetHealthIndicator instance;
	
	private Char target;
	
	public TargetHealthIndicator() {
		super();
		
		instance = this;
	}
	
	@Override
	public void update() {
		super.update();

		//宝可梦模式：野怪/宠物已有常驻血条 + 蓝条，这里再叠一条目标血条会与常驻血条错位重叠
		//（两条都是 HealthBar，宽度/起点不同 → 玩家看到的「血量/蓝量 UI 混乱」）。
		//只隐藏显示，不清 target，避免影响瞄准/自动索敌等既有逻辑。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			visible = false;
			return;
		}

		//克苏鲁使用 UI 层专属血条（CthulhuBossBar）。世界层绿色目标血条会跟着精灵移动，
		//在手机竖屏上被误认为「BOSS 血量没放进 UI」，这里直接隐藏（2026-11-22 手机版修复）。
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu){
			visible = false;
			return;
		}

		if (target != null && target.isAlive() && target.isActive()
				&& target.sprite != null && target.sprite.visible) {
			CharSprite sprite = target.sprite;
			//与 CharHealthIndicator 同口径：封顶为"正常大小（约一格）"，并改为按精灵宽度居中
			width = Math.min( sprite.width(), 16f );
			x = sprite.x + (sprite.width() - width)/2f;
			y = sprite.y - 3;
			level( target );
			visible = true;
		} else {
			visible = false;
		}
	}
	
	public void target( Char ch ) {
		if (ch != null && ch.isAlive() && ch.isActive()) {
			target = ch;
		} else {
			target = null;
		}
	}
	
	public Char target() {
		return target;
	}
}
