/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 刑天（XingTian）：21~24 层稀有怪（每批刷怪池 20% 概率补位一只，同层至多 1 只）。
 * 数值：生命125、防御3~10、命中36、闪避23、攻击15~45、经验15、移速1，巨大(LARGE 无法过门)。
 * 掉落：15% 巨型双刃斧（等级 2~5）。
 *
 * 特性1·双刃连击：每次攻击判定 2 刀，依次独立结算命中/闪避，每刀 50% 伤害。
 * 特性2·白光真伤：按刀数计数（双击=2 刀）；满 6 刀后刀刃泛白光，下一刀无视护甲造成真实伤害，
 *   随后重新计数（计数随存档持久化；精灵用白色火花表现白光）。
 * 特性3·自晕弱点：若一次攻击动作（含双刀）总伤害为 0（全被闪避/完全格挡），
 *   回合结束时自身眩晕 2 回合。
 * 被动·处决：视野内当前敌人生命≤12 时（冷却 2 回合，距离≤8），发射锁链将其拖至面前，
 *   连续 5 次各 20 点物理伤害（每次按目标护甲减免）；锁链不可达则按普通 AI 行动；
 *   处决占用整个回合、不计刀数、不触发自晕（存档持久化冷却）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.XingTianSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class XingTian extends Mob {

	//刀数计数：0~6；达到 6 后下一刀为真伤刀（清零重新计数）
	private int bladeCount = 0;
	//处决冷却（回合）：>0 时不可处决
	private float executeCooldown = 0f;

	//被动·躯壳转移：前 2 次物理伤害（近战/投掷物）完全免疫并转化为永久生命上限
	private int transfersLeft = 2;

	public static final int CHESS_TRANSFER_HITS = 2;
	public static final int CHESS_TRANSFER_TURNS = 2;
	private int chessTransferHits, chessTransferTurns;
	private transient int nonPhysicalPart;
	private transient Object incomingAttack;

	private boolean standaloneRules() {
		return chessUnit != null
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone();
	}

	public static int chessExecutePct(int star) {
		return star >= 3 ? 20 : star == 2 ? 12 : 7;
	}

	@Override
	protected void damageFromAttack(int damage, Object source, int physicalPart) {
		Object saved = incomingAttack;
		int oldPart = nonPhysicalPart;
		incomingAttack = standaloneRules() && physicalPart > 0 && !trueDamageFloat ? source : null;
		nonPhysicalPart = Math.max(0, damage - physicalPart);
		try {
			super.damageFromAttack(damage, source, physicalPart);
		} finally {
			incomingAttack = saved;
			nonPhysicalPart = oldPart;
		}
	}

	@Override
	protected int adjustHealthDamage(int damage, Object source) {
		if (dueling && incomingAttack != null && incomingAttack == source) {
			incomingAttack = null;
			int gain = Math.max(0, damage - nonPhysicalPart);
			boolean open = chessUnit.star >= 3
					? chessTransferTurns < CHESS_TRANSFER_TURNS : chessTransferHits < CHESS_TRANSFER_HITS;
			if (gain > 0 && open) {
				chessTransferHits++;
				HT += gain;
				HP += gain;
				if (sprite != null && sprite.parent != null && sprite.visible) {
					sprite.showStatus(CharSprite.POSITIVE, "+" + gain);
					sprite.centerEmitter().burst(ElmoParticle.FACTORY, 6);
				}
				return damage - gain;
			}
		}
		return super.adjustHealthDamage(damage, source);
	}

	//处决参数
	private static final int EXECUTE_HP = 12;      //目标生命门槛
	private static final int EXECUTE_RANGE = 8;    //锁链最大距离（视野范围内）
	private static final int EXECUTE_STRIKES = 5;  //连击次数
	private static final int EXECUTE_DMG = 20;     //每次伤害（结算时按目标护甲减免）
	public static final float EXECUTE_CD = 2f;    //冷却 2 回合

	{
		spriteClass = XingTianSprite.class;

		HP = HT = 125;
		defenseSkill = 23;

		EXP = 15;
		maxLvl = 26;

		baseSpeed = 1f;

		properties.add(Property.LARGE);

		loot = GiantDoubleAxe.class;
		lootChance = 0.15f;

		HUNTING = new Hunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 15, 45 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 36;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 3, 10 );
	}

	//被动·躯壳转移：前 2 次「物理」伤害（近战/投掷物，不含陷阱与灼烧）完全免疫，
	//并把这 2 次的伤害数值永久加到自身生命上限（HT/HP）。
	@Override
	public void damage( int dmg, Object src ) {

		boolean isPhysical = src instanceof Char || src instanceof MissileWeapon;

		if (!standaloneRules() && transfersLeft > 0 && dmg > 0 && !trueDamageFloat && isPhysical) {

			transfersLeft--;

			//完全免疫：不扣血、不耗护盾；伤害值转化为永久生命上限
			HT += dmg;
			HP += dmg;

			if ( sprite != null ) {
				sprite.showStatus( CharSprite.POSITIVE, Integer.toString( dmg ) );
				sprite.centerEmitter().burst( ElmoParticle.FACTORY, 6 );
			}
			return;
		}

		super.damage( dmg, src );
	}

	//15% 掉落巨型双刃斧（等级 2~5）
	@Override
	public Item createLoot() {
		return new GiantDoubleAxe().upgrade( Random.NormalIntRange( 2, 5 ) );
	}

	/** 刀刃是否已积蓄白光（满 6 刀，下一刀为真伤）——供精灵发白光特效。 */
	public boolean bladeGlow() {
		return bladeCount >= 6;
	}

	@Override
	protected boolean act() {
		boolean countOwnTurn = standaloneRules() && dueling && isAlive();
		boolean result = super.act();
		if (countOwnTurn && chessTransferTurns < CHESS_TRANSFER_TURNS) chessTransferTurns++;

		//麻痹（含自晕弱点触发的眩晕）：不推进处决冷却
		if (paralysed > 0) {
			return result;
		}

		//处决冷却递减（每次行动 -1；沉默期间停表，不递减）
		if (executeCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			executeCooldown -= 1f;
		}

		return result;
	}

	// ---------------- 特性1/2/3：双刃连击 ----------------

	@Override
	protected boolean doAttack( Char enemy ) {

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			//可见：播放攻击动画，动画结束时结算双刀
			sprite.attack( enemy.pos, new Callback() {
				@Override
				public void call() {
					twoStrikes( enemy );
					Invisibility.dispel( XingTian.this );
					spend( attackDelay() );
					next();
				}
			} );
			return false;
		} else {
			//不可见：直接结算
			twoStrikes( enemy );
			Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}
	}

	/** 一次攻击动作 = 两刀（各 50% 伤害）；整次动作未造成任何伤害则自晕 2 回合。 */
	private void twoStrikes( Char enemy ) {
		if (enemy == null) {
			return;
		}

		//总伤害判定必须把护盾算进去：只掉护盾也属于"成功造成伤害"，不应触发自晕
		//（旧版仅比较 enemy.HP，护盾全吸收时 HP 不变 → 命中却误判为 0 伤害并自晕）
		int hpBefore = enemy.HP + enemy.shielding();

		//第 1 刀
		strike( enemy );
		//第 2 刀（目标仍存活才挥出）
		if (enemy.isAlive()) {
			strike( enemy );
		}

		//特性3：整次动作总伤害为 0（含被闪避/完全格挡/免疫）→ 自身眩晕 1 回合
		if (enemy.HP + enemy.shielding() >= hpBefore && isAlive()) {
			Buff.affect( this, Paralysis.class, 1f );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "dizzy" ) );
			}
		}
	}

	/**
	 * 单刀结算：
	 * - 普通刀：走标准攻击管线（命中/闪避/护甲/特效），伤害 50%；
	 * - 真伤刀（满 6 刀后的下一刀）：命中判定后走真实伤害通道，无视护甲，随后计数清零。
	 */
	private void strike( Char enemy ) {
		if (enemy == null || !enemy.isAlive()) {
			return;
		}

		bladeCount++;
		boolean trueStrike = false;
		if (bladeCount >= 7) {
			trueStrike = true;
			bladeCount = 0;
		}

		if (trueStrike) {
			//白光真伤刀：命中判定 + 无视一切防御的真实伤害（50%口径与本怪一致；
			//仍走免疫判定与护甲特效 defenseProc，仅跳过护甲减免）
			if (enemy.isInvulnerable( getClass() )) {
				if (enemy.sprite != null) {
					enemy.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "invulnerable" ) );
				}
			} else if (hit( this, enemy, 1f, false )) {
				int dmg = Math.round( damageRoll() * 0.5f );
				int effective = enemy.defenseProc( this, dmg );
				if (effective >= 0) {
					enemy.trueDamageFloat = true;
					try {
						enemy.damage( Math.max( 0, effective ), this );
					} finally {
						enemy.trueDamageFloat = false;
					}
				}
			} else if (enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
			}
		} else {
			//标准攻击管线：50% 伤害的一刀
			attack( enemy, 0.5f, 0f, 1f );
		}
	}

	// ---------------- 被动·处决 ----------------

	/** 可处决目标：存活、生命≤12、非不可移动单位。 */
	private boolean canExecute( Char c ) {
		if (c == null || !c.isAlive()) return false;
		if (!standaloneRules()) return c.HP <= EXECUTE_HP && !c.properties().contains(Property.IMMOVABLE);
		if (!isChessOpponent(c) || c.isUntargetable() || c.isInvulnerable(getClass())) return false;
		boolean boss = ((Mob)c).chessBoss || Char.hasProp(c, Property.BOSS);
		return (!c.properties().contains(Property.IMMOVABLE) || boss)
				&& c.HP * (boss ? 200L : 100L) <= (long)c.HT * chessExecutePct(chessUnit.star);
	}

	/**
	 * 处决：锁链拖拽（参考监狱守卫）+ 连续 5 次各 20 点物理伤害。
	 * 锁链不可达 / 无落点时返回 false，交由普通 AI 行动。
	 * 可见时播放锁链动画（回合在回调中结束），不可见时直接结算。
	 */
	private boolean execute( final Char target ) {
		if (target == null) {
			return false;
		}

		Ballistica chain = new Ballistica( pos, target.pos, Ballistica.PROJECTILE );

		if (chain.collisionPos != target.pos
				|| chain.path.size() < 2
				|| Dungeon.level.pit[chain.path.get(1)]) {
			return false;
		}

		boolean anchored = standaloneRules() && (target.properties().contains(Property.IMMOVABLE)
				|| (target instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) target)));
		int newPos = anchored ? target.pos : -1;
		for (int i : chain.subPath( 1, chain.dist )) {
			if (anchored) break;
			//找到离自身最近、可供目标落脚的格
			if (!Dungeon.level.solid[i] && Actor.findChar( i ) == null
					&& (Dungeon.level.openSpace[i] || !Char.hasProp( target, Property.LARGE ))) {
				newPos = i;
				break;
			}
		}
		if (newPos == -1) {
			return false;
		}

		final int pullTo = newPos;
		//目标当前所在格：滑行动画的视觉起点（pullEnemy 会先改写逻辑位置，故须提前取）
		final int oldPos = target.pos;
		executeCooldown = chessCastCooldown((int) EXECUTE_CD);

		final boolean chessCast = standaloneRules();
		if (executeVisible(target)) {
			Sample.INSTANCE.play( Assets.Sounds.CHAINS );
			sprite.parent.add( new Chains( sprite.center(),
					target.sprite.destinationCenter(),
					Effects.Type.CHAIN,
					new Callback() {
						public void call() {
							//【2026-10-26 修「拉人模型重叠」】逻辑落位必须先于 next()，理由同 Guard.java：
							//Pushing.act() 里的 Actor.remove(this) 会清空 current，若此时目标还没落到目标格，
							//引擎立刻继续选人，刑天会被当场再选中并走进预留落点格，随后旧回调再把目标
							//塞进同一格 → 模型重叠。改为先落位占格 + 立即结算，滑行只做表现，
							//收尾时把贴图对齐到目标真实位置。
							if (!chessCast || (isAlive() && isChessOpponent(target) && !target.isUntargetable())) {
								if (!chessCast || pullTo == target.pos || Actor.findChar(pullTo) == null) {
									pullEnemy(target, pullTo);
								}
								executeStrikes(target);
							}
							spend( attackDelay() );
							if (oldPos != pullTo && target.pos == pullTo && target.isAlive()) Actor.add( new Pushing( target, oldPos, pullTo, new Callback() {
								public void call() {
									placeEnemySprite( target );
								}
							} ) );
							next();
						}
					} ) );
			return chessCast; //独立棋局：已启动动画不再追加普攻，等待回调结束回合
		} else {
			pullEnemy( target, pullTo );
			placeEnemySprite( target );
			executeStrikes( target );
			spend( attackDelay() );
			return true;
		}
	}

	private boolean executeVisible(Char target) {
		return sprite != null && sprite.parent != null && target.sprite != null
				&& (sprite.visible || target.sprite.visible);
	}

	/** 把贴图对齐到角色当前逻辑位置（逻辑落位后，由滑行动画收尾或立即落地统一摆放）。 */
	private void placeEnemySprite( Char enemy ) {
		if (enemy != null && enemy.sprite != null) {
			enemy.sprite.place( enemy.pos );
		}
	}

	/** 将目标拖拽到面前（参考监狱守卫）。 */
	private void pullEnemy( Char target, int pullPos ) {
		if (target == null || pullPos == target.pos) return;
		if (target instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) target)) return;
		//传奇天赋：大地苏醒（刑天处决锁链拖拽英雄属于位移）
		if (target == Dungeon.hero) {
			EarthWakeTracker.onHeroDisplaced( target.pos, pullPos );
		}
		target.pos = pullPos;
		//贴图不在此处摆放：可见分支由锁链滑行动画收尾对齐，不可见分支由 placeEnemySprite() 立即落地
		Dungeon.level.occupyCell( target );
		Cripple.prolong( target, Cripple.class, 4f );
		if (target == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else if (target.sprite != null) {
			target.sprite.visible = Dungeon.level.heroFOV[pullPos];
		}
	}

	/** 处决连击：5 次各 20 点物理伤害（每次独立按目标护甲减免）。 */
	private void executeStrikes( Char target ) {
		if (target == null) {
			return;
		}

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "execute" ) );
		}

		for (int i = 0; i < EXECUTE_STRIKES && target.isAlive(); i++) {
			int dr = Math.round( target.drRoll() * AscensionChallenge.statModifier( target ) );
			int dmg = Math.max( 0, EXECUTE_DMG - dr );
			if (standaloneRules()) target.damageFromPhysicalAttack(dmg, this);
			else target.damage(dmg, this);
			Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH, 0.8f, Random.Float( 0.9f, 1.1f ) );
		}

		if (!target.isAlive() && target == Dungeon.hero) {
			Dungeon.fail( getClass() );
			GLog.n( Messages.get( this, "kill" ) );
		}
	}

	// ---------------- 存档 ----------------

	private static final String BLADE_COUNT = "blade_count";
	private static final String EXECUTE_CD_KEY = "execute_cooldown";
	private static final String TRANSFERS_LEFT = "transfers_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BLADE_COUNT, bladeCount );
		bundle.put( EXECUTE_CD_KEY, executeCooldown );
		bundle.put( TRANSFERS_LEFT, transfersLeft );
		if (chessUnit != null) {
			bundle.put("chess_xing_transfer_hits", chessTransferHits);
			bundle.put("chess_xing_transfer_turns", chessTransferTurns);
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bladeCount = bundle.getInt( BLADE_COUNT );
		executeCooldown = bundle.getFloat( EXECUTE_CD_KEY );
		transfersLeft = bundle.getInt( TRANSFERS_LEFT );
		chessTransferHits = Math.max(0, bundle.getInt("chess_xing_transfer_hits"));
		chessTransferTurns = Math.max(0, bundle.getInt("chess_xing_transfer_turns"));
	}

	// ---------------- AI：处决优先 ----------------

	private class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;

			//沉默（2026-12-01）：处决（锁链拖拽）属于主动技能，沉默期间不发动
			if (executeCooldown <= 0
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( XingTian.this )
					&& enemyInFOV
					&& !isCharmedBy( enemy )
					&& canExecute( enemy )
					&& Dungeon.level.distance( pos, enemy.pos ) <= EXECUTE_RANGE
					&& execute( enemy )) {
				//处决占回合：可见时等待动画（回调 next），不可见时立即结束
				return !executeVisible(enemy);
			} else {
				return super.act( enemyInFOV, justAlerted );
			}
		}
	}
}