/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·鼠王「腐臭老鼠」召唤物——腐臭老鼠盟友版。
 *
 * 用于天赋：KING_FETID_RAT（主动，持续70回合；+2 额外携带40点护盾持续5回合）。
 *
 * 数值口径（用户 2026-10-14）：基础 = 原版腐臭老鼠（生命20 / 攻击1~4 / 命中12 / 防御0~2），
 * 召唤时按玩家等级相加：生命 +等级×1.5、攻击最小 +等级、攻击最大 +等级×1.2。
 *
 * 盟友版覆写：
 *  - 阵营 ALLY、intelligentAlly、跟随英雄游荡（复刻 DirectableAlly 的跟随逻辑）；
 *  - 不喷洒毒雾（覆写 defenseProc，避免在主人身旁播种 StenchGas 造成麻痹误伤）；
 *  - 死亡不走 FetidRat.die（避免"任意腐臭老鼠死亡"误触发幽灵任务 Ghost.Quest.process()）；
 *  - 不掉战利品、不给经验。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FetidRatSprite;
import com.watabou.utils.Random;

public class MobAllyFetidRat extends FetidRat {

	/** 攻击最小加成（相加语义：+玩家等级）。 */
	private int atkMinBonus = 0;
	/** 攻击最大加成（相加语义：+玩家等级×1.2）。 */
	private int atkMaxBonus = 0;

	{
		spriteClass = FetidRatSprite.class;

		//盟友版：跟随英雄、可跨层保留（intelligentAlly + ALLY）
		alignment = Char.Alignment.ALLY;
		intelligentAlly = true;
		actPriority = MOB_PRIO + 1;
		//先替换游荡状态（跟随英雄），再让 state 指向它
		WANDERING = new FollowWandering();
		state = WANDERING;
		//盟友召唤物不参与图鉴夺魂/任务：清掉原版 BOSS 类属性
		properties.clear();

		EXP = 0;
	}

	/** 召唤时按玩家等级初始化数值。 */
	public void applyScaling( int heroLevel ){
		this.atkMinBonus = Math.max( 0, heroLevel );
		this.atkMaxBonus = Math.round( Math.max( 0, heroLevel ) * 1.2f );
		HP = HT = 20 + Math.round( Math.max( 0, heroLevel ) * 1.5f );
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange( 1 + atkMinBonus, 4 + atkMaxBonus );
	}

	/** 显示名（图鉴口径）。 */
	@Override
	public String name(){
		return "腐臭老鼠";
	}

	@Override
	public String description(){
		return "变怪物挑战「腐臭老鼠」召唤的跟随随从。\n\n"
				+ "它会跟着你战斗，并如常攻击附带淤泥。\n"
				+ "数值随你的等级成长，并受召唤物增幅影响。";
	}

	/** 覆写：盟友版不喷洒毒雾（避免在主人身旁播种 StenchGas 造成麻痹误伤）。 */
	@Override
	public int defenseProc( Char enemy, int damage ){
		return damage;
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

	/**
	 * 死亡（含被击杀/到期消散）：通知形态天赋（鼠王·殉职狂暴），并手动收尾。
	 * 不调用 FetidRat.die 的 super 链，避免 Ghost.Quest.process() 因本召唤物死亡而误判幽灵任务完成。
	 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSummonDeath( Dungeon.hero );
		destroy();
		if (sprite != null){
			sprite.die();
		}
	}

	/** 英勇号角：召唤物攻速加成（双倍）。 */
	@Override
	public float attackDelay(){
		float delay = super.attackDelay();
		MobTalentFuncs.HeroicHorn hh = buff( MobTalentFuncs.HeroicHorn.class );
		return (hh == null) ? delay : delay / hh.atkMultiplier();
	}

	/** 英勇号角：召唤物移速加成（双倍）。 */
	@Override
	public float speed(){
		float s = super.speed();
		MobTalentFuncs.HeroicHorn hh = buff( MobTalentFuncs.HeroicHorn.class );
		return (hh == null) ? s : s * hh.moveMultiplier();
	}

	/** 跟随英雄游荡（复刻 DirectableAlly 的口径，无需指挥驻守）。 */
	public class FollowWandering extends Mob.Wandering {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ){
			if (enemyInFOV){
				enemySeen = true;
				notice();
				alerted = true;
				state = HUNTING;
				target = enemy.pos;
			} else {
				enemySeen = false;
				int oldPos = pos;
				target = Dungeon.hero.pos;
				if (getCloser( target )){
					spend( 1 / speed() );
					return moveSprite( oldPos, pos );
				} else {
					spend( TICK );
				}
			}
			return true;
		}
	}
}
