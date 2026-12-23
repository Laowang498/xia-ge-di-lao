/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 乌鸦视野标记：挂在怪物身上的"被透视"标记（无图标、对玩家不可见）。
 * - 首次进入楼层：全图怪物挂 2/+8 回合（NecromancerTalentFuncs.onFloorDescend）
 * - +2 被动：带诅咒或血量低于50%的怪每回合刷新 2 回合（onHeroAct）
 * 除雾链路：Level.updateFieldOfView 把标记怪物周围9格写入 heroMindFov（合并进
 * heroFOV），Dungeon.observe() 再把 heroFOV 写入 visited[] 并调用
 * GameScene.updateFog() 重绘——黑雾才真正消失（同原版 MindVision 机制）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class CurveView extends FlavourBuff {

	{
		type = buffType.NEUTRAL;
	}
}