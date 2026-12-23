/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class GamesInProgress {
	
	public static final int MAX_SLOTS = HeroClass.values().length;
	
	//null means we have loaded info and it is empty, no entry means unknown.
	private static HashMap<Integer, Info> slotStates = new HashMap<>();
	public static int curSlot;
	
	public static HeroClass selectedClass;
	public static boolean randomizedClass = false;
	
	private static final String GAME_FOLDER = "game%d";
	private static final String GAME_FILE	= "game.dat";
	private static final String DEPTH_FILE	= "depth%d.dat";
	private static final String DEPTH_BRANCH_FILE	= "depth%d-branch%d.dat";
	/** 观察者模式（槽 99）的存档子目录 —— 见 gameFolder。 */
	private static final String MODE_FOLDER = "spectator";
	/** 地牢之弈（槽 97）的存档子目录 —— 见 gameFolder。 */
	private static final String CHESS_FOLDER = "chess";
	/** 试炼之地（槽 96）的存档子目录 —— 见 gameFolder。 */
	private static final String TRIAL_FOLDER = "trial";
	/** 宝可梦模式（槽 95）的存档子目录 —— 见 gameFolder。 */
	private static final String POKEMON_FOLDER = "pokemon";

	public static boolean gameExists( int slot ){
		return FileUtils.dirExists(gameFolder(slot))
				&& FileUtils.fileLength(gameFile(slot)) > 1;
	}

	/**
	 * 槽号 → 存档目录名。**所有**存档路径（gameFile / depthFile / deleteGame / saveAll）都从这儿出去，
	 * 所以隔离只需要在这一处做。
	 *
	 * 玩家口径 2026-10-07：「该模式的存档和主存档冲突了…务必变成独立存档隔离」。
	 * 原来只靠「槽 99 不在 1..MAX_SLOTS 里」隔离 —— 那是**逻辑**隔离：模式存档物理上仍然躺在
	 * 主存档根目录里（game1..game10 旁边多个 game99）。只要有任何一条岔路走到
	 * firstEmpty() / 写死的 1 号槽 / checkAll()，两套存档立刻串味。
	 * 这里把模式槽挪进 `spectator/` 子目录：模式的东西一个字节都落不进主存档的名字空间，
	 * 主游戏（只认 game1..game10）也永远看不见它。
	 */
	public static String gameFolder( int slot ){
		// 原 97 号存档沿用旧路径。
		if (DungeonChessMode.isSaveSlot(slot)) {
			return CHESS_FOLDER + "/" + Messages.format(GAME_FOLDER, slot);
		}
		//试炼之地（槽 96）：独立 `trial/` 子目录，支持续档。
		if (slot == TrialMode.SAVE_SLOT) {
			return TRIAL_FOLDER + "/" + Messages.format(GAME_FOLDER, slot);
		}
		//宝可梦模式（槽 95）：独立 `pokemon/` 子目录，支持续档。
		if (PokemonMode.isSaveSlot(slot)) {
			return POKEMON_FOLDER + "/" + Messages.format(GAME_FOLDER, slot);
		}
		if (slot < 1 || slot > MAX_SLOTS) {
			return MODE_FOLDER + "/" + Messages.format(GAME_FOLDER, slot);
		}
		return Messages.format(GAME_FOLDER, slot);
	}
	
	public static String gameFile( int slot ){
		return gameFolder(slot) + "/" + GAME_FILE;
	}
	
	public static String depthFile( int slot, int depth, int branch ) {
		if (branch == 0) {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_FILE, depth);
		} else {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_BRANCH_FILE, depth, branch);
		}
	}
	
	public static int firstEmpty(){
		//观察者模式开着时，绝不把 1..MAX_SLOTS 里的槽交出去 —— 这个模式只认自己的 99 号槽，
		//否则它就会拿着玩家的存档槽写自己的存档（玩家 2026-10-07 报「该模式的存档和主存档冲突了」）。
		//放这一处而不是每个调用点：Player 侧 5 个 firstEmpty() 调用点（WelcomeScene / WndGame /
		//StartScene / GameScene / 以后新增的）一次全堵上，以后也不用记得绕开。
		//兼容原版：active=false 时逐字节不变。
		//宝可梦模式：与原版同样的多存档逻辑，只是槽位固定为 92–95（95 = 旧档兼容槽）
		if (PokemonMode.active) {
			for (int s : PokemonMode.SAVE_SLOTS){
				if (check(s) == null) return s;
			}
			return -1;
		}
		if (DungeonChessMode.active) {
			for (int s : DungeonChessMode.SAVE_SLOTS) {
				if (!gameExists(s) && check(s) == null) return s;
			}
			return -1;
		}
		if (TrialMode.active) return TrialMode.SAVE_SLOT;
		if (SpectatorMode.active) return SpectatorMode.SAVE_SLOT;
		for (int i = 1; i <= MAX_SLOTS; i++){
			if (check(i) == null) return i;
		}
		return -1;
	}
	
	public static ArrayList<Info> checkAll(){
		ArrayList<Info> result = new ArrayList<>();
		if (DungeonChessMode.active || PokemonMode.active){
			for (int s : DungeonChessMode.active ? DungeonChessMode.SAVE_SLOTS : PokemonMode.SAVE_SLOTS){
				Info curr = check(s);
				if (curr != null) result.add(curr);
			}
		} else {
			for (int i = 1; i <= MAX_SLOTS; i++){
				Info curr = check(i);
				if (curr != null) result.add(curr);
			}
		}
		switch (SPDSettings.gamesInProgressSort()){
			case "level": default:
				Collections.sort(result, levelComparator);
				break;
			case "last_played":
				Collections.sort(result, lastPlayedComparator);
				break;
		}

		return result;
	}
	
	public static Info check( int slot ) {
		
		if (slotStates.containsKey( slot )) {
			
			return slotStates.get( slot );
			
		} else if (!gameExists( slot )) {
			
			slotStates.put(slot, null);
			return null;
			
		} else {
			
			Info info;
			try {
				
				Bundle bundle = FileUtils.bundleFromFile(gameFile(slot));

				if (bundle.getInt( "version" ) < ShatteredPixelDungeon.v3_1_1) {
					info = null;
				} else {

					info = new Info();
					info.slot = slot;
					Dungeon.preview(info, bundle);
					info.chessWave = bundle.getInt("chess_preview_wave");
				}

			} catch (IOException e) {
				info = null;
			} catch (Exception e){
				ShatteredPixelDungeon.reportException( e );
				info = null;
			}
			
			slotStates.put( slot, info );
			return info;
			
		}
	}

	public static void set(int slot) {
		Info info = new Info();
		info.slot = slot;

		info.lastPlayed = Dungeon.lastPlayed;
		
		info.depth = Dungeon.depth;
		if (DungeonChessMode.isSaveSlot(slot)) info.chessWave = DungeonChessEventController.wave();
		info.challenges = Dungeon.challenges;

		info.seed = Dungeon.seed;
		info.customSeed = Dungeon.customSeedText;
		info.daily = Dungeon.daily;
		info.dailyReplay = Dungeon.dailyReplay;
		
		info.level = Dungeon.hero.lvl;
		info.str = Dungeon.hero.STR;
		info.strBonus = Dungeon.hero.STR() - Dungeon.hero.STR;
		info.exp = Dungeon.hero.exp;
		info.hp = Dungeon.hero.HP;
		info.ht = Dungeon.hero.HT;
		info.shld = Dungeon.hero.shielding();
		info.heroClass = Dungeon.hero.heroClass;
		info.subClass = Dungeon.hero.subClass;
		info.armorTier = Dungeon.hero.tier();
		
		info.goldCollected = Statistics.goldCollected;
		info.maxDepth = Statistics.deepestFloor;

		slotStates.put( slot, info );
	}
	
	public static void setUnknown( int slot ) {
		slotStates.remove( slot );
	}
	
	public static void delete( int slot ) {
		slotStates.put( slot, null );
	}
	
	public static class Info {
		public int slot;
		public int chessWave;

		public int depth;
		public int version;
		public int challenges;

		public long seed;
		public String customSeed;
		public boolean daily;
		public boolean dailyReplay;
		public long lastPlayed;

		public int level;
		public int str;
		public int strBonus;
		public int exp;
		public int hp;
		public int ht;
		public int shld;
		public HeroClass heroClass;
		public HeroSubClass subClass;
		public int armorTier;
		
		public int goldCollected;
		public int maxDepth;
	}
	
	public static final Comparator<GamesInProgress.Info> levelComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs ) {
			if (rhs.level != lhs.level){
				return (int)Math.signum( rhs.level - lhs.level );
			} else {
				return lastPlayedComparator.compare(lhs, rhs);
			}
		}
	};

	public static final Comparator<GamesInProgress.Info> lastPlayedComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs ) {
			return (int)Math.signum( rhs.lastPlayed - lhs.lastPlayed );
		}
	};
}
