/*
 * 死亡洞窟 BOSS「完美机甲」（T-D：BOSS 本体、特性层与全部技能）
 *
 * 口径来源：docs/完美机甲BOSS/CONSENSUS_完美机甲BOSS.md（§3 数值 / §4 特性 / §5 技能 / §7 假设 A1~A12）。
 * - 属性：HP bossHp(400,150)（词条挑战 depth15 ×2.0）/ 攻 10~32 / 命中 30 / 闪避 10 /
 *   防 0~10（词条挑战或绝命头目 4~15；聚变射线休息期词条挑战 +2/+6 → 6~21）/ 经验 30。
 *   properties = BOSS + INORGANIC + LARGE + IMMOVABLE；免疫/抗性照 RZB 清单（A12），电流不免疫（过载依赖）。
 * - 出场：CavesBossLevel seal() 按种子掷点替换 DM-300（死亡洞窟局 50%，其余局 15%）。
 * - 特性：死亡分裂 4 小机器人（召唤池、无精英）；10% 绝境护盾（全场一次，350+词条200+绝命200+困难100
 *   加法叠加，每回合衰竭 2，50% 减伤 2 回合，挑战条件本次致伤无效）；过载（3 次电伤 → 扣 3%HT 保底 1
 *   → 过载 3 回合无法行动+冷却暂停 → 10 回合免疫）；护盾汲取（攻击命中转移目标护盾 ≤20 持续 3 回合）；
 *   机器人大军（HP<50% 首波四角各 1 只 + 每 5 回合追加，至多 2 波，精英恒 4%）。
 * - 技能：携带技能每局 seedForDepth 三选一（魔法光球 4/7、大地护盾 7/9、反魔堡垒 6/6）+
 *   基础技能（毁灭弹幕 12/22、死亡连跳 10/12、聚变射线 20/30）。
 *   全部"标记→下回合结算"（RZB 范式：标记 T，结算 T+1 行动开始，不占额外行动格）；
 *   施法窗口被硬控命中 → 本次技能作废（清 pending、冷却不返还）；死亡连跳被打断额外自身麻痹 2 回合；
 *   聚变射线（12+挑战且未开传说天赋）不可被硬控打断（过载仍可打断，A8）。
 * - 沉默（Silence）：被沉默时施法分支跳过、冷却暂停（pending 照常结算，只拦新施法——用户口径
 *   「怪物无法释放技能且技能冷却被暂停」）。
 * - 灵视：heroMindVisionActive 时 description() 追加携带技能名 + 各技能剩余冷却。
 * - 击杀：分裂 4 小机器人 + 邪能碎片 ×3 + 解锁判定（非作弊局 50%，12+挑战 100%，QuestManager 管线）
 *   + DM-300 死亡流程（unseal / 徽章 / bossScores / 信标升级）+ 大军召唤物清场。
 * - 音乐：开战切 RZB_BOSS_P1；HP≤1/3 切 RZB_BOSS_P2（口径同终结者）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossReinforcementTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicResistBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PerfectMechaSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class PerfectMechaBoss extends Mob {

	// ==================== 技能编号（pending 状态机，RZB 范式） ====================
	private static final int SK_NONE    = 0;
	private static final int SK_ORB     = 1;   // 携带：魔法光球（部署即结算，无 pending）
	private static final int SK_EARTH   = 2;   // 携带：大地护盾（施放即结算，无 pending）
	private static final int SK_BASTION = 3;   // 携带：反魔堡垒（标记三直线 → 下回合激光）
	private static final int SK_BARRAGE = 4;   // 基础：毁灭弹幕（标记锁定 → 下回合导弹）
	private static final int SK_JUMP    = 5;   // 基础：死亡连跳（标记 → 跳×3，多阶段）
	private static final int SK_RAY     = 6;   // 基础：聚变射线（蓄能标记 → 扩宽×2 → 发射）

	// ==================== 冷却（初冷/冷却，照 CONSENSUS §5.1/§5.2） ====================
	private static final int CD_ORB_INIT = 4,     CD_ORB = 7;
	private static final int CD_EARTH_INIT = 7,   CD_EARTH = 9;
	private static final int CD_BASTION_INIT = 6, CD_BASTION = 6;
	private static final int CD_BARRAGE_INIT = 12, CD_BARRAGE = 22;
	private static final int CD_JUMP_INIT = 10,   CD_JUMP = 12;
	private static final int CD_RAY_INIT = 20,    CD_RAY = 30;

	// ==================== 机器人大军 / 分裂召唤池（死亡洞窟刷怪池子集） ====================
	private static final Class<? extends Mob>[] SUMMON_POOL = new Class[]{
			DeathCaveBasicBot.class,
			DeathCavePioneer.class,
			DeathCaveGiantBot.class,
			DeathCaveRocketBot.class,
			DeathCaveMagicBot.class
	};

	/** 大军精英概率：恒 4%（F5 口径，绝命头目不加成，A2）。 */
	private static final float ARMY_ELITE_CHANCE = 0.04f;

	@SuppressWarnings("unchecked")
	private static final Class<?extends ChampionEnemy>[] CHAMPIONS = new Class[]{
			ChampionEnemy.Blazing.class,
			ChampionEnemy.Projecting.class,
			ChampionEnemy.AntiMagic.class,
			ChampionEnemy.Giant.class,
			ChampionEnemy.Blessed.class,
			ChampionEnemy.Growing.class
	};

	// ==================== 电系伤害源清单（过载计数；口径照 DeathCaveRobot.ELECTRIC_SOURCES） ====================
	private static final HashSet<Class> SHOCK_SOURCES = new HashSet<>();
	static {
		SHOCK_SOURCES.addAll( Char.Property.ELECTRIC.resistances() );
		SHOCK_SOURCES.add( ElectricField.class );
		SHOCK_SOURCES.add( Electricity.class );
		SHOCK_SOURCES.add( ElectricHorn.class );
		SHOCK_SOURCES.add( ShockingTrap.class );
		SHOCK_SOURCES.add( HornedSheep.LightningBolt.class );
	}

	private static boolean isShockSrc( Object src ) {
		return src != null && SHOCK_SOURCES.contains( src.getClass() );
	}

	{
		spriteClass = PerfectMechaSprite.class;

		BossAffixFuncs.applyToBoss( this );

		HT = HP = BossAffixFuncs.bossHp( 400, 150 );
		EXP = 30;
		defenseSkill = 10;

		properties.add( Property.BOSS );
		properties.add( Property.INORGANIC );
		properties.add( Property.LARGE );
		properties.add( Property.IMMOVABLE );   // 击退免疫（A12，同 RZB）
	}

	// ==================== 免疫 / 抗性（照 RZB 清单，A12；电流不免疫） ====================
	{
		immunities.add( Sleep.class );
		immunities.add( Poison.class );

		resistances.add( Terror.class );
		resistances.add( Charm.class );
		resistances.add( Vertigo.class );
		resistances.add( Cripple.class );
		resistances.add( Chill.class );
		resistances.add( Frost.class );
		resistances.add( Roots.class );
		resistances.add( Slow.class );
	}

	// ==================== 战斗数值 ====================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 10, 32 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 30;
	}

	@Override
	public int drRoll() {
		//词条挑战 / 绝命头目：4~15（否则 0~10）；聚变射线休息期：词条挑战再 +2/+6（A10）
		int min = 0, max = 10;
		if (challenged()) { min = 4; max = 15; }
		if (restTurns > 0 && Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) { min += 2; max += 6; }
		return super.drRoll() + Random.NormalIntRange( min, max );
	}

	/** 反魔堡垒：自身魔抗区间提升到 1~3（否则 0，走楼层词条魔抗）。 */
	@Override
	public int magicResistRoll() {
		if (bastionActive) return Random.NormalIntRange( 1, 3 );
		return super.magicResistRoll();
	}

	// ==================== 状态字段 ====================

	/** 携带技能（1=光球 2=大地护盾 3=反魔堡垒；seedForDepth 掷定，随档持久化）。 */
	private int carriedSkill = 0;
	private boolean carriedRolled = false;

	/** 技能冷却。 */
	private int cdOrb = CD_ORB_INIT;
	private int cdEarth = CD_EARTH_INIT;
	private int cdBastion = CD_BASTION_INIT;
	private int cdBarrage = CD_BARRAGE_INIT;
	private int cdJump = CD_JUMP_INIT;
	private int cdRay = CD_RAY_INIT;

	/** 下回合结算的状态机。 */
	private int pendingSkill = SK_NONE;
	private int pendingStage = 0;
	private int[] pendingCells = new int[0];
	private int[] pendingTargets = new int[0];   // 弹幕锁定目标 Actor id
	private int[] pendingRockCells = new int[0]; // 连跳落石标记（下回合结算）
	private int pendingCenter = -1;

	/** 大地护盾：成长期状态（15 起步 → 目标值，每回合 ceil 分配，A 设计）。 */
	private int earthGrowTurns = 0;
	private int earthGrowPending = 0;
	private boolean earthShieldActive = false;

	/** 反魔堡垒：永久被动是否已激活（本场战斗）。 */
	private boolean bastionActive = false;

	/** 绝境护盾：全场一次标记 + 50% 减伤剩余回合。 */
	private boolean desperateUsed = false;
	private int desperateDRLeft = 0;

	/** 过载：电伤计数 / 过载剩余回合 / 过载免疫剩余回合。 */
	private int electricHits = 0;
	private int overloadTurns = 0;
	private int overloadImmuneTurns = 0;

	/** 机器人大军：已召唤波数（至多 2）/ 首波触发标记 / 追加波计时（每 5 回合）。 */
	private int armyWavesUsed = 0;
	private boolean armyFirstDone = false;
	private int armyTimer = 5;

	/** 聚变射线：蓄能期 20% 减伤剩余阶段数 / 施法后休息回合。 */
	private int rayChargeLeft = 0;
	private int restTurns = 0;

	/** 毁灭弹幕"前 1 回合移动过"追踪：上回合快照（Actor id → pos）。 */
	private transient HashMap<Integer, Integer> prevPositions = new HashMap<>();

	/** 开战音乐是否已切换。 */
	private boolean musicStarted = false;
	/** 终曲音乐是否已切换。 */
	private boolean finaleStarted = false;

	// ==================== 魔法伤害标记（进 AntiMagic.RESISTS，T6 接线） ====================

	/** 完美机甲专属魔法伤害标记（激光/过载自损等魔法口径）。 */
	public static class MechaMagic {}

	// ==================== 主循环 ====================

	@Override
	protected boolean act() {

		// 过载：无法行动、清 pending（技能作废、冷却不返还）；免疫计时独立推进
		if (overloadImmuneTurns > 0) overloadImmuneTurns--;
		if (desperateDRLeft > 0) desperateDRLeft--;
		if (overloadTurns > 0) {
			overloadTurns--;
			if (pendingSkill != SK_NONE) {
				clearPending();
				GLog.w( Messages.get( this, "overload_interrupt" ) );
			}
			spend( TICK );
			return true;
		}

		// 休息期（聚变射线后）：不行动（仍会自然衰减防御外的状态）
		if (restTurns > 0) {
			restTurns--;
			spend( TICK );
			return true;
		}

		// 硬控打断：pending 技能作废（冷却不返还）；死亡连跳额外自身麻痹 2 回合；
		// 聚变射线（12+挑战且未开传说天赋）不可被硬控打断（pending 保留，仅空过回合）
		if (paralysed > 0 || buff( Sleep.class ) != null) {
			if (pendingSkill != SK_NONE) {
				if (pendingSkill == SK_RAY && rayNoInterrupt()) {
					spend( TICK );
					return true;
				}
				boolean wasJump = (pendingSkill == SK_JUMP);
				clearPending();
				if (wasJump) {
					Buff.prolong( this, Paralysis.class, 2f );   // 自身麻痹 2 回合（§5.2）
				}
				GLog.w( Messages.get( this, "interrupted" ) );
			}
			spend( TICK );
			return true;
		}

		// 沉默（怪物侧）：施加瞬间打断 pending 施法作废；沉默期间不施新技能（冷却暂停见下方递减）
		if (Silence.isSilenced( this ) && pendingSkill != SK_NONE) {
			clearPending();
			GLog.w( Messages.get( this, "silenced_interrupt" ) );
		}

		// 大地护盾成长期：每回合 ceil 分配增量（免疫脆弱不受影响 → incShieldRaw）
		tickEarthGrow();
		if (earthShieldActive && buff( Barrier.class ) == null) {
			earthShieldActive = false;   // 护盾耗尽 → 减伤失效
		}

		// 机器人大军：HP 首次 <50% 立即首波；之后每 5 回合追加 1 波（至多 2 波含首波）
		tickArmy();

		// 推进"上回合标记"的结算（不占本回合行动；弹幕锁定阶段不消耗行动）
		boolean pendingConsumed = advancePendingIfAny();
		if (pendingConsumed) {
			spend( TICK );
			return true;
		}

		// 冷却递减（过载期间已提前 return；被沉默时暂停——用户口径）
		if (!Silence.isSilenced( this )) {
			if (cdOrb     > 0) cdOrb--;
			if (cdEarth   > 0) cdEarth--;
			if (cdBastion > 0) cdBastion--;
			if (cdBarrage > 0) cdBarrage--;
			if (cdJump    > 0) cdJump--;
			if (cdRay     > 0) cdRay--;
		}

		// 视野 / 索敌（RZB 范式）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		enemySeen = Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.hero.invisible <= 0
				&& Dungeon.hero.pos >= 0 && Dungeon.hero.pos < fieldOfView.length
				&& fieldOfView[Dungeon.hero.pos];

		if (enemy == null || !enemy.isAlive() || enemy.pos < 0 || enemy.pos >= fieldOfView.length
				|| !fieldOfView[enemy.pos]) {
			enemy = Dungeon.hero;
		}
		if (enemy == null || !enemy.isAlive()) {
			snapshotPositions();
			spend( TICK );
			return true;
		}
		if (state != HUNTING) state = HUNTING;
		if (!BossHealthBar.isAssigned()) BossHealthBar.assignBoss( this );

		// 技能择机（AI 优先级 §5.3：射线 > 携带 > 连跳 > 弹幕；均要求目标可见；被沉默时不施新技能）
		if (enemySeen) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		if (enemySeen && !Silence.isSilenced( this )) {
			if (cdRay <= 0) {
				castRay();
				snapshotPositions();
				spend( TICK );
				return true;
			}
			if (carriedSkill == SK_ORB && cdOrb <= 0) {
				castOrb();
				snapshotPositions();
				spend( TICK );
				return true;
			}
			if (carriedSkill == SK_EARTH && cdEarth <= 0) {
				castEarth();
				snapshotPositions();
				spend( TICK );
				return true;
			}
			if (carriedSkill == SK_BASTION && cdBastion <= 0) {
				castBastion();
				snapshotPositions();
				spend( TICK );
				return true;
			}
			if (cdJump <= 0) {
				castJump();
				snapshotPositions();
				spend( TICK );
				return true;
			}
			// 弹幕：视野内敌方 ≥2，或与目标不贴身（无近身手段）
			if (cdBarrage <= 0 && (visibleEnemies() >= 2 || !Dungeon.level.adjacent( pos, enemy.pos ))) {
				castBarrage();
				snapshotPositions();
				spend( TICK );
				return true;
			}
		}

		// 普攻（近战命中 → 护盾汲取）
		boolean result = super.act();
		snapshotPositions();
		return result;
	}

	/** 近战：结算与演出分离，永不返回 false（防动画完成事件丢失导致卡关，同 RZB 口径）。 */
	@Override
	protected boolean doAttack( Char enemy ) {
		if (sprite != null && sprite.parent != null && sprite.visible) {
			sprite.attack( enemy.pos, new Callback() {
				@Override
				public void call() {
					if (sprite != null) sprite.idle();
				}
			} );
		}
		boolean hit = attack( enemy );
		if (hit && enemy != null && enemy.isAlive()) {
			drainShield( enemy );
		}
		Invisibility.dispel( this );
		spend( attackDelay() );
		return true;
	}

	/** 护盾汲取（被动 §4.4）：攻击命中英雄时转移目标护盾（≤20，不足取全部），持续 3 回合。 */
	private void drainShield( Char target ) {
		int amount = Math.min( 20, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding( target ) );
		if (amount <= 0) return;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.burnShield( target, amount );
		ArmorShieldBuff mine = Buff.affect( this, ArmorShieldBuff.class );
		mine.setBlock( amount, false, 3f );   // 3 回合整体消失
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
		}
	}

	// ==================== 被动：我的机器人大军（§4.5） ====================

	private void tickArmy() {
		if (armyWavesUsed >= 2) return;
		if (!armyFirstDone) {
			if (HP > 0 && HP < HT * 0.5f) {
				spawnArmyWave();
				armyFirstDone = true;
				armyTimer = 5;
			}
		} else {
			armyTimer--;
			if (armyTimer <= 0) {
				spawnArmyWave();
				armyTimer = 5;
			}
		}
	}

	private void spawnArmyWave() {
		if (armyWavesUsed >= 2) return;
		yell( Messages.get( this, "army" ) );
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int[][] anchors = { { 3, 1 }, { w - 4, 1 }, { 3, h - 2 }, { w - 4, h - 2 } };
		boolean spawned = false;
		for (int[] a : anchors) {
			int cell = nearestFreeCell( a[0], a[1] );
			if (cell < 0) continue;
			spawnPoolRobot( cell, true );
			spawned = true;
		}
		if (spawned) armyWavesUsed++;
	}

	/**
	 * 召唤池机器人生成（大军与分裂共用）。
	 * army=true：SummonedMark + 增援清场标记（BOSS 死亡一并消失）+ 4% 精英 + 召唤物增幅词条；
	 * army=false（分裂体）：仅 SummonedMark，无精英无增援标记（A4，死亡产物不被清场）。
	 */
	private void spawnPoolRobot( int cell, boolean army ) {
		Class<? extends Mob> type = Random.element( SUMMON_POOL );
		if (type == null) return;
		Mob m = Reflection.newInstance( type );
		if (m == null) return;
		m.pos = cell;
		m.state = m.HUNTING;
		m.EXP = 0;
		m.maxLvl = 0;
		m.clearLoot();
		if (army) {
			if (Random.Float( 1f ) < ARMY_ELITE_CHANCE) {
				Buff.affect( m, Random.element( CHAMPIONS ) );
			}
			Buff.affect( m, SummonedMark.class );
			Buff.affect( m, BossReinforcementTag.class );
			BossAffixFuncs.onSummon( this, m );   // 召唤物增幅词条（词条挑战）
		} else {
			Buff.affect( m, SummonedMark.class );
		}
		if (bastionActive) {
			Buff.affect( m, MagicResistBoost.class ).setValue( Random.NormalIntRange( 1, 3 ) );
		}
		GameScene.add( m );
		Dungeon.level.occupyCell( m );
	}

	// ==================== 伤害 / 免伤 ====================

	@Override
	public void damage( int dmg, Object src ) {
		if (!BossHealthBar.isAssigned()) notice();

		// 过载计数：电系伤害实例（过载期间/免疫期不计数，§4.3）
		if (dmg > 0 && overloadTurns <= 0 && overloadImmuneTurns <= 0 && isShockSrc( src )) {
			electricHits++;
			if (electricHits >= 3) {
				triggerOverload();
			}
		}

		// 绝境护盾（§4.2）：首次 HP 将低于 10%（跨越点判定，扣除护盾吸收量）→ 全场一次
		if (!desperateUsed && dmg > 0 && HP > 0) {
			int th = Math.max( 1, Math.round( HT * 0.10f ) );
			int eff = Math.max( 0, dmg - ShieldBuff.totalShielding( this ) );
			if (HP > th && HP - eff <= th) {
				triggerDesperateShield();
				// 挑战条件：本次致 HP<10% 的伤害无效（整段 return 不结算，防"0 伤害假信号"污染下游）
				if (desperateInvalidates()) {
					if (sprite != null) {
						sprite.showStatus( CharSprite.POSITIVE, Messages.get( Char.class, "def_immune" ) );
					}
					return;
				}
				// 非挑战条件：伤害照常结算，50% 减伤由下方 desperateDRLeft 分支统一处理
			}
		}

		// 50% 减伤（绝境触发后 2 回合，含触发当次）
		if (dmg > 0 && desperateDRLeft > 0) {
			dmg = Math.round( dmg * 0.5f );
		}

		// 20% 减伤（聚变射线蓄能期）
		if (dmg > 0 && rayChargeLeft > 0) {
			dmg = Math.round( dmg * 0.8f );
		}

		// 大地护盾 DR：35%（12+挑战且开传说天赋或超级饰品时 50%，§5.1）
		if (dmg > 0 && earthShieldActive) {
			dmg = Math.round( dmg * (earthDRBoost() ? 0.5f : 0.65f) );
		}

		// 反魔堡垒：自身 25% 魔法减免（§5.1；魔伤标记口径）
		if (dmg > 0 && bastionActive && src != null && AntiMagic.RESISTS.contains( src.getClass() )) {
			dmg = Math.round( dmg * 0.75f );
		}

		super.damage( dmg, src );

		checkFinale();
	}

	private void triggerOverload() {
		electricHits = 0;
		overloadImmuneTurns = 10;
		overloadTurns = 3;
		// 自身损失 3% 最大生命（HP 保底 1，A6；魔法口径）
		int loss = Math.max( 1, Math.round( HT * 0.03f ) );
		HP = Math.max( 1, HP - loss );
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "overload" ) );
			CellEmitter.center( pos ).burst( Speck.factory( Speck.STAR ), 12 );
		}
		yell( Messages.get( this, "overload_yell" ) );
	}

	/** 绝境无效化条件：词条挑战 / 绝命头目 / 12+挑战（§4.2）。 */
	private boolean desperateInvalidates() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )
				|| Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				|| Challenges.activeChallenges() >= 12;
	}

	private void triggerDesperateShield() {
		desperateUsed = true;
		desperateDRLeft = 2;

		int value = 350;
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) value += 200;
		if (Dungeon.isChallenged( Challenges.STRONGER_BOSSES )) value += 200;
		if (BossAffixFuncs.harderAffixChallenge()) value += 100;

		ArmorShieldBuff shield = Buff.affect( this, ArmorShieldBuff.class );
		shield.setBlock( value, true, 0f, 2 );   // left=0：立即进入每回合衰竭 2 的衰减期

		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "desperate" ) );
		}
		yell( Messages.get( this, "desperate_yell" ) );
	}

	private void checkFinale() {
		if (!finaleStarted && HP > 0 && HP <= HT / 3) {
			finaleStarted = true;
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					Music.INSTANCE.fadeOut( 0.5f, new Callback() {
						@Override
						public void call() {
							Music.INSTANCE.play( Assets.Music.RZB_BOSS_P2, true );
						}
					} );
				}
			} );
		}
	}

	// ==================== 技能：魔法光球（携带 4/7，§5.1） ====================

	private void castOrb() {
		yell( Messages.get( this, "orb" ) );
		int w = Dungeon.level.width();
		int[] cells = { pos - 1, pos + 1 };   // 左右两格（不检查占用/墙体，A9：无碰撞体积）
		for (int c : cells) {
			if (!Dungeon.level.insideMap( c ) || c / w != pos / w) continue;   // 仅同行左右
			PerfectMechaOrb orb = new PerfectMechaOrb();
			orb.pos = c;
			orb.setOwner( this );
			GameScene.add( orb );
			Dungeon.level.occupyCell( orb );
			Buff.affect( orb, SummonedMark.class );
			if (bastionActive) {
				// 光球为魔法部署物，不参与魔抗（其本体不可被普攻伤害）——无额外处理
			}
		}
		if (sprite != null) sprite.zap( enemy != null ? enemy.pos : pos );
		cdOrb = CD_ORB;
	}

	// ==================== 技能：大地护盾（携带 7/9，§5.1） ====================

	private void castEarth() {
		yell( Messages.get( this, "earth" ) );

		// 条件加成：词条挑战 +10 / 困难词条 +10 / 绝命头目 +10（各独立）
		int condBonus = 0;
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) condBonus += 10;
		if (BossAffixFuncs.harderAffixChallenge()) condBonus += 10;
		if (Dungeon.isChallenged( Challenges.STRONGER_BOSSES )) condBonus += 10;

		// 水面获得量减半
		float mult = (Dungeon.level.map[pos] == Terrain.WATER) ? 0.5f : 1f;

		int initial = Math.max( 1, Math.round( (15 + condBonus) * mult ) );
		int target = Math.max( initial, Math.round( (50 + condBonus) * mult ) );

		Barrier barrier = Buff.affect( this, Barrier.class );
		barrier.setShield( initial );

		earthGrowTurns = 4;
		earthGrowPending = target - initial;
		earthShieldActive = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, "+" + initial );
			CellEmitter.get( pos ).burst( Speck.factory( Speck.HEALING ), 8 );
		}
		cdEarth = CD_EARTH;
	}

	private void tickEarthGrow() {
		if (earthGrowTurns <= 0 || earthGrowPending <= 0) return;
		int inc = Math.min( earthGrowPending, Math.max( 1, (int) Math.ceil( earthGrowPending / (float) earthGrowTurns ) ) );
		Barrier barrier = buff( Barrier.class );
		if (barrier == null) {
			earthGrowTurns = 0;
			earthGrowPending = 0;
			return;
		}
		// 不受脆弱（减少护盾获取量类效果）影响 → incShieldRaw
		barrier.incShieldRaw( inc );
		earthGrowPending -= inc;
		earthGrowTurns--;
	}

	// ==================== 技能：反魔堡垒（携带 6/6，§5.1） ====================

	private void castBastion() {
		yell( Messages.get( this, "bastion" ) );

		// 永久被动（本场战斗）：自身 25% 魔减 + 自身与召唤物魔抗 1~3
		bastionActive = true;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m != null && m.isAlive() && m != this && m.alignment == this.alignment) {
				Buff.affect( m, MagicResistBoost.class ).setValue( Random.NormalIntRange( 1, 3 ) );
			}
		}

		// 标记三直线：朝向目标的前方 + 两个斜方向
		int w = Dungeon.level.width();
		int tx = (enemy != null && enemy.isAlive() ? enemy.pos : pos) % w;
		int ty = (enemy != null && enemy.isAlive() ? enemy.pos : pos) / w;
		int bx = pos % w, by = pos / w;
		int dx = Integer.compare( tx, bx );
		int dy = Integer.compare( ty, by );
		if (dx == 0 && dy == 0) { dx = 1; dy = 0; }

		ArrayList<Integer> all = new ArrayList<>();
		for (int[] d : laserDirs( dx, dy )) {
			for (int c : laserLine( d[0], d[1] )) {
				if (!all.contains( c )) all.add( c );
			}
		}
		markCells( all );

		if (sprite != null && enemy != null) sprite.zap( enemy.pos );

		pendingSkill = SK_BASTION;
		pendingStage = 1;
		cdBastion = CD_BASTION;
	}

	/**
	 * 激光三方向：主方向 + 两个斜方向（§5.1"前方与两个斜方向三直线"）。
	 * 斜向主方向 → 拆出两个轴分量；轴向主方向 → 补两个斜向。去重防重复线。
	 */
	private ArrayList<int[]> laserDirs( int dx, int dy ) {
		ArrayList<int[]> list = new ArrayList<>();
		list.add( new int[]{ dx, dy } );
		if (dx != 0 && dy != 0) {
			list.add( new int[]{ dx, 0 } );
			list.add( new int[]{ 0, dy } );
		} else if (dx != 0) {
			list.add( new int[]{ dx, 1 } );
			list.add( new int[]{ dx, -1 } );
		} else {
			list.add( new int[]{ 1, dy } );
			list.add( new int[]{ -1, dy } );
		}
		return list;
	}

	/** 激光直线：沿 (dx,dy) 从 BOSS 前方延伸到边界/实体墙（不含起点）。 */
	private ArrayList<Integer> laserLine( int dx, int dy ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int x = pos % w + dx, y = pos / w + dy;
		while (x >= 0 && x < w && y >= 0 && y < h) {
			int c = y * w + x;
			if (!Dungeon.level.insideMap( c )) break;
			if (Dungeon.level.solid[c]) break;
			cells.add( c );
			x += dx;
			y += dy;
		}
		return cells;
	}

	private void resolveBastionLaser() {
		// 直接结算已标记的三直线（与 castBastion 同源，保证标记与结算一致）
		ArrayList<Integer> all = toList( pendingCells );

		if (sprite != null && sprite.parent != null) {
			sprite.zap( enemy != null ? enemy.pos : pos );
			for (int c : all) {
				sprite.parent.addToFront( new Lightning( pos, c, null ) );
			}
		}

		for (int c : all) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			int dmg = Random.NormalIntRange( 8, 16 ) + Math.round( ch.HT * 0.10f );
			ch.damage( dmg, new MechaMagic() );
			// 命中玩家：随机一个法杖清空全部充能 + 沉默 5 回合
			if (ch == Dungeon.hero && ch.isAlive()) {
				clearRandomWand( Dungeon.hero );
				Buff.prolong( ch, Silence.class, 5f );
			}
		}
		clearPending();
	}

	/** 随机清空英雄一个法杖的全部充能（背包+装备栏）。 */
	private void clearRandomWand( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		ArrayList<Wand> wands = new ArrayList<>();
		for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()) {
			for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : bag.items) {
				if (it instanceof Wand) wands.add( (Wand) it );
			}
		}
		if (hero.belongings.weapon != null && (Object) hero.belongings.weapon instanceof Wand) {
			wands.add( (Wand) (Object) hero.belongings.weapon );
		}
		if (hero.belongings.weapon instanceof MagesStaff) {
			Wand w = ((MagesStaff) hero.belongings.weapon).getWand();
			if (w != null) wands.add( w );
		}
		if (hero.belongings.secondWep != null && (Object) hero.belongings.secondWep instanceof Wand) {
			wands.add( (Wand) (Object) hero.belongings.secondWep );
		}
		if (wands.isEmpty()) return;
		Wand target = Random.element( wands );
		target.curCharges = 0;
		target.partialCharge = 0f;
		com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();
	}

	// ==================== 技能：毁灭弹幕（基础 12/22，§5.2） ====================

	private void castBarrage() {
		yell( Messages.get( this, "barrage" ) );

		ArrayList<Integer> targets = new ArrayList<>();
		// 视野内所有敌方单位（英雄阵营）
		if (Dungeon.hero != null && Dungeon.hero.isAlive() && enemySeen) {
			targets.add( Dungeon.hero.id() );
		}
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive() || m == this) continue;
			if (m.alignment != Alignment.ALLY) continue;
			if (m.pos < 0 || m.pos >= fieldOfView.length || !fieldOfView[m.pos]) continue;
			targets.add( m.id() );
		}

		// 无可见单位：扫描 6 范围，锁定"前 1 回合移动过"的敌人（VaultSentry 口径）
		if (targets.isEmpty()) {
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if (m == null || !m.isAlive() || m == this) continue;
				if (m.alignment != Alignment.ALLY) continue;
				if (Dungeon.level.distance( pos, m.pos ) > 6) continue;
				if (!movedLastTurn( m )) continue;
				targets.add( m.id() );
			}
			if (Dungeon.hero != null && Dungeon.hero.isAlive()
					&& Dungeon.level.distance( pos, Dungeon.hero.pos ) <= 6
					&& movedLastTurn( Dungeon.hero )) {
				targets.add( Dungeon.hero.id() );
			}
		}

		if (targets.isEmpty()) {
			// 无锁定目标：不发射（冷却照常推进，下回合重试）
			cdBarrage = Math.max( 1, cdBarrage );
			return;
		}

		// 标记锁定目标
		ArrayList<Integer> mark = new ArrayList<>();
		pendingTargets = toArray( targets );
		for (int id : pendingTargets) {
			Actor a = Actor.findById( id );
			if (a instanceof Char && ((Char) a).isAlive()) {
				mark.add( ((Char) a).pos );
			}
		}
		markCells( mark );

		pendingSkill = SK_BARRAGE;
		pendingStage = 1;
		cdBarrage = CD_BARRAGE;
	}

	private void resolveBarrage() {
		ArrayList<Char> alive = new ArrayList<>();
		for (int id : pendingTargets) {
			Actor a = Actor.findById( id );
			if (a instanceof Char && ((Char) a).isAlive()
					&& ((Char) a).alignment != this.alignment) {
				alive.add( (Char) a );
			}
		}
		if (!alive.isEmpty()) {
			// 20 枚导弹由被锁定单位分摊
			int base = 20 / alive.size();
			int rem = 20 % alive.size();
			for (int i = 0; i < alive.size(); i++) {
				int count = base + (i < rem ? 1 : 0);
				for (int j = 0; j < count; j++) {
					fireMissile( alive.get( i ) );
				}
			}
		}
		clearPending();
	}

	/** 单枚导弹：5~6 物理，正常计闪避/防御；视作弹道/投掷物（剑仙/武术家格挡走 Char.damage 既有通道）。 */
	private void fireMissile( Char target ) {
		if (target == null || !target.isAlive()) return;
		// 闪避判定（attackSkill 30 vs defenseSkill，HitRoll 近似）
		int acu = attackSkill( target );
		int def = target.defenseSkill( this );
		if (Random.Float() * (acu + def) < def) {
			if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.WARNING, Messages.get( Char.class, "miss" ) );
			}
			return;
		}
		int dmg = Math.max( 0, Random.NormalIntRange( 5, 6 ) - target.drRoll() );
		if (dmg > 0) {
			target.damage( dmg, this );   // src=this：格挡反弹通道自动生效（伤害走 Char.damage）
		}
	}

	// ==================== 技能：死亡连跳（基础 10/12，§5.2） ====================

	private void castJump() {
		yell( Messages.get( this, "jump" ) );

		int target = (enemy != null && enemy.isAlive()) ? enemy.pos
				: (Dungeon.hero != null ? Dungeon.hero.pos : pos);
		pendingCenter = randomCenterNear( target, 3 );
		if (pendingCenter < 0) {
			cdJump = Math.max( 1, cdJump );
			return;
		}
		markCells( square( pendingCenter, 1 ) );   // 首个 3×3 标记

		pendingSkill = SK_JUMP;
		pendingStage = 1;
		cdJump = CD_JUMP;
	}

	private void advanceJump() {
		// 先结算上跳的落石
		resolveRocks();

		if (pendingStage >= 4) {
			clearPending();
			return;
		}

		// 跳至标记中心 + 3×3 伤害
		//2026-11-29 统一位移拦截：被缠绕/束地时无法起跳位移，原地结算落点伤害
		int from = pos;
		int landing = jumpLandingCell( pendingCenter );
		boolean boundJump = com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this );
		if (!boundJump && landing >= 0 && landing != pos) {
			if (sprite != null) {
				sprite.jump( from, landing, 1f, 0.5f, null );
			}
			move( landing, false );
		}
		PixelScene.shake( 4, 0.8f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		boolean hardAffix = Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
		boolean stronger = Dungeon.isChallenged( Challenges.STRONGER_BOSSES );
		for (int c : square( pendingCenter, 1 )) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			if (ch.flying) continue;   // 非飞行敌人
			if (ch.alignment == this.alignment) continue;
			int dmg = Random.NormalIntRange( 10, 20 );
			if (hardAffix) dmg += Random.NormalIntRange( 1, 4 );
			if (stronger) dmg += Random.NormalIntRange( 1, 5 );
			ch.damage( dmg, this );
		}

		// 每跳 +20 护盾（可叠加，4 回合后每回合衰竭 5）
		ArmorShieldBuff shield = Buff.affect( this, ArmorShieldBuff.class );
		shield.addBlock( 20, true, 4f, 5 );

		// 标记下一跳 3×3
		if (pendingStage < 3) {
			int target = (enemy != null && enemy.isAlive()) ? enemy.pos
					: (Dungeon.hero != null ? Dungeon.hero.pos : pos);
			pendingCenter = randomCenterNear( target, 3 );
			if (pendingCenter >= 0) {
				markCells( square( pendingCenter, 1 ) );
			}
		}

		// （绝命头目 / 12+挑战且开传说天赋或超级饰品）每跳额外标记 5 范围 40% 可通行格 → 下回合落石
		// 放在下一跳标记之后：落石警示标记最后绘制不被覆盖（pendingCells 仅作视觉标记，
		// 落石格存于 pendingRockCells，连跳伤害按 pendingCenter 重算，均不受影响）
		boolean extraCondition = Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				|| (Challenges.activeChallenges() >= 12 && legendOrSuperTrinket());
		if (extraCondition) {
			markRocks();
		}
		pendingStage++;
	}

	private void resolveRocks() {
		if (pendingRockCells.length == 0) return;
		for (int c : pendingRockCells) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			ch.damage( Random.NormalIntRange( 8, 12 ), this );   // 含友军（全阵营，BOSS 自身除外）
		}
		PixelScene.shake( 2, 0.5f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		pendingRockCells = new int[0];
	}

	private void markRocks() {
		ArrayList<Integer> pool = new ArrayList<>();
		for (int c : square( pos, 5 )) {
			pool.add( c );
		}
		ArrayList<Integer> chosen = new ArrayList<>();
		for (int c : pool) {
			if (Random.Float() < 0.40f) chosen.add( c );
		}
		pendingRockCells = toArray( chosen );
		markCells( chosen );
	}

	/** 连跳落点：优先中心格；不可站立时取 3×3 内最近可用格（LARGE 需 openSpace）。 */
	private int jumpLandingCell( int center ) {
		if (center < 0) return -1;
		if (canLand( center )) return center;
		int best = -1;
		float bestDist = Float.MAX_VALUE;
		for (int c : square( center, 1 )) {
			if (!canLand( c )) continue;
			float d = Dungeon.level.trueDistance( center, c );
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	private boolean canLand( int c ) {
		if (c < 0 || !Dungeon.level.insideMap( c )) return false;
		if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) return false;
		if (Char.hasProp( this, Property.LARGE ) && !Dungeon.level.openSpace[c]) return false;
		Char occ = Actor.findChar( c );
		return occ == null || occ == this;
	}

	/** 范围 radius 内随机可通行格（无则返回 -1）。 */
	private int randomCenterNear( int target, int radius ) {
		ArrayList<Integer> pool = new ArrayList<>();
		if (target >= 0) {
			for (int c : squareRaw( target, radius )) {
				if (Dungeon.level.passable[c] && !Dungeon.level.solid[c]) pool.add( c );
			}
		}
		if (pool.isEmpty()) return -1;
		return Random.element( pool );
	}

	// ==================== 技能：聚变射线（基础 20/30，§5.2） ====================

	private void castRay() {
		yell( Messages.get( this, "ray" ) );

		int target = (enemy != null && enemy.isAlive()) ? enemy.pos
				: (Dungeon.hero != null ? Dungeon.hero.pos : pos);
		pendingCenter = target;
		rayChargeLeft = 3;   // 蓄能 3 回合：20% 减伤

		ArrayList<Integer> path = rayPath( target );
		markCells( path );

		if (sprite != null) sprite.zap( target );

		pendingSkill = SK_RAY;
		pendingStage = 1;
		cdRay = CD_RAY;
	}

	/** 射线路径：从 BOSS 沿直线（朝目标方向）到边界/墙体截断（1 格宽标记）。 */
	private ArrayList<Integer> rayPath( int target ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int dx = Integer.compare( target % w, pos % w );
		int dy = Integer.compare( target / w, pos / w );
		if (dx == 0 && dy == 0) dx = 1;   // 防零方向死循环
		int x = pos % w + dx, y = pos / w + dy;
		while (x >= 0 && x < w && y >= 0 && y < h()) {
			int c = y * w + x;
			if (!Dungeon.level.insideMap( c )) break;
			if (Dungeon.level.solid[c]) break;
			cells.add( c );
			x += dx;
			y += dy;
		}
		return cells;
	}

	private int h() {
		return Dungeon.level.height();
	}

	/** 路径扩宽：每格加垂直向 ±1（宽度 +1）。 */
	private ArrayList<Integer> widenPath( ArrayList<Integer> path ) {
		ArrayList<Integer> out = new ArrayList<>();
		int w = Dungeon.level.width();
		boolean axisX = true;
		// 判断路径主轴
		if (path.size() >= 2) {
			int a = path.get( 0 ), b = path.get( 1 );
			axisX = (b % w) != (a % w);
		}
		for (int c : path) {
			if (!out.contains( c )) out.add( c );
			int perp = axisX ? w : 1;
			for (int off : new int[]{ -perp, perp }) {
				int n = c + off;
				if (n < 0 || n >= Dungeon.level.length()) continue;
				// 垂直路径水平扩宽时防行首/行尾跨界
				if (!axisX && (n / w) != (c / w)) continue;
				if (!Dungeon.level.insideMap( n )) continue;
				if (!out.contains( n )) out.add( n );
			}
		}
		return out;
	}

	private void advanceRay() {
		rayChargeLeft = Math.max( 0, rayChargeLeft - 1 );
		if (pendingStage == 1) {
			ArrayList<Integer> widened = widenPath( toList( pendingCells ) );
			markCells( widened );
			pendingStage = 2;
		} else if (pendingStage == 2) {
			ArrayList<Integer> widened = widenPath( toList( pendingCells ) );
			markCells( widened );
			pendingStage = 3;
		} else {
			resolveRayFire();
		}
	}

	private void resolveRayFire() {
		rayChargeLeft = 0;

		ArrayList<Integer> cells = toList( pendingCells );

		// 摧毁路径上所有障碍物与墙体（不含边界墙）
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		for (int c : cells) {
			int x = c % w, y = c / w;
			if (x <= 0 || y <= 0 || x >= w - 1 || y >= h - 1) continue;   // 边界墙不拆
			int t = Dungeon.level.map[c];
			if (t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.SECRET_DOOR
					|| t == Terrain.DOOR || t == Terrain.LOCKED_DOOR) {
				Level.set( c, Terrain.EMPTY_DECO );
				GameScene.updateMap( c );
			}
		}
		Dungeon.level.cleanWalls();
		Dungeon.observe();
		PixelScene.shake( 6, 1f );
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (sprite != null) sprite.zap( pendingCenter );

		// 对路径上敌人：30 + [40%最大生命 + 当前护盾值] 魔法伤害
		for (int c : cells) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			if (ch.alignment == this.alignment) continue;

			int shieldAmt = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding( ch );
			int dmg = 30 + Math.round( ch.HT * 0.40f ) + shieldAmt;
			ch.damage( dmg, new MechaMagic() );

			// 命中玩家：清空全部法杖充能（每充能回 5 血）+ 50 回合无法获得充能 + 沉默 20 回合
			if (ch == Dungeon.hero && Dungeon.hero.isAlive()) {
				int cleared = countWandCharges( Dungeon.hero );
				clearAllWandChargesLocal( Dungeon.hero );
				receiveHeal( cleared * 5 );
				EvilMageChargeDisabled( Dungeon.hero, 50 );
				Buff.prolong( Dungeon.hero, Silence.class, 20f );
			}
		}

		// 休息 3 回合
		restTurns = 3;
		yell( Messages.get( this, "ray_rest" ) );
		clearPending();
	}

	private void EvilMageChargeDisabled( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero, int turns ) {
		com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.applyChargeDisabled( hero, turns );
	}

	/** 统计英雄全部法杖当前充能总数。 */
	private int countWandCharges( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero ) {
		if (hero == null || hero.belongings == null) return 0;
		int total = 0;
		for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()) {
			for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : bag.items) {
				if (it instanceof Wand) total += Math.max( 0, ((Wand) it).curCharges );
			}
		}
		if (hero.belongings.weapon != null && (Object) hero.belongings.weapon instanceof Wand) {
			total += Math.max( 0, ((Wand) (Object) hero.belongings.weapon).curCharges );
		}
		if (hero.belongings.weapon instanceof MagesStaff) {
			Wand w = ((MagesStaff) hero.belongings.weapon).getWand();
			if (w != null) total += Math.max( 0, w.curCharges );
		}
		if (hero.belongings.secondWep != null && (Object) hero.belongings.secondWep instanceof Wand) {
			total += Math.max( 0, ((Wand) (Object) hero.belongings.secondWep).curCharges );
		}
		return total;
	}

	private void clearAllWandChargesLocal( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero ) {
		com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.clearAllWandCharges( hero );
	}

	// ==================== 携带技能掷定 ====================

	/** 携带技能：seedForDepth 三选一（随档持久化，读档不变）。 */
	private void rollCarriedSkill() {
		if (carriedRolled) return;
		carriedRolled = true;
		Random.pushGenerator( Dungeon.seedForDepth( Dungeon.depth, Dungeon.branch ) );
		Random.Long();   // 与关卡其它 seed 用途错开
		carriedSkill = 1 + Random.Int( 3 );
		Random.popGenerator();
	}

	// ==================== 下回合结算的推进 ====================

	private boolean advancePendingIfAny() {
		switch (pendingSkill) {
			case SK_BASTION:
				resolveBastionLaser();
				return false;
			case SK_BARRAGE:
				resolveBarrage();
				return false;
			case SK_JUMP:
				advanceJump();
				return true;   // 连跳为自身行动（占回合）
			case SK_RAY:
				advanceRay();
				return true;   // 蓄能为自身行动（占回合）
			default:
				return false;
		}
	}

	private void clearPending() {
		pendingSkill = SK_NONE;
		pendingStage = 0;
		pendingCells = new int[0];
		pendingTargets = new int[0];
		pendingRockCells = new int[0];
		pendingCenter = -1;
		// 打断聚变射线蓄能时同步清残留减伤，防 20% 减伤永续（resolveRayFire/die 已提前置 0，此处幂等）
		rayChargeLeft = 0;
	}

	// ==================== 工具 ====================

	private static boolean challenged() {
		return Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				|| Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
	}

	/** 开传说天赋或超级饰品（§5.1 大地护盾 50% DR / §5.2 落石条件）。 */
	private static boolean legendOrSuperTrinket() {
		return Dungeon.legendTalentsEnabled || Dungeon.legendTalentChosen || Dungeon.superTrinketsEnabled;
	}

	/** 大地护盾 50% DR 条件：12+挑战且开传说天赋或超级饰品。 */
	private boolean earthDRBoost() {
		return Challenges.activeChallenges() >= 12 && legendOrSuperTrinket();
	}

	/** 聚变射线不可打断条件：12+挑战且未开传说天赋（A8：过载仍可打断，已在 overload 分支处理）。 */
	private boolean rayNoInterrupt() {
		return Challenges.activeChallenges() >= 12 && !Dungeon.legendTalentsEnabled && !Dungeon.legendTalentChosen;
	}

	/** 视野内敌方单位数（英雄阵营，不含自身）。 */
	private int visibleEnemies() {
		int count = 0;
		if (Dungeon.hero != null && Dungeon.hero.isAlive() && enemySeen) count++;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive() || m == this) continue;
			if (m.alignment != Alignment.ALLY) continue;
			if (m.pos < 0 || m.pos >= fieldOfView.length || !fieldOfView[m.pos]) continue;
			count++;
		}
		return count;
	}

	/** 该单位上回合是否移动过（弹幕扫描口径）。 */
	private boolean movedLastTurn( Char ch ) {
		if (ch == null || prevPositions == null) return false;
		Integer prev = prevPositions.get( ch.id() );
		return prev != null && prev != ch.pos;
	}

	/** 快照所有单位当前位置（每回合 act 结束调用）。 */
	private void snapshotPositions() {
		if (prevPositions == null) prevPositions = new HashMap<>();
		else prevPositions.clear();
		if (Dungeon.hero != null) {
			prevPositions.put( Dungeon.hero.id(), Dungeon.hero.pos );
		}
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null) continue;
			prevPositions.put( m.id(), m.pos );
		}
	}

	/** 以 center 为心的 (2r+1)×(2r+1) 内可通行格（RZB 口径）。 */
	private ArrayList<Integer> square( int center, int radius ) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (center < 0 || Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
				cells.add( c );
			}
		}
		return cells;
	}

	/** 同 square 但不过滤通行性（含墙体，供随机中心预筛后自行过滤）。 */
	private ArrayList<Integer> squareRaw( int center, int radius ) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (center < 0 || Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) continue;
				cells.add( c );
			}
		}
		return cells;
	}

	private void markCells( List<Integer> cells ) {
		pendingCells = toArray( cells );
		for (int c : pendingCells) {
			GameScene.targetedCell( c, TICK );
		}
	}

	/** 从锚点环形扩散（半径≤5）找最近可用空格。 */
	private int nearestFreeCell( int x0, int y0 ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		for (int rad = 0; rad <= 5; rad++) {
			for (int dy = -rad; dy <= rad; dy++) {
				for (int dx = -rad; dx <= rad; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != rad) continue;
					int x = x0 + dx, y = y0 + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = y * w + x;
					if (!Dungeon.level.insideMap( c )) continue;
					if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
					if (Actor.findChar( c ) != null) continue;
					return c;
				}
			}
		}
		return -1;
	}

	private void receiveHeal( int amount ) {
		int heal = Math.min( amount, HT - HP );
		if (heal > 0) {
			HP += heal;
			if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
	}

	private static int[] toArray( List<Integer> list ) {
		int[] a = new int[list.size()];
		for (int i = 0; i < a.length; i++) a[i] = list.get( i );
		return a;
	}

	private static ArrayList<Integer> toList( int[] arr ) {
		ArrayList<Integer> list = new ArrayList<>();
		if (arr != null) for (int v : arr) list.add( v );
		return list;
	}

	// ==================== 被阻兜底（照 DM-300 口径，防"看得见走不到"卡关） ====================

	@Override
	protected boolean getCloser( int target ) {
		if (super.getCloser( target )) {
			return true;
		}
		if (state != HUNTING || rooted || target == pos) return false;
		return digCavesArenaToTarget( target );
	}

	private boolean digCavesArenaToTarget( int target ) {
		if (Dungeon.level.adjacent( pos, target )) return false;

		int bestpos = pos;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (Dungeon.level.insideMap( c ) && Actor.findChar( c ) == null
					&& Dungeon.level.trueDistance( bestpos, target ) > Dungeon.level.trueDistance( c, target )) {
				bestpos = c;
			}
		}
		if (bestpos == pos) return false;

		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		Rect gate = CavesBossLevel.gate;
		for (int i : PathFinder.NEIGHBOURS9) {
			int c = pos + i;
			if (!Dungeon.level.insideMap( c )) continue;
			if (Dungeon.level.map[c] == Terrain.WALL || Dungeon.level.map[c] == Terrain.WALL_DECO) {
				Point p = Dungeon.level.cellToPoint( c );
				if (p.y < gate.bottom && p.x >= gate.left - 2 && p.x < gate.right + 2) {
					continue;
				}
				if (!CavesBossLevel.diggableArea.inside( p )) {
					continue;
				}
				Level.set( c, Terrain.EMPTY_DECO );
				GameScene.updateMap( c );
			}
		}
		Dungeon.level.cleanWalls();
		Dungeon.observe();

		bestpos = pos;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (Dungeon.level.insideMap( c ) && Actor.findChar( c ) == null && Dungeon.level.openSpace[c]
					&& Dungeon.level.trueDistance( bestpos, target ) > Dungeon.level.trueDistance( c, target )) {
				bestpos = c;
			}
		}
		if (bestpos != pos) {
			move( bestpos );
		}
		PixelScene.shake( 5, 1f );
		return true;
	}

	// ==================== 血条 / 描述 / 击杀 ====================

	@Override
	public void notice() {
		if (sprite != null) super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
		// 开战音乐：机甲 BOSS 曲一阶段（口径同终结者，仅切一次）
		if (!musicStarted) {
			musicStarted = true;
			yell( Messages.get( this, "notice" ) );
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					Music.INSTANCE.play( Assets.Music.RZB_BOSS_P1, true );
				}
			} );
		}
	}

	@Override
	public String description() {
		String desc = super.description();
		if (Dungeon.level != null && Dungeon.level.heroMindVisionActive) {
			rollCarriedSkill();
			StringBuilder sb = new StringBuilder( desc );
			sb.append( "\n\n" ).append( Messages.get( this, "desc_mindvision" ) );
			sb.append( "\n" ).append( Messages.get( this, "skill_carried" ) ).append( ": " ).append( carriedSkillName() )
					.append( " (" ).append( carriedCd() ).append( ")" );
			sb.append( "\n" ).append( Messages.get( this, "barrage" ) ).append( ": " ).append( Math.max( 0, cdBarrage ) );
			sb.append( "\n" ).append( Messages.get( this, "jump" ) ).append( ": " ).append( Math.max( 0, cdJump ) );
			sb.append( "\n" ).append( Messages.get( this, "ray" ) ).append( ": " ).append( Math.max( 0, cdRay ) );
			return sb.toString();
		}
		return desc;
	}

	private String carriedSkillName() {
		switch (carriedSkill) {
			case SK_ORB:     return Messages.get( this, "orb" );
			case SK_EARTH:   return Messages.get( this, "earth" );
			case SK_BASTION: return Messages.get( this, "bastion" );
			default:         return Messages.get( this, "orb" );
		}
	}

	private int carriedCd() {
		switch (carriedSkill) {
			case SK_ORB:     return Math.max( 0, cdOrb );
			case SK_EARTH:   return Math.max( 0, cdEarth );
			case SK_BASTION: return Math.max( 0, cdBastion );
			default:         return 0;
		}
	}

	@Override
	public void die( Object cause ) {
		// 收起技能残留
		clearPending();
		overloadTurns = 0;
		rayChargeLeft = 0;

		super.die( cause );

		// 横幅（DM-300 同款流程）
		GameScene.bossSlain();

		// 关卡封锁解除 + DM-300 死亡流程（15 层替代 DM-300，不解除将卡关）
		Dungeon.level.unseal();
		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge) {
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[2] += 3000;
		LloydsBeacon beacon = Dungeon.hero.belongings.getItem( LloydsBeacon.class );
		if (beacon != null) {
			beacon.upgrade();
		}

		// 大军召唤物随 BOSS 死亡清场（增援清场标记口径；分裂体不带该标记，不清场）
		ArrayList<Mob> toClear = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m != null && m.isAlive() && m.buff( BossReinforcementTag.class ) != null) {
				toClear.add( m );
			}
		}
		for (Mob m : toClear) {
			m.die( this );
		}

		// 死亡分裂（§4.1）：相邻空格召唤 4 只召唤池机器人（独立随机，无精英）
		yell( Messages.get( this, "defeated" ) );
		splitOnDeath();

		// 掉落：邪能碎片 ×3（§6.1）
		for (int i = 0; i < 3; i++) {
			Heap heap = Dungeon.level.drop( new MetalShard(), pos );
			if (heap != null && heap.sprite != null) {
				heap.sprite.drop();
			}
		}

		// 解锁判定：非作弊局 50%，12+挑战 100%（QuestManager 管线，A11 无兜底）
		if (!Dungeon.consoleCheated
				&& (Challenges.activeChallenges() >= 12 || Random.Int( 2 ) == 0)) {
			QuestManager.grantBossUnlockReward();
		}
		// 注：完美机甲不掉王冠（15 层替代 DM-300 形态，口径同终结者）
	}

	/** 死亡分裂：8 向相邻空格召唤 4 只召唤池机器人（不足时就近扩散）。 */
	private void splitOnDeath() {
		int spawned = 0;
		ArrayList<Integer> used = new ArrayList<>();
		for (int rad = 1; rad <= 3 && spawned < 4; rad++) {
			ArrayList<Integer> ring = new ArrayList<>();
			int w = Dungeon.level.width();
			int cx = pos % w, cy = pos / w;
			for (int dy = -rad; dy <= rad; dy++) {
				for (int dx = -rad; dx <= rad; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != rad) continue;
					int x = cx + dx, y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
					int c = y * w + x;
					if (!Dungeon.level.insideMap( c )) continue;
					if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
					if (Actor.findChar( c ) != null || used.contains( c )) continue;
					ring.add( c );
				}
			}
			for (int c : ring) {
				if (spawned >= 4) break;
				spawnPoolRobot( c, false );
				used.add( c );
				spawned++;
			}
		}
	}

	/** BOSS 无常规掉落（邪能碎片与解锁在 die() 专用通道）。 */
	@Override
	public void rollToDropLoot() {
		// BOSS：无掉落
	}

	// ==================== 序列化 ====================

	private static final String CARRIED = "pm_carried";
	private static final String CARRIED_ROLLED = "pm_carried_rolled";
	private static final String CD_ORB_KEY = "pm_cd_orb";
	private static final String CD_EARTH_KEY = "pm_cd_earth";
	private static final String CD_BASTION_KEY = "pm_cd_bastion";
	private static final String CD_BARRAGE_KEY = "pm_cd_barrage";
	private static final String CD_JUMP_KEY = "pm_cd_jump";
	private static final String CD_RAY_KEY = "pm_cd_ray";
	private static final String PEND_SKILL = "pm_pend_skill";
	private static final String PEND_STAGE = "pm_pend_stage";
	private static final String PEND_CELLS = "pm_pend_cells";
	private static final String PEND_TARGETS = "pm_pend_targets";
	private static final String PEND_ROCKS = "pm_pend_rocks";
	private static final String PEND_CENTER = "pm_pend_center";
	private static final String EARTH_GROW_TURNS = "pm_earth_grow_turns";
	private static final String EARTH_GROW_PENDING = "pm_earth_grow_pending";
	private static final String EARTH_SHIELD_ACTIVE = "pm_earth_shield_active";
	private static final String BASTION_ACTIVE = "pm_bastion_active";
	private static final String DESPERATE_USED = "pm_desperate_used";
	private static final String DESPERATE_DR = "pm_desperate_dr";
	private static final String ELECTRIC_HITS = "pm_electric_hits";
	private static final String OVERLOAD_TURNS = "pm_overload_turns";
	private static final String OVERLOAD_IMMUNE = "pm_overload_immune";
	private static final String ARMY_WAVES = "pm_army_waves";
	private static final String ARMY_FIRST = "pm_army_first";
	private static final String ARMY_TIMER = "pm_army_timer";
	private static final String RAY_CHARGE = "pm_ray_charge";
	private static final String REST_TURNS = "pm_rest_turns";
	private static final String MUSIC_STARTED = "pm_music_started";
	private static final String FINALE = "pm_finale";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CARRIED, carriedSkill );
		bundle.put( CARRIED_ROLLED, carriedRolled );
		bundle.put( CD_ORB_KEY, cdOrb );
		bundle.put( CD_EARTH_KEY, cdEarth );
		bundle.put( CD_BASTION_KEY, cdBastion );
		bundle.put( CD_BARRAGE_KEY, cdBarrage );
		bundle.put( CD_JUMP_KEY, cdJump );
		bundle.put( CD_RAY_KEY, cdRay );
		bundle.put( PEND_SKILL, pendingSkill );
		bundle.put( PEND_STAGE, pendingStage );
		bundle.put( PEND_CELLS, pendingCells );
		bundle.put( PEND_TARGETS, pendingTargets );
		bundle.put( PEND_ROCKS, pendingRockCells );
		bundle.put( PEND_CENTER, pendingCenter );
		bundle.put( EARTH_GROW_TURNS, earthGrowTurns );
		bundle.put( EARTH_GROW_PENDING, earthGrowPending );
		bundle.put( EARTH_SHIELD_ACTIVE, earthShieldActive );
		bundle.put( BASTION_ACTIVE, bastionActive );
		bundle.put( DESPERATE_USED, desperateUsed );
		bundle.put( DESPERATE_DR, desperateDRLeft );
		bundle.put( ELECTRIC_HITS, electricHits );
		bundle.put( OVERLOAD_TURNS, overloadTurns );
		bundle.put( OVERLOAD_IMMUNE, overloadImmuneTurns );
		bundle.put( ARMY_WAVES, armyWavesUsed );
		bundle.put( ARMY_FIRST, armyFirstDone );
		bundle.put( ARMY_TIMER, armyTimer );
		bundle.put( RAY_CHARGE, rayChargeLeft );
		bundle.put( REST_TURNS, restTurns );
		bundle.put( MUSIC_STARTED, musicStarted );
		bundle.put( FINALE, finaleStarted );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		carriedSkill = bundle.getInt( CARRIED );
		carriedRolled = bundle.contains( CARRIED_ROLLED ) && bundle.getBoolean( CARRIED_ROLLED );
		if (!carriedRolled) rollCarriedSkill();
		cdOrb = bundle.getInt( CD_ORB_KEY );
		cdEarth = bundle.getInt( CD_EARTH_KEY );
		cdBastion = bundle.getInt( CD_BASTION_KEY );
		cdBarrage = bundle.getInt( CD_BARRAGE_KEY );
		cdJump = bundle.getInt( CD_JUMP_KEY );
		cdRay = bundle.getInt( CD_RAY_KEY );
		pendingSkill = bundle.getInt( PEND_SKILL );
		pendingStage = bundle.getInt( PEND_STAGE );
		pendingCells = bundle.contains( PEND_CELLS ) ? bundle.getIntArray( PEND_CELLS ) : new int[0];
		pendingTargets = bundle.contains( PEND_TARGETS ) ? bundle.getIntArray( PEND_TARGETS ) : new int[0];
		pendingRockCells = bundle.contains( PEND_ROCKS ) ? bundle.getIntArray( PEND_ROCKS ) : new int[0];
		pendingCenter = bundle.getInt( PEND_CENTER );
		earthGrowTurns = bundle.getInt( EARTH_GROW_TURNS );
		earthGrowPending = bundle.getInt( EARTH_GROW_PENDING );
		earthShieldActive = bundle.getBoolean( EARTH_SHIELD_ACTIVE );
		bastionActive = bundle.getBoolean( BASTION_ACTIVE );
		desperateUsed = bundle.getBoolean( DESPERATE_USED );
		desperateDRLeft = bundle.getInt( DESPERATE_DR );
		electricHits = bundle.getInt( ELECTRIC_HITS );
		overloadTurns = bundle.getInt( OVERLOAD_TURNS );
		overloadImmuneTurns = bundle.getInt( OVERLOAD_IMMUNE );
		armyWavesUsed = bundle.getInt( ARMY_WAVES );
		armyFirstDone = bundle.getBoolean( ARMY_FIRST );
		armyTimer = bundle.getInt( ARMY_TIMER );
		rayChargeLeft = bundle.getInt( RAY_CHARGE );
		restTurns = bundle.getInt( REST_TURNS );
		musicStarted = bundle.getBoolean( MUSIC_STARTED );
		finaleStarted = bundle.getBoolean( FINALE );

		BossHealthBar.assignBoss( this );
	}
}
