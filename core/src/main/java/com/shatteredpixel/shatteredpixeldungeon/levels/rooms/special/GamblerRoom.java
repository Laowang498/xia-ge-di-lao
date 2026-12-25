/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 赌徒房（战火世界·19层特殊事件房）：
 * - 固定 12列×9行（含四周墙体；内部 10列×7行），与布局图坐标一一对应：
 *   图纸列1..12 → left..left+11、行1..9 → top..top+8；
 * - 左半为商人大厅（第2~5列），右半为怪物决斗场（第7~11列），中间第6列为隔断矮墙：
 *   Terrain.CUSTOM_DECO（只阻挡移动、不遮挡视线）+ 自定义贴图，玩家可隔墙观战；
 * - 决斗场地面按图染色：上半区蓝、下半区红、正中第5行黄线；
 * - 商人站第5列·第5行（大厅内紧靠隔断墙、与门同排）；
 * - 决斗双方是"真怪本体"（全局常规怪+稀有怪，剔除 BOSS/次级BOSS/不可移动/物件），只被打上 duelTeam：
 *   先随机抽红方怪种 A + 数量 n1(1~3)；再遍历所有 B(≠A) 与 n2(1~3)，挑"生命总和、攻击总和"
 *   与红方最接近者作蓝方；仅当 n2>n1 时容差放宽到 30%。命中/闪避由 Mob 层统一，其余属性用真怪原值。
 * - 门只开在左墙（商人大厅侧）：canConnect 仅允许左边缘，具体行由生成器决定（理想为第5行，可能上下浮动）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GamblerMerchant;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;

public class GamblerRoom extends SpecialRoom {

	//固定 12×9（含四周墙体）：与布局图完全一致
	@Override
	public int minWidth() {
		return 12;
	}

	@Override
	public int maxWidth() {
		return 12;
	}

	@Override
	public int minHeight() {
		return 9;
	}

	@Override
	public int maxHeight() {
		return 9;
	}

	//门只开在左墙（商人大厅侧）；具体行由生成器在重叠段内随机决定（理想为图纸第5行）
	@Override
	public boolean canConnect(Point p) {
		return super.canConnect(p) && p.x == left;
	}

	@Override
	public boolean canConnect(int direction) {
		return direction == LEFT && super.canConnect(direction);
	}

	//事件房：不生成水/草/陷阱，保持场景干净
	@Override
	public boolean canPlaceWater(Point p) {
		return false;
	}

	@Override
	public boolean canPlaceGrass(Point p) {
		return false;
	}

	@Override
	public boolean canPlaceTrap(Point p) {
		return false;
	}

	@Override
	public boolean canPlaceItem(Point p, Level l) {
		// 禁止把常规物品/钥匙投放到隔断墙及右侧决斗场内（玩家无法步入）
		return super.canPlaceItem(p, l) && p.x < left + 5;
	}

	@Override
	public boolean canPlaceCharacter(Point p, Level l) {
		return super.canPlaceCharacter(p, l) && p.x < left + 5;
	}

	/** 该格是否位于赌徒房隔断墙及右侧不可步入决斗场内（防止随机全局掉物/实体落入死区）。 */
	public static boolean isInDuelArena(Level level, int cell) {
		if (!(level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)) return false;
		if (cell < 0 || cell >= level.length()) return false;
		com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room =
				((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) level).room(cell);
		if (!(room instanceof GamblerRoom)) return false;
		int x = cell % level.width();
		return x >= room.left + 5;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		//隔断矮墙：图纸第6列（left+5），内部行2..8（top+1..top+7）
		for (int y = top + 1; y <= top + 7; y++) {
			Painter.set( level, left + 5, y, Terrain.CUSTOM_DECO );
		}

		//决斗场染色：蓝区（第7~11列·第2~4行）、红区（第7~11列·第6~8行）、黄线（第7~11列·第5行）
		DyeFloor blue = new DyeFloor( 0.55f, 0.62f, 1.00f );
		blue.setRect( left + 6, top + 1, 5, 3 );
		level.customTiles.add( blue );

		DyeFloor red = new DyeFloor( 1.00f, 0.55f, 0.58f );
		red.setRect( left + 6, top + 5, 5, 3 );
		level.customTiles.add( red );

		DyeFloor line = new DyeFloor( 1.00f, 0.90f, 0.35f );
		line.setRect( left + 6, top + 4, 5, 1 );
		level.customTiles.add( line );

		//隔断矮墙视觉（占位：复用本层套装 RAISED_WALL 贴图，待美术审核后替换专用矮墙贴图）
		DividerWall divider = new DividerWall();
		divider.setRect( left + 5, top + 1, 1, 7 );
		level.customWalls.add( divider );

		//商人：第5列·第5行（大厅内紧靠隔断墙、与门同排）
		GamblerMerchant merchant = new GamblerMerchant();
		merchant.pos = level.pointToCell( new Point( left + 4, top + 4 ) );
		merchant.duelLeft = left + 6;
		merchant.duelTop = top + 1;
		merchant.duelRight = left + 10;
		merchant.duelBottom = top + 7;
		level.mobs.add( merchant );

		//决斗双方：真怪本体（全局常规怪+稀有怪），先红方后蓝方，按属性总和近似配对
		buildDuel( level, merchant );
	}

	//==================== 决斗双方生成与配对 ====================

	/** 候选怪种（含实测属性：生命、平均攻击力）。 */
	private static class Proto {
		final Class<? extends Mob> cls;
		final int hp;
		final float atk;
		Proto( Class<? extends Mob> cls, int hp, float atk ){
			this.cls = cls; this.hp = hp; this.atk = atk;
		}
	}

	/** 需要剔除的"极个别怪"（需水域 / 伪装成宝箱·雕像 / 次级BOSS）：按类简名匹配，避免大量 import。 */
	private static final HashSet<String> BLACKLIST = new HashSet<>( Arrays.asList(
			"Piranha", "PhantomPiranha",                 //需水域
			"Mimic", "GoldenMimic", "EbonyMimic", "CrystalMimic", "ArmoredStatue",  //伪装物件
			"MimicDoppel",                               //拟态怪（草丛伪装态：无碰撞/不索敌，当决斗者只会站着不打，2026-10-15 补剔）
			"SnakeKing", "LegendaryGolem", "XingTian",   //次级BOSS
			"HeadCrab"                                    //寄生/躯壳玩法，行为不可控
	));

	private void buildDuel( Level level, GamblerMerchant merchant ) {

		ArrayList<Proto> pool = buildDuelPool();
		if (pool.size() < 2) {
			merchant.duelExists = false;
			return;
		}

		//红方（A）：随机怪种 + 随机数量 1~3
		Proto A = pool.get( Random.Int( pool.size() ) );
		int n1 = Random.IntRange( 1, 3 );
		float sumHpA  = A.hp  * (float)n1;
		float sumAtkA = A.atk * (float)n1;

		//蓝方（B）：遍历所有异种与数量，挑"生命/攻击总和"最接近者；仅 n2>n1 时容差上限 30%
		Proto bestB = null;
		int bestN2 = 1;
		float bestScore = Float.MAX_VALUE;
		for (Proto B : pool) {
			if (B.cls == A.cls) continue;
			for (int n2 = 1; n2 <= 3; n2++) {
				float sumHpB  = B.hp  * (float)n2;
				float sumAtkB = B.atk * (float)n2;
				float relHp  = Math.abs( sumHpB  - sumHpA  ) / Math.max( 1f, sumHpA );
				float relAtk = Math.abs( sumAtkB - sumAtkA ) / Math.max( 1f, sumAtkA );
				float score = Math.max( relHp, relAtk );
				if (n2 > n1 && score > 0.30f) continue;
				if (score < bestScore) { bestScore = score; bestB = B; bestN2 = n2; }
			}
		}
		if (bestB == null) {   //兜底（理论上 n2<=n1 恒可行）
			for (Proto B : pool) { if (B.cls != A.cls) { bestB = B; break; } }
			bestN2 = 1;
		}
		if (bestB == null) {
			merchant.duelExists = false;
			return;
		}

		//站位：蓝方上半区、红方下半区，各自错行摆放
		int[][] blueCells = { {left + 7, top + 2}, {left + 8, top + 1}, {left + 9, top + 2} };
		int[][] redCells  = { {left + 7, top + 6}, {left + 8, top + 7}, {left + 9, top + 6} };

		boolean ok = true;
		for (int i = 0; i < n1; i++) {
			ok &= spawnDuelist( level, A.cls, GamblerMerchant.TEAM_RED, cellFor( level, redCells, i ) );
		}
		for (int i = 0; i < bestN2; i++) {
			ok &= spawnDuelist( level, bestB.cls, GamblerMerchant.TEAM_BLUE, cellFor( level, blueCells, i ) );
		}

		merchant.duelExists = ok
				&& countTeam( level, GamblerMerchant.TEAM_RED ) > 0
				&& countTeam( level, GamblerMerchant.TEAM_BLUE ) > 0;
	}

	/** 统计本层已放置的某阵营决斗者数量（生成期直接读传入的 level，避免依赖 Dungeon.level 的赋值时机）。 */
	private int countTeam( Level level, int team ) {
		int n = 0;
		for (Mob m : level.mobs) {
			if (m.duelTeam == team) n++;
		}
		return n;
	}

	/** 取第 index 个站位格；越界的兜底到同侧第一格。 */
	private int cellFor( Level level, int[][] cells, int index ) {
		int[] c = cells[ Math.min( index, cells.length - 1 ) ];
		return level.pointToCell( new Point( c[0], c[1] ) );
	}

	/** 生成一只真怪决斗者：保留其全部技能/被动/AI，仅打上阵营标记并免掉落/免经验。 */
	private boolean spawnDuelist( Level level, Class<? extends Mob> proto, int team, int cell ) {
		Mob m;
		try {
			m = Reflection.newInstance( proto );
		} catch (Throwable t) {
			return false;
		}
		if (m == null) return false;

		m.duelTeam = team;
		m.dueling = false;
		m.clearDuelRewards();
		m.alignment = Char.Alignment.NEUTRAL;   //不计击杀/不进英雄阵营判定
		m.pos = cell;
		level.mobs.add( m );
		return true;
	}

	/** 构建可用怪池：全局常规怪 + 稀有怪，剔除 BOSS/次级BOSS/不可移动/物件/静态及黑名单。 */
	@SuppressWarnings("unchecked")
	private ArrayList<Proto> buildDuelPool() {

		LinkedHashSet<Class<?>> raw = new LinkedHashSet<>();
		raw.addAll( Bestiary.REGIONAL.entities() );
		raw.addAll( Bestiary.RARE.entities() );

		ArrayList<Proto> out = new ArrayList<>();
		for (Class<?> c : raw) {
			if (!Mob.class.isAssignableFrom( c )) continue;
			if (BLACKLIST.contains( c.getSimpleName() )) continue;

			Mob m;
			try {
				m = Reflection.newInstance( (Class<? extends Mob>) c );
			} catch (Throwable t) {
				continue;
			}
			if (m == null) continue;

			if (Char.hasProp( m, Char.Property.BOSS )
					|| Char.hasProp( m, Char.Property.MINIBOSS )
					|| Char.hasProp( m, Char.Property.IMMOVABLE )
					|| Char.hasProp( m, Char.Property.OBJECT )
					|| Char.hasProp( m, Char.Property.STATIC )) {
				continue;
			}

			int hp = m.HT;
			float atk = measureAttack( m );
			if (hp <= 0 || atk <= 0) continue;

			out.add( new Proto( (Class<? extends Mob>) c, hp, atk ) );
		}
		return out;
	}

	/** 取怪物平均攻击力：子类纯实现 → 区间捕获（不消耗随机数）→ 单次取值兜底。 */
	private float measureAttack( Mob m ) {
		int[] r = m.displayDamageRange();
		if (r == null || r.length != 2) {
			boolean failed = false;
			Random.beginRangeCapture();
			try {
				m.damageRoll();
			} catch (Throwable t) {
				failed = true;
			} finally {
				r = Random.endRangeCapture();
			}
			if (failed) r = null;
		}
		if (r != null && r.length == 2) {
			return (Math.abs( r[0] ) + Math.abs( r[1] )) / 2f;
		}
		try {
			return Math.max( 1, m.damageRoll() );
		} catch (Throwable t) {
			return 0;
		}
	}

	//==================== 视觉：地面染色 ====================

	/** 地面染色层：以本层地面贴图 + 乘法染色画出蓝/红/黄地块（存档保存颜色）。 */
	public static class DyeFloor extends CustomTilemap {

		{
			texture = Assets.Environment.TILES_WAR;
		}

		private float r, g, b;

		public DyeFloor() {
		}

		public DyeFloor( float r, float g, float b ) {
			this.r = r;
			this.g = g;
			this.b = b;
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			int[] data = new int[tileW * tileH];
			for (int i = 0; i < data.length; i++) {
				data[i] = DungeonTileSheet.FLOOR;
			}
			v.map( data, tileW );
			v.hardlight( r, g, b );
			return v;
		}

		private static final String RED   = "dye_r";
		private static final String GREEN = "dye_g";
		private static final String BLUE  = "dye_b";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( RED, r );
			bundle.put( GREEN, g );
			bundle.put( BLUE, b );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			r = bundle.getFloat( RED );
			g = bundle.getFloat( GREEN );
			b = bundle.getFloat( BLUE );
		}
	}

	//==================== 视觉：隔断矮墙 ====================

	/** 隔断矮墙视觉：只对隔断列（Terrain.CUSTOM_DECO）绘制矮墙贴图，其余格留空。 */
	public static class DividerWall extends CustomTilemap {

		{
			texture = Assets.Environment.TILES_WAR;
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			int[] data = new int[tileW * tileH];
			int i = 0;
			for (int y = 0; y < tileH; y++) {
				int cell = tileX + (tileY + y) * Dungeon.level.width();
				for (int x = 0; x < tileW; x++) {
					data[i] = (Dungeon.level.map[cell] == Terrain.CUSTOM_DECO)
							? DungeonTileSheet.RAISED_WALL : -1;
					cell++;
					i++;
				}
			}
			v.map( data, tileW );
			return v;
		}
	}
}