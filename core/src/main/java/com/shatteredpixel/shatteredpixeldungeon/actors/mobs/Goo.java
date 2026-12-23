/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GooHammer;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GooSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Goo extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	{
		//词条挑战：首个BOSS +50%、其余×2（按初始血量算，与更强BOSS加法叠加）
		HP = HT = BossAffixFuncs.bossHp( 100, 20 );
		BossAffixFuncs.applyToBoss( this );
		EXP = 10;
		defenseSkill = 8;
		spriteClass = GooSprite.class;

		properties.add(Property.BOSS);
		properties.add(Property.DEMONIC);
		properties.add(Property.ACIDIC);
	}

	private int pumpedUp = 0;
	private int healInc = 1;

	/**
	 * 蓄力等级：0 = 没蓄力，1 = 抽动第一拍（无粒子、砸不到人），2 = 抽动第二拍（粒子场铺满半径 2，
	 * 这就是下一击的射程）。给 HeroAI 用 —— 观察者模式下 AI 按「还剩几拍」决定什么时候起跑躲。
	 * 只会是 0/1/2：doAttack 里 1 只会 ++（271 行），0 只会 += 2（302 行），没有第三拍。
	 */
	public int chargeLevel() {
		return pumpedUp;
	}

	/**
	 * 观察者模式专用：这一轮蓄力的「预警拍」放过了没有。
	 * 非观察者模式恒 false —— 预警那一步根本进不去（doAttack 里挂着 SpectatorMode.active），
	 * 所以它不参与任何原版判定，正常游玩连字段都不会被读到。
	 */
	private boolean slamWarned = false;

	/** 预警事件：粘咕刚喊完话，下一拍就砸下来。HeroAI 读它，把这一拍当最后一拍。 */
	public boolean slamWarned(){
		return pumpedUp >= 2 && slamWarned;
	}

	/**
	 * 离砸下来还剩几个英雄回合（在 AI 回合刚开始、粘咕这一拍已经走完的时候算）。
	 *
	 * 原版节奏「抽动(0→1) → 铺场半径2(1→2) → 砸(>=2)」= 2 / 1 拍；
	 * 观察者模式在铺场和砸之间多插了一拍预警，所以是 3 / 2 / 1 拍 —— 这就是「让 AI 走得到」的那一拍。
	 *
	 * 危险区（哪些格子砸得到）的口径不在这里，是 HeroAI.gooSlamReach，跟 canAttack 蓄力那条同一把尺。
	 */
	public int chargeTurnsLeft(){
		if (pumpedUp <= 0) return 0;
		boolean warned = !slamWarned && com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
		return (pumpedUp >= 2 ? 1 : 2) + (warned ? 1 : 0);
	}

	/**
	 * 蓄力归零。pumpedUp 归零的地方全走这里，免得漏掉预警标记 ——
	 * 漏了的话下一轮蓄力会以为预警拍已经放过，预警被吞掉，AI 又只剩一个回合躲。
	 */
	private void clearCharge(){
		pumpedUp = 0;
		slamWarned = false;
	}

	/** 沉默（2026-12-01）：蓄力中被打断 → 蓄力归零，冷却/节奏不回补。 */
	@Override
	public void interruptChargingSkill(){
		if (pumpedUp > 0) clearCharge();
	}

	// ==================== 新设定：腐蚀淤泥脉冲（所有模式） ====================
	/** 脉冲间隔：每 2 个自身回合触发一次（唤醒后计时）。 */
	private static final int OOZE_PULSE_INTERVAL = 2;
	/** 脉冲射程：随机十字/X 型，均为 2 格（含 1 格与 2 格）。 */
	private static final int OOZE_PULSE_RANGE = 2;
	/** 施加的腐蚀淤泥时长（回合）。 */
	private static final float OOZE_PULSE_DURATION = 100f;
	/** 词条模式：目标已有淤泥时改为立即结算的回合数。 */
	private static final int OOZE_SETTLE_TURNS = 5;
	/** 十字范围（四正方向）单位偏移。 */
	private static final int[] CROSS_DX = { 1, -1, 0, 0 };
	private static final int[] CROSS_DY = { 0, 0, 1, -1 };
	/** X 型范围（四斜方向）单位偏移。 */
	private static final int[] DIAG_DX = { 1, 1, -1, -1 };
	private static final int[] DIAG_DY = { 1, -1, 1, -1 };

	/** 脉冲计时（粘咕自身回合数，唤醒后累计）。 */
	private int oozePulseTurn = 0;

	// ==================== 新设定：每移动 5 格休息一回合（仅观察者模式） ====================
	/**
	 * 玩家口径 2026-10-07：观察者模式下粘咕每自己走满 5 格，下一拍原地休息。
	 * 「休息」= **这一拍一步都不走，但仍可攻击/蓄力/放脉冲** —— 所以挡的是 getCloser/getFurther，
	 * 不是整个 act()。计数只数它自己走的格（getCloser/getFurther 真的移动了才算），
	 * 被击退/传送这类被动位移不算。休完清零、重新数 5 格（玩家口径）。
	 * 非观察者模式整段不生效（countGooMove 第一个判断就返回）。
	 */
	private static final int GOO_REST_EVERY = 5;
	/** 已走格数（走满 5 → 排一拍休息）。 */
	private int movedSinceRest = 0;
	/** 这一拍是不是休息拍。 */
	private boolean resting = false;

	/**
	 * 自己走了一格。只从 getCloser/getFurther 的「真移动了」分支调用 ——
	 * 那两个方法是粘咕唯一的自主移动路径（Hunting/Wandering 都走它），所以这里的计数是准的。
	 */
	private void countGooMove() {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (++movedSinceRest < GOO_REST_EVERY) return;
		movedSinceRest = 0;
		resting = true;
		com.watabou.utils.DeviceCompat.log( "Spectator",
				"GOOREST 粘咕走满" + GOO_REST_EVERY + "格 → 下一拍原地休息（仍可攻击）" );
	}

	@Override
	public int damageRoll() {
		int min = 1;
		int max = (HP*2 <= HT) ? 12 : 8;
		if (pumpedUp > 0) {
			clearCharge();
			if (enemy == Dungeon.hero) {
				Statistics.qualifiedForBossChallengeBadge = false;
				Statistics.bossScores[0] -= 100;
			}
			return Random.NormalIntRange( min*3, max*3 );
		} else {
			return Random.NormalIntRange( min, max );
		}
	}

	@Override
	public int attackSkill( Char target ) {
		int attack = 10;
		if (HP*2 <= HT) attack = 15;
		if (pumpedUp > 0) attack *= 2;
		return attack;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return (int)(super.defenseSkill(enemy) * ((HP*2 <= HT)? 1.5 : 1));
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 2);
	}

	@Override
	public boolean act() {

		if (state != HUNTING && pumpedUp > 0){
			clearCharge();
			sprite.idle();
		}

		if (!flying && Dungeon.level.water[pos] && HP < HT) {
			HP += Math.round( healInc );
			Statistics.qualifiedForBossChallengeBadge = false;

			LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
			if (lock != null){
				if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.removeTime(healInc);
				else                                                    lock.removeTime(healInc*1.5f);
			}

			if (Dungeon.level.heroFOV[pos] ){
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString(healInc), FloatingText.HEALING );
			}
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && healInc < 3) {
				healInc++;
			}
			if (HP*2 > HT) {
				BossHealthBar.bleed(false);
				((GooSprite)sprite).spray(false);
				HP = Math.min(HP, HT);
			}
		} else {
			healInc = 1;
		}

		// 新设定：每 2 个自身回合，向随机十字/X 型 2 格范围（需视线）内的敌人施加腐蚀淤泥
		if (state == SLEEPING){
			oozePulseTurn = 0;
		} else if (++oozePulseTurn >= OOZE_PULSE_INTERVAL){
			oozePulseTurn = 0;
			applyOozePulse();
		}
		
		//词条挑战·镜像分裂：镜像不封印楼层（否则真BOSS死亡解锁后会被存活镜像重新锁死）
		if (state != SLEEPING && !BossAffixFuncs.isMirror(this)){
			Dungeon.level.seal();
		}

		//休息拍标记：必须在 super.act() **之前**取值 —— 上面那些 getCloser 还得靠它挡住这一拍的移动。
		boolean wasResting = resting;
		boolean result = super.act();
		//休完清零、重新数 5 格（玩家口径 2026-10-07）。放在 super.act() 之后：不管这一拍它是打人了
		//还是干站着挨打，休息都算用掉了，不会连休两拍。
		if (wasResting) resting = false;
		return result;
	}

	/**
	 * 腐蚀淤泥脉冲：
	 * - 目标：与粘咕敌对的单位（英雄与英雄阵营：宠物/幽灵/召唤物等；不含中立单位与粘咕自己的镜像/召唤物）；
	 * - 范围：每次随机十字（四正）或 X 型（四斜），射程 2（含 1 格与 2 格），需视线（实心障碍阻挡，不能隔墙）；
	 * - 常规/词条模式：对范围内目标施加/刷新 100 回合腐蚀淤泥；
	 * - 词条模式：目标已有腐蚀淤泥时改为立即结算 5 回合（见 Ooze.settleTurns）。
	 * - 观察者模式：**整个脉冲不生效**（不施加、也不结算），见下面第一行的提前返回。
	 */
	private void applyOozePulse(){

		//观察者模式：粘咕不再向 2 格范围内的敌人施加腐蚀淤泥。
		//只关这一条脉冲；近战命中 attackProc 里原版的 1/3 概率腐蚀淤泥**保留**（玩家指定）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;

		if (Dungeon.level == null) return;

		// 每次脉冲随机形状：十字或 X 型
		boolean cross = Random.Int(2) == 0;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w;
		int cy = pos / w;

		for (int dir = 0; dir < 4; dir++){
			int dx = cross ? CROSS_DX[dir] : DIAG_DX[dir];
			int dy = cross ? CROSS_DY[dir] : DIAG_DY[dir];

			for (int dist = 1; dist <= OOZE_PULSE_RANGE; dist++){
				int nx = cx + dx*dist;
				int ny = cy + dy*dist;
				if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
				int cell = ny*w + nx;

				Char ch = Actor.findChar( cell );
				if (ch == null || ch == this || !ch.isAlive()) continue;
				// 仅粘咕的敌对单位：英雄与英雄阵营（宠物/幽灵/召唤物等）
				if (ch.alignment != Char.Alignment.ALLY) continue;
				// 需视线：实心障碍（墙体/柱子/关闭的门）阻挡，不能隔墙
				if (new Ballistica( pos, cell, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID ).collisionPos != cell) continue;

				Ooze ooze = ch.buff( Ooze.class );
				if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && ooze != null){
					// 词条模式：已有淤泥 → 立即结算 5 回合
					ooze.settleTurns( OOZE_SETTLE_TURNS );
				} else {
					// 其余情况：施加/刷新为 100 回合
					Ooze applied = Buff.affect( ch, Ooze.class );
					if (applied != null && applied.target != null){
						applied.set( OOZE_PULSE_DURATION );
					}
				}

				if (ch.sprite != null){
					ch.sprite.burst( 0x000000, 5 );
				}
			}
		}
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		//沉默（2026-12-01）：蓄力中的重砸立即作废，回到普通近战
		if (pumpedUp > 0 && com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)){
			clearCharge();
		}
		if (pumpedUp > 0){
			//we check both from and to in this case as projectile logic isn't always symmetrical.
			//this helps trim out BS edge-cases
			return Dungeon.level.distance(enemy.pos, pos) <= 2
						&& new Ballistica( pos, enemy.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID).collisionPos == enemy.pos
						&& new Ballistica( enemy.pos, pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID).collisionPos == pos;
		} else {
			return super.canAttack(enemy);
		}
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (Random.Int( 3 ) == 0) {
			Buff.affect( enemy, Ooze.class ).set( Ooze.DURATION );
			enemy.sprite.burst( 0x000000, 5 );
		}

		if (pumpedUp > 0) {
			PixelScene.shake( 3, 0.2f );
		}

		return damage;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();

		if (pumpedUp > 0){
			((GooSprite)sprite).pumpUp( pumpedUp );
		}
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		//沉默（2026-12-01）：禁止蓄力重砸（主动技能），只保留普通近战
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)){
			if (pumpedUp > 0) clearCharge();
			return super.doAttack(enemy);
		}
		if (pumpedUp == 1) {
			pumpedUp++;
			((GooSprite)sprite).pumpUp( pumpedUp );

			spend( attackDelay() );

			return true;
		} else if (pumpedUp >= 2 || Random.Int( (HP*2 <= HT) ? 2 : 5 ) > 0) {

			//新设定（仅观察者防守模式）：铺场和砸之间多插一拍「预警」——
			//这一拍一点伤害都不结算，只喊话 + 抖屏，把 slamWarned 挂上，让 AI 有一整个英雄回合走位。
			//非观察者模式进不来（条件里挂着 active），节奏与原来一模一样。
			if (pumpedUp >= 2 && !slamWarned
					&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
				slamWarned = true;
				slamWarning();
				spend( attackDelay() );
				return true;
			}

			boolean visible = Dungeon.level.heroFOV[pos];

			if (visible) {
				if (pumpedUp >= 2) {
					((GooSprite) sprite).pumpAttack();
				} else {
					sprite.attack(enemy.pos);
				}
			} else {
				if (pumpedUp >= 2){
					((GooSprite)sprite).triggerEmitters();
				}
				attack( enemy );
				Invisibility.dispel(this);
				spend( attackDelay() );
			}

			return !visible;

		} else {

			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				pumpedUp += 2;
				//don't want to overly punish players with slow move or attack speed
				spend(GameMath.gate(attackDelay(), (int)Math.ceil(enemy.cooldown()), 3*attackDelay()));
			} else {
				pumpedUp++;
				spend( attackDelay() );
			}

			((GooSprite)sprite).pumpUp( pumpedUp );

			if (Dungeon.level.heroFOV[pos]) {
				sprite.showStatus( CharSprite.WARNING, Messages.get(this, "!!!") );
				GLog.n( Messages.get(this, "pumpup") );
			}

			return true;
		}
	}

	/**
	 * 预警拍的表现（观察者模式专属）：只喊话、只抖屏，不结算任何伤害、不改任何状态。
	 *
	 * 战斗日志跟原版 pumpup 一样按 heroFOV 走 —— 英雄看不见粘咕的时候不写，
	 * 但 slamWarned 标记照样挂上（AI 走位靠的是标记，不是日志）。
	 */
	private void slamWarning(){
		PixelScene.shake( 4, 0.25f );
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get(this, "!!!") );
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			GLog.n( "粘咕蓄力将砸！下一拍落下 —— 离开它周围 2 格内有视线的格子" );
		}
	}

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (pumpedUp > 0) {
			clearCharge();
			if (enemy == Dungeon.hero) {
				Statistics.qualifiedForBossChallengeBadge = false;
				Statistics.bossScores[0] -= 100;
			}
		}
		return result;
	}

	@Override
	protected boolean getCloser( int target ) {
		//休息拍：一步都不走（玩家口径 2026-10-07）。这里**不清蓄力** —— 「移动打断蓄力」说的是
		//真移动，它这一拍没移动，蓄力该留着。
		if (resting) return false;
		//【观察者模式 2026-10-09 玩家拍板 a 案】蓄力期间移动**不清零**（原版机制此处照旧保留）。
		//为什么：躲砸 AI（HeroAI 规则 -0.85）一见粘咕蓄力就往外跑 → 粘咕追人必然移动 → 原版
		//「移动打断蓄力」当场清零 → 蓄力永远攒不到第 4 拍的「砸」。3 局实测：抽动 27/1/0 与
		//4/3/0（预警拍到、真正砸下 0 次），闭环是「AI 躲 → 粘咕追 → 移动清蓄力」。
		//观察者模式取消这一条，粘咕按节拍砸完（普通模式行为完全不变）。
		if (pumpedUp != 0 && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			clearCharge();
			sprite.idle();
		}
		boolean moved = super.getCloser( target );
		if (moved) countGooMove();
		return moved;
	}

	@Override
	protected boolean getFurther(int target) {
		if (resting) return false;
		//同上（getCloser 的注释）：观察者模式下蓄力期间移动不清零。
		if (pumpedUp != 0 && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			clearCharge();
			sprite.idle();
		}
		boolean moved = super.getFurther( target );
		if (moved) countGooMove();
		return moved;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg > 0) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		//词条挑战·镜像分裂：镜像不占血条、不封印楼层（否则真BOSS死亡解锁后会被镜像重新锁死）
		if (!BossAffixFuncs.isMirror(this) && !BossHealthBar.isAssigned()){
			BossHealthBar.assignBoss( this );
			Dungeon.level.seal();
		}
		boolean bleeding = (HP*2 <= HT);
		super.damage(dmg, src);
		//镜像不驱动血条狂暴/喷溅（血条只属于真BOSS）
		if ((HP*2 <= HT) && !bleeding && !BossAffixFuncs.isMirror(this)){
			BossHealthBar.bleed(true);
			sprite.showStatus(CharSprite.WARNING, Messages.get(this, "enraged"));
			((GooSprite)sprite).spray(true);
			yell(Messages.get(this, "gluuurp"));
		}
		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(dmg);
			else                                                    lock.addTime(dmg*1.5f);
		}
	}

	@Override
	public void die( Object cause ) {
		
		//词条挑战·镜像分裂：镜像死亡不触发通关结算/掉落（避免提前结束BOSS战）
		if (BossAffixFuncs.isMirror(this)){
			super.die( cause );
			return;
		}
		
		super.die( cause );
		
		Dungeon.level.unseal();
		
		GameScene.bossSlain();
		Dungeon.level.drop( new WornKey( Dungeon.depth ), pos ).sprite.drop();
		//钥匙若掉进深渊被丢弃，立刻在地图中间补一把（详见 SewerBossLevel.ensureBossKey）
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) {
			((com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) Dungeon.level).ensureBossKey();
		}
		
		//60% chance of 2 blobs, 30% chance of 3, 10% chance for 4. Average of 2.5
		int blobs = Random.chances(new float[]{0, 0, 6, 3, 1});
		for (int i = 0; i < blobs; i++){
			int ofs;
			do {
				ofs = PathFinder.NEIGHBOURS8[Random.Int(8)];
			} while (!Dungeon.level.passable[pos + ofs]);
			Dungeon.level.drop( new GooBlob(), pos + ofs ).sprite.drop( pos );
		}

		//粘咕重锤：击杀粘咕时 50% 概率掉落（已移出 4 阶常规武器池，仅此来源）
		if (Random.Float() < 0.5f){
			Dungeon.level.drop( new GooHammer(), pos ).sprite.drop();
		}

		//拥有宠物史莱姆（无论死活）时，额外掉落粘液球（10%，不占用原有掉落）
		Slime.tryDropSlimeBall( this, 0.10f );
		
		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge){
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[0] += 1000;
		
		yell( Messages.get(this, "defeated") );
	}
	
	@Override
	public void notice() {
		super.notice();
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		//词条挑战·镜像分裂：镜像不占血条、不封印楼层
		if (!BossAffixFuncs.isMirror(this) && !BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
			Dungeon.level.seal();
			yell(Messages.get(this, "notice"));
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	private final String PUMPEDUP = "pumpedup";
	private final String HEALINC = "healinc";
	private final String OOZEPULSETURN = "ooze_pulse_turn";
	private final String MOVEDSINCEREST = "moved_since_rest";
	private final String RESTING = "goo_resting";

	@Override
	public void storeInBundle( Bundle bundle ) {

		super.storeInBundle( bundle );

		bundle.put( PUMPEDUP , pumpedUp );
		bundle.put( HEALINC, healInc );
		bundle.put( OOZEPULSETURN, oozePulseTurn );
		bundle.put( MOVEDSINCEREST, movedSinceRest );
		bundle.put( RESTING, resting );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {

		super.restoreFromBundle( bundle );

		pumpedUp = bundle.getInt( PUMPEDUP );
		//词条挑战·镜像分裂：镜像读档后不占血条
		if (state != SLEEPING && !BossAffixFuncs.isMirror(this)) BossHealthBar.assignBoss(this);
		if ((HP*2 <= HT) && !BossAffixFuncs.isMirror(this)) BossHealthBar.bleed(true);

		healInc = bundle.getInt(HEALINC);
		// 旧档缺键 = 0（Bundle 的 optInt 语义），脉冲从新档/新层重新计时
		oozePulseTurn = bundle.getInt(OOZEPULSETURN);
		// 旧档缺键 = 0 / false，休息节奏从存档点重新数
		movedSinceRest = bundle.getInt(MOVEDSINCEREST);
		resting = bundle.getBoolean(RESTING);
	}
	
}
