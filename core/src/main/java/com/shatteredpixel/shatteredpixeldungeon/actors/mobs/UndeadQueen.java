/*
 * 亡灵女王（UndeadQueen）：次级BOSS，库房(VaultGuardRoom)中按概率替换库房守卫机器人。
 * - 普通档：HP/HT=200、攻击 2~12、命中 19、闪避 12、防御 1~8、EXP 15；
 *   19层精英档：HP/HT=250、攻击 4~18、命中 24（其余不变）。
 * - 特性：LARGE（无法过门）、亡灵(UNDEAD)、免疫中毒/灼烧；脱战每回合 +5 HP（同守卫机器人）。
 * - 攻击方式：1格近战（举杖砸击）；否则远程鬼火飞弹（魔法伤害，射程8）。
 * - 被动1（近战计数）：每 3 次近战后的下次近战改为「敞开斗篷·三爪撕扯」——
 *   每段基础伤害 10（19层精英 15）+ 当前攻击力加成 + 目标当前生命值 5%（精英10%）的额外物理伤害，
 *   共 3 段、每段独立判定、间隔0.2s；发动前头顶显示红色漂浮战镰预告；
 *   三连击后的下一回合行动改为自我强化：+4 最小/最大伤害（可叠加，持续到战斗结束），并同步给自身所有召唤物。
 * - 被动3（新增·血线召唤）：首次 HP<50% 时女王说话「你根本不懂……」，并开启四角召唤窗——
 *   随后 4 个战斗回合内，每 2 回合在库房内部四角各召唤 1 只 QueenZombie（共 8 只），
 *   僵尸初始朝女王靠近，属性低于常规僵尸。
 * - 被动2（护盾）：战斗内每 10 回合获得 25 护盾、持续 8 回合（旧盾未消取较高值，不叠加）。
 * - 精英被动：每回合对 1 格内敌人施加 2 层重伤（3 回合）。
 * - 技能1·亡灵召唤：自身 6 格内 BOOM 僵尸 < 2 时，在 2 格内空格召唤 2 只（CD12/初始2）。
 * - 技能2·毒雾：标记自身对角距离 4 的 4 格（落石感叹号预警）→ 下回合每格破碎 1 瓶中毒药水（CD14/初始6）。
 * - 技能4·万籁俱寂：标记自身 6 格（切比雪夫，13×13）内“隔一列”的全部可通行格（落石感叹号预警）→
 *   下回合竖格落下、对敌对单位造成 20~40 物理伤害，并同回合标记“隔一行”的横格 → 再下回合横格落下（CD17/初始9）。
 * - 技能5·灵魂锁链（**仅19层精英拥有**）：自库房四角各出一条锁链飞向当前索敌目标（必中、零伤害）——
 *   命中时锁链维持长度并施加「灵魂束缚」4 回合（每条锁链 1 回合；束缚禁止移动与一切感知 rooted 的位移，
 *   并禁用传送卷轴/陷阱/信标等传送通道，且**不可被药水解除**）；
 *   若目标持有 霸体 / 弹射物屏障 / 净化屏障(BlobImmunity) 或处于"免疫新负面"状态（净化合剂免疫期、净化天赋），
 *   则不施加且锁链立刻收回。CD20/初始11，优先级高于其它技能，无预警；女王脱战不收回锁链，死亡才收回。
 * - 掉落：死亡必掉亡灵灯笼（UndeadLantern）。
 * - 次级BOSS特性：1格内无玩家时免疫控制类效果（沉睡/冰冻/眩晕/魅惑/麻痹/缠绕），贴身1格内照常生效。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.ProjectileBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.SuperArmorBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.SoulChainFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.UndeadQueenSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;

import java.util.ArrayList;

public class UndeadQueen extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	/** 次级BOSS：沉默无效（玩家口径 2026-12-01）。 */
	@Override
	public boolean isBossMob() {
		return true;
	}

	//19层精英变体标记（属性强化 + 命中24 + 额外被动）
	public boolean eliteVariant = false;

	{
		spriteClass = UndeadQueenSprite.class;

		HP = HT = 200;
		EXP = 15;
		defenseSkill = 12;

		//第19层精英变体（同守卫机器人范式）；试炼之地第11层同样是精英。
		if (Dungeon.depth == 19
				|| (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active && Dungeon.depth == 11)){
			eliteVariant = true;
			HP = HT = 250;
		}

		//困难词条挑战（词条挑战 + 设置勾选「更难的词条挑战」）：次级BOSS 血量翻倍后再 -50
		//（放在精英赋值之后，普通/精英都生效：普通 400→350、精英 500→450；
		// HP/HT 走存档字段，只影响初始化这一瞬，读档不会二次结算）
		//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 按无挑战模式基准结算，跳过本翻倍
		if (BossAffixFuncs.harderAffixChallenge()
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.miniBossBaseline()){
			HP = HT = HT * 2 - 50;
		}

		properties.add(Property.LARGE);
		properties.add(Property.UNDEAD);
		//次级BOSS：死亡笔记只挂死亡标记不能秒杀；同时不再吃怪物词条（MobAffixFuncs.isEligible）
		properties.add(Property.MINIBOSS);

		immunities.add(Poison.class);
		immunities.add(Burning.class);
	}

	//次级BOSS特性：1格内无玩家时免疫控制类效果（沉睡/冰冻/眩晕/魅惑/麻痹/缠绕），贴身1格内照常生效
	@Override
	public boolean isImmune(Class effect) {
		if (vaultMinibossControlImmune(effect)) return true;
		return super.isImmune(effect);
	}

	//近战计数：每 3 次近战后的下次近战为「敞开斗篷·三爪撕扯」
	private int meleeCount = 0;
	//亡灵召唤：冷却12、初始2
	private int summonCooldown = 2;
	//毒雾：冷却14、初始6
	private int gasCooldown = 6;
	private boolean gasPending = false;
	private ArrayList<Integer> pendingGasCells = new ArrayList<>();
	//万籁俱寂：冷却17、初始9；silenceStage 0=空闲 1=待竖落(并同回合标横) 2=待横落
	private int silenceCooldown = 9;
	private int silenceStage = 0;
	private ArrayList<Integer> pendingSilenceCells = new ArrayList<>();
	//战斗回合计数：每10回合获得25护盾（8回合）
	private int combatTurns = 0;
	//自我强化：三连击后的下一回合行动改为 +2（精英 +3）最小/最大伤害（可叠加，持续到战斗结束）
	private int attackBonus = 0;
	private boolean empowerPending = false;

	//===== 低于50%血量的近战伤害上限（新设定）=====
	//整场仅触发一次：HP 首次跌破 50% 时获得「近战伤害封顶」额度，普通 2 次、19层精英 4 次；
	//额度内每次近战伤害最多扣 1 点（被完全格挡/本身为 0 时不消耗额度，远程/魔法不消耗、不生效）
	private boolean meekThresholdTriggered = false;
	private int meleeCapCharges = 0;
	//瞬态标记：本次伤害是否来自近战攻击流程（defenseProc 打标，damage() 同步消费），不入存档
	private transient boolean pendingMeleeCap = false;
	private transient boolean meleeCappedHit;

	@Override
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		return meleeCappedHit ? 0 : Math.min(room, bonus);
	}

	//技能5·灵魂锁链（仅19层精英）：CD20 / 初始11。无"待结算"状态——束缚由 SoulBind 计时、锁链由 SoulChainFx 自管
	private int soulChainCooldown = 11;
	//每条锁链施加的束缚回合数（四条全中 = 4 回合）
	private static final int SOUL_CHAIN_BIND_PER_CHAIN = 1;
	private static final int SOUL_CHAIN_COUNT = 4;

	//四角召唤窗（首次 HP<50% 触发，每场仅一次）：剩余战斗回合数；在计数 4 与 2 的回合各生成一波四角僵尸（共 8 只）
	private int cornerSpawnTurnsLeft = 0;

	//===== 墓碑（次级BOSS房专属，VaultGuardRoom 放的 4 座装饰墓碑）=====
	private static final int TOMB_DAMAGE = 20;
	private static final float TOMB_WEAKNESS_TURNS = 4f;
	private boolean tombTriggered = false;   //首次血量跌破 75% 已触发
	private boolean tombPending = false;     //待执行触发（在 act 里生成僵尸，避免在 damage 里加 Actor）
	private int tombMarkedCell = -1;         //已标记、下回合砸下的目标格

	//=========== 房间边界（四角锁链锚点用；范式同 VaultGuardRobot） ===========
	public Rect roomArea = null; // null 表示不限制
	private boolean hasBounds = false;
	private int boundsLeft, boundsTop, boundsRight, boundsBottom;

	public void setVaultBounds(int left, int top, int right, int bottom) {
		this.roomArea = new Rect(left, top, right, bottom);
		boundsLeft = left;
		boundsTop = top;
		boundsRight = right;
		boundsBottom = bottom;
		hasBounds = true;
	}

	/**
	 * 关卡扩建（第9层地图整体右移 shift 列）时同步平移库房限制区域。
	 * 不平移会让四角锚点用错位区域，表现为锁链起点跑到房间外。
	 */
	@Override
	public void onLevelShifted( int oldWidth, int shift ) {
		super.onLevelShifted( oldWidth, shift );
		if (roomArea != null) {
			roomArea.left += shift;
			roomArea.right += shift;
		}
		if (hasBounds) {
			boundsLeft += shift;
			boundsRight += shift;
		}
	}

	@Override
	public int damageRoll() {
		int base = eliteVariant ? Random.NormalIntRange(4, 18) : Random.NormalIntRange(2, 12);
		return base + attackBonus;
	}

	//自我强化每次提升的数值：普通与19层精英统一为 +4（同时同步给自身召唤物）
	private int empowerGain() {
		return 4;
	}

	//三爪撕扯每段基础伤害：普通 10；19层精英 15（再叠加当前攻击力加成 attackBonus）
	private int rendBase() {
		return eliteVariant ? 15 : 10;
	}

	@Override
	public int attackSkill(Char target) {
		return eliteVariant ? 24 : 19;
	}

	@Override
	public int drRoll() {
		//困难词条挑战：次级BOSS 防御翻倍（详情「防御」= drRoll，翻倍后同步呈现）
		//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 按无挑战基准结算，跳过翻倍
		return Random.NormalIntRange(1, 8) * (BossAffixFuncs.harderAffixChallenge()
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.miniBossBaseline() ? 2 : 1);
	}

	//===== 低于50%血量的近战伤害上限 =====

	/**
	 * 近战攻击流程打标：defenseProc 仅由 Char.attack()（近战/弓射攻击流程）调用。
	 * 弓射/投掷武器（MissileWeapon）不算"近战"，排除；远程弹道与魔法伤害不走此路径，天然不生效。
	 */
	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (meleeCapCharges > 0 && damage > 0) {
			boolean rangedWeapon = attacker instanceof Hero
					&& ((Hero) attacker).belongings.attackingWeapon() instanceof MissileWeapon;
			if (!rangedWeapon) {
				pendingMeleeCap = true;
			}
		}
		return super.defenseProc( attacker, damage );
	}

	/**
	 * 伤害入口（最终生效伤害，已完成护甲/减伤结算）：
	 * ① 额度内的近战伤害封顶为 1 点并消耗 1 次额度（0 伤害/被完全格挡不消耗）；
	 * ② 结算后检查血量阈值：整场首次跌破 50% 时授予额度（普通 2 次 / 精英 4 次），仅触发一次。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		boolean previous = meleeCappedHit;
		meleeCappedHit = pendingMeleeCap && meleeCapCharges > 0 && dmg > 0;
		pendingMeleeCap = false;
		try {
			if (meleeCappedHit) {
				meleeCapCharges--;
				dmg = 1;
			}
			super.damage(dmg, src);
		} finally {
			meleeCappedHit = previous;
		}

		if (!meekThresholdTriggered && isAlive() && HP * 2 <= HT) {
			meekThresholdTriggered = true;
			meleeCapCharges = eliteVariant ? 4 : 2;
			//新增被动：首次跌破 50% —— 女王说话 + 开启四角召唤窗（与近战伤害封顶并列生效）
			GLog.w(Messages.get(this, "half"));
			if (sprite != null) {
				sprite.showStatus(CharSprite.WARNING, "!");
			}
			cornerSpawnTurnsLeft = 4;
		}

		//墓碑：首次跌破 75% 触发（实际生成放到下一个 act 回合，避免在 damage 结算里增删 Actor）
		if (!tombTriggered && isAlive() && HP * 4 <= HT * 3) {
			tombTriggered = true;
			tombPending = true;
		}
	}

	//=========== 序列化 ===========
	private static final String MELEE_COUNT = "melee_count";
	private static final String SUMMON_CD = "summon_cd";
	private static final String GAS_CD = "gas_cd";
	private static final String GAS_PENDING = "gas_pending";
	private static final String PENDING_GAS_CELLS = "pending_gas_cells";
	private static final String SILENCE_CD = "silence_cd";
	private static final String SILENCE_STAGE = "silence_stage";
	private static final String SILENCE_CELLS = "silence_cells";
	private static final String COMBAT_TURNS = "combat_turns";
	private static final String ATTACK_BONUS = "attack_bonus";
	private static final String EMPOWER_PENDING = "empower_pending";
	private static final String ELITE_VARIANT = "elite_variant";
	private static final String MEEK_TRIGGERED = "meek_triggered";
	private static final String MELEE_CAP_CHARGES = "melee_cap_charges";
	private static final String SOUL_CHAIN_CD = "soul_chain_cd";
	private static final String CORNER_SPAWN_TURNS = "corner_spawn_turns";
	private static final String TOMB_TRIGGERED = "tomb_triggered";
	private static final String TOMB_PENDING = "tomb_pending";
	private static final String TOMB_MARKED_CELL = "tomb_marked_cell";
	private static final String HAS_BOUNDS = "has_bounds";
	private static final String BOUNDS_LEFT = "bounds_left";
	private static final String BOUNDS_TOP = "bounds_top";
	private static final String BOUNDS_RIGHT = "bounds_right";
	private static final String BOUNDS_BOTTOM = "bounds_bottom";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(MELEE_COUNT, meleeCount);
		bundle.put(SUMMON_CD, summonCooldown);
		bundle.put(GAS_CD, gasCooldown);
		bundle.put(GAS_PENDING, gasPending);
		int[] cells = new int[pendingGasCells.size()];
		for (int i = 0; i < cells.length; i++) cells[i] = pendingGasCells.get(i);
		bundle.put(PENDING_GAS_CELLS, cells);
		bundle.put(SILENCE_CD, silenceCooldown);
		bundle.put(SILENCE_STAGE, silenceStage);
		int[] scells = new int[pendingSilenceCells.size()];
		for (int i = 0; i < scells.length; i++) scells[i] = pendingSilenceCells.get(i);
		bundle.put(SILENCE_CELLS, scells);
		bundle.put(COMBAT_TURNS, combatTurns);
		bundle.put(ATTACK_BONUS, attackBonus);
		bundle.put(EMPOWER_PENDING, empowerPending);
		bundle.put(ELITE_VARIANT, eliteVariant);
		bundle.put(MEEK_TRIGGERED, meekThresholdTriggered);
		bundle.put(MELEE_CAP_CHARGES, meleeCapCharges);
		bundle.put(SOUL_CHAIN_CD, soulChainCooldown);
		bundle.put(CORNER_SPAWN_TURNS, cornerSpawnTurnsLeft);
		bundle.put(TOMB_TRIGGERED, tombTriggered);
		bundle.put(TOMB_PENDING, tombPending);
		bundle.put(TOMB_MARKED_CELL, tombMarkedCell);
		bundle.put(HAS_BOUNDS, hasBounds);
		bundle.put(BOUNDS_LEFT, boundsLeft);
		bundle.put(BOUNDS_TOP, boundsTop);
		bundle.put(BOUNDS_RIGHT, boundsRight);
		bundle.put(BOUNDS_BOTTOM, boundsBottom);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		meleeCount = bundle.getInt(MELEE_COUNT);
		summonCooldown = bundle.getInt(SUMMON_CD);
		gasCooldown = bundle.getInt(GAS_CD);
		gasPending = bundle.getBoolean(GAS_PENDING);
		pendingGasCells.clear();
		//旧存档可能没有该键（字段后加）：缺省视为空，否则 getIntArray 返回 null 会在 for-each 处崩溃
		if (bundle.contains(PENDING_GAS_CELLS)) {
			for (int c : bundle.getIntArray(PENDING_GAS_CELLS)) pendingGasCells.add(c);
		}
		silenceCooldown = bundle.getInt(SILENCE_CD);
		silenceStage = bundle.getInt(SILENCE_STAGE);
		pendingSilenceCells.clear();
		if (bundle.contains(SILENCE_CELLS)) {
			for (int c : bundle.getIntArray(SILENCE_CELLS)) pendingSilenceCells.add(c);
		}
		combatTurns = bundle.getInt(COMBAT_TURNS);
		attackBonus = bundle.getInt(ATTACK_BONUS);
		empowerPending = bundle.getBoolean(EMPOWER_PENDING);
		eliteVariant = bundle.contains(ELITE_VARIANT) && bundle.getBoolean(ELITE_VARIANT);
		//旧存档无该键：contains 兜底，避免读回错误默认值
		meekThresholdTriggered = bundle.contains(MEEK_TRIGGERED) && bundle.getBoolean(MEEK_TRIGGERED);
		meleeCapCharges = bundle.contains(MELEE_CAP_CHARGES) ? bundle.getInt(MELEE_CAP_CHARGES) : 0;
		if (bundle.contains(SOUL_CHAIN_CD)) soulChainCooldown = bundle.getInt(SOUL_CHAIN_CD);
		//旧存档无该键：contains 兜底，避免读回错误默认值
		cornerSpawnTurnsLeft = bundle.contains(CORNER_SPAWN_TURNS) ? bundle.getInt(CORNER_SPAWN_TURNS) : 0;
		//旧存档无墓碑键：视为未触发/无标记
		tombTriggered = bundle.contains(TOMB_TRIGGERED) && bundle.getBoolean(TOMB_TRIGGERED);
		tombPending = bundle.contains(TOMB_PENDING) && bundle.getBoolean(TOMB_PENDING);
		tombMarkedCell = bundle.contains(TOMB_MARKED_CELL) ? bundle.getInt(TOMB_MARKED_CELL) : -1;
		hasBounds = bundle.contains(HAS_BOUNDS) && bundle.getBoolean(HAS_BOUNDS);
		if (hasBounds) {
			boundsLeft = bundle.getInt(BOUNDS_LEFT);
			boundsTop = bundle.getInt(BOUNDS_TOP);
			boundsRight = bundle.getInt(BOUNDS_RIGHT);
			boundsBottom = bundle.getInt(BOUNDS_BOTTOM);
			roomArea = new Rect(boundsLeft, boundsTop, boundsRight, boundsBottom);
		}
	}

	//=========== 战斗循环（重写 act，全权处理） ===========
	@Override
	protected boolean act() {

		//被眩晕/麻痹时无法行动（重写 act 需自行处理）
		if (paralysed > 0){
			spend(TICK);
			return true;
		}

		//恐惧/畏惧：交回父类 act 处理逃跑（本类自定义战斗 AI 不含逃跑逻辑，否则恐惧/畏惧形同虚设）
		if (buff(Terror.class) != null || buff(Dread.class) != null){
			return super.act();
		}

		//初始化并刷新视野：重写 act() 未调用 super.act()，必须每回合自行重算；
		//否则 fieldOfView 停留在首回合，女王移动后索敌判定全部错误
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView(this, fieldOfView);

		boolean heroSeen = Dungeon.hero.isAlive()
				&& Dungeon.hero.invisible <= 0
				&& fieldOfView[Dungeon.hero.pos];

		//同步「是否看见敌人」：Mob.surprisedBy() 依据 enemySeen 判定埋伏/偷袭，
		//重写 act() 不会自动维护该字段，缺省 false 会让英雄每次攻击都被判定为伏击（BUG）
		enemySeen = heroSeen;

		//瞬态标记复位：近战上限打标只在一次 attack() 内 defenseProc→damage 同步消费，跨回合清零兜底
		pendingMeleeCap = false;

		//① 脱战：回血 + 重置战斗状态（强化"持续到战斗结束"→ 脱战清除）
		if (!heroSeen) {
			if (enemy != null) enemy = null;
			if (state == HUNTING) {
				state = WANDERING;
				meleeCount = 0;
				combatTurns = 0;
				attackBonus = 0;
				empowerPending = false;
				gasPending = false;
				pendingGasCells.clear();
				//万籁俱寂：脱战清除预警与未结算落石（冷却保留，继续递减）
				silenceStage = 0;
				pendingSilenceCells.clear();
				if (sprite instanceof UndeadQueenSprite) {
					((UndeadQueenSprite) sprite).showScytheMark(false);
					((UndeadQueenSprite) sprite).clearRockWarn();
				}
			}
			if (HP < HT && isAlive()) {
				//困难词条挑战：次级BOSS 脱战恢复 5 → 20
				int regen = BossAffixFuncs.harderAffixChallenge() ? 20 : 5;
				HP = Math.min(HT, HP + regen);
				if (sprite != null && Dungeon.level.heroFOV[pos]) {
					sprite.showStatus(CharSprite.POSITIVE, "+" + regen);
				}
			}
			spend(TICK);
			return true;
		}

		if (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos]) {
			enemy = Dungeon.hero;
			if (state != HUNTING) {
				state = HUNTING;
				combatTurns = 0;
				meleeCount = 0;
			}
		}

		if (enemy == null || !enemy.isAlive()) {
			spend(TICK);
			return true;
		}

		if (hasBounds) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);

		//② 战斗回合计数 + 每 10 回合护盾
		combatTurns++;
		if (combatTurns % 10 == 0) {
			grantShield();
		}

		//②.5 四角召唤窗（首次 HP<50% 后的 4 个战斗回合；计数 4 与 2 时各生成一波四角僵尸）
		if (cornerSpawnTurnsLeft > 0) {
			if (cornerSpawnTurnsLeft == 4 || cornerSpawnTurnsLeft == 2) {
				spawnCornerZombies();
			}
			cornerSpawnTurnsLeft--;
		}

		//②.6 墓碑：触发回合先冒出 4 只僵尸，之后每回合「一块砸下 + 下一块标记」
		if (tombPending) {
			tombPending = false;
			awakenTombstones();
		}
		tombTick();

		//③ 精英被动：每回合对 1 格内敌人施加 2 层重伤（3 回合）
		if (eliteVariant) {
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
				Char c = Actor.findChar(pos + n);
				if (c != null && c != this && c.isAlive() && c.alignment == Char.Alignment.ALLY) {
					Buff.affect(c, HeavyWound.class).wound(2, 3f);
				}
			}
		}

		//④ 自我强化（三连击后的下一回合行动）：+4 最低/最高伤害，可叠加，持续到战斗结束；同时同步给召唤物
		if (empowerPending) {
			empowerPending = false;
			attackBonus += empowerGain();
			//同时为自身所有召唤物提供该加成（Boom僵尸 / 四角僵尸）
			grantAttackBonusToSummons(empowerGain());
			if (sprite != null && Dungeon.level.heroFOV[pos]) {
				FloatingText.show(sprite.x + sprite.width() * 0.5f, sprite.y - 8, pos,
						Messages.get(this, "empower"), CharSprite.WARNING);
			}
			spend(TICK);
			return true;
		}

		//沉默（2026-12-01）：主动技能封锁；已标记/蓄力中的毒雾与万籁俱寂立即作废，冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			cancelPendingSkills();
		}

		//⑤ 毒雾：上回合已标记 → 本回合破碎中毒药水
		if (gasPending) {
			if (sprite instanceof UndeadQueenSprite) {
				((UndeadQueenSprite) sprite).clearRockWarn();
			}
			for (int c : pendingGasCells) {
				if (Dungeon.level.insideMap(c)) {
					new PotionOfToxicGas().shatter(c);
				}
			}
			pendingGasCells.clear();
			gasPending = false;
			spend(TICK);
			return true;
		}

		//⑥ 万籁俱寂：上回合已标记 → 本回合落石（第1段竖落并同回合标横格；第2段横落并清预警）
		if (silenceStage > 0) {
			resolveSilence(new ArrayList<>(pendingSilenceCells));
			if (silenceStage == 1) {
				silenceStage = 2;
				markSilenceHorizontal(); //竖格落下后同时标记横格
			} else {
				silenceStage = 0;
				pendingSilenceCells.clear();
				if (sprite instanceof UndeadQueenSprite) {
					((UndeadQueenSprite) sprite).clearRockWarn();
				}
			}
			spend(TICK);
			return true;
		}

		//⑦ 技能冷却递减（沉默：停表）
		if (!silenced) {
			if (summonCooldown > 0) summonCooldown--;
			if (gasCooldown > 0) gasCooldown--;
			if (silenceCooldown > 0) silenceCooldown--;
			if (soulChainCooldown > 0) soulChainCooldown--;
		}

		//⑧ 技能5·灵魂锁链（仅19层精英；优先级最高）：四角出链，命中施加灵魂束缚（被保护则立刻收回）
		if (eliteVariant && soulChainCooldown <= 0 && !silenced) {
			castSoulChain(enemy);
			spend(TICK);
			return true;
		}

		//⑨ 技能1·亡灵召唤：6格内 BOOM 僵尸 < 2 → 自身2格内空格召唤 2 只
		if (summonCooldown <= 0 && countBoomZombies(6) < 2 && !silenced) {
			summonCooldown = 12;
			summonBoomZombies(2);
			spend(TICK);
			return true;
		}

		//⑨ 技能2·毒雾：标记对角4格（落石感叹号预警），下回合破碎
		if (gasCooldown <= 0 && !silenced) {
			gasCooldown = 14;
			markGasCells();
			gasPending = true;
			spend(TICK);
			return true;
		}

		//⑩ 技能4·万籁俱寂：标记竖格（落石感叹号预警），下回合竖落
		if (silenceCooldown <= 0 && !silenced) {
			silenceCooldown = 17;
			markSilenceVertical();
			silenceStage = 1;
			spend(TICK);
			return true;
		}

		//⑪ 移动 / 攻击
		int dist = Dungeon.level.distance(pos, enemy.pos);

		if (dist >= 2) {
			//远程：8格内有射线则发射鬼火飞弹；否则尝试靠近
			if (dist <= 8 && new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos) {
				return doRangedAttack(enemy);
			}
			int oldPos = pos;
			if (getCloser(enemy.pos)) {
				spend(1 / speed());
				moveSprite(oldPos, pos);
			} else {
				spend(TICK);
			}
			return true;
		} else {
			return doAttack(enemy);
		}
	}

	//=========== 沉默：作废已标记/蓄力中的主动技能（冷却值保留） ===========
	@Override
	public void interruptChargingSkill() {
		cancelPendingSkills();
	}

	private void cancelPendingSkills() {
		if (gasPending) {
			gasPending = false;
			pendingGasCells.clear();
			if (sprite instanceof UndeadQueenSprite) {
				((UndeadQueenSprite) sprite).clearRockWarn();
			}
		}
		if (silenceStage > 0) {
			silenceStage = 0;
			pendingSilenceCells.clear();
			if (sprite instanceof UndeadQueenSprite) {
				((UndeadQueenSprite) sprite).clearRockWarn();
			}
		}
	}

	//=========== 近战：普通砸击 / 敞开斗篷·三爪撕扯 ===========
	@Override
	protected boolean doAttack(Char enemy) {

		if (meleeCount >= 3) {
			//三连击（敞开斗篷·三爪撕扯）：同步结算，不依赖动画完成事件
			meleeCount = 0;
			if (sprite instanceof UndeadQueenSprite) {
				((UndeadQueenSprite) sprite).showScytheMark(false);
				((UndeadQueenSprite) sprite).playOpen(enemy.pos);
			}
			cloakRend(enemy);
			empowerPending = true; //三连击后的下一回合改为自我强化
			spend(attackDelay());
			return true;
		}

		meleeCount++;

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			//可见：播放砸击动画，动画完成时用「显式回调」结算。
			//不走 Mob.doAttack 的 anim==attack 动画完成事件链路——该链路在动画被覆盖/
			//回调残留/被麻痹冻结时会丢结算，表现为"贴身站着不动、回合被消耗但无伤害"
			//（同 BUG 033 女巫）；显式回调在任意动画完成时都会触发，麻痹解除、动画恢复
			//后照样结算，不受竞态影响（参照 Witch/XingTian 既有范式）。
			sprite.attack(enemy.pos, new Callback() {
				@Override
				public void call() {
					sprite.idle();
					attack(enemy);
					Invisibility.dispel(UndeadQueen.this);
					spend(attackDelay());
					next();
				}
			});
			//第 3 次普通近战起手后：显示强化攻击预告（红色漂浮战镰）
			if (meleeCount >= 3 && sprite instanceof UndeadQueenSprite) {
				((UndeadQueenSprite) sprite).showScytheMark(true);
			}
			return false;
		} else {
			//不可见：直接结算
			attack(enemy);
			Invisibility.dispel(this);
			spend(attackDelay());
			return true;
		}
	}

	//三爪撕扯：10点(精英15)×3段+攻击力加成、每段独立命中判定、段间隔0.2s
	private void cloakRend(Char enemy) {
		rendStrike(enemy);
		for (int i = 1; i < 3; i++) {
			final int idx = i;
			Actor.addDelayed(new Actor() {
				@Override
				protected boolean act() {
					Char target = UndeadQueen.this.enemy;
					if (target == null || !target.isAlive()) target = enemy;
					if (isAlive() && target != null && target.isAlive()
							&& Dungeon.level.distance(pos, target.pos) <= 1) {
						rendStrike(target);
					}
					Actor.remove(this);
					return true;
				}
			}, 0.2f * idx);
		}
	}

	private void rendStrike(Char target) {
		//强化攻击（三爪撕扯）：每段有 50% 概率无视敌人闪避（强制命中）
		boolean ignoreEvasion = Random.Float() < 0.5f;
		if (ignoreEvasion || Char.hit(this, target, 1f, false)) {
			//每段伤害 = 基础(普通10/精英15) + 当前累积的攻击力加成
			//         + 目标当前生命值 5%(精英10%) 的额外物理伤害（以该段结算前的HP为基准，四舍五入）
			//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 伤害 ×0.7（保底 1）
			int percentExtra = Math.round(target.HP * (eliteVariant ? 0.10f : 0.05f));
			int rendDmg = rendBase() + attackBonus + percentExtra;
			rendDmg = Math.max(1, Math.round(com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.adjustDamage(this, rendDmg)));
			target.damage(rendDmg, this);
			if (target.sprite != null) {
				target.sprite.burst(0xFF6A8A, 6); //撕扯血花
				Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH);
			}
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
	}

	//=========== 远程：鬼火飞弹（魔法伤害） ===========
	private boolean doRangedAttack(Char enemy) {
		//先立即消耗1回合行动（杜绝异步回调期间被重复调度），再播施法动画+鬼火弹道
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			spend(attackDelay());
			Invisibility.dispel(this);
			sprite.zap(enemy.pos);
			return false;
		} else {
			zap();
			return true;
		}
	}

	//弹道命中回调（由 UndeadQueenSprite 调用）
	public void onZapComplete() {
		zapDamage();
		next();
	}

	private void zap() {
		spend(attackDelay());
		zapDamage();
	}

	//纯伤害结算（不消耗回合，供弹道回调复用）
	private void zapDamage() {
		Invisibility.dispel(this);
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) return;

		if (Char.hit(this, enemy, true)) {
			int dmg = damageRoll();
			//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 伤害 ×0.7（保底 1）
			dmg = Math.max(1, Math.round(com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.adjustDamage(this, dmg)));
			enemy.damage(dmg, new QueenMagic());
			if (enemy.sprite != null) {
				enemy.sprite.centerEmitter().burst(
						com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 4);
			}
			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail(this);
				GLog.n(Messages.get(this, "kill"));
			}
		} else {
			enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
		}
	}

	//=========== 被动：护盾（每10回合 25护盾/8回合） ===========
	private void grantShield() {
		QueenShield sh = buff(QueenShield.class);
		if (sh == null) {
			sh = Buff.affect(this, QueenShield.class);
		}
		sh.setShield(25); //旧盾更高时保持不变（取较高值，不叠加）
		sh.refresh();     //持续窗口刷新为 8 回合
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatusWithIcon(CharSprite.POSITIVE, "25", FloatingText.SHIELDING);
		}
	}

	//=========== 技能1：亡灵召唤 ===========
	private int countBoomZombies(int range) {
		int count = 0;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m instanceof BoomZombie && m.isAlive() && Dungeon.level.distance(pos, m.pos) <= range) {
				count++;
			}
		}
		return count;
	}

	private void summonBoomZombies(int count) {
		int w = Dungeon.level.width();
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -2; dy <= 2; dy++) {
				int cx = (pos % w) + dx, cy = (pos / w) + dy;
				if (cx < 0 || cx >= w || cy < 0 || cy >= Dungeon.level.height()) continue;
				int c = cx + cy * w;
				if (!Dungeon.level.passable[c]) continue;
				if (Actor.findChar(c) != null) continue;
				candidates.add(c);
			}
		}
		int spawned = 0;
		for (int i = 0; i < count && !candidates.isEmpty(); i++) {
			int cell = candidates.remove(Random.Int(candidates.size()));
			BoomZombie z = new BoomZombie();
			z.pos = cell;
			z.state = z.WANDERING;
			//继承女王当前累计的攻击力加成（此后女王每次强化会继续同步叠加）
			z.queenAtkBonus = attackBonus;
			//战斗运行时生成：必须经 GameScene.add 注册精灵并加入 Actor 行动队列
			GameScene.add(z, 0f);
			spawned++;
		}
		if (spawned > 0) {
			if (sprite instanceof UndeadQueenSprite) ((UndeadQueenSprite) sprite).playCast();
			Sample.INSTANCE.play(Assets.Sounds.ALERT);
			GLog.w(Messages.get(this, "summon"));
		}
	}

	//=========== 强化同步 & 四角召唤（新增被动） ===========
	/** 女王「攻击力提升」时，把同一加成同步叠加给场上所有自身召唤物（Boom僵尸 / 四角僵尸）。 */
	private void grantAttackBonusToSummons(int amount) {
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m instanceof BoomZombie) {
				((BoomZombie) m).addQueenAtkBonus(amount);
			} else if (m instanceof QueenZombie) {
				((QueenZombie) m).addQueenAtkBonus(amount);
			}
		}
	}

	/** 库房内部四角各生成 1 只僵尸（角被占用/不可通行时就近取空格）；初始行为朝女王靠近。 */
	private void spawnCornerZombies() {
		int[] corners = soulChainCorners();
		int spawned = 0;
		for (int corner : corners) {
			int cell = findFreeCellNear(corner);
			if (cell < 0) continue;
			QueenZombie z = new QueenZombie();
			z.pos = cell;
			z.state = z.WANDERING;
			z.queen = this;                 //初始行为：朝女王靠近
			z.queenAtkBonus = attackBonus;  //继承女王当前累计加成
			//战斗运行时生成：必须经 GameScene.add 注册精灵并加入 Actor 行动队列
			GameScene.add(z, 0f);
			spawned++;
		}
		if (spawned > 0) {
			if (sprite instanceof UndeadQueenSprite) ((UndeadQueenSprite) sprite).playCast();
			Sample.INSTANCE.play(Assets.Sounds.ALERT);
			GLog.w(Messages.get(this, "corner_spawn"));
		}
	}

	/** 目标格可用则返回自身，否则以它为中心逐层外扩找最近可用格；找不到返回 -1。 */
	private int findFreeCellNear(int start) {
		if (isFreeCell(start)) return start;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int sx = start % w, sy = start / w;
		for (int radius = 1; radius <= 6; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = sx + dx, y = sy + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = x + y * w;
					if (isFreeCell(c)) return c;
				}
			}
		}
		return -1;
	}

	/** 可站立：地图内、可通行、无单位；有库房边界时须在房间内部（不含墙）。 */
	private boolean isFreeCell(int c) {
		if (!Dungeon.level.insideMap(c) || !Dungeon.level.passable[c]) return false;
		if (Actor.findChar(c) != null) return false;
		if (hasBounds) {
			int w = Dungeon.level.width();
			int x = c % w, y = c / w;
			if (x <= boundsLeft || x >= boundsRight || y <= boundsTop || y >= boundsBottom) return false;
		}
		return true;
	}

	//=========== 墓碑（次级BOSS房，VaultGuardRoom 放的 4 座装饰墓碑） ===========
	/** 触发：4 座墓碑各冒出 1 只随机僵尸，并开始「标记 → 砸下」轮转。 */
	private void awakenTombstones() {
		ArrayList<Integer> cells = remainingTombstones();
		if (cells.isEmpty()) {
			return; //不是次级BOSS房 / 墓碑已被清空
		}

		//触发音效与震动（与玩家挖墓碑同一套反馈）
		Sample.INSTANCE.play(Assets.Sounds.TOMB);
		PixelScene.shake(3, 0.5f);
		if (sprite != null) {
			sprite.showStatus(CharSprite.WARNING, "!");
		}
		GLog.w(Messages.get(this, "tomb_awaken"));

		for (int tombCell : cells) {
			CellEmitter.get(tombCell).burst(Speck.factory(Speck.RATTLE), 6);
			int cell = isFreeCell(tombCell) ? tombCell : findFreeCellNear(tombCell);
			if (cell < 0) continue;
			Mob z = randomTombZombie();
			z.pos = cell;
			z.state = z.WANDERING;
			//继承女王当前累计的攻击力加成（与其它召唤同口径）
			if (z instanceof BoomZombie) ((BoomZombie) z).queenAtkBonus = attackBonus;
			else if (z instanceof QueenZombie) ((QueenZombie) z).queenAtkBonus = attackBonus;
			GameScene.add(z, 0f);
		}
	}

	/** 墓碑轮转：本回合先把已标记的那块搬过去砸下（并销毁），再让下一块标记。 */
	private void tombTick() {
		if (tombMarkedCell >= 0) {
			slamTombstone(firstTombstone(), tombMarkedCell);
			tombMarkedCell = -1;
		}

		ArrayList<Integer> cells = remainingTombstones();
		if (cells.isEmpty()) return; //4 块都砸完了
		int target = pickTombTarget();
		if (target < 0) return;      //房间内没有可砸的玩家阵营目标，下回合再试

		tombMarkedCell = target;
		GameScene.targetedCell(target, 1f);
	}

	/** 墓碑砸下：直接销毁原格墓碑堆（连同贴图），特效与伤害在目标格结算。
	 *  2026-10-30 修复：旧实现把堆先搬到目标格再 destroy，目标格已有堆/贴图未联动时
	 *  会让原格或目标格残留一个空堆，渲染成「?」；现在一律在原格彻底销毁，不留任何堆。 */
	private void slamTombstone(int tombCell, int targetCell) {
		if (tombCell >= 0 && Dungeon.level.heaps.get(tombCell) != null) {
			Heap h = Dungeon.level.heaps.get(tombCell);
			if (h.sprite != null) {
				h.sprite.kill();
			}
			h.destroy();
			Dungeon.level.heaps.remove(tombCell);
		}

		if (Dungeon.level.insideMap(targetCell)) {
			CellEmitter.get(targetCell).start(Speck.factory(Speck.ROCK), 0.07f, 10);
			Char ch = Actor.findChar(targetCell);
			if (ch != null && isPlayerSide(ch)) {
				//魔法伤害：吃魔法减伤/护盾，不吃物理护甲
				//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 伤害 ×0.7（保底 1）
				ch.damage(Math.max(1, Math.round(com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust
						.adjustDamage(this, TOMB_DAMAGE))), new QueenMagic());
				if (ch.isAlive()) {
					Buff.affect(ch, Weakness.class, TOMB_WEAKNESS_TURNS);
				} else if (ch == Dungeon.hero) {
					Dungeon.fail(this);
				}
			}
		}
		PixelScene.shake(3, 0.5f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);
	}

	/** 房间里还没行动的墓碑格（按坐标排序，保证「挨个行动」顺序稳定）。 */
	private ArrayList<Integer> remainingTombstones() {
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null || Dungeon.level.heaps == null) return cells;
		for (int c : Dungeon.level.heaps.keyArray()) {
			Heap h = Dungeon.level.heaps.get(c);
			if (h != null && h.type == Heap.Type.TOMBSTONE && inRoom(c)) {
				cells.add(c);
			}
		}
		java.util.Collections.sort(cells);
		return cells;
	}

	/** 下一块要行动的墓碑（排序后的第一个）；没有则 -1。 */
	private int firstTombstone() {
		ArrayList<Integer> cells = remainingTombstones();
		return cells.isEmpty() ? -1 : cells.get(0);
	}

	/** 房间内随机一个玩家阵营活体（英雄 + 随从/宠物）所在格；没有返回 -1。 */
	private int pickTombTarget() {
		ArrayList<Char> targets = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch.isAlive() && isPlayerSide(ch) && inRoom(ch.pos)) {
				targets.add(ch);
			}
		}
		if (targets.isEmpty()) return -1;
		return targets.get(Random.Int(targets.size())).pos;
	}

	/** 玩家阵营（本作 Alignment 只有 ENEMY/NEUTRAL/ALLY，英雄与随从同为 ALLY）。 */
	private static boolean isPlayerSide(Char ch) {
		return ch.alignment == Char.Alignment.ALLY;
	}

	/** 格子在库房房间内部（无边界时视为无限房间）。 */
	private boolean inRoom(int c) {
		if (!hasBounds) return true;
		if (!Dungeon.level.insideMap(c)) return false;
		int w = Dungeon.level.width();
		int x = c % w, y = c / w;
		return x > boundsLeft && x < boundsRight && y > boundsTop && y < boundsBottom;
	}

	/** 墓碑冒出的随机僵尸：普通池 5 种；精英女王 10% / 绝命头目 20% 换成巨人僵尸。 */
	private Mob randomTombZombie() {
		float giantChance = Dungeon.isChallenged(
				com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES)
				? 0.20f : (eliteVariant ? 0.10f : 0f);
		if (giantChance > 0 && Random.Float() < giantChance) {
			return new GiantZombie();
		}
		switch (Random.Int(5)) {
			case 0:  return new Zombie();
			case 1:  return new BoomZombie();
			case 2:  return new HeavyZombie();
			case 3:  return new AcidZombie();
			default: return new HardSpikeZombie();
		}
	}

	//=========== 技能5：灵魂锁链（仅19层精英） ===========
	/**
	 * 四角出链 → 命中目标。
	 * - 必中、零伤害；
	 * - 无保护：施加「灵魂束缚」（4 回合）并维持锁链；有保护：不施加，锁链立刻收回。
	 */
	private void castSoulChain(Char target) {
		if (target == null || !target.isAlive()) return;

		soulChainCooldown = 20;

		//保护判定：霸体 / 弹射物屏障 / 净化屏障(BlobImmunity)；
		//净化合剂的免疫期(Cleanse)、净化天赋(PurifyBarrier) 由 Char.add 自动拦截（体现为 attachTo 失败）
		boolean protectedTarget = target.buff(SuperArmorBuff.class) != null
				|| target.buff(ProjectileBarrierBuff.class) != null
				|| target.buff(BlobImmunity.class) != null;

		//统一入口（含剑术大师格挡反弹：格挡时改为束缚女王自身，英雄不受影响）
		int result = protectedTarget
				? SoulBind.RESULT_NONE
				: SoulBind.applyChain(target, this, SOUL_CHAIN_BIND_PER_CHAIN * SOUL_CHAIN_COUNT);

		//被保护/免疫 → 锁链飞出后立刻收回；被格挡 → 锁链飞向女王自身
		Char chainTarget = (result == SoulBind.RESULT_REFLECTED) ? this : target;
		if (result == SoulBind.RESULT_NONE) protectedTarget = true;

		//表现：四条锁链自库房四角飞出（被保护 → 飞出后立刻收回）
		spawnSoulChains(soulChainCorners(), chainTarget, result != SoulBind.RESULT_NONE);

		if (sprite instanceof UndeadQueenSprite) ((UndeadQueenSprite) sprite).playCast();
		Sample.INSTANCE.play(Assets.Sounds.CHAINS);
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!!");
		}

		if (result == SoulBind.RESULT_REFLECTED) {
			//剑术大师格挡：锁链弹回女王自身，英雄不受影响
			Sample.INSTANCE.play(Assets.Sounds.DUELIST_BLOCK);
			GLog.p("你成功格挡了亡魂锁链！");
			if (target.sprite != null) {
				FloatingText.show(target.sprite.x + target.sprite.width() * 0.5f, target.sprite.y - 8, target.pos,
						Messages.get(this, "soul_chain_blocked_short"), CharSprite.POSITIVE);
			}
		} else if (protectedTarget) {
			GLog.i(Messages.get(this, "soul_chain_blocked"));
			if (target.sprite != null) {
				FloatingText.show(target.sprite.x + target.sprite.width() * 0.5f, target.sprite.y - 8, target.pos,
						Messages.get(this, "soul_chain_blocked_short"), CharSprite.POSITIVE);
			}
		} else {
			GLog.w(Messages.get(this, "soul_chain_hit"));
		}
	}

	/** 库房内部四角（内缩1格，同守卫幻象/混沌元素口径）；无边界时回退到地图四角。 */
	private int[] soulChainCorners() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		if (roomArea != null) {
			return new int[]{
					(roomArea.left + 1) + (roomArea.top + 1) * w,
					(roomArea.right - 1) + (roomArea.top + 1) * w,
					(roomArea.left + 1) + (roomArea.bottom - 1) * w,
					(roomArea.right - 1) + (roomArea.bottom - 1) * w
			};
		}
		return new int[]{ 0, w - 1, (h - 1) * w, w * h - 1 };
	}

	/** 挂载常驻锁链表现（纯视觉；不参与结算）。 */
	private void spawnSoulChains(int[] corners, Char target, boolean hold) {
		if (target == null || target.sprite == null || target.sprite.parent == null) return;
		target.sprite.parent.add(new SoulChainFx(corners, target, hold));
	}

	/** 解除本方施加的灵魂束缚（女王死亡时调用；束缚消失后锁链表现自动收回）。 */
	private void releaseSoulBinds() {
		for (Char c : Actor.chars()) {
			SoulBind bind = c.buff(SoulBind.class);
			if (bind != null && bind.casterId() == id()) {
				bind.detach();
			}
		}
	}

	//=========== 技能2：毒雾 ===========
	private void markGasCells() {
		pendingGasCells.clear();
		int w = Dungeon.level.width();
		int px = pos % w, py = pos / w;
		for (int dx = -4; dx <= 4; dx += 8) {
			for (int dy = -4; dy <= 4; dy += 8) {
				int cx = px + dx, cy = py + dy;
				if (cx < 0 || cx >= w || cy < 0 || cy >= Dungeon.level.height()) continue;
				int c = cx + cy * w;
				if (!Dungeon.level.insideMap(c)) continue;
				if (!Dungeon.level.passable[c]) continue;
				pendingGasCells.add(c);
			}
		}
		if (sprite instanceof UndeadQueenSprite) {
			((UndeadQueenSprite) sprite).warnRockCells(pendingGasCells);
		}
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!");
		}
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
		GLog.w(Messages.get(this, "gas_warn"));
	}

	//=========== 技能4：万籁俱寂 ===========
	//释放回合：标记竖格（自身切比雪夫6范围内，列偏移为偶数的可通行格）
	private void markSilenceVertical() {
		pendingSilenceCells = silenceCells(true);
		if (sprite instanceof UndeadQueenSprite) {
			((UndeadQueenSprite) sprite).warnRockCells(pendingSilenceCells);
		}
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!");
		}
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
		GLog.w(Messages.get(this, "silence_warn"));
	}

	//竖格落下后同回合：标记横格（行偏移为偶数的可通行格）
	private void markSilenceHorizontal() {
		pendingSilenceCells = silenceCells(false);
		if (sprite instanceof UndeadQueenSprite) {
			((UndeadQueenSprite) sprite).warnRockCells(pendingSilenceCells);
		}
	}

	//切比雪夫距离 ≤6 的正方形区域内，“隔一列/隔一行”取全部可通行格
	private ArrayList<Integer> silenceCells(boolean vertical) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int px = pos % w, py = pos / w;
		for (int off = -6; off <= 6; off += 2) {
			if (vertical) {
				int x = px + off;
				if (x < 0 || x >= w) continue;
				for (int dy = -6; dy <= 6; dy++) {
					int y = py + dy;
					if (y < 0 || y >= h) continue;
					int c = x + y * w;
					if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) cells.add(c);
				}
			} else {
				int y = py + off;
				if (y < 0 || y >= h) continue;
				for (int dx = -6; dx <= 6; dx++) {
					int x = px + dx;
					if (x < 0 || x >= w) continue;
					int c = x + y * w;
					if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) cells.add(c);
				}
			}
		}
		return cells;
	}

	//落石结算：标记格爆发 + 对敌对单位造成 20~40 物理伤害（必定命中、经防御减免）
	private void resolveSilence(ArrayList<Integer> cells) {
		for (int c : cells) {
			if (!Dungeon.level.insideMap(c)) continue;
			CellEmitter.get(c).start(Speck.factory(Speck.ROCK), 0.07f, 10);
			Char ch = Actor.findChar(c);
			if (ch != null && ch != this && ch.alignment != alignment) {
				//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 伤害 ×0.7（保底 1）
				ch.damage(Math.max(1, Math.round(com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust
						.adjustDamage(this, Random.NormalIntRange(20, 40)))), this);
				if (ch == Dungeon.hero && !ch.isAlive()) {
					Dungeon.fail(this);
				}
			}
		}
		PixelScene.shake(3, 0.5f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);
	}

	//=========== 死亡：掉落亡灵灯笼（已持有时改为吞噬残余灵魂） ===========
	@Override
	public void die(Object cause) {
		super.die(cause);

		//技能5：女王死亡 → 解除本方施加的灵魂束缚（锁链表现随 buff 消失自动收回）
		releaseSoulBinds();

		if (Dungeon.level != null) {
			//已持有亡灵灯笼：不再重复掉落，改为让第一把灯笼吞噬女王的残余灵魂（+20 层，带提示）
			UndeadLantern held = null;
			if (Dungeon.hero != null) {
				ArrayList<UndeadLantern> owned = Dungeon.hero.belongings.getAllItems(UndeadLantern.class);
				if (!owned.isEmpty()) {
					held = owned.get(0);
				}
			}

			if (held != null) {
				held.absorbQueenSoul( 20 );
				GLog.p(Messages.get(UndeadLantern.class, "queen_absorb", 20));
			} else {
				Dungeon.level.drop(new UndeadLantern(), pos);
				GLog.w(Messages.get(UndeadLantern.class, "dropped"));
			}

			//不死之甲（2026-11-03）：亡灵女王（僵尸层次级BOSS）死亡 15% 概率掉落（全局上限 2 件）
			if (Dungeon.undyingArmorDropped < 2 && Random.Float() < 0.15f) {
				com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor undying =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor();
				undying.random();
				Dungeon.undyingArmorDropped++;
				Dungeon.level.drop(undying, pos).sprite.drop();
				GLog.p(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.class, "queen_drop"));
			}
		}
	}

	//=========== 护盾（25/8回合，取较高值；参照 LeapShieldBuff 范式自管时长） ===========
	public static class QueenShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
			shieldUsePriority = 1;
		}

		private int turnsLeft = 8;

		/** 刷新持续窗口为 8 回合（旧盾未消时取较高值、不叠加） */
		public void refresh() {
			turnsLeft = 8;
		}

		@Override
		public boolean act() {
			if (--turnsLeft <= 0 || shielding() <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.LIGHT_SHIELD;
		}

		@Override
		public void tintIcon(com.watabou.noosa.Image icon) {
			icon.hardlight(0.75f, 0.45f, 0.95f);
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", shielding());
		}

		private static final String TURNS_LEFT = "turns_left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS_LEFT, turnsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			if (bundle.contains(TURNS_LEFT)) turnsLeft = bundle.getInt(TURNS_LEFT);
		}
	}

	//=========== 魔法伤害源（已注册进 AntiMagic.RESISTS） ===========
	public static class QueenMagic {
	}
}