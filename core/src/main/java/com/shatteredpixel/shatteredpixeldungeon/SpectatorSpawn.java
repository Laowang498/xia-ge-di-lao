package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.TerrainFeaturesTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Reflection;

/**
 * 惊天大变（观察者防守）—— 玩家的放怪系统。
 *
 * 流程（规格已与玩家确认）：
 *   背包点怪物道具 → 选格 → 校验 → 扣能量 → 那格先亮一个感叹号 → 放怪本身算一回合
 *   （放完 AI 立刻走一步）→ AI 的下一个回合开始时怪物才真正落地。
 *
 * 为什么要延后一回合：直接生成的话，AI 这一回合就能看见并反应，玩家没有「埋点」的手感。
 * 延后一回合也正好对应「先出感叹号，下一回合出现」。
 *
 * 隔离：所有入口都由玩家点玩家背包里的道具触发，而那个背包只有 SpectatorMode.active
 * 时才存在；resolve() 只从 SpectatorMode.consumeTurn()（英雄 AI 分支内）调用。
 * 正常游玩永远走不到这里。
 */
public class SpectatorSpawn {

	private SpectatorSpawn(){}

	/** 正在选放置格。CellSelector 挡玩家操作时只给这个口子放行。 */
	private static boolean targeting = false;

	public static boolean targeting() {
		return targeting;
	}

	private static class Pending {
		Class<? extends Mob> mob;
		Class<? extends Trap> trap;   //非 null = 这次是埋陷阱（别同时赋值两个）
		int cell;
		int depth;      //换层了这次放置就作废
		int bonusHp;    //放怪时额外给的最大生命值（白老鼠 +3 / 能量史莱姆 +6；其余 0）
		int placeCount = 1; //放置数量（蟑螂 = 2）：落地时要不要额外出第二只，见 placeExtra
		Image mark;     //那格的感叹号
		int delay = 1;  //先当一回合感叹号，再下一回合才现身（陷阱是玩家给的 N 回合）
		int total = 1;  //delay 的初值 —— 进度条拿它当分母
		Image barBack;  //部署进度条（只有陷阱有）
		Image barFill;
		boolean seen;   //这期间 AI 看见过这一格吗 —— 陷阱落地时显型/隐形就看它
	}

	private static final java.util.ArrayList<Pending> pending = new java.util.ArrayList<>();

	/**
	 * 「放置数量」的原地补放（玩家设定 2026-10-10，蟑螂特性）：
	 * 落地时 1 格内全是人 → 不硬塞，等 2 个 AI 回合；到点后原地（主怪格）没阻挡物就在原地生成，
	 * 否则放弃。玩家原话：「如果1格都被占了则2回合后如果原地没阻挡物则在原地生成」。
	 */
	private static class Retry {
		Class<? extends Mob> mob;
		int origin;     //主怪落地的那格（原地）
		int depth;
		int bonusHp;
		int turnsLeft;
	}

	private static final java.util.ArrayList<Retry> retries = new java.util.ArrayList<>();

	/** 玩家在背包里点了怪物道具 → 关窗 → 进选格。 */
	public static void begin( SpectatorMonsterItem item ) {
		if (!SpectatorMode.active || item == null) return;

		//解锁与冷却都在这里兜底拦一次 —— 界面上的灰显只是提示，判定以这儿为准。
		if (!item.unlocked()) {
			GLog.w( item.name() + " 要第 " + item.unlockDepth + " 层才能放" );
			return;
		}
		if (item.cooldownLeft() > 0) {
			GLog.w( item.name() + " 冷却中，还要 " + item.cooldownLeft() + " 个回合" );
			return;
		}
		if (SpectatorMode.energy < item.cost) {
			GLog.w( "能量不够：" + item.name() + " 要 " + item.cost
					+ "，现在只有 " + SpectatorMode.energy );
			return;
		}

		targeting = true;
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				targeting = false;
				if (cell == null) return;               //右键 / 取消，什么也不做

				String why = reject( cell );
				if (why != null) {
					GLog.w( why );
					return;
				}

				SpectatorMode.spendEnergy( item.cost );
				queue( cell, item.mob, item.placeTurns, item.bonusHp, item.placeCount );
				item.startCooldown();                   //冷却从放下的这一刻起算
				SpectatorMode.givePermit();             //放怪算一回合：放完 AI 就走
			}

			@Override
			public String prompt() {
				return "选一个放置点（距英雄≥5格 且 英雄看不见）";
			}

			@Override
			public boolean freeTileMode() {
				//不吸附英雄/怪物/物品，按点击位置直接取格 —— 不然贴着怪物的格子根本点不到
				return true;
			}
		});
	}

	/**
	 * 玩家在背包里点了陷阱道具 → 关窗 → 进选格（玩家口径 2026-10-07）。
	 *
	 * 和 begin() 只有三处不同：
	 *   1. 校验换成 rejectTrap —— 陷阱不要求「离英雄 ≥5 格 + 英雄看不见」，
	 *      因为陷阱本来就要埋在 AI 的路上，而且**看见与否**在这里是玩法的一部分（决定显型/隐形），
	 *      判掉视野格等于把「显型陷阱」这条玩法整个删掉。
	 *   2. 感叹号亮 placeTurns 回合才落地。
	 *   3. 落地时显型还是隐形，由「这 N 个回合里 AI 有没有看见那一格」决定。
	 */
	public static void beginTrap( SpectatorTrapItem item ) {
		if (!SpectatorMode.active || item == null) return;

		if (!item.unlocked()) {
			GLog.w( item.name() + " 要第 " + item.unlockDepth + " 层才能放" );
			return;
		}
		if (item.cooldownLeft() > 0) {
			GLog.w( item.name() + " 冷却中，还要 " + item.cooldownLeft() + " 个回合" );
			return;
		}
		if (SpectatorMode.energy < item.cost) {
			GLog.w( "能量不够：" + item.name() + " 要 " + item.cost
					+ "，现在只有 " + SpectatorMode.energy );
			return;
		}

		targeting = true;
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				targeting = false;
				if (cell == null) return;

				//木板（玩家需求 2026-10-31）：它不是陷阱而是 Mob，而且**允许放出口** ——
				//堵住出口正是它最大的用处，所以校验走另一套（见 rejectPlank）。
				boolean plank = item.trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.WoodenPlankTrap.class;

				String why = plank ? rejectPlank( cell ) : rejectTrap( cell );
				if (why != null) {
					GLog.w( why );
					return;
				}

				SpectatorMode.spendEnergy( item.cost );
				if (plank) {
					queuePlank( cell, item.placeTurns );
				} else {
					queueTrap( cell, item.trap, item.placeTurns );
				}
				item.startCooldown();
				SpectatorMode.givePermit();             //埋陷阱也算一回合：埋完 AI 就走
			}

			@Override
			public String prompt() {
				//玩家口径 2026-10-07：这句太长，手机上点不到提示条右端的 X。
				//原因在 GameScene.prompt：Toast 宽度 = 文字宽 + 关闭按钮宽 + 边距，再横向居中放；
				//文字一长整个条子就超过屏幕宽，X 被顶到屏幕外。「先亮 N 回合感叹号」那条信息
				//SpectatorTrapItem.desc() 里本来就有，提示条只留「选哪一格」。
				return item.trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.WoodenPlankTrap.class
						? "选一个木板位置（可以放在出口上）"
						: "选一个埋设点（普通地面）";
			}

			@Override
			public boolean freeTileMode() {
				return true;
			}
		});
	}

	/**
	 * 陷阱的放置校验。比放怪严得多，因为陷阱落地是**永久占格**的：
	 * 它会把这一格的地形改成 TRAP / SECRET_TRAP（引擎自己的做法见 BossAffixFuncs 那段
	 * 「陷阱大师」），改不回原样（触发后只变成 INACTIVE_TRAP）。所以：
	 *
	 *  1. 只认三种「光地板」地形 —— 水/草/荒地/井盖这些被覆盖掉就真没了（水源、草丛着火、
	 *     水里的 blob 全跟着变），门更是整扇消失。这是本方法存在的主要理由。
	 *  2. 出入口/楼梯/层间通道一律不碰 —— 覆盖掉 Terrain.EXIT 这一层就下不去了（死档）。
	 *  3. 已经有陷阱/角色的格子跳过，不覆盖。
	 *
	 * 注意这里**没有**「离英雄 ≥5 格」和「英雄看不见」两条 —— 见 beginTrap 的注释。
	 */
	private static String rejectTrap( int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null || Dungeon.hero == null) return "还没进关卡";
		if (cell < 0 || cell >= lvl.length()) return "放不了这里";
		if (lvl.solid[cell] || !lvl.passable[cell]) return "这一格放不下";
		if (Actor.findChar( cell ) != null) return "这一格已经有角色了";
		if (lvl.traps.get(cell) != null) return "这一格已经有陷阱了";

		int t = lvl.map[cell];
		if (t != Terrain.EMPTY && t != Terrain.EMPTY_SP && t != Terrain.EMPTY_DECO) {
			//门、水、草、井、楼梯都落在这里 —— 报一句玩家看得懂的原因，别只说「放不了」
			if (t == Terrain.DOOR || t == Terrain.OPEN_DOOR) return "门格不能埋陷阱（会把门弄没）";
			return "只能埋在空地上（水/草丛/门/楼梯上不行）";
		}
		if (cell == lvl.entrance || cell == lvl.exit) return "出入口不能埋陷阱";
		for (LevelTransition tr : lvl.transitions) {
			if (tr.cell() == cell) return "楼梯/层间通道不能埋陷阱";
		}
		return null;
	}

	/**
	 * 木板的放置校验（玩家需求 2026-10-31：「该陷阱可放在出口处，会堵住在出口上方」）。
	 *
	 * 比 rejectTrap 松得多，因为木板**不改地形**（它是一个 Mob，不是陷阱）：
	 * 水/草/门/出口这些「覆盖掉就没了」的顾虑全都不存在，放到出口上也只是占格。
	 * 唯一要拦的是「放不下」：墙、已经有角色、已经有陷阱的格子。
	 */
	private static String rejectPlank( int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null || Dungeon.hero == null) return "还没进关卡";
		if (cell < 0 || cell >= lvl.length()) return "放不了这里";
		if (lvl.solid[cell] || !lvl.passable[cell]) return "这一格放不下";
		if (Actor.findChar( cell ) != null) return "这一格已经有角色了";
		if (lvl.traps.get(cell) != null) return "这一格已经有陷阱了";
		return null;
	}

	/** 放置校验。返回 null 表示可以放，否则返回给玩家看的原因。 */
	private static String reject( int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null || Dungeon.hero == null) return "还没进关卡";
		if (cell < 0 || cell >= lvl.length()) return "放不了这里";
		if (lvl.distance( cell, Dungeon.hero.pos ) < 5) return "离英雄太近，至少 5 格";
		if (lvl.heroFOV[cell]) return "英雄正看着这一格";
		//上锁的房间里不能放怪：怪会卡在里面不动（也无从触发），与旧 BUG129「锁房不放怪」一致
		if (lvl.isInUnopenedLockedRoom( cell )) return "上锁的房间里不能放怪";
		if (lvl.solid[cell] || !lvl.passable[cell]) return "这一格放不下";
		if (Actor.findChar( cell ) != null) return "这一格已经有角色了";
		return null;
	}

	private static void queue( int cell, Class<? extends Mob> mob, int placeTurns, int bonusHp, int placeCount ) {
		//成就追踪（2026-10-12）：本局放过怪物 —— 「陷阱大师 / 怪物大师」的"仅用"判定依据
		SpectatorMode.onPlacedMob();
		Pending p = new Pending();
		p.mob   = mob;
		p.cell  = cell;
		p.depth = Dungeon.depth;
		p.bonusHp = Math.max( 0, bonusHp );
		p.placeCount = Math.max( 1, placeCount );
		//放置时间（玩家口径 2026-10-07）：先亮 N 回合感叹号，第 N+1 个 AI 回合才现身；默认 1 = 原行为。
		p.delay = Math.max( 1, placeTurns );
		p.total = p.delay;
		p.mark  = mark( cell );
		if (p.total > 1) bar( cell, p );   //多回合才画部署进度条（与陷阱同一套渲染）

		synchronized (pending) {
			pending.add( p );
		}
	}

	/**
	 * 木板（玩家需求 2026-10-31）：落地的东西是**怪**（{@link com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WoodenPlank}），
	 * 但成就口径算「陷阱」（它挂在陷阱目录里、玩家是用陷阱位放的），所以走 onPlacedTrap 而不是 onPlacedMob。
	 *
	 * 复用放怪那条落地链（resolve → spawn → spawnAt）：它已经处理了 GameScene.add / occupyCell /
	 * playerPlaced 标记，木板不需要任何额外的落地逻辑。
	 */
	private static void queuePlank( int cell, int placeTurns ) {
		SpectatorMode.onPlacedTrap();
		Pending p = new Pending();
		p.mob   = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WoodenPlank.class;
		p.cell  = cell;
		p.depth = Dungeon.depth;
		p.delay = Math.max( 1, placeTurns );
		p.total = p.delay;
		p.mark  = mark( cell );
		bar( cell, p );
		synchronized (pending) {
			pending.add( p );
		}
	}

	/** 埋陷阱：delay = 玩家给的「放置时间」。 */
	private static void queueTrap( int cell, Class<? extends Trap> trap, int placeTurns ) {
		//成就追踪（2026-10-12）：本局放过陷阱 —— 「陷阱大师 / 怪物大师」的"仅用"判定依据
		SpectatorMode.onPlacedTrap();
		Pending p = new Pending();
		p.trap  = trap;
		p.cell  = cell;
		p.depth = Dungeon.depth;
		p.delay = Math.max( 1, placeTurns );
		p.total = p.delay;
		p.mark  = mark( cell );
		bar( cell, p );           //这一格上再压一条部署进度条

		synchronized (pending) {
			pending.add( p );
		}
	}

	/**
	 * 部署进度条（玩家口径 2026-10-07：格子上的横条）——
	 * 深色底 + 金色填充，长度 = 已经过完的回合数 / 总回合数，落地时和感叹号一起消失。
	 * 放在格子最下面 4 行（y+12），正好避开感叹号图标（Icons.ALERT 只有 8x8，贴着格子左上角）。
	 */
	private static void bar( int cell, Pending p ) {
		PointF tl = DungeonTilemap.tileToWorld( cell );

		ColorBlock back = new ColorBlock( 14, 4, 0xB0000000 );   //半透明黑底
		back.camera = null;
		back.x = tl.x + 1;
		back.y = tl.y + 12;
		GameScene.effect( back );

		ColorBlock fill = new ColorBlock( 12, 2, 0xFFD700 );     //金色填充，和感叹号同色
		fill.camera = null;
		fill.x = tl.x + 2;
		fill.y = tl.y + 13;
		fill.scale.x = 0f;                                       //origin 在左上角，往右长
		GameScene.effect( fill );

		p.barBack = back;
		p.barFill = fill;
	}

	/** 进度条只能长、不能往回缩，所以按「过完的回合数」直接算，不做平滑插值。 */
	private static void setProgress( final Pending p ) {
		if (p.barFill == null) return;
		final float w = 12f * (p.total - p.delay) / p.total;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				p.barFill.scale.x = w;
			}
		});
	}

	/** 那格亮一个金色感叹号，并返回它（放怪和放陷阱共用一个）。 */
	private static Image mark( int cell ) {
		//感叹号。和 effects/TargetedCell 一样走 tileToWorld + camera=null（用默认世界相机）。
		Image mark = Icons.get( Icons.ALERT );
		mark.camera = null;
		mark.point( DungeonTilemap.tileToWorld( cell ) );
		mark.hardlight( 0xFFD700 );
		GameScene.effect( mark );
		return mark;
	}

	/**
	 * AI 每开始一个回合调一次（由 SpectatorMode.consumeTurn 转发）。
	 * 跑在 actor 线程上，而 pending 是渲染线程（玩家选格）写进来的，所以两边都加锁。
	 */
	public static void resolve() {
		synchronized (pending) {
			//先扫「放置数量」的补放：等满 2 个 AI 回合后，原地空出来就补生成，否则放弃。
			//放在 pending 循环**之前**是为了让本回合刚记下的那笔从下个回合才开始倒数（正好「2 回合后」）。
			java.util.Iterator<Retry> rit = retries.iterator();
			while (rit.hasNext()) {
				Retry r = rit.next();
				if (r.depth != Dungeon.depth) {     //换层了，这次补放作废
					rit.remove();
					continue;
				}
				if (r.turnsLeft > 0) r.turnsLeft--;
				if (r.turnsLeft > 0) continue;      //还没到点
				rit.remove();

				Level lvl = Dungeon.level;
				if (lvl != null && r.origin >= 0 && r.origin < lvl.length()
						&& !lvl.solid[r.origin] && lvl.passable[r.origin]
						&& Actor.findChar( r.origin ) == null) {
					spawnAt( r.mob, r.origin, r.bonusHp );
				} else {
					com.watabou.utils.DeviceCompat.log( "Spectator",
							"placeCount 补放放弃：原地被占 -> " + r.origin );
				}
			}

			java.util.Iterator<Pending> it = pending.iterator();
			while (it.hasNext()) {
				Pending p = it.next();

				if (p.depth != Dungeon.depth) {     //换层了，这次放置作废
					it.remove();
					drop( p.mark );
					drop( p.barBack );
					drop( p.barFill );
					continue;
				}

				//陷阱的显型/隐形（玩家口径 2026-10-07）：从埋下到落地，只要 AI 有**任何一个回合**
				//看见过这一格，落地就是显型的；全程没看见 → 隐形。所以每个回合（含落地这一下）
				//都采一次视野。放怪不看这个字段，不用管。
				if (Dungeon.level != null && Dungeon.level.heroFOV[p.cell]) p.seen = true;

				if (p.delay > 0) {                  //这一回合还只是感叹号
					p.delay--;
					setProgress( p );               //进度条跟着长
					continue;
				}

				it.remove();
				drop( p.mark );
				drop( p.barBack );
				drop( p.barFill );
				if (p.trap != null) {
					spawnTrap( p );
				} else {
					Mob spawned = spawn( p );
					if (spawned != null && p.placeCount > 1) placeExtra( p, spawned );
				}
			}
		}
		syncGhosts();
	}

	/** 退出模式 / 重开一局时清干净。 */
	public static void clear() {
		synchronized (pending) {
			for (Pending p : pending) {
				drop( p.mark );
				drop( p.barBack );
				drop( p.barFill );
			}
			pending.clear();
			retries.clear();    //待补放的也一并作废
		}
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				for (Ghost g : ghosts.values()) g.img.killAndErase();
				ghosts.clear();
				ghostLevel = null;
				ghostScene = null;
			}
		} );
		targeting = false;
	}

	// ── 玩家自埋陷阱的半透明残影 ────────────────────────────────
	// 玩家口径 2026-10-07：「玩家埋的陷阱全都半透明」—— 包括 AI 没看见的那种（隐形陷阱）。
	// 引擎把陷阱画在瓦片层上，那一层整块共用一个 alpha，做不出单格半透明；所以：
	//   1. TerrainFeaturesTilemap 干脆不画玩家自埋的陷阱（playerLaid）；
	//   2. 这里用同一张图（TerrainFeaturesTilemap.getTrapVisual）画一张 45% 透明的残影，
	//      进 GameScene.traps 层 —— 地面之上、角色之下，和引擎原来画陷阱的位置一样。
	// 残影是按格记的，所以换层（或重开一局）时整批作废。

	private static class Ghost {
		Image img;
		boolean active;   //陷阱被拆/触发后会变黑，图得跟着换一张
		Ghost( Image img, boolean active ) {
			this.img = img;
			this.active = active;
		}
	}

	private static final java.util.LinkedHashMap<Integer, Ghost> ghosts = new java.util.LinkedHashMap<>();
	private static Level ghostLevel;
	/** 残影是挂在**场景**上的（见 ghost() → GameScene.addTrapGhost → scene.traps），所以场景身份也得记账。 */
	private static Scene ghostScene;

	/** AI 每回合扫一遍：该有的残影补上，没了的（拆了/触发/换层/换场景）撤掉。 */
	private static void syncGhosts() {
		final Level lvl = Dungeon.level;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				//不在游戏场景里（读档/换层的过场场景）什么都不做：这时候 GameScene.scene 是 null，
				//addTrapGhost 加不进去，记了账也是假账。等回到 GameScene 再补。
				Scene now = Game.scene();
				if (!(now instanceof GameScene)) return;
				if (lvl == null) {
					ghosts.clear();
					ghostScene = now;
					return;
				}
				//换层 **或换场景** → 旧的那批已经随场景一起没了，整批重画（不 return：同一拍就补上，不留空窗）。
				//⚠️玩家 2026-10-07 报的「切屏后埋的陷阱全部消失」就出在这：场景重建后残影其实是没了的，
				//但 ghostLevel 还是同一个 Level 对象 → 原来那条判断认为「残影都还在」，循环里一张都不补；
				//而 TerrainFeaturesTilemap.getTileVisual 对 playerLaid 一律返回 -1（不画），于是整批看不见
				//（陷阱本身还在，AI 照踩照触发，纯粹是渲染层丢了）。
				if (lvl != ghostLevel || now != ghostScene) {
					ghosts.clear();
					ghostLevel = lvl;
					ghostScene = now;
				}

				java.util.Iterator<java.util.Map.Entry<Integer, Ghost>> it = ghosts.entrySet().iterator();
				while (it.hasNext()) {
					java.util.Map.Entry<Integer, Ghost> e = it.next();
					Trap t = lvl.traps.get( e.getKey() );
					if (t == null || !t.playerLaid) {
						e.getValue().img.killAndErase();
						it.remove();
					}
				}

				for (int cell : lvl.traps.keyArray()) {
					Trap t = lvl.traps.get( cell );
					if (t == null || !t.playerLaid) continue;
					Ghost g = ghosts.get( cell );
					if (g == null) {
						ghosts.put( cell, new Ghost( ghost( cell, t ), t.active ) );
					} else if (g.active != t.active) {
						g.img.killAndErase();
						g.img = ghost( cell, t );
						g.active = t.active;
					}
				}
			}
		} );
	}

	private static Image ghost( int cell, Trap trap ) {
		Image img = TerrainFeaturesTilemap.getTrapVisual( trap );
		if (img != null) {
			img.camera = null;
			img.point( DungeonTilemap.tileToWorld( cell ) );
			img.alpha( 0.45f );
			GameScene.addTrapGhost( img );
		}
		return img;
	}

	/** 主怪落地。return 落地成功的怪（失败 null）。 */
	private static Mob spawn( Pending p ) {
		return spawnAt( p.mob, p.cell, p.bonusHp );
	}

	/** 在某格放一只怪（主怪与「放置数量」的补放共用）。return 落地成功的怪；失败 null。 */
	private static Mob spawnAt( Class<? extends Mob> cls, int cell, int bonusHp ) {
		try {
			Mob mob = cls.getDeclaredConstructor().newInstance();
			mob.pos = cell;
			//放置时附加最大生命（玩家口径 2026-10-08）：白老鼠 +3、能量史莱姆 +6。HT/HP 一起加，
			//且要在 GameScene.add / occupyCell 之前把数值定好（血条、Mob 的 HP 上限都读 HT）。
			if (bonusHp > 0) {
				mob.HT += bonusHp;
				mob.HP += bonusHp;
			}
			//雪原千足虫（2026-10-28 玩家口径）：头 +10 血、每段躯干 +20 血 —— 只对玩家放置的这一只生效
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowCentipede) {
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowCentipede) mob).applyDeployHpBonus();
			}
			//观察者防守·驻守：标记为"玩家放的怪" —— 只有它可被观察者选中/指挥。
			//引擎原生怪的该字段恒 false，正常游玩零变化。
			//木板（2026-10-31）例外：它没有行动能力、也不该出现在「驻守指挥」那套选中逻辑里。
			boolean plank = mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WoodenPlank;
			mob.playerPlaced = !plank;
			//GameScene.add 干完了除占格和状态以外的全部：进 level.mobs、排进 Actor 队列、建精灵
			GameScene.add( mob );
			Dungeon.level.occupyCell( mob );
			//批次三（2026-10-10 玩家口径）：观察者放置的巨人僵尸 ——
			//①不掉巨人之心（noLoot，防喂给 AI 回血道具）；②落地时对当前格敌人造成 12 点物理伤害
			//（不吃护甲减免，同巨人践踏口径；放置期间 AI 踩上该格则落地即受创，无人则无表现）。
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie) {
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie) mob).noLoot = true;
				Char occupant = Actor.findChar( cell );
				if (occupant != null && occupant != mob && occupant.alignment != mob.alignment) {
					try {
						occupant.damage( 12, mob );
						com.watabou.utils.DeviceCompat.log( "Spectator",
								"GIANT ZOMBIE landing blast 12 -> " + occupant.name() + " at " + cell );
					} catch (Throwable t) {
						com.watabou.noosa.Game.reportException( t );
					}
				}
			}
			mob.state = mob.WANDERING;
			//成就「速战速决」奖励（玩家设定 2026-10-12）：解锁后，玩家放置的怪生成时
			//50% 概率获得速度 2 回合（Speed = 移动速度翻倍）。每只独立掷。
			//木板不参与：它拒绝一切 Buff（BuildingUnit.add 恒 false），硬挂只会在
			//Buff.affect 拿回一个 target 已置空的实例后继续 spend → 空指针。
			if (!plank
					&& com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isSpeedyVictoryUnlocked()
					&& com.watabou.utils.Random.Float() < 0.5f) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
						mob, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class, 2f );
				com.watabou.utils.DeviceCompat.log( "Spectator",
						"SPEEDY bonus: " + mob.name() + " +Speed 2" );
			}
			GLog.i( mob.name() + " 已现身"
					+ (bonusHp > 0 ? "（最大生命 +" + bonusHp + "）" : "") );
			return mob;
		} catch (Exception e) {
			com.watabou.utils.DeviceCompat.log( "Spectator", "spawn failed: " + e );
			return null;
		}
	}

	/**
	 * 放置数量 > 1（玩家设定 2026-10-10，蟑螂特性「放置数量」）：
	 * 主怪落地时，在它 1 格内（八方向）找一个能站、没人占的空格再放一只相同的怪。
	 * 1 格内全被占 → 不硬塞，记一笔补放：2 个 AI 回合后原地（主怪格）没有阻挡物就原地生成，
	 * 否则放弃（玩家原话：如果1格都被占了则2回合后如果原地没阻挡物则在原地生成）。
	 */
	private static void placeExtra( Pending p, Mob origin ) {
		int cell = freeNeighbour( origin.pos );
		if (cell >= 0) {
			spawnAt( p.mob, cell, p.bonusHp );
			return;
		}
		Retry r = new Retry();
		r.mob = p.mob;
		r.origin = origin.pos;
		r.depth = p.depth;
		r.bonusHp = p.bonusHp;
		r.turnsLeft = 2;    //resolve 先扫补放再扫 pending，所以本回合刚记的这笔下回合才开始倒数
		synchronized (pending) {
			retries.add( r );
		}
	}

	/** 主怪 1 格内的空格（八方向、能站、没角色）。没有返回 -1。 */
	private static int freeNeighbour( int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null) return -1;
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = cell + off;
			if (c < 0 || c >= lvl.length()) continue;
			//NEIGHBOURS8 的 ±1 在行首/行尾会绕到隔壁行，用 adjacent() 挡掉这种假邻居
			if (!lvl.adjacent( cell, c )) continue;
			if (lvl.solid[c] || !lvl.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			return c;
		}
		return -1;
	}

	/**
	 * 陷阱落地。放置配方逐条抄引擎自己的「陷阱大师」（BossAffixFuncs 给整层铺隐藏陷阱那段）——
	 * 这是本仓库里唯一一处**运行时**往地图上加陷阱的地方，照抄最不容易踩坑：
	 *
	 *   1. trap.visible 直接赋值，**不走 reveal()/hide()**。AI 判「这格有陷阱」只看 Trap.visible
	 *      （HeroAI.dangerous/baitableTrap 都要求 visible），跟 canBeHidden 无关；而
	 *      WornDartTrap 的 canBeHidden 是 false —— 走 hide() 会被强制显型，「隐形老化飞镖」就没了。
	 *   2. setTrap 之后必须自己写 map[]：引擎的 setTrap 只进 traps 表、不改地形。
	 *   3. discoverable=true —— 和引擎的隐藏陷阱一致，让探地卷轴能把它翻出来。
	 *   4. updateCellFlags 必调：地形换了，passable/solid/avoid 要重算，否则寻路读到的还是旧值。
	 *   5. 最后 updateMap —— 渲染层照新地形重画。
	 *
	 * 隐形走 Terrain.SECRET_TRAP：它 flags 是 EMPTY|SECRET，**可通行**，所以 AI 会照常走上去；
	 * 而踩中它要「硬踩」（Level.pressCell 的 hard 参数），全地牢只有英雄和羊硬踩 ——
	 * 这正是玩家要的「AI 看不见就会踩上去」。
	 */
	private static void spawnTrap( Pending p ) {
		try {
			Trap t = Reflection.newInstance( p.trap );
			if (t == null) {
				com.watabou.utils.DeviceCompat.log( "Spectator", "spawnTrap failed: 实例化 " + p.trap );
				return;
			}
			Level lvl = Dungeon.level;
			if (lvl == null || p.cell < 0 || p.cell >= lvl.length()) return;

			//除草生地器（玩家口径 2026-11-01）：不是埋在路上的陷阱 —— 落地即爆，清掉 3×3 的水/草地，
			//不占格、不进 traps 表。
			if (t instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap) {
				((com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap) t).explodeNow( p.cell );
				GLog.i( t.name() + " 落地爆炸，清除了周围的水与草地" );
				com.watabou.utils.DeviceCompat.log( "Spectator", "TRAP 除草生地器爆炸 ->" + p.cell );
				return;
			}

			//玩家埋的（玩家口径 2026-10-07）：它打中英雄的那笔伤害算进玩家能量。
			//引擎自己生成的同类陷阱不带这个标 —— 那是「白捡能量」，玩家点名不要。
			t.playerLaid = true;
			t.visible = p.seen;
			lvl.setTrap( t, p.cell );
			lvl.map[p.cell] = t.visible ? Terrain.TRAP : Terrain.SECRET_TRAP;
			lvl.discoverable[p.cell] = true;
			lvl.updateCellFlags( p.cell );
			GameScene.updateMap( p.cell );

			GLog.i( t.name() + (t.visible ? " 已现身（AI 看见了）" : " 已埋下（AI 没看见）") );
			com.watabou.utils.DeviceCompat.log( "Spectator",
					"TRAP 放置 " + t.getClass().getSimpleName() + " ->" + p.cell
							+ " visible=" + t.visible + " delay=" + p.delay );
		} catch (Exception e) {
			com.watabou.utils.DeviceCompat.log( "Spectator", "spawnTrap failed: " + e );
		}
	}

	/** 感叹号是渲染层的东西，从 actor 线程里摘掉要约到渲染线程执行。 */
	private static void drop( final Image mark ) {
		if (mark == null) return;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				mark.killAndErase();
			}
		});
	}
}
