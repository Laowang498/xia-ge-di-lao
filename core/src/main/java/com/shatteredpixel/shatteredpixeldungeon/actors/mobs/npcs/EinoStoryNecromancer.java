/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剧情死灵法师（EinoStoryNecromancer）：大力士拯救永野一夏后的专属悲剧剧情中
 * 乱入的「不速之客」。纯剧情演出角色：
 *  - 复用普通死灵法师 NecromancerSprite 的外观（无新增美术资源）；
 *  - PASSIVE、NEUTRAL：不移动、不索敌、不被玩家攻击（damage 空实现）、免疫一切 Buff；
 *  - 不进图鉴（覆写 act()，不走 NPC.act() 的 Bestiary.setSeen）；
 *  - 剧情结束时由编排器调用 vanish()：烟雾特效 + 彻底移除；
 *  - 不随存档保留：读档时自毁（剧情中断读档直接按"剧情已结束"收尾，杜绝残留实体）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.NecromancerSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class EinoStoryNecromancer extends NPC {

	/** 读档自毁标记：不序列化——任何存档路径恢复出的本类实体都会在首次 act 时移除。 */
	private transient boolean doomed = false;

	{
		spriteClass = NecromancerSprite.class;

		HP = HT = 9999;
		EXP = 0;

		//NPC 基类已给 NEUTRAL + PASSIVE；此处显式声明意图
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	//==================== act（不进图鉴、不做任何行为） ====================

	@Override
	protected boolean act() {
		//读档恢复出的剧情死灵法师一律自毁（剧情中断读档 = 按剧情已结束收尾）
		if (doomed) {
			destroy();
			return true;
		}

		//注意：刻意不走 NPC.act()（其会 Bestiary.setSeen 把本类写进图鉴）
		if (sprite != null && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			sprite.turnTo( pos, Dungeon.hero.pos );
		}
		spend( Actor.TICK );
		return true;
	}

	//==================== 交互 ====================

	@Override
	public boolean interact( Char c ) {
		if (sprite != null && c != null) {
			sprite.turnTo( pos, c.pos );
		}
		return true;
	}

	//==================== 防护：不可被伤害 / 免疫 Buff ====================

	@Override
	public void damage( int dmg, Object src ) {
		//纯剧情角色：任何伤害来源一律无效（玩家不可攻击、火焰/深渊等也不生效）
	}

	@Override
	public synchronized boolean add( Buff buff ) {
		//免疫一切 Buff（含正面）：演出角色状态必须完全受控
		return false;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 0;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return 0;
	}

	@Override
	public int damageRoll() {
		return 0;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//==================== 演出辅助 ====================

	/** 运行时刷出（编排器在渲染线程调用）：占格 + 入场景 + 烟雾出场特效。 */
	public void appearAt( int cell ) {
		pos = cell;
		GameScene.add( this, 0f );
		if (sprite != null) {
			sprite.place( cell );
		}
		CellEmitter.get( cell ).burst( Speck.factory( Speck.WOOL ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	/** 剧情结束消失：烟雾特效 + 精灵擦除 + 彻底移除（渲染线程调用）。 */
	public void vanish() {
		if (sprite != null) {
			CellEmitter.get( pos ).burst( Speck.factory( Speck.WOOL ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
			sprite.killAndErase();
		}
		destroy();
	}

	//==================== 移除 ====================

	@Override
	public void destroy() {
		HP = 0;
		if (Dungeon.level != null) {
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );
	}

	/** 防御性兜底：即便异常死亡也绝不掉落/报数，按剧情角色直接消失。 */
	@Override
	public void die( Object cause ) {
		if (sprite != null) {
			sprite.killAndErase();
		}
		destroy();
	}

	//==================== 存档：不随档保留 ====================

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		doomed = true;
	}
}
