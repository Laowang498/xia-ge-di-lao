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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DuelistRegenBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JusticeHeroSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 天狗剧情：正义小队·决斗家。
 * HP125/攻2~16/防1~5/命中16/闪避12。
 * 被动：3范围内恰好2个敌人 → 各挂破绽（随机方向，10回合，复用OpeningBuff.set()）；不足2不刷；冷却10/初始2。
 * 击破：从破绽方向近战命中 → breakDir + 15%最大HP真实伤害 + 自身6回合×2HP恢复。
 * 技能2（疾步突袭）：立刻位移到2格处（优先破绽方向侧，位移不耗回合），落地1格内有敌人则打出一发普攻（耗1回合）；冷却4。
 * 格挡：每5回合格挡1回合，完全格挡近战/投掷伤害并全额反弹给攻击者。
 * 行为：目标有破绽时偏向移动到破绽方向格。
 */
public class JusticeDuelist extends JusticeSquadMob {

	/** 破绽刷新的距离范围 */
	private static final int OPENING_RANGE = 3;
	/** 破绽击破的真实伤害比例（目标最大生命） */
	private static final float BREAK_DAMAGE_PCT = 0.15f;
	/** 击破后自身恢复：6回合×2HP */
	private static final int REGEN_TURNS = 6;

	/** 格挡周期：每5回合触发一次格挡 */
	private static final int BLOCK_PERIOD = 5;
	/** 格挡持续窗口：距下一次触发格挡的剩余回合 */
	private int blockCountdown = BLOCK_PERIOD;
	/** 当前是否正处于格挡状态（该窗口内近战/投掷伤害全额反弹） */
	private boolean blocking = false;

	private static final String BLOCK_COUNTDOWN = "block_countdown";
	private static final String BLOCKING = "blocking";

	/** 破绽刷新成功后，下次移动不消耗回合 */
	private boolean freeMoveNext = false;
	private static final String FREE_MOVE_NEXT = "free_move_next";

	/** 技能2（疾步突袭）冷却：位移到2格处（优先破绽方向），落地1格内有敌人则普攻 */
	private int dashCooldown = 4;
	private static final int DASH_COOLDOWN_MAX = 4;
	private static final String DASH_COOLDOWN = "dash_cooldown";

	{
		spriteClass = JusticeDuelistSprite.class;  //原版玩家决斗家职业造型

		HP = HT = 125;
		defenseSkill = 12;  //闪避

		skillCooldown = 2;  //初始冷却
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 16 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 16;  //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 1, 5 );  //防御
	}

	//*************************** 被动：破绽刷新 ***************************

	@Override
	protected int skillMaxCooldown() {
		return 10;   //破绽洞察冷却（原20）
	}

	@Override
	protected void doSkill() {
		ArrayList<Char> foes = enemiesWithin3();
		if (foes.size() != 2) return;

		//只刷新【没有破绽】的敌人：已有破绽的一律不动（不延长、不换方向）
		boolean refreshedAny = false;
		for (Char foe : foes) {
			if (foe.buff( OpeningBuff.class ) != null) continue;
			Buff.affect( foe, OpeningBuff.class )
					.set( OpeningBuff.SEARCH_DURATION, OpeningBuff.randomDirection( foe ) );
			refreshedAny = true;
		}

		if (!refreshedAny) return;  //两人均已身带破绽：本次洞察落空（Hunting条件已避免进入）

		//刷新成功：决斗家下次移动不消耗回合
		freeMoveNext = true;
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "破绽洞察" );
			sprite.operate( pos );
		}
	}

	/** 3范围内是否存在仍【没有破绽】的敌人（洞察触发前提） */
	private boolean hasOpenFoe() {
		for (Char foe : enemiesWithin3()) {
			if (foe.buff( OpeningBuff.class ) == null) return true;
		}
		return false;
	}

	//*************************** 格挡反击（每5回合） ***************************

	/**
	 * 回合推进：
	 * - 处于格挡状态时：本回合窗口结束，清除格挡后正常行动（该窗口期间受的近战/投掷伤害已被反弹）。
	 * - 否则倒计时归零 → 进入格挡状态（占整回合，立即生效），重置倒计时。
	 */
	@Override
	protected boolean act() {
		//沉默（2026-12-01）：破绽洞察/疾步突袭属于主动技能，沉默期间冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (dashCooldown > 0 && !silenced) dashCooldown--;
		if (blocking) {
			blocking = false;
		} else if (--blockCountdown <= 0) {
			blocking = true;
			blockCountdown = BLOCK_PERIOD;
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING, "格挡" );
				sprite.operate( pos );
			}
			Sample.INSTANCE.play( Assets.Sounds.ALERT );
			spend( TICK );
			return true;
		}
		return super.act();  //基类递减skillCooldown+正常行为
	}

	/** 破绽刷新后的"免费移动"：翻格子时抵消本次移动消耗的1回合（一次性） */
	@Override
	public void move( int step, boolean travelling ) {
		super.move( step, travelling );
		if (freeMoveNext && travelling) {
			freeMoveNext = false;
			spend( -1 / speed() );
		}
	}

	//*************************** 技能2：疾步突袭 ***************************

	protected boolean dashReady() {
		return dashCooldown <= 0;
	}

	/**
	 * 疾步突袭：立刻位移到2格处（优先目标破绽方向侧），位移不消耗回合；
	 * 若落地1格内有敌人则立刻打出一发普攻（消耗1回合）。
	 */
	protected boolean useDash() {
		int cell = findDashCell( enemy );
		if (cell == -1) return false;

		//2026-11-29 统一位移拦截：被缠绕/束地时无法瞬移，技能落空（短冷却稍后重试，本回合正常行动）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			dashCooldown = 2;
			return false;
		}

		dashCooldown = DASH_COOLDOWN_MAX;

		int from = pos;
		if (sprite != null) {
			sprite.jump( from, cell, 1.5f, 0.3f, null );
		}
		move( cell, false );           //瞬移语义：不消耗移动回合
		CellEmitter.get( cell ).burst( Speck.factory( Speck.DUST ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "疾步" );
		}

		//落地1格内有敌人 → 打出一发普攻（占1回合）
		if (enemy != null && enemy.isAlive()
				&& Dungeon.level.adjacent( pos, enemy.pos ) && canAttack( enemy )) {
			return doAttack( enemy );
		}

		spend( TICK );
		return true;
	}

	/**
	 * 寻找疾步落点（与决斗家距离 1~2 的可站空格）：
	 * 1) 优先目标【破绽方向】的相邻格（落地即可从破绽侧近战、可直接击破）；
	 * 2) 其次目标【远离决斗家一侧】的相邻格（从决斗家视角绕到目标身后）；
	 * 3) 再次目标破绽方向外侧 2 格；
	 * 4) 兜底取“与目标距离最近”的候选（相邻格优先于 2 格，并列随机）——
	 *    不再固定取集合第 0 个（原实现恒为左上角）。
	 * 无可站格返回-1。
	 */
	private int findDashCell( Char enemy ) {
		if (enemy == null || !enemy.isAlive()) return -1;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();

		//候选：与决斗家切比雪夫距离 1（相邻）与 2 的空闲可站格（原实现只收距离2，导致落地后几乎无法立即攻击）
		ArrayList<Integer> near = new ArrayList<>();  //距离1
		ArrayList<Integer> far  = new ArrayList<>();  //距离2
		int px = pos % w;
		int py = pos / w;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -2; dy <= 2; dy++) {
				int d = Math.max( Math.abs( dx ), Math.abs( dy ) );
				if (d < 1 || d > 2) continue;
				int nx = px + dx;
				int ny = py + dy;
				if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
				int c = ny * w + nx;
				if (!Dungeon.level.passable[c] || Actor.findChar( c ) != null) continue;
				(d == 1 ? near : far).add( c );
			}
		}
		if (near.isEmpty() && far.isEmpty()) return -1;

		//1) 破绽方向：优先破绽侧的相邻格，其次破绽方向外侧 2 格
		OpeningBuff ob = enemy.buff( OpeningBuff.class );
		if (ob != null) {
			for (int i = 0; i < 8; i++) {
				if (!ob.hasDir( i )) continue;
				int off = OpeningBuff.DIRV[i][0] + OpeningBuff.DIRV[i][1] * w;
				int cAdj = enemy.pos + off;
				if (near.contains( cAdj )) return cAdj;
				int cOut = enemy.pos + 2 * off;
				if (far.contains( cOut )) return cOut;
			}
		}

		//2) 绕后：目标远离决斗家一侧的相邻格（从决斗家视角绕到目标背面）
		int sx = Integer.signum( (enemy.pos % w) - px );
		int sy = Integer.signum( (enemy.pos / w) - py );
		if (sx != 0 || sy != 0) {
			int cBack = enemy.pos + sx + sy * w;
			if (near.contains( cBack )) return cBack;
		}

		//3) 兜底：与目标距离最近的候选（相邻格优先；并列随机）
		int bestDist = Integer.MAX_VALUE;
		ArrayList<Integer> best = new ArrayList<>();
		for (int c : near) {
			int d = Dungeon.level.distance( c, enemy.pos );
			if (d < bestDist) { bestDist = d; best.clear(); best.add( c ); }
			else if (d == bestDist) best.add( c );
		}
		//相邻格中若尚无紧贴目标的落点（距离1），再用距离2的候选补齐比较
		if (bestDist > 1) {
			for (int c : far) {
				int d = Dungeon.level.distance( c, enemy.pos );
				if (d < bestDist) { bestDist = d; best.clear(); best.add( c ); }
				else if (d == bestDist) best.add( c );
			}
		}
		return best.get( Random.Int( best.size() ) );
	}

	/**
	 * 格挡窗口内：近战/投掷伤害（src为攻击者Char）完全无效化，并全额反弹给攻击者。
	 * 魔法（法杖）、炸弹、火焰、电流等非Char伤害源一律不挡。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		if (blocking && dmg > 0 && src instanceof Char && src != this) {
			Char attacker = (Char) src;
			if (attacker.isAlive()) {
				attacker.damage( dmg, this );
			}
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT );
			return;  //原伤害完全无效化
		}
		super.damage( dmg, src );
	}

	//*************************** 持久化 ***************************

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle( bundle );
		bundle.put( BLOCK_COUNTDOWN, blockCountdown );
		bundle.put( BLOCKING, blocking );
		bundle.put( FREE_MOVE_NEXT, freeMoveNext );
		bundle.put( DASH_COOLDOWN, dashCooldown );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( BLOCK_COUNTDOWN )) {
			blockCountdown = bundle.getInt( BLOCK_COUNTDOWN );
		}
		if (bundle.contains( BLOCKING )) {
			blocking = bundle.getBoolean( BLOCKING );
		}
		if (bundle.contains( FREE_MOVE_NEXT )) {
			freeMoveNext = bundle.getBoolean( FREE_MOVE_NEXT );
		}
		if (bundle.contains( DASH_COOLDOWN )) {
			dashCooldown = bundle.getInt( DASH_COOLDOWN );
		}
	}

	/** 3范围内的敌方单位（可见hero+可见ALLY单位，与chooseEnemy候选语义一致） */
	private ArrayList<Char> enemiesWithin3() {
		ArrayList<Char> result = new ArrayList<>();
		if (fieldOfView[Dungeon.hero.pos] && Dungeon.hero.invisible <= 0
				&& Dungeon.hero.isAlive()
				&& Dungeon.level.distance( pos, Dungeon.hero.pos ) <= OPENING_RANGE) {
			result.add( Dungeon.hero );
		}
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment == Alignment.ALLY && mob != this && mob.isAlive()
					&& fieldOfView[mob.pos] && mob.invisible <= 0
					&& Dungeon.level.distance( pos, mob.pos ) <= OPENING_RANGE) {
				result.add( mob );
			}
		}
		return result;
	}

	//*************************** 击破：从破绽方向命中 ***************************

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		if (enemy.isAlive() && Dungeon.level.adjacent( pos, enemy.pos )) {
			OpeningBuff ob = enemy.buff( OpeningBuff.class );
			if (ob != null) {
				int dir = facingOpeningDir( enemy );
				if (dir >= 0) {
					//击破该方向破绽
					ob.breakDir( dir );

					//15%最大HP真实伤害（独立damage调用，白色飘字，无视护甲/抗性）
					int extra = Math.round( enemy.HT * BREAK_DAMAGE_PCT );
					if (extra > 0 && enemy.isAlive()) {
						enemy.trueDamageFloat = true;
						try {
							enemy.damage( extra, this );
						} finally {
							enemy.trueDamageFloat = false;
						}
					}

					//自身恢复：6回合×2HP
					Buff.affect( this, DuelistRegenBuff.class ).set( REGEN_TURNS );

					if (sprite != null) {
						sprite.showStatus( CharSprite.WARNING, "破绽击破" );
					}
				}
			}
		}
		return damage;
	}

	/** 判定自身正对敌人破绽侧的方向索引（需相邻），无则返回-1。 */
	private int facingOpeningDir( Char enemy ) {
		OpeningBuff ob = enemy.buff( OpeningBuff.class );
		if (ob == null) return -1;
		if (!Dungeon.level.adjacent( pos, enemy.pos )) return -1;

		Point mp = Dungeon.level.cellToPoint( pos );
		Point ep = Dungeon.level.cellToPoint( enemy.pos );
		int hx = mp.x - ep.x;
		int hy = mp.y - ep.y;
		for (int i = 0; i < 8; i++) {
			if (OpeningBuff.DIRV[i][0] == hx && OpeningBuff.DIRV[i][1] == hy) {
				return ob.hasDir( i ) ? i : -1;
			}
		}
		return -1;
	}

	//*************************** 行为：偏向移动破绽方向格 ***************************

	@Override
	protected boolean getCloser( int target ) {
		//目标有破绽且自身不在破绽格时，优先朝破绽方向格移动（便于从破绽侧命中）
		if (enemy != null && enemy.isAlive() && !Dungeon.level.adjacent( pos, enemy.pos )) {
			OpeningBuff ob = enemy.buff( OpeningBuff.class );
			if (ob != null) {
				for (int i = 0; i < 8; i++) {
					if (!ob.hasDir( i )) continue;
					int gapPos = enemy.pos + OpeningBuff.DIRV[i][0]
							+ OpeningBuff.DIRV[i][1] * Dungeon.level.width();
					if (gapPos != pos && gapPos >= 0 && gapPos < Dungeon.level.length()
							&& Dungeon.level.passable[gapPos]
							&& (Actor.findChar( gapPos ) == null || gapPos == target)) {
						if (super.getCloser( gapPos )) {
							return true;
						}
						//破绽格暂不可达 → 正常接近敌人
						break;
					}
				}
			}
		}
		return super.getCloser( target );
	}

	//技能介入：HUNTING状态下敌人在视野、技能就绪、3范围内恰好2个敌人且仍有【无破绽】敌人 → 施放洞察；
		//其次疾步突袭就绪且有2格落点 → 位移（优先破绽方向侧，落地贴敌则普攻）
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//沉默（2026-12-01）：沉默期间不放主动技能，只剩普攻/移动
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( JusticeDuelist.this );
			if (enemyInFOV && enemy != null && !silenced && skillReady()
					&& enemiesWithin3().size() == 2
					&& hasOpenFoe()) {
				return useSkill();
			}
			if (enemyInFOV && enemy != null && !silenced && dashReady()
					&& !Dungeon.level.adjacent( pos, enemy.pos )   //已贴身时直接攻击，不再疾步位移
					&& findDashCell( enemy ) != -1) {
				return useDash();
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//*************************** 文案 ***************************

	@Override
	protected String storyDescription() {
		return "正义小队的决斗家，一名以剑术自矜的刺客。"
				+ "她厌恶狂热信徒的野蛮做派，坚信唯有精准的剑刃才配得上制裁之名——"
				+ "在她眼中，救助天狗的那位不过是待宰的猎物，而她从不给猎物体面。\n\n"
				+ "她擅长洞察_破绽_：当两名敌人同时逼近时，她会揭露尚未被看穿的敌人的破绽侧，"
				+ "并趁势疾行逼近——随后从破绽方向命中，击破破绽将造成基于目标最大生命的真实伤害，"
				+ "并让她在余势中缓缓恢复。每隔几个回合她还会摆出_格挡_姿态，"
				+ "正面挡下近战与投掷的攻击并原数奉还——面对她的剑刃时，请改用魔法或元素。";
	}

	@Override
	public String name() {
		return "正义小队·决斗家";
	}

	//原版玩家决斗家职业造型（JusticeHeroSprite 基类）
	public static class JusticeDuelistSprite extends JusticeHeroSprite {

		public JusticeDuelistSprite() {
			super( Assets.Sprites.DUELIST );
		}
	}
}
