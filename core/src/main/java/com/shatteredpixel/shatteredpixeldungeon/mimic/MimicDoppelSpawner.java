/*
 * 拟态怪：关卡生成调度。
 * 调用点：Level.create() 收尾（此时 Dungeon.level 尚未赋值、GameScene 尚未创建，
 *         故一律使用传入的 level 参数，落物用 level.drop() 且不触碰 heap.sprite）。
 *
 * 刷新口径（用户确认）：
 *   - 全局上限 = Dungeon.mimicDoppelQuota（新局按种子随机 0~2），已放置数 = Dungeon.mimicDoppelPlaced；
 *   - 每个合格层独立 6% 判定，命中且未超配额才放置 1 只（每层至多 1 只）；
 *   - 合格层 = 非 BOSS 层、非支线层、主分支（branch==0）、非观察者模式；
 *   - 伪装类型 5 等权：草丛 / 武器 / 防具 / 药水 / 卷轴。
 */

package com.shatteredpixel.shatteredpixeldungeon.mimic;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FlameTransitionLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastShopLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SiegeEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class MimicDoppelSpawner {

	private MimicDoppelSpawner() {
	}

	/** 每个合格层的出现概率 */
	private static final float SPAWN_CHANCE = 0.06f;
	/** 落点随机尝试次数 */
	private static final int PLACE_TRIES = 200;

	/** 绝命精英挑战：楼梯伪装独立出现概率（每合格层，独立随机流，不占拟态怪配额）。 */
	private static final float STAIR_SPAWN_CHANCE = 0.08f;
	/** 楼梯伪装独立随机流偏移：与地形/掉落/常规拟态怪判定错开。 */
	private static final long STAIR_SEED_OFFSET = 0x57A1B2L;

	/** 关卡生成收尾调用：判定合格层 + 配额 + 6% → 放置 1 只拟态怪（5 种伪装等权）。 */
	public static void trySpawn(Level level) {
		if (level == null) return;
		if (SpectatorMode.active) return;
		//地牢之弈：棋盘上不刷拟态怪（2026-10-29）。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return;
		if (Dungeon.branch != 0) return;
		if (Dungeon.bossLevel()) return;
		if (isSideLevel(level)) return;

		//绝命精英挑战：先独立判定一次楼梯伪装（不占全局配额；即使 6% 未命中也可出现）
		trySpawnStairForm(level);

		if (Dungeon.mimicDoppelPlaced >= Dungeon.mimicDoppelQuota) return;
		if (Random.Float() >= SPAWN_CHANCE) return;

		com.watabou.utils.DeviceCompat.log("MimicDoppel",
				"trySpawn 命中 6% depth=" + Dungeon.depth + " level=" + level.getClass().getSimpleName()
						+ " quota=" + Dungeon.mimicDoppelQuota + " placed=" + Dungeon.mimicDoppelPlaced);

		boolean placed;
		switch (Random.Int(5)) {
			case 0:
				placed = placeGrassForm(level);
				break;
			case 1:
				placed = placeItemForm(level, 1);
				break;
			case 2:
				placed = placeItemForm(level, 2);
				break;
			case 3:
				placed = placeItemForm(level, 3);
				break;
			default:
				placed = placeItemForm(level, 4);
				break;
		}

		if (placed) {
			Dungeon.mimicDoppelPlaced++;
		}
		com.watabou.utils.DeviceCompat.log("MimicDoppel",
				"trySpawn 结果 placed=" + placed + " placedCount=" + Dungeon.mimicDoppelPlaced);
	}

	/**
	 * 绝命精英挑战专属：楼梯伪装拟态怪（2026-11-21 玩家口径）。
	 * - 独立于常规 6% 拟态怪刷新与全局配额；
	 * - 只在真实出口之外另选一格普通地板，临时改成 Terrain.EXIT 作为“假楼梯”；
	 * - 用“层种子 + 固定偏移”的独立随机流，同种子同层结果固定，且不扰动既有生成序列。
	 */
	private static void trySpawnStairForm(Level level) {
		if (!Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)) return;
		if (!(level instanceof RegularLevel)) return;
		int exit = level.exit();
		if (exit <= 0 || exit >= level.length()) return;

		Random.pushGenerator(Dungeon.seedForDepth(Dungeon.depth, Dungeon.branch) + STAIR_SEED_OFFSET);
		try {
			if (Random.Float() >= STAIR_SPAWN_CHANCE) return;

			int cell = findFakeStairCell((RegularLevel) level, exit);
			if (cell < 0) {
				com.watabou.utils.DeviceCompat.log("MimicDoppel",
						"trySpawnStairForm 命中但无合法假楼梯落点 depth=" + Dungeon.depth);
				return;
			}

			MimicDoppel m = MimicDoppel.createStairForm(Dungeon.depth, level, cell);
			level.mobs.add(m);
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"trySpawnStairForm 放置 depth=" + Dungeon.depth + " cell=" + cell + " exit=" + exit);
		} finally {
			Random.popGenerator();
		}
	}

	/**
	 * 选假楼梯落点：优先出口房内，其次任意标准房。
	 * 必须满足：普通地板、可通行、开阔、远离真实入口/出口、无单位/物品/陷阱/植物、非锁房。
	 */
	private static int findFakeStairCell(RegularLevel level, int exit) {
		ArrayList<Integer> candidates = new ArrayList<>();
		Room exitRoom = level.room(exit);
		collectFakeStairCandidates(level, exitRoom, exit, candidates);

		if (candidates.isEmpty()) {
			for (int cell = 0; cell < level.length(); cell++) {
				if (!(level.room(cell) instanceof StandardRoom)) continue;
				if (isFakeStairCandidate(level, cell, exit)) candidates.add(cell);
			}
		}

		if (candidates.isEmpty()) return -1;
		return candidates.get(Random.Int(candidates.size()));
	}

	private static void collectFakeStairCandidates(RegularLevel level, Room room, int exit,
												   ArrayList<Integer> out) {
		if (room == null) return;
		for (int y = room.top; y <= room.bottom; y++) {
			for (int x = room.left; x <= room.right; x++) {
				int cell = level.pointToCell(new com.watabou.utils.Point(x, y));
				if (level.room(cell) != room) continue;
				if (isFakeStairCandidate(level, cell, exit)) out.add(cell);
			}
		}
	}

	private static boolean isFakeStairCandidate(RegularLevel level, int cell, int exit) {
		if (cell < 0 || cell >= level.length()) return false;
		if (cell == exit || cell == level.entrance()) return false;
		//绝不覆盖任何既有过渡格（真实出口/入口/支线入口等），否则会把真楼梯变成假楼梯。
		//注意：不能用 level.getTransition(cell)——它内部走 LevelTransition.inside(int)，
		//而该方法读的是 Dungeon.level；关卡生成期 Dungeon.level 为 null，会直接 NPE。
		if (isTransitionCell(level, cell)) return false;
		if (level.distance(cell, exit) < 2) return false;
		if (level.distance(cell, level.entrance()) < 3) return false;

		int terr = level.map[cell];
		if (terr != Terrain.EMPTY && terr != Terrain.GRASS && terr != Terrain.EMPTY_SP) return false;
		if (!level.passable[cell] || level.solid[cell] || !level.openSpace[cell]) return false;

		if (level.findMob(cell) != null) return false;
		if (level.heaps.get(cell) != null) return false;
		if (level.traps.get(cell) != null) return false;
		if (level.plants.containsKey(cell)) return false;
		if (level.isInUnopenedLockedRoom(cell)) return false;

		return level.room(cell) instanceof StandardRoom;
	}

	/** 生成期安全的过渡格判定（不依赖 Dungeon.level）。 */
	private static boolean isTransitionCell(Level level, int cell) {
		int x = cell % level.width();
		int y = cell / level.width();
		for (LevelTransition transition : level.transitions) {
			if (x >= transition.left && x <= transition.right
					&& y >= transition.top && y <= transition.bottom) {
				return true;
			}
		}
		return false;
	}

	/** 支线/特殊层（不刷拟态怪）。常规主题变体（废墟城市/繁花·战火世界）不算支线。 */
	private static boolean isSideLevel(Level level) {
		return level instanceof WarSideLevel
				|| level instanceof WarSideBossLevel
				|| level instanceof VaultLevel
				|| level instanceof MiningLevel
				|| level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel
				|| level instanceof LastShopLevel
				|| level instanceof LastLevel
				|| level instanceof DeadEndLevel
				|| level instanceof SiegeEventLevel
				|| level instanceof FlameTransitionLevel;
	}

	/** 草丛形态：落在随机草丛格（无碰撞体积、不可见，等待被踩踏）。 */
	private static boolean placeGrassForm(Level level) {
		for (int i = 0; i < PLACE_TRIES; i++) {
			int cell = Random.Int(level.length());
			int terr = level.map[cell];
			if (terr != Terrain.HIGH_GRASS && terr != Terrain.GRASS) continue;
			if (!isValidCell(level, cell)) continue;

			MimicDoppel mob = MimicDoppel.createGrassForm(Dungeon.depth, cell);
			level.mobs.add(mob);
			return true;
		}
		return false;
	}

	/** 物品形态：把“包装类”化身物品落在随机空地上（角标为真物品，拾取即收入背包）。 */
	private static boolean placeItemForm(Level level, int type) {
		Item wrapper = createDisguiseItem(type, Dungeon.depth);
		if (wrapper == null) return false;

		int cell = findFreeCell(level);
		if (cell < 0) return false;

		//关卡生成期：Dungeon.level 可能尚未赋值、heap.sprite 为 null → 只能用 level.drop，禁止 .sprite.drop()
		level.drop(wrapper, cell);
		return true;
	}

	/** 生成一件“伪装物品”：type 1=武器 2=防具 3=药水 4=卷轴（外观/数值委托真物品）。 */
	private static Item createDisguiseItem(int type, int depth) {
		switch (type) {
			case 1: {
				MeleeWeapon real = Generator.randomWeapon();
				if (real == null) return null;
				real.level(Random.IntRange(0, 5));
				return MimicWeapon.create(real, depth);
			}
			case 2: {
				Armor real = Generator.randomArmor();
				real.level(Random.IntRange(0, 5));
				return MimicArmor.create(real, depth);
			}
			case 3: {
				Item real = Generator.random(Generator.Category.POTION);
				if (!(real instanceof Potion)) return null;
				return MimicPotion.create((Potion) real, depth);
			}
			default: {
				Item real = Generator.random(Generator.Category.SCROLL);
				if (!(real instanceof Scroll)) return null;
				return MimicScroll.create((Scroll) real, depth);
			}
		}
	}

	/**
	 * 控制台刷怪（编码 46）：按真实设定随机伪装，且**完全可见**。
	 * 草丛 = 在指定格生成伪装怪，并把该格地形补成高草（踩踏触发显型）；
	 * 物品 = 在该格落一件伪装物品（外观/拾取与真物品一致）。
	 */
	public static boolean consoleSpawn(int cell) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;

		int type = Random.Int(5);
		if (type == 0) {
			MimicDoppel m = MimicDoppel.createGrassForm(Dungeon.depth, cell);
			GameScene.add(m);           // 会加入 Dungeon.level.mobs 并创建精灵
			m.applyGrassDisguise();     // 非草丛格即时补成高草，保证“看得见”
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"consoleSpawn 草丛伪装 cell=" + cell
							+ " inMobs=" + Dungeon.level.mobs.contains(m)
							+ " terrain=" + Dungeon.level.map[cell]);
			return true;
		}

		Item wrapper = createDisguiseItem(type, Dungeon.depth);
		if (wrapper == null) return false;
		Dungeon.level.drop(wrapper, cell).sprite.drop(cell);
		com.watabou.utils.DeviceCompat.log("MimicDoppel",
				"consoleSpawn 物品伪装 class=" + wrapper.getClass().getSimpleName() + " cell=" + cell);
		return true;
	}

	private static int findFreeCell(Level level) {
		for (int i = 0; i < PLACE_TRIES; i++) {
			int cell = Random.Int(level.length());
			if (isValidCell(level, cell)) return cell;
		}
		return -1;
	}

	/**
	 * 落点合法性（生成期口径）：
	 * 用实时地图判定（禁用 passable 之外的假设），并排除入口/出口、已有单位/物品堆、未开门锁房。
	 */
	private static boolean isValidCell(Level level, int cell) {
		if (!level.passable[cell] || level.solid[cell]) return false;
		if (cell == level.entrance() || cell == level.exit()) return false;
		if (level.findMob(cell) != null) return false;
		if (level.heaps.get(cell) != null) return false;
		if (level.isInUnopenedLockedRoom(cell)) return false;
		return true;
	}

	/** 显型实体落点（战斗中调用）：英雄相邻空格 → 就近可达 → 脚下。 */
	public static int adjacentFreeCell(Hero hero) {
		if (hero == null || Dungeon.level == null) return -1;

		for (int n : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Dungeon.level.isInUnopenedLockedRoom(c)) continue;
			if (Actor.findBlockingChar(c) != null) continue;
			return c;
		}

		return hero.pos;
	}

	//*************************** 待显型队列（非游戏场景安全显型）***************************

	/**
	 * 待显型队列（2026-10-15）。炼金界面（AlchemyScene）等**非 GameScene** 里触发显型时，
	 * 那里没有 GameScene → 精灵/行动队列都没有（直接 { GameScene.add } 会留下不会动的“幽灵怪”）。
	 * 故此处只登记待显型层号，等回到 GameScene 时由 {@link #flushPendingReveals()}（GameScene.create 调用）
	 * 在英雄相邻空格补生成实体。
	 */
	private static final ArrayList<Integer> pendingRevealDepths = new ArrayList<>();

	/**
	 * 楼梯伪装触发的“安静显型”队列：落到下层后在英雄身旁显型，但不送出现即必中的真实伤害。
	 */
	private static final ArrayList<Integer> pendingQuietRevealDepths = new ArrayList<>();

	/** 登记一次待显型（层号决定拟态怪属性）。 */
	public static void queueReveal( int depth ) {
		pendingRevealDepths.add( depth );
		com.watabou.utils.DeviceCompat.log( "MimicDoppel", "queueReveal depth=" + depth
				+ " pending=" + pendingRevealDepths.size() );
	}

	/** 登记一次楼梯伪装的安静显型。 */
	public static void queueQuietReveal( int depth ) {
		pendingQuietRevealDepths.add( depth );
		com.watabou.utils.DeviceCompat.log( "MimicDoppel", "queueQuietReveal depth=" + depth
				+ " pending=" + pendingQuietRevealDepths.size() );
	}

	/** 新局开始：清空上一局遗留的待显型队列，避免新档第 1 层凭空多出拟态怪。 */
	public static void clearPendingReveals() {
		pendingRevealDepths.clear();
		pendingQuietRevealDepths.clear();
	}

	/**
	 * 炼金釜 / 炼金能量转化 拦截（2026-10-15）：未显型的拟态怪化身直接消费掉 → 立刻显型。
	 * <p>
	 * 崩溃根因：炼金界面（AlchemyScene）是没有 GameScene 的独立场景，而这些化身物品被引擎
	 * 走 identify() 时会“显型”，显型里的 CellEmitter.get() 依赖 GameScene.emitter()，
	 * 此时 scene==null → 取到 null 发射器 → NPE 崩溃。
	 * <p>
	 * 当前场景就是 GameScene 时直接显型；否则登记到待显型队列，由 GameScene.create() 补生成。
	 *
	 * @return true 表示已拦截（调用方不要再把该物品放进釜 / 转化为能量）
	 */
	public static boolean consumeDisguise( Item item ) {
		if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise)) {
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise d =
				(com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise) item;
		if (!d.isUnrevealedMimic()) return false;

		d.mimicPayload().revealed = true;
		Hero hero = Dungeon.hero;
		if (hero != null && hero.belongings != null) {
			item.detachAll( hero.belongings.backpack );
		}

		if (com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene) {
			//已在游戏场景：直接显型（立即入库并在英雄旁入场）
			MimicDoppel m = MimicDoppel.spawnRevealed( d.mimicDepth(), adjacentFreeCell( hero ) );
			if (m != null && hero != null) m.setChase( hero );
		} else {
			//炼金界面等非游戏场景：登记，回游戏场景时由 GameScene.create() 补生成
			queueReveal( d.mimicDepth() );
		}
		com.watabou.utils.DeviceCompat.log( "MimicDoppel",
				"consumeDisguise " + item.getClass().getSimpleName() );
		return true;
	}

	/** 回到 GameScene（create）时统一补显型。 */
	public static void flushPendingReveals() {
		Hero hero = Dungeon.hero;

		if (!pendingQuietRevealDepths.isEmpty()) {
			ArrayList<Integer> quiet = new ArrayList<>( pendingQuietRevealDepths );
			pendingQuietRevealDepths.clear();
			for (int depth : quiet) {
				if (hero == null || !hero.isAlive()) continue;
				int cell = adjacentFreeCell( hero );
				MimicDoppel m = MimicDoppel.spawnRevealedQuiet( depth, cell );
				if (m != null) {
					m.setChase( hero );
				}
				com.watabou.utils.DeviceCompat.log( "MimicDoppel",
						"flushQuietReveal depth=" + depth + " cell=" + cell + " spawned=" + (m != null) );
			}
		}

		if (pendingRevealDepths.isEmpty()) return;
		ArrayList<Integer> queued = new ArrayList<>( pendingRevealDepths );
		pendingRevealDepths.clear();
		for (int depth : queued) {
			int cell = adjacentFreeCell( hero );
			MimicDoppel m = MimicDoppel.spawnRevealed( depth, cell );
			if (m != null && hero != null) {
				m.setChase( hero );
			}
			com.watabou.utils.DeviceCompat.log( "MimicDoppel", "flushPendingReveals depth=" + depth
					+ " cell=" + cell + " spawned=" + (m != null) );
		}
	}

	//*************************** 灵视看破拟态怪（2026-10-15）***************************

	/** 已就“看见了拟态怪”提示过的格子：离开标记集合后会被遗忘，下次重新提示。 */
	private static final java.util.HashSet<Integer> trueSightPrompted = new java.util.HashSet<>();

	/**
	 * 灵视（传奇天赋 TRUE_SIGHT）看破拟态怪：把**所有**伪装形态（草丛 Mob / 地面化身物品）
	 * 所在格打上感叹号标记，并在该格进入英雄视野时提示“你看见了拟态怪！”。
	 * 由 {@link Level#updateFieldOfView} 的英雄分支每回合调用（无天赋时自动收尾清理）。
	 */
	public static void refreshTrueSight() {
		if (Dungeon.level == null || Dungeon.hero == null) return;

		if (!Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.TRUE_SIGHT)) {
			trueSightPrompted.clear();
			return;
		}

		java.util.HashSet<Integer> cur = new java.util.HashSet<>();

		//草丛伪装态：世界里的 Mob（无碰撞、不可见贴图）
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof MimicDoppel && ((MimicDoppel) m).disguised) {
				cur.add( m.pos );
			}
		}

		//物品伪装态：地面上未显型的化身物品
		for (com.shatteredpixel.shatteredpixeldungeon.items.Heap h :
				Dungeon.level.heaps.valueList()) {
			if (h.items == null) continue;
			for (Item it : h.items) {
				if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise) {
					com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicPayload p =
							((com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise) it).mimicPayload();
					if (p != null && !p.revealed) {
						cur.add( h.pos );
					}
					break;
				}
			}
		}

		for (int cell : cur) {
			//感叹号标记（延迟 1 回合 → 每回合由本方法续期，天赋在身就常亮）
			GameScene.targetedCell( cell, 1f );
			if (Dungeon.level.heroFOV[cell] && trueSightPrompted.add( cell )) {
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "你看见了拟态怪！" );
			}
		}

		//离开标记集合的格子：忘掉“已提示”，拟态怪重新进入视野时会再次提示
		trueSightPrompted.retainAll( cur );
	}
}
