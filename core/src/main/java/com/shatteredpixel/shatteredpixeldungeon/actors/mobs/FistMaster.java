/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拳法大师（2026-11-04）：武僧大师（Senior）的变种怪。
 * - 刷新：Level.createMob 唯一出口处，凡刷出武僧大师 30% 概率替换为本怪；
 *   仅困难词条挑战（词条挑战+更难开关）/精英强敌挑战下生效，普通模式永不生成。
 * - 数值/特性：完全继承武僧大师（HP70/防30/攻16~25/攻速减半/凝神闪避/掉落馅饼）。
 *
 * 怒吼（同黑暗兽人小骑士，仅困难词条挑战/精英强敌）：
 *   血量从 >=15% 跌破 15% 时怒吼——移除过量伤害（血量钳制 15%）、移除自身全部负面BUFF、
 *   获得延迟伤害buff（矮人王三阶段同款：一切伤害进池每回合结算 10%，期间封禁回血）；
 *   脱战后（下回合）再次怒吼，移除该BUFF并净化剩余池值，血量恢复至 20%；可重复触发。
 *
 * 技能·识破（初始冷却 2 回合 / 冷却 9 回合）：
 *   标记玩家一个方向上的破绽 8 回合（复用破绽光条特效，红色调）；
 *   任意怪物从该方向相邻近战命中玩家即击破：对玩家造成 15% 最大生命值的真实伤害；
 *   击破后拳法大师获得击破瞬间玩家的攻速/移速快照（3 回合），并在 5 回合内恢复 15 点血量；
 *   净化屏障可移除已挂标记；魔法屏障/魔法免疫使标记无法施加（仍消耗冷却）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.OpeningGlow;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FistMasterSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;

import java.util.ArrayList;

public class FistMaster extends Senior {

	//识破：初始冷却 2 回合 / 发动后置 9 回合；标记持续 8 回合
	private static final int INSIGHT_INITIAL_CD = 2;
	private static final int INSIGHT_COOLDOWN = 9;
	public static final int INSIGHT_DURATION = 8;
	//击破真实伤害：15% 玩家最大生命值
	public static final float BREAK_HP_PCT = 0.15f;
	//击破奖励：3 回合攻速/移速快照；5 回合内恢复共 15 点血量（每回合 3 点）
	public static final int EMPOWER_TURNS = 3;
	public static final int REGEN_TURNS = 5;
	public static final int REGEN_TOTAL = 15;

	{
		spriteClass = FistMasterSprite.class;
		//2026-11-06 玩家口径：血量提升 20 点（武僧大师 70 → 90）
		HP = HT = 90;
	}

	//=========================== 2026-11-06 玩家口径 ===========================
	/** 每次攻击累积的命中加成层数（每层 +10%，战斗结束清零）。 */
	private int accuracyStacks = 0;
	/** 每次攻击叠加的命中比例。 */
	public static final float ACC_STACK = 0.1f;
	/** 怒吼后获得的「免费移动」次数（移动不消耗回合，直到战斗结束或次数用完）。 */
	private int freeMoves = 0;
	/** 本次 move 正在消耗免费次数（spend 需要被吞掉）。 */
	private boolean suppressSpend = false;

	/** 每次攻击后叠加 1 层命中（可叠加，战斗结束清零）。 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean hit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (enemy != null && isAlive()) {
			accuracyStacks++;
		}
		return hit;
	}

	@Override
	public int attackSkill( Char target ) {
		int base = super.attackSkill( target );
		return Math.round( base * (1f + ACC_STACK * accuracyStacks) );
	}

	/** 免费移动：怒吼给的 3 次机会，移动时吞掉回合消耗。 */
	@Override
	public void move( int step, boolean travelling ) {
		if (freeMoves > 0 && step != 0 && isAlive()) {
			freeMoves--;
			suppressSpend = true;
			try {
				super.move( step, travelling );
			} finally {
				suppressSpend = false;
			}
			return;
		}
		super.move( step, travelling );
	}

	@Override
	protected void spend( float time ) {
		if (suppressSpend) return;
		super.spend( time );
	}

	//识破剩余冷却
	private int insightCooldown = INSIGHT_INITIAL_CD;
	//脱战持续回合数
	private int outOfCombatTurns = 0;
	//怒吼·延迟伤害生效中（困难词条/精英强敌专属）
	private boolean rageActive = false;

	/** 怒吼机制是否启用：困难词条挑战（词条挑战+更难开关）或精英强敌挑战。 */
	private static boolean rageEligible() {
		return (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && SPDSettings.harderAffixChallenge())
				|| Dungeon.isChallenged( Challenges.CHAMPION_ENEMIES );
	}

	/** 是否处于交战状态（与玩家互相交战）——脱战判定与怒吼第二次触发共用。 */
	public boolean inCombat() {
		return state == HUNTING && enemy != null && enemy.isAlive();
	}

	//识破击破奖励期间：攻速/移速与玩家快照一致
	@Override
	public float attackDelay() {
		InsightEmpower b = buff( InsightEmpower.class );
		if (b != null) return b.atkDelay();
		return super.attackDelay();
	}

	@Override
	public float speed() {
		InsightEmpower b = buff( InsightEmpower.class );
		if (b != null) return b.moveSpeed();
		return super.speed();
	}

	@Override
	protected boolean act() {

		//沉默（2026-12-01）：识破属于主动技能，沉默期间冷却停表
		if (paralysed == 0 && insightCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			insightCooldown--;
		}

		if (inCombat()) {
			outOfCombatTurns = 0;
		} else {
			outOfCombatTurns++;
			//战斗结束：命中加成层数与怒吼给的免费移动次数一并清零（"直到战斗结束"）
			accuracyStacks = 0;
			freeMoves = 0;
		}

		//怒吼·第二次：延迟伤害生效期间脱战后（下回合）→ 净化并恢复血量至 20%
		if (rageActive && !inCombat() && outOfCombatTurns >= 1) {
			endRage();
		}

		//技能·识破
		if (canInsight()) {
			castInsight();
		}

		return super.act();
	}

	//=========================== 技能·识破 ===========================

	/** 识破是否可用：冷却结束、目标为玩家、处于交战（沉默期间不可施放）。 */
	private boolean canInsight() {
		return insightCooldown <= 0
				&& paralysed == 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)
				&& state == HUNTING
				&& enemy == Dungeon.hero
				&& enemy != null
				&& enemy.isAlive();
	}

	private void castInsight() {
		Hero hero = (Hero) enemy;

		insightCooldown = INSIGHT_COOLDOWN;
		spend( 1f );
		Invisibility.dispel( this );

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "insight" ) );
		}

		//魔法屏障 / 净化屏障 / 魔法免疫：标记无法施加（仍消耗回合与冷却）
		if (hero.buff( ArmorShieldBuff.class ) != null
				|| hero.buff( MagicImmune.class ) != null
				|| hero.buff( PurifyBarrierBuff.class ) != null) {
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "immune" ) );
			}
			return;
		}

		int dir = OpeningBuff.randomDirection( hero );
		Buff.affect( hero, InsightMark.class ).set( INSIGHT_DURATION, dir, id() );
	}

	/**
	 * 识破击破钩子（Char.attack 命中结算调用）：任意怪物近战命中玩家且方向吻合 → 击破。
	 * 击破：玩家受 15% 最大生命值真实伤害；施术拳法大师获得攻速/移速快照与回血。
	 */
	public static void onMobStrikeOpening( Mob attacker, Hero hero ) {
		if (attacker == null || hero == null || !hero.isAlive() || Dungeon.level == null) return;
		InsightMark mark = hero.buff( InsightMark.class );
		if (mark == null) return;
		if (!Dungeon.level.adjacent( attacker.pos, hero.pos )) return;

		//方向：攻击者相对玩家的 8 方向索引
		Point ap = Dungeon.level.cellToPoint( attacker.pos );
		Point hp = Dungeon.level.cellToPoint( hero.pos );
		int dx = ap.x - hp.x, dy = ap.y - hp.y;
		for (int i = 0; i < 8; i++) {
			if (OpeningBuff.DIRV[i][0] == dx && OpeningBuff.DIRV[i][1] == dy) {
				if (mark.hasDir( i )) {
					mark.breakOpen( attacker );
				}
				return;
			}
		}
	}

	//=========================== 怒吼·延迟伤害（困难词条/精英强敌专属） ===========================

	@Override
	public void damage( int dmg, Object src ) {

		//怒吼·延迟伤害（口径同矮人王三阶段）；延迟结算自身不再入池，否则池值被静默吞掉
		if (isAlive() && dmg > 0 && rageEligible()) {
			boolean deferredTick = src instanceof Viscosity.DeferedDamage;
			if (rageActive && !deferredTick) {
				Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
				deferred.extend( dmg );
				if (sprite != null) {
					sprite.showStatus( CharSprite.WARNING, Messages.get( Viscosity.class, "deferred", dmg ) );
				}
				return;
			} else if (!rageActive && HP > 0
					&& HP * 100 >= HT * 15 && (HP - dmg) * 100 < HT * 15) {
				//血量从 >=15% 跌破 15%：移除过量伤害（钳制 15%）→ 怒吼 → 清负面 → 进入延迟伤害状态
				int floorHP = Math.max( 1, Math.round( HT * 0.15f ) );
				dmg = Math.max( 0, HP - floorHP );
				beginRage();
			}
		}

		super.damage( dmg, src );
	}

	/** 第一次怒吼：移除自身全部负面BUFF，进入延迟伤害状态。 */
	private void beginRage() {
		rageActive = true;
		//2026-11-06 玩家口径：怒吼时获得 3 次免费移动（不消耗回合），直到战斗结束
		freeMoves = 3;
		for (Buff b : buffs()) {
			if (b.type == Buff.buffType.NEGATIVE) {
				b.detach();
			}
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "roar" ) );
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
	}

	/** 第二次怒吼：移除延迟伤害buff并净化剩余池值，血量恢复至 20%（可重复触发）。 */
	private void endRage() {
		rageActive = false;
		Buff.detach( this, Viscosity.DeferedDamage.class );
		HP = Math.max( HP, Math.max( 1, Math.round( HT * 0.20f ) ) );
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "roar_purify" ) );
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
	}

	//=========================== 存档 ===========================

	private static final String INSIGHT_CD = "insight_cooldown";
	private static final String OUT_OF_COMBAT = "out_of_combat_turns";
	private static final String RAGE_ACTIVE = "rage_active";
	private static final String ACC_STACKS = "acc_stacks";
	private static final String FREE_MOVES = "free_moves";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INSIGHT_CD, insightCooldown );
		bundle.put( OUT_OF_COMBAT, outOfCombatTurns );
		bundle.put( RAGE_ACTIVE, rageActive );
		bundle.put( ACC_STACKS, accuracyStacks );
		bundle.put( FREE_MOVES, freeMoves );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		insightCooldown = bundle.getInt( INSIGHT_CD );
		outOfCombatTurns = bundle.getInt( OUT_OF_COMBAT );
		rageActive = bundle.getBoolean( RAGE_ACTIVE );
		accuracyStacks = bundle.getInt( ACC_STACKS );
		freeMoves = bundle.getInt( FREE_MOVES );
	}

	//=========================== 识破破绽标记（挂玩家） ===========================

	/**
	 * 玩家身上的破绽标记：单方向、8 回合；任意怪物从该方向近战命中即击破。
	 * 净化屏障实时移除；复用破绽光条特效（OpeningGlow，红色调）。
	 */
	public static class InsightMark extends Buff {

		private int left = 0;
		//相对玩家的破绽方向（0~7，OpeningBuff.DIRV）
		private int dir = -1;
		//施术拳法大师的 Actor id（读档后按 id 回查；找不到则击破无奖励）
		private int casterId = 0;

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		public void set( int turns, int direction, int caster ) {
			left = turns;
			dir = direction;
			casterId = caster;
			fx( true );
		}

		public boolean hasDir( int d ) {
			return d == dir;
		}

		@Override
		public boolean act() {
			//净化屏障：实时移除已挂标记
			if (target != null && target.buff( PurifyBarrierBuff.class ) != null) {
				detach();
				return true;
			}
			//光条丢失兜底重建（读档/场景切换）
			if (left > 0 && glows.isEmpty()) {
				startGlows();
			}
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private void breakOpen( Mob attacker ) {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			detach();
			if (hero == null || !hero.isAlive()) return;

			int dmg = Math.round( hero.HT * BREAK_HP_PCT );
			if (dmg > 0) {
				hero.trueDamageFloat = true;
				try {
					hero.damage( dmg, attacker );
				} finally {
					hero.trueDamageFloat = false;
				}
			}

			//击破奖励归施术拳法大师（读档后按 id 回查）
			Actor caster = Actor.findById( casterId );
			if (caster instanceof FistMaster && ((FistMaster) caster).isAlive()) {
				FistMaster master = (FistMaster) caster;
				Buff.affect( master, InsightEmpower.class ).set( hero.attackDelay(), hero.speed() );
				Buff.affect( master, InsightRegen.class ).set( REGEN_TURNS );
			}
		}

		//实时光条（同 OpeningBuff 模式）
		private final ArrayList<OpeningGlow> glows = new ArrayList<>();

		private void startGlows() {
			stopGlows();
			if (target != null && target.isAlive() && target.sprite != null && dir >= 0 && dir < 8) {
				OpeningGlow g = new OpeningGlow( target, dir );
				GameScene.effect( g );
				if (g.parent != null) glows.add( g );
			}
		}

		private void stopGlows() {
			for (OpeningGlow g : glows) {
				if (g != null) g.killAndErase();
			}
			glows.clear();
		}

		@Override
		public void fx( boolean on ) {
			if (on) startGlows();
			else stopGlows();
		}

		@Override
		public void detach() {
			stopGlows();
			super.detach();
		}

		@Override
		public int icon() {
			return BuffIndicator.OPENING;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.35f, 0.25f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, (left / (float) Math.max( 1, INSIGHT_DURATION )) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( left );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", left, dirName() );
		}

		private String dirName() {
			String[] names = {"上", "右上", "右", "右下", "下", "左下", "左", "左上"};
			return (dir >= 0 && dir < 8) ? names[dir] : "?";
		}

		private static final String LEFT = "left";
		private static final String DIR = "dir";
		private static final String CASTER = "caster_id";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
			bundle.put( DIR, dir );
			bundle.put( CASTER, casterId );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getInt( LEFT );
			dir = bundle.getInt( DIR );
			casterId = bundle.getInt( CASTER );
		}
	}

	//=========================== 击破奖励：攻速/移速快照（挂拳法大师） ===========================

	/** 击破破绽后获得：攻击间隔与移动速度 = 击破瞬间玩家快照，持续 3 回合。 */
	public static class InsightEmpower extends Buff {

		private float atkDelay = 1f;
		private float moveSpeed = 1f;
		private int left = 0;

		{
			type = buffType.POSITIVE;
		}

		public void set( float atk, float spd ) {
			atkDelay = atk;
			moveSpeed = spd;
			left = EMPOWER_TURNS;
		}

		public float atkDelay() {
			return atkDelay;
		}

		public float moveSpeed() {
			return moveSpeed;
		}

		@Override
		public boolean act() {
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.UPGRADE;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.9f, 0.3f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, (left / (float) Math.max( 1, EMPOWER_TURNS )) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( left );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", left, atkDelay, moveSpeed );
		}

		private static final String LEFT = "left";
		private static final String ATK = "atk_delay";
		private static final String SPD = "move_speed";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
			bundle.put( ATK, atkDelay );
			bundle.put( SPD, moveSpeed );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getInt( LEFT );
			atkDelay = bundle.getFloat( ATK );
			moveSpeed = bundle.getFloat( SPD );
		}
	}

	//=========================== 击破奖励：回气（挂拳法大师） ===========================

	/** 击破破绽后获得：5 回合内恢复共 15 点血量（每回合 3 点）；怒吼延迟伤害期间封禁回血。 */
	public static class InsightRegen extends Buff {

		private int left = 0;

		{
			type = buffType.POSITIVE;
		}

		public void set( int turns ) {
			left = turns;
		}

		@Override
		public boolean act() {
			if (target instanceof FistMaster) {
				FistMaster m = (FistMaster) target;
				if (!m.rageActive && m.HP < m.HT) {
					int heal = Math.min( REGEN_TOTAL / REGEN_TURNS, m.HT - m.HP );
					m.HP += heal;
					if (m.sprite != null && Dungeon.level != null && Dungeon.level.heroFOV[m.pos]) {
						m.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
			}
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, (left / (float) Math.max( 1, REGEN_TURNS )) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( left );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", left, REGEN_TOTAL / REGEN_TURNS );
		}

		private static final String LEFT = "left";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getInt( LEFT );
		}
	}
}
