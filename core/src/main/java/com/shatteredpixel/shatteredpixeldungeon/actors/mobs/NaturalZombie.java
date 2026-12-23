/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自然刷僵尸基类（NaturalZombie）：破败城市6~9层（僵尸层）自然刷出的僵尸家族公共行为。
 *
 * 肉食寻索（2026-11-03 新增设定，玩家口径）：
 * - 非沉睡、脱战状态下，视野内出现肉制品食物时，终止当前索敌目标，朝肉堆移动，
 *   拾取并食用：恢复25点生命值；血量已满则改为生命上限+10（该单位存续期间永久生效）。
 * - 觅食期间若被敌人攻击 → 照常索敌战斗（meatCombatLock 战斗锁），直到脱战
 *   （敌人死亡/丢失，回到游荡态）才会重新寻找肉食。
 * - 与英雄相邻1格（贴脸）时不触发觅食；觅食途中被贴脸 → 中断觅食直接还击玩家。
 * - 僵尸狗（franticMeatSeek=true）更加疯狂：被攻击不中断觅食、不受贴脸限制，
 *   只要视野内有肉就直奔食用。
 * - 仅自然刷出的单位生效：标记只在 RegularLevel.createMobs（初始刷怪）与
 *   Level.spawnMob（周期补刷）两处打上（markNaturalZombie）。召唤陷阱、护甲诅咒
 *   副本、亡灵女王召唤等一切召唤来源 meatSeeker 恒 false，不受该效果影响。
 * - 稀有僵尸（重装僵尸/巨人僵尸/红眼巨人僵尸）不继承本类，天然不受该效果影响。
 * - meatSeeker 标记随存档持久化；觅食目标格与觅食状态为瞬态（存档时按游荡态落盘，
 *   读档后自动重新扫描肉源，无序列化风险）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Feast;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.TurkeyFeast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.SparseArray;

import java.util.Arrays;
import java.util.HashSet;

public abstract class NaturalZombie extends Mob {

	/** 自然刷标记：仅僵尸层（破败城市6~9层）自然刷怪路径置 true；随存档持久化 */
	public boolean meatSeeker = false;

	/** 被敌人攻击后的战斗锁：脱战前不再觅食（僵尸狗等疯狂觅食者不受锁） */
	protected boolean meatCombatLock = false;

	/** 当前觅食目标格（瞬态，不入档） */
	protected int meatCell = -1;

	/** 觅食状态（瞬态实例，不入档；存档时按游荡态落盘） */
	protected final AiState meatSeekingState = new MeatSeeking();

	private static final String MEAT_SEEKER = "meat_seeker";

	/** 僵尸狗覆写：疯狂觅食——被攻击不中断、不受与玩家贴脸的限制 */
	protected boolean franticMeatSeek() {
		return false;
	}

	//============================= 肉制品判定 =============================

	/** 肉制品清单（玩家口径 2026-11-03 确认）：不含肉馅饼（Pasty）与补给口粮 */
	private static final HashSet<Class<? extends Item>> MEAT_FOODS = new HashSet<>(Arrays.asList(
			MysteryMeat.class,          //神秘的肉
			ChargrilledMeat.class,      //烤肉
			StewedMeat.class,           //炖肉
			FrozenCarpaccio.class,      //冻肉薄片
			PhantomMeat.class,          //幻影肉
			RawTurkeyMeat.class,        //生火鸡肉
			CookedTurkeyMeat.class,     //熟火鸡肉
			GiantHeart.class,           //巨人之心
			CookedGiantHeart.class,     //熟制巨人之心
			HoneyBeef.class,            //蜜汁牛肉
			MeatPie.class,              //肉派
			Feast.class,                //盛宴
			TurkeyFeast.class           //火鸡盛宴
	));

	/** 大虾/烤大虾（CookedBigShrimp extends BigShrimp，用 instanceof 覆盖两档） */
	public static boolean isMeatFood( Item item ) {
		if (item == null) return false;
		if (item instanceof BigShrimp) return true;
		return MEAT_FOODS.contains( item.getClass() );
	}

	//============================= 自然刷标记 =============================

	/**
	 * 仅在破败城市6~9层（僵尸层）的自然刷怪路径打标。
	 * 召唤陷阱（SummoningTrap）/护甲诅咒副本（Multiplicity）/亡灵女王召唤等
	 * 直接调用 createMob 的召唤来源不经过本方法，meatSeeker 保持 false。
	 */
	public static void markNaturalZombie( Level level, Mob mob ) {
		if (mob instanceof NaturalZombie
				&& level instanceof RuinedCityLevel
				&& Dungeon.depth >= 6 && Dungeon.depth <= 9) {
			((NaturalZombie) mob).meatSeeker = true;
		}
	}

	//============================= AI 挂点 =============================

	@Override
	protected Char chooseEnemy() {
		if (meatSeeker) {

			//战斗锁：被攻击后照常索敌，脱战（回游荡且无敌人）才恢复觅食
			if (meatCombatLock) {
				if (state == WANDERING
						&& (enemy == null || !enemy.isAlive() || !Actor.chars().contains(enemy))) {
					meatCombatLock = false;
				} else {
					return super.chooseEnemy();
				}
			}

			if (state == meatSeekingState) {
				//觅食中：逐回合复核条件（被贴脸/异常状态 → 中断回正常AI）
				if (!meatSeekAllowed()) {
					exitMeatSeek();
					//fall through：本回合走正常AI
				} else {
					return null; //继续觅食，MeatSeeking.act 接管本回合
				}
			} else if (meatSeekAllowed()) {
				//发起觅食：终止当前索敌目标，锁定视野内最近的肉堆
				int cell = findMeatCell();
				if (cell != -1) {
					meatCell = cell;
					enemy = null;
					target = cell;
					state = meatSeekingState;
					return null;
				}
			}
		}
		return super.chooseEnemy();
	}

	@Override
	public void damage( int dmg, Object src ) {

		if (meatSeeker) {
			//解析攻击者（与 Mob.damage 同款口径：法术/技能伤害的 src 是施法媒介，攻击者为英雄）
			Char attacker = null;
			if (src instanceof Char) {
				attacker = (Char) src;
			} else if (src instanceof Wand || src instanceof ClericSpell || src instanceof ArmorAbility) {
				attacker = Dungeon.hero;
			}

			if (attacker != null && attacker != this && attacker.alignment != alignment) {
				if (franticMeatSeek()) {
					//僵尸狗：受到攻击也不终止拾取肉食的行为
				} else {
					//普通僵尸：中断觅食进入战斗，直到脱战才会寻找肉食
					meatCombatLock = true;
					meatCell = -1;
					if (state == meatSeekingState) {
						state = WANDERING;
						target = -1;
					}
				}
			}
		}

		super.damage( dmg, src );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		//觅食态不在原版状态表内：落盘前快照为游荡态（读档后自动重新扫描肉源）
		if (state == meatSeekingState) {
			state = WANDERING;
		}
		super.storeInBundle( bundle );
		bundle.put( MEAT_SEEKER, meatSeeker );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//contains 兜底（见 BUG 078）：旧存档无此键时保持默认 false
		meatSeeker = bundle.contains( MEAT_SEEKER ) && bundle.getBoolean( MEAT_SEEKER );
	}

	//============================= 觅食条件与执行 =============================

	/** 觅食闸门：发起与持续共用；任何异常状态/特殊规则命中即不允许觅食 */
	private boolean meatSeekAllowed() {
		if (alignment != Alignment.ENEMY) return false;                     //盟友/腐化僵尸不觅食
		if (state == SLEEPING || state == FLEEING || state == PASSIVE) return false;
		if (buff( Sleep.class ) != null || buff( MagicalSleep.class ) != null) return false; //沉睡
		if (buff( Roots.class ) != null) return false;                      //定身走不动
		if (buff( Amok.class ) != null) return false;                       //狂暴优先互殴
		if (buff( Charm.class ) != null) return false;                      //被魅惑
		if (duelTeam >= 0) return false;                                    //赌徒房决斗
		//被挑衅标记（石头·挑衅）的目标优先互殴
		if (enemy != null && enemy.buff( StoneOfAggression.Aggression.class ) != null) return false;
		if (fieldOfView != null) {
			for (Char ch : Actor.chars()) {
				if (ch != this && fieldOfView[ch.pos]
						&& ch.buff( StoneOfAggression.Aggression.class ) != null) {
					return false;
				}
			}
		}
		//普通僵尸：与英雄贴脸（相邻1格）时不觅食——照常攻击玩家；僵尸狗不受此限
		if (!franticMeatSeek()
				&& Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.level.adjacent( pos, Dungeon.hero.pos )) {
			return false;
		}
		return true;
	}

	/** 扫描视野内地上的肉制品堆（仅普通堆 Type.HEAP），返回最近一格；无则 -1 */
	private int findMeatCell() {
		if (fieldOfView == null || Dungeon.level == null) return -1;
		SparseArray<Heap> heaps = Dungeon.level.heaps;
		if (heaps == null) return -1;

		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int cell : heaps.keyArray()) {
			Heap heap = heaps.get( cell, null );
			if (heap == null || heap.type != Heap.Type.HEAP) continue;
			if (!heapHasMeat( heap )) continue;
			if (!fieldOfView[cell]) continue;
			if (!Dungeon.level.passable[cell]) continue; //够不到的格子不追（隔窗/隔渊）
			int dist = Dungeon.level.distance( pos, cell );
			if (dist < bestDist) {
				bestDist = dist;
				best = cell;
			}
		}
		return best;
	}

	private boolean heapHasMeat( Heap heap ) {
		if (heap.items == null) return false;
		for (Item item : heap.items) {
			if (isMeatFood( item )) return true;
		}
		return false;
	}

	private boolean cellHasMeat( int cell ) {
		Heap heap = Dungeon.level.heaps.get( cell );
		return heap != null && heap.type == Heap.Type.HEAP && heapHasMeat( heap );
	}

	/** 退出觅食：清目标回游荡；若被敌对单位贴脸则直接还击（玩家口径：吃肉途中被贴脸则攻击玩家） */
	private void exitMeatSeek() {
		meatCell = -1;
		target = -1;
		if (state == meatSeekingState) {
			state = WANDERING;
		}
		if (!franticMeatSeek()) {
			Char adjacent = adjacentHostile();
			if (adjacent != null) {
				enemySeen = true;
				notice();
				alerted = true;
				state = HUNTING;
				enemy = adjacent;
				target = adjacent.pos;
			}
		}
	}

	/** 相邻1格的可见敌对单位（不含中立单位，如店主） */
	private Char adjacentHostile() {
		for (Char ch : Actor.chars()) {
			if (ch != this && ch.isAlive() && ch.invisible <= 0
					&& ch.alignment != alignment && ch.alignment != Alignment.NEUTRAL
					&& Dungeon.level.adjacent( pos, ch.pos )) {
				return ch;
			}
		}
		return null;
	}

	/** 拾取并食用肉制品：恢复25点生命（满血则生命上限+10） */
	private void eatMeatAt( int cell ) {
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap == null || heap.items == null) return;

		Item meat = null;
		for (Item item : heap.items) {
			if (isMeatFood( item )) {
				meat = item;
				break;
			}
		}
		if (meat == null) return;

		//复用 Heap.pickUp 的清空/贴图逻辑：把肉移到堆顶再拾取（空堆自动销毁）
		heap.items.remove( meat );
		heap.items.addFirst( meat );
		heap.pickUp();

		if (HP >= HT) {
			HT += 10;
			HP = HT;
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "meat_ht_up" ) );
			}
		} else {
			int healed = Math.min( 25, HT - HP );
			HP += healed;
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}

		if (Dungeon.level.heroFOV[pos]) {
			CellEmitter.get( pos ).burst( Speck.factory( Speck.HEALING ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.EAT );
		}
	}

	/** 觅食状态：朝肉堆移动，抵达即食用；肉消失/走不到则回游荡 */
	protected class MeatSeeking implements AiState {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = false;

			//肉堆已消失（被别人捡走/吃掉）→ 回游荡
			if (meatCell == -1 || !cellHasMeat( meatCell )) {
				exitMeatSeek();
				spend( TICK );
				return true;
			}

			//抵达肉堆 → 拾取食用
			if (pos == meatCell) {
				eatMeatAt( meatCell );
				exitMeatSeek();
				spend( 1 / speed() );
				return true;
			}

			//朝肉堆移动
			target = meatCell;
			int oldPos = pos;
			if (getCloser( meatCell )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			}

			//无法抵达（被堵死/隔门）→ 放弃本次觅食
			exitMeatSeek();
			spend( TICK );
			return true;
		}
	}
}
