package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.watabou.utils.PathFinder;

import java.util.HashMap;

/**
 * 惊天大变（观察者防守）—— 战术意图层，跑在 HeroAI 的常规规则之前。
 *
 * 意图 CROWD_COVER（多怪退门）：
 *   视野内出现 ≥CROWD_FOES 只活怪时，主动退到最近那扇关门的自己这一侧站住，
 *   逼它们一个个从门里挤进来。不看血量、不看怪物形态 —— 纯数量触发。
 *   与守门的区别：守门是「对某一只特定怪」起意，退门是「对一群怪」起意，
 *   所以退门期间不锁 foeId（最近的那只每回合都可能换人），人少了就交货。
 *
 * 意图 DOOR_HOLD（守门伏击）：
 *   怪追过来时，英雄先退到「关门自己这一侧」的格子上站住不动，等怪自己走进门，
 *   怪**踩到门那一格的当回合**英雄立刻出手 —— 这就是玩家点名的「进门检测」口径。
 *
 *   为什么这样能打中高闪避怪：Mob.act() 走的是 super.act()（Char.act:229 →
 *   updateFieldOfView），视野在**它自己的回合一开始**就算好了。怪从走廊踩进门
 *   那一回合，它带的是「进门之前、门还关着」的旧视野，里面没有英雄。英雄紧接着
 *   的回合动手，Mob.surprisedBy() 读到旧视野 → 判定奇袭 → defenseSkill() 归零 →
 *   必定命中。这就是游戏内蛇的描述里「让它追着你穿门，在它刚进门时出手」的官方
 *   打法，窗口只有英雄这一个回合，所以必须靠「门格被占」来精确触发，不能靠
 *   「相邻且看得见」那种模糊启发式（怪从别的方向贴过来也会满足，白瞎一次伏击）。
 *
 *   前提：怪得**先发现英雄**（awareOfHero）。玩家口径（2026-10-06）「AI 总是在没有
 *   勾引成功到敌人时在门外等待」的根因就在这 —— planAmbush 算的是怪「假如在追我」
 *   的假想路线，可没发现英雄的怪压根不会朝这边走：它会一直乱逛，英雄则在门口站满
 *   MAX_TURNS、冷却、换扇门再站满，无限循环。所以起意前和守门中都要查「它发现我了吗」，
 *   跟丢就当场放弃。关着的门是挡视野的 —— 「退到门后看不见怪」是预期状态，这不矛盾。
 *
 * 路线规划（planAmbush，玩家要求「精细化」的那部分）：
 *   以前的版本只挑「离英雄最近的合格门」，不看怪来不来得及、也不看英雄抢不抢得到
 *   位置，经常出现「英雄还在半路，怪已经穿门进屋」的白跑。现在对每扇关门同时算
 *   两张距离图（英雄→、怪→），要求：
 *     · 怪走到门后那格 a 的步数 == 怪走到门 d 的步数 + 1  → 门确实在这只怪来的路上；
 *     · 英雄到 a 的步数 + ARRIVE_MARGIN <= 怪到 a 的步数  → 英雄比怪早到、且留有
 *       余量（只早 1 回合等于擦身而过，怪到门口时英雄还没站稳，伏击照样废）；
 *     · 英雄到 a 不超过 MAX_TRAVEL。
 *   再按 foeToA*4 + heroToA 打分取最优 —— 优先「马上就要开打的那些门」，同分取近的。
 *
 * 每个敌人每个门一次（玩家口径）：
 *   lastDoor 记「每只怪最近一次用的那扇门」，规划时跳过它。所以在另一扇门伏击过/放弃过
 *   这只怪之后，这条记录被覆盖，原先那扇门对这只怪又恢复可用 —— 即「每个敌人每个门一次，
 *   换过地点之后旧门还能继续用」，前提就是上面的路线规划把新门挑对了。
 *   换层/换英雄实例时 lastDoor 全清。
 *
 * 无状态泄漏：所有静态状态在换层或换英雄实例时全部重置。
 */
public class HeroTactics {

	public enum Intent { NONE, DOOR_HOLD, CROWD_COVER, NARROW_HOLD, KITE_RANGED, FUNNEL_HOLD }

	/** 意图最长持续回合数：怪不配合（绕路/远程/干脆不动）就放弃，交回常规规则 */
	private static final int MAX_TURNS = 12;
	/** 连续这么多回合没挪窝就判定锚点走不到 */
	private static final int MAX_STILL = 3;
	/** 锚点最远距离：门离太远就别跑了，路上白挨打 */
	private static final int MAX_TRAVEL = 8;
	/** 多怪退门：视野内至少这么多只活怪，就主动退到门后 */
	private static final int CROWD_FOES = 2;
	/** 放弃多怪退门后的冷却回合数，防止「放弃 → 下回合立刻重新起意」来回抖 */
	private static final int CROWD_COOL = 10;
	/** 放弃一次伏击后的冷却回合数，同上，只是压的是伏击 */
	private static final int HOLD_COOL = 6;
	/** 伏击要求的抢位余量：英雄要比怪早这么多回合站到门后，否则不算来得及 */
	private static final int ARRIVE_MARGIN = 2;
	/** 多怪退门只看「英雄更近」就够了 —— 那是缩战线，不是抢奇袭窗口 */
	private static final int CROWD_MARGIN = 1;
	/** 退窄道：贴身活怪至少这么多只才起意（玩家口径「相邻怪≥2 只，已经被围住」） */
	private static final int NARROW_FOES = 2;
	/**
	 * 退窄道的锚点最远距离。
	 * 比门那边的 MAX_TRAVEL=8 收紧到 4：门是「提前去占位」，窄道是「已经被贴身围住」——
	 * 这时候每一格路上都在挨打，跑太远等于白送两三轮。
	 */
	private static final int NARROW_TRAVEL = 4;
	/** 直线段最短格数：连续 ≥3 格（含自己）才算「一条窄道」，2 格只是墙角 */
	private static final int NARROW_MIN_RUN = 3;
	/** 放弃退窄道后的冷却回合数，理由同 CROWD_COOL */
	private static final int NARROW_COOL = 6;

	// ── 【C2①】贴掩体逼近（英雄没有远程手段时的逼近策略）──
	/** 一段最多走这么远：目标是「贴着掩体一段段往前顶」，一次跑太远等于绕开阔地白挨射 */
	private static final int COVER_TRAVEL = 6;
	/** 贴掩体逼近的回合上限 */
	private static final int KITE_MAX_TURNS = 10;
	/** 放弃贴掩体逼近后的冷却回合数，理由同 CROWD_COOL */
	private static final int KITE_COOL = 6;

	// ── 【C2②】门框漏斗（远程怪也被允许守门）──
	/**
	 * 远程怪守门的回合上限，比近战短。
	 * 门挡视线，远程怪看不见英雄就只能走进来 —— 但真不进来时，近战怪那套 12 回合纯属白等。
	 */
	private static final int REMOTE_HOLD_MAX = 6;

	//每次调用都显式赋值，这里给默认值只是为了可读
	private static Intent intent = Intent.NONE;
	private static int anchor = -1;
	/** 当前盯着的门格 —— 敌人「进门」的判定格 */
	private static int door = -1;
	private static int foeId = -1;
	private static int turns = 0;
	private static int still = 0;
	private static int lastPos = -1;
	private static boolean holdThisTurn = false;
	/** 多怪退门的剩余冷却回合 */
	private static int crowdCool = 0;
	/** 伏击的剩余冷却回合 */
	private static int holdCool = 0;
	/** 退窄道的剩余冷却回合 */
	private static int narrowCool = 0;
	/** 【C2①】贴掩体逼近的剩余冷却回合 */
	private static int kiteCool = 0;

	/**
	 * 【C2③】英雄血线采样：上一回合掉过血吗（= 刚刚被谁打过）。
	 * AI 只能在自己这一拍看血量变化，所以判据是「跨过我的回合边界时 HP 变少了」。
	 * 饿/毒/灼烧也会掉血，但触发时还要求「最近怪是远程的」，足够把口径收窄到玩家要的场景。
	 */
	private static int lastHp = -1;
	private static boolean hurtLastTurn = false;

	/**
	 * 每只怪最近一次伏击/放弃时用的那扇门：规划时跳过它。
	 * 换来换去就自然形成「每扇门对这只怪只用一次，换了地点旧门又可用」。
	 */
	private static final HashMap<Integer,Integer> lastDoor = new HashMap<>();

	/** planAmbush 的输出（避免为了返回两个 int 去建对象） */
	private static int planAnchor = -1;
	private static int planDoor = -1;

	//换层/换角色的检测基准
	private static int depth = -1;
	private static Hero owner = null;

	private HeroTactics(){}

	/**
	 * 本回合的战术决定。
	 * 返回 Move = 往锚点走；返回 null = 战术层没意见（可能是还没起意，也可能是已经就位在等，
	 * 后者由 {@link #holding} 告诉调用方「本回合原地等，别冲」）。
	 */
	public static HeroAction pick( Hero hero ) {
		block = "未命中任何闸(?)";
		HeroAction a = pickInner( hero );
		diagTurn( hero, a );
		return a;
	}

	/**
	 * 本回合卡在哪一条闸上 / 最终走的哪个续期分支 —— **只给日志用，不参与任何决策**。
	 * 每回合在 {@link #pick} 开头复位。存在的理由：本层的静默失败分支太多，玩家 2026-10-08
	 * 报的「高闪避单位还是不找门」整局 208 个回合里 DOORHOLD / NARROW / AMBUSH-BLIND 一行都没有，
	 * 光看 PICK 的 why=规则1 分不出是「没起意」还是「起意了被否掉」还是「起意了卡在原地」。
	 */
	private static String block = "?";

	// ── 下面这一组【诊断】字段：只在「还没起意」那条路径里记，纯读，不改任何判定 ──
	/** HeroTactics 这一拍拿到的那只怪（nearestFoe 的返回，观察者模式下**带集火粘性**）。 */
	private static int dbgFoeId = -1;
	private static int dbgFoePos = -1;
	/** 真正贴脸的那只（foeOnFace，纯扫描）。和 dbgFoePos 不是同一只 = 判据打偏的直接证据。 */
	private static int dbgFacePos = -1;
	private static boolean dbgAdjacent = false;
	private static boolean dbgRetreat = false;
	private static boolean dbgAmbushWanted = false;
	private static boolean dbgRanged = false;
	private static int dbgVisFoes = 0;
	private static int dbgAdjFoes = 0;

	private static HeroAction pickInner( Hero hero ) {
		Level lvl = Dungeon.level;
		if (lvl == null || !hero.isAlive()) {
			block = "关卡或英雄没了";
			return null;
		}

		//换英雄实例（新开一局）或换层 → 清空，静态状态绝不跨局/跨层残留
		if (hero != owner || Dungeon.depth != depth) {
			crowdCool = 0;
			holdCool = 0;
			narrowCool = 0;
			kiteCool = 0;
			lastHp = -1;
			lastDoor.clear();
			reset();
			owner = hero;
			depth = Dungeon.depth;
		}
		holdThisTurn = false;
		if (crowdCool > 0) crowdCool--;
		if (holdCool > 0) holdCool--;
		if (narrowCool > 0) narrowCool--;
		if (kiteCool > 0) kiteCool--;

		//【C2③】采样英雄血线：跨过我的回合边界时 HP 变少 = 刚刚被打过
		hurtLastTurn = lastHp >= 0 && hero.HP < lastHp;
		lastHp = hero.HP;

		// ── 敌人进门检测（玩家点名的口径：怪站到门那一格 = 进门）──
		//排在所有放弃判定之前：只要怪踩上门格，不管它是不是锁定的那只、英雄在没在锚点上，
		//都要当场放手让规则1 去打 —— 伏击窗口只有这一回合，错过就没了。
		if ((intent == Intent.DOOR_HOLD || intent == Intent.FUNNEL_HOLD) && door != -1) {
			int entrant = foeOnDoor( hero, lvl, door );
			if (entrant != -1) {
				lastDoor.put( entrant, door );
				HeroAI.diag( "AMBUSH", hero, "敌人进门伏击 foe=" + entrant + " 门=" + door
						+ " 我=" + hero.pos + " 血=" + hero.HP + "/" + hero.HT );
				reset();
				return null;
			}
		}

		Char foe = HeroAI.nearestFoe( hero, lvl );
		//视野内活怪数 —— 多怪退门的触发条件（placement 规则要求玩家把怪放在英雄看不见处，
		//所以这里必须用「看得见」的怪数，不能用全图怪数，否则等于开了全图挂）
		int visFoes = HeroAI.visibleFoes( hero, lvl );
		boolean crowd = foe != null && visFoes >= CROWD_FOES;

		//【诊断】记下这一拍的闸输入（纯读，不改决策），出口 diagTurn 打出来。
		//最要紧的一项：dbgFoePos（nearestFoe，带集火粘性）和 dbgFacePos（真贴脸那只）
		//不是同一只的时候，「高闪避怪贴脸却不退」就有直接证据 —— retreatWanted 判的是焦点怪，
		//压根不是咬人的那只（A1 那条 5.5 的修法是同一族病，只是位置不同）。
		dbgFoeId = foe == null ? -1 : foe.id();
		dbgFoePos = foe == null ? -1 : foe.pos;
		Char snapFace = HeroAI.foeOnFace( hero, lvl );
		dbgFacePos = snapFace == null ? -1 : snapFace.pos;
		dbgVisFoes = visFoes;
		dbgAdjacent = foe != null && lvl.adjacent( hero.pos, foe.pos );
		dbgAdjFoes = HeroAI.adjacentFoes( hero, lvl );

		if (intent == Intent.NONE) {
			//多怪退门优先于守门：被围的时候先找个门把战线缩成一条，比挑怪站桩重要。
			//不看血量、不看怪物形态、不看是否贴脸 —— 这是玩家点名要的行为，条件就是「视野内 ≥2 只」。
			if (crowd && crowdCool == 0) {
				if (planAmbush( lvl, hero.pos, foe.pos, -1, CROWD_MARGIN, false )) {
					//【补日志·玩家 2026-10-08】这条起意路径以前一行都不打（DOORHOLD/NARROW 都有 diag，
					//只有它没有），于是「多怪退门到底起没起意」在日志里查不到 —— 本次补上，纯输出。
					HeroAI.diag( "CROWD", hero, "起意退门 门=" + planDoor + " 锚=" + planAnchor
							+ " foe=" + foe.pos + " 我=" + hero.pos + " 可见怪=" + visFoes );
					intent = Intent.CROWD_COVER;
					anchor = planAnchor;
					door = planDoor;
					foeId = foe.id();
					turns = 0;
					still = 0;
					lastPos = hero.pos;
				} else {
					block = "退门：planAmbush 未过（只认关着的门 + 抢位判据，此处 allowBlind=false）";
				}
			}

			// ── 退窄道（玩家点名的亡局复盘：蝇群里英雄站在走廊原地抗伤，应该退进 1 格宽的长道）──
			// 排在退门之后当**兜底**：门是更好的掩体（能制造奇袭），挑得到门就不退廊。
			// 但走廊里本来就没门（planAmbush 只认 Terrain.DOOR，实机那局 422 附近一扇都没有），
			// 所以这条正是亡局场景里唯一能救命的落点。
			// 触发条件按玩家口径：「相邻活怪 ≥2 只，已经被围住」—— 不看视野内数量，看贴脸的。
			if (intent == Intent.NONE && narrowCool == 0) {
				int adjFoes = HeroAI.adjacentFoes( hero, lvl );
				if (adjFoes >= NARROW_FOES && planNarrow( lvl, hero.pos )) {
					HeroAI.diag( "NARROW", hero, "退窄道 锚=" + planAnchor + " 我=" + hero.pos
							+ " 相邻怪=" + adjFoes );
					intent = Intent.NARROW_HOLD;
					anchor = planAnchor;
					door = -1;
					foeId = -1;
					turns = 0;
					still = 0;
					lastPos = hero.pos;
				} else {
					block = "退窄道：" + (adjFoes < NARROW_FOES
							? "相邻怪 " + adjFoes + " < " + NARROW_FOES
							: "planNarrow 未过（附近没有 ≥" + NARROW_MIN_RUN + " 格的 1 格宽长道）");
				}
			}

			if (intent == Intent.NONE) {
				//残血不主动站桩挨打，撤退交给 HeroAI 自己的规则
				if (foe == null || hero.HP * 3 < hero.HT) {
					//【诊断】这条是「整段退出战术层」的闸：血 < 1/3 时守门/退死角/退窄道全不再考虑。
					//观察者模式里残血恰恰最需要掩体，所以它是不是元凶必须能在日志里看见。
					block = foe == null ? "视野内没有可打的怪"
							: "残血闸 HP*3<HT（" + hero.HP + "*3 < " + hero.HT + "）→ 战术层整段退出";
					return null;
				}
				//已经贴脸了就别退，退了也是白挨一下，直接打。
				//例外（玩家 2026-10-07 点名「蛇/蛇王/高闪避单位还是站撸」）：站着对拼根本打不中 ——
				//蛇 defenseSkill=25、前期命中率约 1/4，4 血的怪能拖十几个回合，退一步换一次必中才划算。
				//所以「打不中的怪」允许贴脸起意；margin 也放宽到 CROWD_MARGIN(1)：贴脸时怪到门的距离
				//本来就和英雄到门差不多，再要 ARRIVE_MARGIN(2) 的余量等于永远起不了意（起意不了就一直站撸）。
				//起意后不配合还有 MAX_STILL/MAX_TURNS/冷却兜底。贴脸那一档 planAmbush 根本解不了（见下），
				//它的兜底是「退死角」。
				boolean ambushWanted = HeroAI.needsAmbush( foe, hero );
				//【C2③】退避回身触发扩展（玩家 2026-10-07 批准）：除「高闪避怪打不中」外，
				//被**远程怪**打到掉血时也退 —— 远程怪靠视线吃饭，退进它的死角 = 断它的火，
				//它必须走过来才打得到我，走过来那一拍就是奇袭窗口。
				boolean rangedHurt = hurtLastTurn && MobProfile.isRanged( foe, hero );
				boolean retreatWanted = ambushWanted || rangedHurt;
				boolean adjacentFoe = lvl.adjacent( hero.pos, foe.pos );
				//【诊断】这两个判据是「该不该退」的全部依据，判在**焦点怪**身上。
				dbgAmbushWanted = ambushWanted;
				dbgRanged = MobProfile.isRanged( foe, hero );
				dbgRetreat = retreatWanted;
				if (adjacentFoe && !retreatWanted) {
					//贴脸且判「不用退」→ 战术层当场闭嘴，一路落到规则1 站撸。
					//观察者模式下 foe 是集火焦点（可能不在脸上、也可能不是高闪避那只），
					//所以这一条是「高闪避怪咬人却不退」的头号嫌疑。
					block = "贴脸且 retreatWanted=false（判的是焦点怪 foe=" + foe.pos
							+ "，needsAmbush=" + ambushWanted + " isRanged=" + dbgRanged
							+ "）→ 战术层直接放弃";
					return null;
				}

				// ── 守门伏击 / 【C2②】门框漏斗 ──
				//怪得先发现我，守门才有意义（玩家口径 2026-10-06「检测怪物是否发现玩家」）。
				//关着的门挡掉怪的视野 —— 没发现英雄的怪根本不会朝这边走，对着它守门就是
				//在门外干等满 MAX_TURNS、冷却完再换个门重来，无限循环（用户实测的「总是
				//在门外等待」）。没发现我的怪当它不存在，交给常规规则照常探索/捡东西。
				//⚠这两个判据提成局部变量只是为了日志能读到，**调用次数和原来一模一样** ——
				//coverWanted 内含 nearestBlindCell（一次 BFS，会覆写全局 PathFinder.distance），
				//awareOfHero 是纯 getter。绝不能在 else 里再调一次。
				boolean cwCover = coverWanted( lvl, foe, hero );
				boolean cwAware = awareOfHero( foe );
				if (cwCover && cwAware && holdCool == 0) {
					Integer used = lastDoor.get( foe.id() );
					if (planAmbush( lvl, hero.pos, foe.pos, used == null ? -1 : used,
							retreatWanted ? CROWD_MARGIN : ARRIVE_MARGIN, retreatWanted )) {
						boolean funnel = MobProfile.isRanged( foe, hero );
						HeroAI.diag( "DOORHOLD", hero, (funnel ? "门框漏斗" : "起意伏击") + " 门=" + planDoor
								+ " 锚=" + planAnchor + " foe=" + foe.pos + " 我=" + hero.pos + " 上扇门=" + used
								+ (retreatWanted ? " 放宽贴脸+余量" : "") );
						intent = funnel ? Intent.FUNNEL_HOLD : Intent.DOOR_HOLD;
						anchor = planAnchor;
						door = planDoor;
						foeId = foe.id();
						turns = 0;
						still = 0;
						lastPos = hero.pos;
					} else {
						block = "守门：planAmbush 未过（抢位余量/来路/这不是它的路）"
								+ " margin=" + (retreatWanted ? CROWD_MARGIN : ARRIVE_MARGIN)
								+ " allowBlind=" + retreatWanted;
					}
				} else {
					block = "守门未尝试：coverWanted=" + cwCover + " aware=" + cwAware
							+ " holdCool=" + holdCool;
				}

				// ── 贴脸的高闪避怪 / 被远程怪咬到：退进它的视线死角 ──
				//planAmbush 的抢位判据（heroToA + margin <= foeToA、锚点只能穿 d 过去）描述的是
				//「英雄已经在门后、怪从另一侧摸过来」。怪**已经贴脸**时 foeToA 只有 1~2，英雄怎么都
				//抢不到「早到」→ 整条伏击对玩家点名的这个场景永远否掉。实测两局日志里
				//「高闪避怪(放宽贴脸+余量)」出现 **0 次**，蛇贴脸时打的还是规则1（原地站撸、挨咬）。
				//玩家口径（2026-10-07）：这种情况就一路后退，退到能躲进它视野盲区的那一格为止。
				//躲进去之后原地等它追进来 —— 它追进来那一拍带的是「上一步」算出的旧视野（Char.act
				//开头才 updateFieldOfView，move 不刷新）→ 看不见我 → Mob.surprisedBy 成立 →
				//防御归零 → 我下拍打它必中。这就是奇袭，只是掩体从「门」换成了「拐角/视线死角」。
				if (intent == Intent.NONE && retreatWanted && holdCool == 0 && (adjacentFoe || hurtLastTurn)) {
					int blind = nearestBlindCell( lvl, hero.pos, foe.pos );
					if (blind != -1) {
						HeroAI.diag( "AMBUSH-BLIND", hero, (adjacentFoe ? "退死角" : "退死角(躲远程)")
								+ " 锚=" + blind + " foe=" + foe.pos + " 我=" + hero.pos
								+ " 血=" + hero.HP + "/" + hero.HT );
						intent = Intent.DOOR_HOLD;
						anchor = blind;
						door = -1;			//door = -1 = 这一趟不看门，只看「怪现在看不见哪一格」
						foeId = foe.id();
						turns = 0;
						still = 0;
						lastPos = hero.pos;
					} else if (adjacentFoe) {
						//一路到 MAX_TRAVEL 都没有死角：开阔地没什么可躲的，老实交给规则1 打。
						HeroAI.diag( "AMBUSH-BLIND", hero, "没死角可退 foe=" + foe.pos + " 我=" + hero.pos );
					}
				}

				// ── 【C2①】贴掩体逼近（玩家 2026-10-07 批准）──
				//英雄没有任何远程手段、怪却是远程的，又找不到掩体可守 → 不能站着对射。
				//用户口径：不撤出房间，贴着掩体一段段绕过去强杀（顶到贴脸那一拍交货，交给规则1）。
				if (intent == Intent.NONE && kiteWanted( hero, foe )) {
					if (kiteCool == 0 && planCoverAdvance( lvl, hero.pos, foe.pos )) {
						HeroAI.diag( "KITE", hero, "贴掩体逼近 锚=" + planAnchor + " foe=" + foe.pos
								+ " 我=" + hero.pos );
						intent = Intent.KITE_RANGED;
						anchor = planAnchor;
						door = -1;
						foeId = foe.id();
						turns = 0;
						still = 0;
						lastPos = hero.pos;
					} else {
						kiteCool = KITE_COOL;		//够不着急掩体：冷却一下，别每拍都跑一遍 BFS
						block = "贴掩体逼近：kiteCool=" + kiteCool
								+ " 或 planCoverAdvance 未过（找不到「怪看不见又更靠近它」的落点）";
					}
				} else if (intent == Intent.NONE) {
					//【诊断】既没退门/窄道，也没起意守门/退死角/贴掩体 —— 把最后一个判据的读数留下，
					//免得 block 停在「未命中任何闸(?)」上什么都看不出来。
					block = "无任何意图：kiteWanted=" + kiteWanted( hero, foe )
							+ "（远程怪且英雄无远程手段才会起意）";
				}
			}
		}

		turns++;
		if (intent == Intent.KITE_RANGED) {
			//【C2①】贴掩体逼近的续期（玩家 2026-10-07 批准）：还是那只远程怪、还没贴脸、没超回合。
			//贴脸 = 交货（顶到格斗距离就放手让规则1 强杀），不贴脸就一直贴着掩体往前顶。
			if (foe == null || !MobProfile.isRanged( foe, hero )
					|| lvl.adjacent( hero.pos, foe.pos ) || turns > KITE_MAX_TURNS) {
				kiteCool = KITE_COOL;
				reset();
				block = "KITE续期结束（换目标/怪贴脸/超 " + KITE_MAX_TURNS + " 回合）";
				return null;
			}
			//到了这一段的落点 → 重新规划下一段（必须比现在更靠近那只怪，所以不会原地打转）
			if (hero.pos == anchor) {
				if (planCoverAdvance( lvl, hero.pos, foe.pos )) {
					anchor = planAnchor;
					block = "KITE到段落点→重规划下一段 锚=" + anchor;
					return new HeroAction.Move( anchor );
				}
				kiteCool = KITE_COOL;		//没有可用的掩体格了 → 直接贴上去强杀，交给规则1
				reset();
				block = "KITE没有下一段落点 → 交回规则1 贴上去强杀";
				return null;
			}
			if (hero.pos == lastPos) still++; else { still = 0; lastPos = hero.pos; }
			if (still > MAX_STILL) {
				kiteCool = KITE_COOL;
				reset();
				block = "KITE卡住 " + still + " 拍没挪窝（MAX_STILL=" + MAX_STILL + "）";
				return null;
			}
			block = "KITE在往落点走 锚=" + anchor;
			return new HeroAction.Move( anchor );
		}
		if (intent == Intent.CROWD_COVER) {
			//退门期间不锁死某一只怪：多怪时「最近的那只」每回合都可能换人，按 foeId 判会当场自我放弃。
			//但也不能只看「现在还能看见两只以上」—— 退到门后视线就被切断了，按可见性判会在
			//英雄刚站好位置的那一刻立刻交货。所以到了锚点之后就守着（出口是「有怪贴脸」）。
			boolean arrived = hero.pos == anchor;
			if ((!arrived && !crowd) || turns > MAX_TURNS) {
				abandonCrowd();
				block = "退门放弃：" + (turns > MAX_TURNS
						? "超 " + MAX_TURNS + " 回合 锚=" + anchor + " 我=" + hero.pos
						: "还没到锚点就没怪了 锚=" + anchor + " 我=" + hero.pos + " 可见怪=" + visFoes);
				return null;
			}
		} else if (intent == Intent.NARROW_HOLD) {
			//和退门同理，不锁某一只：被围时「最近的那只」每回合换人，按 foeId 判会当场自我放弃。
			//续期条件是「还看得见怪」而不是「相邻怪还 ≥2」—— 一退开就不相邻了，
			//拿相邻数当条件会在迈出第一步的当回合就弃守。
			boolean arrived = hero.pos == anchor;
			if ((!arrived && visFoes == 0) || turns > MAX_TURNS) {
				narrowCool = NARROW_COOL;
				reset();
				block = "窄道放弃：" + (turns > MAX_TURNS
						? "超 " + MAX_TURNS + " 回合 锚=" + anchor + " 我=" + hero.pos
						: "还没到锚点视线里就没怪了 锚=" + anchor + " 我=" + hero.pos);
				return null;
			}
		} else {
			//守门伏击：盯「那只怪还活着吗」，不盯「现在还看得见吗」。
			//关着的门本来就挡视线，退到门后看不见追兵是**预期状态**，也正是奇袭的来源。
			//旧版拿可见性当续期条件 —— 英雄刚一站到门后就当场弃守、扭头去捡东西（实测就这么白跑的）。
			Actor a = Actor.findById( foeId );
			Char locked = a instanceof Char ? (Char) a : null;
			//【C2②】远程怪守门（门框漏斗）回合上限收紧到 REMOTE_HOLD_MAX —— 它不进门就是白等
			int cap = (locked != null && MobProfile.isRanged( locked, hero )) ? REMOTE_HOLD_MAX : MAX_TURNS;
			if (locked == null || !locked.isAlive() || turns > cap) {
				abandon();
				block = "守门放弃：" + (locked == null ? "目标找不着了"
						: !locked.isAlive() ? "目标死了"
						: "超 " + cap + " 回合（锚=" + anchor + " 门=" + door + " 我=" + hero.pos + "）");
				return null;
			}
			//怪跟丢了（退回乱逛）= 这次勾引失败，当场放弃，别杵在门口空等满 MAX_TURNS。
			if (!awareOfHero( locked )) {
				HeroAI.diag( "AMBUSH-LOST", hero, "怪跟丢放弃守门 foe=" + foeId + " 门=" + door + " 我=" + hero.pos );
				abandon();
				return null;
			}
			//退死角（door == -1）：每拍看一眼原来那个锚点还躲不躲得住（怪**现在**看不见它吗）。
			//怪一路追一路动，死角跟着挪；它逼近某一侧那格就失效了，这时候换到新的盲区是**有信息**的换。
			//
			//⚠ 但绝不能每拍无脑重选：实测（spectator_blind.log t=72~78）锚点在 442↔252↔301
			//之间乱跳，英雄在两个房间之间来回走 7 拍、一路挨蛇咬，最后照样贴身对拼 —— 纯抖。
			//所以锚点要**粘住**：只要还躲得住就不换；英雄已经站到锚点上时也不换（那一格由
			//下面的「已就位」定夺：怪贴脸就交货，没贴脸就原地等）。
			//算不出新的就当场放弃、交给规则1 打 —— 开阔地没什么可躲的，不能一直退着白挨追。
			if (door == -1 && hero.pos != anchor && (anchor < 0 || sees( lvl, locked.pos, anchor ))) {
				int blind = nearestBlindCell( lvl, hero.pos, locked.pos );
				if (blind == -1) {
					abandon();
					block = "退死角：算不出新的盲区 → 交回规则1（开阔地没什么可躲）";
					return null;
				}
				anchor = blind;
			}
		}

		//已就位：原地等。只要怪还没贴到脸上，就不能放行给常规规则，
		//否则规则1 会直接冲上去，守门白守。
		if (hero.pos == anchor) {
			still = 0;
			lastPos = hero.pos;
			//怪从别的方向绕到脸上来了（门没拦住它）就别再等门了，放手交给规则1 出手。
			//【修·玩家 2026-10-08「战斗中还在睡觉 ZZZ」】判据必须扫**任意一只**相邻可见怪，
			//不能只看 nearestFoe 那一只 —— 观察者模式下 nearestFoe 带「集火粘性」，
			//可能返回远处那只焦点怪，于是近处贴脸咬人的怪压根不被认到，faceToFace 永远 false，
			//英雄就在门口原地"待命"睡着挨打。
			Char face = HeroAI.foeOnFace( hero, lvl );
			boolean faceToFace = face != null;
			holdThisTurn = !faceToFace;
			//退死角这一趟只值一拍（怪撞进盲区就该交货了）。交货后当场散伙，免得后面的规则
			//被「回锚点」拽回去 —— 打起来或者该撤了的时候，那个锚点已经没用了。
			if (faceToFace && door == -1) {
				HeroAI.diag( "AMBUSH-BLIND", hero, "咬钩 怪贴脸 ->" + face.pos + " 我=" + hero.pos
						+ " 血=" + hero.HP + "/" + hero.HT );
				reset();
			}
			//【诊断】注意 anchor == hero.pos 这一档：守门/退门「起意」时锚点就是自己脚下的话，
			//这里每一拍都走这一支 —— 表现出来就是「战术层起作用了，但英雄一步没动」（原地站撸）。
			block = faceToFace
					? "已就位·交货（" + intent + " 锚=" + anchor + " 门=" + door + " 脸上=" + face.pos + "）"
					: "已就位·待命（" + intent + " 锚=" + anchor + " 门=" + door + "，怪还没进门）";
			return null;
		}

		//还在往锚点走：卡住了就放弃
		if (hero.pos == lastPos) still++; else { still = 0; lastPos = hero.pos; }
		if (still > MAX_STILL) {
			if (intent == Intent.CROWD_COVER) {
				abandonCrowd();
			} else if (intent == Intent.NARROW_HOLD) {
				narrowCool = NARROW_COOL;
				reset();
			} else {
				abandon();
			}
			block = "往锚点走卡住 " + still + " 拍没挪窝（MAX_STILL=" + MAX_STILL + "）→ 放弃 锚=" + anchor;
			return null;
		}

		block = "往锚点走 " + hero.pos + "→" + anchor + "（" + intent + " door=" + door + "）";
		return new HeroAction.Move( anchor );
	}

	/** 本回合是否应该原地等待（守门就位、怪还没进门）。true 时 HeroAI 不得执行常规规则。 */
	public static boolean holding( Hero hero ) {
		return holdThisTurn && intent != Intent.NONE;
	}

	/**
	 * 本回合战术层的一行快照 —— **只输出，一个决策都不改**（走 HeroAI.diag，tag=TACTIC，
	 * 和别处一样受 SpectatorMode.debugLog 那道闸）。
	 *
	 * 为什么要有它：玩家 2026-10-08 报「AI 面对高闪避单位还是不找门」，那一局 208 个回合的日志里
	 * DOORHOLD / NARROW / AMBUSH-BLIND / KITE 一行都没有；光看 PICK 的 why=规则1 只能知道
	 * 「最后落到规则1」，分不出战术层是**没起意**、**起意被否掉**、还是**起意了却卡在原地**。
	 * 这一行把「闸的输入」和「最后卡在哪（block）」一起摆出来，一眼能定死是哪条：
	 *   · 焦点怪(nearestFoe，观察者模式下带集火粘性) vs 脸上(foeOnFace，真贴脸那只)
	 *     —— 两个不一致就说明「该不该退」判在了错的那只怪身上；
	 *   · retreat / needsAmbush / isRanged —— 「该不该退」的全部依据；
	 *   · 四个冷却 + 可见怪/相邻怪 + 血量 —— 其余各闸的读数。
	 *
	 * ⚠「焦点怪/脸上/retreat」那几项只在「还没起意」那条路径里刷新：intent≠NONE 时它们显示的是
	 * 起意那一拍的旧值，别当成实时值读（那种情况下要看 block 里的「已就位」「往锚点走」）。
	 */
	private static void diagTurn( Hero hero, HeroAction a ) {
		if (Dungeon.level == null || hero == null) return;
		HeroAI.diag( "TACTIC", hero,
				"intent=" + intent + " act=" + (a == null ? "null" : a.getClass().getSimpleName())
				+ " hold=" + holdThisTurn + " 锚=" + anchor + " 门=" + door + " 我=" + hero.pos
				+ " turns=" + turns + " still=" + still
				+ " | 焦点怪=" + dbgFoePos + "(id" + dbgFoeId + ") 脸上=" + dbgFacePos
				+ " 焦点相邻=" + dbgAdjacent
				+ " | retreat=" + dbgRetreat + " needsAmbush=" + dbgAmbushWanted
				+ " isRanged=" + dbgRanged + " 上拍挨打=" + hurtLastTurn
				+ " | 可见怪=" + dbgVisFoes + "(闸" + CROWD_FOES + ") 相邻怪=" + dbgAdjFoes + "(闸" + NARROW_FOES + ")"
				+ " cool[crowd" + crowdCool + ",hold" + holdCool + ",narrow" + narrowCool + ",kite" + kiteCool + "]"
				+ " 血=" + hero.HP + "/" + hero.HT
				+ " | block=" + block );
	}

	// ───────────────────────────── 内部 ─────────────────────────────

	/** 放弃当前伏击：记下这扇门对这怪用掉了（下次换个门），冷却一会儿再起意。 */
	private static void abandon() {
		if (foeId != -1 && door != -1) lastDoor.put( foeId, door );
		holdCool = HOLD_COOL;
		reset();
	}

	/**
	 * 放弃多怪退门，并冷却一段时间。
	 *
	 * 不能像守门那样记账：触发条件是「有两只以上」，记一只另一只照样触发，
	 * 会变成「放弃 → 下回合立刻重新起意 → 再放弃」的抖。冷却直接压住整条意图。
	 */
	private static void abandonCrowd() {
		crowdCool = CROWD_COOL;
		reset();
	}

	private static void reset() {
		intent = Intent.NONE;
		anchor = -1;
		door = -1;
		foeId = -1;
		turns = 0;
		still = 0;
		lastPos = -1;
		holdThisTurn = false;
	}

	/**
	 * 这只怪有没有发现英雄 —— 玩家口径（2026-10-06）点名的「检测怪物是否发现玩家」。
	 *
	 * 判据用两个 public 出口，不动 Mob.java：
	 *   · {@code state == mob.HUNTING}：怪已经发现过我，正朝我（或我最后一个已知位置）走过来。
	 *     原版里怪只在 {@code Wandering.noticeEnemy()} 里从 WANDERING 跳进 HUNTING，
	 *     而那一步的前置是**英雄在它自己的视野里**。
	 *   · {@code enemyTarget() == Dungeon.hero}：它追的是我。HUNTING 里怪也可能是在
	 *     追别的角色（盟友/召唤物），那种守门同样没意义。
	 * 注意 HUNTING 是**实例**字段（各怪可覆盖，如 ChargingGiantSlime），所以必须
	 * {@code mob.state == mob.HUNTING}，不能写成静态比较。
	 */
	private static boolean awareOfHero( Char foe ) {
		if ( !(foe instanceof Mob) ) return false;
		Mob m = (Mob)foe;
		return m.state == m.HUNTING && m.enemyTarget() == Dungeon.hero;
	}

	/**
	 * 有没有怪站到 door 这一格上 —— 「进门」的判定就是这么一格。
	 * 返回那只怪的 id，没有返回 -1。要看得见才算（看不见的怪本来也打不着）。
	 */
	private static int foeOnDoor( Hero hero, Level lvl, int door ) {
		if (door < 0 || door >= lvl.length() || !lvl.heroFOV[door]) return -1;
		for (Char ch : Actor.chars()) {
			if (ch == null || !ch.isAlive() || ch.pos != door) continue;
			if (!HeroAI.isFoe( ch )) continue;
			return ch.id();
		}
		return -1;
	}

	/**
	 * 挑一扇「怪要穿过它才能碰到英雄」的关门，把英雄该站的格子写进 planAnchor、
	 * 门格写进 planDoor。skipDoor 传「这只怪最近用过的门」就会跳过它。
	 *
	 * margin = 英雄必须比怪早到几回合（伏击要 2，多怪退门要 1）。
	 * allowBlind = 除了关着的门，还允许「拐角/视线死角」当掩体（玩家 2026-10-07 口径）。
	 * 代价是每个敌人两次 BFS，最多十来只怪，够便宜。
	 * 返回是否挑到了。
	 */
	private static boolean planAmbush( Level lvl, int heroPos, int foePos, int skipDoor, int margin, boolean allowBlind ) {
		planAnchor = -1;
		planDoor = -1;
		if (heroPos < 0 || foePos < 0) return false;

		PathFinder.buildDistanceMap( heroPos, lvl.passable );
		int[] fromHero = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( foePos, lvl.passable );
		int[] fromFoe = PathFinder.distance.clone();

		int bestScore = Integer.MAX_VALUE;
		for (int d = 0; d < lvl.length(); d++) {
			if (d == skipDoor) continue;				//这扇门对这只怪已经用过了
			//d 是「怪来找英雄必须踩过去」的那一格，也是要挡住怪视线的那一格。
			//默认只认关着的门：开着的门不挡视线，伏击不成立。
			//放宽后（allowBlind）非门格也能当掩体，但判据不是「长得像门」，而是引擎本体
			//（blindApproach）—— 关着的门恰好满足它，于是门那套老行为一字不变。
			//为什么需要放宽：开阔房间常常一扇门都没有，只认门等于那类地形永远退无可退、
			//只能贴脸站撸，正是玩家点名的「遇到蛇/高闪避单位还是站撸」。
			boolean shutDoor = HeroAI.doorState( lvl, d ) == HeroAI.DOOR_SHUT;
			if (!shutDoor && !allowBlind) continue;
			int foeToDoor = fromFoe[d];
			if (foeToDoor == Integer.MAX_VALUE) continue;
			for (int n : PathFinder.NEIGHBOURS8) {
				int a = d + n;
				if (a < 0 || a >= lvl.length() || !lvl.passable[a]) continue;
				if (HeroAI.wrapsRow( lvl, d, a )) continue;	//列边界上的 ±1 会绕到相邻行
				int foeToA = fromFoe[a];
				int heroToA = fromHero[a];
				if (foeToA == Integer.MAX_VALUE || heroToA == Integer.MAX_VALUE) continue;
				//路线判定：怪走到 a 必须先踩上门 d —— 门确实在这只怪来找英雄的路上
				if (foeToA != foeToDoor + 1) continue;
				//── 门后判定（玩家 2026-10-07 点名「站错侧」的根因）──
				//上面那条只证明了「门在怪的路上」，**没证明英雄是从门的这一侧过来的**。
				//缺了这条，英雄若是站在怪那半边，就得先穿门格才能走到锚点 —— 路上那一回合
				//正好停在门格上（实测的「站门格上」），而且门被自己踩开，掩体当场作废。
				//补上对称的另一半：怪比门远一步，英雄必须比门**近**一步 —— 这才叫「门在中间、我在门后」。
				//fromHero[d] 恒 <= heroToA+1（a 就贴着门），所以 != 就只有「英雄要穿过门」这一种情形。
				if (heroToA + 1 != fromHero[d]) continue;
				if (HeroAI.doorCell( lvl, a )) continue;		//门格不是站位
				if (a != heroPos && Actor.findChar( a ) != null) continue;	//玩家口径：门后必须没单位
				if (heroToA > MAX_TRAVEL) continue;
				//抢位判定：英雄要早到，还得多留 margin 回合把姿势摆好
				if (heroToA + margin > foeToA) continue;
				//掩体判定（最贵的一条，所以放在所有便宜判据之后）：非门格必须真的是视线死角。
				//不是死角的话怪一拐过来就看见英雄 —— 没有奇袭，白退一趟还白挨一下。
				if (!shutDoor && !blindApproach( lvl, d, a, fromFoe )) continue;
				//优先「马上就要开打的门」，同分取英雄更近的
				int score = foeToA * 4 + heroToA;
				if (score < bestScore) {
					bestScore = score;
					planAnchor = a;
					planDoor = d;
				}
			}
		}
		return planAnchor != -1;
	}

	/** sees() 复用的缓冲：AI 单线程跑在游戏回合里，每格 new 一个数组纯属浪费。 */
	private static boolean[] seeBuf;

	/**
	 * 「怪从它来的那一格走到 d，看不见锚点 a」—— 奇袭能不能成立的引擎判据。
	 *
	 * Mob.surprisedBy() 读的就是怪自己那份视野，而那份视野是它**上一步站着的那格**算出来的
	 * （Char.act 开头 updateFieldOfView）。所以判据必须落在来路 f 上：怪站在 f 看不见 a，
	 * 它才会踩上 d 之后才「原来在这儿」。关着的门本来就是这条判据的一个特例
	 * （门格 losBlocking=true）—— 门那条路径一个字没动。
	 *
	 * 每条来路都得看不见：只要有一条看得见，怪就可能从那头摸过来，伏击作废。
	 * 至少要有有一条来路（否则 d 压根不是这只怪的路）。贴着锚点的来路不算 —— 贴脸必然看得见。
	 */
	private static boolean blindApproach( Level lvl, int d, int a, int[] fromFoe ) {
		boolean any = false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int f = d + n;
			if (f < 0 || f >= lvl.length() || !lvl.passable[f]) continue;
			if (HeroAI.wrapsRow( lvl, d, f )) continue;
			if (fromFoe[f] != fromFoe[d] - 1) continue;	//不是这只怪的来路
			if (lvl.adjacent( f, a )) continue;			//贴着锚点，必然看得见，不当来路看
			any = true;
			if (sees( lvl, f, a )) return false;		//这条来路看得见 → 不成
		}
		return any;
	}

	/**
	 * 引擎口径的「站在 from 看得见 to 吗」。
	 * 直接调 ShadowCaster —— Level.updateFieldOfView 给怪算视野用的就是它，所以这里的答案
	 * 和 Mob.surprisedBy 里那个 !fieldOfView[hero.pos] 是同源的，不是另造一套近似。
	 *
	 * ponytail: 视距写死 8（Char.viewDistance 默认值）。全工程只有 GnollGeomancer(12) 和
	 * Bee(4) 例外，而这条路径本来就只服务高闪避怪（蛇/蜂群都是 8），不值得为它多穿一个参数。
	 * 烟/草这类临时遮挡也不认（用的基础 losBlocking），最坏结果是白守一趟，有 MAX_TURNS/冷却兜底。
	 */
	private static boolean sees( Level lvl, int from, int to ) {
		if (seeBuf == null || seeBuf.length != lvl.length()) seeBuf = new boolean[lvl.length()];
		java.util.Arrays.fill( seeBuf, false );
		ShadowCaster.castShadow( from % lvl.width(), from / lvl.width(), lvl.width(),
				seeBuf, lvl.losBlocking, 8 );
		return seeBuf[to];
	}

	/**
	 * 「英雄该退到哪一格去躲这只怪」—— 贴脸退死角伏击的落点（玩家口径 2026-10-07）。
	 *
	 * 从英雄脚下按步数向外找，第一个（最近的）满足条件的格子就是要退到的锚点。
	 * 英雄自己那格（步数 0）也算数：要是它已经看不见我，就原地钉住别乱动。
	 * 一路到 MAX_TRAVEL 都找不到 → 返回 -1，调用方当场放弃、交给规则1 打。
	 *
	 * 判据 sees() 和奇袭同源（Level.updateFieldOfView 给怪算视野用的就是它），所以
	 * 「我看不见你」在这里等价于「你那份 fieldOfView 里没有我」→ Mob.surprisedBy 成立。
	 * 只认「怪现在站的那格」看得见看不见：它动一步就重算一次（见 picks 里的重规划），
	 * 简单又便宜；拿「它将要走的格」去猜反而要再套一层预测。
	 */
	private static int nearestBlindCell( Level lvl, int heroPos, int foePos ) {
		if (heroPos < 0 || foePos < 0) return -1;
		PathFinder.buildDistanceMap( heroPos, lvl.passable );
		int[] d = PathFinder.distance.clone();
		for (int step = 0; step <= MAX_TRAVEL; step++) {
			for (int c = 0; c < lvl.length(); c++) {
				if (d[c] != step) continue;
				if (c != heroPos) {
					if (!lvl.passable[c]) continue;
					if (HeroAI.doorCell( lvl, c )) continue;	//别站在门格上——踩上去就把掩体开了
					if (Actor.findChar( c ) != null) continue;
					if (adjacentOtherFoe( lvl, c, foePos )) continue;	//别退进第二只怪的怀里
				}
				if (!sees( lvl, foePos, c )) return c;
			}
		}
		return -1;
	}

	/** c 这一格旁边（8 邻）有没有**别的**活怪 —— 退死角时不能退成被夹击。 */
	private static boolean adjacentOtherFoe( Level lvl, int c, int foePos ) {
		for (Char ch : Actor.chars()) {
			if (ch == null || !ch.isAlive() || ch.pos == foePos) continue;
			if (!HeroAI.isFoe( ch )) continue;
			if (lvl.adjacent( c, ch.pos )) return true;
		}
		return false;
	}

	/**
	 * 这只怪值不值得「守门」。
	 *  · 近战怪：MobProfile.wantsCover 直接放行（老行为一字不变）。
	 *  · 【C2②】远程怪（门框漏斗，玩家 2026-10-07 批准）：只要英雄附近有「关门/视线死角」可退就让守。
	 *    门挡视线，远程怪看不见英雄就只能走进来，进门那一拍照旧是奇袭窗口；
	 *    开阔地没有掩体可退时否掉，改由贴掩体逼近（KITE_RANGED）处理。
	 */
	private static boolean coverWanted( Level lvl, Char foe, Hero hero ) {
		if (!MobProfile.wantsCover( foe, hero )) {
			return nearestBlindCell( lvl, hero.pos, foe.pos ) != -1;
		}
		return true;
	}

	/**
	 * 【C2①】该不该「贴掩体逼近」：怪是远程的、英雄却没有任何远程手段（没投掷物、没可用法杖）。
	 * 这种局面站着对射必输，得贴着掩体一段段顶过去把它逼进格斗距离。
	 * 英雄有远程手段时不介入（交给规则 1.2 用投掷物/法杖对射）。
	 */
	private static boolean kiteWanted( Hero hero, Char foe ) {
		if (foe == null) return false;
		if (!MobProfile.isRanged( foe, hero )) return false;
		return !HeroAI.heroHasRanged( hero );
	}

	/**
	 * 【C2①】贴掩体逼近的一段落点：挑一格「怪现在看不见、且比英雄现在更靠近那只怪」的格子。
	 * 用户口径（2026-10-07）：无远程手段时不撤出房间，贴着掩体绕过去强杀。
	 * 返回是否挑到了；落点写进 planAnchor。
	 *
	 * 硬条件（缺一不可）：
	 *   · 比现在更靠近那只怪（fromFoe 严格更小）—— 否则会在原地打转，或者被「同分格」反复选；
	 *   · 一段不过 COVER_TRAVEL 步，避免一口气绕开阔地；
	 *   · 落点怪看不见（sees 判据同奇袭）—— 这就是「掩体」的定义；
	 *   · 落点不是门格、没人站着、不是第二只怪的怀里、英雄看得见（不往黑区钻）。
	 * 打分优先顶得更近（fromFoe 权重高），同分取更好走的。
	 */
	private static boolean planCoverAdvance( Level lvl, int heroPos, int foePos ) {
		planAnchor = -1;
		if (heroPos < 0 || foePos < 0) return false;

		PathFinder.buildDistanceMap( foePos, lvl.passable );
		int[] fromFoe = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( heroPos, lvl.passable );
		int[] fromHero = PathFinder.distance.clone();

		int now = fromFoe[heroPos];
		if (now == Integer.MAX_VALUE) return false;		//够不着那只怪（隔着墙/不同区域），别折腾

		int bestScore = Integer.MAX_VALUE;
		for (int c = 0; c < lvl.length(); c++) {
			if (c == heroPos) continue;
			int f = fromFoe[c];
			int h = fromHero[c];
			if (f == Integer.MAX_VALUE || h == Integer.MAX_VALUE || h > COVER_TRAVEL) continue;
			if (f >= now) continue;						//必须比现在更靠近那只怪
			if (!lvl.heroFOV[c]) continue;				//看不见的格不往黑区钻
			if (Actor.findChar( c ) != null) continue;
			if (HeroAI.doorCell( lvl, c )) continue;		//门格不是站位
			if (adjacentOtherFoe( lvl, c, foePos )) continue;
			if (sees( lvl, foePos, c )) continue;		//怪看得见 = 暴露直线，不算掩体
			int score = f * 4 + h;
			if (score < bestScore) { bestScore = score; planAnchor = c; }
		}
		return planAnchor != -1;
	}

	/**
	 * 【C5】给 BOSS 战复用【C2①】的掩体逼近：返回下一个掩体落点，没有可用的返回 -1。
	 * 远程 BOSS 退到 ≥3 格没有意义（它在射程里照样打你），得贴掩体压上去。
	 */
	static int coverAdvanceCell( Hero hero, Level lvl, int foePos ) {
		if (!planCoverAdvance( lvl, hero.pos, foePos )) return -1;
		return planAnchor;
	}

	/**
	 * 挑一格「1 格宽的直线长道」让英雄退进去，把被围的死局摊成 1v1。
	 * 落点写进 planAnchor（沿用同一个字段，省一个成员）。
	 *
	 * 玩家口径（严格）：「连续 ≥3 格的直线段，每格恰好 2 个反向可通行邻居」，
	 * 退到该段里**离英雄最近**的一格。距离上限 NARROW_TRAVEL。
	 * 返回是否挑到了。
	 *
	 * 为什么门那套（planAmbush）不能直接拿来用：它只认 Terrain.DOOR，
	 * 亡局那局英雄周围一扇门都没有 → 一个候选都挑不出来 → 掉回规则1 贴脸对打。
	 * 走廊没有门，但走廊本身就是掩体 —— 这就是这条要补的洞。
	 */
	private static boolean planNarrow( Level lvl, int heroPos ) {
		planAnchor = -1;
		if (heroPos < 0) return false;

		PathFinder.buildDistanceMap( heroPos, lvl.passable );
		int[] fromHero = PathFinder.distance.clone();

		int best = Integer.MAX_VALUE;
		for (int c = 0; c < lvl.length(); c++) {
			int d = fromHero[c];
			//d == 0（脚下这格）不算候选：英雄已经站在窄道里的话，留在原地就是最优解，
			//由调用方落回常规规则/被围还手处理，别在这里自旋着找一个「比 0 更近」的格子。
			if (d == Integer.MAX_VALUE || d == 0 || d > NARROW_TRAVEL) continue;
			if (!lvl.heroFOV[c]) continue;			//看不见的格子不进 —— 免得往黑区里退
			if (Actor.findChar( c ) != null) continue;	//有东西站着，抢不过去
			if (HeroAI.doorCell( lvl, c )) continue;	//门格不是站位（玩家 2026-10-07）
			if (!isNarrow( lvl, c )) continue;
			if (runLength( lvl, c ) < NARROW_MIN_RUN ) continue;
			if (d < best) { best = d; planAnchor = c; }
		}
		return planAnchor != -1;
	}

	/**
	 * 这一格是不是「1 格宽走廊的一格」：4 邻里有**恰好 2 个**可通行，且方向相反。
	 * 只用 NEIGHBOURS4 —— 带上斜角的话，走廊里的格子会有 4 个邻居，判定永远不成立。
	 */
	private static boolean isNarrow( Level lvl, int c ) {
		if (c < 0 || c >= lvl.length() || !lvl.passable[c]) return false;
		int w = lvl.width();
		int horiz = 0, vert = 0;
		//列边界上的 ±1 是数组下标偏移，会绕到相邻行的另一头 —— 必须按列号挡掉
		if (c % w > 0 && lvl.passable[c - 1]) horiz++;
		if (c % w < w - 1 && lvl.passable[c + 1]) horiz++;
		if (c - w >= 0 && lvl.passable[c - w]) vert++;
		if (c + w < lvl.length() && lvl.passable[c + w]) vert++;
		return (horiz == 2 && vert == 0) || (vert == 2 && horiz == 0);
	}

	/** c 所在的这条直线段一共几格（含 c 自己）。c 必须已经过 isNarrow。 */
	private static int runLength( Level lvl, int c ) {
		int w = lvl.width();
		int row = c / w;
		boolean horiz = (c % w > 0 && lvl.passable[c - 1]) || (c % w < w - 1 && lvl.passable[c + 1]);
		int n = 1;
		if (horiz) {
			for (int p = c - 1; p >= 0 && p / w == row && isNarrow( lvl, p ); p--) n++;
			for (int p = c + 1; p < lvl.length() && p / w == row && isNarrow( lvl, p ); p++) n++;
		} else {
			for (int p = c - w; p >= 0 && isNarrow( lvl, p ); p -= w) n++;
			for (int p = c + w; p < lvl.length() && isNarrow( lvl, p ); p += w) n++;
		}
		return n;
	}
}
