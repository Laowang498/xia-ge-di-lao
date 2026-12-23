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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SkeletonEmpowerBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 天狗剧情：正义小队·亡灵术士。
 * HP70/攻1~8/防1~4/命中20/闪避10/射程8魔法飞弹（MagicMissile视觉+魔法伤害）。
 * 被动：飞弹命中附加随机1~8层诅咒×8回合（复用Curse，BOSS走伤害路径）；召唤的骷髅命中敌人
 * 也附加1层诅咒×8回合。
 * 技能1：存活骷髅<2→召唤至2只；否则全部骷髅+10HP并强化（下次攻击最低+2）；冷却60/初始2。
 * 技能2（鸦群）：每12回合提示，下回合行动改为释放鸦群——全场敌人失明2回合+虚弱2回合。
 * 行为：敌人贴脸（≤1格）时保持距离，行动改为远离敌人。
 */
public class JusticeNecromancer extends JusticeSquadMob {

	private static final float TIME_TO_ZAP = 1f;
	private static final int ZAP_RANGE = 8;

	/** 鸦群技能周期：每12回合一次 */
	private static final int CROW_PERIOD = 12;
	/** 距下次鸦群的剩余回合 */
	private int crowCountdown = CROW_PERIOD;
	/** 已达周期、下回合行动改为释放鸦群 */
	private boolean crowPending = false;

	private static final String CROW_COUNTDOWN = "crow_countdown";
	private static final String CROW_PENDING = "crow_pending";

	{
		spriteClass = JusticeNecromancerSprite.class;  //原版玩家亡灵术士职业造型

		HP = HT = 70;
		defenseSkill = 10;  //闪避

		skillCooldown = 2;  //初始冷却
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 8 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;  //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(1, 4);  //防御
	}

	//*************************** 远程魔法飞弹（Warlock模式） ***************************

	@Override
	protected boolean canAttack( Char enemy ) {
		return super.canAttack( enemy )
				|| (Dungeon.level.distance(pos, enemy.pos) <= ZAP_RANGE
					&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos);
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {

			return super.doAttack( enemy );

		} else {

			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}

	protected void zap() {
		spend( TIME_TO_ZAP );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (hit( this, enemy, true )) {

			int dmg = Random.NormalIntRange( 1, 8 );
			enemy.damage( dmg, new Warlock.DarkBolt() );  //魔法伤害源（AntiMagic.RESISTS已收录）

			//被动：命中附加随机1~8层诅咒×8回合
			if (enemy.isAlive()) {
				Curse curse = Buff.affect( enemy, Curse.class );
				curse.curse( Random.Int( 1, 9 ), 8f );
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog_necroKill();
			}
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
		}
	}

	private void GLog_necroKill() {
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.n(
				"你被正义小队的亡灵术士杀死了……" );
	}

	public void onZapComplete() {
		zap();
		next();
	}

	//*************************** 技能：召唤/强化骷髅 ***************************

	@Override
	protected int skillMaxCooldown() {
		return 60;
	}

	@Override
	protected void doSkill() {
		ArrayList<StorySkeleton> skeletons = liveSkeletons();

		if (skeletons.size() < 2) {
			//召唤至2只
			int toSummon = 2 - skeletons.size();
			for (int i = 0; i < toSummon; i++) {
				int cell = findSummonCell();
				if (cell == -1) break;

				StorySkeleton sk = new StorySkeleton();
				sk.pos = cell;
				GameScene.add( sk );
				Dungeon.level.occupyCell( sk );

				if (sk.sprite != null) {
					sk.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
				}
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.BONES );
			}
			sprite.showStatus( CharSprite.WARNING, "亡灵召唤" );
		} else {
			//全部骷髅+10HP并强化（下次攻击最低+2）
			for (StorySkeleton sk : skeletons) {
				sk.HP = Math.min( sk.HT, sk.HP + 10 );
				if (sk.sprite != null) {
					sk.sprite.showStatus( CharSprite.POSITIVE, "+10" );
					sk.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
				}
				Buff.affect( sk, SkeletonEmpowerBuff.class, 30f );
			}
			sprite.showStatus( CharSprite.WARNING, "暗影强化" );
		}
		sprite.operate( pos );
	}

	private ArrayList<StorySkeleton> liveSkeletons() {
		ArrayList<StorySkeleton> result = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof StorySkeleton && m.isAlive()) {
				result.add( (StorySkeleton) m );
			}
		}
		return result;
	}

	private int findSummonCell() {
		for (int c : PathFinder.NEIGHBOURS8) {
			int cell = pos + c;
			if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null) {
				return cell;
			}
		}
		return -1;
	}

	//*************************** 技能2：鸦群 ***************************

	/** 回合推进：递减鸦群冷却；倒计时到0 → 提示回合（占整回合），下回合行动改为释放 */
	@Override
	protected boolean act() {
		if (!crowPending && --crowCountdown <= 0) {
			crowPending = true;
			crowCountdown = CROW_PERIOD;
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING, "鸦群将至！" );
				sprite.operate( pos );
			}
			Sample.INSTANCE.play( Assets.Sounds.ALERT );
			spend( TICK );
			return true;
		}
		return super.act();  //基类递减skill1冷却
	}

	/** 释放鸦群（下次行动触发）：占整回合 */
	protected boolean useCrow() {
		doCrow();
		crowPending = false;
		spend( TICK );
		return true;
	}

	/** 鸦群本体：全场敌人（hero 及所有 ALLY 单位）失明2回合+虚弱2回合，乌鸦音效 */
	protected void doCrow() {
		ArrayList<Char> foes = new ArrayList<>();
		if (Dungeon.hero.isAlive()) {
			foes.add( Dungeon.hero );
		}
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Alignment.ALLY && m.isAlive()) {
				foes.add( m );
			}
		}

		for (Char f : foes) {
			Buff.affect( f, Blindness.class, 2f );
			Buff.affect( f, Weakness.class, 2f );
			if (f.sprite != null) {
				f.sprite.emitter().start( ShadowParticle.CURSE, 0.3f, 3 );
			}
		}

		if (Dungeon.level.heroFOV[pos] && !foes.isEmpty()) {
			GLog.w( "亡灵术士唤起了乌黑的鸦群！" );
		}
		Sample.INSTANCE.play( Assets.Sounds.RAVEN );
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "鸦群降临" );
			sprite.operate( pos );
		}
	}

	//技能介入：敌人靠近2格先远离；鸦群待释放优先；否则召唤技能；均无则正常行动
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV && tryFleeNearEnemy()) {
				return true;
			}
			if (crowPending) {
				return useCrow();
			}
			if (enemyInFOV && enemy != null && skillReady()) {
				return useSkill();
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//*************************** 持久化 ***************************

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CROW_COUNTDOWN, crowCountdown );
		bundle.put( CROW_PENDING, crowPending );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( CROW_COUNTDOWN )) {
			crowCountdown = bundle.getInt( CROW_COUNTDOWN );
		}
		if (bundle.contains( CROW_PENDING )) {
			crowPending = bundle.getBoolean( CROW_PENDING );
		}
	}

	@Override
	protected String storyDescription() {
		return "正义小队的亡灵术士，操纵亡骨与幽影的阴谋家。"
				+ "他视生命为可以随意挥霍的柴薪，而那救助了天狗的家伙，"
				+ "不过是这场闹剧中迟早失温的一具躯壳。\n\n"
				+ "他的暗影飞弹会附加_诅咒_，并会召唤_骷髅_护卫；"
				+ "每隔一段时间，他还会唤来铺天盖地的_鸦群_，"
				+ "让全场敌人陷入失明与虚弱。若他有意与你拉开距离，"
				+ "多半是在为下一次黑魔法腾出时间。";
	}

	@Override
	public String name() {
		return "正义小队·亡灵术士";
	}

	//原版玩家亡灵术士职业造型 + 暗影魔法飞弹弹道（JusticeHeroSprite 基类）
	public static class JusticeNecromancerSprite extends com.shatteredpixel.shatteredpixeldungeon.sprites.JusticeHeroSprite {

		public JusticeNecromancerSprite() {
			super( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.NECROMANCER );
		}

		@Override
		public void zap( int cell ) {
			super.zap( cell );  //CharSprite.zap：转向+播放zap动画

			MagicMissile.boltFromChar( parent,
					MagicMissile.SHADOW,
					this,
					cell,
					new Callback() {
						@Override
						public void call() {
							((JusticeNecromancer) ch).onZapComplete();
						}
					} );
			Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ZAP );
		}

		@Override
		public void onComplete( com.watabou.noosa.MovieClip.Animation anim ) {
			if (anim == zap) {
				idle();
			}
			super.onComplete( anim );
		}
	}
}
