/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗战甲（DarkWarArmor）
 *
 * 属性：HP300 / 攻20~40 / 防6~25（困难词条固定40）/ 命中60 / 闪避30 / 经验10。
 * 免疫中毒伤害与中毒BUFF；近战普攻无视目标 35% 防御。
 *
 * 困难词条·黑暗外壳：词条挑战下表面附着外壳，普通词条可吸收 3 次物理伤害，
 * 困难词条 2 次；吸收总量在破壳后 6 回合内的下一次攻击一次性附加。
 *
 * 被动·暗影跃击：始终察觉自身 3 格内的敌人（穿墙、不察觉隐身）；当自身在目标视野外时
 * 标记目标位置，下回合扩展为 3×3，再下一回合跃到该区域，对 3×3 内敌人造成 40 物理伤害。
 * 每场战斗一次（脱战 1 回合后恢复）。
 *
 * 技能·黑暗降临：目标失明 2 回合 + 虚弱 2 回合；初始冷却 3，之后 12。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkWarArmorSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class DarkWarArmor extends Mob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	@Override
	public void advanceChessOpening(int turns) {
		darkCooldown = Math.max(0, darkCooldown - turns);
	}

	/** 近战普攻无视目标 35% 防御（按比例削减目标当次 DR）。 */
	public static final float ARMOR_PIERCE = 0.35f;

	private static final int DARK_INITIAL = 3;
	public static final int DARK_COOLDOWN = 12;
	private static final int DARK_RANGE = 3;

	private static final int LEAP_RANGE = 3;
	private static final int LEAP_DAMAGE = 40;
	private static final float SHELL_BONUS_TURNS = 6f;

	{
		spriteClass = DarkWarArmorSprite.class;

		HP = HT = 300;
		defenseSkill = 30; //闪避30
		EXP = 10;
		maxLvl = 30;

		immunities.add( Poison.class );

		//原文未指定掉落，保持无专属掉落
		lootChance = 0f;
	}

	private int darkCooldown = DARK_INITIAL;

	//暗影跃击：-1 = 无标记；1 = 单格标记；2 = 3×3 已扩展、待跳跃
	private int leapTarget = -1;
	private int leapStage = 0;
	private boolean leapUsed = false;
	private int outOfCombatTurns = 0;

	//黑暗外壳
	private boolean shellInitialized = false;
	private int shellHitsLeft = 0;
	private int shellAbsorbed = 0;
	private float shellBonusLeft = 0f;

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 20, 40 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 60;
	}

	@Override
	public int drRoll() {
		//困难词条挑战：防御力固定 40；普通模式 6~25
		if (BossAffixFuncs.harderAffixChallenge()) {
			return 40;
		}
		return Random.NormalIntRange( 6, 25 );
	}

	@Override
	public int[] displayDamageRange() {
		return new int[]{ 20, 40 };
	}

	@Override
	public int[] displayDefenseRange() {
		return BossAffixFuncs.harderAffixChallenge() ? new int[]{ 40, 40 } : new int[]{ 6, 25 };
	}

	//=========================== 黑暗外壳 ===========================

	private void ensureShell() {
		if (shellInitialized) {
			return;
		}
		shellInitialized = true;
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) {
			shellHitsLeft = BossAffixFuncs.harderAffixChallenge() ? 2 : 3;
		}
	}

	@Override
	public void damage( int dmg, Object src ) {
		ensureShell();

		if (dmg > 0 && shellHitsLeft > 0 && isHostilePhysical( src )) {
			shellHitsLeft--;
			shellAbsorbed += dmg;

			if (shellHitsLeft <= 0) {
				//破壳：开始计算 6 回合附加伤害窗口。
				//act() 在回合开始递减，这里 +1 抵消首次递减，保证 6 个完整行动回合内都能用。
				shellBonusLeft = SHELL_BONUS_TURNS + 1f;
				if (sprite != null) {
					sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shell_break" ) );
				}
			} else if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "shell_absorb", dmg ) );
			}

			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sampleShellBreak();
			}

			//本次物理伤害被外壳完全吸收。不再走 super.damage(0)：0 伤害会飘“0”并触发受击类结算；
			//仅保留“被打到会苏醒”这一必要副作用。
			if (state == SLEEPING) {
				state = WANDERING;
			}
			return;
		}

		super.damage( dmg, src );
	}

	/** 外壳只吸收「敌对来源」的物理伤害：友军/自身来源不吸收（飞道类无阵营，按物理处理）。 */
	private boolean isHostilePhysical( Object src ) {
		if (!MobAffixFuncs.isPhysicalSource( src )) {
			return false;
		}
		if (src instanceof Char) {
			Char c = (Char) src;
			return c != this && c.alignment != alignment;
		}
		return true;
	}

	private void sampleShellBreak() {
		Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
	}

	/**
	 * 破壳后的 6 回合内，下一次攻击一次性附加吸收值。
	 * 无论该次攻击是否命中，都消耗这次机会（原文“下次攻击”）。
	 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (shellBonusLeft > 0f && shellAbsorbed > 0) {
			int bonus = shellAbsorbed;
			shellAbsorbed = 0;
			shellBonusLeft = 0f;

			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "shell_bonus", bonus ) );
			}
			return super.attack( enemy, dmgMulti, dmgBonus + bonus, accMulti );
		}
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	//=========================== 每回合主逻辑 ===========================

	@Override
	protected boolean act() {
		ensureShell();

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//沉默（2026-12-01）：黑暗降临/暗影跃击属于主动技能；冷却停表，已标记待跃的跃击立即作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			cancelLeap();
		}

		if (paralysed > 0) {
			return super.act();
		}

		if (darkCooldown > 0 && !silenced) {
			darkCooldown--;
		}

		if (shellBonusLeft > 0f) {
			shellBonusLeft--;
			if (shellBonusLeft <= 0f) {
				shellAbsorbed = 0;
			}
		}

		boolean inCombat = state == HUNTING && enemy != null && enemy.isAlive();
		if (inCombat) {
			outOfCombatTurns = 0;
		} else {
			//「每场战斗一次」：需连续脱战 3 回合才恢复，避免目标短暂脱离视野就被重置
			outOfCombatTurns++;
			if (outOfCombatTurns >= 3) {
				leapUsed = false;
			}
		}

		//跃击进行中：标记 → 扩展 → 跳跃
		if (leapTarget != -1 && !leapUsed) {
			doLeapTurn();
			return true;
		}

		//被动察觉（穿墙 3 格；目标未看见自身）
		if (!silenced && !leapUsed && tryMarkTarget()) {
			spend( TICK );
			return true;
		}

		//技能·黑暗降临
		if (canCastDarkDescent()) {
			castDarkDescent();
			return true;
		}

		return super.act();
	}

	//=========================== 被动·暗影跃击 ===========================

	/** 尝试标记一个 3 格内、看不见自身且隐身等级为 0 的敌对目标。 */
	private boolean tryMarkTarget() {
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.alignment == alignment
					|| ch.alignment == Char.Alignment.NEUTRAL || ch.invisible > 0) {
				continue;
			}
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d > LEAP_RANGE) {
				continue;
			}
			//自身必须在目标视野外
			if (ch.fieldOfView != null && ch.fieldOfView.length > pos && ch.fieldOfView[pos]) {
				continue;
			}
			//目标必须在自身视野外（否则走正常索敌，不触发跃击）
			if (fieldOfView != null && fieldOfView.length > ch.pos && fieldOfView[ch.pos]) {
				continue;
			}
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}

		if (best == null) {
			return false;
		}

		leapTarget = best.pos;
		leapStage = 1;
		if (state == SLEEPING) {
			state = HUNTING;
		}
		if (best.sprite != null) {
			best.sprite.showStatus( CharSprite.WARNING, Messages.get( this, "leap_mark" ) );
		}
		CellEmitter.get( best.pos ).burst( Speck.factory( Speck.SMOKE ), 4 );
		return true;
	}

	private void doLeapTurn() {
		if (leapStage == 1) {
			//下回合：标记扩展为 3×3
			for (int cell : area( leapTarget, 1 )) {
				if (Dungeon.level.insideMap( cell ) && cell < Dungeon.level.heroFOV.length
						&& Dungeon.level.heroFOV[cell]) {
					CellEmitter.get( cell ).burst( Speck.factory( Speck.SMOKE ), 3 );
				}
			}
			leapStage = 2;
			spend( TICK );
			return;
		}

		int target = leapTarget;
		int landing = leapCellNear( target );
		if (landing == -1) {
			//标记位置已不可落：取消，不消耗“每场战斗一次”
			cancelLeap();
			spend( TICK );
			return;
		}

		//2026-11-29 统一位移拦截：被缠绕/束地时无法跳跃落点，取消本次跳跃（不消耗“每场战斗一次”）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			cancelLeap();
			spend( TICK );
			return;
		}

		int from = pos;
		if (sprite != null && (sprite.visible || Dungeon.level.heroFOV[landing])) {
			//跳跃补间期间不能立刻 move（会覆盖补间导致瞬移），落点与结算放进回调
			final int dest = landing;
			final int centerCell = target;
			sprite.jump( from, landing, 0.8f, 0.3f, new Callback() {
				@Override
				public void call() {
					move( dest, false );
					resolveLeapLanding( centerCell );
				}
			} );
		} else {
			move( landing, false );
			resolveLeapLanding( target );
		}

		leapUsed = true;
		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		leapTarget = -1;
		leapStage = 0;
		spend( TICK );
	}

	/** 目标 3×3 内离自身最近的可站立空格；中心被目标占用时取邻格。 */
	private int leapCellNear( int center ) {
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int cell : area( center, 1 )) {
			if (!canLandAt( cell )) {
				continue;
			}
			int d = Dungeon.level.distance( pos, cell );
			if (d < bestDist) {
				bestDist = d;
				best = cell;
			}
		}
		return best;
	}

	private boolean canLandAt( int cell ) {
		return cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.insideMap( cell )
				&& !Dungeon.level.solid[cell]
				&& Dungeon.level.passable[cell]
				&& Actor.findChar( cell ) == null;
	}

	/** 落点 3×3：对范围内所有敌对单位结算 40 物理伤害。 */
	private void resolveLeapLanding( int center ) {
		for (int cell : area( center, 1 )) {
			if (!Dungeon.level.insideMap( cell )) {
				continue;
			}
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()
					|| ch.alignment == alignment || ch.alignment == Char.Alignment.NEUTRAL) {
				continue;
			}
			if (Char.hit( this, ch, false )) {
				//40 点物理伤害：按物理口径先扣目标防御（与常规物理伤害一致）
				int dmg = Math.max( 0, LEAP_DAMAGE - ch.drRoll() );
				if (dmg > 0) {
					ch.damage( dmg, this );
				} else if (ch.sprite != null) {
					ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
				}
				if (!ch.isAlive()) {
					if (ch == Dungeon.hero) {
						Dungeon.fail( this );
					}
				} else if (ch instanceof Mob) {
					((Mob) ch).aggro( this );
				}
			} else if (ch.sprite != null) {
				ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
			}
		}

		CellEmitter.get( center ).burst( Speck.factory( Speck.SMOKE ), 8 );
		if (Dungeon.level.heroFOV[center]) {
			Sample.INSTANCE.play( Assets.Sounds.ROCKS, 0.8f, 1f );
			PixelScene.shake( 1.5f, 0.25f );
		}
	}

	private void cancelLeap() {
		leapTarget = -1;
		leapStage = 0;
	}

	@Override
	public void interruptChargingSkill() {
		//沉默瞬间：作废已标记、尚未跳出的暗影跃击（不消耗"每场战斗一次"，冷却值不受影响）
		cancelLeap();
	}

	private int[] area( int center, int radius ) {
		int[] out = new int[(radius * 2 + 1) * (radius * 2 + 1)];
		int i = 0;
		int w = Dungeon.level.width();
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = (center % w) + dx;
				int y = (center / w) + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) {
					continue;
				}
				out[i++] = x + y * w;
			}
		}
		int[] trimmed = new int[i];
		System.arraycopy( out, 0, trimmed, 0, i );
		return trimmed;
	}

	//=========================== 技能·黑暗降临 ===========================

	private boolean canCastDarkDescent() {
		return darkCooldown <= 0
				&& paralysed == 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)
				&& state == HUNTING
				&& enemy != null
				&& enemy != this
				&& enemy.isAlive()
				&& enemy.invisible == 0
				&& Dungeon.level.distance( pos, enemy.pos ) <= DARK_RANGE
				&& fieldOfView != null && fieldOfView.length > enemy.pos && fieldOfView[enemy.pos];
	}

	private void castDarkDescent() {
		darkCooldown = chessCastCooldown(DARK_COOLDOWN);
		spend( 1f );

		if (sprite != null) {
			sprite.zap( enemy.pos );
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "skill_cast" ) );
		}
		CellEmitter.get( enemy.pos ).burst( ShadowParticle.UP, 6 );
		Sample.INSTANCE.play( Assets.Sounds.ZAP, 0.8f, 1f );

		//失明 2 回合 + 虚弱 2 回合
		Buff.affect( enemy, Blindness.class, 2f );
		Buff.affect( enemy, Weakness.class, 2f );
	}

	//=========================== 存档 ===========================

	private static final String DARK_CD = "dark_cd";
	private static final String LEAP_TARGET = "leap_target";
	private static final String LEAP_STAGE = "leap_stage";
	private static final String LEAP_USED = "leap_used";
	private static final String OUT_OF_COMBAT = "out_of_combat";
	private static final String SHELL_INIT = "shell_init";
	private static final String SHELL_HITS = "shell_hits";
	private static final String SHELL_ABSORBED = "shell_absorbed";
	private static final String SHELL_BONUS_LEFT = "shell_bonus_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DARK_CD, darkCooldown );
		bundle.put( LEAP_TARGET, leapTarget );
		bundle.put( LEAP_STAGE, leapStage );
		bundle.put( LEAP_USED, leapUsed );
		bundle.put( OUT_OF_COMBAT, outOfCombatTurns );
		bundle.put( SHELL_INIT, shellInitialized );
		bundle.put( SHELL_HITS, shellHitsLeft );
		bundle.put( SHELL_ABSORBED, shellAbsorbed );
		bundle.put( SHELL_BONUS_LEFT, shellBonusLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		darkCooldown = bundle.contains( DARK_CD ) ? bundle.getInt( DARK_CD ) : DARK_INITIAL;
		//旧档缺少字段时保持默认值（leapTarget 的默认 -1 必须保住，否则 0 会被当成有效格子）
		leapTarget = bundle.contains( LEAP_TARGET ) ? bundle.getInt( LEAP_TARGET ) : -1;
		leapStage = bundle.contains( LEAP_STAGE ) ? bundle.getInt( LEAP_STAGE ) : 0;
		leapUsed = bundle.contains( LEAP_USED ) && bundle.getBoolean( LEAP_USED );
		outOfCombatTurns = bundle.contains( OUT_OF_COMBAT ) ? bundle.getInt( OUT_OF_COMBAT ) : 0;
		shellInitialized = bundle.contains( SHELL_INIT ) && bundle.getBoolean( SHELL_INIT );
		shellHitsLeft = bundle.contains( SHELL_HITS ) ? bundle.getInt( SHELL_HITS ) : 0;
		shellAbsorbed = bundle.contains( SHELL_ABSORBED ) ? bundle.getInt( SHELL_ABSORBED ) : 0;
		shellBonusLeft = bundle.contains( SHELL_BONUS_LEFT ) ? bundle.getFloat( SHELL_BONUS_LEFT ) : 0f;
	}
}
