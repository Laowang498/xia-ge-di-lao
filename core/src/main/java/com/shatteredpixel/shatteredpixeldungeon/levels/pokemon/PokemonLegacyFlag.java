/*
 * 宝可梦模式·开放地图局标记
 *
 * 新局置 true；旧档缺省 false，继续走原版 30 层。
 * 持久化落在 TamedPartyMemory 的 openMapRun / openMapRecorded 两个字段：
 *  - 新局：PokemonMode.enter() 置 pendingNewRun，PokemonMode.memory() 新建容器时写入容器；
 *  - 旧档：容器存在但没有 recorded 键 → 视为 legacy，补写 false 并标记 recorded。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TamedPartyMemory;

public final class PokemonLegacyFlag {

	private static boolean pendingNewRun = false;

	private PokemonLegacyFlag(){}

	/** 明确“新局”时调用（选空存档槽 / 新的冒险）。 */
	public static void beginNewRun(){
		pendingNewRun = true;
	}

	/**
	 * 续档或进入模式默认值：旧档没有队伍容器时也会走 legacy，不会被 pending 误判成新局。
	 */
	public static void prepareResume(){
		pendingNewRun = false;
	}

	public static boolean pendingNewRun(){
		return pendingNewRun;
	}

	/**
	 * 当前局是否使用开放地图。
	 *  - 队伍容器存在且已记录 → 以容器为准；
	 *  - 容器存在但未记录 → 旧档，补写 false 后按 legacy 处理；
	 *  - 容器尚未创建 → 用本局 pendingNewRun（新局先于 memory 创建的时序）。
	 */
	public static boolean openMapRun(){
		TamedPartyMemory mem = Dungeon.hero != null
				? Dungeon.hero.buff( TamedPartyMemory.class ) : null;
		if (mem != null){
			if (!mem.openMapRecorded){
				//旧档：容器已存在但没有开放地图标记，按 legacy 30 层处理并补写标记
				mem.openMapRecorded = true;
				mem.openMapRun = false;
			}
			return mem.openMapRun;
		}
		return pendingNewRun;
	}
}
