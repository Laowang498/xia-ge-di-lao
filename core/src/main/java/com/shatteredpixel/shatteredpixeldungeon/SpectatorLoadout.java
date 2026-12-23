package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AlteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cockroach;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DewRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowCentipede;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SmallEnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AntiEnergyTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BossBoostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyGenTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 惊天大变（观察者防守）—— 配装（Loadout）数据层。
 *
 * 玩家在进入地牢前，按"解锁档"分别挑选本局要携带的怪物 / 陷阱。
 *   档位 = 现有解锁层：第 1 / 3 / 6 / 8 层（阶段内正好间隔 2 层：1→3、6→8）。
 *   每档可选池 = **该层新解锁**的怪物 / 陷阱（各档互不重叠）；
 *   例外（玩家口径 2026-11-02）：标了 generalTier 的通用陷阱每一档都出现，可在任意阶段配进背包。
 *   每档下限：怪 ≥{@link #MIN_MOBS}、陷 ≥（该档有新陷阱才要求 {1}）；上限：怪 ≤{@link #MAX_MOBS}、陷 ≤{@link #MAX_TRAPS}。
 *   四档全部达标才能点「开始」。
 *
 * 进游戏后：{@link com.shatteredpixel.shatteredpixeldungeon.SpectatorMode#rebuildPlayerBag()}
 * 只把选中的项注入 playerBag / playerTraps；每项仍带自己的 unlockDepth → 天然"按层累计生效"。
 *
 * 与目录的关系：{@link #mobCatalog()} / {@link #trapCatalog()} 是只读模板（永不放进 playerBag，
 * 免得共享冷却）；真正进袋的是各模板的 {@code copy()}。
 */
public class SpectatorLoadout {

	private SpectatorLoadout(){}

	/** 档位 = 解锁层。顺序即界面左→右、配置的先后。 */
	public static final int[] TIERS = { 1, 3, 6, 8 };

	public static final int MIN_MOBS  = 2;
	public static final int MAX_MOBS  = 4;
	public static final int MIN_TRAPS = 1;
	public static final int MAX_TRAPS = 2;

	/** 每档陷阱上限。成就「陷阱大师」解锁后 +1（玩家口径 2026-11-01）。 */
	public static int maxTraps() {
		return MAX_TRAPS + (MetaProgress.isTrapMasterUnlocked() ? 1 : 0);
	}

	/** 只读目录（懒加载一次）。 */
	private static List<SpectatorMonsterItem> mobs;
	private static List<SpectatorTrapItem>    traps;

	/** 每档的选择集：存 Class 的 simpleName（避免反射，也便于存档）。 */
	private static final ArrayList<LinkedHashSet<String>> selMobs  = new ArrayList<>();
	private static final ArrayList<LinkedHashSet<String>> selTraps = new ArrayList<>();
	static {
		for (int i = 0; i < TIERS.length; i++) {
			selMobs.add( new LinkedHashSet<String>() );
			selTraps.add( new LinkedHashSet<String>() );
		}
	}

	// ── 目录 ────────────────────────────────────────────────────

	public static List<SpectatorMonsterItem> mobCatalog() {
		if (mobs == null) mobs = buildMobs();
		return mobs;
	}

	public static List<SpectatorTrapItem> trapCatalog() {
		if (traps == null) traps = buildTraps();
		return traps;
	}

	private static List<SpectatorMonsterItem> buildMobs() {
		//参数：(怪的类, 能量消耗, 显示名, 第几层解锁, 冷却回合, 放置时间回合, 退场层[, 附加最大生命])
		//与旧 SpectatorMode.enter() 里的那批**完全一致**，只是搬到这里当目录模板。
		//2026-10-10：补品级标注（普通默认；装甲僵尸=精品、能量史莱姆/酸液僵尸=优秀）
		//            并追加 5 只观察者模式独占新怪（见 CONSENSUS_观察者怪物箱与解锁）。
		//2026-10-10 数值优化（玩家口径）：冷却调整 —— 拾露小鼠 10（原 0）、蟑螂 2（原 0）、
		//            史莱姆 5（原 10）、持盾骷髅 8（原 10）；
		//            蚀化史莱姆 / 巨型史莱姆 / 监狱守卫 均保持 10 不变。
		List<SpectatorMonsterItem> l = new ArrayList<>();
		l.add( new SpectatorMonsterItem( Rat.class,   3, "小鼠",     1, 0, 1, 5 ) );
		l.add( new SpectatorMonsterItem( Snake.class, 7, "下水道巨蛇", 1, 0, 1, 5 ) );
		l.add( new SpectatorMonsterItem( Swarm.class, 15, "蝇群",    1, 0, 1, 5 ) );
		l.add( new SpectatorMonsterItem( Albino.class, 16, "白老鼠", 1, 10, 1, 5, 3 ) );
		//新怪：一层优秀（拾露小鼠 / 蟑螂；蟑螂放置数量 2）
		l.add( tiered( new SpectatorMonsterItem( DewRat.class, 5, "拾露小鼠", 1, 10, 1, 5 ),
				SpectatorTier.UNCOMMON ) );
		SpectatorMonsterItem cockroach = new SpectatorMonsterItem( Cockroach.class, 3, "蟑螂", 1, 2, 2, 5 );
		cockroach.placeCount = 2;
		l.add( tiered( cockroach, SpectatorTier.UNCOMMON ) );

		l.add( new SpectatorMonsterItem( Gnoll.class,             9,  "豺狼巡查",   3, 10, 1, 5 ) );
		l.add( new SpectatorMonsterItem( GnollShieldBearer.class, 15, "豺狼重盾手", 3, 15, 1, 5 ) );
		l.add( new SpectatorMonsterItem( HermitCrab.class, 15, "寄居蟹", 3, 10, 1, 5 ) );
		l.add( tiered( new SpectatorMonsterItem( EnergySlime.class,   20, "能量史莱姆", 3, 10, 1, 5, 6 ),
				SpectatorTier.UNCOMMON ) );
		l.add( new SpectatorMonsterItem( CorrodingSlime.class, 20, "腐蚀史莱姆", 3, 10, 1, 5 ) );
		//新怪：三层（史莱姆=普通 / 巨型史莱姆=精品）
		l.add( new SpectatorMonsterItem( Slime.class,   10, "史莱姆",   3,  5, 1, 5 ) );
		//批次三（2026-10-10 玩家指定）：三层普通——小能量史莱姆（数值同史莱姆无减伤；命中回能；死亡分裂）
		l.add( new SpectatorMonsterItem( SmallEnergySlime.class, 12, "小能量史莱姆", 3, 17, 1, 5 ) );
		l.add( tiered( new SpectatorMonsterItem( GiantSlime.class, 20, "巨型史莱姆", 3, 10, 4, 5 ),
				SpectatorTier.RARE ) );
		//第二批（2026-10-10 玩家指定）：蚀化史莱姆 = 原版稀有怪 CausticSlime（图鉴「稀有敌人」里的黑色史莱姆），
		//直接引用原版类；放置时比原版多 2 点最大生命（bonusHp=2）。
		l.add( tiered( new SpectatorMonsterItem( CausticSlime.class, 15, "蚀化史莱姆", 3, 10, 2, 5, 2 ),
				SpectatorTier.RARE ) );
		//批次三（2026-10-10 玩家指定）：三层优秀——老鼠守卫（盾血 12 点格挡池，同持盾骷髅口径）
		l.add( tiered( new SpectatorMonsterItem( RatGuard.class, 10, "老鼠守卫", 3, 10, 1, 5 ),
				SpectatorTier.UNCOMMON ) );
		//批次四（2026-10-28 玩家指定）：三层雪原四怪，**掉落解锁**（不进默认白名单，只能从宝箱掉 + 花园种出）
		l.add( tiered( new SpectatorMonsterItem( SnowShieldGoblin.class, 11, "雪原持盾哥布林", 3, 7, 1, 5 ),
				SpectatorTier.RARE ) );
		l.add( tiered( new SpectatorMonsterItem( FrostSlime.class, 8, "冰霜史莱姆", 3, 8, 1, 5 ),
				SpectatorTier.RARE ) );
		//雪原千足虫 = 1 头 + 2 段躯干：部署版加血在 SpectatorSpawn（头 +10 / 每段躯干 +20）
		l.add( tiered( new SpectatorMonsterItem( SnowCentipede.class, 12, "雪原千足虫", 3, 5, 1, 5 ),
				SpectatorTier.EPIC ) );
		l.add( tiered( new SpectatorMonsterItem( SnowSpearGoblin.class, 10, "投矛哥布林", 3, 5, 1, 5 ),
				SpectatorTier.LEGENDARY ) );

		//第二阶段怪池
		l.add( new SpectatorMonsterItem( Zombie.class,     10, "僵尸",     6, 10, 1, 0 ) );
		l.add( new SpectatorMonsterItem( ZombieDog.class,  13, "僵尸狗",   6,  8, 2, 0 ) );
		l.add( new SpectatorMonsterItem( BoomZombie.class, 18, "BOOM僵尸", 6, 15, 1, 0 ) );
		l.add( tiered( new SpectatorMonsterItem( AcidZombie.class, 22, "酸液僵尸", 6, 15, 2, 0 ),
				SpectatorTier.UNCOMMON ) );
		l.add( new SpectatorMonsterItem( Skeleton.class,   17, "骷髅",     6, 15, 1, 0 ) );
		//批次三（2026-10-10 玩家指定）：六层普通——巨人僵尸（直接引用原版类，数值行为不变；
		//落地时对当前格敌人造成 12 点物理伤害、不掉巨人之心，见 SpectatorSpawn.spawnAt）
		l.add( new SpectatorMonsterItem( GiantZombie.class, 40, "巨人僵尸", 6, 20, 2, 0 ) );
		//第二批：直接引用原版类，数值同原版（异化骷髅 / 持盾骷髅 / 监狱守卫）
		l.add( tiered( new SpectatorMonsterItem( AlteredSkeleton.class, 15, "异化骷髅", 6, 10, 1, 0 ),
				SpectatorTier.UNCOMMON ) );
		l.add( tiered( new SpectatorMonsterItem( ShieldSkeleton.class,  13, "持盾骷髅", 6,  8, 1, 0 ),
				SpectatorTier.UNCOMMON ) );
		l.add( tiered( new SpectatorMonsterItem( MuscleGuard.class,     16, "监狱守卫", 6, 10, 1, 0 ),
				SpectatorTier.RARE ) );
		l.add( new SpectatorMonsterItem( HardSpikeZombie.class, 30, "硬甲尖刺僵尸", 8, 30, 1, 0 ) );
		l.add( tiered( new SpectatorMonsterItem( HeavyZombie.class,     30, "装甲僵尸",     8, 50, 2, 0 ),
				SpectatorTier.RARE ) );
		l.add( new SpectatorMonsterItem( DM100.class,           17, "DM-100",      8, 12, 1, 0 ) );
		return l;
	}

	/** 目录构建辅助：就地标品级。 */
	private static SpectatorMonsterItem tiered( SpectatorMonsterItem it, SpectatorTier tier ) {
		it.tier = tier;
		return it;
	}

	/** 目录构建辅助：就地标品级（陷阱版）。 */
	private static SpectatorTrapItem trapTiered( SpectatorTrapItem it, SpectatorTier tier ) {
		it.tier = tier;
		return it;
	}

	private static List<SpectatorTrapItem> buildTraps() {
		//参数：(陷阱类, 能量消耗, 显示名, 第几层解锁, 放置时间回合[, 冷却回合])
		List<SpectatorTrapItem> l = new ArrayList<>();
		l.add( new SpectatorTrapItem( WornDartTrap.class,       8, "老化飞镖陷阱", 1, 5 ) );
		l.add( new SpectatorTrapItem( TeleportationTrap.class,  5, "传送陷阱",     1, 2 ) );
		l.add( new SpectatorTrapItem( com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyTrap.class, 5, "能量陷阱", 1, 7 ) );
		l.add( new SpectatorTrapItem( OozeTrap.class,          10, "淤泥陷阱",     3, 5 ) );
		l.add( new SpectatorTrapItem( ExplosiveTrap.class,     15, "爆炸陷阱",     8, 5, 12 ) );
		//成就「陷阱大师」解锁（玩家设定 2026-10-12）：两个陷阱**仅成就解锁**——
		//不进默认白名单、不进箱子掉落池（SpectatorDrop 按 achievementOnly 跳过）；
		//解锁判断走 SpectatorUnlock → MetaProgress.isTrapMasterUnlocked()。
		l.add( trapTiered( new SpectatorTrapItem( ReinforcedDartTrap.class, 12, "强化飞镖陷阱", 3, 3, 8 ),
				SpectatorTier.UNCOMMON ).achievementOnly( true ) );
		l.add( new SpectatorTrapItem( PoisonDartTrap.class, 16, "毒镖陷阱", 6, 4, 8 ).achievementOnly( true ) );
		//批次四（2026-10-28 玩家指定）：毒雾陷阱（= 原版 ToxicTrap，起一坨毒气云）。
		//unlockDepth=1 是「下限」而不是「只此一层」——所以 1~5 层（含 3 层档）都能放，之后也能继续用。
		//玩家埋的这团毒气造成的伤害计入受伤蓄能（ToxicGas.byPlayerTrap，见 Trap/SpectatorMode）。
		l.add( trapTiered( new SpectatorTrapItem( com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap.class,
				8, "毒雾陷阱", 1, 3, 15 ), SpectatorTier.RARE ) );
		//玩家需求 2026-10-31：精品陷阱「木板」——消耗 20 能量、2 回合后落地，落地后按**怪物**处理
		//（WoodenPlank：100 血、放下 20 血、3 回合回满、挡路、可放出口堵住下楼）。
		//目录里填的是占位陷阱类 WoodenPlankTrap，只用于解锁/掉落/图标这条「按类做键」的链路；
		//SpectatorSpawn 见到它走放 Mob 的那条路，绝不会把这个类实例化落到地上（见该类注释）。
		//品级=精品 → 不进默认解锁白名单，只能从箱子掉落 / 花园种出后解锁（玩家口径）。
		l.add( trapTiered( new SpectatorTrapItem(
				com.shatteredpixel.shatteredpixeldungeon.levels.traps.WoodenPlankTrap.class,
				20, "木板", 1, 2 ), SpectatorTier.RARE ) );

		//2026-11-01 玩家新增：5 个全层通用陷阱（unlockDepth=1）。
		//传说：首领强化 / 反能；优秀：警报 / 生能；普通：除草生地器。
		//2026-11-02 玩家口径：这 5 个标 generalTier —— 四个档位仓库里都列出来，不再只挂第 1 层档；
		//其中两个传说陷阱不再是默认解锁，改为金箱掉落 → 花园开箱直接解锁（见 SpectatorUnlock）。
		l.add( trapTiered( new SpectatorTrapItem( BossBoostTrap.class,  7, "首领强化陷阱", 1, 5, 5 ),
				SpectatorTier.LEGENDARY ).generalTier( true ) );
		l.add( trapTiered( new SpectatorTrapItem( AntiEnergyTrap.class, 10, "反能陷阱",   1, 1, 15 ),
				SpectatorTier.LEGENDARY ).generalTier( true ) );
		l.add( trapTiered( new SpectatorTrapItem( AlarmTrap.class,     10, "警报陷阱",     1, 2, 25 ),
				SpectatorTier.UNCOMMON ).generalTier( true ) );
		l.add( trapTiered( new SpectatorTrapItem( EnergyGenTrap.class,  0, "生能陷阱",     1, 2, 35 ),
				SpectatorTier.UNCOMMON ).generalTier( true ) );
		l.add( trapTiered( new SpectatorTrapItem( WeedClearTrap.class,  5, "除草生地器",   1, 2, 10 ),
				SpectatorTier.COMMON ).generalTier( true ) );
		return l;
	}

	// ── 档位/池 ─────────────────────────────────────────────────

	/** 解锁层 → 档位下标；不是档位层返回 -1。 */
	public static int tierOf( int unlockDepth ) {
		for (int i = 0; i < TIERS.length; i++) if (TIERS[i] == unlockDepth) return i;
		return -1;
	}

	public static List<SpectatorMonsterItem> mobsForTier( int ti ) {
		List<SpectatorMonsterItem> r = new ArrayList<>();
		for (SpectatorMonsterItem it : mobCatalog()) if (tierOf( it.unlockDepth ) == ti) r.add( it );
		return r;
	}

	/**
	 * 该档仓库里的陷阱。
	 * 默认口径 = 该档新解锁的那批（各档互不重叠）；
	 * 2026-11-02 玩家口径：标了 {@link SpectatorTrapItem#generalTier} 的通用陷阱
	 * （首领强化 / 反能 / 警报 / 生能 / 除草生地器）**每一档都列**，便于在任意阶段配进背包。
	 */
	public static List<SpectatorTrapItem> trapsForTier( int ti ) {
		List<SpectatorTrapItem> r = new ArrayList<>();
		for (SpectatorTrapItem it : trapCatalog()) {
			if (tierOf( it.unlockDepth ) == ti
					|| (it.generalTier && it.unlockDepth <= TIERS[ti])) {
				r.add( it );
			}
		}
		return r;
	}

	// ── 选择集 ──────────────────────────────────────────────────

	private static String key( Class<?> c ) { return c.getSimpleName(); }

	public static boolean isSelMob( int ti, SpectatorMonsterItem it ) {
		return selMobs.get( ti ).contains( key( it.mob ) );
	}

	public static boolean isSelTrap( int ti, SpectatorTrapItem it ) {
		return selTraps.get( ti ).contains( key( it.trap ) );
	}

	public static int mobCount( int ti )  { return selMobs.get( ti ).size(); }
	public static int trapCount( int ti ) { return selTraps.get( ti ).size(); }

	/** 加入背包。已选返回 true；超出上限 / 未解锁返回 false（调用方提示）。 */
	public static boolean addMob( int ti, SpectatorMonsterItem it ) {
		if (isSelMob( ti, it )) return true;
		if (!SpectatorUnlock.isUnlocked( it.mob )) return false;   //未解锁（要花园种出）
		if (mobCount( ti ) >= MAX_MOBS) return false;
		selMobs.get( ti ).add( key( it.mob ) );
		return true;
	}

	public static boolean addTrap( int ti, SpectatorTrapItem it ) {
		if (isSelTrap( ti, it )) return true;
		if (!SpectatorUnlock.isUnlocked( it.trap )) return false;  //未解锁（陷阱占位：掉落即解锁）
		if (trapCount( ti ) >= maxTraps()) return false;
		selTraps.get( ti ).add( key( it.trap ) );
		return true;
	}

	public static void removeMob( int ti, SpectatorMonsterItem it )  { selMobs.get( ti ).remove( key( it.mob ) ); }
	public static void removeTrap( int ti, SpectatorTrapItem it )    { selTraps.get( ti ).remove( key( it.trap ) ); }

	// ── 门槛 ────────────────────────────────────────────────────

	/**
	 * 该档的陷阱下限：该档**已解锁**的陷阱为空（仅第 6 层未解锁毒镖陷阱时）→ 0；否则 {@link #MIN_TRAPS}。
	 * 2026-10-12：第 6 层档新增的毒镖陷阱是「仅成就解锁」的 —— 未解锁时若仍按"目录非空"要求下限 1，
	 * 玩家在这一档凑不出陷阱、配装永远点不了「开始」。按"已解锁"计算即可，解锁后要求自然回来。
	 * 2026-11-02：通用陷阱每档都有（至少警报 / 生能 / 除草生地器默认解锁），所以实际每档都会要求 1 个；
	 * 这里保留兜底，防止以后白名单调整后某档真的一个可选陷阱都没有。
	 */
	public static int minTrapsForTier( int ti ) {
		return unlockedTrapCount( ti ) == 0 ? 0 : MIN_TRAPS;
	}

	/** 该档当前已解锁（可选）的陷阱数。 */
	private static int unlockedTrapCount( int ti ) {
		int n = 0;
		for (SpectatorTrapItem it : trapsForTier( ti )) {
			if (SpectatorUnlock.isUnlocked( it.trap )) n++;
		}
		return n;
	}

	public static boolean tierOk( int ti ) {
		int mc = mobCount( ti ), tc = trapCount( ti );
		return mc >= MIN_MOBS && mc <= MAX_MOBS && tc >= minTrapsForTier( ti ) && tc <= maxTraps();
	}

	public static boolean allOk() {
		for (int i = 0; i < TIERS.length; i++) if (!tierOk( i )) return false;
		return true;
	}

	/** 该档还差多少（给「开始」按钮的提示用）；达标返回空串。 */
	public static String shortfall( int ti ) {
		StringBuilder b = new StringBuilder();
		int mc = mobCount( ti );
		if (mc < MIN_MOBS) b.append( "怪物 " ).append( MIN_MOBS - mc ).append( " 个" );
		int mt = minTrapsForTier( ti ), tc = trapCount( ti );
		if (tc < mt) {
			if (b.length() > 0) b.append( "、" );
			b.append( "陷阱 " ).append( mt - tc ).append( " 个" );
		}
		return b.toString();
	}

	// ── 默认 / 存档 / 镜像 ──────────────────────────────────────

	/**
	 * 清掉选择集里「当前已不再解锁」的条目（2026-11-02）。
	 * 两个传说陷阱由默认解锁改为箱子解锁后，老镜像 / 老存档里可能还留着它们：
	 * 这些条目在仓库里已不显示、{@code rebuildPlayerBag()} 也不会装进背包，
	 * 但会继续占着「本档陷阱数」，让门槛看着达标、实际没带上。载入配装后统一剔除一次。
	 */
	public static void pruneLocked() {
		for (int ti = 0; ti < TIERS.length; ti++) {
			java.util.Iterator<String> m = selMobs.get( ti ).iterator();
			while (m.hasNext()) if (!SpectatorUnlock.isUnlocked( m.next() )) m.remove();
			java.util.Iterator<String> t = selTraps.get( ti ).iterator();
			while (t.hasNext()) if (!SpectatorUnlock.isUnlocked( t.next() )) t.remove();
		}
	}

	/** 每档默认选满上限（≤MAX）—— 保证"默认即达标"，玩家可直接开始，也可自行删减。只在已解锁项里选。 */
	public static void defaultSelection() {
		for (int ti = 0; ti < TIERS.length; ti++) {
			selMobs.get( ti ).clear();
			selTraps.get( ti ).clear();
			int m = 0;
			for (SpectatorMonsterItem it : mobsForTier( ti )) {
				if (m >= MAX_MOBS) break;
				if (!SpectatorUnlock.isUnlocked( it.mob )) continue;
				selMobs.get( ti ).add( key( it.mob ) );
				m++;
			}
			int t = 0;
			for (SpectatorTrapItem it : trapsForTier( ti )) {
				if (t >= maxTraps()) break;
				if (!SpectatorUnlock.isUnlocked( it.trap )) continue;
				selTraps.get( ti ).add( key( it.trap ) );
				t++;
			}
		}
	}

	/**
	 * 进模式时载入：优先读本地镜像（上次配置/上次存档镜像），没有就置默认。
	 * 续档那条路另有 {@link #restore(Bundle)} 覆盖（以存档为准）。
	 */
	public static void onEnter() {
		String v = SPDSettings.spectatorLoadout();
		if (v == null || v.isEmpty()) {
			defaultSelection();
		} else if (!decode( v )) {
			defaultSelection();   //格式坏了：回默认，不崩
		}
		pruneLocked();
	}

	private static final String BUNDLE_KEY = "spectator_loadout";

	/** 只在该模式下往存档里塞这一段；正常游玩零变化。 */
	public static void store( Bundle bundle ) {
		if (!SpectatorMode.active) return;
		com.watabou.utils.Bundle b = new com.watabou.utils.Bundle();
		for (int ti = 0; ti < TIERS.length; ti++) {
			b.put( "m" + ti, join( selMobs.get( ti ) ) );
			b.put( "t" + ti, join( selTraps.get( ti ) ) );
		}
		bundle.put( BUNDLE_KEY, b );
	}

	/**
	 * 续档时以存档里的配装为准。
	 *
	 * 玩家口径 2026-10-10（选项 A）：**老存档没有这一段**（配装功能 2026-10-09 上线前建的档）时，
	 * 不再「保持 onEnter() 载入的那份」—— 那份来自全局镜像（你最近配的套装），续档会把它灌进旧档，
	 * 表现成"旧存档背包被新配装改掉"。改成回**默认配装**（自动填满已解锁项）：与手动配置无关、可预期。
	 */
	public static void restore( Bundle bundle ) {
		if (!SpectatorMode.active) return;
		if (!bundle.contains( BUNDLE_KEY )) {
			defaultSelection();
			pruneLocked();
			return;
		}
		com.watabou.utils.Bundle b = bundle.getBundle( BUNDLE_KEY );
		for (int ti = 0; ti < TIERS.length; ti++) {
			selMobs.get( ti ).clear();
			selTraps.get( ti ).clear();
			for (String s : split( b.getString( "m" + ti ) )) selMobs.get( ti ).add( s );
			for (String s : split( b.getString( "t" + ti ) )) selTraps.get( ti ).add( s );
		}
		pruneLocked();
	}

	/** 即时写本地镜像（配装一改动就调，切屏不丢）。 */
	public static void mirror() {
		if (!SpectatorMode.active) return;
		SPDSettings.spectatorLoadout( encode() );
	}

	private static String join( LinkedHashSet<String> set ) {
		StringBuilder b = new StringBuilder();
		for (String s : set) {
			if (b.length() > 0) b.append( "," );
			b.append( s );
		}
		return b.toString();
	}

	private static List<String> split( String s ) {
		List<String> r = new ArrayList<>();
		if (s == null || s.isEmpty()) return r;
		for (String p : s.split( "," )) if (!p.isEmpty()) r.add( p );
		return r;
	}

	private static String encode() {
		StringBuilder b = new StringBuilder();
		for (int ti = 0; ti < TIERS.length; ti++) {
			if (ti > 0) b.append( "|" );
			b.append( TIERS[ti] ).append( "=" ).append( join( selMobs.get( ti ) ) )
					.append( ":" ).append( join( selTraps.get( ti ) ) );
		}
		return b.toString();
	}

	/** 解析镜像串；格式异常返回 false（调用方回默认）。 */
	private static boolean decode( String v ) {
		try {
			String[] tiers = v.split( "\\|" );
			if (tiers.length != TIERS.length) return false;
			for (String seg : tiers) {
				int eq = seg.indexOf( '=' );
				if (eq < 0) return false;
				int depth = Integer.parseInt( seg.substring( 0, eq ).trim() );
				int ti = tierOf( depth );
				if (ti < 0) return false;
				String body = seg.substring( eq + 1 );
				int col = body.indexOf( ':' );
				String mPart = col < 0 ? body : body.substring( 0, col );
				String tPart = col < 0 ? "" : body.substring( col + 1 );
				selMobs.get( ti ).clear();
				selTraps.get( ti ).clear();
				for (String s : split( mPart )) selMobs.get( ti ).add( s );
				for (String s : split( tPart )) selTraps.get( ti ).add( s );
			}
			return true;
		} catch (Exception e) {
			return false;
		}
	}
}
