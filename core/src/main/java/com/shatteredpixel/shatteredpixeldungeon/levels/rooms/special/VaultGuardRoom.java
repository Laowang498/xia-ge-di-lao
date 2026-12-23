/*
 * 次级BOSS库房：仅出现在指定非广袤层，25% 概率刷新。
 * 需黑钥匙(BlackKey)开门，房内有宝库守卫机器人与大量奖励。
 * 门视觉复用普通锁门(LOCKED_DOOR)，但通过 level.blackLockedDoors 标记，仅黑钥匙可开。
 *
 * 布局（12×12，内部10×10）：
 *  - 离门最远格 = 守卫刷新点
 *  - 守卫左/右（facing 两侧）：金宝箱 / 水晶宝箱
 *  - 守卫朝门方向：水晶钥匙（近）→ 金钥匙（更近门）
 *  - 其余内部空位随机分散：金币4~6堆(总450~650)、2~3随机物品、1随机卷轴、2随机武器/防具；
 *    另有额外追加（各占一个散落空位）：升级套件10%、诸葛连弩4%(女猎手15%)
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.BlackKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class VaultGuardRoom extends SpecialRoom {

	//刷新概率（每个符合条件的楼层）
	private static final float SPAWN_CHANCE = 0.25f;

	//门所在格 + 由房间中心指向门外的方向（paint 时记下，钥匙推迟到整层画完再投放）
	private int doorCell = -1;
	private int outX, outY;

	//允许出现的深度
	private static boolean onAllowedDepth(){
		switch (Dungeon.depth){
			case 8: case 9:
			case 13: case 14:
			case 17: case 18: case 19:
				return true;
			default:
				return false;
		}
	}

	public static boolean shouldSpawn( Level.Feeling feeling ){
		//试炼之地（2026-10-31）：连续 18 层固定两处 ——
		//第 8 层普通库房，第 11 层精英库房。
		//试炼普通层全是广袤层，所以必须在这里绕过下面的 LARGE 排除。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			return Dungeon.depth == 8 || Dungeon.depth == 11;
		}
		//观察者模式（玩家口径 2026-10-31）：不刷次级 BOSS 房「库房守卫房」，普通游玩照旧。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return false;
		//13层、19层必定刷新
		if (Dungeon.depth == 13 || Dungeon.depth == 19) return true;
		return onAllowedDepth()
				&& feeling != Level.Feeling.LARGE  //非广袤层
				&& Random.Float() < SPAWN_CHANCE;
	}

	@Override
	public int minWidth() { return 12; }
	@Override
	public int maxWidth() { return 12; }
	@Override
	public int minHeight() { return 12; }
	@Override
	public int maxHeight() { return 12; }

	@Override
	public void paint( Level level ) {

		int w = level.width();
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Door entrance = entrance();
		//锁门（视觉复用普通锁门）；标记为黑锁门，仅黑钥匙可开
		entrance.set( Door.Type.LOCKED );
		int doorCell = entrance.x + entrance.y * w;
		level.blackLockedDoors.add( doorCell );

		//黑钥匙的落点只在这里记下，真正投放推迟到整层房间全部绘制完
		//（RegularLevel.build() 末尾调 placeKeyOutside）：
		//房间绘制顺序是 Random.shuffle 的，门口外的走廊要等它的连接房（TunnelRoom）绘制时才铺地，
		//本房间先画时门外还全是 WALL —— 以前会退回 addItemToSpawn 随机落地，
		//钥匙就有概率刷进锁着的房内，变成"钥匙在里面、门得用钥匙开"的死锁。
		int cx = center().x, cy = center().y;
		this.doorCell = doorCell;
		this.outX = Integer.signum( entrance.x - cx );
		this.outY = Integer.signum( entrance.y - cy );
		if (outX == 0 && outY == 0){ outX = 1; }

		//===== 布局 =====
		int x0 = left + 1, x1 = right - 1;
		int y0 = top + 1, y1 = bottom - 1;

		//守卫刷新点 = 离门最远的内部格（门对面墙中心）
		int bx, by;
		if (entrance.y == top){
			bx = (x0 + x1) / 2; by = y1;
		} else if (entrance.y == bottom){
			bx = (x0 + x1) / 2; by = y0;
		} else if (entrance.x == left){
			bx = x1; by = (y0 + y1) / 2;
		} else {
			bx = x0; by = (y0 + y1) / 2;
		}
		int bossCell = bx + by * w;

		//守卫朝门方向的 facing
		int fx = Integer.signum( entrance.x - bx );
		int fy = Integer.signum( entrance.y - by );
		//facing 的左手/右手方向
		int lx = fy, ly = -fx;
		int rx = -fy, ry = fx;

		//守卫左：金宝箱；守卫右：水晶宝箱
		int goldChestCell = (bx + lx) + (by + ly) * w;
		int crystChestCell = (bx + rx) + (by + ry) * w;

		//守卫前方（朝门）：水晶钥匙(近)、金钥匙(更近门)
		int crystalKeyCell = (bx + fx) + (by + fy) * w;
		int goldKeyCell = (bx + 2*fx) + (by + 2*fy) * w;

		//===== 掉落放置 =====

		//已占用格集合（守卫刷新点+各落点），保证四个落点互不重复：
		//Level.drop 对已有宝箱类堆(LOCKED_CHEST/CRYSTAL_CHEST)的格子会把物品随机重定向到相邻格，
		//而生成期 passable/avoid 尚未重建（全false），该重定向循环永不停止，必须避免落点撞车
		ArrayList<Integer> occupied = new ArrayList<>();
		occupied.add( bossCell );

		//金宝箱/水晶宝箱/钥匙落点可能因朝向偏移落在墙格或守卫身体上，
		//统一校正到房间内可通行的空格。
		//注意：必须用 map 实时地形判定——Painter.set 只写 map，passable 要等 buildFlagMaps() 才重建，
		//房间绘制期间 passable 全为 false，用它会永远误判非法而直接返回原始格（可能仍是墙格，导致宝箱卡墙）
		goldChestCell  = findValidDropCell(level, goldChestCell,  occupied);
		occupied.add( goldChestCell );
		crystChestCell = findValidDropCell(level, crystChestCell, occupied);
		occupied.add( crystChestCell );
		goldKeyCell    = findValidDropCell(level, goldKeyCell,    occupied);
		occupied.add( goldKeyCell );
		crystalKeyCell = findValidDropCell(level, crystalKeyCell, occupied);
		occupied.add( crystalKeyCell );

		//水晶宝箱：50% 神器，否则 法杖/戒指 二选一；可升级随便带 1~3 级
		Item crystalTreasure;
		//传奇剑袋：成就「鉴查百剑」解锁后 8% 概率直接产出（本局唯一；未解锁不消耗随机数）
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isLegendarySwordBagUnlocked()
				&& Dungeon.hero != null
				&& Dungeon.hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag.class ) == null
				&& Random.Float() < 0.08f){
			crystalTreasure = new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag();
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(crystalTreasure);
		} else if (Random.Float() < 0.5f){
			crystalTreasure = Generator.random( Generator.Category.ARTIFACT );
		} else {
			crystalTreasure = Random.Float() < 0.5f
					? Generator.random( Generator.Category.WAND )
					: Generator.random( Generator.Category.RING );
		}
		if (crystalTreasure.isUpgradable()){
			crystalTreasure.upgrade( Random.IntRange( 1, 3 ) );
		}

		//金宝箱：2 件随机武器/防具（同一宝箱堆，开箱全数掉落）
		Heap goldHeap = level.drop( randomEquipItem(true), goldChestCell );
		goldHeap.type = Heap.Type.LOCKED_CHEST;
		goldHeap.items.add( randomEquipItem(true) );
		//小魔法斗篷（非施法者职业）：金宝箱 10% 额外追加 1 件（不占用原本的 2 件掉落物池）
		if (!Generator.isCasterClass() && Random.Float() < 0.1f){
			SmallMagicCloak cloak = new SmallMagicCloak();
			cloak.cursed = false;
			cloak.cursedKnown = true;
			goldHeap.items.add( cloak );
		}
		Heap crystalHeap = level.drop( crystalTreasure, crystChestCell );
		crystalHeap.type = Heap.Type.CRYSTAL_CHEST;
		//空手道具·法典：次级BOSS房水晶宝箱专用标记（3% 掉率）
		crystalHeap.minibossCrystalChest = true;
		//超级卷轴：水晶宝箱 10% **额外**掉落（并入该宝箱堆，开箱同得）。
		//全局唯一（本局存档级标记 Dungeon.superScrollCrystalDropped，命中即置位、此后不再出）。
		//判定发生在关卡生成期，RNG 随种子固定，故结果"根据种子决定"，重进同层结果一致。
		//前提同天狗掉落：成就「我爱读书」已解锁（MetaProgress.isSuperScrollUnlocked）。
		if (MetaProgress.isSuperScrollUnlocked() && !Dungeon.superScrollCrystalDropped
				&& Random.Float() < 0.10f){
			crystalHeap.items.add( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll() );
			Dungeon.superScrollCrystalDropped = true;
		}

		//投放钥匙（供开对应宝箱）
		level.drop( new GoldenKey( Dungeon.depth ), goldKeyCell );
		level.drop( new CrystalKey( Dungeon.depth ), crystalKeyCell );

		//===== 其它内部空位散落 =====
		//收集内部空位（排除守卫/宝箱/钥匙已占用）
		ArrayList<Integer> free = new ArrayList<>();
		for (int i = x0; i <= x1; i++){
			for (int j = y0; j <= y1; j++){
				int c = i + j * w;
				if (occupied.contains( c )) continue;
				if (level.map[c] != Terrain.EMPTY) continue;
				free.add( c );
			}
		}

		//金币 4~6 堆，总价值 450~650（随机分散在内部空位）
		int goldTotal = Random.IntRange( 450, 650 );
		int goldPiles = Random.IntRange( 4, 6 );
		int per = goldTotal / goldPiles;
		for (int g = 0; g < goldPiles; g++){
			if (free.isEmpty()) break;
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( new Gold( per ), c );
		}

		//2~3 件随机物品
		int items = Random.IntRange( 2, 3 );
		for (int k = 0; k < items; k++){
			if (free.isEmpty()) break;
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( Generator.random(), c );
		}

		//1 卷随机卷轴
		if (!free.isEmpty()){
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( Generator.random( Generator.Category.SCROLL ), c );
		}

		//2 件随机武器/防具（等级1~3、25%附魔、30%诅咒）
		for (int k = 0; k < 2; k++){
			if (free.isEmpty()) break;
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( randomEquipItem(false), c );
		}

		//小魔法斗篷（非施法者职业）：地面散落处 10% 额外追加 1 件（不占用原本的散落物池）
		if (!Generator.isCasterClass() && Random.Float() < 0.1f && !free.isEmpty()){
			int c = free.remove( Random.Int( free.size() ) );
			SmallMagicCloak cloak = new SmallMagicCloak();
			cloak.cursed = false;
			cloak.cursedKnown = true;
			level.drop( cloak, c );
		}

		//宝石系统：25% 概率刷新随机宝石（高级宝石权重更低），最多 2 个
		if (Random.Float() < 0.25f){
			int gems = Random.IntRange( 1, 2 );
			for (int k = 0; k < gems; k++){
				if (free.isEmpty()) break;
				int c = free.remove( Random.Int( free.size() ) );
				level.drop( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem(), c );
			}
		}

		//诸葛连弩：次级BOSS房地面 4%（女猎手 15%）刷新
		float zhugeChance = (Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS)
				? 0.15f : 0.04f;
		if (Random.Float() < zhugeChance && !free.isEmpty()){
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow(), c );
		}

		//升级套件：次级BOSS房地面 10% 额外追加（不占用原本的散落物池）
		if (Random.Float() < 0.10f && !free.isEmpty()){
			int c = free.remove( Random.Int( free.size() ) );
			level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit(), c );
		}

		//次级BOSS替换：50%（破败城市 75%）为亡灵女王，其余为库房守卫机器人。
		//守卫机器人刷新在离门最远格；限定只能在房间内战斗（不追出房间）。
		float queenChance = Dungeon.ruinedCityPrison() ? 0.75f : 0.50f;
		float guardRoll = Random.Float();
		if (guardRoll < queenChance) {
			UndeadQueen queen = new UndeadQueen();
			queen.pos = bossCell;
			//传入房间边界：技能5「灵魂锁链」的四角锚点用（不移动女王位置）
			queen.setVaultBounds( left, top, right, bottom );
			level.mobs.add( queen );
			//女王专属机制：房间内随机放 4 座装饰墓碑（女王血量首次低于 75% 时触发）
			placeTombstones( level, x0, x1, y0, y1, occupied, w );
		} else if (guardRoll < queenChance + (1f - queenChance) * 0.5f) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver door = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver();
			door.pos = bossCell;
			door.setVaultBounds(left, top, right, bottom);
			level.mobs.add(door);
		} else {
			VaultGuardRobot guard = new VaultGuardRobot();
			guard.pos = bossCell;
			guard.setVaultBounds( left, top, right, bottom );
			level.mobs.add( guard );
		}
	}

	/**
	 * 黑钥匙落点（整层房间全部绘制完、地形已定型后由 RegularLevel.build() 调用）。
	 * 先试门正外方 1~3 格（门外走廊这时才是最终地形），再全图找离门最近的房间外可走格；
	 * 绝不退回 addItemToSpawn 随机落地 —— 那会把钥匙扔进锁着的房内造成死锁。
	 */
	public void placeKeyOutside( Level level ) {
		if (doorCell == -1) return;
		int w = level.width();
		int cell = -1;
		for (int step = 1; step <= 3 && cell == -1; step++){
			int c = doorCell + outX * step + outY * step * w;
			if (isKeyCell( level, c )) cell = c;
		}
		if (cell == -1){
			//兜底：全图离门最近的房间外可走格（房间是连通图的一部分，一定存在）
			int best = Integer.MAX_VALUE;
			int dx = doorCell % w, dy = doorCell / w;
			for (int c = 0; c < level.length(); c++){
				if (!isKeyCell( level, c )) continue;
				int d = Math.abs( c % w - dx ) + Math.abs( c / w - dy );
				if (d < best){ best = d; cell = c; }
			}
		}
		if (cell == -1) return;
		level.drop( new BlackKey( Dungeon.depth ), cell );
	}

	/** 钥匙可落格：地图内、本房间外的可走格（用 Terrain.flags 判定，passable[] 要到 buildFlagMaps 才重建）。 */
	private boolean isKeyCell( Level level, int c ) {
		if (!level.insideMap( c )) return false;
		int x = c % level.width(), y = c / level.width();
		if (x >= left && x <= right && y >= top && y <= bottom) return false;
		return (Terrain.flags[level.map[c]] & Terrain.PASSABLE) != 0;
	}

	/** 次级BOSS房装饰墓碑：房间内部随机 4 格空地（不压女王/宝箱/钥匙/已散落物品）。
	 *  堆不可互动、不挡路，触发逻辑全在 UndeadQueen（按 Type.TOMBSTONE 反查剩余墓碑）。 */
	private void placeTombstones( Level level, int x0, int x1, int y0, int y1,
								  ArrayList<Integer> occupied, int w ) {
		ArrayList<Integer> spots = new ArrayList<>();
		for (int i = x0; i <= x1; i++){
			for (int j = y0; j <= y1; j++){
				int c = i + j * w;
				if (occupied.contains( c )) continue;
				if (level.map[c] != Terrain.EMPTY) continue;
				if (level.heaps.get( c ) != null) continue;
				spots.add( c );
			}
		}
		for (int k = 0; k < 4 && !spots.isEmpty(); k++){
			int c = spots.remove( Random.Int( spots.size() ) );
			Heap tomb = new Heap();
			tomb.type = Heap.Type.TOMBSTONE;
			tomb.pos = c;
			level.heaps.put( c, tomb );
		}
	}

	//校正落点：指定格非法（越界/非空地/已占用）时，以期望落点为中心逐层向外找最近合法格；
	//仍找不到则扫描整个房间内部，最后才返回期望落点本身。
	//注意：必须用 map 实时地形判定，不能用 passable——生成期 passable 尚未重建（全false）
	private int findValidDropCell(Level level, int preferred, ArrayList<Integer> occupied) {
		if (isValidDropCell(level, preferred, occupied)) return preferred;
		//以期望落点为中心，逐层向外找最近的合法空格
		int w = level.width();
		for (int radius = 1; radius <= 5; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int c = preferred + dx + dy * w;
					if (isValidDropCell(level, c, occupied)) return c;
				}
			}
		}
		//兜底：扫描整个房间内部（10×10，扣除守卫与已占用落点后必有大量空格）
		for (int i = left + 1; i <= right - 1; i++){
			for (int j = top + 1; j <= bottom - 1; j++){
				int c = i + j * w;
				if (isValidDropCell(level, c, occupied)) return c;
			}
		}
		return preferred; // 极端兜底（不可达）
	}

	private boolean isValidDropCell(Level level, int cell, ArrayList<Integer> occupied){
		//必须落在本房间内部（防止校正到房间外走廊/相邻房间），且为实时空地、未被占用
		int x = cell % level.width();
		int y = cell / level.width();
		return level.insideMap(cell)
				&& x >= left + 1 && x <= right - 1
				&& y >= top + 1 && y <= bottom - 1
				&& level.map[cell] == Terrain.EMPTY
				&& !occupied.contains(cell);
	}

	//生成一件随机武器/防具：按层生成约1~3级；25%附魔、30%诅咒（武器走默认权重路径）
	private static Item randomEquipItem(boolean goldChest){
		Item it = Random.Float() < 0.5f
				? Generator.randomUsingDefaults( Generator.Category.WEAPON )
				: Generator.random( Generator.Category.ARMOR );

		//神圣之剑：次级 BOSS 房金宝箱中 3% 概率产出（牧师 7%）；前提背包内无神王之剑
		if (goldChest && it instanceof MeleeWeapon){
			float holyChance = (Dungeon.hero != null
					&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.CLERIC)
					? 0.07f : 0.03f;
			//新手保护机制（2026-10-15）：前 3 局一阶神圣之剑产出概率相对提升 15%
			if (MetaProgress.newbieProtectionActive()) holyChance *= 1.15f;
			Item replaced = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword
					.maybeReplaceWeapon(it, holyChance);
			if (replaced != it) it = replaced;
		}

		//噬血剑：3 阶段（11 层）后的次级 BOSS 房金宝箱 3% 概率产出（用户口径 2026-11-04）
		if (goldChest && it instanceof MeleeWeapon && Dungeon.depth >= 11){
			Item replaced = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword
					.maybeReplaceWeapon(it, 0.03f);
			if (replaced != it) it = replaced;
		}

		if (goldChest && !(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword)
				&& !(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword)) {
			it = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.maybeReplaceEquipment(it, 0.09f);
		}

		//保底到至少 1 级（本层生成约 1~3 级）
		int lvl = 0;
		if (it instanceof MeleeWeapon){
			lvl = ((MeleeWeapon) it).trueLevel();
		} else if (it instanceof Armor){
			lvl = ((Armor) it).trueLevel();
		}
		if (lvl < 1){
			if (it instanceof MeleeWeapon) ((MeleeWeapon) it).upgrade( 1 - lvl );
			else if (it instanceof Armor)  ((Armor) it).upgrade( 1 - lvl );
		}

		//25% 附魔（武器=附魔，护甲=符纹）
		if (Random.Float() < 0.25f){
			if (it instanceof Weapon) ((Weapon) it).enchant();
			else if (it instanceof Armor)  ((Armor) it).inscribe();
		}

		//30% 诅咒（神圣之剑必定不诅咒）
		if (!(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword)
				&& Random.Float() < 0.30f){
			if (it instanceof Weapon) ((Weapon) it).cursed = true;
			else if (it instanceof Armor)  ((Armor) it).cursed = true;
		}

		return it;
	}
}
