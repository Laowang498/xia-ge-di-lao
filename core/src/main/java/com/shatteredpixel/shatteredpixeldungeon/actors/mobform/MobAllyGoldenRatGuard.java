/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·黄金卫队召唤物（黄金老鼠守卫）—— 老鼠守卫盟友版（DirectableAlly）。
 *
 * 用于天赋：
 *  - 黄金老鼠守卫·黄金卫队（GUARD_GOLDEN_TEAM，主动，持续50回合）
 *  - 鼠王·黄金卫队（KING_GOLDEN_TEAM，主动，持续50回合；+2 命中/闪避 +当前楼层数）
 *
 * 数值口径（用户 2026-10-14）：基础 = 原版老鼠守卫（生命12 / 攻击1~7 / 命中12 / 闪避3 / 盾12），
 * 召唤时按玩家等级相加：生命 +等级×1.5、攻击最小 +等级、攻击最大 +等级×1.2（相加语义）；
 * 吃召唤物增幅（DirectableAlly 天然计入召唤物）。
 *
 * 与 MobAllyRatGuard 的差异：贴图换为 RoyalRatGuardSprite（金盾），并支持"鼠王版"楼层命中/闪避加成。
 * 不掉战利品、不给经验、不提供夺魂记录；存续由 MobFormTracker 计时，到期/死亡触发形态天赋钩子。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RoyalRatGuardSprite;
import com.watabou.utils.Random;

public class MobAllyGoldenRatGuard extends RatGuardAlly {

	/** 攻击最小加成（相加语义：+玩家等级）。 */
	private int atkMinBonus = 0;
	/** 攻击最大加成（相加语义：+玩家等级×1.2）。 */
	private int atkMaxBonus = 0;
	/** 是否启用"鼠王版"楼层命中/闪避加成（+当前楼层数点）。 */
	private boolean kingDepthBonus = false;

	{
		spriteClass = RoyalRatGuardSprite.class;
	}

	/** 召唤时按玩家等级与档位初始化数值（HP 基础12 + 等级×1.5；攻击最小+等级、最大+等级×1.2）。 */
	public void applyScaling( int heroLevel, boolean kingDepthBonus ){
		this.atkMinBonus = Math.max( 0, heroLevel );
		this.atkMaxBonus = Math.round( Math.max( 0, heroLevel ) * 1.2f );
		this.kingDepthBonus = kingDepthBonus;
		HP = HT = 12 + Math.round( Math.max( 0, heroLevel ) * 1.5f );
	}

	//跨层跟随玩家（与老鼠支援召唤物同口径）
	@Override
	public boolean crossesFloors(){
		return true;
	}

	/** 命中/闪避加成：鼠王版 = 当前楼层数点；黄金卫队版 = 0。 */
	@Override
	protected int depthBonus(){
		return kingDepthBonus ? Dungeon.depth : 0;
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange( 1 + atkMinBonus, 7 + atkMaxBonus );
	}

	/** 显示名（图鉴口径）。 */
	@Override
	public String name(){
		return "黄金老鼠守卫";
	}

	@Override
	public String description(){
		return "变怪物挑战「黄金卫队」召唤的黄金老鼠守卫。\n\n"
				+ "它会跟着你战斗；持有金盾（可格挡，与老鼠守卫同口径）。\n"
				+ "数值随你的等级成长，并受召唤物增幅影响。";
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

	/** 死亡（含被击杀/到期消散）：通知形态天赋（鼠王·殉职狂暴叠加）。 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSummonDeath( Dungeon.hero );
		super.die( cause );
	}

	/** 英勇号角：召唤物攻速加成（双倍，见 MobTalentFuncs.HeroicHorn）。 */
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

	/** 冲锋盾击联动等外部调用：本守卫的攻击技能（沿用基础口径，depthBonus 已含鼠王加成）。 */
	@Override
	public int attackSkill( Char target ){
		return 12 + depthBonus();
	}
}
