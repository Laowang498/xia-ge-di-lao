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
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.KingSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class DwarfKing extends Mob implements CityBoss {

	{
		spriteClass = KingSprite.class;

		//词条挑战：首个BOSS +50%、其余×2（按初始血量算，与更强BOSS加法叠加）
		HP = HT = BossAffixFuncs.bossHp( 300, 150 );
		BossAffixFuncs.applyToBoss( this );
		EXP = 40;
		defenseSkill = 22;

		properties.add(Property.BOSS);
		properties.add(Property.UNDEAD);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 15, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 26;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	private int phase = 1;
	private int summonsMade = 0;

	private float summonCooldown = 0;
	private float abilityCooldown = 0;
	private final int MIN_COOLDOWN = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 8 : 10;
	private final int MAX_COOLDOWN = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 10 : 14;

	private int lastAbility = 0;
	private static final int NONE = 0;
	private static final int LINK = 1;
	private static final int TELE = 2;

	//【二阶段卡死看门狗】护盾长期不再下降 = 削盾来源已断 → 直接打空剩余护盾推进三阶段。
	//见 act() 二阶段开头的详细说明。
	private int lastPhase2Shield = -1;
	private int phase2Stall = 0;
	private static final int PHASE2_STALL_LIMIT = 20;

	private static final String PHASE = "phase";
	private static final String SUMMONS_MADE = "summons_made";

	private static final String SUMMON_CD = "summon_cd";
	private static final String ABILITY_CD = "ability_cd";
	private static final String LAST_ABILITY = "last_ability";
	private static final String PHASE2_SHIELD = "phase2_shield";
	private static final String PHASE2_STALL = "phase2_stall";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( PHASE, phase );
		bundle.put( SUMMONS_MADE, summonsMade );
		bundle.put( SUMMON_CD, summonCooldown );
		bundle.put( ABILITY_CD, abilityCooldown );
		bundle.put( LAST_ABILITY, lastAbility );
		bundle.put( PHASE2_SHIELD, lastPhase2Shield );
		bundle.put( PHASE2_STALL, phase2Stall );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase = bundle.getInt( PHASE );
		summonsMade = bundle.getInt( SUMMONS_MADE );
		summonCooldown = bundle.getFloat( SUMMON_CD );
		abilityCooldown = bundle.getFloat( ABILITY_CD );
		lastAbility = bundle.getInt( LAST_ABILITY );
		//看门狗状态：老存档没有这两个键，缺省即"未开始计时"
		if (bundle.contains( PHASE2_SHIELD )) lastPhase2Shield = bundle.getInt( PHASE2_SHIELD );
		if (bundle.contains( PHASE2_STALL )) phase2Stall = bundle.getInt( PHASE2_STALL );

		if (phase == 2) properties.add(Property.IMMOVABLE);

		BossHealthBar.assignBoss(this);
		if (phase == 3) BossHealthBar.bleed(true);
	}

	@Override
	protected boolean act() {
		if (pos == CityBossLevel.throne){
			throwItems();
		}

		if (phase == 1) {

			if (summonCooldown <= 0 && summonSubject(Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 2 : 3)){
				summonsMade++;
				summonCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
			} else if (summonCooldown > 0){
				summonCooldown--;
			}

			if (paralysed > 0){
				spend(TICK);
				return true;
			}

			if (abilityCooldown <= 0){

				if (lastAbility == NONE) {
					//50/50 either ability
					lastAbility = Random.Int(2) == 0 ? LINK : TELE;
				} else if (lastAbility == LINK) {
					//more likely to use tele
					lastAbility = Random.Int(8) == 0 ? LINK : TELE;
				} else {
					//more likely to use link
					lastAbility = Random.Int(8) != 0 ? LINK : TELE;
				}

				if (lastAbility == LINK && lifeLinkSubject()){
					abilityCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
					spend(TICK);
					return true;
				} else if (teleportSubject()) {
					lastAbility = TELE;
					abilityCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
					spend(TICK);
					return true;
				}

			} else {
				abilityCooldown--;
			}

		} else if (phase == 2){

			//防御性收尾：护盾已为 0 但阶段仍停在 2（自然衰减 / 异常路径清零，未经 damage() 的阶段判定）
			//→ 立即推进三阶段，避免"顶着 0 护盾却永远打不动国王"。
			if (shielding() <= 0){
				enterPhase3();
				spend(TICK);
				return true;
			}

			//硬控打断（2026-10-15，用户口径 + 与史莱姆王/终结者/终结机器人同政策）：
			//被麻痹/沉睡期间不推进二阶段技能。本类 act() 在二阶段**全程早退**、从不走到末尾的
			//super.act()，于是绕过了 Mob.act() 的 `paralysed > 0` 闸门（Mob.java:406）——
			//表现为"被硬控仍照常召唤/结算"。此处按项目既有政策补齐；注意阶段切换本身由
			//damage() 内的护盾归零判定驱动（不依赖本 act()），所以硬控期间靠杀召唤物照样能推进三阶段。
			if (paralysed > 0 || buff(Sleep.class) != null){
				spend(TICK);
				return true;
			}

			//【二阶段卡死看门狗】护盾只能靠"召唤物死亡"削减（KingDamager.detach）。只要它长期不再下降，
			//就说明削盾来源已经断了 —— 典型：召唤的尸鬼彼此 life-link，被打"倒"后被同伴复生，永远不真死，
			//KingDamager 因 revivePersists=true 不 detach；或某个召唤物卡在够不到的位置。此时场面
			//永远"非空"（getSubjects() 非空），下面的 noShieldSources 保底永远不成立 → BOSS 永久停在
			//二阶段：免疫一切伤害、也不再召唤（玩家看到的就是"杀完小怪却打不动国王"）。
			//判定口径：无召唤读条，且护盾连续 PHASE2_STALL_LIMIT 个回合没有比历史最低值更低 → 直接收尾。
			if (!buffs( Summoning.class ).isEmpty()){
				//有召唤读条 = 正在推进，重新计时
				lastPhase2Shield = -1;
				phase2Stall = 0;
			} else if (lastPhase2Shield == -1 || shielding() < lastPhase2Shield){
				lastPhase2Shield = shielding();
				phase2Stall = 0;
			} else {
				phase2Stall++;
			}

			// 二阶段护盾 = HT，每只召唤物死亡削 shieldChip()；下一波解锁阈值必须随 HT 缩放，
			// 并且必须与削盾量同取整口径：阈值由「打到该阈值所需的削盾次数」反推，而不是另算一个比例。
			// 原版 HT=300 → 200/100、更强 HT=450 → 300/150（整除时两者完全一致）。
			// HT=750（词条+更强）时 HT*2/3=500，而 6*floor(750/18)=246 只能把护盾降到 504 > 500，
			// 于是停止召唤、再无削盾来源 → 二阶段永久卡死（三阶段门槛 shielding()==0 也够不到）。
			int shieldChip = shieldChip();
			int wave2Shield = HT - (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 6 : 4) * shieldChip;
			int wave3Shield = HT - (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 12 : 8) * shieldChip;

			//【二阶段保底】判定"二阶段护盾已无任何下降来源"：场上既无存活召唤物、也无尚未落地的召唤读条。
			//护盾只能靠召唤物死亡（KingDamager）削减，而二阶段又免疫一切其它伤害；一旦护盾停在
			//解锁阈值之上下不去，BOSS 就会永远停在下面的空转分支 = 永久死锁（BUG 106 的同类死因，
			//根因是"波次门槛只认护盾值、没有任何逃生口"。任何削盾量少于波次计划的情况——例如
			//召唤读条占满 4 个出生台导致某次召唤未落地、召唤物被非正常移除而未触发削盾、或护盾被
			//额外来源叠加——都会命中）。据此：只要已无削盾来源，就放行下一波补足可击杀目标；
			//若波次已全部放完而护盾仍未清零，则一次性打空剩余护盾直接收尾。
			boolean noShieldSources = getSubjects().isEmpty() && buffs( Summoning.class ).isEmpty();

			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				//challenge logic
				if (summonsMade < 6){
					if (summonsMade == 0) {
						sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_1"));
					}
					summonSubject(3, DKGhoul.class);
					summonSubject(3, DKGhoul.class);
					spend(3 * TICK);
					summonsMade += 2;
					return true;
				} else if ((shielding() <= wave2Shield || noShieldSources) && summonsMade < 12){
					if (summonsMade == 6) {
						sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_2"));
					}
					summonSubject(3, DKGhoul.class);
					summonSubject(3, DKGhoul.class);
					if (summonsMade == 6) {
						summonSubject(3, DKMonk.class);
					} else {
						summonSubject(3, DKWarlock.class);
					}
					summonsMade += 3;
					spend(3*TICK);
					return true;
				} else if ((shielding() <= wave3Shield || noShieldSources) && summonsMade < 18) {
					if (summonsMade == 12) {
						sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_3"));
						summonSubject(3, DKWarlock.class);
						summonSubject(3, DKMonk.class);
						summonSubject(3, DKGhoul.class);
						summonSubject(3, DKGhoul.class);
						summonsMade += 4;
						spend(3*TICK);
					} else {
						summonSubject(3, DKGolem.class);
						summonSubject(3, DKGolem.class);
						summonsMade += 2;
						spend(TICK);
					}
					return true;
				} else {
					//保底收尾：波次已全部放完仍停在二阶段、且护盾已无下降来源 → 直接推进三阶段。
					//看门狗（护盾连续 N 回合不再下降）同样收尾：不依赖"场面清空"，尸鬼无限复生也卡不住。
					//⚠ 不能用 damage(shielding(), new KingDamager())：该伤害要走 Char.damage 的减免链，
					//一旦被 BOSS词条「适应(ADAPT)」等把"其他"类伤害减免累加到 -100%，伤害变 0 → 护盾不减，
					//而本分支原本「return true 且不 spend(TICK)」→ 引擎在同一帧无限重复调用 → 永久卡死
					//（BUG 026 同型：act() 提前 return true 却不推进时间，必须保证状态必然改变）。
					if (noShieldSources || phase2Stall >= PHASE2_STALL_LIMIT){
						enterPhase3();
						spend(TICK);
						return true;
					}
					spend(TICK);
					return true;
				}
			} else {
				//non-challenge logic
				if (summonsMade < 4) {
					if (summonsMade == 0) {
						sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_1"));
					}
					summonSubject(3, DKGhoul.class);
					spend(3 * TICK);
					summonsMade++;
					return true;
				} else if ((shielding() <= wave2Shield || noShieldSources) && summonsMade < 8) {
					if (summonsMade == 4) {
						sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_2"));
					}
					if (summonsMade == 7) {
						summonSubject(3, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
					} else {
						summonSubject(3, DKGhoul.class);
					}
					summonsMade++;
					spend(TICK);
					return true;
				} else if ((shielding() <= wave3Shield || noShieldSources) && summonsMade < 12) {
					sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
					Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
					yell(Messages.get(this, "wave_3"));
					summonSubject(4, DKWarlock.class);
					summonSubject(4, DKMonk.class);
					summonSubject(4, DKGhoul.class);
					summonSubject(4, DKGhoul.class);
					summonsMade = 12;
					spend(TICK);
					return true;
				} else {
					//保底收尾：波次已全部放完仍停在二阶段、且护盾已无下降来源 → 直接推进三阶段。
					//看门狗（护盾连续 N 回合不再下降）同样收尾：不依赖"场面清空"，尸鬼无限复生也卡不住。
					//⚠ 同 challenge 分支：禁用 damage(shielding(), KingDamager()) + return true（无 spend）
					//——被「适应」等词条把该伤害减免到 0 时护盾不减，同帧会无限重复该分支 → 永久卡死（BUG 026 同型）。
					if (noShieldSources || phase2Stall >= PHASE2_STALL_LIMIT){
						enterPhase3();
						spend(TICK);
						return true;
					}
					spend(TICK);
					return true;
				}
			}
		} else if (phase == 3 && buffs(Summoning.class).size() < 4){
			if (summonSubject(Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 2 : 3)) summonsMade++;
		}

		return super.act();
	}

	private boolean summonSubject( int delay ){
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) {
			//every 3rd summon is always a monk or warlock, otherwise ghoul
			//except every 9th summon, which is a golem!
			if (summonsMade % 3 == 2) {
				if (summonsMade % 9 == 8){
					return summonSubject(delay, DKGolem.class);
				} else {
					return summonSubject(delay, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
				}
			} else {
				return summonSubject(delay, DKGhoul.class);
			}

		} else {
			//every 4th summon is always a monk or warlock, otherwise ghoul
			if (summonsMade % 4 == 3) {
				return summonSubject(delay, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
			} else {
				return summonSubject(delay, DKGhoul.class);
			}
		}
	}

	private boolean summonSubject( int delay, Class<?extends Mob> type ){
		//本层强转加守卫：DwarfKing 理论只在 CityBossLevel 出现，避免被召唤/调试放到别层时 ClassCastException
		if (!(Dungeon.level instanceof CityBossLevel)) return false;
		Summoning s = new Summoning();
		s.pos = ((CityBossLevel)Dungeon.level).getSummoningPos();
		if (s.pos == -1) return false;
		s.summon = type;
		s.delay = delay;
		s.attachTo(this);
		return true;
	}

	private HashSet<Mob> getSubjects(){
		HashSet<Mob> subjects = new HashSet<>();
		for (Mob m : Dungeon.level.mobs){
			if (m.alignment == alignment && (m instanceof Ghoul || m instanceof Monk || m instanceof Warlock || m instanceof Golem)){
				subjects.add(m);
			}
		}
		return subjects;
	}

	private boolean lifeLinkSubject(){
		Mob furthest = null;

		for (Mob m : getSubjects()){
			boolean alreadyLinked = false;
			for (LifeLink l : m.buffs(LifeLink.class)){
				if (l.object == id()) alreadyLinked = true;
			}
			if (!alreadyLinked) {
				if (furthest == null || Dungeon.level.distance(pos, furthest.pos) < Dungeon.level.distance(pos, m.pos)){
					furthest = m;
				}
			}
		}

		if (furthest != null) {
			Buff.append(furthest, LifeLink.class, 100f).object = id();
			Buff.append(this, LifeLink.class, 100f).object = furthest.id();
			yell(Messages.get(this, "lifelink_" + Random.IntRange(1, 2)));
			sprite.parent.add(new Beam.HealthRay(sprite.destinationCenter(), furthest.sprite.destinationCenter()));
			Sample.INSTANCE.play( Assets.Sounds.RAY );
			return true;

		}
		return false;
	}

	private boolean teleportSubject(){
		if (enemy == null) return false;

		Mob furthest = null;

		for (Mob m : getSubjects()){
			if (furthest == null || Dungeon.level.distance(pos, furthest.pos) < Dungeon.level.distance(pos, m.pos)){
				furthest = m;
			}
		}

		if (furthest != null){

			float bestDist;
			int bestPos = pos;

			Ballistica trajectory = new Ballistica(enemy.pos, pos, Ballistica.STOP_TARGET);
			int targetCell = trajectory.path.get(trajectory.dist+1);
			//if the position opposite the direction of the hero is open, go there
			if (Actor.findChar(targetCell) == null && !Dungeon.level.solid[targetCell]){
				bestPos = targetCell;

			//Otherwise go to the neighbour cell that's open and is furthest
			} else {
				bestDist = Dungeon.level.trueDistance(pos, enemy.pos);

				for (int i : PathFinder.NEIGHBOURS8){
					if (Actor.findChar(pos+i) == null
							&& !Dungeon.level.solid[pos+i]
							&& Dungeon.level.trueDistance(pos+i, enemy.pos) > bestDist){
						bestPos = pos+i;
						bestDist = Dungeon.level.trueDistance(pos+i, enemy.pos);
					}
				}
			}

			Actor.add(new Pushing(this, pos, bestPos));
			pos = bestPos;

			//find closest cell that's adjacent to enemy, place subject there
			bestDist = Dungeon.level.trueDistance(enemy.pos, pos);
			bestPos = enemy.pos;
			for (int i : PathFinder.NEIGHBOURS8){
				if (Actor.findChar(enemy.pos+i) == null
						&& !Dungeon.level.solid[enemy.pos+i]
						&& Dungeon.level.trueDistance(enemy.pos+i, pos) < bestDist){
					bestPos = enemy.pos+i;
					bestDist = Dungeon.level.trueDistance(enemy.pos+i, pos);
				}
			}

			if (bestPos != enemy.pos) ScrollOfTeleportation.appear(furthest, bestPos);
			yell(Messages.get(this, "teleport_" + Random.IntRange(1, 2)));
			return true;
		}
		return false;
	}

	@Override
	public void notice() {
		super.notice();
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
			//特殊对白：英雄装备神圣之剑时随机触发专属台词（每场战斗仅一次，否则走原版 notice）
			boolean holyEquipped = Dungeon.hero != null && Dungeon.hero.belongings.attackingWeapon()
					instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword;
			if (holyEquipped){
				yell(Messages.get(this, "holy_sword_" + Random.IntRange(1, 2)));
			} else {
				yell(Messages.get(this, "notice"));
			}
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		if (effect == KingDamager.class){
			return false;
		} else {
			return phase == 2 || super.isInvulnerable(effect);
		}
	}

	@Override
	public void damage(int dmg, Object src) {

		//二阶段「削盾」专用通道（KingDamager：召唤物死亡 / 出生台被占时的代打）：
		//只消耗护盾、绝不溢出到本体（burnShield 语义），且**绕过一切伤害减免链**
		//（适应 / 更强的免疫 / 怪物词条减伤 / 元素减伤 / 精准 …）—— 确保护盾必定按 shieldChip() 下降。
		//原实现走 super.damage：一旦该伤害被减免到 0（典型：BOSS词条「适应」把"其他"类伤害累加到 -100%），
		//护盾就不再下降 → 波次阈值永远达不到 → 保底分支又不再 spend → 同帧无限重复 → 永久卡死（BUG 026 同型）。
		if (src instanceof KingDamager){
			if (phase == 2){
				ShieldBuff.burnShield(this, Math.max(1, dmg));
				if (shielding() <= 0){
					enterPhase3();
				}
			}
			return;
		}

		//hero counts as unarmed if they aren't attacking with a weapon and aren't benefiting from force
		if (src == Dungeon.hero && (!RingOfForce.fightingUnarmed(Dungeon.hero) || Dungeon.hero.buff(RingOfForce.Force.class) != null)){
			Statistics.qualifiedForBossChallengeBadge = false;
		//Corrosion, corruption, and regrowth do no direct damage and so have their own custom logic
		//Transfusion damages DK and so doesn't need custom logic
		//Lightning has custom logic so that chaining it doesn't DQ for the badge
		} else if (src instanceof Wand && !(src instanceof WandOfLightning)){
			Statistics.qualifiedForBossChallengeBadge = false;
		//Only damage-dealing spells from the Cleric
		} else if (src instanceof ClericSpell){
			Statistics.qualifiedForBossChallengeBadge = false;
		}

		if (isInvulnerable(src.getClass())){
			super.damage(dmg, src);
			return;
		} else if (phase == 3 && !(src instanceof Viscosity.DeferedDamage)){
			if (dmg >= 0) {
				Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
				deferred.extend( dmg );

				sprite.showStatus( CharSprite.WARNING, Messages.get(Viscosity.class, "deferred", dmg) );
			}
			return;
		}
		int preHP = HP;
		super.damage(dmg, src);

		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(dmg/5f);
			else                                                    lock.addTime(dmg/3f);
		}

		if (phase == 1) {
			int dmgTaken = preHP - HP;
			abilityCooldown -= dmgTaken/8f;
			summonCooldown -= dmgTaken/8f;
			//一阶段锁血线也随 HT 缩放（原为写死 100/50）：HT=750 时一阶段只剩 13% 血就转二阶段，
			//而二阶段护盾照样是满值 setShield(HT)，难度被扭曲。取 HT/6，与原版 300→50 同比例。
			int phase1Floor = HT / 6;
			if (HP <= phase1Floor) {
				HP = phase1Floor;
				sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));
				ScrollOfTeleportation.appear(this, CityBossLevel.throne);
				properties.add(Property.IMMOVABLE);
				phase = 2;
				summonsMade = 0;
				sprite.idle();
				Buff.affect(this, DKBarrior.class).setShield(HT);
				for (Summoning s : buffs(Summoning.class)) {
					s.detach();
				}
				Bestiary.skipCountingEncounters = true;
				for (Mob m : getSubjects()) {
					m.die(null);
				}
				Bestiary.skipCountingEncounters = false;
				for (Buff b: buffs()){
					if (b instanceof LifeLink){
						b.detach();
					}
				}
			}
		} else if (phase == 2 && shielding() == 0) {
			enterPhase3();
		} else if (phase == 3 && preHP > 20 && HP < 20 && isAlive()){
			yell( Messages.get(this, "losing") );
		}
	}

	/**
	 * 二阶段 → 三阶段（护盾清零收尾）。幂等。
	 * 抽成方法供三处调用：damage() 的护盾归零判定、act() 的防御性收尾、act() 的保底收尾。
	 * 收尾时把残余护盾一并清零（正常走 damage 吸收时已是 0；异常/保底路径下强制归零，
	 * 避免三阶段还戴着二阶段护盾）。
	 */
	private void enterPhase3(){
		if (phase == 3) return;
		phase = 3;
		properties.remove(Property.IMMOVABLE);
		if (shielding() > 0){
			ShieldBuff.burnShield(this, shielding());
		}
		summonsMade = 1; //monk/warlock on 3rd summon
		sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
		yell(  Messages.get(this, "enraged", Dungeon.hero.name()) );
		BossHealthBar.bleed(true);
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				Music.INSTANCE.fadeOut(0.5f, new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.play(Assets.Music.CITY_BOSS_FINALE, true);
					}
				});
			}
		});
	}

	@Override
	public boolean isAlive() {
		return super.isAlive() || phase != 3;
	}

	@Override
	public void die(Object cause) {

		GameScene.bossSlain();

		super.die( cause );

		Heap h = Dungeon.level.heaps.get(CityBossLevel.throne);
		if (h != null) {
			for (Item i : h.items) {
				Dungeon.level.drop(i, CityBossLevel.throne + Dungeon.level.width());
			}
			h.destroy();
		}

		//2026-11-08 玩家口径：已经有皇冠（戴过或背包里揣着）就不再掉
		if (!KingsCrown.heroAlreadyHasCrown()) {
			if (pos == CityBossLevel.throne){
				Dungeon.level.drop(new KingsCrown(), pos + Dungeon.level.width()).sprite.drop(pos);
			} else {
				Dungeon.level.drop(new KingsCrown(), pos).sprite.drop();
			}
		}

		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge){
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[3] += 4000;

		Dungeon.level.unseal();

		Bestiary.skipCountingEncounters = true;
		for (Mob m : getSubjects()){
			m.die(null);
		}
		Bestiary.skipCountingEncounters = false;

		LloydsBeacon beacon = Dungeon.hero.belongings.getItem(LloydsBeacon.class);
		if (beacon != null) {
			beacon.upgrade();
		}

		//cleanses degrade that may have been applied by a DK warlock, mainly for convenience
		if (Dungeon.hero.buff(Degrade.class) != null){
			Dungeon.hero.buff(Degrade.class).detach();
		}

		yell( Messages.get(this, "defeated") );
	}

	@Override
	public boolean isImmune(Class effect) {
		//immune to damage amplification from doomed in 2nd phase or later, but it can still be applied
		if (phase > 1 && effect == Doom.class && buff(Doom.class) != null ){
			return true;
		}
		return super.isImmune(effect);
	}

	public static class DKGhoul extends Ghoul {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		@Override
		protected boolean act() {
			partnerID = -2; //no partners
			return super.act();
		}

		// 二阶段护盾**只能**靠"召唤物真正死亡"削减（Summoning 落地时挂的 KingDamager.detach）。
		// 而尸鬼默认会与同阵营尸鬼 life-link：被打死只是"倒地"，之后被同伴用 GhoulLifeLink 复生；
		// KingDamager 因 revivePersists=true 不会 detach → 这一次击杀等于白杀（护盾不降），
		// 而且场面永远"有活着的召唤物"（getSubjects() 恒非空）→ 二阶段的下一波门槛与 noShieldSources
		// 保底都以为还在推进 → 矮人王永久卡在二阶段：免疫一切伤害、也不再召唤。
		// 关闭本类 life-link：每次死亡都真正死亡，护盾必定被削。
		@Override
		protected boolean canBeLifeLinked() {
			return false;
		}
	}

	public static class DKMonk extends Monk {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}
	}

	public static class DKWarlock extends Warlock {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		@Override
		protected void zap() {
			if (enemy == Dungeon.hero){
				Statistics.bossScores[3] -= 400;
			}
			super.zap();
		}
	}

	public static class DKGolem extends Golem {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}
	}

	public static class Summoning extends Buff {

		private int delay;
		private int pos;
		private Class<?extends Mob> summon;

		private Emitter particles;

		public int getPos() {
			return pos;
		}

		@Override
		public boolean act() {
			delay--;

			if (delay <= 0){

				if (summon == DKGolem.class){
					particles.burst(SparkParticle.FACTORY, 10);
					Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
				} else if (summon == DKWarlock.class){
					particles.burst(ShadowParticle.CURSE, 10);
					Sample.INSTANCE.play(Assets.Sounds.CURSED);
				} else if (summon == DKMonk.class){
					particles.burst(ElmoParticle.FACTORY, 10);
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				} else {
					particles.burst(Speck.factory(Speck.BONE), 10);
					Sample.INSTANCE.play(Assets.Sounds.BONES);
				}
				particles = null;

				if (Actor.findChar(pos) != null){
					ArrayList<Integer> candidates = new ArrayList<>();
					for (int i : PathFinder.NEIGHBOURS8){
						if (Dungeon.level.passable[pos+i] && Actor.findChar(pos+i) == null){
							candidates.add(pos+i);
						}
					}
					if (!candidates.isEmpty()){
						pos = Random.element(candidates);
					}
				}

				//kill sheep that are right on top of the spawner instead of failing to spawn
				if (Actor.findChar(pos) instanceof Sheep){
					Actor.findChar(pos).die(null);
				}

				if (Actor.findChar(pos) == null) {
					Mob m = Reflection.newInstance(summon);
					m.pos = pos;
					m.maxLvl = -2;
					GameScene.add(m);
					//词条挑战·BOSS词条：召唤物增幅
					BossAffixFuncs.onSummon((Mob)target, m);
					Dungeon.level.occupyCell(m);
					SummonTags.markSummoned( m );   //召唤物口径：矮人王反射召唤的援军（2026-10-18 补全召唤物名单）
					m.state = m.HUNTING;
					if (((DwarfKing)target).phase == 2){
						Buff.affect(m, KingDamager.class);
					}
				} else {
					Char ch = Actor.findChar(pos);
					ch.damage(Random.NormalIntRange(20, 40), this);
					if (((DwarfKing)target).phase == 2){
						//与召唤物死亡走同一取整口径，否则阈值会算不到（见 shieldChip 注释）
						target.damage(((DwarfKing)target).shieldChip(), new KingDamager());
					}
					if (!ch.isAlive() && ch == Dungeon.hero) {
						Dungeon.fail(DwarfKing.class);
						GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", Messages.get(DwarfKing.class, "name"))));
					}
				}

				detach();
			}

			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (on && (particles == null || particles.parent == null)) {
				particles = CellEmitter.get(pos);

				if (summon == DKGolem.class){
					particles.pour(SparkParticle.STATIC, 0.05f);
				} else if (summon == DKWarlock.class){
					particles.pour(ShadowParticle.UP, 0.1f);
				} else if (summon == DKMonk.class){
					particles.pour(ElmoParticle.FACTORY, 0.1f);
				} else {
					particles.pour(Speck.factory(Speck.RATTLE), 0.1f);
				}

			} else if (!on && particles != null) {
				particles.on = false;
			}
		}

		private static final String DELAY = "delay";
		private static final String POS = "pos";
		private static final String SUMMON = "summon";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DELAY, delay);
			bundle.put(POS, pos);
			bundle.put(SUMMON, summon);
		}

		@SuppressWarnings({"unchecked"})
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			delay = bundle.getInt(DELAY);
			pos = bundle.getInt(POS);
			summon = bundle.getClass(SUMMON);
		}
	}

	public static class KingDamager extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			if (target.alignment != Alignment.ENEMY){
				detach();
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			for (Mob m : Dungeon.level.mobs){
				if (m instanceof DwarfKing){
					m.damage(((DwarfKing)m).shieldChip(), this);
				}
			}
		}
	}

	/**
	 * 二阶段每只召唤物死亡（或其出生台被占时代打）对 DK 护盾的削量。
	 * 必须用向上取整，不能向下：
	 * - 向下取整时 N*floor(HT/N) = HT - HT%N，当 HT 不被 N 整除（HT=750, N=18）时护盾永远到不了 0，
	 *   而三阶段门槛是 shielding() == 0 → 永久卡在二阶段。
	 * - 单次削量还必须大于 DKBarrior 的自然回盾下限（护盾 <20 时每回合 +1 且不再衰减，稳定在 19），
	 *   向上取整后最小值为 25（HT=300），始终能一击咬穿。
	 * 整除时（300/12、450/18、600/12）与原实现逐位一致，不改变现有难度。
	 */
	private int shieldChip(){
		int div = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 18 : 12;
		return (HT + div - 1) / div;
	}

	public static class DKBarrior extends Barrier{

		@Override
		public boolean act() {
			incShield();
			return super.act();
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}
	}

}
