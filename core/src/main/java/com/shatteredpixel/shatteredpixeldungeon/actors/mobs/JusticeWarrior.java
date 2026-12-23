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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LeapShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEndureTracker;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JusticeHeroSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 天狗剧情：正义小队·战士。
 * HP70/攻3~15/防1~4/命中15/闪避10/近战。
 * 技能[忍耐]：12回合内受到伤害减半并积蓄一半，结束后下次攻击附加积蓄值；冷却30/初始6。
 */
public class JusticeWarrior extends JusticeSquadMob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	//==================== 技能2：英勇之跃（独立冷却） ====================

	/** 英勇之跃冷却（回合）；初始10，施放（标记回合）后置45 */
	private int leapCooldown = 10;
	/** 范围标记已施放、下回合执行跳跃 */
	private boolean leapPending = false;

	private static final String LEAP_COOLDOWN = "leap_cooldown";
	private static final String LEAP_PENDING = "leap_pending";

	{

		spriteClass = JusticeWarriorSprite.class;  //原版玩家战士职业造型

		HP = HT = 125;
		defenseSkill = 10;  //闪避

		skillCooldown = 6;  //初始冷却
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 15 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 15;  //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(1, 4);  //防御
	}

	@Override
	protected int skillMaxCooldown() {
		return 30;
	}

	@Override
	protected void doSkill() {
		Buff.prolong( this, MobEndureTracker.class, 12f );
		sprite.operate( pos );
		sprite.showStatus( CharSprite.WARNING, "忍耐" );
	}

	//技能介入：HUNTING状态下敌人在视野；优先级=英勇之跃(标记后必跳)>忍耐>英勇之跃(标记)
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//沉默（2026-12-01）：沉默期间不放主动技能，只剩普攻/移动
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( JusticeWarrior.this );
			//标记后的下回合必跳（目标丢失时在act()中已清理）
			if (leapPending && !silenced) {
				return doLeap();
			}
			if (enemyInFOV && enemy != null && !silenced
					&& skillReady()
					&& buff(MobEndureTracker.class) == null) {
				return useSkill();
			}
			if (enemyInFOV && enemy != null && !silenced && leapReady()) {
				return useLeapMark();
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//==================== 英勇之跃实现 ====================

	protected boolean leapReady() {
		return leapCooldown <= 0 && !leapPending;
	}

	private int leapMaxCooldown() {
		return 45;
	}

	/** 每回合递减英勇之跃冷却；标记后若目标丢失，防御性清理防永久待机 */
	@Override
	protected boolean act() {
		//沉默（2026-12-01）：忍耐/英勇之跃属于主动技能；冷却停表，已标记待跳的英勇之跃立即作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			leapPending = false;
		} else if (leapCooldown > 0) {
			leapCooldown--;
		}
		if (leapPending && (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos])) {
			leapPending = false;
		}
		return super.act();
	}

	@Override
	public void interruptChargingSkill() {
		//沉默瞬间：作废已标记、尚未跳出的英勇之跃（冷却值保留，不返还）
		leapPending = false;
	}

	/** 施放回合：范围粒子标记（1环=3×3含中心），占整回合，冷却立即开始计时 */
	protected boolean useLeapMark() {
		Char target = (enemy != null && enemy.isAlive()) ? enemy : Dungeon.hero;

		leapPending = true;
		leapCooldown = leapMaxCooldown();

		//落点预告：目标周围3×3红色警示粒子
		for (int c : ringAround( target.pos )) {
			CellEmitter.center( c ).burst( Speck.factory( Speck.SCREAM ), 3 );
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "英勇之跃！" );
			sprite.operate( pos );
		}
		Sample.INSTANCE.play( Assets.Sounds.ALERT );
		spend( TICK );
		return true;
	}

	/** 跳跃回合：跳向敌人当前位置相邻格，固定7~10物理伤害给落点3×3内敌人；落地给落点8邻友军15护盾5回合 */
	protected boolean doLeap() {
		leapPending = false;

		Char target = (enemy != null && enemy.isAlive()) ? enemy : null;
		int impact = target != null ? target.pos : -1;
		if (impact == -1) {
			return false;   //目标已不存在：回落到正常行为
		}

		int landing = findLandingCell( impact );
		if (landing == -1) {
			return false;   //无有效落点：取消跳跃，正常行动
		}

		//2026-11-29 统一位移拦截：被缠绕/束地时无法起跳位移，取消跳跃正常行动
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			return false;
		}

		int from = pos;
		if (sprite != null) {
			sprite.jump( from, landing, 2.5f, 0.3f, null );
		}
		move( landing, false );
		CellEmitter.get( landing ).burst( Speck.factory( Speck.DUST ), 8 );
		Sample.INSTANCE.play( Assets.Sounds.HIT );

		//固定7~10物理伤害：落点3×3内所有敌方单位（hero+ALLY，即非ENEMY阵营）
		for (int c : ringAround( impact )) {
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment != Alignment.ENEMY) {
				ch.damage( Random.NormalIntRange( 7, 10 ), this );
				if (ch.sprite != null) {
					ch.sprite.centerEmitter().burst( Speck.factory( Speck.ROCK ), 3 );
				}
			}
		}

		//落地护盾：落点8邻格内友军（正义小队成员+骷髅）
		for (int d : PathFinder.NEIGHBOURS8) {
			int c = landing + d;
			if (!Dungeon.level.insideMap( c )) continue;
			Char ally = Actor.findChar( c );
			if (ally != null && ally.isAlive()
					&& (ally instanceof JusticeSquadMob || ally instanceof StorySkeleton)) {
				Buff.affect( ally, LeapShieldBuff.class ).setShield( 15 );
				if (ally.sprite != null) {
					ally.sprite.showStatus( CharSprite.POSITIVE, "+15" );
				}
			}
		}

		spend( TICK );
		return true;
	}

	/** 目标周围1环（3×3含中心）合法格集合 */
	private ArrayList<Integer> ringAround( int center ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int width = Dungeon.level.width();
		int cx = center % width;
		int cy = center / width;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				int nx = cx + dx;
				int ny = cy + dy;
				if (nx >= 0 && nx < width && ny >= 0 && ny < Dungeon.level.height()) {
					cells.add( ny * width + nx );
				}
			}
		}
		return cells;
	}

	/** 落点搜索：敌人周围8邻中可通行且无单位、离自身最近的格（排除自身当前格） */
	private int findLandingCell( int impact ) {
		int best = -1;
		float bestDist = Float.MAX_VALUE;
		for (int d : PathFinder.NEIGHBOURS8) {
			int c = impact + d;
			if (!Dungeon.level.insideMap( c )) continue;
			if (c == pos) continue;
			if (!Dungeon.level.passable[c] || Actor.findChar( c ) != null) continue;
			float dist = Dungeon.level.trueDistance( c, pos );
			if (dist < bestDist) {
				bestDist = dist;
				best = c;
			}
		}
		return best;
	}

	//==================== 持久化 ====================

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle( bundle );
		bundle.put( LEAP_COOLDOWN, leapCooldown );
		bundle.put( LEAP_PENDING, leapPending );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( LEAP_COOLDOWN )) {
			leapCooldown = bundle.getInt( LEAP_COOLDOWN );
		}
		if (bundle.contains( LEAP_PENDING )) {
			leapPending = bundle.getBoolean( LEAP_PENDING );
		}
	}

	@Override
	protected String storyDescription() {
		return "正义小队的战士，自称代表正义的一方前来讨伐狂热的邪教徒。"
				+ "他身披重甲、手持长剑，眼神中透着对秩序的执念——但在这座监狱里，"
				+ "所谓正义不过是立场不同罢了。\n\n"
				+ "他擅长_忍耐_：摆出防御姿态后，12回合内受到的伤害减半并积蓄起来，"
				+ "忍耐结束后他的下次攻击将附加全部积蓄的伤害。"
				+ "他还会_英勇之跃_：标记落点后凌空跃向敌人，砸出固定伤害，"
				+ "并在落地时以余威为身旁的同伴加上一层护盾。";
	}

	@Override
	public String name() {
		return "正义小队·战士";
	}

	//原版玩家战士职业造型（JusticeHeroSprite 基类）
	public static class JusticeWarriorSprite extends JusticeHeroSprite {

		public JusticeWarriorSprite() {
			super( Assets.Sprites.WARRIOR );
		}
	}
}
