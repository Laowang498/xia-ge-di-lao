/*
 * 黑暗触手（DarkTentacle）—— 2026-11-13 玩家口径新增稀有怪（18~19 / 21~24 层，4% 补位）。
 *
 * 属性：血量 100（绝命精英 ×2 → 200，走 Mob.applyEliteBoost 统一公式）
 *      / 攻击 13~13（每次攻击行动三连击） / 防御 0 / 闪避 0 / 命中 50 / EXP 15。
 *
 * 特性：
 *  - 虚空三连击：每次攻击行动连续攻击三次，每次都以自身为中心 1 格（8 邻格）内所有敌人
 *    独立判定命中（攻击特效 = 顶端旋转一圈 + DarkRingFx 环形波纹）。
 *  - 虚空不灭：未被控制时，任何"攻击行为"伤害（物理/魔法/其他攻击及其附伤）都杀不死它——
 *    结算前把血量设为"将要损失的血量+1"，结算后恒剩 1 血。
 *    "控制"= 眩晕/麻痹/冰冻/定身/沉睡/催眠/魅惑/恐惧/眩晕目标/混乱（以及时停气泡）。
 *    非攻击行为伤害（爆炸/毒/流血/燃烧/陷阱等）不享受保护，可直接击杀；
 *    其中爆炸（Bomb 系）在潜地时同样有效（潜地唯一打得到的伤害）。
 *  - 潜地：脱战（视野内无敌人）且未被灵视/探地显型时潜入地面——精灵隐藏、原地只冒黑色粒子，
 *    完全免疫任何非爆炸伤害；潜地不免疫控制，被控制时强制显型。
 *    玩家进入其攻击范围（相邻）→ 显型战斗；灵视（TrueSight buff）存续期间本层个体保持显型；
 *    探地卷轴（ScrollOfMagicMapping）读后该个体整层显型；显型脱战后重新潜入。
 *  - 虚空挪移：自身无法移动，但每 4 回合可标记目标附近 1 格（"!"预警），下回合传送到该位置。
 *  - 坠崖增殖：自身坠入悬崖（Chasm.mobFall → die(Chasm.class)）后，在 4 格范围召唤
 *    2 个全新的满血黑暗触手（召唤体不受自然刷出限制；整层同时存在上限 4 只防连锁）。
 *  - 击杀奖励：死亡后恢复玩家 13 点生命（坠崖死亡不给奖励）；无物品掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.TrueSight;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.DarkRingFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkTentacleSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DarkTentacle extends Mob {

	/** 整层黑暗触手（含坠崖召唤体）同时存在上限，防止连锁坠崖无限增殖。 */
	public static final int MAX_PER_FLOOR = 4;

	/** 每次攻击行动的连击次数（每次都对 1 格范围所有敌人独立判定命中）。 */
	public static final int STRIKES_PER_ATTACK = 3;

	/** 虚空挪移：标记传送冷却（回合）。 */
	public static final float TELEPORT_COOLDOWN = 4f;

	/** 坠崖后召唤的黑暗触手数量。 */
	public static final int CHASM_SPAWN_COUNT = 2;

	/** 坠崖召唤搜索半径（格）。 */
	public static final int CHASM_SPAWN_RADIUS = 4;

	/** 击杀奖励：玩家恢复生命。 */
	public static final int KILL_HEAL = 13;

	{
		spriteClass = DarkTentacleSprite.class;

		HP = HT = 100;
		defenseSkill = 0;	//闪避 0

		EXP = 15;
		maxLvl = 24;

		//虚空造物：非有机体；扎根不动（不可被击退/换位/拉拽；自身传送走 appear 直接置位不受影响）
		properties.add( Property.INORGANIC );
		properties.add( Property.IMMOVABLE );

		viewDistance = 4;	//脱战判定/索敌半径（潜地显型另有"相邻才现身"门槛）

		state = WANDERING = new BuriedState();
	}

	//==================== 运行时状态（存档持久化） ====================

	/** 是否处于潜地状态（精灵隐藏、免疫非爆炸伤害）。 */
	private boolean buried = false;

	/** 是否被探地卷轴显型（整层有效，随存档持久化；换层失效）。 */
	private boolean revealedByScroll = false;

	/** 虚空挪移：冷却（回合）与待传送格（-1 = 无待传送）。 */
	private float teleportCd = 0f;
	private int teleportCell = -1;

	/** 潜地黑色粒子的节奏计数（避免每回合都喷）。 */
	private float particleCd = 0f;

	//==================== 主循环 ====================

	@Override
	protected boolean act() {

		//精灵可见性同步（潜地隐藏；读档后也由此恢复）
		syncBuriedVisual();

		//受控强制显型：潜地状态下被控制（眩晕/麻痹/冰冻/时停等）→ 从地面显型
		if (buried && isControlled()) {
			unbury();
		}

		//虚空挪移：仅未被控制时推进（被控制期间传送冻结）
		if (!isControlled()) {
			if (teleportCd > 0f) {
				teleportCd = Math.max( 0f, teleportCd - TICK );
			}
			if (teleportCell >= 0) {
				resolveTeleport();
			}
			tryMarkTeleport();
		}

		//潜地黑色粒子表现（仅视野内，避免无谓开销）
		if (buried && Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			if (particleCd > 0f) {
				particleCd = Math.max( 0f, particleCd - TICK );
			} else {
				CellEmitter.get( pos ).burst( ShadowParticle.UP, 2 );
				particleCd = 2f;
			}
		}

		return super.act();
	}

	//==================== 潜地 / 显型 ====================

	/** 灵视（传奇天赋 buff 存续）或探地卷轴 → 显型。 */
	private boolean isSightRevealed() {
		return revealedByScroll
				|| (Dungeon.hero != null && Dungeon.hero.buff( TrueSight.class ) != null);
	}

	/** 玩家进入攻击范围（相邻 1 格）→ 显型条件之一。 */
	private boolean heroAdjacent() {
		if (Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive()) return false;
		if (Dungeon.hero.invisible > 0) return false;
		return Dungeon.level.adjacent( pos, Dungeon.hero.pos );
	}

	/** 潜地：隐藏精灵 + 挂隐身（不可被点选/自动索敌）。 */
	private void bury() {
		buried = true;
		//Invisibility 是 20 回合的 FlavourBuff，到期会自动脱落；潜地期间必须持续保持隐身
		if (buff( Invisibility.class ) == null) {
			Buff.affect( this, Invisibility.class );
		}
	}

	/** 显型：解除潜地与隐身，冒出黑色粒子。 */
	private void unbury() {
		if (!buried) return;
		buried = false;
		Invisibility.dispel( this );
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos] && sprite != null) {
			CellEmitter.get( pos ).burst( ShadowParticle.UP, 8 );
		}
		syncBuriedVisual();
	}

	/** 精灵可见性与潜地状态严格同步（扎根不动 → 无移动逻辑覆盖 visible）。 */
	private void syncBuriedVisual() {
		if (sprite == null) return;
		//只负责「潜地隐藏」；显型后的可见性交回 GameScene.afterObserve 按视野判定，
		//否则显型个体在迷雾外/墙后也会被强制画出来（透雾）
		if (buried) {
			if (sprite.visible) sprite.visible = false;
		} else if (!sprite.visible && Dungeon.level != null
				&& pos >= 0 && pos < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[pos]) {
			sprite.visible = true;
		}
	}

	/** 探地卷轴显型（由 ScrollOfMagicMapping.doRead 调用，整层有效）。 */
	public void revealByScroll() {
		if (!revealedByScroll) {
			revealedByScroll = true;
		}
		if (buried) {
			unbury();
		}
	}

	//==================== 虚空挪移（标记传送） ====================

	/** 显型战斗中、冷却归零、目标不在相邻时：标记目标附近 1 格，下回合传送。 */
	private void tryMarkTeleport() {
		if (buried || teleportCell >= 0 || teleportCd > 0f) return;
		if (state != HUNTING || enemy == null || !enemy.isAlive()) return;
		if (Dungeon.level == null || Dungeon.level.adjacent( pos, enemy.pos )) return;

		int mark = markCellNear( enemy.pos );
		if (mark == -1) return;	//无合法落点：不触发、不耗冷却

		teleportCell = mark;
		teleportCd = TELEPORT_COOLDOWN;
		GameScene.targetedCell( mark, 1f );	//"!"预警标记
	}

	/** 待传送结算（act 开头调用）：落点仍合法则显形传送，否则取消并尽快重试。 */
	private void resolveTeleport() {
		int cell = teleportCell;
		teleportCell = -1;

		if (!isAlive() || !canStandOn( cell )) {
			teleportCd = Math.min( teleportCd, 1f );	//尽快重新标记
			return;
		}

		ScrollOfTeleportation.appear( this, cell );
		if (Dungeon.level != null && Dungeon.level.heroFOV[cell]) {
			CellEmitter.get( cell ).burst( ShadowParticle.UP, 8 );
		}
	}

	/** 预警标记格：目标 1 环内离触手最近的可站立空格；无则 -1。 */
	private int markCellNear( int enemyPos ) {
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = enemyPos + i;
			if (!canStandOn( c )) continue;
			int d = Dungeon.level.distance( pos, c );
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** 可站立：可通行 + 非悬崖 + 无单位。 */
	private boolean canStandOn( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.pit[cell]
				&& Actor.findChar( cell ) == null;
	}

	//==================== 攻击（三连 AoE） ====================

	/** 扎根不动：永不移动（同腐莓触手 RotLasher / Tendril 写法）。 */
	@Override
	protected boolean getCloser( int target ) {
		return false;
	}

	@Override
	protected boolean getFurther( int target ) {
		return false;
	}

	@Override
	public int damageRoll() {
		return 13;	//攻击 13~13
	}

	@Override
	public int attackSkill( Char target ) {
		return 50;	//命中 50（每次攻击独立判定）
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (sprite != null) {
			sprite.attack( enemy.pos );	//顶端旋转一圈动画（帧 0→2→3→4→0）
			return false;				//动画结束后 onAttackComplete 三连结算
		} else {
			resolveWhirlAttack();		//无精灵兜底：直接结算
			Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}
	}

	@Override
	public void onAttackComplete() {
		resolveWhirlAttack();
		Invisibility.dispel( this );
		spend( attackDelay() );
		next();
	}

	/** 一次攻击行动 = 三连击：每击对以自身为中心 1 格（8 邻格）内所有敌人独立判定命中。 */
	private void resolveWhirlAttack() {
		if (Dungeon.level == null || !isAlive()) return;

		//环形 AoE 攻击特效（与 GIF 预览口径一致：一圈虚空紫波纹 + 8 邻格火花）
		if (Dungeon.level.heroFOV[pos]) {
			DarkRingFx.show( pos );
		}

		for (int strike = 0; strike < STRIKES_PER_ATTACK; strike++) {
			ArrayList<Char> targets = adjacentHostiles();
			for (Char t : targets) {
				if (t.isAlive() && Actor.chars().contains( t )) {
					attack( t );	//Char.attack：独立命中判定 + 伤害 + proc 链
				}
			}
		}
	}

	/** 1 格（8 邻格）内所有敌方单位（敌对方阵营；中立不波及）。 */
	private ArrayList<Char> adjacentHostiles() {
		ArrayList<Char> result = new ArrayList<>();
		if (Dungeon.level == null) return result;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;
			if (Dungeon.level.adjacent( pos, ch.pos )) {
				result.add( ch );
			}
		}
		return result;
	}

	//==================== 虚空不灭 / 潜地免疫 ====================

	/**
	 * "控制"判定（用户拍板清单）：眩晕/麻痹/冰冻/定身/沉睡/催眠/魅惑/恐惧/眩晕目标/混乱，
	 * 另加疾风蓟时停气泡（全场敌人无法行动）。
	 */
	private boolean isControlled() {
		if (buff( Paralysis.class ) != null
				|| buff( Frost.class ) != null || buff( Roots.class ) != null
				|| buff( Sleep.class ) != null || buff( MagicalSleep.class ) != null
				|| buff( Charm.class ) != null || buff( Terror.class ) != null
				|| buff( Vertigo.class ) != null || buff( Daze.class ) != null
				|| buff( Dread.class ) != null) {
			return true;
		}
		return Dungeon.hero != null
				&& Dungeon.hero.buff( Swiftthistle.TimeBubble.class ) != null;
	}

	/** 爆炸伤害源（潜地唯一可穿透的伤害；爆炸不属于攻击行为 → 不吃不灭保护）。 */
	private static boolean isExplosionSource( Object src ) {
		if (src instanceof Bomb) return true;
		if (src == Bomb.class) return true;
		return src instanceof Class && Bomb.class.isAssignableFrom( (Class<?>) src );
	}

	/**
	 * "攻击行为"伤害判定（与 AffixArmorSkillFuncs.isAttackDamageSource 同一排除法思路，
	 * 方向相反：这里判定"打到黑暗触手身上的伤害"是否属于攻击行为）：
	 * 排除环境地形(Blob)/持续伤害(DOT)/饥饿/陷阱；其余（单位攻击、技能弹道载体、附伤）均视为攻击行为。
	 */
	private static boolean isAttackBehavior( Object src ) {
		if (src == null) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob) return false;
		if (src instanceof Buff.DOTbuff) return false;
		if (src instanceof Hunger) return false;
		if (src instanceof Trap) return false;
		if (isExplosionSource( src )) return false;
		return true;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (dmg <= 0 || !isAlive()) {
			super.damage( dmg, src );
			return;
		}

		//潜地：完全免疫任何非爆炸伤害（毒雾参考食人鱼口径）；爆炸穿透并可直死
		if (buried && !isExplosionSource( src )) {
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				CellEmitter.get( pos ).burst( ShadowParticle.UP, 3 );
			}
			return;
		}

		//未被控制时，攻击行为伤害不可杀：结算前把血量设为"将要损失的血量+1"（结算后恒剩 1 血）
		if (!isControlled() && isAttackBehavior( src )) {
			HP = dmg + 1;
		}

		super.damage( dmg, src );
	}

	//==================== 死亡：坠崖增殖 / 击杀回血 ====================

	@Override
	public void rollToDropLoot() {
		//无物品掉落：击杀奖励 = 玩家回血 13（见 die）
	}

	@Override
	public void die( Object src ) {
		boolean chasmDeath = (src == Chasm.class);

		try {
			super.die( src );
		} catch (Throwable t) {
			//死亡回调可能触发掉落/特效/召唤链，任何一环失败都不能撕断攻击方动画收尾链
			Game.reportException( t );
			DeviceCompat.log( "DarkTentacle", "die failed: " + t );
			if (Dungeon.level != null) Dungeon.level.mobs.remove( this );
			Actor.remove( this );
		} finally {
			try {
				if (chasmDeath) {
					spawnVoidChildren();
				} else {
					healHeroOnDeath();
				}
			} catch (Throwable t) {
				Game.reportException( t );
				DeviceCompat.log( "DarkTentacle", "post-death hook failed: " + t );
			}
		}
	}

	/** 坠崖增殖：在 4 格范围召唤 2 个全新的满血黑暗触手（整层上限 4 只）。 */
	private void spawnVoidChildren() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return;
		if (countLiveTentacles() >= MAX_PER_FLOOR) return;

		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.passable[i]
					&& !Dungeon.level.pit[i]
					&& Actor.findChar( i ) == null
					&& Dungeon.level.distance( pos, i ) <= CHASM_SPAWN_RADIUS) {
				candidates.add( i );
			}
		}
		Random.shuffle( candidates );

		int spawned = 0;
		for (int cell : candidates) {
			if (spawned >= CHASM_SPAWN_COUNT) break;
			if (countLiveTentacles() >= MAX_PER_FLOOR) break;
			if (Actor.findChar( cell ) != null) continue;	//候选落位后再查一次占用

			DarkTentacle child = new DarkTentacle();
			child.pos = cell;
			//召唤体落地即显型（不潜地），直接可战斗
			if (!(com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene)) {
				//过场/非游戏场景兜底：只登记实体与位置，不触碰精灵（防 GameScene.add/appear NPE）
				Dungeon.level.mobs.add( child );
				Actor.add( child );
			} else {
				GameScene.add( child );
				ScrollOfTeleportation.appear( child, cell );
				if (Dungeon.level.heroFOV[cell]) {
					CellEmitter.get( cell ).burst( ShadowParticle.UP, 10 );
				}
			}
			spawned++;
		}

		if (spawned > 0 && Dungeon.level.heroFOV[pos]) {
			GLog.n( Messages.get( DarkTentacle.class, "chasm_spawn" ) );
		}
	}

	/** 当前层存活的黑暗触手数量（含濒死者以外的全部个体）。 */
	private static int countLiveTentacles() {
		int n = 0;
		if (Dungeon.level == null || Dungeon.level.mobs == null) return 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof DarkTentacle && m.isAlive()) n++;
		}
		return n;
	}

	/** 击杀奖励：玩家恢复 13 点生命（坠崖死亡不给奖励）。 */
	private void healHeroOnDeath() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return;
		if (Dungeon.hero.HP >= Dungeon.hero.HT) return;

		int heal = Math.min( KILL_HEAL, Dungeon.hero.HT - Dungeon.hero.HP );
		Dungeon.hero.HP += heal;
		//非 GameScene 场景（无精灵）时只结算回血与文本，避免 sprite 空指针
		if (Dungeon.hero.sprite != null) {
			Dungeon.hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			Dungeon.hero.sprite.emitter().burst( ShadowParticle.UP, 4 );
		}
		GLog.p( Messages.get( DarkTentacle.class, "kill_heal", heal ) );
	}

	//==================== 潜地待机状态机 ====================

	/**
	 * 潜地待机（脱战状态）：
	 * - 未被灵视/探地显型 → 潜地（隐藏 + 黑色粒子），玩家相邻才显型索敌；
	 * - 被灵视/探地显型 → 保持显型，照常索敌（视野内即醒）；
	 * - 扎根不动（getCloser 恒 false → 原地待机）。
	 */
	private class BuriedState extends Mob.Wandering {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (isSightRevealed()) {
				//灵视/探地显型期间：不潜地，照常索敌
				if (buried) unbury();
				return super.act( enemyInFOV, justAlerted );
			}

			//潜地待机
			bury();

			//玩家进入攻击范围（相邻）→ 从地面显型并索敌
			if (heroAdjacent()) {
				unbury();
				enemy = Dungeon.hero;
				return noticeEnemy();
			}

			return continueWandering();	//扎根：原地待机
		}
	}

	//==================== 存档 ====================

	private static final String BURIED = "buried";
	private static final String REVEALED_SCROLL = "revealed_scroll";
	private static final String TELE_CD = "tele_cd";
	private static final String TELE_CELL = "tele_cell";
	private static final String PARTICLE_CD = "particle_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BURIED, buried );
		bundle.put( REVEALED_SCROLL, revealedByScroll );
		bundle.put( TELE_CD, teleportCd );
		bundle.put( TELE_CELL, teleportCell );
		bundle.put( PARTICLE_CD, particleCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		buried = bundle.contains( BURIED ) && bundle.getBoolean( BURIED );
		revealedByScroll = bundle.contains( REVEALED_SCROLL ) && bundle.getBoolean( REVEALED_SCROLL );
		teleportCd = bundle.contains( TELE_CD ) ? bundle.getFloat( TELE_CD ) : 0f;
		teleportCell = bundle.contains( TELE_CELL ) ? bundle.getInt( TELE_CELL ) : -1;
		particleCd = bundle.contains( PARTICLE_CD ) ? bundle.getFloat( PARTICLE_CD ) : 0f;
		//viewDistance 不随档保存（Char 字段）：读档后按索敌半径重算
		viewDistance = 4;
		//潜地状态在 act() 的 syncBuriedVisual 里恢复精灵可见性；显型来源若已失效（换层）自然回落
	}
}
