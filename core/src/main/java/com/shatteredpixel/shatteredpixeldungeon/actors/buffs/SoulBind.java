/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵魂束缚（SoulBind）：亡灵女王（19层精英）技能5「灵魂锁链」施加的硬控负面状态。
 * - 效果：rooted = true —— 禁止移动，同时拦截一切"感知 rooted"的位移能力
 *   （英勇之跃/闪现突袭/挑战/蓄势/武僧位移/细剑突进/虚幻锁链拖拽等）；
 * - 传送类通道（传送卷轴/传送陷阱/传送门/劳埃德信标/闪现术/法师信标）由
 *   blocksTeleport() 在各自入口显式拒绝（见 ScrollOfTeleportation / WarpBeacon）；
 * - 时长：每条锁链 1 回合，四条全中叠加为 4 回合（turnsLeft 可叠加）；
 * - **不可被药水解除**：PotionOfCleansing.cleanse() 对其放行（不 detach）；
 *   **也不可被传送解除**：不继承 Roots，故 ScrollOfTeleportation 的
 *   Buff.detach(Roots.class) 对它无效；
 * - 同时保留正常负面状态语义（type = NEGATIVE），因此"净化药剂(BlobImmunity)"
 *   "全面净化合剂的免疫期(Cleanse)""净化天赋(PurifyBarrier)"等既有"免疫新负面"
 *   机制会照常把它挡在门外（attachTo 失败 → 女王按"被保护"处理，锁链立刻收回）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class SoulBind extends Buff {

	//满层（四条锁链全中）回合数，用于图标渐隐比例
	private static final int MAX_TURNS = 4;

	//剩余回合（每条锁链 +1 回合）
	private int turnsLeft = 1;
	//锚点格（锁链命中时目标所在格；用于表现与后续可能的判定）
	private int anchorCell = -1;
	//施加者 id（女王死亡时按此定位并解除）
	private int casterId = -1;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	//飞行单位免疫（与 Roots 同口径）
	@Override
	public boolean attachTo( Char target ) {
		if (!target.flying && super.attachTo( target )) {
			target.rooted = true;
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void detach() {
		//若目标同时被缠绕(Roots)等其它来源定身，则不复位（避免互相踩踏）
		if (target != null && target.buff( Roots.class ) == null) {
			target.rooted = false;
		}
		super.detach();
	}

	@Override
	public boolean act() {
		spend( TICK );
		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
		}
		return true;
	}

	//=========== 叠加 / 锚点 / 施加者 ===========
	/** 叠加回合数（每条锁链 +1；可叠加） */
	public void addTurns( int turns ) {
		turnsLeft += turns;
	}

	/** 直接设定剩余回合数（技能释放时按"锁链数 × 每链回合"精确落值，避免叠加默认值） */
	public void setTurns( int turns ) {
		turnsLeft = Math.max( 1, turns );
	}

	public void setAnchor( int cell ) {
		anchorCell = cell;
	}

	public int anchorCell() {
		return anchorCell;
	}

	public void setCaster( Char caster ) {
		casterId = caster == null ? -1 : caster.id();
	}

	public int casterId() {
		return casterId;
	}

	public int turnsLeft() {
		return turnsLeft;
	}

	/** 是否处于灵魂束缚（供各传送入口判定；仅对英雄使用） */
	public static boolean blocksTeleport( Char ch ) {
		return ch != null && ch.buff( SoulBind.class ) != null;
	}

	//=========== 统一施加入口（含剑术大师「防守反击」格挡反弹） ============
	public static final int RESULT_NONE      = 0; //未施加（目标免疫/飞行/被保护）
	public static final int RESULT_BOUND     = 1; //目标被束缚
	public static final int RESULT_REFLECTED = 2; //被格挡弹回：施法者被束缚，目标不受影响

	/**
	 * 施加灵魂锁链的统一入口（时间领主 / 亡灵女王共用）。
	 * <p>剑术大师「防守反击」处于格挡姿态时：每条锁链被格挡弹回，改为对**施法者**施加束缚，
	 * 目标（英雄）自身不受任何效果（玩家口径 2026-10-10）。</p>
	 * 返回 {@link #RESULT_NONE}/{@link #RESULT_BOUND}/{@link #RESULT_REFLECTED}，调用方据此决定表现。
	 */
	public static int applyChain( Char target, Char caster, int turns ) {
		if (target == null || !target.isAlive() || caster == null) return RESULT_NONE;

		//剑术大师格挡 / 剑仙剑阵：锁链弹回施法者（对BOSS施加效果），英雄不受影响
		boolean swordMasterGuard = target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs
						.isGuarding( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target );
		boolean formationGuard = target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.isFormationGuarding( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target );
		boolean reflect = swordMasterGuard || formationGuard;

		Char victim = reflect ? caster : target;
		SoulBind bind = Buff.affect( victim, SoulBind.class );
		//attachTo 失败（免疫/飞行/被"免疫新负面"拦截）时 target 为 null → 视为未施加
		if (bind == null || bind.target == null) return RESULT_NONE;

		bind.setAnchor( victim.pos );
		bind.setCaster( reflect ? target : caster );
		bind.setTurns( turns );

		//成功格挡状态类效果 → 返还 50% 剩余冷却
		if (swordMasterGuard) {
			com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs
					.onStatusEffectBlocked( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target );
		} else if (formationGuard) {
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onFormationStatusBlocked( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target );
		}
		return reflect ? RESULT_REFLECTED : RESULT_BOUND;
	}

	//=========== 表现 ============
	@Override
	public int icon() {
		return BuffIndicator.ROOTS;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.55f, 0.45f, 1f ); //幽紫魂光
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0f, Math.min( 1f, (MAX_TURNS - turnsLeft) / (float)MAX_TURNS ) );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( turnsLeft );
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", turnsLeft );
	}

	//=========== 序列化 ===========
	private static final String TURNS_LEFT = "turns_left";
	private static final String ANCHOR_CELL = "anchor_cell";
	private static final String CASTER_ID = "caster_id";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS_LEFT, turnsLeft );
		bundle.put( ANCHOR_CELL, anchorCell );
		bundle.put( CASTER_ID, casterId );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( TURNS_LEFT )) turnsLeft = bundle.getInt( TURNS_LEFT );
		if (bundle.contains( ANCHOR_CELL )) anchorCell = bundle.getInt( ANCHOR_CELL );
		if (bundle.contains( CASTER_ID )) casterId = bundle.getInt( CASTER_ID );
	}
}
