/*
 * 虾哥地牢：德莱文附魔的绿色标记（地块视觉，持续 2 回合）。
 *
 * - 斧类投掷物命中敌人时，在英雄附近 1 格随机可通行空地生成（上限 3 格，同格续期重置时长）；
 * - 英雄走到标记格上：
 *   1. 优先收回卡在敌人身上（PinCushion）的斧类投掷物；
 *   2. 否则背包中德莱文附魔的斧类投掷物自动对最近的可攻击敌人再掷一把（不消耗回合）；
 * - 脱战（视野内无敌对单位）时所有标记直接消失；
 * - 标记随存档持久化（Blob 自带 cur 数组序列化），读档后正常恢复。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.watabou.noosa.particles.PixelParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Draven;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrownAxeFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DravenMark extends Blob {

	//标记持续回合数（seed 2，每回合衰减 1，两回合后消失）
	private static final int MARK_LIFETIME = 2;
	//同时存在的标记上限（防止地面全绿）
	private static final int MAX_MARKS = 3;

	//踩标记触发的免费投掷标记（castDelay 中即时消费，不进存档）
	private static boolean pendingFreeThrow = false;

	@Override
	protected void evolve() {
		//标记自然衰减：每回合 -1（不扩散、不累积）
		int cell;
		for (int i = area.left; i < area.right; i++) {
			for (int j = area.top; j < area.bottom; j++) {
				cell = i + j * Dungeon.level.width();
				if (cur[cell] > 0) {
					cur[cell]--;
					volume += cur[cell];
					off[cell] = cur[cell];
				} else {
					off[cell] = 0;
				}
			}
		}

		//脱战：视野内无敌对单位 → 所有标记直接消失
		if (Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.hero.visibleEnemies() == 0){
			fullyClear();
		}
	}

	/**
	 * 命中敌人时在英雄附近 1 格随机可通行空地生成绿色标记。
	 * 上限 3 格；同格重复生成时重置为满时长（不叠加）。
	 */
	public static void spawnNear( Hero hero ){
		if (hero == null || !hero.isAlive() || Dungeon.level == null){
			return;
		}

		//候选：英雄相邻 8 格中可通行、无单位的地块
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int k : PathFinder.NEIGHBOURS8){
			int c = hero.pos + k;
			if (c >= 0 && c < Dungeon.level.length()
					&& Dungeon.level.passable[c] && Actor.findChar( c ) == null){
				candidates.add( c );
			}
		}
		if (candidates.isEmpty()){
			return;
		}
		int cell = Random.element( candidates );

		DravenMark mark = (DravenMark) Dungeon.level.blobs.get( DravenMark.class );
		int existing = 0;
		boolean sameCell = false;
		if (mark != null && mark.cur != null){
			for (int c = 0; c < mark.cur.length; c++){
				if (mark.cur[c] > 0){
					existing++;
					if (c == cell){
						sameCell = true;
					}
				}
			}
		}
		//达到上限且不是同格续期 → 不再生成
		if (existing >= MAX_MARKS && !sameCell){
			return;
		}

		if (mark == null){
			mark = new DravenMark();
			mark.seed( Dungeon.level, cell, MARK_LIFETIME );
			GameScene.add( mark );
		} else {
			if (sameCell){
				//同格续期：重置为满时长
				mark.volume -= mark.cur[cell];
				mark.cur[cell] = 0;
			}
			mark.seed( Dungeon.level, cell, MARK_LIFETIME );
		}
	}

	/** 英雄移动一格后检查是否踩中标记（Hero.move 末尾调用）。 */
	public static void onHeroStep( Hero hero ){
		if (hero == null || !hero.isAlive() || Dungeon.level == null){
			return;
		}
		DravenMark mark = (DravenMark) Dungeon.level.blobs.get( DravenMark.class );
		if (mark == null || mark.volume == 0 || mark.cur == null){
			return;
		}
		if (hero.pos < 0 || hero.pos >= mark.cur.length || mark.cur[hero.pos] <= 0){
			return;
		}

		//1. 优先收回卡在敌人身上的斧类投掷物
		for (Char ch : Actor.chars()){
			if (!(ch instanceof Mob) || !ch.isAlive()){
				continue;
			}
			PinCushion p = ch.buff( PinCushion.class );
			if (p == null){
				continue;
			}
			for (MissileWeapon stuck : p.getStuckItems()){
				if (ThrownAxeFuncs.isAxeThrown( stuck )){
					Item taken = p.grabOne( stuck );
					if (taken != null && taken.collect()){
						GLog.i( Messages.get( DravenMark.class, "retrieve" ) );
					}
					mark.clearCell( hero.pos );
					return;
				}
			}
		}

		//2. 背包中的德莱文斧 → 自动对最近的可攻击敌人再投（不消耗回合）
		//（投掷放在独立 Buff 中执行，避免在移动事务中直接 cast 打乱回合队列；
		//  Buff 在英雄下一次 act 时立即执行，同回合内投掷不额外消耗回合）
		Char target = nearestAttackableEnemy( hero );
		if (target != null && hasDravenAxe( hero )){
			Buff.append( hero, AutoThrow.class );
		}
		mark.clearCell( hero.pos );
	}

	/** 踩标记触发的自动再投（踩格同帧执行，投掷本身不消耗回合）。 */
	public static class AutoThrow extends Buff {

		{
			actPriority = VFX_PRIO;
		}

		@Override
		public boolean act() {
			detach();
			Hero hero = (Hero) target;
			if (hero == null || !hero.isAlive()){
				return true;
			}
			MissileWeapon axe = findDravenAxe( hero );
			Char enemy = nearestAttackableEnemy( hero );
			if (axe != null && enemy != null){
				//免费投掷标记：castDelay 中即时消费并返回 0 回合
				pendingFreeThrow = true;
				axe.cast( hero, enemy.pos );
			}
			return true;
		}
	}

	/** castDelay 中即时消费：踩标记自动再投不消耗回合。 */
	public static boolean consumeFreeThrow(){
		if (pendingFreeThrow){
			pendingFreeThrow = false;
			return true;
		}
		return false;
	}

	/** 背包中第一把德莱文附魔的斧类投掷物（没有则返回 null）。 */
	private static MissileWeapon findDravenAxe( Hero hero ){
		for (Item it : hero.belongings){
			if (it instanceof MissileWeapon
					&& ThrownAxeFuncs.isAxeThrown( it )
					&& ((MissileWeapon) it).hasEnchant( Draven.class, hero )){
				return (MissileWeapon) it;
			}
		}
		return null;
	}

	private static boolean hasDravenAxe( Hero hero ){
		return findDravenAxe( hero ) != null;
	}

	/** 最近的可攻击敌人：视野内 ENEMY 阵营活体（跳过未发现的被动单位）。 */
	private static Char nearestAttackableEnemy( Hero hero ){
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive()){
				continue;
			}
			if (ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			if (hero.fieldOfView == null || !hero.fieldOfView[ch.pos]){
				continue;
			}
			//未发现的被动单位（如事件NPC）不作为自动投掷目标
			if (ch instanceof Mob){
				Mob m = (Mob) ch;
				if (m.state == m.PASSIVE
						&& !(Dungeon.level.mapped[ch.pos] || Dungeon.level.visited[ch.pos])){
					continue;
				}
			}
			int d = Dungeon.level.distance( hero.pos, ch.pos );
			if (d < bestDist){
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	private void clearCell( int cell ){
		if (cur != null && cell >= 0 && cell < cur.length && cur[cell] > 0){
			volume -= cur[cell];
			cur[cell] = 0;
		}
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( DravenMarkParticle.FACTORY, 0.4f );
	}

	@Override
	public String tileDesc() {
		return Messages.get( DravenMark.class, "desc" );
	}

	//绿色标记粒子（地块高亮）
	public static class DravenMarkParticle extends PixelParticle {

		public static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit( Emitter emitter, int index, float x, float y ) {
				((DravenMarkParticle) emitter.recycle( DravenMarkParticle.class )).reset( x, y );
			}
			@Override
			public boolean lightMode() {
				return false;
			}
		};

		public DravenMarkParticle() {
			super();
			color( 0x44DD44 );
			lifespan = 0.8f;
		}

		public void reset( float x, float y ) {
			revive();
			this.x = x;
			this.y = y;
			left = lifespan;
			size( 2 );
		}

		@Override
		public void update() {
			super.update();
			//淡入淡出的绿色光点
			float p = left / lifespan;
			am = p < 0.5f ? p : 1 - p;
		}
	}
}
