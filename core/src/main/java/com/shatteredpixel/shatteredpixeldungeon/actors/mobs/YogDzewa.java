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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixSuppress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimeout;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.AimLine;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LarvaSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.YogSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class YogDzewa extends Mob {

	{
		spriteClass = YogSprite.class;

		//词条挑战：BOSS 血量 ×2（按初始血量算，与更强BOSS加法叠加）
		//玩家口径 2026-10-29：基础生命 +1000（1000 → 2000）
		HP = HT = BossAffixFuncs.bossHp( 2000, 0 );
		BossAffixFuncs.applyToBoss( this );

		EXP = 50;

		//so that allies can attack it. States are never actually used.
		state = HUNTING;

		viewDistance = 12;

		properties.add(Property.BOSS);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.DEMONIC);
		properties.add(Property.STATIC);
	}

	private int phase = 0;

	/** 每个召唤巨手的阶段需要打掉的最大生命比例（玩家口径 2026-11-04：19%）。 */
	private static final float PHASE_LOSS_RATIO = 0.19f;

	/** 第 p 个阶段的地板血量：每阶段正好损失最大生命的 19%。 */
	private int phaseHpFloor( int p ){
		return (int)(HT - Math.round( HT * PHASE_LOSS_RATIO * p ));
	}

	private float abilityCooldown;
	private static final int MIN_ABILITY_CD = 10;
	private static final int MAX_ABILITY_CD = 15;

	private float summonCooldown;
	private static final int MIN_SUMMON_CD = 10;
	private static final int MAX_SUMMON_CD = 15;

	/** 本层古神已召唤出的幼虫累计数（限制版「前 3 只」口径；随档保存）。 */
	private int larvaSpawned = 0;

	/**
	 * 最终之地30层占位BOSS（玩家口径 2026-10-25）：
	 * 无限召唤 + 固定召唤间隔（不再随机、不再随阶段缩短）。
	 * 由 FinaleBossLevel 生成古神时开启；随档保存。
	 */
	private boolean endlessSummon = false;

	public void setEndlessSummon(boolean endless) {
		endlessSummon = endless;
	}

	//词条模式专属：血量低于50%后每隔 AUTO_SUMMON_INTERVAL 回合在随机位置召唤2只随机怪（独立冷却，不影响原召唤），无波数上限
	private float autoSummonCooldown;
	/** 已进行的自动刷怪波数（仅统计/存档用；词条模式血量<50%后无限刷怪） */
	private int autoSummonWaves;
	private static final int AUTO_SUMMON_INTERVAL = 12;
	private static final int AUTO_SUMMON_COUNT = 2;
	private static final float AUTO_SUMMON_LIFETIME = 40f;
	private static final float AUTO_SUMMON_RARE_CHANCE_AFFIX = 0.20f;

	//普通模式专属：血量首次低于50%时在四周召唤4只随机20~24层怪物（一次性，40回合后消失）
	private boolean halfHpSummoned;
	private static final int HALF_HP_SUMMON_COUNT = 4;
	private static final int HALF_HP_SUMMON_DEPTH_MIN = 20;
	private static final int HALF_HP_SUMMON_DEPTH_MAX = 24;

	//词条模式（困难词条挑战）专属：蓄力激光（第1回合锁定 → 第2/3回合蓄力 → 第4回合发射）
	private static final int AIM_INTERVAL = 16;            //两次瞄准之间的间隔（回合）
	private static final int AIM_TOTAL_TURNS = 4;          //第1回合线出现，第4回合发射
	private static final float AIM_DAMAGE_RATIO = 0.99f;   //当前生命值 99%
	private float aimCooldown = AIM_INTERVAL;              //距下次开始瞄准的回合数
	private int aimPhase;                                  //0=未瞄准；1=锁定；2/3=蓄力；4=发射
	private boolean aimActive;                             //是否处于瞄准/蓄力流程
	private boolean lowHpAimed;                            //50% 紧急触发是否已用（每场一次）
	private AimLine aimLine;                               //运行时红色连线（不入存档）

	//词条模式（困难词条挑战）专属：25% 血量四角召唤（一次性）
	private boolean quarterSummoned;
	private static final int QUARTER_SUMMON_DEPTH_MIN = 16;
	private static final int QUARTER_SUMMON_DEPTH_MAX = 24;

	//词条模式（困难词条挑战）专属：「词条限制」——首次发现玩家施加10回合，之后每20回合重复（玩家口径 2026-10-11）
	private boolean affixSuppressSeen;      //是否已在本次战斗中首次发现玩家并施加
	private int affixSuppressCd;            //距下次重复施加的回合数
	private static final int AFFIX_SUPPRESS_INTERVAL = 20;
	private static final int AFFIX_SUPPRESS_TURNS = AffixSuppress.DEFAULT_TURNS;

	//古神·六向激光（玩家口径 2026-10-30，所有模式生效）：每 15 个古神行动回合标记自身六个方向，
	//下一次行动沿这六条方向发射湮灭射线
	private static final int SIX_LASER_INTERVAL = 15;
	private static final int[][] SIX_LASER_DIRS = {
			{0, -1}, {1, -1}, {1, 1}, {0, 1}, {-1, 1}, {-1, -1}   //上 / 右上 / 右下 / 下 / 左下 / 左上
	};
	//困难词条挑战或「绝命头目」挑战下改为八向（补上正左、正右）
	private static final int[][] SIX_LASER_DIRS_8 = {
			{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}
	};
	private static final float SIX_LASER_MARK_HOLD = 3f;    //标记保持的回合数（覆盖到古神下一次行动）
	private int sixLaserCd = SIX_LASER_INTERVAL;            //距下次标记的回合数
	private boolean sixLaserArmed;                          //已标记、下次行动发射

	//四角召唤附加的精英效果池（同「精英守卫」）
	@SuppressWarnings("unchecked")
	private static final Class<?extends ChampionEnemy>[] QUARTER_CHAMPIONS = new Class[]{
			ChampionEnemy.Blazing.class,
			ChampionEnemy.Projecting.class,
			ChampionEnemy.AntiMagic.class,
			ChampionEnemy.Giant.class,
			ChampionEnemy.Blessed.class,
			ChampionEnemy.Growing.class,
	};

	private static Class getPairedFist(Class fist){
		if (fist == YogFist.BurningFist.class) return YogFist.SoiledFist.class;
		if (fist == YogFist.SoiledFist.class) return YogFist.BurningFist.class;
		if (fist == YogFist.RottingFist.class) return YogFist.RustedFist.class;
		if (fist == YogFist.RustedFist.class) return YogFist.RottingFist.class;
		if (fist == YogFist.BrightFist.class) return YogFist.DarkFist.class;
		if (fist == YogFist.DarkFist.class) return YogFist.BrightFist.class;
		return null;
	}

	private ArrayList<Class> fistSummons = new ArrayList<>();
	private ArrayList<Class> challengeSummons = new ArrayList<>();
	{
		//offset seed slightly to avoid output patterns
		Random.pushGenerator(Dungeon.seedCurDepth()+1);
			fistSummons.add(Random.Int(2) == 0 ? YogFist.BurningFist.class : YogFist.SoiledFist.class);
			fistSummons.add(Random.Int(2) == 0 ? YogFist.RottingFist.class : YogFist.RustedFist.class);
			fistSummons.add(Random.Int(2) == 0 ? YogFist.BrightFist.class : YogFist.DarkFist.class);
			Random.shuffle(fistSummons);
			//randomly place challenge summons so that two fists of a pair can never spawn together
			if (Random.Int(2) == 0){
				challengeSummons.add(getPairedFist(fistSummons.get(1)));
				challengeSummons.add(getPairedFist(fistSummons.get(2)));
				challengeSummons.add(getPairedFist(fistSummons.get(0)));
			} else {
				challengeSummons.add(getPairedFist(fistSummons.get(2)));
				challengeSummons.add(getPairedFist(fistSummons.get(0)));
				challengeSummons.add(getPairedFist(fistSummons.get(1)));
			}
		Random.popGenerator();
	}

	private ArrayList<Class> regularSummons = new ArrayList<>();
	{
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
			for (int i = 0; i < 6; i++){
				if (i >= 4){
					regularSummons.add(YogRipper.class);
				} else if (i >= Statistics.spawnersAlive){
					regularSummons.add(Larva.class);
				} else {
					regularSummons.add( i % 2 == 0 ? YogEye.class : YogScorpio.class);
				}
			}
		} else {
			for (int i = 0; i < 4; i++){
				if (i >= Statistics.spawnersAlive){
					regularSummons.add(Larva.class);
				} else {
					regularSummons.add(YogRipper.class);
				}
			}
		}
		Random.shuffle(regularSummons);
	}

	private ArrayList<Integer> targetedCells = new ArrayList<>();

	@Override
	public int attackSkill(Char target) {
		return INFINITE_ACCURACY;
	}

	//词条模式：古神基础防御提升至 10~30（仅词条挑战 + BOSS 层生效；普通模式维持原样 0）
	@Override
	public int drRoll() {
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && Dungeon.bossLevel()){
			return super.drRoll() + Random.NormalIntRange(10, 30);
		}
		return super.drRoll();
	}

	@SuppressWarnings({"unchecked"})
	@Override
	protected boolean act() {
		//char logic
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		throwItems();

		sprite.hideAlert();
		sprite.hideLost();

		//mob logic
		enemy = chooseEnemy();

		enemySeen = enemy != null && enemy.isAlive() && fieldOfView[enemy.pos] && enemy.invisible <= 0;
		//end of char/mob logic

		//困难词条挑战·词条限制：首次发现玩家施加10回合，之后每20回合重复（玩家口径 2026-10-11）
		updateAffixSuppress();

		//古神·六向/八向激光：标记 → 下回合发射（所有模式生效）
		//玩家口径 2026-10-31：这是「技能」，标记回合与发射回合都只走技能逻辑 ——
		//本回合不再进行普通攻击（湮灭射线）也不再重新瞄准，且不会被麻痹/眩晕/失明/玩家隐身打断。
		boolean sixLaserFiring = sixLaserArmed;
		updateSixLaser();
		boolean sixLaserSkillTurn = sixLaserFiring || sixLaserArmed;

		if (phase == 0){
			if (Dungeon.hero.viewDistance >= Dungeon.level.distance(pos, Dungeon.hero.pos)) {
				Dungeon.observe();
			}
			if (Dungeon.level.heroFOV[pos]) {
				notice();
			}
		}

		if (phase == 0){
			spend(TICK);
			return true;
		} else {

			//技能回合（八向激光标记/发射）不出手：此前瞄准好的普通攻击起手直接作废，
			//避免把已经过期的红线留到下一回合成「无预警命中」
			if (sixLaserSkillTurn) {
				targetedCells.clear();
			} else
			//delay fire on a rooted hero
			if (!targetedCells.isEmpty() && !Dungeon.hero.rooted) {
				boolean terrainAffected = false;
				HashSet<Char> affected = new HashSet<>();
				for (int i : targetedCells) {
					Ballistica b = new Ballistica(pos, i, Ballistica.WONT_STOP);
					//shoot beams
					sprite.parent.add(new Beam.DeathRay(sprite.center(), DungeonTilemap.raisedTileCenterToWorld(b.collisionPos)));
					for (int p : b.path) {
						Char ch = Actor.findChar(p);
						if (ch != null && (ch.alignment != alignment || ch instanceof Bee)) {
							affected.add(ch);
						}
						if (Dungeon.level.flamable[p]) {
							Dungeon.level.destroy(p);
							GameScene.updateMap(p);
							terrainAffected = true;
						}
					}
				}
				Sample.INSTANCE.play( Assets.Sounds.RAY );
				if (terrainAffected) {
					Dungeon.observe();
				}
				Invisibility.dispel(this);
				for (Char ch : affected) {

					if (ch == Dungeon.hero) {
						Statistics.bossScores[4] -= 500;
					}

					if (hit( this, ch, true )) {
						if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) {
							ch.damage(Random.NormalIntRange(30, 50), new Eye.DeathGaze());
						} else {
							ch.damage(Random.NormalIntRange(20, 30), new Eye.DeathGaze());
						}
						//玩家口径 2026-10-29：主段额外附带目标最大生命 10% 的魔法伤害；
						//后续 3 段各附带 3% 最大生命魔法伤害（困难词条 6%），取代原来的固定 11/16
						if (ch.isAlive()){
							ch.damage(Math.max(1, Math.round(ch.HT * 0.10f)), new Eye.DeathGaze());
						}
						float segRatio = affixHarder() ? 0.06f : 0.03f;
						for (int k = 0; k < 3 && ch.isAlive(); k++){
							ch.damage(Math.max(1, Math.round(ch.HT * segRatio)), new Eye.DeathGaze());
						}
						if (Dungeon.level.heroFOV[pos]) {
							ch.sprite.flash();
							CellEmitter.center(pos).burst(PurpleParticle.BURST, Random.IntRange(1, 2));
						}
						if (!ch.isAlive() && ch == Dungeon.hero) {
							Badges.validateDeathFromEnemyMagic();
							Dungeon.fail(this);
							GLog.n(Messages.get(Char.class, "kill", name()));
						}
					} else {
						ch.sprite.showStatus( CharSprite.NEUTRAL,  ch.defenseVerb() );
					}
				}
				targetedCells.clear();
			}

			//技能回合不重新瞄准普通攻击（冷却原样保留，下一回合照常出手）
			if (!sixLaserSkillTurn && abilityCooldown <= 0){

				int beams = 1 + (HT - HP)/400;
				HashSet<Integer> affectedCells = new HashSet<>();
				for (int i = 0; i < beams; i++){

					int targetPos = Dungeon.hero.pos;
					if (i != 0){
						do {
							targetPos = Dungeon.hero.pos + PathFinder.NEIGHBOURS8[Random.Int(8)];
						} while (Dungeon.level.trueDistance(pos, Dungeon.hero.pos)
								> Dungeon.level.trueDistance(pos, targetPos));
					}
					targetedCells.add(targetPos);
					Ballistica b = new Ballistica(pos, targetPos, Ballistica.WONT_STOP);
					affectedCells.addAll(b.path);
				}

				//remove one beam if multiple shots would cause every cell next to the hero to be targeted
				boolean allAdjTargeted = true;
				for (int i : PathFinder.NEIGHBOURS9){
					if (!affectedCells.contains(Dungeon.hero.pos + i) && Dungeon.level.passable[Dungeon.hero.pos + i]){
						allAdjTargeted = false;
						break;
					}
				}
				if (allAdjTargeted){
					targetedCells.remove(targetedCells.size()-1);
				}

				//don't want to overly punish players with slow move or attack speed
				float delay = GameMath.gate(TICK, (int)Math.ceil(Dungeon.hero.cooldown()), 3*TICK);

				for (int i : targetedCells){
					Ballistica b = new Ballistica(pos, i, Ballistica.WONT_STOP);
					for (int p : b.path){
						GameScene.targetedCell(p, delay);
						affectedCells.add(p);
					}
				}

				spend( delay );
				Dungeon.hero.interrupt();

				abilityCooldown += Random.NormalFloat(MIN_ABILITY_CD, MAX_ABILITY_CD);
				abilityCooldown -= (phase - 1);

			} else {
				spend(TICK);
			}

			while (summonCooldown <= 0){

				Class<?extends Mob> cls = regularSummons.remove(0);
				Mob summon = Reflection.newInstance(cls);
				regularSummons.add(cls);

				int spawnPos = -1;
				for (int i : PathFinder.NEIGHBOURS8){
					if (Actor.findChar(pos+i) == null){
						if (spawnPos == -1 || Dungeon.level.trueDistance(Dungeon.hero.pos, spawnPos) > Dungeon.level.trueDistance(Dungeon.hero.pos, pos+i)){
							spawnPos = pos + i;
						}
					}
				}

				//if no other valid spawn spots exist, try to kill an adjacent sheep to spawn anyway
				if (spawnPos == -1){
					for (int i : PathFinder.NEIGHBOURS8){
						if (Actor.findChar(pos+i) instanceof Sheep){
							if (spawnPos == -1 || Dungeon.level.trueDistance(Dungeon.hero.pos, spawnPos) > Dungeon.level.trueDistance(Dungeon.hero.pos, pos+i)){
								spawnPos = pos + i;
							}
						}
					}
					if (spawnPos != -1){
						Actor.findChar(spawnPos).die(null);
					}
				}

				if (spawnPos != -1) {
					summon.pos = spawnPos;
					GameScene.add( summon );
					//幼虫限制版：第 4 只起不分裂、不限伤（前 3 只按召唤顺序计，随档保存）
					if (summon instanceof Larva){
						larvaSpawned++;
						((Larva) summon).restricted = larvaSpawned > 3 && !larvaFullPower();
					}
					//词条挑战·BOSS词条：召唤物增幅
					BossAffixFuncs.onSummon(this, summon);
					Actor.add( new Pushing( summon, pos, summon.pos ) );
					summon.beckon(Dungeon.hero.pos);
					Dungeon.level.occupyCell(summon);

					if (endlessSummon) {
						//固定间隔，不随机、不随阶段缩短（阶段切换的一次性爆发也归一到固定间隔）
						summonCooldown = MIN_SUMMON_CD;
					} else {
						summonCooldown += Random.NormalFloat(MIN_SUMMON_CD, MAX_SUMMON_CD) - (phase - 1);
						if (findFist() != null){
							summonCooldown += MIN_SUMMON_CD - (phase - 1);
						}
					}
				} else {
					break;
				}
			}

		}

		if (summonCooldown > 0) summonCooldown--;
		if (abilityCooldown > 0) abilityCooldown--;

		//词条模式专属：血量低于50%后开启无限刷怪，每隔 AUTO_SUMMON_INTERVAL 回合在随机位置召唤2只随机怪（无波数上限）
		//（普通模式不周期刷怪，改为血量低于50%时的一次性爆发，见 damage()）
		if (phase >= 1
				&& Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
				&& HP * 2 < HT){
			if (autoSummonCooldown <= 0){
				//成功刷出至少1只才计为1波并重新计时；无落点时下次行动再尝试
				if (tryAutoSummon()){
					autoSummonWaves++;
					autoSummonCooldown = AUTO_SUMMON_INTERVAL;
				}
			} else {
				autoSummonCooldown--;
			}
		}

		//词条模式（困难）专属：蓄力激光状态机（每回合优先判定断线，再推进锁定/蓄力/发射）
		if (phase >= 1 && affixHarder()){
			updateAim();
		}

		//extra fast abilities and summons at the final 100 HP
		if (phase == 5 && abilityCooldown > 2){
			abilityCooldown = 2;
		}
		//最终之地占位BOSS保持固定召唤间隔，不被最终阶段压缩
		if (!endlessSummon && phase == 5 && summonCooldown > 3){
			summonCooldown = 3;
		}

		return true;
	}

	/**
	 * 词条模式周期刷怪：在本层随机可达空格召唤2只随机怪（独立于原 summonCooldown），无波数上限（血量<50%期间持续）。
	 * - 每只有 AUTO_SUMMON_RARE_CHANCE_AFFIX 概率从图鉴稀有怪池抽取，否则取本层普通刷怪池；
	 * - 生成后主动索敌最近的英雄/友军；
	 * - 挂 SummonTimeout，40回合后自动消失。
	 * @return 是否至少成功召唤1只（全部失败时不消耗波次，下次行动重试）
	 */
	private boolean tryAutoSummon(){
		if (Dungeon.level == null || Dungeon.hero == null) return false;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++){
			if (!Dungeon.level.passable[i]) continue;
			if (Actor.findChar(i) != null) continue;
			if (i == pos || i == Dungeon.hero.pos) continue;
			cells.add(i);
		}
		if (cells.size() < AUTO_SUMMON_COUNT) return false;

		ArrayList<Class<? extends Mob>> normal = MobSpawner.getMobRotation(Dungeon.depth, Dungeon.level);
		ArrayList<Class<? extends Mob>> rare = MobSpawner.rareMobPool(Dungeon.depth);
		float rareChance = AUTO_SUMMON_RARE_CHANCE_AFFIX;

		int spawned = 0;
		for (int n = 0; n < AUTO_SUMMON_COUNT && !cells.isEmpty(); n++){
			int cell = cells.remove(Random.Int(cells.size()));

			ArrayList<Class<? extends Mob>> src = normal;
			if (!rare.isEmpty() && Random.Float() < rareChance) src = rare;
			if (src == null || src.isEmpty()) continue;

			Mob summon = Reflection.newInstance(Random.element(src));
			if (summon == null) continue;

			summon.pos = cell;
			GameScene.add(summon);
			Dungeon.level.occupyCell(summon);

			//主动索敌最近的英雄/友军
			Char nearest = nearestAlly(summon);
			if (nearest != null){
				summon.aggro(nearest);
			} else {
				summon.state = summon.HUNTING;
			}

			//40回合后消失
			Buff.affect(summon, SummonTimeout.class, AUTO_SUMMON_LIFETIME);
			//词条挑战·BOSS词条：召唤物增幅
			BossAffixFuncs.onSummon(this, summon);
			spawned++;
		}
		return spawned > 0;
	}

	private Char nearestAlly(Mob from){
		Char nearest = null;
		float best = Float.MAX_VALUE;
		for (Char c : Actor.chars()){
			if (c == from || !c.isAlive()) continue;
			if (c.alignment != Char.Alignment.ALLY) continue;
			float d = Dungeon.level.trueDistance(from.pos, c.pos);
			if (d < best){
				best = d;
				nearest = c;
			}
		}
		return nearest;
	}

	/**
	 * 普通模式专属：血量首次低于50%时在BOSS四周召唤4只随机20~24层的怪物（一次性）。
	 * - 优先紧邻8格；空闲位不足4个时扩大到2格范围（如拳手占位时）；
	 * - 每只独立随机一个楼层（20~24）取该层标准刷怪池；
	 * - 生成后主动索敌最近的英雄/友军，挂 SummonTimeout，40回合后消失。
	 * @return 是否至少成功召唤1只（全部失败时可下次重试）
	 */
	private boolean tryHalfHpSummon(){
		if (Dungeon.level == null || Dungeon.hero == null) return false;

		ArrayList<Integer> near = new ArrayList<>();
		ArrayList<Integer> far = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++){
			if (!Dungeon.level.passable[i]) continue;
			if (Actor.findChar(i) != null) continue;
			if (i == pos || i == Dungeon.hero.pos) continue;
			int d = Dungeon.level.distance(pos, i);
			if (d == 1)      near.add(i);
			else if (d == 2) far.add(i);
		}

		ArrayList<Integer> cells = new ArrayList<>();
		while (cells.size() < HALF_HP_SUMMON_COUNT && !near.isEmpty()){
			cells.add(near.remove(Random.Int(near.size())));
		}
		while (cells.size() < HALF_HP_SUMMON_COUNT && !far.isEmpty()){
			cells.add(far.remove(Random.Int(far.size())));
		}
		if (cells.isEmpty()) return false;

		if (Dungeon.level.heroFOV[pos]){
			GLog.n(Messages.get(this, "summon_burst"));
		}
		CellEmitter.get(pos).burst(ShadowParticle.UP, 25);

		int spawned = 0;
		for (int cell : cells){
			int depth = Random.IntRange(HALF_HP_SUMMON_DEPTH_MIN, HALF_HP_SUMMON_DEPTH_MAX);
			ArrayList<Class<? extends Mob>> pool = MobSpawner.getMobRotation(depth, Dungeon.level);
			if (pool == null || pool.isEmpty()) continue;

			Mob summon = Reflection.newInstance(Random.element(pool));
			if (summon == null) continue;

			summon.pos = cell;
			GameScene.add(summon);
			Dungeon.level.occupyCell(summon);

			//主动索敌最近的英雄/友军
			Char nearest = nearestAlly(summon);
			if (nearest != null){
				summon.aggro(nearest);
			} else {
				summon.state = summon.HUNTING;
			}

			//40回合后消失
			Buff.affect(summon, SummonTimeout.class, AUTO_SUMMON_LIFETIME);
			//词条挑战·BOSS词条：召唤物增幅
			BossAffixFuncs.onSummon(this, summon);
			spawned++;
		}
		return spawned > 0;
	}

	/** 蓄力激光生效条件：词条挑战 + 更难的词条挑战（困难词条挑战）。 */
	private static boolean affixHarder(){
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	/**
	 * 古神幼虫「全功率」条件（玩家口径 2026-11-01）：
	 * 只有开启绝命头目、或困难词条挑战（词条挑战 + 困难词条）时，每一只幼虫才都分裂且限伤；
	 * 其余模式只有本层古神召出的前 3 只享有该待遇，第 4 只起不分裂、不限额。
	 * 减负例外：12 挑战及以上且本局无传说天赋、无超级饰品时，即便开了绝命头目也退回「只前 3 只」。
	 */
	private static boolean larvaFullPower(){
		return !larvaMercy()
				&& (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) || affixHarder());
	}

	/** 12 挑战及以上 + 无传说天赋 + 无超级饰品（判定口径与 ExpertMode.active() 一致）。 */
	private static boolean larvaMercy(){
		return Challenges.activeChallenges() >= 12
				&& !Dungeon.legendTalentsEnabled
				&& !Dungeon.legendTalentChosen
				&& Dungeon.chosenLegendTalents.isEmpty()
				&& !Dungeon.superTrinketsEnabled;
	}

	/**
	 * 困难词条挑战·「词条限制」状态机（每回合由 act() 调用）：
	 * - 首次发现玩家（enemySeen 由假转真）→ 施加 10 回合；
	 * - 之后每 20 个古神行动回合重复施加一次。
	 * buff 效果见 AffixSuppress（读时抑制，到期精确还原）。
	 */
	private void updateAffixSuppress(){
		if (!affixHarder() || phase < 1) return;
		if (!enemySeen) return;              //只在"看见玩家"时推进，隐藏/离开视野不计数
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;

		if (!affixSuppressSeen){
			affixSuppressSeen = true;
			affixSuppressCd = AFFIX_SUPPRESS_INTERVAL;
			AffixSuppress.applyTo(Dungeon.hero, AFFIX_SUPPRESS_TURNS);
			if (Dungeon.level.heroFOV[pos]){
				GLog.w(Messages.get(this, "affix_suppress"));
			}
		} else {
			affixSuppressCd--;
			if (affixSuppressCd <= 0){
				affixSuppressCd = AFFIX_SUPPRESS_INTERVAL;
				AffixSuppress.applyTo(Dungeon.hero, AFFIX_SUPPRESS_TURNS);
				if (Dungeon.level.heroFOV[pos]){
					GLog.w(Messages.get(this, "affix_suppress"));
				}
			}
		}
	}

	/** 困难词条挑战 / 绝命头目挑战下为八向，其余模式为六向（玩家口径 2026-10-30）。 */
	private int[][] sixLaserDirs(){
		if (affixHarder() || Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
			return SIX_LASER_DIRS_8;
		}
		return SIX_LASER_DIRS;
	}

	/** 每回合推进六向激光：已标记则发射并重新计时，否则倒计时到点标记。 */
	private void updateSixLaser(){
		if (phase < 1) return;
		if (sixLaserArmed){
			fireSixLaser();
			sixLaserCd = SIX_LASER_INTERVAL;
			return;
		}
		if (--sixLaserCd <= 0){
			markSixLaser();
		}
	}

	/** 标记：把射线上的格子点亮为危险格（未探索/不可见的格不标记，避免泄露地图）。 */
	private void markSixLaser(){
		int marked = 0;
		for (int[] dir : sixLaserDirs()){
			for (int p : sixRayPath(dir)){
				if (p == pos) continue;
				if (!Dungeon.level.heroFOV[p] && !Dungeon.level.mapped[p]) continue;
				GameScene.targetedCell(p, SIX_LASER_MARK_HOLD * TICK);
				marked++;
			}
		}
		sixLaserArmed = marked > 0;
		if (sixLaserArmed && Dungeon.level.heroFOV[pos]){
			GLog.w(Messages.get(this, "six_laser_mark"));
		}
	}

	/** 发射：射线上的所有敌对单位各结算一次（可被闪避/魔抗影响），伤害沿用湮灭射线口径。 */
	private void fireSixLaser(){
		sixLaserArmed = false;

		HashSet<Char> affected = new HashSet<>();
		boolean beamDrawn = false;
		for (int[] dir : sixLaserDirs()){
			ArrayList<Integer> path = sixRayPath(dir);
			if (path.isEmpty()) continue;

			if (sprite != null && sprite.parent != null){
				sprite.parent.add(new Beam.DeathRay( sprite.center(),
						DungeonTilemap.raisedTileCenterToWorld( path.get(path.size()-1) ) ));
				beamDrawn = true;
			}
			for (int p : path){
				Char ch = Actor.findChar(p);
				if (ch != null && ch != this && (ch.alignment != alignment || ch instanceof Bee)){
					affected.add(ch);
				}
			}
		}
		if (beamDrawn) Sample.INSTANCE.play( Assets.Sounds.RAY );
		if (affected.isEmpty()) return;

		if (Dungeon.level.heroFOV[pos]){
			CellEmitter.center(pos).burst(PurpleParticle.BURST, Random.IntRange(2, 4));
		}

		for (Char ch : affected){

			if (ch == Dungeon.hero) {
				Statistics.bossScores[4] -= 500;
			}

			if (hit( this, ch, true )) {
				if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) {
					ch.damage(Random.NormalIntRange(30, 50), new Eye.DeathGaze());
				} else {
					ch.damage(Random.NormalIntRange(20, 30), new Eye.DeathGaze());
				}
				if (ch.isAlive()){
					ch.damage(Math.max(1, Math.round(ch.HT * 0.10f)), new Eye.DeathGaze());
				}
				float segRatio = affixHarder() ? 0.06f : 0.03f;
				for (int k = 0; k < 3 && ch.isAlive(); k++){
					ch.damage(Math.max(1, Math.round(ch.HT * segRatio)), new Eye.DeathGaze());
				}
				if (Dungeon.level.heroFOV[pos] && ch.sprite != null) {
					ch.sprite.flash();
				}
				if (!ch.isAlive() && ch == Dungeon.hero) {
					Badges.validateDeathFromEnemyMagic();
					Dungeon.fail(this);
					GLog.n(Messages.get(Char.class, "kill", name()));
				}
			} else if (ch.sprite != null) {
				ch.sprite.showStatus( CharSprite.NEUTRAL,  ch.defenseVerb() );
			}
		}
	}

	/** 沿方向走到地图边缘（贴外墙为止），返回途经格（不含自身）；无路可走时返回空表。 */
	private ArrayList<Integer> sixRayPath(int[] dir){
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		int ex = pos % w, ey = pos / w;
		while (true){
			int nx = ex + dir[0], ny = ey + dir[1];
			if (nx <= 0 || ny <= 0 || nx >= w-1 || ny >= h-1) break;
			ex = nx;
			ey = ny;
		}
		int end = ex + ey*w;
		if (end == pos) return new ArrayList<>();
		return new Ballistica(pos, end, Ballistica.WONT_STOP).path;
	}

	/** 每回合（古神行动时）推进/判定蓄力激光状态机。 */
	private void updateAim(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
			if (aimActive) cancelAim(false);
			return;
		}

		if (aimActive){
			//优先判定断线（英雄移动/隐身/迷雾/古神失明后，古神本次行动即取消）
			if (aimBroken()){
				cancelAim(true);
				return;
			}
			aimPhase++;
			if (aimPhase >= AIM_TOTAL_TURNS){
				fireAimLaser();
			} else {
				//第 2、3 回合：蓄力
				ensureAimLine();
				if (Dungeon.level.heroFOV[pos]){
					GLog.w(Messages.get(this, "aim_charge", aimPhase, AIM_TOTAL_TURNS));
				}
			}
		} else {
			if (aimCooldown > 0) aimCooldown--;
			if (aimCooldown <= 0){
				startAim();
			}
		}
	}

	/** 开始一次瞄准：创建红色连线并提示锁定（第1回合）。 */
	private void startAim(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		aimActive = true;
		aimPhase = 1;
		ensureAimLine();
		if (Dungeon.level.heroFOV[pos]){
			GLog.w(Messages.get(this, "aim_lock", aimPhase, AIM_TOTAL_TURNS));
		}
	}

	/** 取消本次瞄准（broken=是否因断线取消），并重新计时 16 回合。 */
	private void cancelAim(boolean broken){
		clearAimLine();
		aimActive = false;
		aimPhase = 0;
		aimCooldown = AIM_INTERVAL;
		if (broken && Dungeon.level != null && Dungeon.level.heroFOV[pos]){
			GLog.i(Messages.get(this, "aim_broken"));
		}
	}

	/** 断线判定：脱离古神视野（含暗夜迷雾）/ 英雄隐身 / 古神被失明。 */
	private boolean aimBroken(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return true;
		if (buff(Blindness.class) != null) return true;
		if (Dungeon.hero.invisible > 0) return true;
		if (fieldOfView == null
				|| Dungeon.hero.pos < 0 || Dungeon.hero.pos >= fieldOfView.length){
			return true;
		}
		return !fieldOfView[Dungeon.hero.pos];
	}

	/** 第4回合发射：对英雄造成其当前生命值 99% 的魔法伤害（不致死、可被魔抗/减免影响）。 */
	private void fireAimLaser(){
		clearAimLine();
		aimActive = false;
		aimPhase = 0;
		aimCooldown = AIM_INTERVAL;

		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;

		//红色湮灭射线可视化
		if (sprite != null && sprite.parent != null){
			sprite.parent.add(new Beam.DeathRay( sprite.center(),
					DungeonTilemap.raisedTileCenterToWorld( Dungeon.hero.pos ) ));
		}
		Sample.INSTANCE.play(Assets.Sounds.RAY);

		//先移除目标护盾（2026-11-03 玩家设定）：死亡之眼命中时先把护盾打空，再按当前生命值结算，
		//护盾不能用来"抵掉"这一击
		for (Buff b : new ArrayList<>( Dungeon.hero.buffs() )){
			if (b instanceof ShieldBuff){
				b.detach();
			}
		}

		int dmg = (int)Math.floor(Dungeon.hero.HP * AIM_DAMAGE_RATIO);
		//不致死：至少保留 1 点生命
		dmg = Math.min(dmg, Math.max(0, Dungeon.hero.HP - 1));
		if (dmg > 0){
			Dungeon.hero.damage(dmg, new Eye.DeathGaze());
		}

		if (Dungeon.level.heroFOV[pos]){
			GLog.n(Messages.get(this, "aim_fire"));
		}
	}

	/** 懒创建/维护红色连线；古神精灵暂不可用时顺延到下次。 */
	private void ensureAimLine(){
		if (aimLine != null && aimLine.parent != null) return;
		if (sprite == null || sprite.parent == null) return;
		if (Dungeon.hero == null) return;
		aimLine = new AimLine(this, Dungeon.hero);
		sprite.parent.add(aimLine);
	}

	private void clearAimLine(){
		if (aimLine != null){
			aimLine.detach();
			aimLine = null;
		}
	}

	/**
	 * 词条模式（困难）·25%召唤：生命首次低于25%时，在距古神 6~8 格的四个对角方向各召唤 1 只
	 * 16~24 层稀有怪（随机精英）；生成后自动索敌，无消失倒计时。
	 * @return 是否至少成功召唤1只（全部失败时可下次伤害结算重试）
	 */
	private boolean tryQuarterSummon(){
		if (Dungeon.level == null || Dungeon.hero == null) return false;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int px = pos % w;
		int py = pos / w;
		int[][] dirs = { {-1,-1}, {1,-1}, {-1,1}, {1,1} };

		if (Dungeon.level.heroFOV[pos]){
			GLog.n(Messages.get(this, "quarter_summon"));
		}
		CellEmitter.get(pos).burst(ShadowParticle.UP, 40);

		int spawned = 0;
		for (int[] d : dirs){
			//优先取对角线上 6~8 格的可通行空格
			ArrayList<Integer> cand = new ArrayList<>();
			for (int dist = 6; dist <= 8; dist++){
				int cx = px + d[0] * dist;
				int cy = py + d[1] * dist;
				if (cx <= 0 || cy <= 0 || cx >= w - 1 || cy >= h - 1) continue;
				int c = cx + cy * w;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
				if (Actor.findChar(c) != null) continue;
				if (c == pos || c == Dungeon.hero.pos) continue;
				cand.add(c);
			}

			int cell;
			if (!cand.isEmpty()){
				cell = Random.element(cand);
			} else {
				//就近偏移兜底：以对角线上 7 格处为理想点做 BFS
				int ix = Math.max(1, Math.min(w - 2, px + d[0] * 7));
				int iy = Math.max(1, Math.min(h - 2, py + d[1] * 7));
				cell = freeCellNear(ix + iy * w);
			}
			if (cell == -1) continue;

			int depth = Random.IntRange(QUARTER_SUMMON_DEPTH_MIN, QUARTER_SUMMON_DEPTH_MAX);
			ArrayList<Class<? extends Mob>> pool = MobSpawner.rareMobPool(depth);
			if (pool == null || pool.isEmpty()){
				pool = MobSpawner.getMobRotation(depth, Dungeon.level);
			}
			if (pool == null || pool.isEmpty()) continue;

			Mob summon = Reflection.newInstance(Random.element(pool));
			if (summon == null) continue;

			summon.pos = cell;
			//附加随机精英效果（同「精英守卫」）
			Buff.affect(summon, Random.element(QUARTER_CHAMPIONS));
			GameScene.add(summon);
			//召唤物标记（隐藏）：心之钢·击杀召唤怪物不叠层（口径见 SummonTags）
			Buff.affect(summon, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark.class);
			Dungeon.level.occupyCell(summon);

			//生成后自动索敌最近的英雄/友军
			Char nearest = nearestAlly(summon);
			if (nearest != null){
				summon.aggro(nearest);
			} else {
				summon.state = summon.HUNTING;
			}
			spawned++;
		}
		return spawned > 0;
	}

	/** BFS 找距 ideal 最近的「可通行且未占用」空格（上限 80 次），找不到返回 -1。 */
	private int freeCellNear(int ideal){
		if (Dungeon.level == null) return -1;
		if (ideal < 0 || ideal >= Dungeon.level.length()) return -1;

		int w = Dungeon.level.width();
		boolean[] seen = new boolean[Dungeon.level.length()];
		ArrayDeque<Integer> q = new ArrayDeque<>();
		seen[ideal] = true;
		q.add(ideal);
		int steps = 0;
		while (!q.isEmpty() && steps < 80){
			int c = q.poll();
			steps++;
			if (Dungeon.level.passable[c] && !Dungeon.level.solid[c]
					&& Actor.findChar(c) == null
					&& c != pos && c != Dungeon.hero.pos){
				return c;
			}
			int cx = c % w;
			for (int i : PathFinder.NEIGHBOURS8){
				int n = c + i;
				if (n < 0 || n >= Dungeon.level.length() || seen[n]) continue;
				if (Math.abs((n % w) - cx) > 1) continue; //防止跨行绕回
				seen[n] = true;
				q.add(n);
			}
		}
		return -1;
	}

	public void processFistDeath(){
		//normally Yog has no logic when a fist dies specifically
		//but the very last fist to die does trigger the final phase
		if (phase == 4 && findFist() == null){
			yell(Messages.get(this, "hope"));
			summonCooldown = -15; //summon a burst of minions!
			phase = 5;
			BossHealthBar.bleed(true);
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					Music.INSTANCE.fadeOut(0.5f, new Callback() {
						@Override
						public void call() {
							Music.INSTANCE.play(Assets.Music.HALLS_BOSS_FINALE, true);
						}
					});
				}
			});
		}
	}

	@Override
	public boolean isAlive() {
		return super.isAlive() || phase != 5;
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return phase == 0 || findFist() != null || super.isInvulnerable(effect);
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public void damage( int dmg, Object src ) {

		//词条模式（困难）·蓄力激光：蓄力期间古神受到的伤害减免 50%
		if (aimActive && affixHarder()){
			dmg = Math.max(0, Math.round(dmg * 0.5f));
		}

		int preHP = HP;
		super.damage( dmg, src );

		if (phase == 0 || findFist() != null) return;

		if (phase < 4) {
			HP = Math.max(HP, phaseHpFloor( phase ));
		} else if (phase == 4) {
			HP = Math.max(HP, 100);
		}
		int dmgTaken = preHP - HP;

		if (dmgTaken > 0) {
			abilityCooldown -= dmgTaken / 10f;
			summonCooldown -= dmgTaken / 10f;
		}

		if (phase < 4 && HP <= phaseHpFloor( phase )){

			phase++;

			updateVisibility(Dungeon.level);
			GLog.n(Messages.get(this, "darkness"));
			sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));

			addFist((YogFist)Reflection.newInstance(fistSummons.remove(0)));

			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				addFist((YogFist)Reflection.newInstance(challengeSummons.remove(0)));
			}

			CellEmitter.get(Dungeon.level.exit()-1).burst(ShadowParticle.UP, 25);
			CellEmitter.get(Dungeon.level.exit()).burst(ShadowParticle.UP, 100);
			CellEmitter.get(Dungeon.level.exit()+1).burst(ShadowParticle.UP, 25);

			if (abilityCooldown < 5) abilityCooldown = 5;
			if (summonCooldown < 5) summonCooldown = 5;

		}

		//普通模式专属：血量首次低于50%时，在四周召唤4只随机20~24层怪物（一次性；词条模式改为周期刷怪，见 act()）
		if (!Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
				&& !halfHpSummoned && HP * 2 <= HT){
			//召唤成功至少1只才标记为已触发；无可落点时下次伤害结算再尝试
			if (tryHalfHpSummon()){
				halfHpSummoned = true;
			}
		}

		//词条模式（困难）·蓄力激光：冷却未结束时，生命首次低于50% → 立刻开始一次瞄准（每场一次）
		if (affixHarder() && !lowHpAimed && HP * 2 < HT){
			lowHpAimed = true;
			if (!aimActive && phase >= 1){
				aimCooldown = 0;   //下一次古神行动即开始瞄准
			}
		}

		//词条模式（困难）·25%召唤：生命首次低于25%时在四角召唤4只16~24层稀有怪（附精英，一次性）
		if (affixHarder() && !quarterSummoned && HP * 4 < HT){
			//召唤成功至少1只才标记；无可落点时下次伤害结算再尝试
			if (tryQuarterSummon()){
				quarterSummoned = true;
			}
		}

		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(dmgTaken/3f);
			else                                                    lock.addTime(dmgTaken/2f);
		}

	}

	public void addFist(YogFist fist){
		fist.pos = Dungeon.level.exit();

		CellEmitter.get(Dungeon.level.exit()-1).burst(ShadowParticle.UP, 25);
		CellEmitter.get(Dungeon.level.exit()).burst(ShadowParticle.UP, 100);
		CellEmitter.get(Dungeon.level.exit()+1).burst(ShadowParticle.UP, 25);

		if (abilityCooldown < 5) abilityCooldown = 5;
		if (summonCooldown < 5) summonCooldown = 5;

		int targetPos = Dungeon.level.exit() + Dungeon.level.width();

		if (!Dungeon.isChallenged(Challenges.STRONGER_BOSSES)
				&& (Actor.findChar(targetPos) == null || Actor.findChar(targetPos) instanceof Sheep)){
			fist.pos = targetPos;
		} else if (Actor.findChar(targetPos-1) == null || Actor.findChar(targetPos-1) instanceof Sheep){
			fist.pos = targetPos-1;
		} else if (Actor.findChar(targetPos+1) == null || Actor.findChar(targetPos+1) instanceof Sheep){
			fist.pos = targetPos+1;
		} else if (Actor.findChar(targetPos) == null || Actor.findChar(targetPos) instanceof Sheep){
			fist.pos = targetPos;
		}

		if (Actor.findChar(fist.pos) instanceof Sheep){
			Actor.findChar(fist.pos).die(null);
		}

		GameScene.add(fist, 4);
		Actor.add( new Pushing( fist, Dungeon.level.exit(), fist.pos ) );
		Dungeon.level.occupyCell(fist);

		//词条挑战·镜像分裂：每召唤 1 个巨手时，额外生成 1 个可用技能的镜像巨手
		BossAffixFuncs.onFistSummoned(this, fist);
	}

	public void updateVisibility( Level level ){
		int viewDistance = 4;
		if (phase > 1 && isAlive()){
			viewDistance = Math.max(4 - (phase-1), 1);
		}
		if (Dungeon.isChallenged(Challenges.DARKNESS)) {
			viewDistance = Math.min(viewDistance, 2);
		}
		level.viewDistance = viewDistance;
		if (Dungeon.hero != null) {
			if (Dungeon.hero.buff(Light.class) == null) {
				Dungeon.hero.viewDistance = level.viewDistance;
			}
			Dungeon.observe();
		}
	}

	private YogFist findFist(){
		for ( Char c : Actor.chars() ){
			//词条挑战·镜像分裂：镜像巨手不计入 Yog 阶段/无敌判定，否则 Yog 将永久无敌
			if (c instanceof YogFist && !BossAffixFuncs.isMirror(c)){
				return (YogFist) c;
			}
		}
		return null;
	}

	@Override
	public void beckon( int cell ) {
	}

	@Override
	public void clearEnemy() {
		//do nothing
	}

	@Override
	public void aggro(Char ch) {
		if (ch != null && ch.alignment != alignment || !(ch instanceof Larva || ch instanceof YogRipper || ch instanceof YogEye || ch instanceof YogScorpio)) {
			for (Mob mob : Dungeon.level.mobs) {
				if (mob != ch && Dungeon.level.distance(pos, mob.pos) <= 4 && mob.alignment == alignment &&
						(mob instanceof Larva || mob instanceof YogRipper || mob instanceof YogEye || mob instanceof YogScorpio)) {
					mob.aggro(ch);
				}
			}
		}
	}

	@Override
	public void die( Object cause ) {

		//清理蓄力激光连线与状态，避免 Effect 残留
		clearAimLine();
		aimActive = false;
		aimPhase = 0;

		Bestiary.skipCountingEncounters = true;
		for (Mob mob : Dungeon.level.mobs) {
			//【2026-10-25】古神陨落 = 本层所有敌对单位同步死亡（玩家口径：保证死亡后清场）。
			//原版只清幼虫/教徒/眼/蝎系，后来补到 SummonTags.isSummoned 的召唤物；但仍有漏网的
			//（四角召唤的稀有怪、未打标记的周期怪、其它原因刷在本层的普通怪）会留场：
			//终局演出期间英雄可能无法操作，它们会继续攻击；一旦把英雄打死，
			//Hero.reallyDie 会直接 Dungeon.deleteGame 删档（玩家报「打完古神后存档没了」）。
			//这里不再按标记判断，凡 ENEMY 阵营且存活的 BOSS/怪物一律带走，友方与英雄本人不动。
			if (mob == this || !mob.isAlive()) continue;
			if (mob.alignment == Char.Alignment.ENEMY) {
				mob.die( cause );
			}
		}
		Bestiary.skipCountingEncounters = false;

		updateVisibility(Dungeon.level);

		GameScene.bossSlain();

		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4){
			Badges.validateBossChallengeCompleted();
		} else {
			Statistics.qualifiedForBossChallengeBadge = false;
		}
		Statistics.bossScores[4] += 5000 + 1250*Statistics.spawnersAlive;

		Badges.validateTakingTheMick(cause);

		Dungeon.level.unseal();
		super.die( cause );

		yell( Messages.get(this, "defeated") );
	}

	@Override
	public void notice() {
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
			yell(Messages.get(this, "notice"));
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					//由当前关卡决定BOSS曲（25层=大厅BOSS曲；30层最终之地=最终之地BOSS曲）
					if (Dungeon.level != null) {
						Dungeon.level.playLevelMusic();
					} else {
						Music.INSTANCE.play(Assets.Music.HALLS_BOSS, true);
					}
				}
			});
			if (phase == 0) {
				phase = 1;
				com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
				summonCooldown = endlessSummon
						? MIN_SUMMON_CD
						: Random.NormalFloat(MIN_SUMMON_CD, MAX_SUMMON_CD);
				abilityCooldown = Random.NormalFloat(MIN_ABILITY_CD, MAX_ABILITY_CD);
				autoSummonCooldown = AUTO_SUMMON_INTERVAL;
				aimCooldown = AIM_INTERVAL;
			}
		}
	}

	@Override
	public String description() {
		String desc = super.description();

		if (Statistics.spawnersAlive > 0){
			desc += "\n\n" + Messages.get(this, "desc_spawners");
		}

		return desc;
	}

	private static final String PHASE = "phase";

	private static final String ABILITY_CD = "ability_cd";
	private static final String SUMMON_CD = "summon_cd";
	private static final String AUTO_SUMMON_CD = "auto_summon_cd";
	private static final String AUTO_SUMMON_WAVES = "auto_summon_waves";
	private static final String HALF_HP_SUMMONED = "half_hp_summoned";
	private static final String ENDLESS_SUMMON = "endless_summon";

	private static final String AIM_COOLDOWN = "aim_cooldown";
	private static final String AIM_PHASE = "aim_phase";
	private static final String AIM_ACTIVE = "aim_active";
	private static final String LOW_HP_AIMED = "low_hp_aimed";
	private static final String QUARTER_SUMMONED = "quarter_summoned";
	private static final String AFFIX_SUPPRESS_SEEN = "affix_suppress_seen";
	private static final String AFFIX_SUPPRESS_CD = "affix_suppress_cd";
	private static final String SIX_LASER_CD = "six_laser_cd";
	private static final String SIX_LASER_ARMED = "six_laser_armed";
	private static final String LARVA_SPAWNED = "larva_spawned";

	private static final String FIST_SUMMONS = "fist_summons";
	private static final String REGULAR_SUMMONS = "regular_summons";
	private static final String CHALLENGE_SUMMONS = "challenges_summons";

	private static final String TARGETED_CELLS = "targeted_cells";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PHASE, phase);

		bundle.put(ABILITY_CD, abilityCooldown);
		bundle.put(SUMMON_CD, summonCooldown);
		bundle.put(AUTO_SUMMON_CD, autoSummonCooldown);
		bundle.put(AUTO_SUMMON_WAVES, autoSummonWaves);
		bundle.put(HALF_HP_SUMMONED, halfHpSummoned);
		bundle.put(ENDLESS_SUMMON, endlessSummon);

		bundle.put(AIM_COOLDOWN, aimCooldown);
		bundle.put(AIM_PHASE, aimPhase);
		bundle.put(AIM_ACTIVE, aimActive);
		bundle.put(LOW_HP_AIMED, lowHpAimed);
		bundle.put(QUARTER_SUMMONED, quarterSummoned);
		bundle.put(AFFIX_SUPPRESS_SEEN, affixSuppressSeen);
		bundle.put(AFFIX_SUPPRESS_CD, affixSuppressCd);
		bundle.put(SIX_LASER_CD, sixLaserCd);
		bundle.put(SIX_LASER_ARMED, sixLaserArmed);
		bundle.put(LARVA_SPAWNED, larvaSpawned);

		bundle.put(FIST_SUMMONS, fistSummons.toArray(new Class[0]));
		bundle.put(CHALLENGE_SUMMONS, challengeSummons.toArray(new Class[0]));
		bundle.put(REGULAR_SUMMONS, regularSummons.toArray(new Class[0]));

		int[] bundleArr = new int[targetedCells.size()];
		for (int i = 0; i < targetedCells.size(); i++){
			bundleArr[i] = targetedCells.get(i);
		}
		bundle.put(TARGETED_CELLS, bundleArr);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase = bundle.getInt(PHASE);
		if (phase != 0) {
			BossHealthBar.assignBoss(this);
			if (phase == 5) BossHealthBar.bleed(true);
		}

		abilityCooldown = bundle.getFloat(ABILITY_CD);
		summonCooldown = bundle.getFloat(SUMMON_CD);
		//旧档无该字段时，视为进入下一个召唤周期
		autoSummonCooldown = bundle.contains(AUTO_SUMMON_CD) ? bundle.getFloat(AUTO_SUMMON_CD) : AUTO_SUMMON_INTERVAL;
		//旧档无该字段时按0波处理
		autoSummonWaves = bundle.contains(AUTO_SUMMON_WAVES) ? bundle.getInt(AUTO_SUMMON_WAVES) : 0;
		//旧档无该字段时视为未触发过（普通模式进战斗后仍会按血量触发一次）
		halfHpSummoned = bundle.contains(HALF_HP_SUMMONED) && bundle.getBoolean(HALF_HP_SUMMONED);
		endlessSummon = bundle.contains(ENDLESS_SUMMON) && bundle.getBoolean(ENDLESS_SUMMON);

		//蓄力激光状态持久化（旧档无字段时按未瞄准、冷却满处理）
		aimCooldown = bundle.contains(AIM_COOLDOWN) ? bundle.getFloat(AIM_COOLDOWN) : AIM_INTERVAL;
		aimPhase = bundle.contains(AIM_PHASE) ? bundle.getInt(AIM_PHASE) : 0;
		aimActive = bundle.contains(AIM_ACTIVE) && bundle.getBoolean(AIM_ACTIVE);
		lowHpAimed = bundle.contains(LOW_HP_AIMED) && bundle.getBoolean(LOW_HP_AIMED);
		quarterSummoned = bundle.contains(QUARTER_SUMMONED) && bundle.getBoolean(QUARTER_SUMMONED);
		//旧档无字段：按未施加、冷却满处理
		affixSuppressSeen = bundle.contains(AFFIX_SUPPRESS_SEEN) && bundle.getBoolean(AFFIX_SUPPRESS_SEEN);
		affixSuppressCd = bundle.contains(AFFIX_SUPPRESS_CD) ? bundle.getInt(AFFIX_SUPPRESS_CD) : AFFIX_SUPPRESS_INTERVAL;
		//六向激光（旧档无字段时按冷却满、未标记处理）
		sixLaserCd = bundle.contains(SIX_LASER_CD) ? bundle.getInt(SIX_LASER_CD) : SIX_LASER_INTERVAL;
		sixLaserArmed = bundle.contains(SIX_LASER_ARMED) && bundle.getBoolean(SIX_LASER_ARMED);
		//旧档无该键：按 0 处理（已在场的幼虫各自保存 restricted，不受影响）
		larvaSpawned = bundle.contains(LARVA_SPAWNED) ? bundle.getInt(LARVA_SPAWNED) : 0;
		//连线为运行时 Effect，读档后由 act() 懒创建
		aimLine = null;

		fistSummons.clear();
		Collections.addAll(fistSummons, bundle.getClassArray(FIST_SUMMONS));
		challengeSummons.clear();
		Collections.addAll(challengeSummons, bundle.getClassArray(CHALLENGE_SUMMONS));
		regularSummons.clear();
		Collections.addAll(regularSummons, bundle.getClassArray(REGULAR_SUMMONS));

		for (int i : bundle.getIntArray(TARGETED_CELLS)){
			targetedCells.add(i);
		}
	}

	public static class Larva extends Mob {

		{
			spriteClass = LarvaSprite.class;

			HP = HT = 20;
			defenseSkill = 12;
			viewDistance = Light.DISTANCE;

			EXP = 5;
			maxLvl = -2;

			properties.add(Property.DEMONIC);
			properties.add(Property.BOSS_MINION);
		}

		//出生后第 5 个自身回合复制一份；复制体不再复制
		private int dupTurns = 5;
		private boolean isCopy;
		/**
		 * 限制版幼虫（2026-11-01 玩家口径）：非全功率模式下，本层古神召出的第 4 只起——
		 * 不分裂、也不吃 50% 限伤（可被一击秒）。前 3 只及其复制体照常。
		 */
		private boolean restricted;

		private int larvaHitCap() {
			return Math.max(1, (int)Math.ceil(HT * 0.5f));
		}

		@Override
		protected int limitGrimBonus(int base, int bonus, int room, Object src) {
			if (!trueDamageFloat && !restricted) room = Math.min(room, Math.max(0, larvaHitCap() - base));
			return Math.min(room, bonus);
		}

		private static final String DUP_TURNS = "dup_turns";
		private static final String IS_COPY = "is_copy";
		private static final String RESTRICTED = "restricted";

		/**
		 * 单次受伤上限：自身最大生命值的 50%（向上取整，至少 1）。
		 * 真实伤害（trueDamageFloat 通道）豁免，与水系限伤同口径（玩家口径 2026-10-30）。
		 */
		@Override
		public void damage( int dmg, Object src ) {
			if ( dmg > 0 && !trueDamageFloat && !restricted ) {
				dmg = Math.min(dmg, larvaHitCap());
			}
			super.damage( dmg, src );
		}

		@Override
		protected boolean act() {
			if ( !restricted && !isCopy && dupTurns > 0 && --dupTurns == 0 && !duplicate() ) {
				dupTurns = 1;   //没有空格：下次行动再试
			}
			return super.act();
		}

		/** 在相邻空格复制一份自己：继承当前血量与全部正面/负面 buff；视作古神的召唤物。 */
		private boolean duplicate() {
			if ( Dungeon.level == null ) return false;

			int cell = -1;
			for ( int i : PathFinder.NEIGHBOURS8 ) {
				int c = pos + i;
				if ( c < 0 || c >= Dungeon.level.length() ) continue;
				if ( !Dungeon.level.passable[c] || Actor.findChar( c ) != null ) continue;
				cell = c;
				break;
			}
			if ( cell < 0 ) return false;

			Larva copy = new Larva();
			copy.isCopy = true;
			copy.pos = cell;
			GameScene.add( copy );
			Dungeon.level.occupyCell( copy );
			copy.HP = Math.min( HP, copy.HT );

			//buff 走存档序列化复制，剩余回合与内部计数一并继承（Buff.append 允许重复附着一份新的）
			for ( Buff b : buffs() ) {
				if ( b == null ) continue;
				Bundle bd = new Bundle();
				b.storeInBundle( bd );
				Buff nb = Buff.append( copy, b.getClass() );
				if ( nb != null ) nb.restoreFromBundle( bd );
			}

			if ( Dungeon.hero != null ) {
				copy.beckon( Dungeon.hero.pos );
			}
			CellEmitter.get( cell ).burst( ShadowParticle.UP, 6 );
			return true;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DUP_TURNS, dupTurns );
			bundle.put( IS_COPY, isCopy );
			bundle.put( RESTRICTED, restricted );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			dupTurns = bundle.contains( DUP_TURNS ) ? bundle.getInt( DUP_TURNS ) : 5;
			isCopy = bundle.contains( IS_COPY ) && bundle.getBoolean( IS_COPY );
			//旧档无该键：视为普通幼虫（保持原有分裂+限伤）
			restricted = bundle.contains( RESTRICTED ) && bundle.getBoolean( RESTRICTED );
		}

		@Override
		public int attackSkill( Char target ) {
			return 30;
		}

		@Override
		public int damageRoll() {
			return Random.NormalIntRange( 15, 25 );
		}

		@Override
		public int drRoll() {
			return super.drRoll() + Random.NormalIntRange(0, 4);
		}

	}

	//used so death to yog's ripper demons have their own rankings description
	public static class YogRipper extends RipperDemon {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
	public static class YogEye extends Eye {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
	public static class YogScorpio extends Scorpio {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
}
