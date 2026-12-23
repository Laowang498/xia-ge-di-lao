/*
 * Shattered Pixel Dungeon
 *
 * 鼠符咒（传说天赋"鼠符咒"发放的道具）：
 *  - 使用：选择一个雕像，将其复活为活物并变为你的随从，然后消耗该物品。
 *    · 鼠王密室的"老鼠雕像"（RatKingRoom 的 CUSTOM_DECO 格）→ 复活为鼠王随从（RatKingAlly）；
 *    · 城市层的"矮人雕像"（Terrain.STATUE）→ 复活为矮人武僧随从（DwarfMonkAlly，双倍基础血量）。
 *  - 随从可指挥（非战斗状态指示去往某地点，再次指令跟随取消任务）、始终驱散 2 格黑雾、
 *    受召唤物增幅影响（DirectableAlly 白名单）。
 *  - 旧版"召唤 4 只强化老鼠"行为已被玩家裁决替换（summonRats 保留为遗留静态方法，无调用方）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanSummonAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMonkAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatKingAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ReinforcedRat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.RatKingRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class RatTalisman extends Talisman {

	public static final int SUMMON_COUNT = 4;

	{
		//图标：鼠符咒专属图（items.png 槽 xy(10,33)：黑八角符牌+银鼠），覆盖基类占位 SEAL
		image = ItemSpriteSheet.RAT_TALISMAN;
	}

	@Override
	protected void beginRelease(Hero hero) {
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null) return; //取消选择：不消耗
				if (!reviveStatue(Dungeon.hero, cell)) return; //目标无效：提示且不消耗
				consumeRelease(Dungeon.hero);
			}

			@Override
			public String prompt() {
				return "选择一个雕像将其复活（老鼠雕像→鼠王 / 矮人雕像→矮人武僧）";
			}
		});
	}

	/** 复活目标格的雕像为随从；成功返回 true（调用方负责消耗道具）。 */
	public static boolean reviveStatue(Hero hero, int cell) {
		if (!validStatueTarget(hero, cell)) return false;

		//变怪物挑战·成就解锁怪物形态（D7）：携带鼠符咒 + 当前形态=老鼠守卫 + 成就「怪物之王」已解锁
		// + 鼠王密室老鼠雕像格 → 进化为「黄金老鼠守卫」（消耗鼠符咒；点数按 D8 全额退还重分配）。
		//（2026-10-17：条件抽到 evolveToGoldenRatGuardIfEligible，与"与鼠王互动进化"共用同一判定）
		if (Dungeon.level.map[cell] == Terrain.CUSTOM_DECO && isRatStatueCell( cell )
				&& evolveToGoldenRatGuardIfEligible( hero )) {
			return true;	//成功：调用方消耗鼠符咒
		}

		return convertStatueToAlly(hero, cell, "鼠符咒");
	}

	/**
	 * 重生十字章投掷复活（新设定 2026-11-27）：朝石化的雕像投掷重生十字章 → 转化为对应召唤物
	 * （老鼠雕像→鼠王 / 矮人雕像→矮人武僧）。
	 * 与鼠符咒同口径，但不触发黄金老鼠守卫进化（那是鼠符咒专属联动）。
	 * 投掷流程中十字章已从背包 detach：复活成功即视为消耗（不落地），失败由调用方走默认落地。
	 */
	public static boolean reviveStatueWithAnkh(Hero hero, int cell) {
		return validStatueTarget(hero, cell) && convertStatueToAlly(hero, cell, "重生十字章");
	}

	/** 雕像复活公共校验：视野内、格子未被占用。 */
	private static boolean validStatueTarget(Hero hero, int cell) {
		if (hero == null || Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (!Dungeon.level.heroFOV[cell]) {
			GLog.w("你看不见那里的雕像。");
			return false;
		}
		if (Actor.findChar(cell) != null) {
			GLog.w("那一格被占用了。");
			return false;
		}
		return true;
	}

	/** 把目标格的雕像复活为对应随从；sourceName 用于日志前缀。 */
	private static boolean convertStatueToAlly(Hero hero, int cell, String sourceName) {
		int tile = Dungeon.level.map[cell];
		if (tile == Terrain.STATUE) {
			//矮人雕像 → 矮人武僧（双倍基础血量，其余与原版武僧一致）
			convertToFloor(cell, Terrain.EMPTY);
			spawnAlly(new DwarfMonkAlly(), cell);
			GLog.p(sourceName + "：矮人雕像复活了，矮人武僧加入你的队伍！");
			return true;
		}
		if (tile == Terrain.CUSTOM_DECO && isRatStatueCell(cell)) {
			//老鼠雕像 → 鼠王随从
			convertToFloor(cell, Terrain.EMPTY_SP);
			spawnAlly(new RatKingAlly(), cell);
			GLog.p(sourceName + "：老鼠雕像复活了，鼠王加入你的队伍！");
			return true;
		}

		GLog.w(sourceName + "：这里没有可以复活的雕像。\n（可复活：鼠王密室的老鼠雕像、城市层的矮人雕像）");
		return false;
	}

	//======================== 死亡石化（新设定 2026-11-27） ========================

	/**
	 * 鼠王随从死亡后石化回老鼠雕像：恢复 CUSTOM_DECO 地形；若该格没有覆盖的老鼠雕像装饰层
	 * （不在鼠王密室），补一组 1x1 的雕像装饰贴图（装饰层/石像层/顶檐层），保证可检视、可再复活。
	 * 不可石化地形（门/楼梯/水井/深渊等）返回 false，不留下石像。
	 */
	public static boolean restoreRatStatue(int cell) {
		if (!canPetrify(cell)) return false;
		Dungeon.level.map[cell] = Terrain.CUSTOM_DECO;
		if (!isRatStatueCell(cell)) {
			int w = Dungeon.level.width();
			int x = cell % w, y = cell / w;
			RatKingRoom.RatKingRoomDeco deco = new RatKingRoom.RatKingRoomDeco();
			deco.setRect(x, y, 1, 1);
			Dungeon.level.customTiles.add(deco);
			RatKingRoom.RatKingStatues statues = new RatKingRoom.RatKingStatues();
			statues.setRect(x, y, 1, 1);
			Dungeon.level.customTerrain.add(statues);
			if (y > 0) {
				RatKingRoom.StatueOverhang overhang = new RatKingRoom.StatueOverhang();
				overhang.setRect(x, y - 1, 1, 1);
				Dungeon.level.customWalls.add(overhang);
			}
		}
		GameScene.updateMap(cell);
		GameScene.refreshCustomTiles();
		return true;
	}

	/** 矮人武僧死亡后石化回矮人雕像（Terrain.STATUE）；不可石化地形返回 false。 */
	public static boolean restoreDwarfStatue(int cell) {
		if (!canPetrify(cell)) return false;
		Level.set(cell, Terrain.STATUE);
		GameScene.updateMap(cell);
		return true;
	}

	/** 死亡石化地形校验：门/楼梯/井/水/深渊/陷阱等地块不留石像，避免堵路或破坏地形。 */
	private static boolean canPetrify(int cell) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Actor.findChar(cell) != null) return false; //格子仍被占用（如死亡瞬间有其他角色站上）不石化
		int t = Dungeon.level.map[cell];
		return t != Terrain.DOOR && t != Terrain.OPEN_DOOR && t != Terrain.LOCKED_DOOR
				&& t != Terrain.HERO_LKD_DR && t != Terrain.CRYSTAL_DOOR && t != Terrain.SECRET_DOOR
				&& t != Terrain.ENTRANCE && t != Terrain.ENTRANCE_SP && t != Terrain.EXIT
				&& t != Terrain.LOCKED_EXIT && t != Terrain.UNLOCKED_EXIT
				&& t != Terrain.WELL && t != Terrain.EMPTY_WELL && t != Terrain.CHASM
				&& t != Terrain.WATER && t != Terrain.TRAP && t != Terrain.INACTIVE_TRAP;
	}

	/**
	 * 变怪物挑战·黄金老鼠守卫进化条件（只读判定，无副作用）：
	 * 挑战激活 + 当前形态=老鼠守卫 + 成就「怪物之王」已达成 + 背包携带鼠符咒。
	 *
	 * 2026-10-18 修复：
	 *  ① 鼠符咒改为**递归搜索全部背包**（含登山包/收纳袋等子背包）——背包窗口能放的地方都算"携带"；
	 *  ② 成就门控改为「MetaProgress 标志 || 徽章已解锁」，并在"徽章已解锁但标志缺失"时自愈补写，
	 *     修掉"徽章已落盘、meta.dat 未落盘 ⇒ 判定永远 false"的失同步。
	 */
	public static boolean canEvolveToGoldenRatGuard( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( hero )
						!= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.RAT_GUARD) return false;
		if (!monsterKingUnlocked()) return false;
		return findTalisman( hero ) != null;
	}

	/**
	 * 成就「怪物之王」是否已达成（MetaProgress 标志 或 徽章已解锁）。
	 * 徽章已解锁而 MetaProgress 标志缺失时，顺手补写标志（幂等）——徽章由 badges.dat 可靠落盘，
	 * 而 meta.dat 走"暂停/结算才落盘"的脏标记，历史上出现过两者失同步（徽章亮了但门控不生效）。
	 */
	private static boolean monsterKingUnlocked() {
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isMonsterKingUnlocked()) {
			return true;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.Badges.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.Badges.Badge.MONSTER_KING)) {
			com.shatteredpixel.shatteredpixeldungeon.MetaProgress.unlockMonsterKing();
			return true;
		}
		return false;
	}

	/** 全背包（主背包 + 装备位 + 各子背包）递归查找鼠符咒；找不到返回 null。 */
	public static RatTalisman findTalisman( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		//顶层：主背包 + 装备位（Belongings.getItem 口径）
		RatTalisman direct = hero.belongings.getItem( RatTalisman.class );
		if (direct != null) return direct;
		//子背包：登山包/收纳袋等——Bag.items 里若还有嵌套 Bag 则继续下钻
		return searchBags( hero.belongings.backpack );
	}

	private static RatTalisman searchBags( com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag ) {
		if (bag == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : bag.items){
			if (it instanceof RatTalisman) return (RatTalisman) it;
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag){
				RatTalisman found = searchBags( (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag) it );
				if (found != null) return found;
			}
		}
		return null;
	}

	/**
	 * "只差成就"判定（只读，无副作用）：挑战激活 + 当前形态=老鼠守卫 + 背包携带鼠符咒 + 成就「怪物之王」未达成。
	 * 命中时由交互方（鼠王）给出明确口径提示，替代此前的静默失败（点鼠王只出原版对白，玩家无从得知差在哪一步）。
	 */
	public static boolean missingAchievementGate( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( hero )
						!= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.RAT_GUARD) return false;
		if (findTalisman( hero ) == null) return false;
		return !monsterKingUnlocked();
	}

	/** 进化变形本体（**不消耗道具**，消耗由各调用方负责）：条件满足则变形为黄金老鼠守卫并返回 true。 */
	public static boolean evolveToGoldenRatGuardIfEligible( Hero hero ) {
		if (!canEvolveToGoldenRatGuard( hero )) return false;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.transformTo( hero,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.GOLD_RAT_GUARD );
		GLog.p("鼠符咒：你进化为「黄金老鼠守卫」！");
		return true;
	}

	/**
	 * 「与鼠王互动进化」确认后调用：进化并**消耗背包里的 1 个鼠符咒**
	 * （消耗口径与道具释放一致：移出背包 + 消耗 1 回合）。
	 */
	public static boolean tryEvolveAndConsume( Hero hero ) {
		if (!canEvolveToGoldenRatGuard( hero )) return false;
		//用递归查找定位真实载体（可能在子背包里）；Talisman.consumeRelease → Item.detach 会沿嵌套 Bag 下钻移除
		RatTalisman talisman = findTalisman( hero );
		if (talisman == null) return false;
		if (!evolveToGoldenRatGuardIfEligible( hero )) return false;
		talisman.consumeRelease( hero );
		return true;
	}

	/** 雕像格变可通行地面并刷新地图渲染（含自定义贴图重建，隐藏雕像视觉）。 */
	private static void convertToFloor(int cell, int floorTerrain) {
		Level.set(cell, floorTerrain); //经 Level.set 同步 passable/solid 等地形标记
		GameScene.updateMap(cell);
		GameScene.refreshCustomTiles();
	}

	private static void spawnAlly(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly ally, int cell) {
		ally.pos = cell;
		ally.state = ally.WANDERING;
		GameScene.add(ally);
		ScrollOfTeleportation.appear(ally, cell);
		//召唤物增幅：有任意增幅来源时挂载生命光环/脱战恢复
		SummonRingFuncs.onSummonSpawned(ally);
		if (Dungeon.level.heroFOV[cell]) {
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(cell).start(Speck.factory(Speck.LIGHT), 0.2f, 8);
		}
	}

	/** 判断该 CUSTOM_DECO 格是否为鼠王密室的老鼠雕像（RatKingRoomDeco 覆盖范围内的装饰格）。 */
	private static boolean isRatStatueCell(int cell) {
		if (Dungeon.level.customTiles == null) return false;
		int w = Dungeon.level.width();
		int x = cell % w, y = cell / w;
		for (CustomTilemap t : Dungeon.level.customTiles) {
			if (t instanceof RatKingRoom.RatKingRoomDeco) {
				if (x >= t.tileX && x < t.tileX + t.tileW
						&& y >= t.tileY && y < t.tileY + t.tileH) {
					return true;
				}
			}
		}
		return false;
	}

	/** 旧版行为：召唤 4 个强化老鼠（当前版本已由"复活雕像"替换，方法保留为遗留兼容，无调用方）。 */
	public static int summonRats(Char owner) {
		if (owner == null || Dungeon.level == null) return 0;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.distance(c, owner.pos) > 2) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar(c) != null) continue;
			cells.add(c);
		}

		int summoned = 0;
		Hero hero = (owner instanceof Hero) ? (Hero) owner : Dungeon.hero;
		while (summoned < SUMMON_COUNT && !cells.isEmpty()) {
			int pos = cells.remove(Random.Int(cells.size()));
			ReinforcedRat rat = new ReinforcedRat(hero);
			rat.alignment = Char.Alignment.ALLY;
			rat.state = rat.HUNTING;
			Buff.affect(rat, TalismanSummonAlly.class);
			GameScene.add(rat);
			ScrollOfTeleportation.appear(rat, pos);
			summoned++;
		}
		return summoned;
	}
}
