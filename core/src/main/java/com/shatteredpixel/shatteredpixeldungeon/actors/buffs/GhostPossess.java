/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 鬼魂操控强化标记（无图标静默追踪buff）：
 * 挂在被鬼魂操控天赋重新唤起的强化鬼魂身上，用于：
 * - 使鬼魂攻击 = 4~11 + 楼层成长（最低加成 楼层×0.2，最高 楼层×1.2）（Wraith.damageRoll 判断）；
 * - 使鬼魂闪避额外 +楼层×2（Wraith.defenseSkill 判断）；
 * - 使鬼魂死亡时恐惧击杀者 6 回合（Wraith.die 判断）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * 常驻 Buff（继承 Buff，不继承 FlavourBuff）：
 * FlavourBuff.act() 是 detach() + return true，而 Buff.affect(target, Class) 不传持续时间时
 * time 保持 0 —— 标记会在鬼魂的第一个回合自己摘掉，Wraith.damageRoll/defenseSkill/die 三处
 * buff(GhostPossess.class) 判断随即全部落空（天赋只剩回血 5 点、其余全失效）。
 * 基类 Buff.act() 是 spend(TICK) + return true，即永久标记，这才是"追踪标记"该有的语义。
 */
public class GhostPossess extends Buff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "鬼魂操控";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "鬼魂操控：强化鬼魂攻击随楼层提升（最低加成 楼层×0.2，最高 楼层×1.2），闪避额外 +楼层×2，且鬼魂死亡时恐惧当期击杀者 6 回合。";
	}
}