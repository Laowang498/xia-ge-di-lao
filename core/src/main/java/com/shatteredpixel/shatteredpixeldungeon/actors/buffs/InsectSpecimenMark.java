/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 75 昆虫标本（神器稀有词条）专用标记：
 * - 挂在 BOSS 身上的静默 BUFF（无图标、无文案、不主动显示）；
 * - 只负责“本场 BOSS 战已经触发过昆虫标本伤害”这一件事，随 BOSS 一起入档；
 * - 存在即视为已触发：读档/重复上血条都不会再次扣血。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class InsectSpecimenMark extends Buff {

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默，不在状态栏显示
	}
}
