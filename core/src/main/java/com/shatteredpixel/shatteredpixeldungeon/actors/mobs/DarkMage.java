/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增怪物：黑暗法师（DarkMage）
 * 26~29 层 15% 稀有补位；20~24 层 1.5%（同层至多 1 只）。
 *
 * 属性：HP180 / 远程 12~32 魔法 / 近战 80% / DR 0~20 / 魔抗 7~10 / 命中 50 / 闪避 20 / EXP15。
 * 黑暗护盾：抵挡远程与陷阱（伤害+状态），次数 1 / 词条挑战 2 / 困难词条 3，不恢复。
 * 困难词条：护盾尚存时被近战武器致死 → 消耗全部护盾、8 格内敌人击退 2 格 + 失明 2 + 虚弱 4，
 *           自身血量置 1 并获得 25% 最大生命护盾（每局一次）。
 * 被动：每 3 次攻击后第 4 次强化——远程：主弹+左右 2 枚 35% 黑暗法球（均失明 3）；
 *       近战：击退 3 格（可坠崖），撞墙则眩晕 1 + 10% 最大生命真实伤害。
 * 技能·锁链拉扯：标记玩家（残废 2 回合）→ 下回合在玩家 5 格内选格连上锁链 → 再下回合拖拽。
 *   选格优先级：悬崖 > 负面气体 > 友军附近 > 远离自己；施法期间自身受到伤害减半。
 *   无视野/被控制/玩家喝净化药剂/玩家发生位移时打断；初始冷却 0、冷却 8。
 * 技能·黑暗降临：视野内敌人失明 6 回合；瞬移到距最近敌人尽量远的可通行格（自身 4 格内）；
 *   视野内召唤物受 30 点魔法伤害；困难词条额外施加法术标记 5 回合；初始冷却 7、冷却 15。
 * 掉落：每局首杀 25% 随机卷轴 + 25% 随机药水，之后各自减半。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkMageSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkMageSprite.Spell;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class DarkMage extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	/** 远程射程 */
	private static final int RANGE = 7;
	private static final float TIME_TO_ZAP = 1f;

	private static final int RANGED_MIN = 12;
	private static final int RANGED_MAX = 32;
	/** 近战伤害系数（攻击力的 80%） */
	private static final float MELEE_MULT = 0.8f;
	/** 强化攻击额外法球系数 */
	private static final float EXTRA_BOLT_MULT = 0.35f;
	/** 每 3 次攻击后，第 4 次强化 */
	private static final int EMPOWER_CYCLE = 4;

	private static final int MAGIC_RESIST_MIN = 7;
	private static final int MAGIC_RESIST_MAX = 10;

	private static final int CHAIN_CD = 8;
	private static final int CHAIN_RANGE = 5;
	private static final int DESCENT_INITIAL_CD = 7;
	private static final int DESCENT_CD = 15;
	private static final int DESCENT_RANGE = 4;
	private static final int STEAL_CD = 13;
	private static final float STEAL_DURATION = 8f;
	private static final int SUMMON_DAMAGE = 30;

	/** 每局首杀标记 / 困难词条自救（全局每局一次） */
	private static boolean firstKillDone = false;
	private static boolean hardRescueUsed = false;

	/** 已完成的攻击次数 */
	private int attackCount = 0;
	/** 本次远程攻击是否为强化攻击（瞬态，供精灵发额外弹道） */
	private transient boolean pendingEmpowered = false;
	/** 本次近战是否为强化攻击（瞬态） */
	private transient boolean pendingMeleeEmpowered = false;

	/** 黑暗护盾是否已发放（防止耗尽后重新武装） */
	private boolean shieldGranted = false;
	/** 困难词条自救是否已由本实例使用 */
	private boolean hardRescueDone = false;

	/** 锁链拉扯：0 空闲 / 1 已标记 / 2 已选格连链 / 3 本回合拖拽 */
	private int chainPhase = 0;
	private int chainCell = -1;
	private int chainCd = 0;

	/** 黑暗降临冷却 */
	private int descentCd = DESCENT_INITIAL_CD;

	/** 吸取护盾（困难词条）：0 空闲 / 1 已施法（下回合执行） */
	private int stealPhase = 0;
	//初始冷却 1 回合：冷却在 act 开头先递减，初值写 2 才等于「首回合先做别的，下一回合起手吸盾」
	private int stealCd = 2;

	{
		spriteClass = DarkMageSprite.class;

		HP = HT = 180;
		defenseSkill = 20;  //闪避

		EXP = 15;
		maxLvl = 30;

		lootChance = 0f;
	}

	public static void resetRunState() {
		firstKillDone = false;
		hardRescueUsed = false;
	}

	//*************************** 数值 ***************************

	@Override
	public int damageRoll() {
		return Math.max( 1, Math.round( Random.NormalIntRange( RANGED_MIN, RANGED_MAX ) * MELEE_MULT ) );
	}

	protected int rangedDamageRoll() {
		return Random.NormalIntRange( RANGED_MIN, RANGED_MAX );
	}

	@Override
	public int attackSkill( Char target ) {
		return 50;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 20 );
	}

	//*************************** 攻击 ***************************

	/** 下一次攻击是否为强化攻击 */
	public boolean isNextEmpowered() {
		return (attackCount + 1) % EMPOWER_CYCLE == 0;
	}

	public boolean isPendingEmpowered() {
		return pendingEmpowered;
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack( enemy )) return true;
		return Dungeon.level.distance( pos, enemy.pos ) <= RANGE
				&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
			pendingMeleeEmpowered = isNextEmpowered();
			pendingEmpowered = false;
			return super.doAttack( enemy );
		}

		pendingEmpowered = isNextEmpowered();

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap( enemy.pos );
			return false;
		} else {
			zap();
			return true;
		}
	}

	protected void zap() {
		spend( TIME_TO_ZAP );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) {
			pendingEmpowered = false;
			return;
		}

		boolean empowered = pendingEmpowered;

		if (hit( this, enemy, 1f, true )) {
			int dmg = rangedDamageRoll();
			enemy.damage( dmg, new Warlock.DarkBolt() );

			if (empowered && enemy.isAlive()) {
				Buff.affect( enemy, Blindness.class, 3f );
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( Messages.get( this, "kill_ranged" ) );
			}
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}

		if (empowered) {
			for (int i = 0; i < 2; i++) {
				if (!enemy.isAlive()) break;
				if (hit( this, enemy, 1f, true )) {
					int extra = Math.round( rangedDamageRoll() * EXTRA_BOLT_MULT );
					enemy.damage( extra, new Warlock.DarkBolt() );
					if (enemy.isAlive()) {
						Buff.affect( enemy, Blindness.class, 3f );
					}
					if (enemy == Dungeon.hero && !enemy.isAlive()) {
						Dungeon.fail( this );
						GLog.n( Messages.get( this, "kill_ranged" ) );
					}
				}
			}
		}

		pendingEmpowered = false;
		attackCount++;
	}

	public void onZapComplete() {
		zap();
		next();
	}

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean hit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		boolean empowered = pendingMeleeEmpowered;
		pendingMeleeEmpowered = false;
		attackCount++;

		if (hit && empowered && enemy.isAlive()) {
			knockback( enemy, 3, true );
		}
		return hit;
	}

	//*************************** 黑暗护盾 ***************************

	private int shieldCharges() {
		if (BossAffixFuncs.harderAffixChallenge()) return 3;
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) return 2;
		return 1;
	}

	private DarkShieldBuff shield() {
		return buff( DarkShieldBuff.class );
	}

	private boolean hasShield() {
		DarkShieldBuff b = shield();
		return b != null && b.hasCharges();
	}

	/** 陷阱状态类效果拦截（Trap.trigger 调用；整陷阱效果被抵挡）。 */
	public boolean blockTrapWithDarkShield() {
		DarkShieldBuff b = shield();
		if (b != null && b.blockAndConsume()) {
			showSpell( Spell.BLOCK, pos );
			if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "shield_block" ) );
			return true;
		}
		return false;
	}

	private boolean isShieldBlockable( Object src ) {
		if (src == null) return false;
		if (src instanceof Wand
				|| src instanceof Trap
				|| src instanceof ExplosiveTrap.TrapBomb
				|| src instanceof MissileWeapon
				|| src instanceof Scorpio
				|| isRangedMagicBolt( src )) {
			return true;
		}
		//英雄投掷/弓射：伤害源是英雄本人（Hero.shoot → Char.attack），按投掷物/弓判定（同弹射物护甲口径）
		if (src instanceof Hero) {
			Hero h = (Hero) src;
			if (h.belongings == null) return false;
			if (h.belongings.thrownWeapon != null) return true;
			KindOfWeapon w = h.belongings.weapon();
			return w instanceof MissileWeapon || w instanceof SpiritBow;
		}
		//其它怪物的非相邻攻击＝远程弹道（同弹射物护甲口径）
		return src instanceof Mob && Dungeon.level != null
				&& !Dungeon.level.adjacent( ((Mob) src).pos, pos );
	}

	private static boolean isRangedMagicBolt( Object src ) {
		return src instanceof Warlock.DarkBolt
				|| src instanceof Shaman.EarthenBolt
				|| src instanceof DM100.LightningBolt
				|| src instanceof CrystalWisp.LightBeam
				|| src instanceof Eye.DeathGaze
				|| src instanceof YogFist.BrightFist.LightBeam
				|| src instanceof YogFist.DarkFist.DarkBolt
				|| src instanceof AcidZombie.AcidSpit;
	}

	@Override
	public void damage( int dmg, Object src ) {

		//困难词条·致死自救：护盾尚存时被近战武器将要致死（每局一次）
		if (dmg > 0 && !trueDamageFloat
				&& BossAffixFuncs.harderAffixChallenge()
				&& !hardRescueUsed && !hardRescueDone
				&& hasShield() && dmg >= HP
				&& src == Dungeon.hero && !isShieldBlockable( src )) {
			hardRescueDone = true;
			hardRescueUsed = true;
			triggerHardRescue();
			return;
		}

		//黑暗护盾：抵挡远程/陷阱伤害（与亡灵术士黑暗屏障同口径）
		if (dmg > 0 && hasShield() && isShieldBlockable( src )) {
			DarkShieldBuff b = shield();
			if (b != null && b.blockAndConsume()) {
				showSpell( Spell.BLOCK, pos );
				if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "shield_block" ) );
				return;
			}
		}

		//魔抗：每次魔法伤害减免 7~10
		if (dmg > 0 && !trueDamageFloat && src != null
				&& AntiMagic.RESISTS.contains( src.getClass() )) {
			dmg = Math.max( 0, dmg - Random.NormalIntRange( MAGIC_RESIST_MIN, MAGIC_RESIST_MAX ) );
			if (dmg == 0) {
				if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, defenseVerb() );
				return;
			}
		}

		//锁链拉扯施法期间：受到伤害减半
		if (dmg > 0 && chainPhase > 0) {
			dmg = Math.max( 1, Math.round( dmg * 0.5f ) );
		}

		super.damage( dmg, src );
	}

	/** 困难词条自救：耗尽护盾 → 击退周围敌人 → 血量置 1 → 25% 最大生命护盾。 */
	private void triggerHardRescue() {
		showSpell( Spell.RESCUE, pos );
		DarkShieldBuff b = shield();
		if (b != null) {
			while (b.hasCharges() && b.blockAndConsume()) {
				//耗尽全部护盾
			}
		}

		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ALLY) continue;
			if (Dungeon.level.distance( pos, ch.pos ) > 1) continue;
			knockback( ch, 2, false );
			if (ch.isAlive()) {
				Buff.affect( ch, Blindness.class, 2f );
				Buff.affect( ch, Weakness.class, 4f );
			}
		}

		HP = 1;
		Buff.affect( this, Barrier.class ).setShield( Math.round( HT * 0.25f ) );

		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "hard_rescue" ) );
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "hard_rescue_log" ) );
		}
	}

	//*************************** 击退 ***************************

	/**
	 * 沿自身→目标方向击退。
	 * @param canFall 撞到悬崖时是否坠崖（英雄且非飞行时；否则停在崖前）
	 * @param crash   被墙/单位挡住时是否眩晕 + 真实伤害
	 */
	private void knockback( Char target, int cells, boolean crash ) {
		if (target == null || target.rooted || !target.isAlive()) return;

		int w = Dungeon.level.width();
		int dx = Integer.compare( target.pos % w, pos % w );
		int dy = Integer.compare( target.pos / w, pos / w );
		if (dx == 0 && dy == 0) return;

		int cur = target.pos;
		boolean wall = false;

		for (int i = 0; i < cells; i++) {
			int next = cur + dy * w + dx;
			if (next < 0 || next >= Dungeon.level.length() || !Dungeon.level.insideMap( next )) {
				wall = true;
				break;
			}
			if (Dungeon.level.pit[next]) {
				if (target == Dungeon.hero && !target.flying) {
					Chasm.heroFall( next );
					return;
				}
				//飞行状态：允许悬停到崖格
				if (target != Dungeon.hero) {
					wall = true;
					break;
				}
			} else if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]
					|| Actor.findChar( next ) != null) {
				wall = true;
				break;
			}
			cur = next;
		}

		if (cur != target.pos) {
			ScrollOfTeleportation.appear( target, cur );
		}

		if (wall && crash && target.isAlive()) {
			if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.WARNING, Messages.get( this, "wall_crash" ) );
			}
			Buff.prolong( target, Paralysis.class, 1f );

			int dmg = Math.max( 1, Math.round( target.HT * 0.10f ) );
			target.trueDamageFloat = true;
			try {
				target.damage( dmg, this );
			} finally {
				target.trueDamageFloat = false;
			}

			if (target == Dungeon.hero && !target.isAlive()) {
				Dungeon.fail( this );
			}
		}
	}

	//*************************** 行动 ***************************

	@Override
	protected boolean act() {
		if (!shieldGranted) {
			shieldGranted = true;
			Buff.affect( this, DarkShieldBuff.class ).armTemp( shieldCharges() );
		}

		//沉默（2026-12-01）：锁链/吸取/黑暗降临属于主动技能；预警中的施法立即作废，冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			if (stealPhase > 0) cancelSteal(false);
			if (chainPhase > 0) cancelChain(false);
		}

		//吸取护盾推进：施法回合结束，下一回合才真正吸取（期间可被打断）
		if (stealPhase > 0) {
			if (!stealValid()) {
				cancelSteal( true );
			} else {
				executeSteal();
				spend( TICK );
				return true;
			}
		}

		//锁链推进
		if (chainPhase > 0) {
			if (!chainValid()) {
				cancelChain( true );
			} else if (chainPhase == 1) {
				chainCell = chooseChainCell();
				if (chainCell == -1) {
					cancelChain( true );
				} else {
					showSpell( Spell.CHAIN, Dungeon.hero.pos );
					showChains();
					chainPhase = 2;
					spend( TICK );
					return true;
				}
			} else if (chainPhase == 2) {
				chainPhase = 0;
				showSpell( Spell.PULL, Dungeon.hero.pos );
				dragHero();
				chainCd = CHAIN_CD;
				spend( TICK );
				return true;
			}
		}

		if (paralysed <= 0 && !silenced) {
			if (chainCd > 0) chainCd--;
			if (descentCd > 0) descentCd--;
			if (stealCd > 0) stealCd--;
		}

		//困难词条：优先吸取玩家护盾，之后才轮到锁链/黑暗降临
		if (stealCd <= 0 && paralysed <= 0 && !silenced
				&& BossAffixFuncs.harderAffixChallenge() && canStartSteal()) {
			startSteal();
			spend( TICK );
			return true;
		}

		if (chainPhase == 0 && chainCd <= 0 && paralysed <= 0 && !silenced && canStartChain()) {
			startChain();
			spend( TICK );
			return true;
		}

		if (descentCd <= 0 && paralysed <= 0 && !silenced && canCastDescent()) {
			castDescent();
			return true;
		}

		return super.act();
	}

	//*************************** 锁链拉扯 ***************************

	/** 自身视野（Char.act 每回合维护；读档后首个回合可能尚未计算，null 视为看不见）。 */
	private boolean sees( int cell ) {
		return fieldOfView != null && cell >= 0 && cell < fieldOfView.length && fieldOfView[cell];
	}

	private boolean canStartChain() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.isAlive() && enemy == hero
				&& sees( hero.pos ) && hero.invisible <= 0
				&& !chainBusyElsewhere();
	}

	/** 已有其他黑暗法师正在施放/拖拽锁链 → 等待其拉扯结束再放（避免多法师同时锁同一目标）。 */
	private boolean chainBusyElsewhere() {
		if (Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m != this && m instanceof DarkMage && m.isAlive()
					&& ((DarkMage) m).chainPhase > 0) {
				return true;
			}
		}
		return false;
	}

	private void showSpell( Spell spell, int cell ) {
		if (sprite instanceof DarkMageSprite && sprite.visible) {
			((DarkMageSprite) sprite).castAt( spell, cell );
		}
	}

	private void startChain() {
		Hero hero = Dungeon.hero;
		chainPhase = 1;
		Buff.affect( hero, Cripple.class, 2f );

		showSpell( Spell.MARK, hero.pos );
		if (Dungeon.level.heroFOV[pos]) {
			GLog.w( Messages.get( this, "chain_mark" ) );
		}
	}

	private boolean chainValid() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !hero.isAlive()) return false;
		if (enemy != hero) return false;
		if (paralysed > 0) return false;
		if (!sees( hero.pos )) return false;
		return true;
	}

	/** 玩家 5 格内选格：悬崖 > 负面气体 > 友军附近 > 远离自己；同级取离自身更远者。 */
	private int chooseChainCell() {
		Hero hero = Dungeon.hero;
		int best = -1;
		int bestCat = 99;
		int bestDist = -1;

		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (!Dungeon.level.insideMap( cell )) continue;
			if (Dungeon.level.distance( hero.pos, cell ) > CHAIN_RANGE) continue;
			//特殊事件房（宝库/商店/祭坛等，常带锁门）不选：把玩家拖进去会锁在房里出不来（玩家口径 2026-10-31）
			if (inSpecialRoom( cell )) continue;

			boolean pit = Dungeon.level.pit[cell];
			if (!pit && (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
					|| Actor.findChar( cell ) != null)) {
				continue;
			}

			int cat;
			if (pit) {
				cat = 0;
			} else if (harmfulGas( cell )) {
				cat = 1;
			} else if (nearAlly( cell )) {
				cat = 2;
			} else {
				cat = 3;
			}

			int distToMe = Dungeon.level.distance( pos, cell );
			if (cat < bestCat || (cat == bestCat && distToMe > bestDist)) {
				best = cell;
				bestCat = cat;
				bestDist = distToMe;
			}
		}
		return best;
	}

	/** 该格是否属于特殊事件房（SpecialRoom，含宝库/商店/祭坛等）。非 RegularLevel（特殊关卡）不限制。 */
	private boolean inSpecialRoom( int cell ) {
		if (!(Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)) {
			return false;
		}
		com.watabou.utils.Point p = new com.watabou.utils.Point(
				cell % Dungeon.level.width(), cell / Dungeon.level.width() );
		for (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room r :
				((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) Dungeon.level).rooms()) {
			if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom
					&& r.inside( p )) {
				return true;
			}
		}
		return false;
	}

	private boolean harmfulGas( int cell ) {
		return Blob.volumeAt( cell, ToxicGas.class ) > 0
				|| Blob.volumeAt( cell, CorrosiveGas.class ) > 0
				|| Blob.volumeAt( cell, ConfusionGas.class ) > 0
				|| Blob.volumeAt( cell, ParalyticGas.class ) > 0;
	}

	private boolean nearAlly( int cell ) {
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = cell + n;
			if (c < 0 || c >= Dungeon.level.length() || !Dungeon.level.insideMap( c )) continue;
			Char ch = Actor.findChar( c );
			if (ch != null && ch != this && ch.isAlive() && ch.alignment == Alignment.ENEMY) {
				return true;
			}
		}
		return false;
	}

	private void showChains() {
		if (sprite != null && sprite.parent != null) {
			Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.CHAINS );
			sprite.parent.add( new Chains( Dungeon.hero.pos, chainCell, Effects.Type.ETHEREAL_CHAIN, null ) );
		}
	}

	private void dragHero() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || chainCell < 0) return;

		if (Dungeon.level.pit[chainCell] && !hero.flying) {
			Chasm.heroFall( chainCell );
			return;
		}

		ScrollOfTeleportation.appear( hero, chainCell );

		if (Dungeon.level.heroFOV[chainCell]) {
			Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.CHAINS );
			GLog.n( Messages.get( this, "chain_drag" ) );
		}
	}

	private void cancelChain( boolean cooldown ) {
		chainPhase = 0;
		chainCell = -1;
		if (cooldown) chainCd = CHAIN_CD;
	}

	@Override
	public void interruptChargingSkill() {
		//沉默瞬间：作废已进入预警的锁链/吸取（不重置冷却）
		if (stealPhase > 0) cancelSteal(false);
		if (chainPhase > 0) cancelChain(false);
	}

	/** 玩家使用净化药剂（PotionOfPurity）→ 打断所有正在施放锁链/吸取护盾的黑暗法师。 */
	public static void onPurityUsed() {
		if (Dungeon.level == null) return;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof DarkMage) {
				DarkMage dm = (DarkMage) m;
				if (dm.chainPhase > 0) dm.cancelChain( true );
				if (dm.stealPhase > 0) dm.cancelSteal( true );
			}
		}
	}

	/** 玩家发生位移（Displacement 统一事件）→ 打断锁链。 */
	public static void onHeroDisplaced() {
		onPurityUsed();
	}

	//*************************** 吸取护盾（困难词条） ***************************

	private boolean canStartSteal() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.isAlive() && enemy == hero
				&& sees( hero.pos ) && hero.invisible <= 0
				&& hero.shielding() > 0
				&& buff( StolenShield.class ) == null
				&& !stealBusyElsewhere();
	}

	/** 已有其他黑暗法师正在吸取护盾 → 等待，避免多法师抢同一份护盾。 */
	private boolean stealBusyElsewhere() {
		if (Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m != this && m instanceof DarkMage && m.isAlive()
					&& ((DarkMage) m).stealPhase > 0) {
				return true;
			}
		}
		return false;
	}

	private void startSteal() {
		Hero hero = Dungeon.hero;
		stealPhase = 1;

		showSpell( Spell.DRAIN_START, hero.pos );
		if (Dungeon.level.heroFOV[pos]) {
			GLog.w( Messages.get( this, "steal_mark" ) );
		}
	}

	/** 打断口径与锁链一致：失去视野 / 自身被硬控。 */
	private boolean stealValid() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return false;
		if (enemy != hero) return false;
		if (paralysed > 0) return false;
		return sees( hero.pos );
	}

	private void cancelSteal( boolean cooldown ) {
		stealPhase = 0;
		if (cooldown) stealCd = STEAL_CD;
	}

	/** 全部偷走：玩家护盾清零，法师获得等量护盾 8 回合，期满剩余转为自身最大生命。 */
	private void executeSteal() {
		Hero hero = Dungeon.hero;
		stealPhase = 0;
		stealCd = STEAL_CD;

		int amount = ShieldBuff.totalShielding( hero );
		if (amount > 0) {
			showSpell( Spell.DRAIN, hero.pos );
			ShieldBuff.burnShield( hero, amount );
			StolenShield stolen = Buff.append( this, StolenShield.class );
			stolen.start( amount, STEAL_DURATION );
		}

		if (Dungeon.level.heroFOV[pos]) {
			GLog.n( Messages.get( this, "steal_done" ) );
		}
	}

	/**
	 * 被吸走的护盾：8 回合后剩余部分转化为法师最大生命（当前血量不变）。
	 * detachesAtZero=false —— 护盾提前被打空也要待满 8 回合。
	 */
	public static class StolenShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
			detachesAtZero = false;
		}

		public void start( int shield, float turns ) {
			setShield( shield );
			spend( turns );
		}

		@Override
		public boolean act() {
			if (target instanceof DarkMage && target.isAlive() && shielding() > 0) {
				((DarkMage) target).showSpell( Spell.CONVERT, target.pos );
				((DarkMage) target).HT += shielding();
			}
			detach();
			return true;
		}
	}

	//*************************** 黑暗降临 ***************************

	private boolean canCastDescent() {
		return enemy != null && enemy.isAlive() && sees( enemy.pos );
	}

	private void castDescent() {
		descentCd = DESCENT_CD;

		boolean hard = BossAffixFuncs.harderAffixChallenge();

		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ALLY) continue;
			if (!sees( ch.pos )) continue;

			Buff.affect( ch, Blindness.class, 6f );
			if (hard) {
				Buff.affect( ch, MagicMark.class ).set( MagicMark.DURATION );
			}
			if (SummonTags.isSummoned( ch )) {
				ch.damage( SUMMON_DAMAGE, new Warlock.DarkBolt() );
			}
		}

		int dest = chooseDescentCell();
		if (dest != -1) {
			ScrollOfTeleportation.appear( this, dest );
		}

		if (sprite != null) {
			showSpell( Spell.DESCENT, pos );
			sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "descent" ) );
		}
		if (Dungeon.level.heroFOV[pos]) {
			GLog.w( Messages.get( this, "descent_log" ) );
		}

		spend( TICK );
	}

	/** 自身 4 格内可通行格中，取「到最近敌人的距离」最大者（尽量远）。 */
	private int chooseDescentCell() {
		int best = -1;
		int bestDist = -1;

		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (!Dungeon.level.insideMap( cell )) continue;
			if (Dungeon.level.distance( pos, cell ) > DESCENT_RANGE) continue;
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
					|| Dungeon.level.pit[cell] || Actor.findChar( cell ) != null) {
				continue;
			}

			int nearest = nearestEnemyDist( cell );
			if (nearest > bestDist) {
				best = cell;
				bestDist = nearest;
			}
		}
		return best;
	}

	private int nearestEnemyDist( int cell ) {
		int min = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.alignment != Alignment.ALLY) continue;
			min = Math.min( min, Dungeon.level.distance( cell, ch.pos ) );
		}
		return min == Integer.MAX_VALUE ? 0 : min;
	}

	//*************************** 掉落 ***************************

	@Override
	public void die( Object cause ) {
		super.die( cause );

		if (!Dungeon.level.insideMap( pos )) return;

		boolean first = !firstKillDone;
		firstKillDone = true;

		float chance = first ? 0.25f : 0.125f;

		if (Random.Float() < chance) {
			Item scroll = Generator.random( Generator.Category.SCROLL );
			if (scroll != null) Dungeon.level.drop( scroll, pos ).sprite.drop();
		}
		if (Random.Float() < chance) {
			Item potion = Generator.random( Generator.Category.POTION );
			if (potion != null) Dungeon.level.drop( potion, pos ).sprite.drop();
		}
	}

	//*************************** 存档 ***************************

	private static final String ATTACKS = "attacks";
	private static final String SHIELD_GRANTED = "shield_granted";
	private static final String HARD_RESCUE = "hard_rescue";
	private static final String CHAIN_PHASE = "chain_phase";
	private static final String CHAIN_CELL = "chain_cell";
	//存档键名与上方冷却常量重名会冲突，这里加 _KEY 后缀区分
	private static final String CHAIN_CD_KEY = "chain_cd";
	private static final String DESCENT_CD_KEY = "descent_cd";
	private static final String STEAL_PHASE = "steal_phase";
	private static final String STEAL_CD_KEY = "steal_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATTACKS, attackCount );
		bundle.put( SHIELD_GRANTED, shieldGranted );
		bundle.put( HARD_RESCUE, hardRescueDone );
		bundle.put( CHAIN_PHASE, chainPhase );
		bundle.put( CHAIN_CELL, chainCell );
		bundle.put( CHAIN_CD_KEY, chainCd );
		bundle.put( DESCENT_CD_KEY, descentCd );
		bundle.put( STEAL_PHASE, stealPhase );
		bundle.put( STEAL_CD_KEY, stealCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		attackCount = bundle.getInt( ATTACKS );
		shieldGranted = bundle.getBoolean( SHIELD_GRANTED );
		hardRescueDone = bundle.getBoolean( HARD_RESCUE );
		chainPhase = bundle.getInt( CHAIN_PHASE );
		chainCell = bundle.getInt( CHAIN_CELL );
		chainCd = bundle.getInt( CHAIN_CD_KEY );
		descentCd = bundle.getInt( DESCENT_CD_KEY );
		stealPhase = bundle.getInt( STEAL_PHASE );
		stealCd = bundle.getInt( STEAL_CD_KEY );
		pendingEmpowered = false;
		pendingMeleeEmpowered = false;
	}
}
