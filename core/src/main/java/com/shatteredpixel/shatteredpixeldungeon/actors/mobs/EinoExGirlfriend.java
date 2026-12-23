/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 前女友（EinoExGirlfriend）：祭坛束缚事件房专用魅魔变种。
 *
 * 规则（用户口径）：
 *  - 固定为「前女友」变体（HT=15000），不走原版 35% 随机；
 *  - 只攻击祭坛上的 NPC「永野一夏」，每击对 NPC 造成 1 点伤害；
 *  - 玩家主动攻击她 → 转火玩家，对玩家伤害 = round(5+层数×0.3) ~ round(10+层数×2.4)；
 *  - 打 NPC 不自损；打玩家时保留原版前女友效果（每次命中自损 15% 最大生命值）；
 *     受火焰伤害额外 −5% 最大生命值（沿用父类 Succubus.damage()）；
 *  - 死亡（任意死因）→ 通知 NPC 进入"获救"流程；
 *  - 豁免「献祭之火」Marked，死亡不会把祭坛奖励提前爆掉（保证祭坛可继续使用）。
 *
 * 实现要点：完整接管 act()（范式同亡灵女王），不做每回合 state 重置（避免 BUG 143 actor 自旋）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EinoIchinatsu;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class EinoExGirlfriend extends Succubus {

	/** 绑定的 NPC（被囚者）。 */
	private EinoIchinatsu npc = null;
	/** 玩家主动攻击过她 → 转火玩家。 */
	private boolean provoked = false;
	/** 2026-10-25 魅力谈判：黑屏演出期间强制不索敌（否则 chooseEnemy 仍会选择 NPC）。 */
	private boolean charmNeutral = false;

	/** 存档用：NPC 的 Actor id（跨读档恢复引用用）。 */
	private int npcId = -1;

	{
		//事件房内固定为前女友变体（覆盖父类随机），血量取前女友数值
		exGirlfriend = true;
		HP = HT = 15000;

		//不提供经验（事件专用单位，避免污染正常结算）；掉落沿用父类（无害）
		EXP = 0;
	}

	/** 由事件房在生成时调用：绑定被囚 NPC。 */
	public void setTargetNpc( EinoIchinatsu npc ) {
		this.npc = npc;
		this.npcId = npc == null ? -1 : npc.id();
		this.enemy = npc;
		if (state != PASSIVE) {
			state = HUNTING;
		}
	}

	/** 绑定的被囚 NPC 的 Actor id（-1 = 未绑定）。供 NPC 侧做"状态归因"反查（见 EinoIchinatsu.die）。 */
	public int boundNpcId() {
		return npcId;
	}

	//==================== 描述 ====================

	/**
	 * 描述界面（WndInfoMob / 图鉴）：在魅魔（父类 Succubus）描述之后**追加一行**前女友专属提示。
	 * 用"追加"而非整段复制：父类描述一旦调整不会与本处漂移；文案走 message key，避免 NO TEXT FOUND。
	 * 用户 2026-10-16 指定原文：「他似乎非常害怕紫外线和火焰」。
	 */
	@Override
	public String description() {
		return super.description() + "\n\n"
				+ com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( EinoExGirlfriend.class, "extra_desc" );
	}

	//==================== 索敌 ====================

	@Override
	protected Char chooseEnemy() {
		resolveNpc();
		//魅力谈判黑屏期间：强制不索敌（否则仍会锁 NPC/玩家）
		if (charmNeutral) return null;
		//腐化/盟友化（AllyBuff 一族）后交回基类：不再按 provoked 锁玩家、也不再打友方 NPC（玩家口径 2026-10-16）
		if (alignment == Alignment.ALLY) {
			return super.chooseEnemy();
		}
		if (provoked && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			return Dungeon.hero;
		}
		if (npc != null && npc.isAlive()) {
			return npc;
		}
		return super.chooseEnemy();
	}

	/** 读档后按 id 重新解析 NPC 引用（懒解析，避免反序列化时序问题）。 */
	private void resolveNpc() {
		if (npc == null && npcId >= 0) {
			Actor a = Actor.findById( npcId );
			if (a instanceof EinoIchinatsu) {
				npc = (EinoIchinatsu) a;
			}
		}
	}

	//==================== 伤害 ====================

	@Override
	public int damageRoll() {
		//打 NPC：固定 1 点（用户口径）
		resolveNpc();
		if (npc != null && enemy == npc) {
			return 1;
		}
		//打玩家：基于层数
		int depth = Math.max( 1, Dungeon.depth );
		int min = Math.round( 5 + depth * 0.3f );
		int max = Math.round( 10 + depth * 2.4f );
		if (max < min) max = min;
		return Random.NormalIntRange( min, max );
	}

	/** 只在攻击玩家时触发"前女友自损"；打 NPC 不自损。 */
	@Override
	protected boolean selfInflictOn( Char enemy ) {
		return exGirlfriend && enemy == Dungeon.hero;
	}

	/**
	 * 事件房版本：命中自损保持 **15%** 最大生命值（用户口径：本房间只改"受火焰伤害额外 12%"那一条）。
	 * 让她约 7 次命中后自灭，玩家的击杀节奏与之前一致。
	 */
	@Override
	protected float selfInflictRatio() {
		return 0.15f;
	}

	@Override
	public int attackSkill( Char target ) {
		//对 NPC 必中（NPC defenseSkill=0）；对玩家沿用原版命中
		resolveNpc();
		if (npc != null && target == npc) {
			return 1000;
		}
		return super.attackSkill( target );
	}

	@Override
	public void damage( int dmg, Object src ) {
		//玩家主动攻击 → 转火玩家（只记录，不阻断父类的前女友逻辑）
		if (src instanceof Hero) {
			provoked = true;
		}
		super.damage( dmg, src );
	}

	//==================== buff 免疫 ====================

	@Override
	public synchronized boolean add( Buff buff ) {
		//豁免献祭之火的献祭标记：她死亡不应把祭坛奖励提前爆掉
		if (buff instanceof SacrificialFire.Marked) {
			return false;
		}
		return super.add( buff );
	}

	//==================== 行动（完整接管） ====================

	@Override
	protected boolean act() {

		//眩晕/麻痹：消耗回合（重写 act 需自行处理）
		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		//恐惧/畏惧：交回父类 act 处理逃跑
		if (buff( Terror.class ) != null || buff( Dread.class ) != null) {
			return super.act();
		}

		//自行维护视野（未调用 super.act()，必须每回合重算）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//索敌：玩家挑衅过 → 打玩家；否则锁 NPC
		resolveNpc();
		Char target = chooseEnemy();
		this.enemy = target;

		if (target == null || !target.isAlive()) {
			spend( TICK );
			return true;
		}

		//贴身：近战
		if (Dungeon.level.adjacent( pos, target.pos )) {
			return doMeleeAttack( target );
		}

		//不在身边（正常情况下不会发生：她与 NPC 相邻、NPC 不移动）：
		//朝目标靠近；靠不近就原地消耗回合
		int oldPos = pos;
		if (getCloser( target.pos )) {
			spend( 1 / speed() );
			moveSprite( oldPos, pos );
		} else {
			spend( TICK );
		}
		return true;
	}

	/**
	 * 近战攻击：显式回调结算（范式同亡灵女王），避免依赖 Mob.doAttack 的动画完成事件链路。
	 */
	private boolean doMeleeAttack( Char target ) {
		if (sprite != null && (sprite.visible || target.sprite.visible)) {
			sprite.attack( target.pos, new Callback() {
				@Override
				public void call() {
					sprite.idle();
					attack( target );
					Invisibility.dispel( EinoExGirlfriend.this );
					spend( attackDelay() );
					next();
				}
			} );
			return false;
		} else {
			attack( target );
			Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}
	}

	//==================== 2026-10-25 魅力「谈判」 ====================

	/** 谈判成功：中立并取消对玩家/NPC 的索敌（黑屏演出期间）。 */
	@Override
	public void prepareCharmNeutral() {
		super.prepareCharmNeutral();
		resolveNpc();
		charmNeutral = true;
		enemy = null;
	}

	/** 演出被打断：恢复对 NPC 的敌意，保证祭坛事件仍可继续。 */
	@Override
	public void restoreAfterCharmInterrupted() {
		resolveNpc();
		charmNeutral = false;
		alignment = Alignment.ENEMY;
		provoked = false;
		enemy = npc;
		state = HUNTING;
	}

	/** 演出正常结束：转为「女友」随从（永久取消自损），静默移除本体，不触发 NPC 获救流程。 */
	public void becomeCharmAlly() {
		if (Dungeon.level == null || !isAlive()) return;

		charmNeutral = false;
		int p = pos;
		float ratio = HT > 0 ? HP / (float) HT : 1f;

		Dungeon.level.mobs.remove(this);
		Actor.remove(this);
		if (sprite != null) sprite.killAndErase();

		EinoExGirlfriendAlly ally = new EinoExGirlfriendAlly();
		ally.setCharmGirlfriend(true);
		ally.HP = Math.max(1, Math.min(ally.HT, Math.round(ally.HT * ratio)));
		ally.pos = p;
		GameScene.add(ally);
		Dungeon.level.occupyCell(ally);
	}

	//==================== 死亡：通知被囚 NPC ====================

	@Override
	public void die( Object cause ) {
		super.die( cause );

		//任意死因都算「击杀该魅魔」→ 推进 NPC 获救流程
		resolveNpc();
		if (npc != null && npc.isAlive()) {
			npc.onCaptorKilled();
		}
	}

	//==================== 阶段二彩蛋：转为跨层友方宠物 ====================

	/**
	 * 被囚 NPC 被她打死 → 当场转为跨层友方宠物。
	 * 由 {@link EinoIchinatsu#die(Object)} 通过 Actor.addDelayed 在安全时机（她的回合之外）调用：
	 * 此刻她正在自己的攻击动画回调中，直接 Actor.remove / killAndErase 自己的精灵有风险
	 * （与本类离场走位 Actor 的做法一致）。
	 */
	public void becomeAlly() {
		if (Dungeon.level == null || !isAlive()) return;

		int p = pos;
		float ratio = HT > 0 ? HP / (float) HT : 1f;

		//静默移除自身：**不走 destroy()**，避免被当作"击杀"结算（击杀数/Bestiary/取消无杀戮资格）
		Dungeon.level.mobs.remove( this );
		Actor.remove( this );
		if (sprite != null) {
			sprite.killAndErase();
		}

		//同格生成友方，保留当前血量比例（她打 NPC 不自损，通常满血）
		EinoExGirlfriendAlly ally = new EinoExGirlfriendAlly();
		ally.HP = Math.max( 1, Math.min( ally.HT, Math.round( ally.HT * ratio ) ) );
		ally.pos = p;
		GameScene.add( ally );
		Dungeon.level.occupyCell( ally );

		//台词由新友方说出（飘字 + 对话框）
		ally.sayTurnAlly();
	}

	//==================== 存档 ====================

	private static final String NPC_ID = "eino_npc_id";
	private static final String PROVOKED = "eino_provoked";
	private static final String CHARM_NEUTRAL = "eino_charm_neutral";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( NPC_ID, npcId );
		bundle.put( PROVOKED, provoked );
		bundle.put( CHARM_NEUTRAL, charmNeutral );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		npcId = bundle.contains( NPC_ID ) ? bundle.getInt( NPC_ID ) : -1;
		provoked = bundle.contains( PROVOKED ) && bundle.getBoolean( PROVOKED );
		charmNeutral = bundle.contains( CHARM_NEUTRAL ) && bundle.getBoolean( CHARM_NEUTRAL );
		//强制前女友变体（父类 restore 会按 ex_girlfriend 键恢复随机结果，这里兜底）
		exGirlfriend = true;
		HP = Math.min( HP, HT );
	}
}