/*
 * 围攻事件关卡（破败城市第9层特殊关卡）。
 *
 * - 地图：25 列 × 6 行横向长条（最外一圈为墙；可站区 x=1~23、y=1~4）
 * - 阵型：我方（左）精灵首领/精灵弓箭手/战士村民/持盾战士村民；敌方（右）巨人僵尸/红眼巨人僵尸/
 *   僵尸/BOOM僵尸/僵尸狗/重装僵尸（全部复用现有单位，数值与行为照旧）
 * - 流程：进层（BRANCH_ENTRANCE 落点 = 精灵首领旁）→ 进场剧情（对白+镜头平移）→ 战斗（友方自动参战）
 *   → 全歼僵尸 → 胜利剧情（首领阵亡时改由存活友方执行；友方全灭则跳过演出）→ 中央楼梯口+一圈宝箱
 *   → 奖励发放（升级卷轴/盛宴套餐×2/强化灵能弓 + 投掷治疗药水）→ 踩楼梯返回 9 层
 * - 通道一次性：9 层入口在进入瞬间封闭（见 RuinedCityLevel 通道逻辑）
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfLeader;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorShieldBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RedEyeGiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorVillager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SiegeAllyMob;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperImmortalHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Feast;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

public class SiegeEventLevel extends Level {

	/** 分支编号（Dungeon.newLevel 依此创建本层） */
	public static final int BRANCH = 2;

	private static final int MAP_W = 25;
	private static final int MAP_H = 6;

	/** 玩家落点（精灵首领旁） */
	private static final int SPAWN_X = 5, SPAWN_Y = 1;
	/** 胜利楼梯口（地图中央） */
	private static final int STAIR_X = 12, STAIR_Y = 2;

	/** 剧情阶段 */
	public enum Stage { INTRO, FIGHT, VICTORY, DONE }

	public Stage stage = Stage.INTRO;

	private boolean introStarted = false;
	private boolean victoryStarted = false;
	private boolean stairSpawned = false;
	/** 赠礼是否已发放：胜利演出被打断后重播时用，避免重复发奖（stairSpawned 只幂等楼梯与宝箱） */
	private boolean rewardsGiven = false;
	/** 进场演出被中途存档打断（打标见 restoreFromBundle），落地后由 onHeroLand 跳过演出直接开战 */
	private boolean introInterrupted = false;

	/** 我方友军（SiegeAllyMob）投放总数：用于判定「友军全存活」成就 */
	private int alliesSpawned = 0;

	// ==================== 地图构建 ====================

	@Override
	protected boolean build() {

		setSize( MAP_W, MAP_H );
		Arrays.fill( map, Terrain.WALL );

		//可站区：x=1~23，y=1~4（最外一圈保持墙）
		for (int y = 1; y <= 4; y++) {
			for (int x = 1; x <= 23; x++) {
				map[x + y * width()] = Terrain.EMPTY;
			}
		}

		//少量草丛与水（只出现在中间空地 x=8~16）
		for (int i = 0; i < 6; i++) {
			int cell = pointToCell( new Point( Random.IntRange( 8, 16 ), Random.IntRange( 1, 4 ) ) );
			if (map[cell] == Terrain.EMPTY) {
				map[cell] = Terrain.HIGH_GRASS;
			}
		}
		for (int i = 0; i < 3; i++) {
			int cell = pointToCell( new Point( Random.IntRange( 8, 16 ), Random.IntRange( 1, 4 ) ) );
			if (map[cell] == Terrain.EMPTY) {
				map[cell] = Terrain.WATER;
			}
		}

		//玩家落点：BRANCH_ENTRANCE（从 9 层通道进入时的定位点；胜利后也可从此返回）
		entrance = pointToCell( new Point( SPAWN_X, SPAWN_Y ) );
		map[entrance] = Terrain.EMPTY;
		transitions.add( new LevelTransition( this, entrance,
				LevelTransition.Type.BRANCH_ENTRANCE, 9, 0, LevelTransition.Type.BRANCH_EXIT ) );

		feeling = Feeling.NONE;
		return true;
	}

	// ==================== 单位与物品 ====================

	@Override
	protected void createMobs() {

		//我方（左）：首领 ×1、弓箭手 ×3、战士村民 ×2、持盾战士村民 ×2
		spawnMob( new ElfLeader(),        4, 1 );
		spawnMob( new ElfArcher(),        2, 2 );
		spawnMob( new ElfArcher(),        4, 2 );
		spawnMob( new ElfArcher(),        6, 2 );
		spawnMob( new WarriorVillager(),  1, 3 );
		spawnMob( new WarriorVillager(),  5, 3 );
		spawnMob( new ShieldVillager(),   3, 3 );
		spawnMob( new ShieldVillager(),   7, 3 );

		//敌方最左列（x=17，靠近空地一侧）：持盾装甲暴徒 ×2 + 持盾骷髅 ×2
		spawnMob( new FullArmorShieldBrute(), 17, 1 );
		spawnMob( new FullArmorShieldBrute(), 17, 2 );
		spawnMob( new ShieldSkeleton(),       17, 3 );
		spawnMob( new ShieldSkeleton(),       17, 4 );

		//敌方（右）：巨人僵尸/红眼巨人僵尸/僵尸/BOOM僵尸/僵尸狗/重装僵尸（装甲僵尸）
		spawnMob( new GiantZombie(),      18, 1 );
		spawnMob( new RedEyeGiantZombie(),20, 1 );
		spawnMob( new GiantZombie(),      22, 1 );
		spawnMob( new Zombie(),           18, 2 );
		spawnMob( new Zombie(),           20, 2 );
		spawnMob( new Zombie(),           22, 2 );
		spawnMob( new BoomZombie(),       18, 3 );
		spawnMob( new ZombieDog(),        19, 3 );
		spawnMob( new HeavyZombie(),      20, 3 );
		spawnMob( new ZombieDog(),        21, 3 );
		spawnMob( new BoomZombie(),       22, 3 );
	}

	/** 放置单位：剧情期间统一 PASSIVE（冻结），开战时转 HUNTING */
	private void spawnMob( Mob m, int x, int y ) {
		m.pos = pointToCell( new Point( x, y ) );
		m.state = m.PASSIVE;
		mobs.add( m );
		if (m instanceof SiegeAllyMob) {
			alliesSpawned++;
		}
	}

	/** 我方友军是否全部存活（投放总数 == 当前存活数；阵亡者已从 mobs 移除） */
	private boolean allAlliesSurvived() {
		int alive = 0;
		for (Mob m : mobs) {
			if (m instanceof SiegeAllyMob && m.isAlive()) {
				alive++;
			}
		}
		return alliesSpawned > 0 && alive >= alliesSpawned;
	}

	@Override
	protected void createItems() {
		//随机位置刷新 2 个小包口粮（中间空地，避开单位与已有物品）
		int placed = 0;
		for (int tries = 0; tries < 100 && placed < 2; tries++) {
			int cell = pointToCell( new Point( Random.IntRange( 9, 15 ), Random.IntRange( 1, 4 ) ) );
			if (!passable[cell] || findMob( cell ) != null || heaps.get( cell ) != null) {
				continue;
			}
			drop( new SmallRation(), cell );
			placed++;
		}
	}

	// ==================== 音乐与贴图（复用破败城市） ====================

	@Override
	public void playLevelMusic() {
		Music.INSTANCE.playTracks(
				RuinedCityLevel.RUINED_CITY_TRACK_LIST,
				RuinedCityLevel.RUINED_CITY_TRACK_CHANCES,
				false );
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_RUINED_CITY;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_RUINED_CITY;
	}

	// ==================== 进层钩子（GameScene 调用） ====================

	public void onHeroLand() {
		//胜利监测（每回合检查；幂等添加）
		if (!hasWatcher()) {
			Actor.add( new SiegeWatcher() );
		}
		//进场演出被中途存档打断（打标见 restoreFromBundle）：跳过剩余演出直接开战。
		//演出可以重播，存档不能复活。startFight 要碰 sprite/相机，必须在渲染线程执行。
		if (introInterrupted) {
			introInterrupted = false;
			Game.runOnRenderThread( this::startFight );
			return;
		}
		//进场剧情（仅未开始时触发）
		if (stage == Stage.INTRO && !introStarted
				&& Dungeon.hero != null && Dungeon.hero.isAlive()) {
			introStarted = true;
			playIntro();
		}
	}

	private boolean hasWatcher() {
		for (Actor a : Actor.all()) {
			if (a instanceof SiegeWatcher) {
				return true;
			}
		}
		return false;
	}

	// ==================== 进场剧情 ====================

	private void playIntro() {
		Game.runOnRenderThread( () -> {
			if (Dungeon.level != this) return;

			final CutsceneDirector director = new CutsceneDirector();

			Mob leader = findMobOf( ElfLeader.class );
			Mob armored = findMobOf( HeavyZombie.class );
			final int leaderPos = leader != null ? leader.pos : pointToCell( new Point( 4, 1 ) );
			final int armoredPos = armored != null ? armored.pos : pointToCell( new Point( 20, 3 ) );

			//1. 精灵首领：我们必须捍卫我们的家园
			director.addStep( 2.2f, () -> CutsceneDirector.floatText(
					leaderPos, "我们必须捍卫我们的家园", CutsceneDirector.COLOR_ELF ), null );
			//2. 视角挪动到怪物一方
			director.addStep( 1.0f, () -> CutsceneDirector.panCameraTo( armoredPos, 3f ), null );
			//3. 装甲僵尸：脑子。。。
			director.addStep( 2.2f, () -> CutsceneDirector.floatText(
					armoredPos, "脑子。。。", CutsceneDirector.COLOR_ZOMBIE ), null );
			//4. 视角挪回精灵首领
			director.addStep( 1.0f, () -> CutsceneDirector.panCameraTo( leaderPos, 3f ), null );
			//5. 精灵首领：上啊兄弟们，守护这最后一片净土
			director.addStep( 2.2f, () -> CutsceneDirector.floatText(
					leaderPos, "上啊兄弟们，守护这最后一片净土", CutsceneDirector.COLOR_ELF ), null );
			//6. 战斗开始（解冻双方）
			director.addStep( 0.5f, this::startFight, null );

			director.onFinish( () -> stage = Stage.FIGHT );
			director.start();
			GameScene.show( director );
			GameScene.effect( new CutsceneDirector.TimelineDriver( director ) );
		} );
	}

	/** 战斗开始：解冻全部单位 + 僵尸获得全场感知（主动进攻）+ 相机恢复跟随玩家 */
	public void startFight() {
		for (Mob m : mobs.toArray( new Mob[0] )) {
			if (m.isAlive() && m.state == m.PASSIVE) {
				m.state = m.HUNTING;
			}
		}
		ensureEnemyVision();
		//立即为敌方刷新全场感知（不等其下一次 act），确保战斗一开始就主动向敌方推进
		for (Mob m : mobs) {
			if (m.alignment == Char.Alignment.ENEMY && m.isAlive()) {
				m.fieldOfView = new boolean[length()];
				updateFieldOfView( m, m.fieldOfView );
			}
		}
		Dungeon.observe();
		if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
			Camera.main.panFollow( Dungeon.hero.sprite, 5f );
		}
	}

	/** 围攻事件敌方感知范围（覆盖整张战场，保证僵尸从战斗一开始就主动进攻） */
	public static final int ENEMY_VISION = 40;

	/**
	 * 确保敌方僵尸具备全场感知：默认视野（约 9 格）看不到远端的玩家/友军，
	 * 僵尸会原地游荡而不进攻；战斗阶段统一提升其 viewDistance（读档恢复的中途战斗同样由监测器兜底）。
	 */
	public void ensureEnemyVision() {
		if (stage != Stage.FIGHT) {
			return;
		}
		for (Mob m : mobs) {
			if (m.alignment == Char.Alignment.ENEMY && m.isAlive() && m.viewDistance < ENEMY_VISION) {
				m.viewDistance = ENEMY_VISION;
			}
		}
	}

	// ==================== 胜利检测与结算 ====================

	/** 事件关卡不注册怪物重生器（固定阵容，死亡不补刷）。 */
	@Override
	public Actor addRespawner() {
		return null;
	}

	/** 由 SiegeWatcher 每回合调用：战斗阶段且敌方全灭 → 触发胜利演出 */
	public void checkVictory() {
		if (stage != Stage.FIGHT || victoryStarted) {
			return;
		}
		for (Mob m : mobs) {
			if (m.alignment == Char.Alignment.ENEMY && m.isAlive()) {
				return;
			}
		}
		victoryStarted = true;
		stage = Stage.VICTORY;
		playVictory();
	}

	private void playVictory() {
		Game.runOnRenderThread( () -> {
			if (Dungeon.level != this) return;

			final CutsceneDirector director = new CutsceneDirector();

			//演出主体：精灵首领存活 → 首领；否则任一存活友方（村民/弓箭手）；否则跳过演出
			final Mob performer = findVictoryPerformer();

			//0. 胜利撤离：存活友军朝左撤离（只留演出主体；主体若贴着下楼格则先让位到空格），随后才开始对话
			director.addStep( 0.4f, () -> evacuateAllies( performer ), null );

			if (performer != null) {
				//ppos 改为使用时实时读取：evacuateAllies 可能先把贴着楼梯的主体挪到空格，
				//早期捕获的旧坐标会让浮字/转身错位（纯视觉）
				//1. 朝向玩家
				director.addStep( 0.6f, () -> {
					if (performer.sprite != null && Dungeon.hero != null) {
						performer.sprite.turnTo( performer.pos, Dungeon.hero.pos );
					}
				}, null );
				//2. 对白
				director.addStep( 2.2f, () -> CutsceneDirector.floatText(
						performer.pos, "谢谢你。。", CutsceneDirector.COLOR_ELF ), null );
				director.addStep( 2.2f, () -> CutsceneDirector.floatText(
						performer.pos, "这是我们的一点心意", CutsceneDirector.COLOR_ELF ), null );
			}

			//3. 延迟 1 秒 → 视角挪动到楼梯口（同时生成楼梯口与一圈宝箱）
			director.addStep( 1.0f, () -> { }, null );
			director.addStep( 1.2f, () -> {
				spawnStairAndChests();
				CutsceneDirector.panCameraTo( stairCell(), 3f );
			}, null );
			//4. 视角挪回
			director.addStep( 1.0f, () -> {
				if (Dungeon.hero != null) {
					CutsceneDirector.panCameraTo( Dungeon.hero.pos, 3f );
				}
			}, null );

			//5. 赠礼 + 投掷治疗药水（友方全灭时跳过：楼梯与宝箱已静默出现）
			if (performer != null) {
				director.addStep( 0.4f, this::giveRewards, null );
				director.addStep( 1.2f, () -> CutsceneDirector.throwHealPotion(
						performer, Dungeon.hero, CutsceneDirector::storyHeal ), null );
			}

			director.onFinish( () -> {
				stage = Stage.DONE;
				if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
					Camera.main.panFollow( Dungeon.hero.sprite, 5f );
				}
			} );
			director.start();
			GameScene.show( director );
			GameScene.effect( new CutsceneDirector.TimelineDriver( director ) );
		} );
	}

	/** 胜利演出主体：首领优先，其次精灵弓箭手，再次任一存活友方 */
	private Mob findVictoryPerformer() {
		Mob archer = null;
		Mob any = null;
		for (Mob m : mobs) {
			if (!(m instanceof SiegeAllyMob) || !m.isAlive()) {
				continue;
			}
			if (m instanceof ElfLeader) {
				return m;
			}
			if (archer == null && m instanceof ElfArcher) {
				archer = m;
			}
			if (any == null) {
				any = m;
			}
		}
		return archer != null ? archer : any;
	}

	/** 生成胜利楼梯口（中央）与四周一圈普通宝箱 */
	private void spawnStairAndChests() {
		if (stairSpawned) {
			return;
		}
		stairSpawned = true;

		int stair = pointToCell( new Point( STAIR_X, STAIR_Y ) );
		//楼梯格被占用时就近挪一格
		if (!passable[stair] || Actor.findChar( stair ) != null) {
			for (int i : PathFinder.NEIGHBOURS8) {
				int c = stair + i;
				if (c >= 0 && c < length() && passable[c]
						&& Actor.findChar( c ) == null && heaps.get( c ) == null) {
					stair = c;
					break;
				}
			}
		}

		//向下楼梯口（返回 9 层：落点用 9 层的 BRANCH_EXIT 类型定位 = 通道尽头的门）
		Painter.set( this, stair, Terrain.EXIT );
		transitions.add( new LevelTransition( this, stair,
				LevelTransition.Type.REGULAR_ENTRANCE, 9, 0, LevelTransition.Type.BRANCH_EXIT ) );
		GameScene.updateMap( stair );

		//四周一圈普通宝箱（共 8 个；格子被单位/物品占用时就近找空格，保证箱子数量不缩水）
		ArrayList<Integer> chestCells = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = stair + i;
			if (cell < 0 || cell >= length()) {
				continue;
			}
			int target = findFreeChestCell( cell, chestCells, stair );
			if (target < 0) {
				continue;
			}
			chestCells.add( target );
			Heap h = drop( Generator.random(), target );
			if (h != null) {
				h.type = Heap.Type.CHEST;
				if (h.sprite != null) {
					h.sprite.link();
					h.sprite.drop();
				}
				//围攻事件宝箱：5% 追加「盈能火炮」；女猎手 8% 追加「诸葛连弩」
				if (Random.Float() < 0.05f) {
					h.items.add(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon());
				}
				if (Dungeon.hero != null
						&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS
						&& Random.Float() < 0.08f) {
					h.items.add(new com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow());
				}
			}
		}

		Dungeon.observe();
	}

	/** 赠礼：升级卷轴×1、盛宴套餐×2、强化灵能弓×1（背包优先，满则落地） */
	private void giveRewards() {
		//rewardsGiven：胜利演出被打断后重播会再走一遍这里，升级卷轴/盛宴/灵能弓都不可重复发放
		if (Dungeon.hero == null || rewardsGiven) {
			return;
		}
		rewardsGiven = true;
		giveItem( new ScrollOfUpgrade() );
		giveItem( new Feast() );
		giveItem( new Feast() );
		giveItem( new EnhancedSpiritBow() );

		//不灭之心交给存活的精灵首领：全局仅一次，换取精灵之树种 ×1 + 黄金莲种 ×2。
		//只在胜利结算时判定，此时战斗已结束，满足「脱战状态下与存活首领互动」。
		if (Dungeon.hero != null && findMobOf( ElfLeader.class ) != null
				&& !MetaProgress.isElfTreeSeedGiven()) {
			SuperImmortalHeart heart = Dungeon.hero.belongings.getItem( SuperImmortalHeart.class );
			if (heart != null && MetaProgress.tryMarkElfTreeSeedGiven()) {
				heart.detach( Dungeon.hero.belongings.backpack );
				GardenData.grantSeed( GardenPlant.ELFTREE, 1 );
				GardenData.grantSeed( GardenPlant.GOLDENLOTUS, 2 );
				GLog.p( "精灵首领收下了不灭之心，赠予你 1 颗精灵之树种与 2 颗黄金莲种。" );
			}
		}

		//围攻事件完成：写入跨局永久标记（解锁营地弓箭手、第9层围攻通道此后改为 25% 概率出现），并解锁成就「救世主」
		MetaProgress.markSiegeCompleted();
		MetaProgress.saveGlobal(true);
		Badges.validateSavior();
		//成就「精灵救世主」：所有友方单位全部存活才解锁（奖励下一局起生效）
		Badges.validateElfSavior( allAlliesSurvived() );
		//完成围攻事件同时解锁「元素精灵」职业
		Badges.validateElfUnlock();
	}

	private void giveItem( Item item ) {
		if (item == null) {
			return;
		}
		if (!item.collect()) {
			drop( item, Dungeon.hero.pos ).sprite.drop( Dungeon.hero.pos );
			GLog.w( "背包已满，" + item.name() + "掉在了地上。" );
		}
	}

	private int stairCell() {
		for (LevelTransition t : transitions) {
			if (t.type == LevelTransition.Type.REGULAR_ENTRANCE && t.destDepth == 9) {
				return t.cell();
			}
		}
		return pointToCell( new Point( STAIR_X, STAIR_Y ) );
	}

	/** 宝箱落点：优先原位；被占用则同心向外就近找空格（保证 8 个箱子都不缺）。 */
	private int findFreeChestCell( int origin, ArrayList<Integer> used, int stair ) {
		if (isFreeChestCell( origin, used, stair )) {
			return origin;
		}
		int w = width();
		int ox = origin % w;
		int oy = origin / w;
		for (int r = 1; r <= 5; r++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) {
						continue;
					}
					int nx = ox + dx;
					int ny = oy + dy;
					if (nx < 1 || nx >= w - 1 || ny < 1 || ny >= height() - 1) {
						continue;
					}
					int cell = nx + ny * w;
					if (isFreeChestCell( cell, used, stair )) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	private boolean isFreeChestCell( int cell, ArrayList<Integer> used, int stair ) {
		return cell >= 0 && cell < length() && passable[cell]
				&& cell != stair && !used.contains( cell )
				&& Actor.findChar( cell ) == null && heaps.get( cell ) == null;
	}

	/**
	 * 胜利撤离：存活友军（演出主体除外）朝左撤离到最左区域；
	 * 演出主体若处于下楼格 1 格范围内（含楼梯格），先让位到附近空格，再开始后续对话。
	 */
	private void evacuateAllies( Mob performer ) {
		int stair = stairCell();
		ArrayList<Integer> occupied = new ArrayList<>();
		occupied.add( stair );

		//演出主体让位（若贴着楼梯）
		if (performer != null && performer.isAlive()
				&& Dungeon.level.distance( performer.pos, stair ) <= 1) {
			int spot = findEvacCell( performer.pos, occupied, false );
			if (spot >= 0) {
				performer.pos = spot;
				if (performer.sprite != null) {
					performer.sprite.place( spot );
				}
				occupied.add( spot );
			}
		}
		if (performer != null && performer.isAlive()) {
			occupied.add( performer.pos );
		}

		//其余存活友军：朝左撤离（最左区域优先）
		for (Mob m : mobs.toArray( new Mob[0] )) {
			if (!(m instanceof SiegeAllyMob) || !m.isAlive() || m == performer) {
				continue;
			}
			int spot = findEvacCell( m.pos, occupied, true );
			if (spot >= 0) {
				m.pos = spot;
				if (m.sprite != null) {
					m.sprite.place( spot );
				}
				occupied.add( spot );
			}
		}
	}

	/** 撤离落点：leftFirst=true 时优先最左区域（x=1~4），否则以 origin 为中心就近搜索。 */
	private int findEvacCell( int origin, ArrayList<Integer> occupied, boolean leftFirst ) {
		int w = width();
		int h = height();
		if (leftFirst) {
			for (int x = 1; x <= 4; x++) {
				for (int y = h - 2; y >= 1; y--) {
					int cell = x + y * w;
					if (isFreeEvacCell( cell, occupied )) {
						return cell;
					}
				}
			}
		}
		int ox = origin % w;
		int oy = origin / w;
		for (int r = 1; r <= 6; r++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) {
						continue;
					}
					int nx = ox + dx;
					int ny = oy + dy;
					if (nx < 1 || nx >= w - 1 || ny < 1 || ny >= h - 1) {
						continue;
					}
					int cell = nx + ny * w;
					if (isFreeEvacCell( cell, occupied )) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	private boolean isFreeEvacCell( int cell, ArrayList<Integer> occupied ) {
		return cell >= 0 && cell < length() && passable[cell] && !occupied.contains( cell )
				&& Actor.findChar( cell ) == null && heaps.get( cell ) == null;
	}

	// ==================== 过渡 ====================

	/** 战斗/演出期间禁止离开（落点格与胜利楼梯在 DONE 之前不生效） */
	@Override
	public boolean activateTransition( Hero hero, LevelTransition transition ) {
		if (stage != Stage.DONE) {
			GLog.w( "战斗尚未结束，你无法离开这里。" );
			return false;
		}
		return super.activateTransition( hero, transition );
	}

	// ==================== 辅助 ====================

	private Mob findMobOf( Class<? extends Mob> cl ) {
		for (Mob m : mobs) {
			if (cl.isInstance( m ) && m.isAlive()) {
				return m;
			}
		}
		return null;
	}

	/** 胜利监测 Actor：每回合检查敌方是否全灭 */
	public static class SiegeWatcher extends Actor {
		{
			actPriority = VFX_PRIO;
		}

		@Override
		protected boolean act() {
			if (Dungeon.level instanceof SiegeEventLevel) {
				SiegeEventLevel lvl = (SiegeEventLevel) Dungeon.level;
				lvl.ensureEnemyVision();   //读档恢复的中途战斗：兜底确保僵尸主动进攻
				lvl.checkVictory();
			}
			spend( TICK );
			return true;
		}
	}

	// ==================== 持久化 ====================

	private static final String STAGE = "story_stage";
	private static final String INTRO_STARTED = "intro_started";
	private static final String VICTORY_STARTED = "victory_started";
	private static final String STAIR_SPAWNED = "stair_spawned";
	private static final String REWARDS_GIVEN = "rewards_given";
	private static final String ALLIES_SPAWNED = "allies_spawned";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STAGE, stage );
		bundle.put( INTRO_STARTED, introStarted );
		bundle.put( VICTORY_STARTED, victoryStarted );
		bundle.put( STAIR_SPAWNED, stairSpawned );
		bundle.put( REWARDS_GIVEN, rewardsGiven );
		bundle.put( ALLIES_SPAWNED, alliesSpawned );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stage = bundle.getEnum( STAGE, Stage.class );
		introStarted = bundle.getBoolean( INTRO_STARTED );
		victoryStarted = bundle.getBoolean( VICTORY_STARTED );
		stairSpawned = bundle.getBoolean( STAIR_SPAWNED );
		rewardsGiven = bundle.getBoolean( REWARDS_GIVEN );
		//友军投放总数必须入档：否则读档归 0，而 allAlliesSurvived() 要求 >0 → 成就必判失败
		if (bundle.contains( ALLIES_SPAWNED )) {
			alliesSpawned = bundle.getInt( ALLIES_SPAWNED );
		} else {
			//旧档无该键：按当前在场的友军数量兜底重建（友军阵亡即从 mobs 移除，可视为存活数）
			alliesSpawned = 0;
			for (Mob m : mobs) if (m instanceof SiegeAllyMob) alliesSpawned++;
		}

		// ---- 存档死锁回滚 ----
		//阶段推进只发生在演出结束的回调 director.onFinish 里（渲染线程），而这个回调
		//永远不会被序列化。GameScene.onPause() 会调 Dungeon.saveAll()，演出没演完就切后台
		//（被打断、来电、按 Home）就会把"演出进行中"的中间态写进存档：重进后 stage 卡在
		//INTRO / VICTORY，但重播条件（!introStarted / victoryStarted）已被置位，谁都不会再
		//推进它 —— 而本层唯一的出口 activateTransition 又要求 stage == DONE，存档就此死掉。
		//回滚成 FIGHT + 清重播标记：INTRO 交给 onHeroLand 直接开战，VICTORY 留给 SiegeWatcher
		//下一帧重新 checkVictory() 重播胜利演出（演出可以重播，存档不能复活）。
		if (introStarted && stage == Stage.INTRO) {
			stage = Stage.FIGHT;
			introInterrupted = true;
		} else if (victoryStarted && stage == Stage.VICTORY) {
			stage = Stage.FIGHT;
			victoryStarted = false;
		}
	}
}