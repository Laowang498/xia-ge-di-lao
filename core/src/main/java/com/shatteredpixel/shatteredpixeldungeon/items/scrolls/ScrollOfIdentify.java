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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Identification;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class ScrollOfIdentify extends InventoryScroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_IDENTIFY;

		bones = true;
	}

	@Override
	protected boolean usableOnItem(Item item) {
		return !item.isIdentified();
	}

	@Override
	protected void onItemSelected( Item item ) {
		
		curUser.sprite.parent.add( new Identification( curUser.sprite.center().offset( 0, -16 ) ) );

		IDItem(item);

		//传奇天赋：全能卷轴——使用鉴定卷轴鉴定物品时，附带祛邪效果。
		//（只走本条"使用卷轴"路径，不动 static IDItem；身为物品目标的祛邪对任何物品都安全）
		if (item != null && curUser != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ALL_PURPOSE_SCROLL)){
			if (ScrollOfRemoveCurse.uncurse( curUser, item )){
				GLog.p( Messages.get( ScrollOfRemoveCurse.class, "cleansed" ) );
			}
		}
	}

	/**
	 * 观察者模式：AI 用鉴定卷轴的入口。
	 *
	 * 不能走 doRead()：InventoryScroll 收尾会调 GameScene.selectItem() 弹窗选目标，AI 会卡在窗上。
	 * 这里照抄「消耗卷轴 + 花一回合 + 特效」，目标由 AI 自己挑好直接传进来。
	 * TIME_TO_READ 是 Scroll 的 protected static，本类继承链能直接读到。
	 */
	public void aiIdentify( Hero hero, Item target ) {
		detach( hero.belongings.backpack );
		hero.sprite.parent.add( new Identification( hero.sprite.center().offset( 0, -16 ) ) );
		IDItem( target );
		hero.spendAndNext( TIME_TO_READ );
	}

	public static void IDItem( Item item ){
		if (ShardOfOblivion.passiveIDDisabled()) {
			if (item instanceof Weapon){
				((Weapon) item).setIDReady();
				GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
				return;
			} else if (item instanceof Armor){
				((Armor) item).setIDReady();
				GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
				return;
			} else if (item instanceof Ring){
				((Ring) item).setIDReady();
				GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
				return;
			} else if (item instanceof Wand){
				((Wand) item).setIDReady();
				GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
				return;
			} else if (item instanceof Gem){
				((Gem) item).setIDReady();
				GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
				return;
			}
		}

		item.identify();
		GLog.i(Messages.get(ScrollOfIdentify.class, "it_is", item.title()));
		Badges.validateItemLevelAquired( item );
	}
	
	@Override
	protected boolean canCleanseRecyclingStation() {
		return com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ALL_PURPOSE_SCROLL);
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}
}
