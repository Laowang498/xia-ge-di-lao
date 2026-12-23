/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增稀有怪物：猎头蟹（HeadCrab）
 * —— 原版螃蟹的躯壳中央寄生着职业头颅，按寄生头颅（生成时随机 4 选 1）获得不同能力：
 *
 * 属性（d = 生成层 Dungeon.depth）：
 *   HP = 40 + d*3；攻击 = Random(5, 12+d) + 变体修正；防御 = Random(0, 4+d)；
 *   命中 = 12 + round(d*1.5)；闪避 = 10 + d；EXP = 5；移速 2（沿用螃蟹）
 *
 * 变体：
 *  战士   ：生命首次低于 50% 时获得"已损生命值"点护盾（前 3 回合不衰减、之后每回合 -2）；
 *           攻击力额外 +1~3（生成时随机固定）
 *  女猎手 ：不会踩踏草丛；远程（射程 5 格、需视线）物理射击；攻击力 -2~4；敌人贴脸时远离
 *  决斗家 ：每 5 个自身回合给目标刷新 1 方向破绽（5 回合）；命中后下次行动瞬移破绽格、
 *           必定命中一击；击破破绽 → 目标 10% 最大生命真伤 + 自身 5 回合回血 + 5 回合移速 x2
 *  亡灵术士：远程（射程 4 格、需视线）魔法飞弹；攻击力 -3~5；命中附加 4 层诅咒 8 回合；
 *           敌人贴脸时远离；死亡后在死亡格生成 1 只古神幼虫（HP=1/攻击=1）
 *
 * 掉落：必定掉落神秘肉 x2。图鉴：Bestiary.RARE（单条目，四变体说明）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DuelistRegenBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeadCrabHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeadCrabShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeadCrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class HeadCrab extends Mob {

	public enum Variant {
		WARRIOR,      // 0 战士
		HUNTRESS,     // 1 女猎手
		DUELIST,      // 2 决斗家
		NECROMANCER   // 3 亡灵术士
	}

	/** 女猎手远程射程（近战 1 格 + 4） */
	private static final int RANGE_HUNTRESS = 5;
	/** 亡灵术士远程射程（近战 1 格 + 3） */
	private static final int RANGE_NECROMANCER = 4;
	/** 决斗家：破绽刷新间隔（自身回合） */
	private static final int OPENING_INTERVAL = 5;
	/** 决斗家：破绽持续回合 */
	private static final int OPENING_DURATION = 5;
	/** 决斗家：击破破绽的目标最大生命值百分比真实伤害 */
	private static final float BREAK_TRUE_DMG_PCT = 0.10f;
	/** 决斗家：击破破绽后自身恢复回合（DuelistRegenBuff 每回合 +2HP，共 10） */
	private static final int BREAK_REGEN_TURNS = 5;
	/** 决斗家：击破破绽后的速度效果回合（移速 x2） */
	private static final int BREAK_HASTE_TURNS = 5;
	/** 远程施法/射击耗时 */
	private static final float TIME_TO_ZAP = 1f;

	/** 职业变体（生成时随机；持久化） */
	private Variant variant;
	/** 变体固定攻击修正：战 +1~3 / 猎 -2~4 / 法 -3~5 / 决 0 */
	private int atkMod;
	/** 战士：护盾已触发（每场战斗仅一次） */
	private boolean shieldUsed;
	/** 决斗家：破绽刷新倒计时 */
	private int openingCd = OPENING_INTERVAL;
	/** 决斗家：命中后待执行的"瞬移破绽格攻击"标记 */
	private boolean pendingStrike;
	/** 已有一发弹道在飞（等精灵回调结算），期间不再开火 —— 见 doAttack 注释 */
	private boolean shotInFlight;
	/** 等弹道回调期间被引擎追问的次数（兜底：回调丢了就放弃这一发） */
	private int shotWaits;
	/** ≈2 秒（每帧一次询问）。弹道按格推进，百帧已是极宽余量（同 AcidZombie 口径）。 */
	private static final int SHOT_REENTRY_LIMIT = 120;

	{
		spriteClass = HeadCrabSprite.class;

		int d = Dungeon.depth;
		variant = Variant.values()[Random.Int( Variant.values().length )];
		switch (variant) {
			case WARRIOR:     atkMod =  Random.IntRange( 1, 3 ); break;
			case HUNTRESS:    atkMod = -Random.IntRange( 2, 4 ); break;
			case NECROMANCER: atkMod = -Random.IntRange( 3, 5 ); break;
			default:          atkMod = 0; break;
		}

		HP = HT = 40 + d * 3;
		defenseSkill = 10 + d;
		EXP = 5;
		maxLvl = 26;
		baseSpeed = 2f;
	}

	public Variant variant() {
		return variant;
	}

	private int depthLevel() {
		return Dungeon.depth;
	}

	private boolean isRanged() {
		return variant == Variant.HUNTRESS || variant == Variant.NECROMANCER;
	}

	//*************************** 属性 ***************************

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 5, 12 + depthLevel() ) + atkMod;
	}

	@Override
	public int attackSkill( Char target ) {
		return 12 + Math.round( depthLevel() * 1.5f );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 4 + depthLevel() );
	}

	/** 变体速度：决斗家击破解锁"移速 x2"标记时翻倍（不影响攻击频率）。 */
	@Override
	public float speed() {
		float s = super.speed();
		if (buff( HeadCrabHaste.class ) != null) {
			s *= 2f;
		}
		return s;
	}

	/** 精灵变体外观（创建 sprite 后立即按变体切行）。 */
	@Override
	public CharSprite sprite() {
		CharSprite s = super.sprite();
		if (s instanceof HeadCrabSprite) {
			((HeadCrabSprite) s).setVariant( variant.ordinal() );
		}
		return s;
	}

	//*************************** 战士：濒死护盾 ***************************

	@Override
	public void damage( int dmg, Object src ) {
		super.damage( dmg, src );

		if (variant == Variant.WARRIOR && !shieldUsed && isAlive() && HP < HT * 0.5f) {
			shieldUsed = true;
			int shield = HT - HP; //已损生命值
			if (shield > 0) {
				Buff.affect( this, HeadCrabShield.class ).setShield( shield );
				if (sprite != null) {
					sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( shield ), FloatingText.SHIELDING );
				}
			}
		}
	}

	//*************************** 远程（女猎手 / 亡灵术士） ***************************

	private int rangedRange() {
		return variant == Variant.HUNTRESS ? RANGE_HUNTRESS : RANGE_NECROMANCER;
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (isRanged()) {
			return super.canAttack( enemy )
					|| (Dungeon.level.distance( pos, enemy.pos ) <= rangedRange()
						&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos);
		}
		return super.canAttack( enemy );
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		if (!isRanged()) {
			return super.doAttack( enemy );
		}

		//相邻或无视线：退回近战
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
			return super.doAttack( enemy );
		}

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			//一发在飞就只等，不再开火（玩家口径 2026-10-31「一瞬间发射几千发攻击瞬间游戏结束」）。
			//doAttack 返回 false = 等精灵动画，这期间引擎每帧都会重跑一次 act()；而精灵的 zap()
			//每被调一次就生成一颗 MagicMissile，每颗弹道各自回调 onZapComplete -> zap() 结算一次伤害。
			//结果：一发变成几十上百发弹道、每颗都造成一次伤害（d=7 的猎头蟹 8 连击打死 65 血英雄即此）。
			if (shotInFlight) {
				//兜底：动画完成事件有概率丢（易错点总结 5.1），追问 120 帧还没回调就放弃这一发并推进一拍，
				//绝不能让猎头蟹永久停在"等回调"上——它停在最小时刻会把英雄的回合一起饿死。
				if (++shotWaits >= SHOT_REENTRY_LIMIT) {
					shotInFlight = false;
					shotWaits = 0;
					com.watabou.utils.DeviceCompat.log( "HeadCrabZap", "回调丢了，放弃这一发 pos=" + pos );
					spend( TICK );
					return true;
				}
				return false;
			}
			shotInFlight = true;
			shotWaits = 0;
			sprite.zap( enemy.pos );
			return false;
		} else {
			zap();
			return true;
		}
	}

	/** 远程结算（由精灵弹道回调或直接调用；含回合消耗）。 */
	protected void zap() {
		spend( TIME_TO_ZAP );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) return;

		boolean magic = (variant == Variant.NECROMANCER);
		if (hit( this, enemy, magic )) {

			int dmg = damageRoll();
			if (magic) {
				enemy.damage( dmg, new Warlock.DarkBolt() ); //魔法伤害源
			} else {
				enemy.damageFromPhysicalAttack( dmg, this ); //物理（箭矢）
			}

			//亡灵术士：命中附加 4 层诅咒 8 回合
			if (magic && enemy.isAlive()) {
				Curse curse = Buff.affect( enemy, Curse.class );
				if (curse != null) {
					curse.curse( 4, 8f );
				}
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( "猎头蟹的飞弹击穿了你的护甲……" );
			}

		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	/** 精灵弹道动画结束回调。 */
	public void onZapComplete() {
		shotInFlight = false;
		shotWaits = 0;
		zap();
		next();
	}

	//*************************** 决斗家：破绽 ***************************

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		//命中带破绽的目标 → 下次行动瞬移破绽格攻击一次
		if (variant == Variant.DUELIST && enemy.isAlive()
				&& enemy.buff( OpeningBuff.class ) != null) {
			pendingStrike = true;
		}

		return damage;
	}

	@Override
	protected boolean act() {

		//决斗家：每 5 个自身回合刷新目标破绽
		if (variant == Variant.DUELIST) {
			if (enemy != null && enemy.isAlive() && enemySeen) {
				if (--openingCd <= 0) {
					openingCd = OPENING_INTERVAL;
					Buff.affect( enemy, OpeningBuff.class )
							.set( OPENING_DURATION, OpeningBuff.randomDirection( enemy ) );
					if (sprite != null) {
						sprite.showStatus( CharSprite.WARNING, "破绽洞察" );
					}
				}
			} else {
				openingCd = OPENING_INTERVAL;
			}
		}

		return super.act();
	}

	/**
	 * 瞬移到目标破绽方向的相邻可站格，打出一发必定命中的攻击；
	 * 命中后击破该方向破绽（目标 10% 最大生命真伤 + 自身回血 + 移速 x2）。
	 * 返回 true 表示本回合已消耗。
	 */
	private boolean tryOpeningStrike() {

		if (enemy == null || !enemy.isAlive()) return false;

		OpeningBuff ob = enemy.buff( OpeningBuff.class );
		if (ob == null) return false;

		int cell = findOpeningCell( enemy, ob );
		if (cell == -1) return false;

		//2026-11-29 统一位移拦截：被缠绕/束地时无法瞬移突袭，本回合正常行动
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			return false;
		}

		int from = pos;
		if (sprite != null) {
			sprite.jump( from, cell, 1.5f, 0.3f, null );
		}
		move( cell, false ); //瞬移语义：不消耗移动回合
		CellEmitter.get( cell ).burst( Speck.factory( Speck.DUST ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "瞬影突袭" );
			sprite.attack( enemy.pos );
		}

		spend( attackDelay() );
		Invisibility.dispel( this );

		//必定命中（跳过命中判定）
		int dmg = damageRoll();
		enemy.damageFromPhysicalAttack( dmg, this );

		if (enemy.isAlive()) {
			int dir = facingOpeningDir( enemy );
			if (dir >= 0) {
				//击破该方向破绽
				ob.breakDir( dir );

				//目标 10% 最大生命值真实伤害（白色飘字）
				int extra = Math.round( enemy.HT * BREAK_TRUE_DMG_PCT );
				if (extra > 0 && enemy.isAlive()) {
					enemy.trueDamageFloat = true;
					try {
						enemy.damage( extra, this );
					} finally {
						enemy.trueDamageFloat = false;
					}
				}

				//自身：5 回合回血（每回合 +2，共 10）+ 5 回合移速 x2
				Buff.affect( this, DuelistRegenBuff.class ).set( BREAK_REGEN_TURNS );
				Buff.affect( this, HeadCrabHaste.class ).set( BREAK_HASTE_TURNS );

				if (sprite != null) {
					sprite.showStatus( CharSprite.WARNING, "破绽击破" );
				}
			}
		}

		if (enemy == Dungeon.hero && !enemy.isAlive()) {
			Dungeon.fail( this );
			GLog.n( "猎头蟹从破绽处洞穿了你的要害……" );
		}

		return true;
	}

	/** 目标破绽方向的相邻可站格；无则返回 -1。 */
	private int findOpeningCell( Char enemy, OpeningBuff ob ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int ex = enemy.pos % w;
		int ey = enemy.pos / w;

		for (int i = 0; i < 8; i++) {
			if (!ob.hasDir( i )) continue;
			int nx = ex + OpeningBuff.DIRV[i][0];
			int ny = ey + OpeningBuff.DIRV[i][1];
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
			int cell = ny * w + nx;
			if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null) {
				return cell;
			}
		}
		return -1;
	}

	/** 判定自身是否正对目标破绽侧（相邻）；返回方向索引，无则 -1。 */
	private int facingOpeningDir( Char enemy ) {
		OpeningBuff ob = enemy.buff( OpeningBuff.class );
		if (ob == null) return -1;
		if (!Dungeon.level.adjacent( pos, enemy.pos )) return -1;

		int w = Dungeon.level.width();
		int hx = (pos % w) - (enemy.pos % w);
		int hy = (pos / w) - (enemy.pos / w);
		for (int i = 0; i < 8; i++) {
			if (OpeningBuff.DIRV[i][0] == hx && OpeningBuff.DIRV[i][1] == hy) {
				return ob.hasDir( i ) ? i : -1;
			}
		}
		return -1;
	}

	//*************************** 远程组：敌人靠近时远离 ***************************

	/** 目标贴脸（≤1 格）且在视野内 → 本回合远离（占用整回合）。 */
	private boolean tryFleeNearEnemy() {
		if (!isRanged()) return false;
		if (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos]) return false;
		if (Dungeon.level.distance( pos, enemy.pos ) > 1) return false;

		int oldPos = pos;
		if (getFurther( enemy.pos )) {
			spend( 1 / speed() );
			moveSprite( oldPos, pos );
			return true;
		}
		return false;
	}

	//*************************** 行为 ***************************

	public class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//待执行的瞬移破绽攻击优先
			if (variant == Variant.DUELIST && pendingStrike) {
				pendingStrike = false;
				if (tryOpeningStrike()) {
					return true;
				}
			}
			//远程组：贴脸先远离
			if (enemyInFOV && tryFleeNearEnemy()) {
				return true;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//*************************** 死亡 ***************************

	@Override
	public void die( Object cause ) {
		int deathCell = pos;
		super.die( cause );

		//亡灵术士：死亡后在死亡格生成一只古神幼虫（HP=1/攻击=1）
		if (variant == Variant.NECROMANCER) {
			//2026-11-11 加固：spawnLarva 含 GameScene.add + 粒子特效，跑在击杀方（渲染线程
			//animCallback / 炸弹 / 宠物）的结算栈里，任何异常都会撕掉击杀方动作收尾
			//→ 英雄停在 ready=false 整局冻结或渲染线程闪退（同绿蟑螂 2026-11-11 条目口径）。
			try {
				spawnLarva( deathCell );
			} catch (Throwable t) {
				com.watabou.noosa.Game.reportException( t );
				com.watabou.utils.DeviceCompat.log( "Mob", "HEAD CRAB larva failed: " + t );
			}
		}
	}

	private void spawnLarva( int cell ) {
		if (Dungeon.level == null) return;

		//死亡格被其他单位占据时，退化为相邻可站空格；仍无则放弃
		if (Actor.findChar( cell ) != null || !Dungeon.level.passable[cell]) {
			cell = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = pos + n;
				if (c >= 0 && c < Dungeon.level.length()
						&& Dungeon.level.passable[c] && Actor.findChar( c ) == null) {
					cell = c;
					break;
				}
			}
			if (cell == -1) return;
		}

		GodLarva larva = new GodLarva();
		larva.pos = cell;
		GameScene.add( larva );
		Dungeon.level.occupyCell( larva );

		if (larva.sprite != null) {
			larva.sprite.emitter().burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle.CURSE, 6 );
		}
	}

	/** 古神幼虫：外观/其余属性沿用原版幼虫；血量与攻击力均为 1。 */
	public static class GodLarva extends YogDzewa.Larva {
		{
			HP = HT = 1;
		}

		@Override
		public int damageRoll() {
			return 1;
		}
	}

	//*************************** 掉落 ***************************

	@Override
	public void rollToDropLoot() {
		//越级不掉落口径沿用原版
		int levelCap = Math.max( maxLvl, Dungeon.hero.maxLevel() - 1 );
		if (Dungeon.hero.lvl > levelCap + 2) return;

		//必定掉落神秘肉 x2
		for (int i = 0; i < 2; i++) {
			Dungeon.level.drop( new MysteryMeat(), pos ).sprite.drop( pos );
		}
	}

	//*************************** 文案 ***************************

	@Override
	public String name() {
		return "猎头蟹";
	}

	@Override
	public String description() {
		return "这他妈是啥东西，借鉴那个地牢了自己说\n\n"
				+ "它的躯壳上寄生着不同职业的头颅，并随寄生者获得各异的能力——\n"
				+ "_战士_：濒死时以已损生命凝聚护盾，出手更为凶狠；\n"
				+ "_女猎手_：行走于草丛而不惊动草木，以远程射击撕咬猎物；\n"
				+ "_决斗家_：洞察破绽，瞬影突袭，从破绽处重创对手；\n"
				+ "_亡灵术士_：发射诅咒飞弹；死亡后孵化蛆虫。谁把蛆放这儿了";
	}

	//*************************** 持久化 ***************************

	private static final String VARIANT         = "variant";
	private static final String ATK_MOD         = "atk_mod";
	private static final String SHIELD_USED     = "shield_used";
	private static final String OPENING_CD      = "opening_cd";
	private static final String PENDING_STRIKE  = "pending_strike";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VARIANT, variant.name() );
		bundle.put( ATK_MOD, atkMod );
		bundle.put( SHIELD_USED, shieldUsed );
		bundle.put( OPENING_CD, openingCd );
		bundle.put( PENDING_STRIKE, pendingStrike );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );

		if (bundle.contains( VARIANT )) {
			try {
				variant = Variant.valueOf( bundle.getString( VARIANT ) );
			} catch (IllegalArgumentException e) {
				variant = Variant.WARRIOR;
			}
		} else {
			variant = Variant.WARRIOR;
		}
		atkMod          = bundle.getInt( ATK_MOD );
		shieldUsed      = bundle.getBoolean( SHIELD_USED );
		openingCd       = bundle.contains( OPENING_CD ) ? bundle.getInt( OPENING_CD ) : OPENING_INTERVAL;
		pendingStrike   = bundle.getBoolean( PENDING_STRIKE );

		//读档后若精灵已创建，同步变体外观
		if (sprite instanceof HeadCrabSprite) {
			((HeadCrabSprite) sprite).setVariant( variant.ordinal() );
		}
	}
}