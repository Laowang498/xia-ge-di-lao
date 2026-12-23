/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 铁柄双节棍：3 阶近战武器。
 * 基础伤害 3~12、力量需求 14；每级 +1 最小 / +3 最大，
 * 首次升级 -1 力量需求，之后每 3 级再 -1（至少 10）。
 *
 * 特性：[格挡] 主手装备时可格挡伤害：基础 0~4，每级 +2 最大格挡值、每 3 级 +1 最小格挡值。
 * 速度：比较快（DLY 0.8，与弯刀同档）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class IronNunchaku extends MeleeWeapon {

	{
		image = ItemSpriteSheet.IRON_NUNCHAKU;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1f;

		tier = 3;

		DLY = 0.8f; //比较快（1.25倍速）
	}

	@Override
	public int min( int lvl ) {
		return 3 + lvl;
	}

	@Override
	public int max( int lvl ) {
		return 12 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级 -1，之后每 3 级再 -1（至少 10）
		int req = 14 - (lvl >= 1 ? 1 : 0) - (lvl >= 1 ? lvl / 3 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 最小格挡值：每 3 级 +1。 */
	public int blockMin(){
		return Math.max(0, level() / 3);
	}

	/** 最大格挡值：基础 4，每级 +2。 */
	public int blockMax(){
		return blockMax( level() );
	}

	public int blockMax( int lvl ){
		return 4 + 2 * Math.max(0, lvl);
	}

	@Override
	public int defenseFactor( Char owner ) {
		return blockMax();
	}

	@Override
	public int defenseRoll( Char owner ) {
		return Random.NormalIntRange( blockMin(), blockMax() );
	}

	//格挡下限（仅属性页显示用；不参与结算）
	@Override
	public int defenseRollMin( Char owner ) {
		return blockMin();
	}

	//======================================================================
	// 决斗家武技：乱棍连击
	//======================================================================

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		if (Dungeon.level == null) return;

		//对攻击范围内最近且可见的 ENEMY 连续攻击 4 次
		Char enemy = DuelistStoneFuncs.nearestNunchakuTarget(hero, this);
		if (enemy == null){
			GLog.w(Messages.get(this, "ability_no_target"));
			return;
		}

		beforeAbilityUsed(hero, enemy);
		DuelistStoneFuncs.runNunchakuCombo(hero, this, enemy);
		hero.spendAndNext(Actor.TICK);
		afterAbilityUsed(hero);
	}

	@Override
	public String abilityInfo() {
		return Messages.get(this, "ability_desc",
				Math.round(DuelistStoneFuncs.nunchakuRatio(this) * 100f));
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return "+" + Math.round(Math.min(0.50f, 0.35f + 0.05f * level) * 100f) + "%";
	}

	@Override
	public String statsInfo() {
		//未鉴定只显示初始默认格挡值（0~4）；鉴定后显示实际数值（随等级成长）
		if (isIdentified()){
			return Messages.get(this, "stats_desc", blockMin(), blockMax());
		} else {
			return Messages.get(this, "stats_desc", 0, blockMax(0));
		}
	}
}