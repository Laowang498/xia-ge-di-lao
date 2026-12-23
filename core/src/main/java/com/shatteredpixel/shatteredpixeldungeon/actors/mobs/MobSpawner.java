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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ExpertMode;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.FlowerWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonTheme;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

@SuppressWarnings({"unchecked"})
public class MobSpawner extends Actor {
	{
		actPriority = BUFF_PRIO; //as if it were a buff.
	}

	@Override
	protected boolean act() {

		if (Dungeon.level.mobCount() < Dungeon.level.mobLimit()) {

			if (Dungeon.level.spawnMob(12)){
				spend(Dungeon.level.respawnCooldown());
			} else {
				//try again in 1 turn
				spend(TICK);
			}

		} else {
			spend(Dungeon.level.respawnCooldown());
		}

		return true;
	}

	public void resetCooldown(){
		spend(-cooldown());
		spend(Dungeon.level.respawnCooldown());
	}

	public static ArrayList<Class<? extends Mob>> getMobRotation(int depth ){
		return getMobRotation( depth, Dungeon.level );
	}

	public static ArrayList<Class<? extends Mob>> getMobRotation(int depth, Level level ){

		//绝命精英：BOSS 层不替换刷怪位（在试炼层号映射前按真实层号判定）
		boolean eliteAllowed = !Dungeon.bossLevel( depth );

		//试炼之地：层号是连续的 1~18，怪物池按等效主线深度取。
		//只映射 1~18（试炼层号）；克苏鲁内部显式传 28/29 等主线深度不受影响。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				&& depth >= 1 && depth <= com.shatteredpixel.shatteredpixeldungeon.TrialMode.FINAL_FLOOR) {
			depth = com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth(depth);
		}

		//战火世界支线副本（第1~4关）：复用主线第19层（战火世界）的怪物池与权重。
		//初始刷怪、击杀补刷、变形陷阱都会经过本方法，故在此统一改写等效层即可全程生效。
		if (level instanceof WarSideLevel) {
			depth = WarSideLevel.EFFECTIVE_DEPTH;
		}

		//混沌地牢挑战：所有普通怪无视楼层，从全池等权随机生成
		//（拦截在唯一刷怪入口，初始刷怪/击杀补刷/变形陷阱全部生效；未选挑战时零影响）
		//新设定（2026-10-27，用户口径）：最终之地（27 层及以后）不受混沌随机刷怪影响，
		//沿用本层固定池（27~29 黑暗机器人/黑暗战甲），避免剧情层被随机怪冲掉。
		//高手专项（2026-10-30）：高挑战且无传说天赋/超级饰品时，前 8 层也沿用固定池，第 9 层起才随机。
		//2026-11-30 玩家口径：混沌地牢前 2 层不开始随机刷怪（沿用本层固定池），第 3 层起才随机。
		if (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && depth > 2 && depth < 27
				&& (!ExpertMode.active() || ExpertMode.chaosRandomSpawnAllowed( depth ))) {
			return chaosMobRotation(depth, level, eliteAllowed);
		}

		ArrayList<Class<? extends Mob>> mobs = standardMobRotation( depth );

		//死亡洞窟主题（11~14 层）：标准池就地替换为专属机器人。
		// 蝙蝠→基础矿洞机器人、豺狼暴徒→开拓者、矿洞蜘蛛→巨手机器人、
		// 女巫→集束火箭-蹦蹦、豺狼萨满（三色）→蕴魔机器人；洞窟蟑螂与 DM-200 保留。
		//注意：初始刷怪发生在 level.create() 阶段，此处只读 Dungeon.deathCaveThisRun（新局已判定），不访问 Dungeon.level。
		if (Dungeon.deathCaveThisRun && depth >= 11 && depth <= 14) {
			for (int i = 0; i < mobs.size(); i++) {
				Class<? extends Mob> cls = mobs.get(i);
				if (cls == Bat.class) {
					mobs.set(i, DeathCaveBasicBot.class);
				} else if (cls == Brute.class) {
					mobs.set(i, DeathCavePioneer.class);
				} else if (cls == Spinner.class) {
					mobs.set(i, DeathCaveGiantBot.class);
				} else if (cls == Witch.class) {
					mobs.set(i, DeathCaveRocketBot.class);
				} else if (Shaman.class.isAssignableFrom(cls)) {
					mobs.set(i, DeathCaveMagicBot.class);
				}
			}
		}

		//雪原层（下水道 1~4 层主题变体）：**全部替换**——老鼠→雪原史莱姆、蝇群→雪原千足虫、
		//蛇→雪原哥布林、豺狼巡查→投矛哥布林；另有 3/4 层的豺狼重盾手槽位→雪原持盾哥布林（见下方补位块）。
		//槽位数与出现楼层完全照搬（老鼠 1 层 3 只 / 2 层 2 只 / 3 层 1 只；蝇群 3 层 1 只 / 4 层 1 只；
		//蛇 1 层 1 只 / 2 层 1 只 / 3 层 1 只；豺狼巡查 2 层 2 只 / 3 层 3 只 / 4 层 1 只），权重不变；
		//非雪原的下水道零影响。替换点与"破败城市僵尸家族替换"同一手法：在标准池生成后、稀有补位之前就地改写。
		//注意：初始刷怪发生在 level.create() 阶段，此处必须用传入的 level 判定，不可用 Dungeon.level。
		if (level != null && (level instanceof SnowfieldLevel || PokemonTheme.snowfield( level ))) {
			for (int i = 0; i < mobs.size(); i++) {
				//老鼠 → 雪原史莱姆（1 层 3 只 / 2 层 2 只 / 3 层 1 只，槽位照搬）
				if (mobs.get(i) == Rat.class) {
					mobs.set(i, SnowSlime.class);
				} else if (mobs.get(i) == Swarm.class) {
					mobs.set(i, SnowCentipede.class);
				} else if (mobs.get(i) == Snake.class) {
					//蛇 → 雪原哥布林（1 层 1 只 / 2 层 1 只 / 3 层 1 只，槽位照搬）
					mobs.set(i, SnowGoblin.class);
				} else if (mobs.get(i) == Gnoll.class) {
					//豺狼巡查 → 投矛哥布林（2 层 2 只 / 3 层 3 只 / 4 层 1 只，槽位照搬）
					mobs.set(i, SnowSpearGoblin.class);
				} else if (mobs.get(i) == Crab.class) {
					//螃蟹 → 冰霜史莱姆（3 层 1 只 / 4 层 2 只，槽位照搬；5 层非雪原不受影响）
					mobs.set(i, FrostSlime.class);
				}
			}

			//奇怪的雪蛋：本局存在雪人事件房时，整局 5% 一次，随机落在某一雪原层；中立，不替换原怪。
			if (SnowfieldLevel.snowEggSpawnsOn( depth )) {
				mobs.add( SnowEgg.class );
			}
		}

		//繁花/战火世界（16~19层主题）17~19层：**只替换"最常出现的三个矮人层基础怪"**——武僧/术士/魔像；
		//其余基础怪（食尸鬼/火元素）沿用矮人层怪物随机出现；稀有/中立补位怪（黑暗机器人行走·飞行、
		//巨剑守卫、角羊、神秘人、女巫等）不受影响（仍在下方继续追加）；16层为和平层（无怪）、20层BOSS层不变。
		//被替换掉的怪位按该层新怪权重（用户设定：刺龟3/2/2、矮人战士2/3/2、弓箭手2/2/3、劫掠者2/2/2）依次填充。
		//后续"逐步替换"更多矮人层怪时，把目标怪类加进下面的判定即可。
		if (depth >= 17 && depth <= 19 && level != null
				&& (level instanceof FlowerWorldLevel || level instanceof WarWorldLevel
						|| PokemonTheme.flowerWar( level ))) {
			int t, d, a, r;
			switch (depth) {
				case 17: t = 3; d = 2; a = 2; r = 2; break;
				case 18: t = 2; d = 3; a = 2; r = 2; break;
				default: t = 2; d = 2; a = 3; r = 2; break; //19层
			}
			ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
			for (int i = 0; i < t; i++) pool.add( SpikeTurtle.class );
			for (int i = 0; i < d; i++) pool.add( EvilDwarfWarrior.class );
			for (int i = 0; i < a; i++) pool.add( EvilArcher.class );
			for (int i = 0; i < r; i++) pool.add( Raider.class );
			//矮人魔导师：17~19 层每层固定 2 份权重（用户设定 2/2/2）
			for (int i = 0; i < 2; i++) pool.add( DwarfMagister.class );
			Random.shuffle( pool );
			//逐条替换"基础怪"条目（怪物密度/补刷曲线不变）：只替换三个目标怪类所在的条目
			int next = 0;
			for (int i = 0; i < mobs.size(); i++) {
				Class<? extends Mob> cl = mobs.get(i);
				if (cl == Monk.class || cl == Warlock.class || cl == Golem.class) {
					mobs.set( i, pool.get( next % pool.size() ) );
					next++;
				}
			}
			Random.shuffle( mobs );
		}

		addRareMobs(depth, mobs);
		addDarkMage(mobs, depth, level);
		//新手楼层调整（2026-11-05）：6~9 / 11~14 层新手期不生成精英怪（稀有变体替换整体跳过）
		swapMobAlts(mobs, depth);
		//死亡洞窟精英均为独立补位，不替换普通怪物槽位；各自每层4%，同层至多1只。
		addDeathCaveElites(depth, mobs, level);
		//破败城市僵尸家族：6~9层把原版骷髅/小偷/监狱守卫/异化骷髅条目按该层权重加权替换为
		//僵尸家族（僵尸/僵尸狗/Boom僵尸/酸液僵尸/硬甲尖刺僵尸）。用传入的 level 判定而非 Dungeon.level——
		//初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值。
		//酸液僵尸（权重2/2/2）取代异化骷髅在废墟城市的生态位；6层池不含酸液僵尸。
		//硬甲尖刺僵尸（权重1/2/2）为厚甲反伤特化僵尸，7层1份、8层2份、9层2份。
		if (depth >= 6 && depth <= 9 && level != null
				&& (level instanceof RuinedCityLevel || PokemonTheme.ruinedCity( level ))) {
			ArrayList<Class<? extends Mob>> zPool = new ArrayList<>();
			switch (depth) {
				case 6://僵尸4:狗2
					zPool.add(Zombie.class); zPool.add(Zombie.class); zPool.add(Zombie.class); zPool.add(Zombie.class);
					zPool.add(ZombieDog.class); zPool.add(ZombieDog.class);
					break;
				case 7://僵尸3:狗3:Boom2:酸2:硬甲尖刺1
					zPool.add(Zombie.class); zPool.add(Zombie.class); zPool.add(Zombie.class);
					zPool.add(ZombieDog.class); zPool.add(ZombieDog.class); zPool.add(ZombieDog.class);
					zPool.add(BoomZombie.class); zPool.add(BoomZombie.class);
					zPool.add(AcidZombie.class); zPool.add(AcidZombie.class);
					zPool.add(HardSpikeZombie.class);
					break;
				case 8://僵尸2:狗2:Boom3:酸2:硬甲尖刺2
					zPool.add(Zombie.class); zPool.add(Zombie.class);
					zPool.add(ZombieDog.class); zPool.add(ZombieDog.class);
					zPool.add(BoomZombie.class); zPool.add(BoomZombie.class); zPool.add(BoomZombie.class);
					zPool.add(AcidZombie.class); zPool.add(AcidZombie.class);
					zPool.add(HardSpikeZombie.class); zPool.add(HardSpikeZombie.class);
					break;
				case 9://僵尸2:狗2:Boom4:酸2:硬甲尖刺2
					zPool.add(Zombie.class); zPool.add(Zombie.class);
					zPool.add(ZombieDog.class); zPool.add(ZombieDog.class);
					zPool.add(BoomZombie.class); zPool.add(BoomZombie.class); zPool.add(BoomZombie.class); zPool.add(BoomZombie.class);
					zPool.add(AcidZombie.class); zPool.add(AcidZombie.class);
					zPool.add(HardSpikeZombie.class); zPool.add(HardSpikeZombie.class);
					break;
			}
			for (int i = 0; i < mobs.size(); i++) {
				Class<? extends Mob> cl = mobs.get(i);
				if (cl == Skeleton.class || cl == Thief.class || cl == Guard.class || cl == AlteredSkeleton.class
						|| cl == ShieldSkeleton.class) {
					mobs.set(i, Random.element(zPool));
				}
			}
		}
		//重装僵尸：破败城市6~9层稀有怪，按10%概率替换池中一个僵尸槽位，同层至多1只
		//（须置于僵尸家族替换块之后——此时池内才存在 Zombie.class 条目）
		//新手楼层调整（2026-11-05）：新手期 6~9 层不生成该稀有怪
		if (depth >= 6 && depth <= 9 && level instanceof RuinedCityLevel
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			int heavySlot = -1;
			for (int i = 0; i < mobs.size(); i++) {
				if (heavySlot == -1 && mobs.get(i) == Zombie.class && Random.Float() < 0.10f) {
					heavySlot = i;
				}
			}
			if (heavySlot != -1) {
				mobs.set(heavySlot, HeavyZombie.class);
			}
		}
		//巨人僵尸：破败城市6~9层稀有怪，按8%概率替换池中一个僵尸槽位，同层至多1只
		//（须置于僵尸家族替换块之后——此时池内才存在 Zombie.class 条目；照重装僵尸模式。
		//  存在性检查同时覆盖已生成实例(level.mobs)与当前刷怪池，保证同层任何时刻至多1只巨人僵尸）
		//新手楼层调整（2026-11-05）：新手期 6~9 层不生成该稀有怪
		if (depth >= 6 && depth <= 9 && level instanceof RuinedCityLevel
				&& !giantZombieExists(mobs, level)
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			int giantSlot = -1;
			for (int i = 0; i < mobs.size(); i++) {
				if (giantSlot == -1 && mobs.get(i) == Zombie.class && Random.Float() < 0.08f) {
					giantSlot = i;
				}
			}
			if (giantSlot != -1) {
				mobs.set(giantSlot, GiantZombie.class);
			}
		}
		//红眼巨人僵尸：破败城市6~9层稀有变种，独立判定按2%概率替换池中一个僵尸槽位（与普通版互斥，同层至多1只）
		//新手楼层调整（2026-11-05）：新手期 6~9 层不生成该稀有怪
		if (depth >= 6 && depth <= 9 && level instanceof RuinedCityLevel
				&& !giantZombieExists(mobs, level)
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			int redGiantSlot = -1;
			for (int i = 0; i < mobs.size(); i++) {
				if (redGiantSlot == -1 && mobs.get(i) == Zombie.class && Random.Float() < 0.02f) {
					redGiantSlot = i;
				}
			}
			if (redGiantSlot != -1) {
				mobs.set(redGiantSlot, RedEyeGiantZombie.class);
			}
		}
		//巨人僵尸：普通监狱6~9层每层独立4%概率额外补位1只（蛇王式mobs.add，不替换现有怪）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level.mobs
		//新手楼层调整（2026-11-05）：新手期 6~9 层不生成该稀有怪
		if (depth >= 6 && depth <= 9 && !(level instanceof RuinedCityLevel)
				&& level != null && !giantZombieExists(mobs, level) && Random.Float() < 0.04f
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			mobs.add( GiantZombie.class );
		}
		//红眼巨人僵尸：普通监狱6~9层每层独立1%概率额外补位1只（与普通版互斥，同层至多1只）
		//新手楼层调整（2026-11-05）：新手期 6~9 层不生成该稀有怪
		if (depth >= 6 && depth <= 9 && !(level instanceof RuinedCityLevel)
				&& level != null && !giantZombieExists(mobs, level) && Random.Float() < 0.01f
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			mobs.add( RedEyeGiantZombie.class );
		}
		//持盾骷髅：6~9层按概率替换原版骷髅(10层虽与9层共用刷怪池但保持原版骷髅，不替换)
		if (depth >= 6 && depth <= 9) {
			float replaceChance = depth == 6 ? 0.4f : 0.3f;
			for (int i = 0; i < mobs.size(); i++) {
				if (mobs.get(i) == Skeleton.class && Random.Float() < replaceChance) {
					mobs.set(i, ShieldSkeleton.class);
				}
			}
		}
		//狙击守卫：9层刷怪池每条基础怪位按11%概率替换为狙击守卫，同层至多同时存在1只
		//新手楼层调整（2026-11-05）：新手期 9 层不生成该稀有怪
		if (depth == 9 && !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			int sniperSlot = -1;
			for (int i = 0; i < mobs.size(); i++) {
				if (Random.Float() < 0.11f && sniperSlot == -1) {
					sniperSlot = i;
				}
			}
			if (sniperSlot != -1) {
				mobs.set(sniperSlot, SniperGuard.class);
			}
		}
		//肌肉守卫刷新率降低 30%：每生成一批刷怪池，每条肌肉守卫记录有 30% 概率被移除
		//（覆盖初始生成与击杀后补充生成，平均刷新率下降约 30%）
		for (int i = mobs.size()-1; i >= 0; i--){
			if (mobs.get(i) == MuscleGuard.class && Random.Float() < 0.3f){
				mobs.remove(i);
			}
		}
		//巨型蓄能史莱姆：6~9层以全局概率出现（每层至多1只；出现后全局概率-3%，最低10%）
		if (depth >= 6 && depth <= 9 && Random.Float() < Dungeon.chargingSlimeChance && !mobs.isEmpty()) {
			mobs.set( Random.Int( mobs.size() ), ChargingGiantSlime.class );
			Dungeon.chargingSlimeChance = Math.max( 0.10f, Dungeon.chargingSlimeChance - 0.03f );
		}
		//蛇王：2~4层按10%概率补位一只稀有怪；2026-10-30 玩家口径：蛇王不出现在前 3 层（骰子照掷，随机序列不变）
		//雪原层：该稀有槽位改刷「哥布林精英」（用户口径 2026-10-18：哥布林精英代替蛇王生成；范围保持 2~4 层）
		//新手保护机制（2026-10-15）：前 3 局（已完成局数 < 3，2026-11-05 由 5 下调）不出现该稀有怪
		if (depth >= 2 && depth <= 4 && !MetaProgress.newbieProtectionActive()) {
			if (Random.Float() < 0.10f) {
				Class<? extends Mob> rare = (level != null && level instanceof SnowfieldLevel)
						? GoblinElite.class : SnakeKing.class;
				//观察者模式（AI模式）：不自然刷蛇王（玩家口径 2026-10-28）。雪原层的哥布林精英照旧。
				//骰子照掷：主模式的随机数序列一个字节都不变。
				if (!(rare == SnakeKing.class
						&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active)
						&& !(rare == SnakeKing.class && depth <= 3)) {
					mobs.add( rare );
				}
			}
		}
		//全甲暴徒：11~14层按22%概率替换原版暴徒
		if (depth >= 11 && depth <= 14) {
			for (int i = 0; i < mobs.size(); i++) {
				if (mobs.get(i) == Brute.class && Random.Float() < 0.22f) {
					mobs.set(i, FullArmorBrute.class);
				}
			}
		}
		//全甲持盾暴徒：11~14层稀有怪，每条刷怪位10%概率被替换，同层至多1只
		//新手楼层调整（2026-11-05）：新手期 11~14 层不生成该稀有怪
		if (depth >= 11 && depth <= 14
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			int shieldSlot = -1;
			for (int i = 0; i < mobs.size(); i++) {
				if (shieldSlot == -1 && Random.Float() < 0.10f) {
					shieldSlot = i;
				}
			}
			if (shieldSlot != -1) {
				mobs.set(shieldSlot, FullArmorShieldBrute.class);
			}
		}
		//水晶螃蟹：6~9层池内原版螃蟹槽位按14%概率替换；11~14层按35%概率随机替换池中一条
		//新手楼层调整（2026-11-05）：新手期 6~9 / 11~14 层不生成该稀有怪
		if (depth >= 6 && depth <= 9
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			for (int i = 0; i < mobs.size(); i++) {
				if (mobs.get(i) == Crab.class && Random.Float() < 0.14f) {
					mobs.set(i, CrystalCrab.class);
				}
			}
		}
		//注意：mobs 可能被上面的“降低刷新率”步骤清空，Random.Int(0) 会抛异常
		//新手楼层调整（2026-11-05）：新手期 11~14 层不生成该稀有怪
		if (depth >= 11 && depth <= 14 && Random.Float() < 0.35f && !mobs.isEmpty()
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			mobs.set( Random.Int( mobs.size() ), CrystalCrab.class );
		}
		//水晶巨蝎：20~24层每批刷怪池8%概率替换一条随机怪位（同水晶螃蟹11~14层模式；
		//20层为BOSS层不参与常规刷怪，实际生效21~24层）
		if (depth >= 20 && depth <= 24 && Random.Float() < 0.08f && !mobs.isEmpty()) {
			mobs.set( Random.Int( mobs.size() ), CrystalScorpion.class );
		}
		//刑天：21~24层稀有怪（每批刷怪池20%概率补位一只，同层至多1只）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level.mobs；
		//存在性检查同时覆盖已生成实例与当前刷怪池，保证同层任何时刻至多1只（照巨剑守卫/巨人僵尸模式）
		if (depth >= 21 && depth <= 24 && Random.Float() < 0.20f && level != null) {
			boolean xingtianExists = false;
			for (Class<? extends Mob> cl : mobs) {
				if (cl == XingTian.class) {
					xingtianExists = true;
					break;
				}
			}
			if (!xingtianExists) {
				for (Mob m : level.mobs) {
					if (m instanceof XingTian) {
						xingtianExists = true;
						break;
					}
				}
			}
			if (!xingtianExists) mobs.add( XingTian.class );
		}
		//女巫：6~9层8%概率替换某随机怪位（稀有出现）；11~14层作为常驻怪与其它怪同权重（见 standardMobRotation）
		if (depth >= 6 && depth <= 9) {
			if (Random.Float() < 0.08f && !mobs.isEmpty()) {
				mobs.set( Random.Int( mobs.size() ), Witch.class );
			}
		}
		//巨剑守卫：16~19层稀有中立怪（12%概率补位一只，场上至多1只）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level.mobs
		if (depth >= 16 && depth <= 19 && Random.Float() < 0.12f && level != null) {
			boolean exists = false;
			for (Mob m : level.mobs) {
				if (m instanceof GiantSwordGuard) { exists = true; break; }
			}
			if (!exists) mobs.add( GiantSwordGuard.class );
		}
		//黑暗诅咒：黑暗系列怪出现率 +2%+1%/级
		float darkBonus = 0f;
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperDarkCurse.class)){
			darkBonus = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperDarkCurse.darkSpawnBonus(
					com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.activeLevel(
							com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperDarkCurse.class));
		}
		//黑暗机器人·浅层：16~19 层稀有补位怪（行走型/飞行型各自 12% 独立判定，同层各至多 1 只；不替换现有怪位）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数
		if (depth >= 16 && depth <= 19 && level != null) {
			if (Random.Float() < 0.12f + darkBonus && !darkBotExists(mobs, level, DarkWalkerBot.class)) {
				mobs.add( DarkWalkerBot.class );
			}
			if (Random.Float() < 0.12f + darkBonus && !darkBotExists(mobs, level, DarkFlyerBot.class)) {
				mobs.add( DarkFlyerBot.class );
			}
		}
		//黑暗机器人·深层：21~24 层稀有补位怪（行走型 24% / 飞行型 18% 独立判定，同层各至多 1 只；不替换现有怪位）
		if (depth >= 21 && depth <= 24 && level != null) {
			if (Random.Float() < 0.24f + darkBonus && !darkBotExists(mobs, level, DarkWalkerBot.class)) {
				mobs.add( DarkWalkerBot.class );
			}
			if (Random.Float() < 0.18f + darkBonus && !darkBotExists(mobs, level, DarkFlyerBot.class)) {
				mobs.add( DarkFlyerBot.class );
			}
		}
		//角羊：稀有中立怪，6~9 / 11~14 / 16~19 层各按 4% 概率补位 1 只（不替换现有怪）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，故不做存在性检查也不访问 Dungeon.level
		if ((depth >= 6 && depth <= 9) || (depth >= 11 && depth <= 14) || (depth >= 16 && depth <= 19)) {
			if (Random.Float() < 0.04f) {
				mobs.add( HornedSheep.class );
			}
		}
		//猎头蟹：6~19 层稀有怪（每批刷怪池 7% 概率补位一只，不替换现有怪；同层至多 1 只）
		//10/15/20 为 BOSS 层，不参与常规刷怪（bossLevel 判定排除）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数
		//新手楼层调整（2026-11-05）：新手期 6~9 / 11~14 层不生成该稀有怪
		if (depth >= 6 && depth <= 19 && !Dungeon.bossLevel( depth ) && level != null
				&& Random.Float() < 0.07f && !headCrabExists( mobs, level )
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			mobs.add( HeadCrab.class );
		}
		//回声蝙蝠：11~14 层 3% / 21~24 层 1% 稀有补位（不替换现有怪；同层至多 1 只）
		//20/25 为 BOSS 层，不在上述区间内；初始刷怪阶段 Dungeon.level 尚未赋值，必须用传入的 level
		//新手楼层调整（2026-11-05）：新手期 11~14 层不生成该稀有怪
		if ((depth >= 11 && depth <= 14) || (depth >= 21 && depth <= 24)) {
			float echoChance = depth <= 14 ? 0.03f : 0.01f;
			if (level != null && Random.Float() < echoChance && !echoBatExists( mobs, level )
					&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
				mobs.add( EchoBat.class );
			}
		}
		//蕴魔机器人：仅普通洞穴 11~14 层 5% 补位 1 只（不替换现有怪；同层至多 1 只）。
		//死亡洞窟主题内已由标准池替换，不重复补位。
		if (!Dungeon.deathCaveThisRun && depth >= 11 && depth <= 14 && level != null
				&& Random.Float() < 0.05f && !deathCaveMagicBotExists(mobs, level)) {
			mobs.add(DeathCaveMagicBot.class);
		}
		//黑暗兽人小骑士：22~24 层稀有怪（每批刷怪池 12% 概率补位一只，不替换现有怪；同层至多 1 只）
		//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数
		if (depth >= 22 && depth <= 24 && !Dungeon.bossLevel( depth ) && level != null
				&& Random.Float() < 0.12f && !darkBotExists( mobs, level, DarkOrcSquire.class )) {
			mobs.add( DarkOrcSquire.class );
		}
		//复制体 / 死神：所有五阶地图（21~24 层）稀有补位（各独立 5% 判定，同层各至多 1 只）
		if (depth >= 21 && depth <= 24 && !Dungeon.bossLevel( depth ) && level != null) {
			if (Random.Float() < 0.05f && !darkBotExists( mobs, level, Doppelganger.class )) {
				mobs.add( Doppelganger.class );
			}
			if (Random.Float() < 0.05f && !darkBotExists( mobs, level, Reaper.class )) {
				mobs.add( Reaper.class );
			}
		}
		//神秘人的宝藏：持续补刷神秘人，刷新率=基础怪×70%（非 BOSS 层、非首层）
		if (depth > 1 && !Dungeon.bossLevel( depth )
				&& Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.MYSTERY_TREASURE )
				&& Random.Float() < 0.7f){
			mobs.add( MysteriousAssassin.class );
		}
		//豺狼重盾手：3/4 层新增条目（3 层 +2、4 层 +2；4/5 层共用同一池，故仅 4 层生效）
		//雪原层：该槽位改刷「雪原持盾哥布林」（槽位数与楼层完全照搬）
		if (depth == 3 || depth == 4) {
			Class<? extends Mob> shieldCls =
					(level != null && level instanceof SnowfieldLevel) ? SnowShieldGoblin.class : GnollShieldBearer.class;
			mobs.add( shieldCls );
			mobs.add( shieldCls );
		}
		//持盾监狱守卫：7~9 层按概率把「肌肉监狱守卫」替换为该单位（9/10 层共用同一池，故仅到 9 层）；
		//破败城市不出现——那里监狱守卫已被僵尸家族替换、狙击守卫/死灵法师被禁刷
		if (depth >= 7 && depth <= 9 && !(level instanceof RuinedCityLevel)) {
			float shieldGuardChance = depth == 7 ? 0.20f : depth == 8 ? 0.40f : 0.60f;
			for (int i = 0; i < mobs.size(); i++) {
				if (mobs.get(i) == MuscleGuard.class && Random.Float() < shieldGuardChance) {
					mobs.set(i, ShieldedGuard.class);
				}
			}
		}
		//破败城市禁刷单位：死灵法师家族（死灵法师/幽魂法师）与狙击守卫只在正常监狱楼层生成；
		//必须在所有替换/补位块之后过滤（否则前面刚写入的狙击守卫会被放回）。
		if (level instanceof RuinedCityLevel) {
			for (int i = mobs.size() - 1; i >= 0; i--) {
				if (RuinedCityLevel.bannedFromRuinedCity(mobs.get(i))) {
					mobs.remove(i);
				}
			}
		}
		//本批新增怪（钢牙史莱姆 / 小熊 / 火焰史莱姆）统一在收尾前接入，标准池与混沌池共用同一套判定
		applySteelToothSlime( mobs, depth );
		tryAddBear( mobs, depth, level );
		tryAddFlameSlime( mobs, depth, level );
		tryAddCaveCockroach( mobs, depth, level );
		//黑暗触手（2026-11-13 稀有怪）：仅标准池补位（特殊机制怪，不进混沌随机池，口径同水晶巨蝎/刑天）
		tryAddDarkTentacle( mobs, depth, level );
		//末影人（2026-11-20 稀有怪）：11~14 / 16~19 层每批刷怪池 4% 概率补位 1 只（不替换现有怪位）
		tryAddEnderman( mobs, depth, level );
		//狂暴魔像（2026-11-01）：魔像的变种——魔像出现的楼层里，每个刷怪点 3% 概率把魔像换成狂暴魔像。
		//放在所有替换/补位之后，保证只改"最终池里仍是魔像"的槽位
		for (int i = 0; i < mobs.size(); i++) {
			if (mobs.get(i) == Golem.class && Random.Float() < 0.03f) {
				mobs.set(i, FrenzyGolem.class);
			}
		}
		//绝命精英：最后把刷怪位按楼层概率替换为稀有怪（等价主线深度）
		//注意：必须先洗牌再打替换标记，否则标记与洗牌后的怪物类错位，
		//会把加强标记打到普通怪身上（稀有怪本身还会因 RARE 口径再加强一次），造成同层精英翻倍。
		Random.shuffle(mobs);
		applyEliteChallenge(mobs, depth, eliteAllowed);
		return mobs;
	}

	/**
	 * 最近一次 getMobRotation 返回列表的「绝命精英替换」逐位标记（与列表等长；Level 取走即用）。
	 * 逐位标记是为了让"史诗级加强只对替换生成的怪生效"，自然刷新出来的同名稀有怪不吃加强。
	 */
	public static final ArrayList<Boolean> lastEliteFlags = new ArrayList<>();

	/**
	 * 绝命精英挑战：每个刷怪位独立按 1%（1 层）~ 15%（30 层）概率替换为图鉴稀有怪。
	 * depth 已是等效主线深度（试炼/战火在本方法前面已完成映射）。
	 * 池子用 rareMobPoolContent 避免试炼等效深度被二次映射。
	 */
	private static void applyEliteChallenge(ArrayList<Class<? extends Mob>> mobs, int depth, boolean allowed){
		//先按当前池长重置标记（任何提前 return 的路径都得到全 false，与列表严格对齐）
		lastEliteFlags.clear();
		for (int i = 0; i < mobs.size(); i++){
			lastEliteFlags.add( false );
		}
		//新手楼层调整（2026-11-05）：新手期 6~9 / 11~14 层不生成精英怪（绝命精英替换跳过）
		if (com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)){
			return;
		}
		if (!allowed || mobs.isEmpty() || !Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)){
			return;
		}
		ArrayList<Class<? extends Mob>> pool = rareMobPoolContent(depth);
		if (pool.isEmpty()){
			return;
		}
		//2026-11-06 玩家口径：替换概率上限 10% → 15%
		float chance = 0.01f + 0.14f * Math.min(1f, Math.max(0, depth - 1) / 29f);
		//2026-11-22 玩家口径：开启 10 个及以上挑战时，前 2 层按「正常单次概率」刷新，且每层至多 1 个精英。
		//原逻辑逐刷怪位独立掷点，怪物成群等挑战会同时替换多个槽位，导致前 2 层一次刷出多只精英。
		if (depth <= 2 && Challenges.activeChallenges() >= 10){
			if (Random.Float() < chance){
				int idx = Random.Int(mobs.size());
				mobs.set(idx, Random.element(pool));
				lastEliteFlags.set(idx, true);
			}
			return;
		}
		for (int i = 0; i < mobs.size(); i++){
			if (Random.Float() < chance){
				mobs.set(i, Random.element(pool));
				lastEliteFlags.set(i, true);
			}
		}
	}

	//混沌地牢全池（64 类）：常规区域怪 + 稀有变体 + 自定义战斗怪；
	//排除 BOSS、事件/装置/召唤/剧情/任务单位（清单依据 docs/混沌地牢/CONSENSUS_混沌地牢.md 附录A）
	//2026-11-03 玩家口径：黑暗系列怪物（黑暗行走/飞行机器人）全部移出混沌随机池 ——
	//非黑暗降临层不该出现黑暗怪（此前放进全池导致任意楼层随机刷出，破坏 DarknessMode
	//"本层数满回合才出黑暗怪"的保底口径）；降临后的黑暗怪刷怪由 Level.createMob 统一接管，与随机池无关。
	private static final ArrayList<Class<? extends Mob>> CHAOS_MOB_POOL = new ArrayList<>(
			Arrays.<Class<? extends Mob>>asList(
					//常规区域怪（45）
					Rat.class, Snake.class, Gnoll.class, GnollShieldBearer.class, Swarm.class, Crab.class, CrystalCrab.class,
					Slime.class, GiantSlime.class, CorrodingSlime.class,
					Skeleton.class, AlteredSkeleton.class, ShieldSkeleton.class,
					Thief.class, DM100.class, Guard.class, ShieldedGuard.class, MuscleGuard.class, Necromancer.class,
					ChargingGiantSlime.class,
					Zombie.class, ZombieDog.class, BoomZombie.class, HeavyZombie.class, AcidZombie.class,
					Bat.class, Brute.class, FullArmorBrute.class,
					Shaman.RedShaman.class, Shaman.BlueShaman.class, Shaman.PurpleShaman.class,
					Spinner.class, DM200.class, Witch.class,
					Ghoul.class, Elemental.FireElemental.class, Elemental.FrostElemental.class, Elemental.ShockElemental.class,
					Warlock.class, Monk.class, Golem.class, RipperDemon.class,
					Succubus.class, Eye.class, Scorpio.class,
					//稀有变体（11）
					Albino.class, GnollExile.class, HermitCrab.class, CausticSlime.class,
					Bandit.class, SpectralNecromancer.class,
					ArmoredBrute.class, DM201.class, Elemental.ChaosElemental.class, Senior.class, Acidic.class,
					//自定义战斗怪（8，原 10：2026-11-03 移出黑暗行走/飞行机器人）
					SnakeKing.class, SniperGuard.class, FullArmorShieldBrute.class,
					GiantZombie.class, RedEyeGiantZombie.class, HornedSheep.class,
					//哥布林精英（雪原稀有怪）/ 冰霜史莱姆（雪原区域怪）——按用户口径入混沌池
					GoblinElite.class, FrostSlime.class));

	//混沌地牢·阶段1池（15 类）：第1~5层使用——只用原生 5 层以内的怪，必定不出现6~9层(监狱)及更深的怪物
	//（原版1~5层标准怪8 + 豺狼重盾手 + 蛇王 + 冰霜史莱姆 + 稀有变体4）
	//2026-10-30 玩家口径（乙方案）：前 5 层只随机出这一档，不再混入监狱/洞穴怪。
	private static final ArrayList<Class<? extends Mob>> CHAOS_SHALLOW_POOL = new ArrayList<>(
			Arrays.<Class<? extends Mob>>asList(
					Rat.class, Snake.class, Gnoll.class, GnollShieldBearer.class, Swarm.class, Crab.class,
					Slime.class, CorrodingSlime.class, GiantSlime.class,
					SnakeKing.class, FrostSlime.class,
					Albino.class, GnollExile.class, HermitCrab.class, CausticSlime.class));

	//混沌地牢稀有敌人池（＝全池里的「稀有变体 11 类」，供 16 层及以后 +15 个百分点的稀有替换判定）。
	//不用 rareMobPool(depth)：那里含中立单位与宝箱/剧情守卫（巨剑守卫、传奇石魔、星天等），不适合随机刷怪。
	private static final ArrayList<Class<? extends Mob>> CHAOS_RARE_POOL = new ArrayList<>(
			Arrays.<Class<? extends Mob>>asList(
					Albino.class, GnollExile.class, HermitCrab.class, CausticSlime.class,
					Bandit.class, SpectralNecromancer.class,
					ArmoredBrute.class, DM201.class, Elemental.ChaosElemental.class, Senior.class, Acidic.class));

	//混沌地牢·阶段5怪物（原生首次登场 21~25 层）：
	//第二阶段的随机池（6~10 层）必须剔除它们（用户口径 2026-10-30·乙方案）。
	//水晶巨蝎 / 刑天 / 黑暗兽人小骑士 / 回声蝙蝠 / 火焰史莱姆目前不在全池内（走各自稀有补位），
	//列在此处只作判定兜底，removeAll 对不存在的条目是空操作。
	private static final ArrayList<Class<? extends Mob>> CHAOS_STAGE5_MOBS = new ArrayList<>(
			Arrays.<Class<? extends Mob>>asList(
					Succubus.class, Eye.class, Scorpio.class, RipperDemon.class, Acidic.class,
					CrystalScorpion.class, XingTian.class, DarkOrcSquire.class, EchoBat.class, FlameSlime.class));

	//混沌地牢·混沌随机永不出现的怪物（兜底剔除，removeAll 幂等）：
	//· 黑暗战甲 / 黑暗持盾战甲 / 黑暗法师（原生首次登场 26 层及以后；用户口径 2026-10-30）；
	//· 黑暗行走机器人 / 黑暗飞行机器人（2026-11-03 玩家口径：黑暗系列整体退出混沌随机池，
	//  非黑暗降临层绝不出现黑暗怪；降临后由 Level.createMob 统一刷黑暗怪，与随机池无关）
	//（27 层及以后本来就已经关闭混沌随机、改用本层固定池，这里再兜底一次）
	private static final ArrayList<Class<? extends Mob>> CHAOS_STAGE6_MOBS = new ArrayList<>(
			Arrays.<Class<? extends Mob>>asList(
					DarkWarArmor.class, DarkShieldArmor.class, DarkMage.class,
					DarkWalkerBot.class, DarkFlyerBot.class));

	/**
	 * 是否「五区怪物」（原生态刷新楼层落在 20~24 层的普通/稀有怪）。
	 * 用于高手专项：在非 20~24 层首次发现玩家时附加失明 2 回合。
	 * 不含 BOSS 与召唤物；Scorpio 已覆盖其稀有变体 Acidic。
	 */
	public static boolean isRegionFiveMob( Mob mob ){
		if (mob == null) return false;
		return mob instanceof Succubus
				|| mob instanceof Eye
				|| mob instanceof Scorpio
				|| mob instanceof CrystalScorpion
				|| mob instanceof XingTian
				|| mob instanceof DarkMage
				|| mob instanceof FlameSlime
				|| mob instanceof DarkWalkerBot
				|| mob instanceof DarkFlyerBot
				|| mob instanceof EchoBat
				|| mob instanceof DarkOrcSquire
				|| mob instanceof RipperDemon;
	}

	//混沌地牢随机池：池大小与原楼层标准池一致（刷怪数量/密度曲线不变，仅种类随机），
	//每次调用（初始刷怪/击杀补刷/变形陷阱）均重新随机，允许重复。
	//分档（2026-10-30 玩家口径·乙方案；「阶段」＝每 5 层一档：1-5 / 6-10 / 11-15 / 16-20 / 21-25 / 26-30）：
	//  第1~5层（阶段1）  → 只出「原生首次登场 ≤5 层」的怪（即原浅层池；前 5 层不再混入监狱/洞穴怪）；
	//  第6~10层（阶段2） → 全池 − 阶段5 − 阶段6；
	//  第11~15层（阶段3）→ 全池 − 阶段6；
	//  第16层及以后（阶段4~6）→ 全池 − 阶段6，并沿用 2026-10-27 口径「16 层起剔除 1~4 层浅层怪」。
	//  阶段6 的怪（黑暗战甲/黑暗持盾战甲/黑暗法师）在所有楼层都不参与随机。
	private static ArrayList<Class<? extends Mob>> chaosMobRotation(int depth, Level level, boolean eliteAllowed){
		ArrayList<Class<? extends Mob>> source;
		if (depth <= 5){
			//阶段1：前 5 层只随机出原生 5 层以内的怪
			source = new ArrayList<>( CHAOS_SHALLOW_POOL );
		} else {
			source = new ArrayList<>( CHAOS_MOB_POOL );
			//阶段6：任何楼层都不参与随机
			source.removeAll( CHAOS_STAGE6_MOBS );
			//阶段2（6~10 层）：不出现阶段5 的怪
			if (depth <= 10){
				source.removeAll( CHAOS_STAGE5_MOBS );
			}
			//沿用 2026-10-27 口径：16 层及以后不再刷 1~4 层的怪（即最浅层池那 15 种）
			if (depth >= 16){
				source.removeAll( CHAOS_SHALLOW_POOL );
			}
		}
		//新手保护机制（2026-10-15）：前 3 局混沌地牢同样不出现蛇王
		//2026-10-30 玩家口径：蛇王不出现在前 3 层（混沌地牢浅层池同样剔除）
		if ((MetaProgress.newbieProtectionActive() && source.contains( SnakeKing.class ))
				|| (depth <= 3 && source.contains( SnakeKing.class ))){
			source = new ArrayList<>( source );
			source.remove( SnakeKing.class );
		}
		int poolSize = standardMobRotation(depth).size();
		//新设定（2026-10-27，用户口径）：16 层及以后，稀有敌人出现概率 +15 个百分点（每只独立判定）
		ArrayList<Class<? extends Mob>> rarePool = null;
		if (depth >= 16){
			rarePool = new ArrayList<>( CHAOS_RARE_POOL );
			//1~4 层的稀有（白化鼠/豺狼流放者/寄居蟹/腐蚀史莱姆）随浅层池一起不再出现
			rarePool.removeAll( CHAOS_SHALLOW_POOL );
		}
		ArrayList<Class<? extends Mob>> mobs = new ArrayList<>();
		for (int i = 0; i < poolSize; i++){
			Class<? extends Mob> pick = Random.element(source);
			if (rarePool != null && !rarePool.isEmpty() && Random.Float() < 0.15f){
				pick = Random.element(rarePool);
			}
			mobs.add(pick);
		}
		//天赋类补刷保留：神秘人的宝藏（混沌挑战只改怪物种类，不禁用天赋效果）
		if (depth > 1 && !Dungeon.bossLevel(depth)
				&& Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.MYSTERY_TREASURE)
				&& Random.Float() < 0.7f){
			mobs.add( MysteriousAssassin.class );
		}
		//本批新增怪（钢牙史莱姆 / 小熊 / 火焰史莱姆）在混沌池同样生效
		applySteelToothSlime( mobs, depth );
		tryAddBear( mobs, depth, level );
		tryAddFlameSlime( mobs, depth, level );
		tryAddCaveCockroach( mobs, depth, level );
		//唤魔法师：混沌地牢同样按「生成亡灵法师时 3%」替换
		applySpellcallerReplacement(mobs);
		//绝命精英：混沌地牢同样生效（depth 已完成试炼映射）
		//同样必须先洗牌再打替换标记，保证 lastEliteFlags 与怪物类逐位对齐。
		Random.shuffle(mobs);
		applyEliteChallenge(mobs, depth, eliteAllowed);
		return mobs;
	}

	//巨人僵尸家族存在性检查（用于"同层至多1只"）：
	//1. 当前刷怪池中是否已排入巨人僵尸/红眼巨人僵尸（防止同一次刷怪池生成2只）；
	//2. 本层是否已生成实例（level.mobs，红眼继承自巨人僵尸故instanceof一并覆盖）。
	//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	private static boolean giantZombieExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == GiantZombie.class || cl == RedEyeGiantZombie.class) {
				return true;
			}
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof GiantZombie) {
					return true;
				}
			}
		}
		return false;
	}

	//黑暗机器人存在性检查（同层各至多 1 只；行走型/飞行型各自独立判定）：
	//1. 当前刷怪池是否已排入同类；2. 本层是否已生成同类实例（level.mobs）。
	//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	private static boolean darkBotExists(ArrayList<Class<? extends Mob>> mobs, Level level, Class<? extends Mob> cls) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == cls) {
				return true;
			}
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (cls.isInstance(m)) {
					return true;
				}
			}
		}
		return false;
	}

	//猎头蟹存在性检查（同层至多 1 只）：
	//1. 当前刷怪池是否已排入；2. 本层是否已生成实例（level.mobs）。
	//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	private static boolean headCrabExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == HeadCrab.class) {
				return true;
			}
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof HeadCrab) {
					return true;
				}
			}
		}
		return false;
	}

	//回声蝙蝠存在性检查（同层至多 1 只）：
	//1. 当前刷怪池是否已排入；2. 本层是否已生成实例（level.mobs）。
	//注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	private static boolean echoBatExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == EchoBat.class) {
				return true;
			}
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof EchoBat) {
					return true;
				}
			}
		}
		return false;
	}

	//蕴魔机器人存在性检查（同层至多 1 只）：
	//1. 当前刷怪池是否已排入；2. 本层是否已生成实例（level.mobs）。
	private static boolean deathCaveMagicBotExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == DeathCaveMagicBot.class) {
				return true;
			}
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof DeathCaveMagicBot) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * 火焰史莱姆：17~19 层每层独立 4% / 21~24 层每层独立 10% 补位 1 只（不替换现有怪；同层至多 1 只）。
	 * 注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	 */
	private static void tryAddFlameSlime(ArrayList<Class<? extends Mob>> mobs, int depth, Level level) {
		float chance;
		if (depth >= 17 && depth <= 19) chance = 0.04f;
		else if (depth >= 21 && depth <= 24) chance = 0.10f;
		else return;
		if (level == null || flameSlimeExists(mobs, level)) return;
		if (Random.Float() < chance) {
			mobs.add( FlameSlime.class );
		}
	}

	//火焰史莱姆存在性检查（同层至多 1 只）：当前刷怪池 + 本层已生成实例（level.mobs）
	private static boolean flameSlimeExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == FlameSlime.class) {
				return true;
			}
		}
		for (Mob m : level.mobs) {
			if (m instanceof FlameSlime) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 钢牙史莱姆：仅"词条挑战"(AFFIX_CHALLENGE)开启时，第 4 层的每条史莱姆槽位按 22% 概率替换为本怪。
	 * 标准池与混沌池共用同一入口；混沌池为随机生成，命中史莱姆条目时同样替换。
	 * 池中第 4 层有 2 条 Slime，各自独立判定 → 同层最多同时出现 2 只（用户口径）。
	 */
	private static void applySteelToothSlime(ArrayList<Class<? extends Mob>> mobs, int depth) {
		if (depth != 4) return;
		if (!Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) return;
		for (int i = 0; i < mobs.size(); i++) {
			if (mobs.get(i) == Slime.class && Random.Float() < 0.22f) {
				mobs.set(i, SteelToothSlime.class);
			}
		}
	}

	/**
	 * 小熊：除观察者模式外，3~4 层每层独立 10% 概率补位 1 只（不替换现有怪；同层至多 1 只）。
	 * 注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	 */
	private static void tryAddBear(ArrayList<Class<? extends Mob>> mobs, int depth, Level level) {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (depth != 3 && depth != 4) return;
		if (level == null || bearExists(mobs, level)) return;
		if (Random.Float() < 0.10f) {
			mobs.add( Bear.class );
		}
	}

	/**
	 * 蟑螂：除观察者模式外，6~9 层每层独立 2% 概率补位 1 只（不替换现有怪；同层至多 1 只）。
	 * 11~14 层的固定槽位见 standardMobRotation（那里直接占一个刷怪位）。
	 * 注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	 */
	private static void tryAddCaveCockroach(ArrayList<Class<? extends Mob>> mobs, int depth, Level level) {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (depth < 6 || depth > 9) return;
		if (level == null || caveCockroachExists(mobs, level)) return;
		if (Random.Float() < 0.02f) {
			mobs.add( CaveCockroach.class );
		}
	}

	/**
	 * 黑暗触手（2026-11-13）：18~19 / 21~24 层每批刷怪池独立 4% 概率补位 1 只
	 * （不替换现有怪；同层自然刷出至多 1 只）；观察者模式不生成。
	 * 20 层为 BOSS 层，不在区间内自然不出现；不进混沌随机池（特殊机制怪）。
	 * 注意：初始刷怪发生在 level.create() 阶段，此时 Dungeon.level 尚未赋值，必须用传入的 level 参数。
	 */
	private static void tryAddDarkTentacle(ArrayList<Class<? extends Mob>> mobs, int depth, Level level) {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (!((depth >= 18 && depth <= 19) || (depth >= 21 && depth <= 24))) return;
		if (level == null || darkTentacleExists(mobs, level)) return;
		if (Random.Float() < 0.04f) {
			mobs.add( DarkTentacle.class );
		}
	}

	private static boolean darkTentacleExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == DarkTentacle.class) return true;
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof DarkTentacle) return true;
			}
		}
		return false;
	}

	/**
	 * 末影人（2026-11-20 稀有怪）：11~14 / 16~19 层每批刷怪池 4% 概率补位 1 只，不替换现有怪位。
	 * 同层至多 1 只；观察者模式不生成；15 层与 20 层不参与。
	 */
	private static void tryAddEnderman(ArrayList<Class<? extends Mob>> mobs, int depth, Level level) {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (!((depth >= 11 && depth <= 14) || (depth >= 16 && depth <= 19))) return;
		if (level == null || endermanExists(mobs, level)) return;
		if (Random.Float() < 0.04f) {
			mobs.add( Enderman.class );
		}
	}

	private static boolean endermanExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == Enderman.class) return true;
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof Enderman) return true;
			}
		}
		return false;
	}

	private static boolean caveCockroachExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == CaveCockroach.class) return true;
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof CaveCockroach) return true;
			}
		}
		return false;
	}

	/** 小熊存在性检查（同层至多 1 只）：刷怪池是否已排入 + 本层是否已生成实例。 */
	private static boolean bearExists(ArrayList<Class<? extends Mob>> mobs, Level level) {
		for (Class<? extends Mob> cl : mobs) {
			if (cl == Bear.class) return true;
		}
		if (level != null) {
			for (Mob m : level.mobs) {
				if (m instanceof Bear) return true;
			}
		}
		return false;
	}

	//returns a rotation of standard mobs, unshuffled.
	private static ArrayList<Class<? extends Mob>> standardMobRotation( int depth ){
		switch(depth){

			// Sewers
			case 1: default:
				//3x rat, 1x snake
				return new ArrayList<>(Arrays.asList(
						Rat.class, Rat.class, Rat.class,
						Snake.class));
			case 2:
				//2x rat, 1x snake, 2x gnoll
				return new ArrayList<>(Arrays.asList(Rat.class, Rat.class,
						Snake.class,
						Gnoll.class, Gnoll.class));
			case 3:
				//1x rat, 1x snake, 3x gnoll, 1x swarm, 1x crab
				return new ArrayList<>(Arrays.asList(Rat.class,
						Snake.class,
						Gnoll.class, Gnoll.class, Gnoll.class,
						Swarm.class,
						Crab.class));
			case 4: case 5:
				//1x gnoll, 1x swarm, 2x crab, 2x slime (+1x giant slime, +1x corroding slime)
				//巨型/腐蚀史莱姆各1只，出现频率低于(2只)史莱姆，其中腐蚀史莱姆比巨型稍常见
				return new ArrayList<>(Arrays.asList(Gnoll.class,
						Swarm.class,
						Crab.class, Crab.class,
						Slime.class, Slime.class,
						CorrodingSlime.class,
						GiantSlime.class));

			// Prison
			case 6:
				//3x skeleton, 1x thief, 1x swarm (+3x altered skeleton)
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class, Skeleton.class,
						AlteredSkeleton.class, AlteredSkeleton.class, AlteredSkeleton.class,
						Thief.class,
						Swarm.class));
			case 7:
				//3x skeleton, 1x thief, 1x DM-100, 1x guard (+3x altered skeleton, +1x muscle guard)
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class, Skeleton.class,
						AlteredSkeleton.class, AlteredSkeleton.class, AlteredSkeleton.class,
						Thief.class,
						DM100.class,
						Guard.class,
						MuscleGuard.class));
			case 8:
				//2x skeleton, 1x thief, 2x DM-100, 2x guard, 1x necromancer (+2x altered skeleton, +2x muscle guard)
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class,
						AlteredSkeleton.class, AlteredSkeleton.class,
						Thief.class,
						DM100.class, DM100.class,
						Guard.class, Guard.class,
						MuscleGuard.class, MuscleGuard.class,
						Necromancer.class));
			case 9: case 10:
				//1x skeleton, 1x thief, 2x DM-100, 2x guard, 2x necromancer (+1x altered skeleton, +2x muscle guard)
				return new ArrayList<>(Arrays.asList(Skeleton.class,
						AlteredSkeleton.class,
						Thief.class,
						DM100.class, DM100.class,
						Guard.class, Guard.class,
						MuscleGuard.class, MuscleGuard.class,
						Necromancer.class, Necromancer.class));

			// Caves
			case 11:
				//1x 蟑螂(带4只跟随), 2x bat, 1x brute, 1x shaman (+1x witch)
				return new ArrayList<>(Arrays.asList(
						CaveCockroach.class, Bat.class, Bat.class,
						Brute.class,
						Shaman.random(),
						Witch.class));
			case 12:
				//1x 蟑螂(带4只跟随), 1x bat, 2x brute, 1x shaman, 1x spinner (+1x witch)
				return new ArrayList<>(Arrays.asList(
						CaveCockroach.class, Bat.class,
						Brute.class, Brute.class,
						Shaman.random(),
						Spinner.class,
						Witch.class));
			case 13:
				//1x 蟑螂(带4只跟随), 2x brute, 2x shaman, 2x spinner, 1x DM-200 (+1x witch)
				return new ArrayList<>(Arrays.asList(
						CaveCockroach.class,
						Brute.class, Brute.class,
						Shaman.random(), Shaman.random(),
						Spinner.class, Spinner.class,
						DM200.class,
						Witch.class));
			case 14: case 15: {
				//1x bat, 1x brute, 2x shaman, 2x spinner, 2x DM-300 (+2x witch for 14, 15层也有一条以保权重一致)
				ArrayList<Class<? extends Mob>> list = new ArrayList<>(Arrays.asList(
						Bat.class,
						Brute.class,
						Shaman.random(), Shaman.random(),
						Spinner.class, Spinner.class,
						DM200.class, DM200.class,
						Witch.class));
				//2026-11-06 玩家口径：蟑螂出现在 11~14 层（15 层不在范围内，仅 14 层替换一只蝙蝠）
				if (depth == 14) list.set( 0, CaveCockroach.class );
				return list;
			}

			// City
			case 16:
				//3x ghoul, 1x elemental, 1x warlock
				return new ArrayList<>(Arrays.asList(
						Ghoul.class, Ghoul.class, Ghoul.class,
						Elemental.random(),
						Warlock.class));
			case 17:
				//1x ghoul, 2x elemental, 1x warlock, 1x monk
				return new ArrayList<>(Arrays.asList(
						Ghoul.class,
						Elemental.random(), Elemental.random(),
						Warlock.class,
						Monk.class));
			case 18:
				//1x ghoul, 1x elemental, 2x warlock, 2x monk, 1x golem
				return new ArrayList<>(Arrays.asList(
						Ghoul.class,
						Elemental.random(),
						Warlock.class, Warlock.class,
						Monk.class, Monk.class,
						Golem.class));
			case 19: case 20:
				//1x elemental, 2x warlock, 2x monk, 3x golem
				return new ArrayList<>(Arrays.asList(
						Elemental.random(),
						Warlock.class, Warlock.class,
						Monk.class, Monk.class,
						Golem.class, Golem.class, Golem.class));

			// Halls
			case 21:
				//2x succubus, 1x evil eye
				return new ArrayList<>(Arrays.asList(
						Succubus.class, Succubus.class,
						Eye.class));
			case 22:
				//1x succubus, 1x evil eye
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class));
			case 23:
				//1x succubus, 2x evil eye, 1x scorpio
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class, Eye.class,
						Scorpio.class));
			case 24: case 25: case 26:
				//1x succubus, 2x evil eye, 3x scorpio
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class, Eye.class,
						Scorpio.class, Scorpio.class, Scorpio.class));

			//最终之地（27~29层）：黑暗机器人为主，黑暗战甲/持盾战甲低概率混入
			case 27:
			case 28:
			case 29:
				//3x walker bot + 3x flyer bot 为主；各 1x 战甲/持盾甲低概率（合计 2/8）
				return new ArrayList<>(Arrays.asList(
						DarkWalkerBot.class, DarkWalkerBot.class, DarkWalkerBot.class,
						DarkFlyerBot.class, DarkFlyerBot.class, DarkFlyerBot.class,
						DarkWarArmor.class, DarkShieldArmor.class));
			//第30层为BOSS层（FinaleBossLevel），不走普通刷怪池
			case 31:
				//最终之地终点层：黑暗系列混合（实际初始刷怪由 FinaleLevel.createMobs 摆放）
				return new ArrayList<>(Arrays.asList(
						DarkWalkerBot.class, DarkWalkerBot.class,
						DarkFlyerBot.class, DarkFlyerBot.class,
						DarkWarArmor.class, DarkWarArmor.class,
						DarkShieldArmor.class));
		}

	}

	/**
	 * 黑暗法师：26~29 层 15% 补位、20~24 层 1.5% 补位；同层至多 1 只。
	 * 20 层是 BOSS 层，实际只在 21~24 生效。
	 */
	private static void addDarkMage( ArrayList<Class<? extends Mob>> mobs, int depth, Level level ) {
		float chance;
		if (depth >= 26 && depth <= 29) {
			chance = 0.15f;
		} else if (depth >= 20 && depth <= 24) {
			chance = 0.015f;
		} else {
			return;
		}
		if (Dungeon.bossLevel( depth )) return;
		if (Random.Float() >= chance) return;
		if (darkBotExists( mobs, level, DarkMage.class )) return;
		mobs.add( DarkMage.class );
	}

	/**
	 * 拳法大师变种（2026-11-04）：刷怪池刷出武僧大师时 30% 概率替换为拳法大师。
	 * 仅困难词条挑战（词条挑战+更难开关）/精英强敌挑战下生效，普通模式永不生成。
	 * 在 Level.createMob 唯一实例化出口调用，覆盖标准池/混沌池/击杀补刷全部路径；
	 * BOSS精英守卫、古神召唤等特殊召唤不走 createMob，不参与替换。
	 */
	public static Class<? extends Mob> rollFistMaster( Class<? extends Mob> cls ){
		if (cls == Senior.class
				&& ((Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && com.shatteredpixel.shatteredpixeldungeon.SPDSettings.harderAffixChallenge())
					|| Dungeon.isChallenged( Challenges.CHAMPION_ENEMIES ))
				&& Random.Float() < 0.30f) {
			return FistMaster.class;
		}
		return cls;
	}

	//has a chance to add a rarely spawned mobs to the rotation
	public static void addRareMobs( int depth, ArrayList<Class<?extends Mob>> rotation ){
		switch (depth){

			// Sewers
			default:
				return;
			case 4:
				if (Random.Float() < 0.025f) rotation.add(Thief.class);
				return;

			// Prison
			case 9:
				if (Random.Float() < 0.025f) rotation.add(Bat.class);
				return;

			// Caves
			case 14:
				if (Random.Float() < 0.025f) rotation.add(Ghoul.class);
				return;

			// City
			case 19:
				if (Random.Float() < 0.025f) rotation.add(Succubus.class);
				return;
		}
	}

	//唤魔法师：每只生成出来的亡灵法师有 3% 概率直接替换为稀有变种
	private static void applySpellcallerReplacement(ArrayList<Class<?extends Mob>> rotation) {
		for (int i = 0; i < rotation.size(); i++) {
			if (rotation.get(i) == Necromancer.class && Random.Float() < 0.03f) {
				rotation.set(i, SpellcallerNecromancer.class);
			}
		}
	}

	//switches out regular mobs for their alt versions when appropriate
	//新手楼层调整（2026-11-05）：6~9 / 11~14 层新手期不生成精英怪 → 稀有变体与唤魔法师替换整体跳过
	private static void swapMobAlts(ArrayList<Class<?extends Mob>> rotation, int depth) {
		if (com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)){
			return;
		}
		applySpellcallerReplacement(rotation);
		float altChance = 1 / 50f * RatSkull.exoticChanceMultiplier();
		//试炼之地（2026-10-31）：稀有怪（白化鼠/流亡豺狼/寄居蟹/腐蚀史莱姆等）概率 +10 个百分点。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			altChance += 0.10f;
		}
		for (int i = 0; i < rotation.size(); i++) {
			if (Random.Float() < altChance) {
				Class<? extends Mob> cl = rotation.get(i);
				Class<? extends Mob> alt = RARE_ALTS.get(cl);
				if (alt != null) {
					rotation.set(i, alt);
				}
			}
		}
	}

	private static void addDeathCaveElites(int depth, ArrayList<Class<? extends Mob>> rotation, Level level) {
		if (!Dungeon.deathCaveThisRun || depth < 11 || depth > 14
				|| level == null || com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.eliteSpawnBlocked(depth)) {
			return;
		}
		if (Random.Float() < 0.04f && !deathCaveEliteExists(DeathCaveDZ101.class, rotation, level)) {
			rotation.add(DeathCaveDZ101.class);
		}
		if (Random.Float() < 0.04f && !deathCaveEliteExists(DeathCaveAntiMagicRobot.class, rotation, level)) {
			rotation.add(DeathCaveAntiMagicRobot.class);
		}
		if (Random.Float() < 0.04f && !deathCaveEliteExists(DeathCaveStoneBreaker.class, rotation, level)) {
			rotation.add(DeathCaveStoneBreaker.class);
		}
	}

	private static boolean deathCaveEliteExists(Class<? extends Mob> cls,
			ArrayList<Class<? extends Mob>> rotation, Level level) {
		if (rotation.contains(cls)) return true;
		for (Mob mob : level.mobs) {
			if (cls.isInstance(mob)) return true;
		}
		return false;
	}

	public static final HashMap<Class<?extends Mob>, Class<?extends Mob>> RARE_ALTS = new HashMap<>();
	static {
		RARE_ALTS.put(Rat.class,            Albino.class);
		RARE_ALTS.put(Gnoll.class,          GnollExile.class);
		RARE_ALTS.put(Crab.class,           HermitCrab.class);
		RARE_ALTS.put(Slime.class,          CausticSlime.class);

		RARE_ALTS.put(Thief.class,          Bandit.class);
		RARE_ALTS.put(Necromancer.class,    SpectralNecromancer.class);

		RARE_ALTS.put(Brute.class,          ArmoredBrute.class);
		RARE_ALTS.put(DM200.class,          DM201.class);

		RARE_ALTS.put(Monk.class,           Senior.class);
		//swapping to chaos elemental actually happens in Elemental.random
		RARE_ALTS.put(Elemental.class,      Elemental.ChaosElemental.class);

		RARE_ALTS.put(Scorpio.class,        Acidic.class);
	}

	//图鉴「稀有怪物」(Bestiary.RARE) 按楼层段归属，供需要"稀有单位"的场合使用（古神召唤、BOSS精英守卫）。
	//楼层段：region = (depth-1)/5 + 1（1~5→1，6~10→2，11~15→3，16~20→4，21~25→5）。
	//已排除无法作为主动索敌敌人的条目：角羊(中立)、幽灵食人鱼(需水域)、水晶拟态/装甲雕像(特殊放置)。
	private static final HashMap<Integer, Class<?extends Mob>[]> RARE_BY_REGION = new HashMap<>();
	static {
		RARE_BY_REGION.put(1, new Class[]{ Albino.class, GnollExile.class, HermitCrab.class, CausticSlime.class, SnakeKing.class, GoblinElite.class });
		RARE_BY_REGION.put(2, new Class[]{ Bandit.class, SpectralNecromancer.class, GiantZombie.class, RedEyeGiantZombie.class, SniperGuard.class });
		RARE_BY_REGION.put(3, new Class[]{ ArmoredBrute.class, DM201.class, Elemental.ChaosElemental.class, FullArmorShieldBrute.class, TormentedSpirit.class,
				DeathCaveAntiMagicRobot.class, DeathCaveDZ101.class, DeathCaveStoneBreaker.class });
		//黑暗触手（2026-11-13）：18~19 / 21~24 层稀有怪，绝命精英替换同样可用
		RARE_BY_REGION.put(4, new Class[]{ Senior.class, Acidic.class, GiantSwordGuard.class, LegendaryGolem.class, DarkTentacle.class });
		RARE_BY_REGION.put(5, new Class[]{ XingTian.class, DarkTentacle.class });
	}

	/** 当前楼层段可用的稀有怪池（图鉴 RARE 分类，按楼层过滤）。可能为空，调用方需自行回退普通刷怪池。 */
	public static ArrayList<Class<? extends Mob>> rareMobPool(int depth){
		//试炼之地：连续层号 1~18 映射到等效主线深度（显式传 28/29 的终局召唤不受影响）。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				&& depth >= 1 && depth <= com.shatteredpixel.shatteredpixeldungeon.TrialMode.FINAL_FLOOR) {
			depth = com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth(depth);
		}
		return rareMobPoolContent(depth);
	}

	/** 已是等效主线深度的稀有池（不再做试炼映射，供已映射过的刷怪入口复用）。 */
	private static ArrayList<Class<? extends Mob>> rareMobPoolContent(int depth){
		int region = Math.max(1, Math.min(5, (depth - 1) / 5 + 1));
		ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
		Class<? extends Mob>[] arr = RARE_BY_REGION.get(region);
		if (arr != null){
			pool.addAll(Arrays.asList(arr));
		}
		//新手保护机制（2026-10-15）：前 3 局稀有池（BOSS词条/最终BOSS召唤）同样不出现蛇王
		//2026-10-30 玩家口径：蛇王不出现在前 3 层（BOSS 召唤/精英守卫等稀有池同样剔除）
		if (MetaProgress.newbieProtectionActive() || depth <= 3){
			pool.remove( SnakeKing.class );
		}
		return pool;
	}
}
