/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「镜像分裂」的镜像标记：
 * - 标记该单位为镜像（不再触发分裂、不计入 Yog 阶段/无敌判定）；
 * - 不显示图标，不参与任何数值结算，仅作身份标记；
 * - **免疫盟友化（AllyBuff 一族，含腐化 Corruption）**：玩家口径 2026-10-16
 *   「带分身词条的BOSS的分身没有BOSS标签，会被腐化」——分身属BOSS本体的一部分，
 *   不该被玩家腐化收编。挂在镜像 buff 上即可一次覆盖全部镜像
 *   （BossMirrorMob / 史莱姆王·粘咕的真实克隆 / Yog 巨手镜像）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;

public class BossMirrorBuff extends Buff {
	// 纯标记，无行为：act() 沿用 Buff 默认（不 spend，常驻不衰减）
	{
		//免疫一切"把敌人变成友军"的 buff（Corruption / Amok 之外的 AllyBuff 全族）
		immunities.add( AllyBuff.class );
	}
}
