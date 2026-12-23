/*
 * 战火支线BOSS「RZB-YQ60型终结机器人」（T-D：BOSS本体与全部技能）
 *
 * 数值口径来源：docs/战火支线BOSS/ALIGNMENT_战火支线BOSS.md §1、§4.3/§4.4、§9；接口契约：DESIGN §2.3。
 * - 属性：HP 350（走 BossAffixFuncs.bossHp，深度20下词条挑战×2.0）/ 攻15~37 / 防 drRoll 0~17 /
 *   命中35 / 闪避20 / 经验11 / 魔抗=每次受魔法伤害掷 5~15 减免；
 *   properties = BOSS + INORGANIC + LARGE；免疫 Sleep、击退(Property.IMMOVABLE)、中毒(Poison)；
 *   抗性清单照 §4.6（Terror/Charm/Vertigo/Cripple/Chill/Frost/Roots/Slow）。
 * - 钻头/被阻兜底：getCloser 被阻挡时，战火层（WarSideBossLevel）钻可破坏墙并移动；
 *   第15层代替 DM-300 形态（CavesBossLevel）移植 DM-300 的被阻兜底（拆竞技场墙后朝目标挪 1 格）——
 *   否则"看得见英雄却走不到"时会原地 spend(TICK) 施法不动（2026-10-15 修）。
 * - 落地：landFromAbove（level.spawnBoss 调用）：烟雾/震屏 + 3×3 内敌方 10~20 物理 + 血条/音乐开战。
 * - 被动：75%/9%（挑战追加 33%）锁血无敌 + 四角各 1 只电元素，本波全灭解除。
 * - 移速（2026-10-16 新增）：**召唤电元素（闪电球）期间自身移速减半**，直到本波电元素被玩家全部摧毁。
 *   实现＝复写 speed()（见 §移速）；不影响攻速/技能冷却。详见该方法注释中的"Adrenaline 排除"说明。
 * - 四技能：炸弹小人(初冷8/冷却12)、闪电场(9/15)、跳频闪电(9/6)、第四技能种子二选一（崩山陨石坠11/20 或 死亡冲撞11/12）。
 *   第15层形态：无闪电场；炸弹小人 12/16、跳频闪电 17/14（1/2 技能各 +4/+8，2026-10-15）。
 *   全部"标记→下回合结算"（标记在 T，结算在 T+1 行动开始，不额外占用行动格）；
 *   施法窗口被硬控（麻痹等）命中 → 本次技能作废（清 pending、撤 50% 减伤；冷却不返还）。
 *   崩山陨石坠最终阶段：BOSS 起跳并落到"范围中心格"（中心不可站立时取 7×7 内最近可用格）。
 * - 灵视：heroMindVisionActive 时 description() 追加各技能剩余冷却 + 第四技能名。
 * - 击杀：die → WarSideBossLevel.onBossDefeated()（instanceof 保护）+ 台词；仅经验无掉落；
 *   仅调用 GameScene.bossSlain()（已核对：内部只出横幅 + depth==10 观察者模式，不写主线徽章统计）。
 * - 音乐：开战切机甲BOSS曲一阶段（Assets.Music.RZB_BOSS_P1）；HP≤1/3 切二阶段（RZB_BOSS_P2）。
 *   入场演出期间（本BOSS尚未出现）由关卡维持战火WAR曲，不在进入房间时改曲。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.consumables.TerminatorCore;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RZBBossSprite;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

@SuppressWarnings({"rawtypes"})
public class RZBBoss extends Mob {

	// ==================== 技能编号（pending 状态机） ====================
	private static final int SK_NONE   = 0;
	private static final int SK_BOMBS  = 1;   // 炸弹小人
	private static final int SK_FIELD  = 2;   // 闪电场
	private static final int SK_CHAIN  = 3;   // 跳频闪电（落雷）
	private static final int SK_LINGER = 4;   // 跳频闪电（后续电场扩散）
	private static final int SK_METEOR = 5;   // 崩山陨石坠（多阶段）
	private static final int SK_CRASH  = 6;   // 死亡冲撞（多阶段：标记→扩宽→冲撞→地震）

	// ==================== 冷却（初冷/冷却，照 §1 表） ====================
	//2026-10-14 调整：炸弹小人冷却 +4、闪电场冷却 +3（初冷与常规冷却都加；两种BOSS形态均生效）
	private static final int CD_BOMBS_INIT = 8,  CD_BOMBS = 12;
	private static final int CD_FIELD_INIT = 9,  CD_FIELD = 15;
	private static final int CD_CHAIN_INIT = 9,  CD_CHAIN = 6;
	private static final int CD_FOURTH_INIT = 11, CD_METEOR = 20, CD_CRASH = 12;

	//2026-10-15 调整：第15层（代替 DM-300 形态）1技能/2技能冷却分别 +4/+8（初冷与常规冷却都加）。
	//"2技能"=跳频闪电——该形态无闪电场技能（act() 里 flash 被 !dm300Replacement 跳过），
	//灵视描述里的技能顺序也只有 炸弹小人 / 跳频闪电 / 第四技能，故按显示顺序取前两个。
	private static final int CD_BOMBS_REPL_INIT = CD_BOMBS_INIT + 4, CD_BOMBS_REPL = CD_BOMBS + 4;
	private static final int CD_CHAIN_REPL_INIT = CD_CHAIN_INIT + 8, CD_CHAIN_REPL = CD_CHAIN + 8;

	/** 是否"代替 DM-300 生成"的形态（由 CavesBossLevel 按种子 50% 决定；更弱、无闪电场）。 */
	private boolean dm300Replacement = false;

	{
		spriteClass = RZBBossSprite.class;

		BossAffixFuncs.applyToBoss( this );
		//形态数值（默认=战火形态；代替DM-300形态由 markAsDm300Replacement 重算）
		applyFormStats();

		properties.add( Property.BOSS );
		properties.add( Property.INORGANIC );
		properties.add( Property.LARGE );
		// 额外免疫：击退（§9.4，同地精几何学家先例；不影响自身脚本 move 位移）
		properties.add( Property.IMMOVABLE );
	}

	// ==================== 形态数值（战火形态 / 代替DM-300形态） ====================

	/** 应用当前形态数值：战火形态（列1：550血/24~40/防0~17/魔抗5~15/命中35/闪避20/经验40）；
	 *  代替DM-300形态（列2：350血/15~25/防4~10/魔抗0/命中30/闪避20/经验30）。
	 *  血量口径沿用既有 bossHp（词条挑战：深度20 ×2.0 + 更强BOSS增量 150）。 */
	private void applyFormStats() {
		int baseHp = dm300Replacement ? 350 : 550;
		HT = HP = BossAffixFuncs.bossHp( baseHp, 150 );
		EXP = dm300Replacement ? 30 : 40;
		defenseSkill = 20;   // 闪避 20（两种形态一致）
	}

	/** 由 CavesBossLevel 调用：标记为"代替 DM-300 生成"的形态（更弱、无闪电场）。 */
	public void markAsDm300Replacement() {
		if (dm300Replacement) return;
		dm300Replacement = true;
		applyFormStats();
		//1技能/2技能冷却 +4/+8（仅本形态）。字段初始化器在本实例初始化块之后执行，
		//故初冷必须在此补设（applyFormStats 内设置会被后面的字段初始化覆盖）。
		cdBombs = CD_BOMBS_REPL_INIT;
		cdChain = CD_CHAIN_REPL_INIT;
	}

	/** 是否为"代替 DM-300 生成"的形态。 */
	public boolean isDm300Replacement() {
		return dm300Replacement;
	}

	/** 代替 DM-300 生成时的入场（由 CavesBossLevel 调用）：不播"机甲降临"演出与战曲，
	 *  仅置位"已落地"并进入 WANDERING（保持 DM-300 原有的关卡节奏）。 */
	public void spawnAsDm300Replacement( int landingCell ) {
		if (Dungeon.level != null && landingCell >= 0 && landingCell < Dungeon.level.length()) {
			pos = landingCell;
		}
		landed = true;
		state = WANDERING;
	}

	@Override
	public int damageRoll() {
		return dm300Replacement ? Random.NormalIntRange( 15, 25 )    // 攻 15~25
				: Random.NormalIntRange( 24, 40 );                   // 攻 24~40
	}

	@Override
	public int attackSkill( Char target ) {
		return dm300Replacement ? 30 : 35;                           // 命中 30 / 35
	}

	@Override
	public int drRoll() {
		return super.drRoll() + (dm300Replacement
				? Random.NormalIntRange( 4, 10 )                     // 防御 4~10
				: Random.NormalIntRange( 0, 17 ));                   // 防御 0~17
	}

	// ==================== 免疫 / 抗性（照 §4.6） ====================
	{
		immunities.add( Sleep.class );
		immunities.add( Poison.class );   // 额外免疫：中毒（§9.4；INORGANIC 亦给，显式保留）

		resistances.add( Terror.class );
		resistances.add( Charm.class );
		resistances.add( Vertigo.class );
		resistances.add( Cripple.class );
		resistances.add( Chill.class );
		resistances.add( Frost.class );
		resistances.add( Roots.class );
		resistances.add( Slow.class );
	}

	// ==================== 状态字段 ====================
	/** 是否已从上方落地（未落地前不行动；level.spawnBoss 后由 landFromAbove 置 true）。 */
	private boolean landed = false;

	/** 被动无敌档位是否生效（本波电元素未全灭时为 true，仅免伤，钻头/技能仍可执行）。 */
	private boolean invulnTierActive = false;
	/** 被动阈值数组（降序：75、[33]、9），与已推进到的下标。 */
	private final int[] thresholds;
	private int nextThresholdIdx = 0;

	/** 本波电元素的 Actor id（按召唤顺序），用于重建轮转序。 */
	private int[] teslaIds = new int[0];
	/** 电元素顺时针轮转索引 + 本回合是否已授予充能（节流：一回合至多一次）。 */
	private int teslaRotationIdx = 0;
	private boolean teslaChargedThisRound = false;

	/** 技能冷却（初始初冷）。 */
	private int cdBombs = CD_BOMBS_INIT;
	private int cdField = CD_FIELD_INIT;
	private int cdChain = CD_CHAIN_INIT;
	private int cdFourth = CD_FOURTH_INIT;

	/** 第四技能：种子固定二选一（true=崩山陨石坠；false=死亡冲撞）。 */
	private boolean meteorSkill = false;
	private boolean fourthSkillRolled = false;

	/** 下回合结算的状态机。 */
	private int pendingSkill = SK_NONE;
	private int pendingStage = 0;
	private int[] pendingCells = new int[0];
	private int pendingCenter = -1;
	private int pendingDir = 0;              // 冲撞方向（+1/-1）
	private boolean pendingHorizontal = true; // 冲撞是否为水平方向

	/** 崩山蓄力（50% 减伤）标记。 */
	private boolean meteorCharge = false;

	/** 终曲音乐是否已切换。 */
	private boolean finaleStarted = false;

	{
		ArrayList<Integer> t = new ArrayList<>();
		t.add( 75 );
		t.add( 9 );
		if (challenged()) t.add( 33 );   // 绝命头目/词条挑战追加 33% 档
		t.sort( Collections.reverseOrder() );
		thresholds = new int[t.size()];
		for (int i = 0; i < t.size(); i++) thresholds[i] = t.get(i);
	}

	// ==================== 对外公开 API（DESIGN §2.3） ====================

	/** 落地结算（由 level.spawnBoss 调用）：落点烟雾+震屏；3×3 内敌方 10~20 物理；开战（血条+音乐）。 */
	public void landFromAbove( int landingCell ) {
		if (Dungeon.level != null && landingCell >= 0 && landingCell < Dungeon.level.length()) {
			pos = landingCell;
		}
		landed = true;

		// 落点特效
		CellEmitter.get( pos ).burst( SmokeParticle.FACTORY, 20 );
		PixelScene.shake( 5, 1f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		// 以落点为中心 3×3 内所有敌方（alignment != this.alignment）造成 10~20 物理
		for (int c : square( pos, 1 )) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			if (ch.alignment == this.alignment) continue;
			ch.damage( Random.NormalIntRange( 10, 20 ), this );
		}

		// 战斗开始：血条绑定 + 黄血条 + 机甲BOSS曲一阶段（BOSS出现后才切曲）
		BossHealthBar.assignBoss( this );
		BossHealthBar.bleed( true );
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				Music.INSTANCE.play( Assets.Music.RZB_BOSS_P1, true );
			}
		} );

		state = HUNTING;
		enemy = Dungeon.hero;
	}

	/** 电元素轮转（仅"无敌人可打、向BOSS充能"时使用）：轮到时返回 true 并推进轮转索引。 */
	public boolean teslaRotationAllows( RZBTeslaElement element ) {
		if (element == null || teslaChargedThisRound) return false;
		ArrayList<RZBTeslaElement> wave = aliveTeslaWave();
		int size = wave.size();
		if (size <= 0) return false;
		int idx = wave.indexOf( element );
		if (idx < 0) return false;
		if (idx != (teslaRotationIdx % size)) return false;
		teslaChargedThisRound = true;
		teslaRotationIdx = (teslaRotationIdx + 1) % size;
		return true;
	}

	/** 电元素充能命中BOSS：HP+5（上限HT）+ 攻速+50% 持续2回合。 */
	public void receiveTeslaCharge() {
		if (HP < HT) {
			int heal = Math.min( 5, HT - HP );
			HP += heal;
			if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
		Buff.affect( this, Adrenaline.class, 2f );
	}

	/** 单只电元素死亡回调：本波剩余为0 → 解除无敌。 */
	public void onTeslaElementDeath( RZBTeslaElement element ) {
		if (invulnTierActive && aliveTeslaWave().isEmpty()) {
			loseInvulnerabilityTier();
		}
	}

	/** 当前是否处于被动无敌（钻头/技能仍可执行，仅免伤）。 */
	public boolean isInvulnTierActive() {
		return invulnTierActive;
	}

	// ==================== 主循环 ====================

	@Override
	protected boolean act() {

		// 电元素轮转节流：每回合至多授予一次充能
		teslaChargedThisRound = false;

		// 未落地：不行动
		if (!landed) {
			spend( TICK );
			return true;
		}

		// 硬控打断（2026-10-15）：技能释放期间（标记→结算的多阶段窗口）被硬控命中
		// → 本次技能作废：清空 pending、撤掉崩山蓄力减伤（冷却不返还，转好后再放）。
		// 硬控口径 = 麻痹（paralysed）或沉睡（Sleep buff）。注：本形态免疫 Sleep（§4.6），
		// 故"沉睡"这一支对本 BOSS 实际不生效（保留口径一致性；史莱姆王无此免疫，见其实现）。
		if (paralysed > 0 || buff( Sleep.class ) != null) {
			if (pendingSkill != SK_NONE) {
				clearPending();
				meteorCharge = false;
				GLog.w( "终结机器人施法被打断！" );
			}
			spend( TICK );
			return true;
		}

		// 自愈：无敌档位却已无存活电元素（读档丢失等）→ 解除无敌
		if (invulnTierActive && aliveTeslaWave().isEmpty()) {
			loseInvulnerabilityTier();
		}

		// 先推进"上回合标记"的结算（不占用本回合行动；冲撞除外，见返回值）
		boolean pendingConsumed = advancePendingIfAny();
		if (pendingConsumed) {
			spend( TICK );
			return true;
		}

		// 冷却递减
		if (cdBombs  > 0) cdBombs--;
		if (cdField  > 0) cdField--;
		if (cdChain  > 0) cdChain--;
		if (cdFourth > 0) cdFourth--;

		// 视野 / 索敌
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
			spend( TICK );
			return true;
		}
		if (state != HUNTING) state = HUNTING;
		if (enemySeen) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		if (!BossHealthBar.isAssigned()) BossHealthBar.assignBoss( this );

		// 技能释放（标记；按固定优先级，一次至多一个）
		// 代替DM-300形态没有闪电场技能 → 跳过 castField（冷却推进到 0 也不再触发）
		if (cdBombs  <= 0) { castBombs();  spend( TICK ); return true; }
		if (cdField  <= 0 && !dm300Replacement) { castField();  spend( TICK ); return true; }
		if (cdChain  <= 0) { castChain();  spend( TICK ); return true; }
		if (cdFourth <= 0) { castFourth(); spend( TICK ); return true; }

		// 常规索敌/移动/普攻（Hunting 状态机；doAttack 已覆写为永不返回 false）
		return super.act();
	}

	/** 近战：结算与演出分离，永不返回 false（口径同本工程既有自定义BOSS，防动画完成事件丢失导致卡关）。 */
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
		attack( enemy );
		Invisibility.dispel( this );
		spend( attackDelay() );
		return true;
	}

	// ==================== 移速：召唤闪电球（电元素）期间减半 ====================

	/**
	 * 召唤电元素（闪电球）期间**自身移速减半**，直到本波电元素被玩家全部摧毁。
	 *
	 * 口径依据：SPD 中"移速"完全由 {@link Char#speed()} 决定 —— Mob 的三处移动
	 * （Wandering 1680 / Hunting 1736 / Fleeing 1841）均为 `spend( 1 / speed() )`，
	 * 即速度减半 ⇒ 每走 1 格消耗 2 回合。故复写 speed() 即可**精确**实现"移速减半"，
	 * 且**不波及其它行为**（{@code Mob.attackDelay()} 不经 speed()；技能施放走 spend(TICK)）。
	 *
	 * 生效窗口 = {@code invulnTierActive}（与本波电元素"锁血无敌"同一开关）：
	 * 召唤时由 triggerTeslaWave() 置位，本波全灭时由 loseInvulnerabilityTier() 清除。
	 *
	 * ⚠ Adrenaline 排除（重要）：本 BOSS 的电元素在"范围内无敌人可打"时会按召唤顺序轮流向
	 * BOSS 充能，并授予 Adrenaline（Char.speed() 中 ×2 移速）。四个电元素生成在关卡四角，
	 * 通常都在英雄射程（4 格）之外 ⇒ 充能几乎每回合发生、Adrenaline 近乎常驻。若不做处理，
	 * 召唤期的移速减半会被自家充能**恒定抵消**（0.5×2=1.0），该机制形同不存在。
	 * 因此减速生效期间显式除掉 Adrenaline 的移速倍率：充能照旧给"攻速+50%"
	 * （attackDelay 侧不受影响），只是不再回补移速。
	 */
	@Override
	public float speed() {
		float s = super.speed();
		if (invulnTierActive) {
			if (buff( Adrenaline.class ) != null) s /= 2f;   // 排除充能 Adrenaline 的移速倍率
			s *= 0.5f;                                        // 召唤闪电球期间移速减半
		}
		return s;
	}

	// ==================== 钻头（getCloser 覆盖） ====================

	@Override
	protected boolean getCloser( int target ) {
		if (super.getCloser( target )) {
			return true;
		}
		// 被阻挡：若正前方是可破坏墙则钻碎并移动（永不破坏外圈；非本层不强转）
		if (state != HUNTING || rooted || target == pos) return false;

		if (Dungeon.level instanceof WarSideBossLevel) {
			WarSideBossLevel level = (WarSideBossLevel) Dungeon.level;
			int best = -1;
			float bestDist = Float.MAX_VALUE;
			for (int i : PathFinder.NEIGHBOURS8) {
				int c = pos + i;
				if (!level.insideMap( c )) continue;
				if (!level.isDiggableWall( c )) continue;
				float d = level.trueDistance( c, target );
				if (d < bestDist) {
					bestDist = d;
					best = c;
				}
			}
			if (best >= 0) {
				if (level.digWall( best )) {
					PixelScene.shake( 5, 1f );
					// 破坏后若能通行则移动（不额外 spend；本回合时间由调用方统一结算）
					if (level.passable[best] && Actor.findChar( best ) == null) {
						move( best );
					}
					return true;
				}
			}
			return false;
		}

		// 第15层（代替 DM-300 形态）：移植 DM-300 的被阻兜底（DM300.getCloser）。
		// 该形态在 CavesBossLevel 上，原本没有任何被阻兜底 —— 只要"看得见英雄却走不到"，
		// Mob.Hunting 就会走 handleUnreachableTarget 原地 spend(TICK) → 表现为"只会施法、从不挪动"。
		if (dm300Replacement && Dungeon.level instanceof CavesBossLevel) {
			return digCavesArenaToTarget( target );
		}
		return false;
	}

	/**
	 * 代替 DM-300 形态在洞穴竞技场被阻时的兜底（口径照 DM300.getCloser 的被阻分支）：
	 * 先确认"有相邻空格更靠近目标"，再拆掉自身周围【竞技场内、非门区】的墙，最后朝更近的空格挪 1 格。
	 * 只拆 CavesBossLevel.diggableArea 内的墙、且不拆门区及其左右 2 格（防挖穿关卡/挖掉门）。
	 */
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
					continue;   // 不拆门区及其两侧
				}
				if (!CavesBossLevel.diggableArea.inside( p )) {
					continue;   // 只拆竞技场内的墙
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

	// ==================== 被动：电元素波次 ====================

	private void triggerTeslaWave() {
		invulnTierActive = true;
		if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "invulnerable" ) );
		yell( Messages.get( this, "charging" ) );
		spawnTeslaWave();
	}

	private void loseInvulnerabilityTier() {
		if (!invulnTierActive) return;
		invulnTierActive = false;
		if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "charge_lost" ) );
		yell( Messages.get( this, "charge_lost" ) );
	}

	/** 四角（3,1）/(W-4,1)/(3,H-2)/(W-4,H-2) 一带空地各生成 1 只电元素（共4只）。 */
	private void spawnTeslaWave() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int[][] anchors = {
				{ 3, 1 },
				{ w - 4, 1 },
				{ 3, h - 2 },
				{ w - 4, h - 2 }
		};
		ArrayList<Integer> ids = new ArrayList<>();
		for (int[] a : anchors) {
			int cell = nearestFreeCell( a[0], a[1] );
			if (cell < 0) continue;
			RZBTeslaElement e = new RZBTeslaElement();
			e.pos = cell;
			e.state = e.HUNTING;
			e.setBoss( this );
			GameScene.add( e );
			Dungeon.level.occupyCell( e );
			SummonTags.markSummoned( e );   //召唤物口径：疯狂炸弹人电元素（2026-10-18 补全召唤物名单）
			ids.add( e.id() );
		}
		teslaIds = toArray( ids );
		teslaRotationIdx = 0;
		teslaChargedThisRound = false;
	}

	/** 本波存活电元素（按 teslaIds 顺序解析，已死者自然排除）。 */
	private ArrayList<RZBTeslaElement> aliveTeslaWave() {
		ArrayList<RZBTeslaElement> list = new ArrayList<>();
		for (int id : teslaIds) {
			Actor a = Actor.findById( id );
			if (a instanceof RZBTeslaElement && ((RZBTeslaElement) a).isAlive()) {
				list.add( (RZBTeslaElement) a );
			}
		}
		return list;
	}

	// ==================== 伤害 / 免伤 ====================

	@Override
	public void damage( int dmg, Object src ) {
		if (!BossHealthBar.isAssigned()) notice();

		// 被动无敌档位：完全免伤（含过量伤害）
		if (invulnTierActive) {
			if (sprite != null && dmg > 0) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "invulnerable" ) );
			}
			return;
		}

		// 魔抗：每次受魔法伤害掷 5~15 减免（代替DM-300形态魔抗为 0 → 不减免）
		if (!dm300Replacement && dmg > 0 && src != null && AntiMagic.RESISTS.contains( src.getClass() )) {
			dmg -= Random.NormalIntRange( 5, 15 );
			if (dmg < 0) dmg = 0;
		}

		// 崩山蓄力期间 50% 减伤
		if (dmg > 0 && meteorCharge) {
			dmg = Math.round( dmg * 0.5f );
		}

		// 被动阈值（锁血至阈值，过量伤害无效）
		if (dmg > 0 && nextThresholdIdx < thresholds.length) {
			int th = thresholdHP( nextThresholdIdx );
			if (HP > th && HP - dmg <= th) {
				HP = th;
				nextThresholdIdx++;
				triggerTeslaWave();
				return;
			}
		}

		int preHP = HP;
		super.damage( dmg, src );

		int taken = preHP - HP;
		if (taken > 0) {
			LockedFloor lock = Dungeon.hero != null ? Dungeon.hero.buff( LockedFloor.class ) : null;
			if (lock != null && src != null && !isImmune( src.getClass() ) && !isInvulnerable( src.getClass() )) {
				lock.addTime( Dungeon.isChallenged( Challenges.STRONGER_BOSSES ) ? taken / 2f : taken );
			}
		}

		checkFinale();
	}

	@Override
	public boolean isInvulnerable( Class effect ) {
		return invulnTierActive || super.isInvulnerable( effect );
	}

	private int thresholdHP( int idx ) {
		return Math.max( 1, Math.round( HT * thresholds[idx] / 100f ) );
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

	// ==================== 技能：炸弹小人（4/8） ====================

	private void castBombs() {
		yell( Messages.get( this, "bombs" ) );

		ArrayList<Integer> pool = new ArrayList<>();
		int w = Dungeon.level.width();
		for (int dy = -3; dy <= 3; dy++) {
			for (int dx = -3; dx <= 3; dx++) {
				if (dx == 0 && dy == 0) continue;
				if (Math.max( Math.abs( dx ), Math.abs( dy ) ) > 3) continue;
				int x = (pos % w) + dx, y = (pos / w) + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
				if (Actor.findChar( c ) != null) continue;
				pool.add( c );
			}
		}
		Collections.shuffle( pool );
		ArrayList<Integer> chosen = new ArrayList<>();
		for (int c : pool) {
			if (chosen.size() >= 4) break;
			chosen.add( c );
		}

		markCells( chosen );
		pendingSkill = SK_BOMBS;
		pendingStage = 1;
		cdBombs = dm300Replacement ? CD_BOMBS_REPL : CD_BOMBS;
	}

	private void resolveBombs() {
		for (int c : pendingCells) {
			RZBBombMinion m = new RZBBombMinion();
			m.pos = c;
			GameScene.add( m );
			ScrollOfTeleportation.appear( m, c );
			SummonTags.markSummoned( m );   //召唤物口径：疯狂炸弹人炸弹小人（2026-10-18 补全召唤物名单）
		}
		clearPending();
	}

	// ==================== 技能：闪电场（6/12） ====================

	private void castField() {
		yell( Messages.get( this, "field" ) );

		int w = Dungeon.level.width();
		int cx = (enemy != null && enemy.isAlive() ? enemy.pos : pos) % w;
		int cy = (enemy != null && enemy.isAlive() ? enemy.pos : pos) / w;

		ArrayList<Integer> pool = new ArrayList<>();
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
				pool.add( c );
			}
		}
		Collections.shuffle( pool );

		HashSet<Integer> poolSet = new HashSet<>( pool );
		boolean[] marked = new boolean[Dungeon.level.length()];
		ArrayList<Integer> chosen = new ArrayList<>();
		for (int c : pool) {
			if (chosen.size() >= 20) break;
			// 约束：周围1格至少留1格不标记（本格不能是"周围全标记"的最后一格，保证存在安全邻格）
			if (allNeighboursMarked( c, marked, poolSet )) continue;
			marked[c] = true;
			chosen.add( c );
		}

		markCells( chosen );
		pendingSkill = SK_FIELD;
		pendingStage = 1;
		cdField = CD_FIELD;
	}

	private void resolveField() {
		com.shatteredpixel.shatteredpixeldungeon.effects.BossSkillMaterial.field(this, pendingCells);
		for (int c : pendingCells) {
			// 命中BOSS自身 → 改为回复10血
			if (c == pos) {
				receiveHeal( 10 );
				continue;
			}
			if (sprite != null && sprite.parent != null) {
				sprite.zap( c );
				sprite.parent.addToFront( com.shatteredpixel.shatteredpixeldungeon.effects.BossSkillMaterial.fieldFeeder(pos, c) );
			}
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment != this.alignment) {
				ch.damage( Random.NormalIntRange( 12, 25 ), new WandOfLightning() );   // 12~25 电流
			}
		}
		clearPending();
	}

	// ==================== 技能：跳频闪电（9/6） ====================

	private void castChain() {
		yell( Messages.get( this, "chain" ) );

		int target = (enemy != null && enemy.isAlive()) ? enemy.pos
				: (Dungeon.hero != null ? Dungeon.hero.pos : pos);
		ArrayList<Integer> spots = chainSpots( target );

		markCells( spots );
		pendingSkill = SK_CHAIN;
		pendingStage = 1;
		cdChain = dm300Replacement ? CD_CHAIN_REPL : CD_CHAIN;
	}

	/** 标记 3 处：目标格 + 沿其方向间隔 1 格的 2 处前方空地（§4.4）。 */
	private ArrayList<Integer> chainSpots( int target ) {
		ArrayList<Integer> spots = new ArrayList<>();
		if (target < 0) return spots;
		spots.add( target );

		int w = Dungeon.level.width();
		int dx = Integer.compare( target % w, pos % w );
		int dy = Integer.compare( target / w, pos / w );
		int step = dy * w + dx;
		if (step == 0) return spots;

		int c = target;
		for (int i = 0; i < 2; i++) {
			c += step;
			if (!Dungeon.level.insideMap( c )) break;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
			spots.add( c );
		}
		return spots;
	}

	private void resolveChainStrike() {
		boolean hard = challenged();
		for (int c : pendingCells) {
			drawLightning( c );
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment != this.alignment) {
				int dmg = hard ? Random.NormalIntRange( 10, 18 ) : Random.NormalIntRange( 8, 12 );
				ch.damage( dmg, new WandOfLightning() );
			}
		}
		// 滞留电场：之后 2 回合各向十字扩展 1 格
		pendingSkill = SK_LINGER;
		pendingStage = 2;
	}

	private void tickLinger() {
		if (pendingStage > 3) {
			clearPending();
			return;
		}
		// 十字扩展 1 格
		ArrayList<Integer> expanded = new ArrayList<>();
		for (int c : pendingCells) if (!expanded.contains( c )) expanded.add( c );
		for (int c : pendingCells) {
			for (int n : PathFinder.NEIGHBOURS4) {
				int nb = c + n;
				if (!Dungeon.level.insideMap( nb )) continue;
				if (!Dungeon.level.passable[nb] || Dungeon.level.solid[nb]) continue;
				if (!expanded.contains( nb )) expanded.add( nb );
			}
		}
		markCells( expanded );

		// 每回合对范围内敌人 5~10 电流
		for (int c : pendingCells) {
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment != this.alignment) {
				ch.damage( Random.NormalIntRange( 5, 10 ), new WandOfLightning() );
			}
		}
		pendingStage++;
	}

	// ==================== 技能：第四技能（种子二选一） ====================

	private void castFourth() {
		rollFourthSkill();
		if (meteorSkill) castMeteor();
		else castCrash();
	}

	/** 种子掷定：不修改 Dungeon；用 seedForDepth 推流，结果缓存并随存档持久化。 */
	private void rollFourthSkill() {
		if (fourthSkillRolled) return;
		fourthSkillRolled = true;
		Random.pushGenerator( Dungeon.seedForDepth( Dungeon.depth, Dungeon.branch ) );
		Random.Long();   // 多走一步，避免与关卡其它 seed 用途强相关
		meteorSkill = Random.Int( 2 ) == 0;
		Random.popGenerator();
	}

	// —— 崩山陨石坠（11/20） ——

	private void castMeteor() {
		yell( Messages.get( this, "meteor" ) );

		int center = (enemy != null && enemy.isAlive()) ? enemy.pos
				: (Dungeon.hero != null ? Dungeon.hero.pos : pos);
		pendingCenter = center;
		markCells( square( center, 0 ) );   // 第一阶段：标记目标格

		// 蓄力 3 回合期间 50% 减伤；挑战额外一次性 40 护盾
		meteorCharge = true;
		if (challenged()) {
			Buff.affect( this, Barrier.class ).setShield( 40 );
		}

		pendingSkill = SK_METEOR;
		pendingStage = 1;
		cdFourth = CD_METEOR;
	}

	private void advanceMeteor() {
		if (pendingStage == 1) {
			markCells( square( pendingCenter, 1 ) );   // 3×3
			pendingStage = 2;
		} else if (pendingStage == 2) {
			markCells( square( pendingCenter, 3 ) );   // 7×7
			pendingStage = 3;
		} else {
			resolveMeteorLanding();
		}
	}

	private void resolveMeteorLanding() {
		meteorCharge = false;

		// 起跳→落地（2026-10-15）：BOSS 向上飞起，再落到"范围中心格"（中心不可站立时取 7×7 内最近可用格）。
		// 口径照工程既有的跳跃技能（如 JusticeWarrior）：sprite.jump 只做视觉，逻辑位移走 move(landing, false)。
		// 2026-11-29 统一位移拦截：被缠绕/束地时无法起跳位移，改为原地结算落点伤害。
		int from = pos;
		int landing = meteorLandingCell( pendingCenter );
		boolean boundJump = com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this );
		if (!boundJump && landing >= 0 && landing != pos) {
			if (sprite != null) {
				sprite.jump( from, landing, 3f, 0.8f, null );
			}
			move( landing, false );
		}

		boolean hard = challenged();
		PixelScene.shake( 6, 1f );
		CellEmitter.get( pendingCenter ).burst( SmokeParticle.FACTORY, 30 );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		for (int c : square( pendingCenter, 3 )) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			if (ch.alignment == this.alignment) continue;

			int dmg;
			if (hard) {
				dmg = Random.NormalIntRange( 40, 70 );
				// 挑战：保留玩家≥1血（不致死）
				if (ch == Dungeon.hero) dmg = Math.min( dmg, Math.max( 0, ch.HP - 1 ) );
			} else {
				dmg = Random.NormalIntRange( 20, 30 );
			}

			// 决斗家格挡：可格挡该伤害（结束BOSS位移→眩晕BOSS 2回合→伤害转移给BOSS）
			boolean parried = parryInterrupt( ch );
			if (dmg > 0) ch.damage( dmg, this );
			if (parried) break;
		}
		clearPending();
	}

	/** 崩山落点：优先取中心格本身；中心被占/不可站立时，取 7×7 内距中心最近的可用格
	 * （LARGE 需 openSpace 且无占位）；无可用格则回 -1（不位移、只结算伤害）。 */
	private int meteorLandingCell( int center ) {
		if (center < 0) return -1;
		int best = -1;
		float bestDist = Float.MAX_VALUE;
		for (int c : square( center, 3 )) {
			if (Char.hasProp( this, Property.LARGE ) && !Dungeon.level.openSpace[c]) continue;
			Char occ = Actor.findChar( c );
			if (occ != null && occ != this) continue;
			float d = Dungeon.level.trueDistance( center, c );
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	// —— 死亡冲撞（11/12） ——

	private void castCrash() {
		yell( Messages.get( this, "crash" ) );

		int w = Dungeon.level.width();
		int bx = pos % w, by = pos / w;
		int tx = (enemy != null && enemy.isAlive() ? enemy.pos : pos) % w;
		int ty = (enemy != null && enemy.isAlive() ? enemy.pos : pos) / w;

		pendingHorizontal = Math.abs( tx - bx ) >= Math.abs( ty - by );
		pendingDir = pendingHorizontal ? Integer.compare( tx, bx ) : Integer.compare( ty, by );
		if (pendingDir == 0) pendingDir = 1;

		// 第一阶段：朝目标的行/列（1格宽）
		markCells( crashLine( pendingHorizontal, pendingDir, 0 ) );
		pendingSkill = SK_CRASH;
		pendingStage = 1;
		cdFourth = CD_CRASH;
	}

	private boolean advanceCrash() {
		if (pendingStage == 1) {
			// 第二阶段：左右各扩宽 1 格（3格宽）
			ArrayList<Integer> band = new ArrayList<>();
			for (int off : new int[]{ -1, 0, 1 }) {
				for (int c : crashLine( pendingHorizontal, pendingDir, off )) {
					if (!band.contains( c )) band.add( c );
				}
			}
			markCells( band );
			pendingStage = 2;
			return false;
		} else if (pendingStage == 2) {
			// 第三阶段：朝前冲撞（消耗本回合行动）
			resolveCrashCharge();
			return true;
		} else {
			// 第四阶段：地震落石
			resolveEarthquakeRocks();
			clearPending();
			return false;
		}
	}

	/** 冲撞：沿方向推进，撞到的敌方目标 2格击退 + 5~15 物理；BOSS撞墙→触发地震（标记落石）。 */
	private void resolveCrashCharge() {
		int w = Dungeon.level.width();
		int step = pendingHorizontal ? (pendingDir > 0 ? 1 : -1)
				: (pendingDir > 0 ? w : -w);
		boolean hitWall = false;
		int guard = 0;

		while (guard++ < 100) {
			int next = pos + step;
			if (next < 0 || next >= Dungeon.level.length()) { hitWall = true; break; }
			if (pendingHorizontal && (next / w) != (pos / w)) { hitWall = true; break; }
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) { hitWall = true; break; }
			if (Char.hasProp( this, Property.LARGE ) && !Dungeon.level.openSpace[next]) { hitWall = true; break; }

			Char occupant = Actor.findChar( next );
			if (occupant != null && occupant != this) {
				boolean parried = applyChargeHit( occupant );
				if (parried) {
					// 决斗家格挡：立即结束BOSS位移
					clearPending();
					return;
				}
				// 目标仍挡路（不可击退）→ 停下（非墙，不触发地震）
				if (Actor.findChar( next ) != null) { hitWall = false; break; }
			}
			move( next );
		}

		if (hitWall) {
			markEarthquake();
			pendingStage = 3;
		} else {
			clearPending();
		}
	}

	/** 单目标冲撞结算；返回 true 表示被决斗家格挡（调用方需结束位移）。 */
	private boolean applyChargeHit( Char target ) {
		if (target == null || !target.isAlive() || target == this) return false;

		int dmg = Random.NormalIntRange( 5, 15 );
		//防守反击：格挡BOSS冲撞（完全免伤 + 反弹 + 眩晕2回合，英雄不被击退）
		if (SwordMasterFuncs.tryParryBossCharge( this, target, dmg )) return true;

		boolean wall = knockBack( target, pendingDir, pendingHorizontal, 2 );
		target.damage( dmg, this );
		if (wall && target.isAlive()) {
			int extra = Math.max( 1, Math.round( target.HT * 0.10f ) );
			target.damage( extra, this );
			Buff.prolong( target, Paralysis.class, 2f );
		}
		return false;
	}

	/** 地震：全图 35% 空格标记（挑战50%；越靠近BOSS概率越高；不封死BOSS周围格），下回合落石 14 点物理。 */
	private void markEarthquake() {
		boolean hard = challenged();
		float pct = hard ? 0.50f : 0.35f;

		int len = Dungeon.level.length();
		boolean[] excluded = new boolean[len];
		int w = Dungeon.level.width();
		excluded[pos] = true;
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (c >= 0 && c < len && Dungeon.level.insideMap( c )
					&& Math.abs( (c % w) - (pos % w) ) <= 1) {
				excluded[c] = true;
			}
		}

		ArrayList<int[]> scored = new ArrayList<>();
		for (int c = 0; c < len; c++) {
			if (excluded[c]) continue;
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			float d = Dungeon.level.trueDistance( pos, c );
			// 越靠近BOSS随机键越小 → 越可能被选中
			scored.add( new int[]{ c, Math.round( Random.Float() * (1 + d) * 1000f ) } );
		}
		scored.sort( (a, b) -> Integer.compare( a[1], b[1] ) );

		int count = Math.round( scored.size() * pct );
		ArrayList<Integer> chosen = new ArrayList<>();
		for (int i = 0; i < count && i < scored.size(); i++) {
			chosen.add( scored.get( i )[0] );
		}
		markCells( chosen );
	}

	private void resolveEarthquakeRocks() {
		for (int c : pendingCells) {
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == this) continue;
			if (ch.alignment == this.alignment) continue;   // 不砸BOSS与其召唤物
			ch.damage( 14, this );
		}
		PixelScene.shake( 3, 0.7f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
	}

	// ==================== 决斗家格挡接入 ====================

	/**
	 * 决斗家格挡（防守反击姿态/刺剑武技位移）：本技能伤害可被格挡。
	 * 返回 true 表示正处于格挡 → 调用方结束BOSS位移、并在此眩晕BOSS 2 回合；
	 * 伤害转移给BOSS 由工程既有的 Char.damage 格挡钩子（SwordMasterFuncs.onHeroDamaged 反弹首次攻击）完成。
	 */
	private boolean parryInterrupt( Char target ) {
		if (target != Dungeon.hero) return false;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return false;
		if (!SwordMasterFuncs.isGuarding( hero )) return false;

		Buff.prolong( this, Paralysis.class, 2f );   // 眩晕BOSS 2 回合
		return true;
	}

	// ==================== 下回合结算的推进 ====================

	/** 推进"上回合标记"的结算；返回 true 表示本次结算消耗了本回合行动。 */
	private boolean advancePendingIfAny() {
		switch (pendingSkill) {
			case SK_BOMBS:
				resolveBombs();
				return false;
			case SK_FIELD:
				resolveField();
				return false;
			case SK_CHAIN:
				resolveChainStrike();
				return false;
			case SK_LINGER:
				tickLinger();
				return false;
			case SK_METEOR:
				advanceMeteor();
				return false;
			case SK_CRASH:
				return advanceCrash();
			default:
				return false;
		}
	}

	private void clearPending() {
		pendingSkill = SK_NONE;
		pendingStage = 0;
		pendingCells = new int[0];
		pendingCenter = -1;
	}

	// ==================== 工具 ====================

	private static boolean challenged() {
		return Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				|| Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
	}

	/** 以 center 为心的 (2r+1)×(2r+1) 内可通行格（含 center 自身当 r=0）。 */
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

	/** 冲撞线：沿方向从 BOSS 起到边界，1 格宽；offset 为垂直方向偏移。 */
	private ArrayList<Integer> crashLine( boolean horizontal, int dir, int offset ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int bx = pos % w, by = pos / w;
		if (horizontal) {
			int y = by + offset;
			if (y < 0 || y >= h) return cells;
			for (int x = bx + dir; x >= 0 && x < w; x += dir) {
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) break;
				if (Dungeon.level.solid[c]) break;
				cells.add( c );
			}
		} else {
			int x = bx + offset;
			if (x < 0 || x >= w) return cells;
			for (int y = by + dir; y >= 0 && y < h; y += dir) {
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) break;
				if (Dungeon.level.solid[c]) break;
				cells.add( c );
			}
		}
		return cells;
	}

	/** 击退目标最多 power 格；返回 true 表示途中被墙/单位阻挡（撞墙）。 */
	private boolean knockBack( Char target, int dir, boolean horizontal, int power ) {
		int w = Dungeon.level.width();
		int step = horizontal ? (dir > 0 ? 1 : -1) : (dir > 0 ? w : -w);
		int dest = target.pos;
		boolean hitWall = false;
		for (int i = 0; i < power; i++) {
			int next = dest + step;
			if (next < 0 || next >= Dungeon.level.length()) { hitWall = true; break; }
			if (horizontal && (next / w) != (dest / w)) { hitWall = true; break; }
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) { hitWall = true; break; }
			if (Char.hasProp( target, Property.LARGE ) && !Dungeon.level.openSpace[next]) { hitWall = true; break; }
			if (Actor.findChar( next ) != null) { hitWall = true; break; }
			dest = next;
		}
		if (dest != target.pos) {
			ScrollOfTeleportation.appear( target, dest );
			if (target == Dungeon.hero) Dungeon.hero.interrupt();
		}
		return hitWall;
	}

	private void markCells( List<Integer> cells ) {
		pendingCells = toArray( cells );
		for (int c : pendingCells) {
			GameScene.targetedCell( c, TICK );
		}
	}

	private boolean allNeighboursMarked( int c, boolean[] marked, HashSet<Integer> pool ) {
		int count = 0;
		for (int n : PathFinder.NEIGHBOURS8) {
			int nb = c + n;
			if (nb < 0 || nb >= marked.length) continue;
			if (!pool.contains( nb )) continue;
			count++;
			if (!marked[nb]) return false;
		}
		return count > 0;
	}

	private void receiveHeal( int amount ) {
		int heal = Math.min( amount, HT - HP );
		if (heal > 0) {
			HP += heal;
			if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
	}

	private void drawLightning( int cell ) {
		if (sprite != null && sprite.parent != null) {
			sprite.zap( cell );
			sprite.parent.addToFront( new Lightning( pos, cell, null ) );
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

	private static int[] toArray( List<Integer> list ) {
		int[] a = new int[list.size()];
		for (int i = 0; i < a.length; i++) a[i] = list.get( i );
		return a;
	}

	// ==================== 血条 / 描述 / 击杀 ====================

	@Override
	public void notice() {
		if (sprite != null) super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
		}
	}

	@Override
	public String description() {
		String desc = super.description();
		if (Dungeon.level != null && Dungeon.level.heroMindVisionActive) {
			StringBuilder sb = new StringBuilder( desc );
			sb.append( "\n\n" ).append( Messages.get( this, "desc_mindvision" ) );
			sb.append( "\n" ).append( Messages.get( this, "bombs" ) ).append( ": " ).append( Math.max( 0, cdBombs ) );
			if (!dm300Replacement) {
				sb.append( "\n" ).append( Messages.get( this, "field" ) ).append( ": " ).append( Math.max( 0, cdField ) );
			}
			sb.append( "\n" ).append( Messages.get( this, "chain" ) ).append( ": " ).append( Math.max( 0, cdChain ) );
			sb.append( "\n" ).append( fourthSkillName() ).append( ": " ).append( Math.max( 0, cdFourth ) );
			return sb.toString();
		}
		return desc;
	}

	private String fourthSkillName() {
		return Messages.get( this, meteorSkill ? "skill_meteor" : "skill_crash" );
	}

	@Override
	public void die( Object cause ) {
		// 收起技能残留
		clearPending();
		meteorCharge = false;

		super.die( cause );

		// 仅横幅（已核对：不写主线徽章统计；depth!=10 不触发观察者模式）
		GameScene.bossSlain();

		// 代替 DM-300 生成时：必须补齐 DM-300 死亡的关卡流程
		//（否则洞穴层永不解除封锁、BOSS房出口/楼梯不会打开 → 卡关）
		//2026-10-26：解除封锁改为无条件 —— 战火支线形态同样由关卡自行处理（onBossDefeated 幂等），
		//旧档/并行线若丢失 dm300Replacement 标记，也不会再出现"打完15层BOSS封锁不解除"。
		Dungeon.level.unseal();
		if (dm300Replacement) {
			Badges.validateBossSlain();
			if (Statistics.qualifiedForBossChallengeBadge) {
				Badges.validateBossChallengeCompleted();
			}
			Statistics.bossScores[2] += 3000;
			LloydsBeacon beacon = Dungeon.hero.belongings.getItem(LloydsBeacon.class);
			if (beacon != null) {
				beacon.upgrade();
			}
		}

		// 王冠：**仅"战火支线形态"掉落**（玩家口径 2026-10-14）。
		// 第15层出现的终结者是"代替 DM-300"形态（dm300Replacement）——该层本身不该给王冠
		//（王冠属矮人王/时间领主线，主线在第20层）；只有战火支线 BOSS（depth 20）才掉王冠。
		//2026-11-08 玩家口径：已经有皇冠（戴过或背包里揣着）就不再掉
		if (!dm300Replacement && !KingsCrown.heroAlreadyHasCrown()) {
			Heap crownHeap = Dungeon.level.drop( new KingsCrown(), pos );
			if (crownHeap != null && crownHeap.sprite != null) {
				crownHeap.sprite.drop();
			}
		}

		// 终结者机械核心：50% 概率掉落（按种子推流，避免同局可刷）
		// 战火形态 → 机械核心+1（350血/10~32/有闪电场）；代替DM-300形态 → 机械核心（150血/15~25/无闪电场）
		if (dropTerminatorCore()) {
			TerminatorCore core = new TerminatorCore();
			core.setLevel( dm300Replacement ? 0 : 1 );
			Heap coreHeap = Dungeon.level.drop( core, pos );
			if (coreHeap != null && coreHeap.sprite != null) {
				coreHeap.sprite.drop();
			}
		}

		// 关卡侧：入口恢复 + 中央(7,7)开往21层的楼梯（instanceof 保护）
		if (Dungeon.level instanceof WarSideBossLevel) {
			((WarSideBossLevel) Dungeon.level).onBossDefeated();
		}

		yell( Messages.get( this, "defeated" ) );
	}

	/** 仅经验无掉落。 */
	@Override
	public void rollToDropLoot() {
		// BOSS：无掉落
	}

	/** 终结者机械核心掉落判定：50%（按种子推流，与BOSS生成同口径但错开序列，保证同局结果稳定）。 */
	private boolean dropTerminatorCore() {
		Random.pushGenerator( Dungeon.seedForDepth( Dungeon.depth, Dungeon.branch ) );
		Random.Long();
		Random.Long();
		boolean drop = Random.Int( 2 ) == 0;
		Random.popGenerator();
		return drop;
	}

	// ==================== 序列化 ====================

	private static final String LANDED = "rzb_landed";
	private static final String INVULN_TIER = "rzb_invuln_tier";
	private static final String NEXT_THRESHOLD = "rzb_next_threshold";
	private static final String TESLA_IDS = "rzb_tesla_ids";
	private static final String TESLA_ROT = "rzb_tesla_rot";
	private static final String CD_BOMBS_KEY = "rzb_cd_bombs";
	private static final String CD_FIELD_KEY = "rzb_cd_field";
	private static final String CD_CHAIN_KEY = "rzb_cd_chain";
	private static final String CD_FOURTH_KEY = "rzb_cd_fourth";
	private static final String METEOR_SKILL = "rzb_meteor_skill";
	private static final String FOURTH_ROLLED = "rzb_fourth_rolled";
	private static final String PEND_SKILL = "rzb_pend_skill";
	private static final String PEND_STAGE = "rzb_pend_stage";
	private static final String PEND_CELLS = "rzb_pend_cells";
	private static final String PEND_CENTER = "rzb_pend_center";
	private static final String PEND_DIR = "rzb_pend_dir";
	private static final String PEND_HORIZ = "rzb_pend_horiz";
	private static final String METEOR_CHARGE = "rzb_meteor_charge";
	private static final String FINALE = "rzb_finale";
	private static final String DM300_REPL = "rzb_dm300_repl";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LANDED, landed );
		bundle.put( INVULN_TIER, invulnTierActive );
		bundle.put( NEXT_THRESHOLD, nextThresholdIdx );
		bundle.put( TESLA_IDS, teslaIds );
		bundle.put( TESLA_ROT, teslaRotationIdx );
		bundle.put( CD_BOMBS_KEY, cdBombs );
		bundle.put( CD_FIELD_KEY, cdField );
		bundle.put( CD_CHAIN_KEY, cdChain );
		bundle.put( CD_FOURTH_KEY, cdFourth );
		bundle.put( METEOR_SKILL, meteorSkill );
		bundle.put( FOURTH_ROLLED, fourthSkillRolled );
		bundle.put( PEND_SKILL, pendingSkill );
		bundle.put( PEND_STAGE, pendingStage );
		bundle.put( PEND_CELLS, pendingCells );
		bundle.put( PEND_CENTER, pendingCenter );
		bundle.put( PEND_DIR, pendingDir );
		bundle.put( PEND_HORIZ, pendingHorizontal );
		bundle.put( METEOR_CHARGE, meteorCharge );
		bundle.put( FINALE, finaleStarted );
		bundle.put( DM300_REPL, dm300Replacement );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		// 旧档无此键：视为已落地（BOSS 已生成）
		landed = !bundle.contains( LANDED ) || bundle.getBoolean( LANDED );
		invulnTierActive = bundle.getBoolean( INVULN_TIER );
		nextThresholdIdx = bundle.getInt( NEXT_THRESHOLD );
		teslaIds = bundle.contains( TESLA_IDS ) ? bundle.getIntArray( TESLA_IDS ) : new int[0];
		teslaRotationIdx = bundle.getInt( TESLA_ROT );
		cdBombs = bundle.getInt( CD_BOMBS_KEY );
		cdField = bundle.getInt( CD_FIELD_KEY );
		cdChain = bundle.getInt( CD_CHAIN_KEY );
		cdFourth = bundle.getInt( CD_FOURTH_KEY );
		// 旧档无键：按种子重掷
		fourthSkillRolled = bundle.contains( FOURTH_ROLLED ) && bundle.getBoolean( FOURTH_ROLLED );
		meteorSkill = bundle.contains( METEOR_SKILL ) && bundle.getBoolean( METEOR_SKILL );
		if (!fourthSkillRolled) rollFourthSkill();

		// pending 状态完整持久化：读档后从当前阶段继续，不重复触发已结算阶段
		pendingSkill = bundle.getInt( PEND_SKILL );
		pendingStage = bundle.getInt( PEND_STAGE );
		pendingCells = bundle.contains( PEND_CELLS ) ? bundle.getIntArray( PEND_CELLS ) : new int[0];
		pendingCenter = bundle.getInt( PEND_CENTER );
		pendingDir = bundle.getInt( PEND_DIR );
		pendingHorizontal = !bundle.contains( PEND_HORIZ ) || bundle.getBoolean( PEND_HORIZ );
		meteorCharge = bundle.getBoolean( METEOR_CHARGE );
		finaleStarted = bundle.getBoolean( FINALE );

		// 形态：读档后按存档还原（EXP 不随存档持久化，此处按形态重新赋值；不重算 HT/HP 以免回血）
		dm300Replacement = bundle.contains( DM300_REPL ) && bundle.getBoolean( DM300_REPL );
		EXP = dm300Replacement ? 30 : 40;

		BossHealthBar.assignBoss( this );
	}
}