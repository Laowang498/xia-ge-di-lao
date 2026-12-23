/*
 * 稀有怪物：回声蝙蝠（EchoBat）
 *
 * 属性：HP30 / 攻击 6~20 / 防御 0~5 / 命中 16 / 闪避 20 / 移速 2 / 经验 7；飞行。
 * 刷新：11~14 层 3%、21~24 层 1%（每批刷怪池补位一只，不替换现有怪；同层至多 1 只）。
 *
 * 特性：回声定位——5 格（切比雪夫距离）内任何敌对单位发生位移时，若自身尚未索敌，
 *       则立刻锁定该单位。该感知穿墙、无视视野/失明/隐身；睡眠中也会被惊醒。
 *
 * 技能：锁定敌人时在其所在格放置十字标记；下回合以标记格为中心引爆 3×3 声波
 *       （不跟随目标移动，可走位躲避）。声波对范围内敌对单位结算 3 段 4 点魔法伤害，
 *       每段命中刷新 4 回合眩晕（Vertigo）；穿墙、无视视野，只伤敌对阵营。
 *       同一目标在未丢失前不会重复触发；丢失目标（死亡或远离且不可见）后重新锁定才会再次触发。
 *
 * 掉落：每局玩家阵营首只击杀 50% 掉落治疗药水，之后不再掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldWeakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CrossMark;
import com.shatteredpixel.shatteredpixeldungeon.effects.EchoWave;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EchoBatSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.HashMap;

public class EchoBat extends Mob {

	/** 回声定位范围（切比雪夫距离，穿墙） */
	public static final int HEARING_RANGE = 5;
	/** 声波半径（1 = 3×3） */
	public static final int WAVE_RADIUS = 1;
	/** 每段声波伤害 */
	public static final int WAVE_DAMAGE = 4;
	/** 声波段数 */
	public static final int WAVE_HITS = 3;
	/** 每段命中刷新的眩晕回合数 */
	public static final float VERTIGO_TURNS = 4f;

	/** 声波魔法伤害源（登记进 AntiMagic.RESISTS，飘字按魔法伤害结算） */
	public static class SonicMagic {
	}

	{
		spriteClass = EchoBatSprite.class;

		HP = HT = 30;

		EXP = 7;
		maxLvl = 24;

		flying = true;
		baseSpeed = 2f;

		//掉落完全自管
		loot = null;
		lootChance = 0f;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 6, 20 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 16;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		//2026-11-06 玩家口径：闪避 +50%（20 → 30）
		return 30;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 5 );
	}

	/** 当前已锁定目标 id（-1 = 未锁定；用于「丢失目标后才可再次触发」） */
	private int engagedId = -1;
	/** 已标记的声波中心格（-1 = 无待引爆标记） */
	private int waveCell = -1;

	//十字标记（瞬态，不入存档）
	private transient CrossMark mark = null;
	//敌对单位上一回合位置快照（id → pos），用于纯位移听觉
	private transient HashMap<Integer, Integer> lastPositions = null;
	//本次死亡的伤害来源（用于首杀判定；瞬态）
	private transient Object killCause = null;

	// ---------------- 主循环 ----------------

	@Override
	protected boolean act() {

		//1) 目标丢失判定（死亡/远离且不可见 → 允许重新锁定）
		releaseIfLost();

		//2) 纯位移听觉（穿墙、无视视野与隐身）
		Char moved = detectMovement();

		//3) 引爆上一回合放置的声波标记（不跟随目标，可在标记后走位躲开）
		if (waveCell != -1) {
			int cell = waveCell;
			waveCell = -1;
			removeMark();
			detonate( cell );
			spend( TICK );
			return true;
		}

		//4) 被动索敌：睡眠中也会被惊醒
		if (moved != null) {
			if (state == SLEEPING || buff( Sleep.class ) != null || buff( MagicalSleep.class ) != null) {
				wakeByEcho( moved );
			}
			if (engagedId == -1) {
				engage( moved );
			}
		}

		boolean result = super.act();

		//5) 正常视野发现：索敌并标记（沉睡中不标记，交由基类睡眠逻辑处理）
		if (engagedId == -1 && state != SLEEPING
				&& enemy != null && enemy.isAlive() && isVisible( enemy )) {
			engage( enemy );
		}

		return result;
	}

	@Override
	public void die( Object cause ) {
		flying = false; //与原版蝙蝠等飞行单位一致：死亡后落地，避免掉落物落入深渊
		removeMark();
		killCause = cause;
		super.die( cause );
		killCause = null;
	}

	// ---------------- 回声定位 ----------------

	/**
	 * 扫描敌对单位的位移：若上一回合记录的位置与当前不同，且当前距自身 ≤5 格，
	 * 返回距离最近的一个。每回合刷新位置快照。
	 */
	private Char detectMovement() {
		HashMap<Integer, Integer> prev = lastPositions != null ? lastPositions : new HashMap<Integer, Integer>();
		HashMap<Integer, Integer> next = new HashMap<>();

		Char closest = null;
		int best = Integer.MAX_VALUE;

		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;

			int id = ch.id();
			Integer old = prev.get( id );
			if (old != null && old != ch.pos) {
				int dist = Dungeon.level.distance( pos, ch.pos );
				if (dist <= HEARING_RANGE && dist < best) {
					best = dist;
					closest = ch;
				}
			}
			next.put( id, ch.pos );
		}

		lastPositions = next;
		return closest;
	}

	/** 睡眠中被回声惊醒：清除睡眠并立即索敌。 */
	private void wakeByEcho( Char target ) {
		Buff.detach( this, Sleep.class );
		Buff.detach( this, MagicalSleep.class );

		state = HUNTING;
		alerted = true;
		enemy = target;
		this.target = target.pos;
		path = null;
	}

	/** 锁定目标并在其当前格放置声波标记。 */
	private void engage( Char target ) {
		if (target == null || !target.isAlive()) return;

		engagedId = target.id();
		waveCell = target.pos;
		placeMark( waveCell );

		if (enemy == null || !enemy.isAlive()) {
			enemy = target;
		}
		if (state != HUNTING && state != FLEEING) {
			state = HUNTING;
			alerted = true;
			this.target = target.pos;
			path = null;
		}
	}

	/** 已锁定目标若死亡、消失，或既不可见又超出听觉范围，则视为丢失。 */
	private void releaseIfLost() {
		if (engagedId == -1) return;

		Char target = findCharById( engagedId );
		if (target == null || !target.isAlive()) {
			engagedId = -1;
			return;
		}
		if (!isVisible( target ) && Dungeon.level.distance( pos, target.pos ) > HEARING_RANGE) {
			engagedId = -1;
		}
	}

	private boolean isVisible( Char ch ) {
		return fieldOfView != null && ch.pos >= 0 && ch.pos < fieldOfView.length
				&& fieldOfView[ch.pos] && ch.invisible <= 0;
	}

	private Char findCharById( int id ) {
		for (Char ch : Actor.chars()) {
			if (ch.id() == id) return ch;
		}
		return null;
	}

	// ---------------- 声波 ----------------

	/** 以 center 为中心引爆 3×3 声波：范围内所有敌对单位受 3 段 4 点魔法伤害并眩晕 4 回合。 */
	private void detonate( int center ) {
		EchoWave.show( center );

		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int cx = center % width;
		int cy = center / width;

		for (int dy = -WAVE_RADIUS; dy <= WAVE_RADIUS; dy++) {
			int y = cy + dy;
			if (y < 0 || y >= height) continue;

			for (int dx = -WAVE_RADIUS; dx <= WAVE_RADIUS; dx++) {
				int x = cx + dx;
				if (x < 0 || x >= width) continue;

				int cell = y * width + x;
				Char ch = Actor.findChar( cell );
				if (ch == null || ch == this || !ch.isAlive()) continue;
				//只打敌对阵营：不伤中立单位与其他怪物
				if (ch.alignment == alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;

				//2026-11-06 玩家口径：声波命中移除敌人护盾，并施加 6 回合护盾削弱
				stripShield( ch );

				for (int i = 0; i < WAVE_HITS; i++) {
					if (!ch.isAlive()) break;
					ch.damage( WAVE_DAMAGE, new SonicMagic() );
					//每段命中都把眩晕刷新回 4 回合（而不是叠加时长）
					if (ch.isAlive()) applyVertigo( ch );
				}
				if (ch == Dungeon.hero && !ch.isAlive()) {
					Dungeon.fail( this );
				}
			}
		}
	}

	/** 声波命中：清空目标全部护盾，并施加 6 回合「护盾削弱」（新获护盾减半）。 */
	private void stripShield( Char ch ) {
		for (ShieldBuff sb : ch.buffs( ShieldBuff.class )) {
			sb.setShield( 0 );
		}
		Buff.prolong( ch, ShieldWeakness.class, ShieldWeakness.DURATION );
	}

	/** 精确刷新眩晕至 4 回合（覆盖已有眩晕的剩余时间，而不是叠加）。 */
	private void applyVertigo( Char ch ) {
		Buff.detach( ch, Vertigo.class );
		Buff.affect( ch, Vertigo.class, VERTIGO_TURNS );
	}

	// ---------------- 标记 ----------------

	private void placeMark( int cell ) {
		removeMark();
		if (Dungeon.level == null) return;
		mark = new CrossMark( cell );
		GameScene.effect( mark );
	}

	private void removeMark() {
		if (mark != null) {
			mark.killAndErase();
			mark = null;
		}
	}

	// ---------------- 掉落（玩家阵营首杀 50% 治疗药水） ----------------

	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero == null) return;
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		super.rollToDropLoot();

		//仅玩家阵营击杀计入首杀；首杀判定一次性消耗（未触发也不再掉落）
		if (Dungeon.LimitedDrops.ECHO_BAT_HP.count == 0
				&& killCause != null && isHeroAlignedKillCause( killCause )) {
			Dungeon.LimitedDrops.ECHO_BAT_HP.count = 1;
			if (Random.Float() < 0.5f) {
				Dungeon.level.drop( new PotionOfHealing(), pos ).sprite.drop();
			}
		}

		//音叉：营地解锁后，玩家阵营击杀每次独立 10% 掉落（不占用首杀治疗药水判定）
		if (CampMerchant.isUnlocked( TuningFork.class )
				&& killCause != null && isHeroAlignedKillCause( killCause )
				&& Random.Float() < 0.1f ){
			Dungeon.level.drop( new TuningFork(), pos ).sprite.drop();
		}
	}

	// ---------------- 持久化 ----------------

	private static final String ENGAGED_ID = "engaged_id";
	private static final String WAVE_CELL  = "wave_cell";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ENGAGED_ID, engagedId );
		bundle.put( WAVE_CELL, waveCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		engagedId = bundle.contains( ENGAGED_ID ) ? bundle.getInt( ENGAGED_ID ) : -1;
		waveCell  = bundle.contains( WAVE_CELL ) ? bundle.getInt( WAVE_CELL ) : -1;
		lastPositions = null;
	}
}
