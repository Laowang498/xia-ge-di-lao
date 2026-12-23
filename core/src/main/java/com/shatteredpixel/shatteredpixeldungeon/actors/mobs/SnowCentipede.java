/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原千足虫·头部（SnowCentipede）——雪原层替换蝇群的 3 段虫身主控单位。
 *
 * 设计口径（用户 2026-10-17 确认，见 docs/雪原怪物/CONSENSUS_雪原怪物.md）：
 *  - 单位构成：1 头 + 2 段躯干（SnowCentipedeSegment），共 3 个独立单位；躯干是"头部挂件"；
 *  - 血量：头 30 / 每段躯干各 30；三者各有独立血条，都可被玩家单独攻击；
 *  - **只有头部攻击**（纯近战咬击，伤害 1~8、命中 10）；**只有击杀头部才给经验（EXP = 9）**；
 *  - 头部攻击范围：**排除"虫身侧"3 格**（正后 + 两个后斜方；两侧都有躯干时只剩上下 2 格）；
 *  - 虫身始终占 3 格相邻格；**直行时为一条 3 格直线，拐弯时折成 L 形**（方案 B：轨迹跟随）；
 *      · 前进（1 回合）：尾段先动、依次补位，最后移动头部（原子重定位）；
 *      · 换位（1 回合，可选动作）：头与「朝虫尾方向紧邻」的躯干互换位置（另一段不动）；
 *  - 头死 → 躯干立即消失；两段躯干皆死 → 头立即死亡；
 *  - 掉落：治疗药水，**本局首次击杀 20%，之后每次 10%，全局至多 3 瓶**。
 *
 * 注意：躯干阵营为 NEUTRAL，故不计入 MobSpawner 的刷怪上限、不被任何 AI 索敌、
 *       死亡不结算经验/掉落/击杀统计（Mob.die() 的击杀结算块由 alignment == ENEMY 门控）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowCentipedeSegmentSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowCentipedeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SnowCentipede extends Mob {

	private static final String SEG_IDS	= "seg_ids";
	private static final String PLACED	= "placed";

	/** 躯干段数（远段索引 1，近段索引 0） */
	private static final int SEGMENTS = 2;

	/** 8 方向的 x/y 偏移（用 x/y 而非 pos±d，杜绝跨行回绕） */
	private static final int[][] DIRS = {
			{ 1,  0}, {-1,  0}, { 0,  1}, { 0, -1},
			{ 1,  1}, {-1, -1}, {-1,  1}, { 1, -1}
	};

	private final int[] segIds = new int[]{ -1, -1 };

	/** 躯干是否已放置（MobSpawner 先 new 再赋 pos，故只能惰性放置） */
	private boolean placed = false;

	/** 防重入：头部死亡时批量清躯干，避免"头死→躯干死→头再死"递归 */
	private boolean clearing = false;

	/** 当前行进方向（由躯干指向头），用于切头部朝向帧 */
	private int facingDx = 1, facingDy = 0;

	//===== 玩家部署版的加血（2026-10-28 玩家口径：头 +10 血、每段躯干 +20 血）=====
	//只对**观察者模式放置的**这一只生效（SpectatorSpawn.spawnAt 调 applyDeployHpBonus）；
	//地图原生的千足虫照旧 30/30/30，一个数都不改。
	private static final int DEPLOY_HEAD_BONUS = 10;
	private static final int DEPLOY_SEGMENT_BONUS = 20;
	/** 部署版每段躯干加的血（0 = 地图原生）。 */
	private int segmentBonusHp = 0;

	/** 部署版加血：头 +10 血，躯干各 +20（躯干在首次 act 才落地，所以只记参数）。 */
	public void applyDeployHpBonus() {
		HT += DEPLOY_HEAD_BONUS;
		HP += DEPLOY_HEAD_BONUS;
		segmentBonusHp = DEPLOY_SEGMENT_BONUS;
	}

	{
		spriteClass = SnowCentipedeSprite.class;

		HP = HT = 30;
		defenseSkill = 1;

		EXP = 9;
		maxLvl = 5;

		// 掉落完全由 rollToDropLoot() 自管（首杀 20% → 之后 10% → 全局 3 瓶）
		loot = null;
		lootChance = 0f;
	}

	//===== 数值 =====

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 8 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 10;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	//===== 行动：首次 act 惰性放置躯干 + 同步朝向 =====

	@Override
	protected boolean act() {
		if (!placed && Dungeon.level != null) {
			placed = true;
			placeSegments();
		}
		syncOrientations();
		return super.act();
	}

	/**
	 * 放置躯干：8 方向按随机序试「头格 + d + 2d」两格可通行。
	 * 全部失败 → 退化为只放 1 段 → 再失败 → 0 段（头独自行动，攻击范围自动放宽）。
	 * 绝不产生断链 / 只放躯干不放头的状态。
	 */
	private void placeSegments() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w, cy = pos / w;

		ArrayList<int[]> dirs = new ArrayList<>();
		for (int[] d : DIRS) dirs.add( d );
		Random.shuffle( dirs );

		for (int[] d : dirs) {
			int x1 = cx + d[0], y1 = cy + d[1];
			int x2 = cx + 2 * d[0], y2 = cy + 2 * d[1];
			if (!insideMap( x1, y1, w, h ) || !insideMap( x2, y2, w, h )) continue;
			int c1 = x1 + y1 * w, c2 = x2 + y2 * w;
			if (!enterable( c1 ) || !enterable( c2 )) continue;
			addSegment( 0, c1 );
			addSegment( 1, c2 );
			return;
		}
		for (int[] d : dirs) {
			int x1 = cx + d[0], y1 = cy + d[1];
			if (!insideMap( x1, y1, w, h )) continue;
			int c1 = x1 + y1 * w;
			if (!enterable( c1 )) continue;
			addSegment( 0, c1 );
			return;
		}
		// 0 段：头部独自行动
	}

	private void addSegment( int idx, int cell ) {
		SnowCentipedeSegment seg = new SnowCentipedeSegment();
		//部署版每段躯干 +20 血（要先于 GameScene.add 定好，血条/上限都读 HT）
		if (segmentBonusHp > 0) {
			seg.HT += segmentBonusHp;
			seg.HP += segmentBonusHp;
		}
		seg.linkTo( this, cell );
		segIds[idx] = seg.id();
		GameScene.add( seg, 0f );
		Dungeon.level.occupyCell( seg );
		SummonTags.markSummoned( seg );   //召唤物口径：雪原千足虫的分身节（2026-10-18 补全召唤物名单）
	}

	private static boolean insideMap( int x, int y, int w, int h ) {
		return x >= 0 && y >= 0 && x < w && y < h;
	}

	/** 目标格是否可进入（可通行、非实心、无其他单位）。 */
	private boolean enterable( int cell ) {
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) return false;
		return Actor.findChar( cell ) == null;
	}

	//===== 移动：原子重定位（方案 B 轨迹跟随） =====

	@Override
	protected boolean getCloser( int target ) {
		if (rooted || target == pos || !Dungeon.level.insideMap( target )) return false;

		int step = nextStep( target );
		if (step != -1 && advanceHead( step )) return true;

		// 前方走不通（含"头想朝虫尾方向走"）→ 用换位掉头（可选动作，1 回合）
		return swapWithSegment();
	}

	@Override
	protected boolean getFurther( int target ) {
		if (rooted || target == pos) return false;

		int step = Dungeon.flee( this, target, Dungeon.level.passable, fieldOfView, true );
		if (step != -1 && advanceHead( step )) return true;
		return swapWithSegment();
	}

	/** 复用原版寻路取"下一步"格；不做 path 缓存（多格重定位下缓存易出隐性 bug）。 */
	private int nextStep( int target ) {
		if (Dungeon.level.adjacent( pos, target )) {
			return enterable( target ) ? target : -1;
		}
		PathFinder.Path path = Dungeon.findPath( this, target, Dungeon.level.passable, fieldOfView, true );
		if (path == null || path.isEmpty()) return -1;
		int first = path.getFirst();
		return enterable( first ) ? first : -1;
	}

	/**
	 * 头部进入 newCell：尾段先动、依次补位，最后移动头部。
	 * 关键点：**目标格只需"头能进"**——中间格（旧头格 / 旧躯干格）本就由自己占用，
	 *         重定位后仍由自己占用，不产生外部冲突，因此不会比普通怪多出阻塞风险。
	 */
	private boolean advanceHead( int newCell ) {
		if (!enterable( newCell )) return false;

		ArrayList<SnowCentipedeSegment> alive = aliveSegments();
		int[] dest = new int[alive.size()];
		int from = pos;
		for (int i = 0; i < alive.size(); i++) {
			dest[i] = from;
			from = alive.get( i ).pos;
		}
		// 由尾向头依次重定位，避免目标格被自己占用
		for (int i = alive.size() - 1; i >= 0; i--) {
			alive.get( i ).relocateTo( dest[i] );
		}
		move( newCell );
		syncOrientations();
		return true;
	}

	/**
	 * 换位：头与「朝虫尾方向紧邻」的躯干互换位置（1 回合，另一段不动）。
	 * 采用原子交换（不走 Char.move，避免瞬时双占用引起的副作用）。
	 */
	private boolean swapWithSegment() {
		SnowCentipedeSegment seg = nearestSegment();
		if (seg == null) return false;

		int h = pos, s = seg.pos;
		if (!Dungeon.level.adjacent( h, s )) return false;

		pos = s;
		seg.relocateTo( h );
		Dungeon.level.occupyCell( this );
		// 头部精灵的位置交给引擎的 moveSprite() 处理（换位后 Hunting.act 会调它），此处不 place，避免双重补间
		syncOrientations();
		return true;
	}

	//===== 攻击范围：排除「虫身侧」3 格 =====

	@Override
	protected boolean canAttack( Char enemy ) {
		if (enemy == null) return false;
		return super.canAttack( enemy ) && inAttackFan( enemy.pos );
	}

	/**
	 * 「虫身侧」= 对每个**紧邻躯干**，其方向 d 及其 ±45° 共 3 格取并集。
	 * 由该规则自然得到：头在最前/最后 → 5 格；头在中段 → 上下 2 格；斜向同理。
	 * 一律用 x/y 差值比较，**禁止跨行 pos±1**（防越界回绕，对照本项目 BUG 196）。
	 */
	private boolean inAttackFan( int cell ) {
		if (Dungeon.level == null) return true;
		int w = Dungeon.level.width();
		int hx = pos % w, hy = pos / w;
		int ox = cell % w, oy = cell / w;
		int dx = Integer.signum( ox - hx ), dy = Integer.signum( oy - hy );
		if (dx == 0 && dy == 0) return false;

		for (SnowCentipedeSegment s : aliveSegments()) {
			if (!Dungeon.level.adjacent( pos, s.pos )) continue;
			int sx = s.pos % w, sy = s.pos / w;
			int bx = Integer.signum( sx - hx ), by = Integer.signum( sy - hy );

			if (dx == bx && dy == by) return false;							// 正后
			if (bx != 0 && by == 0 && dx == bx && Math.abs( dy ) == 1) return false;	// 后斜（水平躯干）
			if (bx == 0 && by != 0 && dy == by && Math.abs( dx ) == 1) return false;	// 后斜（垂直躯干）
			if (bx != 0 && by != 0 && ((dx == bx && dy == 0) || (dx == 0 && dy == by))) return false;	// 后斜（对角躯干）
		}
		return true;	// 无紧邻躯干（含躯干全灭）→ 不限方向
	}

	//===== 躯干链接 =====

	/** 存活躯干，按「离头由近到远」排列（segIds 顺序即为近→远）。 */
	private ArrayList<SnowCentipedeSegment> aliveSegments() {
		ArrayList<SnowCentipedeSegment> list = new ArrayList<>();
		if (Dungeon.level == null) return list;
		for (int id : segIds) {
			if (id < 0) continue;
			Actor a = Actor.findById( id );
			if (a instanceof SnowCentipedeSegment && ((SnowCentipedeSegment) a).isAlive()) {
				list.add( (SnowCentipedeSegment) a );
			}
		}
		return list;
	}

	private SnowCentipedeSegment nearestSegment() {
		for (SnowCentipedeSegment s : aliveSegments()) {
			if (Dungeon.level.adjacent( pos, s.pos )) return s;
		}
		return null;
	}

	/** 躯干死亡回调：清空槽位；两段皆亡 → 头部立即死亡。 */
	public void onSegmentDied( SnowCentipedeSegment seg ) {
		int id = seg.id();
		for (int i = 0; i < segIds.length; i++) {
			if (segIds[i] == id) segIds[i] = -1;
		}
		if (!clearing && isAlive() && aliveSegments().isEmpty()) {
			die( null );
		}
	}

	/** 头部死亡：躯干立即消失（NEUTRAL ⇒ 不给经验、不掉落、不计数）。 */
	private void killSegments() {
		if (clearing) return;
		clearing = true;
		for (SnowCentipedeSegment s : aliveSegments()) {
			s.die( null );
		}
		clearing = false;
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		killSegments();
	}

	@Override
	public void destroy() {
		super.destroy();
		killSegments();
	}

	//===== 掉落：首杀 20% → 之后 10% → 全局 3 瓶 =====

	@Override
	public void rollToDropLoot() {
		// 保留财富戒指 / 幸运附魔等原版额外掉落口（主掉落因 loot=null 为空）
		super.rollToDropLoot();

		Dungeon.LimitedDrops dl = Dungeon.LimitedDrops.SNOW_CENTIPEDE_HP;
		if (dl.count >= 3) return;						// 一局至多 3 瓶

		float chance = (dl.count == 0) ? 0.20f : 0.10f;	// 本局首杀 20%，之后 10%
		if (Random.Float() < chance) {
			dl.count++;
			Dungeon.level.drop( new PotionOfHealing(), pos ).sprite.drop( pos );
		}
	}

	//===== 朝向同步 =====

	private void syncOrientations() {
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int hx = pos % w, hy = pos / w;

		ArrayList<SnowCentipedeSegment> alive = aliveSegments();

		if (!alive.isEmpty() && Dungeon.level.adjacent( pos, alive.get( 0 ).pos )) {
			int sx = alive.get( 0 ).pos % w, sy = alive.get( 0 ).pos / w;
			facingDx = Integer.signum( hx - sx );
			facingDy = Integer.signum( hy - sy );
		}
		if (sprite instanceof SnowCentipedeSprite) {
			((SnowCentipedeSprite) sprite).setOrientation( headIndex( facingDx, facingDy ) );
		}
		for (int i = 0; i < alive.size(); i++) {
			SnowCentipedeSegment s = alive.get( i );
			int sx = s.pos % w, sy = s.pos / w;

			// 朝头一侧的邻居（近段=头；远段=前一段）→ 该方向即头部朝向口径
			int fwdPos = (i == 0) ? pos : alive.get( i - 1 ).pos;
			int dFwd = headIndex( (fwdPos % w) - sx, (fwdPos / w) - sy );

			int vi;
			if (i + 1 < alive.size()) {
				// 朝尾一侧的邻居 → 由「前邻+后邻」二元组选直行/弯折变体
				int bwdPos = alive.get( i + 1 ).pos;
				int dBwd = headIndex( (bwdPos % w) - sx, (bwdPos / w) - sy );
				vi = variantIndex( dFwd, dBwd );
			} else {
				// 尾段只有一侧邻居 → 取「朝向该邻居的轴线直行」变体
				vi = tailVariant( dFwd );
			}
			if (s.sprite instanceof SnowCentipedeSegmentSprite) {
				((SnowCentipedeSegmentSprite) s.sprite).setVariant( vi );
			}
		}
	}

	/** 方向 → 头部朝向帧索引（见 TASK §2.1）。 */
	public static int headIndex( int dx, int dy ) {
		dx = Integer.signum( dx );
		dy = Integer.signum( dy );
		if (dx > 0 && dy == 0) return 0;	// 右
		if (dx < 0 && dy == 0) return 1;	// 左
		if (dx == 0 && dy > 0) return 2;	// 下
		if (dx == 0 && dy < 0) return 3;	// 上
		if (dx > 0) return (dy > 0) ? 4 : 7;	// 右下 / 右上
		return (dy > 0) ? 6 : 5;			// 左下 / 左上
	}

	/**
	 * 躯干变体方向对表：下标 = 变体号，与生成器 `_gen_centipede_segment_v5.py` 的 VPAIRS 一一对应。
	 * 0..3 直行 / 4..19 弯折 45° 与 90° / 20..27 弯折 135°（28..35 尾cap 预留未用）。
	 */
	private static final int[][] VPAIRS = {
			{0, 1}, {2, 3}, {4, 5}, {6, 7},
			{0, 2}, {0, 3}, {0, 4}, {0, 7}, {1, 2}, {1, 3}, {1, 5}, {1, 6},
			{2, 4}, {2, 6}, {3, 5}, {3, 7}, {4, 6}, {4, 7}, {5, 6}, {5, 7},
			{0, 5}, {0, 6}, {1, 4}, {1, 7}, {2, 5}, {2, 7}, {3, 4}, {3, 6}
	};

	/** 方向取反（0↔1 / 2↔3 / 4↔5 / 6↔7）。 */
	private static final int[] OPP = { 1, 0, 3, 2, 5, 4, 7, 6 };

	/** 两个邻居方向（无序）→ 躯干变体号；找不到一律回落到 0。 */
	public static int variantIndex( int a, int b ) {
		int lo = Math.min( a, b ), hi = Math.max( a, b );
		for (int v = 0; v < VPAIRS.length; v++) {
			if (VPAIRS[v][0] == lo && VPAIRS[v][1] == hi) return v;
		}
		return 0;
	}

	/** 尾段只有一个邻居 → 取「朝向该邻居的轴线直行」变体号。 */
	public static int tailVariant( int d ) {
		return variantIndex( d, OPP[d] );
	}

	//===== 存档 =====

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SEG_IDS, segIds );
		bundle.put( PLACED, placed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		placed = bundle.contains( PLACED ) ? bundle.getBoolean( PLACED ) : true;

		if (bundle.contains( SEG_IDS )) {
			int[] ids = bundle.getIntArray( SEG_IDS );
			if (ids != null) {
				for (int i = 0; i < Math.min( ids.length, segIds.length ); i++) {
					segIds[i] = ids[i];
				}
			}
		}
	}
}
