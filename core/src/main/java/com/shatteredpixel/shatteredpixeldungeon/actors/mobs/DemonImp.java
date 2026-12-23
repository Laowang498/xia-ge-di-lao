/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DemonPlayerMirror;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DemonImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 恶魔（"恶魔与人类"事件房，2026-11-04 用户口径）。
 * 数值：HP150 / 攻击15~35 / 防御(DR)8~15 / 攻速移速1 / 命中50 / 闪避30 / 每回合恢复5%最大生命。
 *
 * 被动·直击灵魂：攻击命中时不结算物理伤害，而是直接扣除敌人等量血量
 *   （无视防御/护甲/格挡，不吃暴击；飘字按真实伤害白色显示）。
 *
 * 被动·地狱火焰：每回合燃烧自身 3×3，对范围内所有敌对单位造成 3~9 火焰伤害并灼烧 5 回合；
 *   带有灼烧的非 BOSS 敌人对自身的攻击伤害 -50%；
 *   【2026-11-05 新增】受到冰冻效果时该被动失效 10 回合（冰冻期间重复受冻会刷新计时）。
 *
 * 技能·灵魂摄取（CD10 / 初始5，分裂体没有该技能）：
 *   - 目标为非玩家非 BOSS：摄取其 35% 最大生命值加到自己身上，持续到战斗结束（可超上限的临时生命）；
 *   - 目标为玩家：在自身 1 范围创造一个玩家镜像（DemonPlayerMirror，无法移动/攻击，
 *     无防御魔抗，血量基于玩家，持续 5 回合，镜像损失的生命值同步扣除玩家）。
 *
 * 特性·分裂复活（矮人尸群同款）：
 *   - 本体死亡后在相邻空格分裂成 2 个小恶魔（HP75，无灵魂摄取，其余特性保留）；
 *   - 两个小恶魔只要不是同时死亡，死掉的个体会在死后 2 回合满血原地复活；
 *   - 【2026-11-05 新增】分裂体被控制（麻痹/眩晕）时死亡 → 不再复活，直接真死；
 *   - 伙伴也倒地（同时死亡）或尸位被完全堵死无法复活时才真正死亡。
 *
 * 事件房内死亡的恶魔不掉落战利品（Q7）；两宝箱才是房间奖励。
 */
public class DemonImp extends Mob {

	{
		spriteClass = DemonImpSprite.class;

		HP = HT = 150;
		defenseSkill = 30; // 闪避 30

		EXP = 15;
		maxLvl = 25;

		properties.add( Property.DEMONIC );

		SLEEPING = new Sleeping();
		WANDERING = new Wandering();
		state = SLEEPING;

		loot = null; // 事件房口径：不掉战利品

		//火焰主人对灼烧免疫（自身的地狱火焰不会误伤自己）
		immunities.add( Burning.class );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 15, 35 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 50;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 8, 15 ); // 防御 8~15
	}

	//===================== 事件房编排（恶魔与人类，2026-11-04） =====================

	//事件角色：0 非事件单位 / 1 决斗对峙 / 2 被帮助方 / 3 被玩家攻击（对玩家敌对）
	public static final int ROLE_NONE = 0;
	public static final int ROLE_DUEL = 1;
	public static final int ROLE_ASSISTED = 2;
	public static final int ROLE_HOSTILE = 3;

	protected int eventRole = ROLE_NONE;
	protected boolean introShown = false;
	protected boolean duelBegun = false;
	public boolean assistantConverted = false; // 是否已转为 BOSS 战助手

	protected int boundsLeft, boundsTop, boundsRight, boundsBottom;

	private static final String EVENT_ROLE = "event_role";
	private static final String INTRO_SHOWN = "intro_shown";
	private static final String DUEL_BEGUN = "duel_begun";
	private static final String ASSISTANT_CONVERTED = "assistant_converted";
	private static final String BOUNDS = "duel_bounds";

	public void setEventRole( int role ) {
		this.eventRole = role;
	}

	public void setDuelBounds( int left, int top, int right, int bottom ) {
		this.boundsLeft = left;
		this.boundsTop = top;
		this.boundsRight = right;
		this.boundsBottom = bottom;
	}

	/** 找到 eventRole 标记所在的宿主骑士（事件相关即视为在场）。 */
	private BraveKnight findKnight() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof BraveKnight && ch.isAlive() && ((BraveKnight) ch).eventRole > BraveKnight.ROLE_NONE) {
				return (BraveKnight) ch;
			}
		}
		return null;
	}

	@Override
	protected Char chooseEnemy() {
		if (eventRole == ROLE_ASSISTED) {
			//被帮（ALLY）：自动索敌骑士/残余敌对单位
			return super.chooseEnemy();
		}
		if (eventRole == ROLE_DUEL || eventRole == ROLE_HOSTILE) {
			if (!duelBegun) return null; //对峙期不动手
			if (enemy != null && enemy.isAlive() && Actor.chars().contains( enemy )) {
				return enemy;
			}
			return findKnight();
		}
		return super.chooseEnemy();
	}

	/** 帮助方胜利：骑士死亡 → 转为 BOSS 战助手（帮助1~5 见 DemonAssistMemory / DemonBoon）。 */
	public void becomeAssistant() {
		if (assistantConverted) return;
		assistantConverted = true;
		eventRole = ROLE_NONE;
		alignment = Char.Alignment.ALLY;
		enemy = null;
		state = PASSIVE; //助手站桩（BOSS 层入口）
		//项目硬约束：获得时立即写入持久化记忆；BOSS 层由其投放/保底
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonAssistMemory.markOwned( this );
		GLog.p( Messages.get( this, "become_assistant" ) );

		//本层不是 BOSS 层：助手退场（此后每层 BOSS 层入口再现）
		if (!Dungeon.bossLevel()) {
			Actor.remove( this );
			Dungeon.level.mobs.remove( this );
			if (sprite != null) sprite.killAndErase();
		}
	}

	/** 是否为 BOSS 战助手态。 */
	public boolean isAssistant() {
		return assistantConverted;
	}

	//===================== BOSS 战助手（帮助1/帮助2） =====================

	private int assistFloorKey = Integer.MIN_VALUE;
	private boolean teleportedThisFloor = false; // 帮助1：每场一次
	private boolean boonGivenThisFloor = false;  // 帮助2：每场一次

	private static final String ASSIST_FLOOR = "assist_floor";
	private static final String ASSIST_TELE  = "assist_tele";
	private static final String ASSIST_BOON  = "assist_boon";

	private void assistantAct() {
		//换层重置"每场一次"标记
		int key = Dungeon.depth + 1000 * Dungeon.branch;
		if (key != assistFloorKey) {
			assistFloorKey = key;
			teleportedThisFloor = false;
			boonGivenThisFloor = false;
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;

		//帮助1：玩家首次无法躲避 BOSS 技能范围 → 传送安全地带（每场一次）
		if (!teleportedThisFloor && DemonBossAssist.isHeroTrapped()) {
			if (DemonBossAssist.teleportHeroToSafety()) {
				teleportedThisFloor = true;
			}
		}

		//帮助2：BOSS 战中背包无治疗药水 → 50 回合每回合恢复 5% 最大生命（每场一次）
		if (!boonGivenThisFloor && Dungeon.bossLevel() && hasNoHealingPotion( hero )) {
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonBoon.class ).startRegen( 50 );
			boonGivenThisFloor = true;
			GLog.p( Messages.get( this, "give_boon" ) );
		}
	}

	/** 背包（含所有容器）是否没有任何治疗药水。 */
	private boolean hasNoHealingPotion( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return true;
		return hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class ) == null;
	}

	//===================== 被动：直击灵魂 =====================

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (enemy == null) return false;

		boolean visibleFight = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[enemy.pos];

		if (enemy.isInvulnerable( getClass() )) {
			if (visibleFight) {
				enemy.sprite.showStatus( CharSprite.POSITIVE, Messages.get( Char.class, "invulnerable" ) );
				Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1f, Random.Float( 0.96f, 1.05f ) );
			}
			return false;
		}

		if (Char.hit( this, enemy, 1f, false )) {
			//直击灵魂：命中即直接扣血（无视防御/护甲/格挡，不走常规近战 procs）
			int dmg = damageRoll();
			enemy.trueDamageFloat = true;
			try {
				enemy.damage( dmg, this );
			} finally {
				enemy.trueDamageFloat = false;
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( getClass() );
				GLog.n( Messages.capitalize( Messages.get( Char.class, "kill", name() ) ) );
			}
			return true;

		} else {
			if (visibleFight && enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
				Sample.INSTANCE.play( Assets.Sounds.MISS );
			}
			return false;
		}
	}

	//===================== 被动：地狱火焰（灼烧反噬） =====================

	@Override
	public void damage( int dmg, Object src ) {
		//BOSS 战助手：无敌（不受任何伤害，不被 BOSS 仇恨——alignment ALLY 本就不在 BOSS 索敌内）
		if (isAssistant()) return;

		//事件房：玩家介入联动（D14）
		if (eventRole > ROLE_NONE && src == Dungeon.hero) {
			DemonHumanEvent.onHeroAttack( findKnight(), this, this );
		}

		//带有灼烧的非 BOSS 敌人对自身的攻击伤害 -50%（普通攻击/技能伤害；灼烧 dot 本身不算"攻击"）
		if (dmg > 0 && src instanceof Char
				&& !Char.hasProp( (Char) src, Property.BOSS )
				&& ((Char) src).buff( Burning.class ) != null) {
			dmg = Math.max( 1, Math.round( dmg * 0.5f ) );
		}
		super.damage( dmg, src );
	}

	/** 火焰伤害源：命中飘字按火焰图标显示（Char.damage 内有对应 instanceof 分支）。 */
	public static class Hellfire { }

	//===================== 行动：地狱火焰 / 回血 / 灵魂摄取 =====================

	private int soulDrainCD = 5;
	private int soulStock = 0; // 灵魂摄取获得的临时生命（持续到战斗结束）

	/** 地狱火焰被动失效剩余回合（2026-11-05：受到冰冻效果时失效 10 回合）。 */
	private int hellfireDisabled = 0;

	private static final int SOUL_DRAIN_CD = 10;
	private static final int HELLFIRE_DISABLE_TURNS = 10;

	private static final String HELLFIRE_DISABLED = "hellfire_disabled";

	@Override
	protected boolean act() {
		//BOSS 战助手态：站桩 + 帮助1/帮助2（帮助3~5 在 DemonAssistMemory / DemonBoon）
		if (isAssistant()) {
			assistantAct();
			spend( TICK );
			return true;
		}

		//事件编排：对话触发 / 胜负结算
		if (eventRole > ROLE_NONE) {
			BraveKnight knight = findKnight();
			if (eventRole == ROLE_DUEL && !introShown && knight != null) {
				DemonHumanEvent.tryTriggerIntro( knight, this );
			}
			DemonHumanEvent.checkOutcome( knight, this );
		}

		//【2026-11-05 修复「没开门就互斗」】对峙期硬站桩：
		//对峙拦截此前只挡了 chooseEnemy（ Mob.beckon 会把 PASSIVE 拉成 WANDERING —— 玩家在门外
		//扔炸弹/触发陷阱都会 beckon 半径内怪），游走后地狱火焰烧到骑士即引发提前互斗。
		//现在对峙期每回合强制回 PASSIVE 并跳过一切行动（火焰/回血/摄取/状态机），duelBegun 前
		//任何外部唤醒都无法让它动手；duelBegun=true 必然源于玩家进房对话或攻击（门已开）。
		if (eventRole == ROLE_DUEL && !duelBegun) {
			state = PASSIVE;
			spend( TICK );
			return true;
		}
		//对话/介入后决斗正式开始：从 PASSIVE 唤醒
		if (duelBegun && state == PASSIVE) {
			state = HUNTING;
		}

		//【2026-11-05 新增】地狱火焰被动：受到冰冻效果时失效 10 回合（冰冻期间重复受冻会刷新计时）
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class ) != null) {
			hellfireDisabled = HELLFIRE_DISABLE_TURNS;
		} else if (hellfireDisabled > 0) {
			hellfireDisabled--;
		}

		hellfireTick();
		regenTick();

		if (soulDrainCD > 0) soulDrainCD--;
		if (soulDrainCD <= 0 && trySoulDrain()) {
			soulDrainCD = SOUL_DRAIN_CD;
			spend( TICK );
			return true;
		}
		return super.act();
	}

	/** 地狱火焰：每回合燃烧自身 3×3，对范围内所有敌对单位 3~9 火焰伤害 + 灼烧 5 回合。 */
	private void hellfireTick() {
		//受到冰冻效果时被动失效 10 回合（2026-11-05 用户口径）
		if (hellfireDisabled > 0) {
			return;
		}
		for (int n : PathFinder.NEIGHBOURS9) {
			int cell = pos + n;
			if (cell == pos) continue; // 火焰主人自身豁免
			Char ch = Actor.findChar( cell );
			if (ch != null && ch.isAlive() && ch.alignment != alignment) {
				int dmg = Random.NormalIntRange( 3, 9 );
				ch.damage( dmg, new Hellfire() );
				Buff.affect( ch, Burning.class ).reignite( ch, 5f );

				if (ch == Dungeon.hero && !ch.isAlive()) {
					Dungeon.fail( getClass() );
					GLog.n( Messages.capitalize( Messages.get( Char.class, "kill", name() ) ) );
				}
			}
		}
	}

	/** 每回合恢复 5% 最大生命值（摄取的临时生命同样参与恢复上限）。 */
	private void regenTick() {
		if (HP <= 0) return;
		int cap = HT + soulStock;
		if (HP < cap) {
			int heal = Math.max( 1, Math.round( HT * 0.05f ) );
			HP = Math.min( cap, HP + heal );
			if (sprite.visible) {
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
	}

	/**
	 * 灵魂摄取：返回 true 表示本次成功施放（进入冷却）。
	 * 分裂体没有该技能。
	 */
	private boolean trySoulDrain() {
		if (spawned) return false;

		Char t = enemy;
		if (t == null || !t.isAlive() || t.alignment == alignment) return false;
		if (!Dungeon.level.adjacent( pos, t.pos )) return false; // 近身摄取

		if (t instanceof Hero) {
			//摄取玩家灵魂：自身 1 范围创造玩家镜像
			ArrayList<Integer> cells = new ArrayList<>();
			for (int n : PathFinder.NEIGHBOURS8) {
				int cell = pos + n;
				if (Dungeon.level.passable[ cell ] && Actor.findChar( cell ) == null) {
					cells.add( cell );
				}
			}
			if (cells.isEmpty()) return false; // 无落位空间则本回合不施放

			DemonPlayerMirror mirror = new DemonPlayerMirror();
			mirror.pos = Random.element( cells );
			GameScene.add( mirror );
			Dungeon.level.occupyCell( mirror );
			mirror.duplicate( (Hero) t );

			if (sprite.visible || t.sprite.visible) {
				sprite.emitter().burst( Speck.factory( Speck.BONE ) , 6 );
				t.sprite.emitter().burst( Speck.factory( Speck.SCREAM ), 6 );
				GLog.w( Messages.get( this, "soul_drain_hero" ) );
			}
			return true;

		} else if (!Char.hasProp( t, Property.BOSS )) {
			//摄取其 35% 最大生命值加到自己身上（实际吸取以目标当前血量为上限）
			int drain = Math.min( t.HP, Math.max( 1, Math.round( t.HT * 0.35f ) ) );
			t.trueDamageFloat = true;
			try {
				t.damage( drain, this );
			} finally {
				t.trueDamageFloat = false;
			}

			soulStock += drain;
			HP = Math.min( HT + soulStock, HP + drain );

			if (sprite.visible || t.sprite.visible) {
				t.sprite.emitter().burst( Speck.factory( Speck.BONE ), 8 );
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( drain ), FloatingText.HEALING );
			}
			return true;
		}
		return false; // BOSS 不可摄取
	}

	//===================== 特性：分裂复活 =====================

	private boolean spawned = false;   // 是否为分裂体（无灵魂摄取）
	private int partnerID = -1;        // 伙伴 id（两个分裂体互绑）
	private boolean downed = false;    // 倒地待复活

	private static final String SPAWNED   = "spawned";
	private static final String PARTNER_ID= "partner_id";
	private static final String DOWNED    = "downed";
	private static final String SOUL_STOCK= "soul_stock";
	private static final String DRAIN_CD  = "soul_drain_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SPAWNED, spawned );
		bundle.put( PARTNER_ID, partnerID );
		bundle.put( DOWNED, downed );
		bundle.put( SOUL_STOCK, soulStock );
		bundle.put( DRAIN_CD, soulDrainCD );
		bundle.put( HELLFIRE_DISABLED, hellfireDisabled );
		bundle.put( EVENT_ROLE, eventRole );
		bundle.put( INTRO_SHOWN, introShown );
		bundle.put( DUEL_BEGUN, duelBegun );
		bundle.put( ASSISTANT_CONVERTED, assistantConverted );
		int[] b = { boundsLeft, boundsTop, boundsRight, boundsBottom };
		bundle.put( BOUNDS, b );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		spawned = bundle.getBoolean( SPAWNED );
		partnerID = bundle.getInt( PARTNER_ID );
		downed = bundle.getBoolean( DOWNED );
		soulStock = bundle.getInt( SOUL_STOCK );
		soulDrainCD = bundle.getInt( DRAIN_CD );
		hellfireDisabled = bundle.getInt( HELLFIRE_DISABLED );
		eventRole = bundle.getInt( EVENT_ROLE );
		introShown = bundle.getBoolean( INTRO_SHOWN );
		duelBegun = bundle.getBoolean( DUEL_BEGUN );
		assistantConverted = bundle.getBoolean( ASSISTANT_CONVERTED );
		if (bundle.contains( BOUNDS )) {
			int[] b = bundle.getIntArray( BOUNDS );
			if (b != null && b.length == 4) {
				boundsLeft = b[0]; boundsTop = b[1]; boundsRight = b[2]; boundsBottom = b[3];
			}
		}
	}

	@Override
	public void die( Object cause ) {
		//BOSS 战助手：无敌且不参与分裂复活（直接消亡即可）
		if (isAssistant()) {
			super.die( cause );
			return;
		}

		if (cause != Chasm.class && cause != DemonReviveLink.class && !Dungeon.level.pit[ pos ]) {
			if (!spawned) {
				//本体死亡 → 相邻空格分裂成 2 个小恶魔
				//2026-11-11 加固：die() 跑在击杀方（英雄攻击动画回调/炸弹/宠物）的结算栈里，
				//分裂要 new 子怪 + GameScene.add + Pushing 补间。任何异常都会沿渲染线程
				//CharSprite.onComplete 冒泡，撕掉击杀方动作收尾 → 英雄停在 ready=false 整局冻结，
				//或渲染线程闪退（同绿蟑螂 2026-11-11 条目口径）。分裂异常一律吞掉并记录，
				//死亡本身照常完成。
				try {
					ArrayList<Integer> cells = new ArrayList<>();
					for (int n : PathFinder.NEIGHBOURS8) {
						int cell = pos + n;
						if (Dungeon.level.passable[ cell ]
								&& Actor.findChar( cell ) == null
								&& !Dungeon.level.pit[ cell ]) {
							cells.add( cell );
						}
					}
					int count = Math.min( 2, cells.size() );
					DemonImp first = null;
					for (int i = 0; i < count; i++) {
						DemonImp child = new DemonImp();
						child.spawned = true;
						child.HP = child.HT = 75;
						child.pos = cells.get( i );
						child.state = child.WANDERING;
						//事件房口径：分裂体继承本体的事件角色（否则胜负判定会漏算分裂体）
						child.eventRole = eventRole;
						child.duelBegun = duelBegun;
						child.introShown = true;
						if (first != null) {
							child.partnerID = first.id();
						}
						//2026-11-13 与绿蟑螂加固口径统一：die() 跑在击杀方结算栈里，
						//分裂体延迟 1 回合首次行动（落地贴图/占格即时），避免当拍行动
						//打断击杀方动作收尾。WANDERING 落地，回合后正常索敌。
						GameScene.add( child, 1f );
						Dungeon.level.occupyCell( child );
						SummonTags.markSummoned( child );
						if (first == null) {
							first = child;
						} else {
							first.partnerID = child.id();
						}
						if (sprite.visible || child.sprite.visible) {
							Actor.add( new Pushing( child, pos, child.pos ) );
						}
					}
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
					com.watabou.utils.DeviceCompat.log( "Mob", "DEMON IMP split failed: " + t );
				}
				super.die( cause );
				return;
			} else {
				//分裂体死亡：伙伴还活着（非同时死亡）→ 倒地，2 回合后满血原地复活
				//【2026-11-05 用户口径】分裂体被控制（麻痹/眩晕）时死亡 → 不再复活，直接真死
				//2026-11-08 玩家口径：只判麻痹/眩晕漏了其它控制，被魅惑/催眠/恐惧/定身/冰住的照样复活
				if (controlledAtDeath()) {
					super.die( cause );
					return;
				}
				DemonImp partner = findPartner();
				if (partner != null && partner.isAlive() && !partner.downed) {
					downed = true;
					Actor.remove( this );
					Dungeon.level.mobs.remove( this );
					Buff.append( partner, DemonReviveLink.class ).set( 2, this );
					return;
				}
			}
		}
		super.die( cause );
	}

	/** 死亡瞬间是否处于被控制状态（被控制的恶魔不许复活）。
	 *  魅惑靠阵营判断（Charm 会把 alignment 改成英雄方），其余按 buff 判。 */
	private boolean controlledAtDeath(){
		return alignment != Alignment.ENEMY
				|| buff( Paralysis.class ) != null
				|| buff( Vertigo.class ) != null
				|| buff( Charm.class ) != null
				|| buff( Sleep.class ) != null          //MagicalSleep 继承自它
				|| buff( Terror.class ) != null
				|| buff( Daze.class ) != null
				|| buff( Frost.class ) != null
				|| buff( Roots.class ) != null;
	}

	@Override
	public boolean isAlive() {
		return super.isAlive() || downed;
	}

	@Override
	public boolean isActive() {
		return !downed && super.isAlive();
	}

	@Override
	protected synchronized void onRemove() {
		if (downed) {
			//倒地期间仅保留核心状态，其余 buff 清除（参照矮人尸群）
			for (Buff buff : buffs()) {
				if (buff instanceof DemonReviveLink) {
					//不移除，复活计时继续
				} else {
					buff.detach();
				}
			}
		} else {
			super.onRemove();
		}
	}

	/** 找到另一个活着的分裂体伙伴（倒地的不算）。 */
	private DemonImp findPartner() {
		if (partnerID == -1) return null;
		for (Char ch : Actor.chars()) {
			if (ch != this && ch instanceof DemonImp
					&& ch.id() == partnerID
					&& ch.alignment == alignment
					&& !((DemonImp) ch).downed) {
				return (DemonImp) ch;
			}
		}
		return null;
	}

	/** 玩家离开楼层 / 战斗彻底结束时清理倒地残留（由事件房/清场逻辑调用）。 */
	public static void clearAllDowned() {
		ArrayList<DemonImp> leftovers = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch instanceof DemonImp && ((DemonImp) ch).downed) {
				leftovers.add( (DemonImp) ch );
			}
		}
		for (DemonImp d : leftovers) {
			d.downed = false;
			d.die( DemonReviveLink.class );
		}
	}

	/**
	 * 倒地复活计时（挂在活着的伙伴身上）：2 回合后满血原地复活。
	 * 伙伴死亡时转移或宣告真死（同时死亡口径）。
	 */
	public static class DemonReviveLink extends Buff {

		private DemonImp demon;
		private int turnsToRevive;

		private static final String DEMON = "demon";
		private static final String LEFT  = "left";

		@Override
		public boolean act() {
			if (demon == null || !demon.downed || demon.alignment != target.alignment) {
				detach();
				return true;
			}

			turnsToRevive--;
			if (turnsToRevive <= 0) {
				//复活：原格被占则退而求其次找邻格
				if (Actor.findChar( demon.pos ) != null) {
					ArrayList<Integer> candidates = new ArrayList<>();
					for (int n : PathFinder.NEIGHBOURS8) {
						int cell = demon.pos + n;
						if (Dungeon.level.passable[ cell ] && Actor.findChar( cell ) == null) {
							candidates.add( cell );
						}
					}
					if (candidates.isEmpty()) {
						spend( TICK );
						return true; //暂无空位，继续等待
					}
					demon.pos = Random.element( candidates );
				}

				demon.HP = demon.HT; //满血复活
				demon.downed = false;
				demon.soulStock = 0;
				Actor.add( demon );
				demon.timeToNow();
				Dungeon.level.mobs.add( demon );
				Dungeon.level.occupyCell( demon );
				demon.sprite.idle();
				demon.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( demon.HT ), FloatingText.HEALING );
				if (demon.enemy != null && demon.enemy.alignment == demon.alignment) {
					demon.enemy = null;
				}
				super.detach();
				return true;
			}

			spend( TICK );
			return true;
		}

		public void set( int turns, DemonImp demon ) {
			this.demon = demon;
			turnsToRevive = turns;
		}

		@Override
		public void fx( boolean on ) {
			if (on && demon != null && demon.sprite == null) {
				GameScene.addSprite( demon );
			}
		}

		@Override
		public void detach() {
			super.detach();
			//伙伴（宿主）死亡：另一个分裂体若还活着则转移计时，否则真死（同时死亡）
			if (demon != null && demon.downed) {
				DemonImp other = demon.findPartner();
				if (other != null && other.isAlive() && !other.downed) {
					attachTo( other );
					demon.timeToNow();
				} else {
					demon.downed = false;
					demon.die( this );
				}
			}
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DEMON, demon );
			bundle.put( LEFT, turnsToRevive );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			demon = (DemonImp) bundle.get( DEMON );
			turnsToRevive = bundle.getInt( LEFT );
		}
	}
}
