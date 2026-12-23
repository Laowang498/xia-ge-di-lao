/*
 * 宝可梦模式·开放地图房间放置器
 *
 * 在 64×64 开放地形的四个象限里，贴着中心十字主走廊开凿矩形房间口袋：
 *  - 商店（Dungeon.shopOnLevel()）
 *  - 特殊房（SpecialRoom.createRoom()）
 *  - 密室（SecretRoom.createRoom()）
 *  - 事件房（DarkRealm / MuscleGuard / VaultGuard / RatKingProperty /
 *    Question / DemonHuman / Capsule / ElfTree / CagedGululu）
 *
 * 设计约束：
 *  - 房间外框（含 1 格墙）绝不覆盖中心广场、四向主走廊、四边楼梯落脚区；
 *  - 每个房间只开 1 格门，门直接贴主走廊（必要时把门外 1 格补成空地）；
 *  - 门坐标放进 room.connected，保证 SpecialRoom.entrance() 非空；
 *  - room.paint() 抛异常时跳过该房间，不阻塞整层。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ArmoryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CapsuleRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DarkRealmRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonHumanRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ElfTreeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MuscleGuardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.PitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.QuestionRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.VaultGuardRoom;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class PokemonRoomPlacer {

	/** 房间外框离地图边缘至少留 1 格，保证 updateCellFlags 的 8 邻域不越界。 */
	private static final int MAP_MARGIN = 1;
	/** 单个房间的拒绝采样次数上限。 */
	private static final int PLACE_ATTEMPTS = 80;

	private PokemonRoomPlacer(){}

	/**
	 * 在开放地图上放置商店/特殊房/密室/事件房，并建立 roomEntrance / roomExit 伪房间。
	 *
	 * @param level   目标开放关卡（rooms 必须已初始化）
	 * @param entrance 中心出生格
	 * @param exits   四边楼梯格（上、下、左、右）
	 */
	public static void placeRooms( PokemonOpenLevel level, int entrance, int[] exits ){
		if (level == null || level.map == null || level.width() <= 0 || level.height() <= 0){
			return;
		}

		ArrayList<Room> pending = new ArrayList<>();
		try {
			collectRooms( pending );
		} catch (RuntimeException e){
			log( "collectRooms failed: " + e.getClass().getSimpleName() );
		}

		ArrayList<Room> placed = new ArrayList<>();
		for (Room room : pending){
			if (room == null) continue;
			try {
				if (tryPlace( level, room, placed )){
					placed.add( room );
				} else {
					log( "skip room (no pocket): " + room.getClass().getSimpleName() );
				}
			} catch (RuntimeException e){
				log( "skip room (place failed): " + room.getClass().getSimpleName()
						+ " / " + e.getClass().getSimpleName() );
			}
		}

		//与 RegularLevel.build() 末尾同口径：钥匙类事件房的门可能先于门外走廊绘制，
		//必须在整层画完后统一投放钥匙，避免钥匙被关进锁房形成死锁。
		for (Room room : level.roomList()){
			try {
				if (room instanceof VaultGuardRoom){
					((VaultGuardRoom) room).placeKeyOutside( level );
				} else if (room instanceof RatKingPropertyRoom){
					((RatKingPropertyRoom) room).placeKeyOutside( level );
				} else if (room instanceof DemonHumanRoom){
					((DemonHumanRoom) room).placeKeyOutside( level );
				}
			} catch (RuntimeException e){
				log( "placeKeyOutside failed: " + room.getClass().getSimpleName() );
			}
		}

		registerLockedRooms( level );

		placePseudoRooms( level, entrance, exits );
	}

	//==================== 房间清单 ====================

	private static void collectRooms( ArrayList<Room> pending ){

		if (Dungeon.shopOnLevel()){
			pending.add( new ShopRoom() );
		}

		//特殊房：先初始化本层池，再按 2~3 间抽取。
		//CagedGululuRoom 与 RegularLevel.initRooms 同口径：出现时顶掉军械库房。
		int specials = Random.IntRange( 2, 3 );
		SpecialRoom.initForFloor();
		boolean cagedGululu = CagedGululuRoom.shouldSpawn()
				&& SpecialRoom.floorSpecials.remove( ArmoryRoom.class );
		if (cagedGululu){
			pending.add( new CagedGululuRoom() );
		}
		for (int i = cagedGululu ? 1 : 0; i < specials; i++){
			SpecialRoom s = SpecialRoom.createRoom();
			if (s == null) continue;
			//PitRoom 的上半部分只是坑道入口，按原版口径补一间
			if (s instanceof PitRoom) specials++;
			pending.add( s );
		}

		//密室：1~2 间（深度 1 层原版口径为 0）
		int secrets = Math.min( 2, Math.max( 0, SecretRoom.secretsForFloor( Dungeon.depth ) ) );
		for (int i = 0; i < secrets; i++){
			SecretRoom s = SecretRoom.createRoom();
			if (s != null) pending.add( s );
		}

		//事件房：全部沿用各自 shouldSpawn() 的既有概率/深度判定
		if (NecromancerTalentFuncs.shouldSpawnDarkRealm()) pending.add( new DarkRealmRoom() );
		if (MuscleGuardRoom.shouldSpawn()) pending.add( new MuscleGuardRoom() );
		if (VaultGuardRoom.shouldSpawn( Level.Feeling.NONE )) pending.add( new VaultGuardRoom() );
		if (RatKingPropertyRoom.shouldSpawn()) pending.add( new RatKingPropertyRoom() );
		if (QuestionRoom.shouldSpawn()) pending.add( new QuestionRoom() );
		if (DemonHumanRoom.shouldSpawn()) pending.add( new DemonHumanRoom() );
		if (CapsuleRoom.shouldSpawn()) pending.add( new CapsuleRoom() );
		if (ElfTreeRoom.shouldSpawn()) pending.add( new ElfTreeRoom() );
	}

	//==================== 单个房间放置 ====================

	private static boolean tryPlace( PokemonOpenLevel level, Room room, ArrayList<Room> placed ){

		if (!room.setSize()){
			//固定尺寸/极小尺寸房间的兜底
			int w = room.minWidth();
			int h = room.minHeight();
			if (w <= 0 || h <= 0) return false;
			if (!room.forceSize( w, h )) return false;
		}

		int rw = room.width();
		int rh = room.height();
		if (rw < 3 || rh < 3) return false;

		ArrayList<int[]> slots = candidateSlots( level, rw, rh );
		if (slots.isEmpty()) return false;

		for (int attempt = 0; attempt < PLACE_ATTEMPTS; attempt++){
			int[] slot = slots.get( Random.Int( slots.size() ) );
			int[] rect = slotRect( level, slot, rw, rh );
			if (rect == null) continue;
			int left = rect[0], top = rect[1], right = rect[2], bottom = rect[3];

			if (!rectAllowed( level, left, top, right, bottom, placed )) continue;

			int[] door = chooseDoor( level, slot, left, top, right, bottom );
			if (door == null) continue;
			int doorX = door[0], doorY = door[1], outX = door[2], outY = door[3];

			//落位前先确认门外 1 格是主走廊空地（否则不开这个门）
			int outside = (doorX + outX) + (doorY + outY) * level.width();
			if (!inside( outside, level.length() )) continue;
			if (!isOpenTerrain( level.map[outside] )) continue;

			room.set( left, top, right, bottom );

			Room.Door roomDoor = new Room.Door( doorX, doorY );
			PseudoConnectorRoom connector = new PseudoConnectorRoom();
			room.connected.clear();
			room.connected.put( connector, roomDoor );
			connector.connected.put( room, roomDoor );

			try {
				room.paint( level );
			} catch (RuntimeException e){
				log( "paint failed: " + room.getClass().getSimpleName()
						+ " / " + e.getClass().getSimpleName() );
				return false;
			}

			//门已由房间 paint 决定类型（EMPTY/LOCKED/REGULAR/...），最后再写地形
			paintDoor( level, doorX, doorY, roomDoor.type );
			level.addRoom( room );
			return true;
		}

		return false;
	}

	/**
	 * 8 个贴主走廊的槽位：{方向, 主轴符号, 垂直轴象限}
	 * 方向 0 = 贴竖直走廊；1 = 贴水平走廊。
	 * 主轴符号：竖直走廊 -1 房间在左 / +1 房间在右；水平走廊 -1 房间在上 / +1 房间在下。
	 * 垂直轴象限：0 = 中心上方/左侧，1 = 中心下方/右侧。
	 */
	private static ArrayList<int[]> candidateSlots( PokemonOpenLevel level, int rw, int rh ){
		ArrayList<int[]> slots = new ArrayList<>();
		int w = level.width();
		int h = level.height();
		int cx = w / 2;
		int cy = h / 2;

		//贴竖直走廊：left/right 固定，top 在上下两个象限里随机
		if (cx - 2 - rw + 1 >= MAP_MARGIN){
			slots.add( new int[]{ 0, -1, 0 } );
			slots.add( new int[]{ 0, -1, 1 } );
		}
		if (cx + 2 + rw - 1 <= w - 1 - MAP_MARGIN){
			slots.add( new int[]{ 0, 1, 0 } );
			slots.add( new int[]{ 0, 1, 1 } );
		}
		//贴水平走廊：top/bottom 固定，left 在左右两个象限里随机
		if (cy - 2 - rh + 1 >= MAP_MARGIN){
			slots.add( new int[]{ 1, -1, 0 } );
			slots.add( new int[]{ 1, -1, 1 } );
		}
		if (cy + 2 + rh - 1 <= h - 1 - MAP_MARGIN){
			slots.add( new int[]{ 1, 1, 0 } );
			slots.add( new int[]{ 1, 1, 1 } );
		}
		return slots;
	}

	/** 按槽位算出具体矩形（left,top,right,bottom）；放不下返回 null。 */
	private static int[] slotRect( PokemonOpenLevel level, int[] slot, int rw, int rh ){
		int w = level.width();
		int h = level.height();
		int cx = w / 2;
		int cy = h / 2;

		int left, top, right, bottom;

		if (slot[0] == 0){
			//贴竖直走廊
			if (slot[1] < 0){
				right = cx - 2;
				left = right - rw + 1;
			} else {
				left = cx + 2;
				right = left + rw - 1;
			}
			int minTop, maxTop;
			if (slot[2] == 0){
				minTop = MAP_MARGIN;
				maxTop = cy - 2 - rh + 1;
			} else {
				minTop = cy + 2;
				maxTop = h - 1 - MAP_MARGIN - rh + 1;
			}
			if (minTop > maxTop) return null;
			top = Random.IntRange( minTop, maxTop );
			bottom = top + rh - 1;
		} else {
			//贴水平走廊
			if (slot[1] < 0){
				bottom = cy - 2;
				top = bottom - rh + 1;
			} else {
				top = cy + 2;
				bottom = top + rh - 1;
			}
			int minLeft, maxLeft;
			if (slot[2] == 0){
				minLeft = MAP_MARGIN;
				maxLeft = cx - 2 - rw + 1;
			} else {
				minLeft = cx + 2;
				maxLeft = w - 1 - MAP_MARGIN - rw + 1;
			}
			if (minLeft > maxLeft) return null;
			left = Random.IntRange( minLeft, maxLeft );
			right = left + rw - 1;
		}

		if (left < MAP_MARGIN || top < MAP_MARGIN
				|| right > w - 1 - MAP_MARGIN || bottom > h - 1 - MAP_MARGIN){
			return null;
		}
		return new int[]{ left, top, right, bottom };
	}

	/** 矩形必须避开中心十字走廊（含中心广场/四边楼梯），并与已放置房间至少隔 1 格。 */
	private static boolean rectAllowed( PokemonOpenLevel level, int left, int top,
			int right, int bottom, ArrayList<Room> placed ){

		int w = level.width();
		int h = level.height();
		int cx = w / 2;
		int cy = h / 2;

		for (int y = top; y <= bottom; y++){
			for (int x = left; x <= right; x++){
				//中心至上/下/左/右的主走廊 3 格宽；中心广场与楼梯都包含在这条带里
				if (Math.abs( x - cx ) <= 1 || Math.abs( y - cy ) <= 1){
					return false;
				}
			}
		}

		//房间中心必须落在环 1~3
		int center = ((left + right) / 2) + ((top + bottom) / 2) * w;
		int ring = level.ringOfCell( center );
		if (ring < 1 || ring > 3) return false;

		//与已放置房间至少隔 1 格（外框膨胀 1 后仍不相交）
		for (Room other : placed){
			if (left - 1 <= other.right && other.left <= right + 1
					&& top - 1 <= other.bottom && other.top <= bottom + 1){
				return false;
			}
		}
		return true;
	}

	/**
	 * 选 1 格门：门必须在贴走廊那面墙上，且门外 1 格正好落在主走廊带内。
	 * 返回 {doorX, doorY, outX, outY}。
	 */
	private static int[] chooseDoor( PokemonOpenLevel level, int[] slot,
			int left, int top, int right, int bottom ){

		int w = level.width();
		int cx = w / 2;
		int cy = level.height() / 2;

		if (slot[0] == 0){
			int doorX = slot[1] < 0 ? right : left;
			int outX = slot[1] < 0 ? 1 : -1;
			if (doorX + outX != (slot[1] < 0 ? cx - 1 : cx + 1)) return null;
			if (top + 1 > bottom - 1) return null;
			int doorY = Random.IntRange( top + 1, bottom - 1 );
			return new int[]{ doorX, doorY, outX, 0 };
		} else {
			int doorY = slot[1] < 0 ? bottom : top;
			int outY = slot[1] < 0 ? 1 : -1;
			if (doorY + outY != (slot[1] < 0 ? cy - 1 : cy + 1)) return null;
			if (left + 1 > right - 1) return null;
			int doorX = Random.IntRange( left + 1, right - 1 );
			return new int[]{ doorX, doorY, 0, outY };
		}
	}

	//==================== 门 / 锁房 / 伪房间 ====================

	private static void paintDoor( PokemonOpenLevel level, int x, int y, Room.Door.Type type ){
		int cell = x + y * level.width();
		int terrain;
		switch (type){
			case TUNNEL:
				terrain = level.tunnelTile();
				break;
			case WATER:
				terrain = Terrain.WATER;
				break;
			case UNLOCKED:
			case REGULAR:
				terrain = Terrain.DOOR;
				break;
			case HIDDEN:
				terrain = Terrain.SECRET_DOOR;
				break;
			case BARRICADE:
				terrain = Terrain.BARRICADE;
				break;
			case LOCKED:
				terrain = Terrain.LOCKED_DOOR;
				break;
			case CRYSTAL:
				terrain = Terrain.CRYSTAL_DOOR;
				break;
			case WALL:
				terrain = Terrain.WALL;
				break;
			case EMPTY:
			default:
				terrain = Terrain.EMPTY;
				break;
		}
		Painter.set( level, cell, terrain );
	}

	/**
	 * 与 RegularPainter.paintDoors 同口径：锁门注册到 level.lockedRooms，
	 * 保证门未开时房内物品/宝箱不可交互。至暗领域门走独立传送门，不注册。
	 */
	private static void registerLockedRooms( PokemonOpenLevel level ){
		for (Room room : level.roomList()){
			if (!(room instanceof SpecialRoom)) continue;
			for (Room.Door door : room.connected.values()){
				if (door == null || door.type != Room.Door.Type.LOCKED) continue;
				int cell = door.x + door.y * level.width();
				if (cell < 0 || cell >= level.length()) continue;
				if (level.map[cell] != Terrain.LOCKED_DOOR) continue;
				if (DarkShopkeeper.isRealmGate( cell )) continue;
				level.lockedRooms.add( new Level.LockedRoom( cell,
						room.left, room.top, room.right, room.bottom ) );
			}
		}
	}

	/**
	 * roomEntrance / roomExit：只用于 room(entrance()) 等原版查询，不参与地形绘制。
	 */
	private static void placePseudoRooms( PokemonOpenLevel level, int entrance, int[] exits ){
		int w = level.width();
		int h = level.height();

		PseudoEntranceRoom entranceRoom = new PseudoEntranceRoom();
		int ex = entrance % w;
		int ey = entrance / w;
		int half = 4;
		entranceRoom.set(
				Math.max( 0, ex - half ), Math.max( 0, ey - half ),
				Math.min( w - 1, ex + half ), Math.min( h - 1, ey + half ) );
		level.addRoom( entranceRoom );
		level.setRoomEntrance( entranceRoom );

		int exitCell = (exits != null && exits.length > 0) ? exits[0] : entrance;
		PseudoExitRoom exitRoom = new PseudoExitRoom();
		int xx = exitCell % w;
		int yy = exitCell / w;
		int exitHalf = 2;
		exitRoom.set(
				Math.max( 0, xx - exitHalf ), Math.max( 0, yy - exitHalf ),
				Math.min( w - 1, xx + exitHalf ), Math.min( h - 1, yy + exitHalf ) );
		level.addRoom( exitRoom );
		level.setRoomExit( exitRoom );
	}

	private static boolean isOpenTerrain( int terrain ){
		return (Terrain.flags[terrain] & Terrain.PASSABLE) != 0
				&& (Terrain.flags[terrain] & Terrain.LIQUID) == 0
				&& (Terrain.flags[terrain] & Terrain.AVOID) == 0
				&& terrain != Terrain.ENTRANCE && terrain != Terrain.EXIT;
	}

	private static boolean inside( int cell, int length ){
		return cell >= 0 && cell < length;
	}

	private static void log( String message ){
		DeviceCompat.log( "PokemonOpenMap", message );
	}

	//==================== 伪房间类型 ====================

	/** 仅作为 room.connected 的键，保证 Room.Door 有归属；不会加入 rooms。 */
	private static class PseudoConnectorRoom extends Room {
		@Override
		public void paint( Level level ) {
			// no-op
		}
	}

	/** 覆盖中心广场，保证 room(entrance()) 非空。 */
	public static class PseudoEntranceRoom extends Room {
		public PseudoEntranceRoom(){}
		@Override
		public boolean isEntrance() {
			return true;
		}
		@Override
		public void paint( Level level ) {
			// no-op
		}
	}

	/** 覆盖四边楼梯之一，保证 roomExit 非空。 */
	public static class PseudoExitRoom extends Room {
		public PseudoExitRoom(){}
		@Override
		public boolean isExit() {
			return true;
		}
		@Override
		public void paint( Level level ) {
			// no-op
		}
	}
}
