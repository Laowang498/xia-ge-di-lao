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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.QuestBow;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfArcherSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

/**
 * 「取回弓」任务的交付 NPC：第 17 层入口出现的精灵弓箭手。
 * <p>
 * 玩家携带任务弓与其交互即完成交付（推进任务进度），随后 NPC 消失；
 * 未携带任务弓时点击与其换位（NPC 可能刷在楼梯等要道格，换位放行，用户设定 2026-10-13）。
 */
public class BowDeliveryArcher extends NPC {

	{
		spriteClass = ElfArcherSprite.class;

		HP = HT = 1;
		EXP = 0;

		state = PASSIVE;
		properties.add( Property.IMMOVABLE );
	}

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) {
			return true;
		}
		//娱乐挑战：精灵任务失效，禁止交付
		if (Dungeon.funMode){
			GLog.w( Messages.get( BowDeliveryArcher.class, "quest_disabled" ) );
			return true;
		}
		//携带任务弓：交付（点击即完成任务）
		if (Dungeon.hero.belongings.getItem( QuestBow.class ) != null) {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					QuestBow bow = Dungeon.hero.belongings.getItem( QuestBow.class );
					if (bow == null) {
						//防御：回调执行时任务弓可能已不在包内（异常情况不扣任何东西）
						return;
					}
					bow.detach( Dungeon.hero.belongings.backpack );
					QuestManager.onBowDelivered();
					GLog.i( Messages.get( BowDeliveryArcher.class, "delivered" ) );

					if (sprite != null) {
						sprite.killAndErase();
					}
					destroy();
				}
			});
			return true;
		}
		//未携带任务弓：点击换位
		return swapWithHero();
	}

	/**
	 * 点击换位：镜像 {@link Char#interact(Char)} 的换位流程，但本 NPC 为 IMMOVABLE，
	 * 默认交换会被拒，故显式实现；保留禁足/眩晕安全校验，与盟友换位同口径抑制大地苏醒位移标记。
	 */
	private boolean swapWithHero() {
		Hero hero = Dungeon.hero;
		if (paralysed > 0 || hero.paralysed > 0 || rooted || hero.rooted
				|| buff( Vertigo.class ) != null || hero.buff( Vertigo.class ) != null) {
			return true;
		}
		int oldPos = pos;
		int newPos = hero.pos;
		if (oldPos == newPos) {
			return true;
		}
		//先换逻辑坐标再统一表现，保证两单位从不同格出发（occupyCell 不会同格触发）
		pos = newPos;
		hero.pos = oldPos;
		EarthWakeTracker.suppressBegin();
		try {
			ScrollOfTeleportation.appear( this, newPos );
			ScrollOfTeleportation.appear( hero, oldPos );
		} finally {
			EarthWakeTracker.suppressEnd();
		}
		Dungeon.observe();
		GameScene.updateFog();
		return true;
	}
}
