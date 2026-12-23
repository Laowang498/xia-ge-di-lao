/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·小能量史莱姆——能量值（0~20，状态栏可见）。
 *
 * 口径（ALIGNMENT 附录A / CONSENSUS）：
 *  - 默认每 10 回合恢复 1 点（上限 20）；
 *  - 由 SLIME_ENERGY_REGEN 天赋按累计实伤额外补充；
 *  - 主动技能（附魔：魔法/火焰/寒冰）消耗能量释放，不足时无法释放。
 *
 * 挂载：变形为 SMALL_ENERGY_SLIME 时由 MobFormTracker 挂载/兜底；离开该形态即自毁。
 * 复用既有 BuffIndicator 帧号（MONK_ENERGY），不新增美术资源。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class MobEnergy extends Buff {

	/** 能量上限。 */
	public static final int MAX = 20;
	/** 自然恢复周期（回合）。 */
	private static final int REGEN_PERIOD = 10;

	/** 当前能量（0~MAX）。 */
	public int energy = 0;
	/** 自然恢复计时（每 REGEN_PERIOD 回合 +1；随存档持久化）。 */
	private int regenTick = 0;

	{
		type = buffType.POSITIVE;
		//小能量史莱姆的资源条：进宝库/安卡复活走 Hero.live() 时不能清空，
		//否则已攒能量与恢复计时会被重置（离开该形态仍由 act() 自毁）。
		revivePersists = true;
	}

	@Override
	public boolean act(){
		Hero hero = target instanceof Hero ? (Hero) target : null;
		//非小能量史莱姆形态（或非英雄/死亡/非本挑战）→ 自毁
		if (hero == null || !hero.isAlive() || !MobForm.isActive()
				|| MobForm.currentKind( hero ) != MobKind.SMALL_ENERGY_SLIME){
			detach();
			return true;
		}
		regenTick++;
		if (regenTick >= REGEN_PERIOD){
			regenTick = 0;
			if (energy < MAX){
				energy++;
			}
		}
		spend( TICK );
		return true;
	}

	// ==================== 静态读写（供天赋效果/主动技能调用） ====================

	/** 当前能量（未挂载=0）。 */
	public static int current( Hero hero ){
		if (hero == null){
			return 0;
		}
		MobEnergy b = hero.buff( MobEnergy.class );
		return b == null ? 0 : clamp( b.energy );
	}

	/** 增加能量（自动挂载；上限 20）。 */
	public static void add( Hero hero, int amount ){
		if (hero == null || amount <= 0){
			return;
		}
		MobEnergy b = Buff.affect( hero, MobEnergy.class );
		if (b != null){
			b.energy = clamp( b.energy + amount );
		}
	}

	/** 消耗能量（不足返回 false，不扣减）。 */
	public static boolean spend( Hero hero, int cost ){
		if (hero == null || cost <= 0){
			return false;
		}
		MobEnergy b = hero.buff( MobEnergy.class );
		if (b == null || b.energy < cost){
			return false;
		}
		b.energy -= cost;
		return true;
	}

	private static int clamp( int v ){
		return Math.max( 0, Math.min( MAX, v ) );
	}

	// ==================== 显示 ====================

	@Override
	public String toString(){
		return "能量";
	}

	@Override
	public String name(){
		return toString();
	}

	/** 图标（复用既有帧号：能量类）。 */
	@Override
	public int icon(){
		return BuffIndicator.MONK_ENERGY;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( energy );
	}

	@Override
	public String desc(){
		return "能量：当前 " + energy + "/" + MAX + "。默认每 " + REGEN_PERIOD + " 回合恢复 1 点，"
				+ "可用于释放附魔类主动技能。";
	}

	// ==================== 存档 ====================

	private static final String ENERGY = "mobEnergy";
	private static final String REGEN  = "mobEnergyRegen";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( ENERGY, energy );
		bundle.put( REGEN, regenTick );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		if (bundle.contains( ENERGY )){
			energy = bundle.getInt( ENERGY );
		}
		if (bundle.contains( REGEN )){
			regenTick = bundle.getInt( REGEN );
		}
	}
}
