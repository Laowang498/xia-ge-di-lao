/*
 * 亡灵灯笼·亡灵召唤的召唤物（友军）。
 * - 变体（variant）决定外观与数值：0 僵尸 / 1 僵尸狗 / 2 BOOM僵尸 / 3 装甲僵尸 / 4 巨人。
 * - 友军 AI 复用 Mob 基类（chooseEnemy 对 ALLY 阵营正常工作：自动索敌 ENEMY 阵营）；
 *   创建时设 alignment=ALLY、state=HUNTING。
 * - 死亡不给经验/掉落（EXP=0、lootChance=0，且 AllyBuff 机制天然如此）。
 * - 持续 20 回合后消失（SummonDuration，走"淡出移除"而非死亡，避免任何死亡特效）。
 * - 阵营持久化：对齐使用 Mob 基类 AI（chooseEnemy 对 ALLY 阵营正常工作）；
 *   换层/切屏会把本层单位重新序列化再还原，而 Char.restoreFromBundle 只经 Buff.attachTo 还原阵营，
 *   SummonDuration 是普通 Buff（非 AllyBuff）→ 必须在 restoreFromBundle 里重新设回 ALLY，
 *   否则友军还原后阵营回落到基类默认的 ENEMY（切屏即变敌人的根因）。
 * - 巨人变体（V_GIANT）完整复刻巨人僵尸的攻击 AI：普攻蓄力砸（朝敌方向面前 2 格标记 -> 下回合落石）
 *   + 践踏（冷却好且敌 <=2 格时，标记自身周围半径 2 格 -> 下回合按当前 pos 重算同一范围结算）；
 *   复刻自 GiantZombie，但**不含"扔僵尸"**（友军不应给敌方增援）。蓄力标记中不可被打断（麻痹仅暂停推进）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BoomZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeavyZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieDogSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class LanternSummon extends Mob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	public static final int V_ZOMBIE  = 0; //僵尸
	public static final int V_DOG     = 1; //僵尸狗
	public static final int V_BOOM    = 2; //BOOM僵尸
	public static final int V_ARMORED = 3; //装甲僵尸（重装僵尸）
	public static final int V_GIANT   = 4; //巨人（巨人僵尸）

	//召唤持续时间（回合）
	public static final int DURATION = 20;

	public int variant = V_ZOMBIE;

	//===== 巨人变体专属：蓄力砸/践踏状态（复刻 GiantZombie；不含扔僵尸） =====
	//蓄力类型: 0=无 1=普攻蓄力砸 2=践踏
	private int chargeType = 0;
	//蓄力阶段: 0=无 1=已标记(待下回合结算)
	private int chargeStage = 0;
	//标记格集合(普攻=面前2格; 践踏标记期=8邻格)
	private ArrayList<Integer> markedCells = new ArrayList<>();
	//践踏冷却(初始4, 每次践踏后置8)
	private float stompCooldown = 4f;
	//结算幂等标记: 无论动画回调还是兜底路径, 每次蓄力只结算一次
	private boolean settled = false;

	{
		spriteClass = ZombieSprite.class;

		HP = HT = 36;
		defenseSkill = 7;

		EXP = 0;
		maxLvl = 0;
		lootChance = 0f;

		properties.add(Property.UNDEAD);
	}

	/** 巨人化天赋提供的最大生命值加成（与宠物史莱姆同口径：+30）。 */
	public static final int GIANTIZE_HT_BONUS = 30;

	/** 按变体设置外观与数值（召唤方在 add 之前调用）。 */
	public void setVariant( int v ) {
		this.variant = v;
		int baseHp;
		switch (v) {
			case V_DOG:
				spriteClass = ZombieDogSprite.class;
				baseHp = 15;
				defenseSkill = 12;
				break;
			case V_BOOM:
				spriteClass = BoomZombieSprite.class;
				baseHp = 50;
				defenseSkill = 4;
				break;
			case V_ARMORED:
				spriteClass = HeavyZombieSprite.class;
				baseHp = 50;
				defenseSkill = 12;
				break;
			case V_GIANT:
				spriteClass = GiantZombieSprite.class;
				baseHp = 100;
				defenseSkill = 9;
				properties.add(Property.LARGE);
				break;
			default:
				spriteClass = ZombieSprite.class;
				baseHp = 36;
				defenseSkill = 7;
				break;
		}
		//巨人化天赋：+30 最大生命值（与宠物同套：伤害 ×1.25、攻速 ÷1.5 见 damageRoll/attackDelay）
		HP = HT = baseHp + giantizeHtBonus();
	}

	/** 巨人化天赋生效时 +30 最大生命，否则 0。 */
	public static int giantizeHtBonus() {
		return Dungeon.hasLegendTalent( LegendTalent.GIANTIZE ) ? GIANTIZE_HT_BONUS : 0;
	}

	@Override
	public int damageRoll() {
		int dmg;
		switch (variant) {
			case V_DOG:     dmg = Random.NormalIntRange(4, 17); break;
			case V_BOOM:    dmg = Random.NormalIntRange(4, 12); break;
			case V_ARMORED: dmg = Random.NormalIntRange(6, 16); break;
			case V_GIANT:   dmg = Random.NormalIntRange(10, 22); break;
			default:        dmg = Random.NormalIntRange(3, 13); break;
		}
		//巨人化天赋：伤害 +25%（与宠物史莱姆同套）
		if (Dungeon.hasLegendTalent( LegendTalent.GIANTIZE )) {
			dmg = Math.round( dmg * 1.25f );
		}
		return dmg;
	}

	//巨人化天赋：攻速 +50%（攻击间隔 ÷1.5）
	@Override
	public float attackDelay() {
		if (Dungeon.hasLegendTalent( LegendTalent.GIANTIZE )) {
			return super.attackDelay() / 1.5f;
		}
		return super.attackDelay();
	}

	/** 变体名（信息页标题；缺省消息条目会导致 "!!!NO TEXT FOUND!!!"）。 */
	@Override
	public String name() {
		String key;
		switch (variant) {
			case V_DOG:     key = "name_dog"; break;
			case V_BOOM:    key = "name_boom"; break;
			case V_ARMORED: key = "name_armored"; break;
			case V_GIANT:   key = "name_giant"; break;
			default:        key = "name_zombie"; break;
		}
		return Messages.get( this, key );
	}

	@Override
	public int attackSkill( Char target ) {
		switch (variant) {
			case V_DOG:     return 15;
			case V_ARMORED: return 15;
			case V_GIANT:   return 15;
			case V_BOOM:    return 14;
			default:        return 13;
		}
	}

	@Override
	public int drRoll() {
		switch (variant) {
			case V_ARMORED: return Random.NormalIntRange(2, 8);
			case V_GIANT:   return Random.NormalIntRange(0, 2);
			default:        return Random.NormalIntRange(0, 2);
		}
	}

	//=========== 巨人变体：复刻巨人僵尸的攻击 AI（蓄力砸 + 践踏；不含扔僵尸） ============

	//攻击范围2格(践踏触发距离; 普攻标记面前2格)
	@Override
	protected boolean canAttack( Char enemy ) {
		if (variant == V_GIANT) {
			return Dungeon.level.distance( pos, enemy.pos ) <= 2;
		}
		return super.canAttack( enemy );
	}

	@Override
	protected boolean act() {
		if (variant != V_GIANT) {
			return super.act();
		}

		//沉默（2026-12-01）：蓄力砸/践踏属于主动技能；蓄力中的标记立即作废，践踏冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			cancelCharge();
		}

		//蓄力结算回合: 优先级最高, 不可被打断(麻痹时暂停推进但不重置)
		if (chargeStage == 1 && paralysed <= 0) {
			return resolveCharge();
		}

		boolean result = super.act();

		//麻痹: 保留蓄力进度, 不推进践踏冷却
		if (paralysed > 0) {
			return result;
		}

		//践踏冷却递减(每次行动-1；沉默期间停表)
		if (stompCooldown > 0 && !silenced) {
			stompCooldown--;
		}

		return result;
	}

	@Override
	public void interruptChargingSkill() {
		cancelCharge();
	}

	/** 清空蓄力标记（冷却值保留，不返还）。 */
	private void cancelCharge() {
		if (chargeStage == 0 && markedCells.isEmpty()) {
			return;
		}
		chargeType = 0;
		chargeStage = 0;
		markedCells.clear();
		clearWarnFx();
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (variant != V_GIANT) {
			return super.doAttack( enemy );
		}
		//沉默（2026-12-01）：不得进入蓄力砸/践踏，退回普通近战
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			cancelCharge();
			return super.doAttack( enemy );
		}
		//优先级: 践踏(冷却好且敌<=2格) > 普攻蓄力砸
		if (stompCooldown <= 0 && Dungeon.level.distance( pos, enemy.pos ) <= 2) {
			return startStomp();
		}
		return startSlam( enemy );
	}

	//普攻标记回合: 朝敌人方向面前连续2格
	private boolean startSlam( Char enemy ) {
		beginCharge( 1, frontCells( enemy.pos ) );
		return true;
	}

	//践踏标记回合: 标记自身周围半径2的通行格(与结算伤害范围一致), 冷却置8
	private boolean startStomp() {
		stompCooldown = 8f;
		beginCharge( 2, areaCells( pos, 2 ) );
		return true;
	}

	//统一进入蓄力标记: 粒子警示 + 提示 + 消耗本回合
	private void beginCharge( int type, ArrayList<Integer> cells ) {
		chargeType = type;
		chargeStage = 1;
		markedCells = cells;
		warnFx( markedCells );
		if (Dungeon.level.heroFOV[pos]) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
			GLog.n( Messages.get( this, type == 2 ? "warn_stomp" : "warn_slam" ) );
		}
		if (sprite instanceof GiantZombieSprite) {
			((GiantZombieSprite) sprite).playCharge();
		}
		spend( attackDelay() );
	}

	//蓄力结算回合: 按类型执行伤害/范围扩展
	private boolean resolveCharge() {
		int type = chargeType;
		chargeType = 0;
		chargeStage = 0;
		settled = false;

		//践踏: 按当前pos重算半径2的通行格(标记后它还会移动, 落点跟着它走)
		if (type == 2) {
			markedCells = areaCells( pos, 2 );
		}

		final ArrayList<Integer> cells = markedCells;
		markedCells = new ArrayList<>();

		if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[pos]) {
			//可见: 播砸落动画, 动画完成回调结算(幂等)
			final int animCell = cells.isEmpty() ? pos : cells.get( cells.size() / 2 );
			sprite.attack( animCell, new Callback() {
				@Override
				public void call() {
					settleSlam( cells );
				}
			} );
			return false;
		} else {
			//不可见: 直接结算
			settleSlam( cells );
			return true;
		}
	}

	//砸落结算(幂等): 标记格内异阵营单位受伤 + 震屏 + 落石音效 + 解除暴露 + 消耗回合
	private void settleSlam( ArrayList<Integer> cells ) {
		if (settled) {
			return;
		}
		settled = true;
		for (int cell : cells) {
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != this && ch.alignment != alignment) {
				try {
					ch.damage( damageRoll(), this );
					if (ch == Dungeon.hero && !ch.isAlive()) {
						Statistics.qualifiedForBossChallengeBadge = false;
						Statistics.bossScores[0] -= 100;
					}
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
				}
			}
		}
		slamFx();
		Invisibility.dispel( this );
		spend( attackDelay() );
		next();
	}

	//砸落演出: 警示格爆发 + 震屏 + 落石音效
	private void slamFx() {
		if (sprite instanceof GiantZombieSprite) {
			((GiantZombieSprite) sprite).triggerWarn();
		}
		PixelScene.shake( 3, 0.5f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
	}

	//面前8向连续2格: 正斜角(横纵差值相等)保持斜向, 否则取主轴(水平/垂直); 逐格校验通行(撞墙截断);
	//敌格未被覆盖(非对称斜向位置)时末格替换为敌格, 保证斜角位置也能瞄准命中
	private ArrayList<Integer> frontCells( int targetCell ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int fx = targetCell % w;
		int fy = targetCell / w;
		int px = pos % w;
		int py = pos / w;
		int dx = Integer.signum( fx - px );
		int dy = Integer.signum( fy - py );
		if (Math.abs( fx - px ) > Math.abs( fy - py )) {
			dy = 0;
		} else if (Math.abs( fx - px ) < Math.abs( fy - py )) {
			dx = 0;
		}
		for (int i = 1; i <= 2; i++) {
			int cell = pos + dx * i + dy * i * w;
			if (cell < 0 || cell >= Dungeon.level.length()) break;
			if (!Dungeon.level.passable[cell]) break;
			cells.add( cell );
		}
		//兜底: 敌人格必须被标记覆盖
		if (!cells.contains( targetCell )) {
			if (cells.isEmpty()) {
				cells.add( targetCell );
			} else {
				cells.set( cells.size() - 1, targetCell );
			}
		}
		return cells;
	}

	//以center为中心、切比雪夫距离<=dist的通行格集合
	private ArrayList<Integer> areaCells( int center, int dist ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		for (int dy = -dist; dy <= dist; dy++) {
			for (int dx = -dist; dx <= dist; dx++) {
				int cell = center + dx + dy * w;
				if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]) {
					cells.add( cell );
				}
			}
		}
		return cells;
	}

	private void warnFx( ArrayList<Integer> cells ) {
		if (sprite instanceof GiantZombieSprite) {
			((GiantZombieSprite) sprite).warnCells( cells );
		}
	}

	private void clearWarnFx() {
		if (sprite instanceof GiantZombieSprite) {
			((GiantZombieSprite) sprite).clearWarn();
		}
	}

	//死亡清理: 清除警示粒子（巨人变体蓄力标记中被打死时）
	@Override
	public void die( Object cause ) {
		clearWarnFx();
		super.die( cause );
	}

	//=========== 序列化 ============
	private static final String VARIANT      = "variant";
	private static final String CHARGE_TYPE  = "ls_charge_type";
	private static final String CHARGE_STAGE = "ls_charge_stage";
	private static final String MARKED_CELLS = "ls_marked_cells";
	private static final String STOMP_CD     = "ls_stomp_cooldown";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VARIANT, variant );
		bundle.put( CHARGE_TYPE, chargeType );
		bundle.put( CHARGE_STAGE, chargeStage );
		int[] cells = new int[markedCells.size()];
		for (int i = 0; i < cells.length; i++) {
			cells[i] = markedCells.get( i );
		}
		bundle.put( MARKED_CELLS, cells );
		bundle.put( STOMP_CD, stompCooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		int savedHP = HP; //super 已从存档恢复当前血量
		//数值在构造时已按默认档设置，读档后按持久化变体重建属性与精灵
		setVariant( bundle.contains( VARIANT ) ? bundle.getInt( VARIANT ) : V_ZOMBIE );
		//setVariant 内 HP = HT 会把血量重置为满血，这里还原存档血量，避免每次读档回满血
		HP = Math.max( 1, Math.min( HT, savedHP ) );

		//换层/切屏会把本层单位重新序列化再还原：Char.restoreFromBundle 仅靠 Buff.attachTo 还原阵营，
		//而本类计时器 SummonDuration 是普通 Buff -> 阵营会回落到基类默认的 ENEMY。
		//灯笼召唤物恒为友军，此处必须重新设回 ALLY（切屏即变敌人的根因）。
		alignment = Char.Alignment.ALLY;

		chargeType = bundle.getInt( CHARGE_TYPE );
		chargeStage = bundle.getInt( CHARGE_STAGE );
		markedCells.clear();
		//旧存档可能没有该键（字段后加）：缺省视为空，否则 getIntArray 返回 null 会在 for-each 处崩溃
		if (bundle.contains( MARKED_CELLS )) {
			for (int cell : bundle.getIntArray( MARKED_CELLS )) {
				markedCells.add( cell );
			}
		}
		stompCooldown = bundle.contains( STOMP_CD ) ? bundle.getFloat( STOMP_CD ) : 4f;

		//读档恢复警示粒子(标记中被保存)
		if (chargeStage == 1 && !markedCells.isEmpty()) {
			warnFx( markedCells );
			if (sprite instanceof GiantZombieSprite) {
				((GiantZombieSprite) sprite).playCharge();
			}
		}
	}

	//=========== 召唤持续时间：20 回合后消失（非死亡） ============
	public static class SummonDuration extends Buff {

		private int turns = 0;

		@Override
		public boolean act() {
			spend( TICK );

			if (!(target instanceof LanternSummon) || !target.isAlive()) {
				detach();
				return true;
			}

			turns++;
			if (turns >= DURATION) {
				vanish( (Mob) target );
				detach();
			}
			return true;
		}

		//淡出移除（不触发掉落/死亡特效）
		private static void vanish( Mob mob ) {
			if (mob.sprite != null) {
				CellEmitter.get( mob.pos ).burst( Speck.factory( Speck.LIGHT ), 5 );
				mob.sprite.killAndErase();
			}
			if (Dungeon.level != null) {
				Dungeon.level.mobs.remove( mob );
			}
			Actor.remove( mob );
			Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ZAP );
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turns = bundle.getInt( TURNS );
		}
	}
}