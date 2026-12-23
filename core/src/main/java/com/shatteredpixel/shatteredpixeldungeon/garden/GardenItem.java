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

package com.shatteredpixel.shatteredpixeldungeon.garden;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GardenScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 花园道具（2026-10-08 新增）。
 * <p>
 * 只在花园里使用、存在花园背包 / 快捷栏里（{@link GardenData.Stack#item}），
 * 与地牢物品体系完全隔离。浇水壶 / 金浇水壶是<b>工具</b>（{@link GardenData.Tool}），
 * 不在此枚举内。
 * <p>
 * 奖励池：普通池 = 肥料 / 露珠（可多份）+ 浇水壶（工具，仅未持有时入池）；
 * 稀有池 = 虾哥自制肥料 / 升级套件 / 雷雨符咒 / 刷新卷轴 / 咖啡因（金浇水壶是升级产物、不入池）。
 */
public enum GardenItem {

	FERTILIZER      ( "fertilizer",   ItemSpriteSheet.GARDEN_FERTILIZER,       Rarity.NORMAL, true,  true  ),
	DEWDROP         ( "dewdrop",      ItemSpriteSheet.DEWDROP,                  Rarity.NORMAL, true,  false ),
	SUPER_FERTILIZER( "superfert",    ItemSpriteSheet.GARDEN_SUPER_FERTILIZER, Rarity.RARE,   false, false ),
	UPGRADE_KIT     ( "upgradekit",   ItemSpriteSheet.UPGRADE_KIT,              Rarity.RARE,   false, true  ),
	THUNDER_SCROLL  ( "thunderscroll",ItemSpriteSheet.GARDEN_THUNDER_SCROLL,    Rarity.RARE,   false, true  ),
	REFRESH_SCROLL  ( "refreshscroll",ItemSpriteSheet.GARDEN_REFRESH_SCROLL,    Rarity.RARE,   false, true  ),
	//咖啡因：对一个金矿场使用，让该矿场所有怪回满精力并持续工作 24 小时（结束后休息 12 小时）
	//图标为临时复用（琥珀药剂 POTION_AMBER），待美术审核后替换
	CAFFEINE        ( "caffeine",     ItemSpriteSheet.POTION_AMBER,             Rarity.RARE,   false, false ),
	//护符道具（2026-10-26）：控制台「护符 +1」产出，使用 = 护符货币 +1，可分享给其他玩家。
	//图标复用营地顶栏护符货币那张（AMULET），不新增美术资源；不进奖励池 / 商店。
	CHARM           ( "charm",        ItemSpriteSheet.AMULET,                   Rarity.RARE,   false, true  ),
	//皮肤宝箱（2026-11-01）：旧版随机奖池或控制台/分享产生的指定皮肤宝箱。
	//打开解锁皮肤；已解锁则转 1000 营地金币。
	//可分享（分享码 1.5 分钟有效）；图标用箱子模型，不新增美术资源；不进奖励池 / 商店。
	SKIN_CHEST      ( "skinchest",    ItemSpriteSheet.CHEST,                    Rarity.RARE,   false, true  );

	public enum Rarity { NORMAL, RARE }

	/** 持久化 id（进存档，改名会导致旧档失效） */
	public final String id;
	/** 图标：items.png 图集下标 */
	public final int sprite;
	public final Rarity rarity;
	/** 一份奖励里是否可以出现多个（只有露珠 / 肥料可以） */
	public final boolean multi;
	/** 是否可以发分享码 */
	public final boolean shareable;

	GardenItem( String id, int sprite, Rarity rarity, boolean multi, boolean shareable ){
		this.id = id;
		this.sprite = sprite;
		this.rarity = rarity;
		this.multi = multi;
		this.shareable = shareable;
	}

	/** 本地化名字（文案在 scenes_zh.properties） */
	public String displayName(){
		return Messages.get( GardenScene.class, "item_" + id );
	}

	/** 一句话效果说明（手册 / 获得提示用） */
	public String desc(){
		return Messages.get( GardenScene.class, "item_" + id + "_desc" );
	}

	/** 普通池（可多份的两种；浇水壶是工具，在界面层按「是否已持有」单独决定是否入池） */
	public static final GardenItem[] NORMAL_POOL = { FERTILIZER, DEWDROP };
	/** 稀有池 */
	public static final GardenItem[] RARE_POOL = { SUPER_FERTILIZER, UPGRADE_KIT, THUNDER_SCROLL, REFRESH_SCROLL, CAFFEINE };

	/** 按持久化 id 反查；未知 id 返回 null（旧档 / 脏数据安全） */
	public static GardenItem byId( String id ){
		if (id == null){
			return null;
		}
		for (GardenItem it : values()){
			if (it.id.equals( id )){
				return it;
			}
		}
		return null;
	}
}
