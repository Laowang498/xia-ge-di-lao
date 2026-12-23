/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/**
 * 变怪物挑战·老鼠支援+2（lv2）——召唤的"老鼠守卫"（DirectableAlly）。
 * 2026-10-14 修复：此前 lv2 仍召唤 MobAllyRat（显示名"老鼠"），与天赋描述"召唤4只老鼠护卫"不符。
 *
 * 复用传说天赋·鼠符咒的 RatGuardAlly（图鉴怪物 RatGuard 的盟友版）：
 * - 属性与图鉴"老鼠守卫"一致：生命 12 / 攻击 1~7 / 防御 0~2 / 命中 12 / 闪避 3；
 * - 保留 12 点盾牌格挡池：近战 80% 概率完全格挡（全额扣盾血）、远程投掷物仅 20% 伤害作用于盾牌、
 *   真实伤害天然不可格挡；盾血归零碎裂 → 格挡永久失效并切换无盾外观；
 * - DirectableAlly 天然计入召唤物（受召唤物增幅影响，盾池经 shieldPool() 暴露可被放大）；
 * - 拥有"一定智慧"：双击本体进入选点模式指挥驻守（DirectableAlly.defendPos）；
 * - 存续由英雄侧追踪器（MobFormTracker.summonLeft）统一计时，到期由 MobTalentFuncs.expireSummonedRats 消散。
 *
 * 与鼠符咒版的差异覆写：
 * - 跨层跟随（老鼠支援与 MobAllyRat 口径一致；鼠符咒版不跨层，避免随从大军累积）；
 * - 无楼层数×1.2 命中/闪避加成（那是鼠符咒天赋的玩家设定）。
 * 不掉战利品、不给经验、不提供夺魂记录。
 */
public class MobAllyRatGuard extends RatGuardAlly {

	//老鼠支援召唤物跨层跟随玩家（鼠符咒版不跨层）
	@Override
	public boolean crossesFloors() {
		return true;
	}

	//无楼层数命中/闪避加成（RatGuardAlly 的该设定来自鼠符咒天赋玩家口径）
	@Override
	protected int depthBonus() {
		return 0;
	}

	/** 显示名取图鉴怪物键（"老鼠守卫"，与图鉴口径一致）。 */
	@Override
	public String name(){
		return Messages.get( RatGuard.class, "name" );
	}

	/** 说明页文本（WndInfoMob 用；直写中文，避免缺文本）。 */
	@Override
	public String description(){
		return "变怪物挑战「老鼠支援+2」召唤的老鼠守卫。\n\n它会跟着你战斗；持有小盾牌（可格挡至多 12 点伤害，近战 80% 概率完全格挡，远程投掷物仅 20% 伤害作用于盾牌，真实伤害无法格挡，盾碎后格挡永久失效）。\n\n双击它可以指挥它前往一个地点驻守（双击后点选目标格）。";
	}

	/** 持续时间到：消散（无尸体、无掉落）。 */
	public void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 6 );
		}
		die( null );
	}

	/** 召唤物不掉任何战利品。 */
	@Override
	public void rollToDropLoot(){
		//no loot
	}

	/** 死亡（含被击杀/到期消散）：通知形态天赋（鼠王·殉职狂暴）。 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSummonDeath( Dungeon.hero );
		super.die( cause );
	}
}
