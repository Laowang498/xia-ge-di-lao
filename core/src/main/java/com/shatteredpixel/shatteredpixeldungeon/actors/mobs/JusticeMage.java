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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 天狗剧情：正义小队·法师。
 * HP70/攻1~8/防1~5/命中16/闪避9/射程8魔法飞弹（MagicMissile视觉+魔法伤害）。
 * 技能（奥术标记·地块标记）：标记最近敌人周围3×3地块（落石碎石警示粒子+圈内敌人头顶"!"），
 * 非 BUFF；下回合法师行动时结算——对结算瞬间仍在标记地块内的敌方单位各10点魔法伤害。
 * 走位可躲、后进圈者也受击；释放者自身免疫（只伤 hero 与 ALLY 阵营）。冷却6/初始2。
 */
public class JusticeMage extends JusticeSquadMob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	private static final float TIME_TO_ZAP = 1f;
	private static final int ZAP_RANGE = 8;

	/** 奥术标记伤害 */
	private static final int MARK_DAMAGE = 10;

	/** 已标记的3×3地块集合（待下回合结算） */
	private final HashSet<Integer> markCells = new HashSet<>();
	/** 地块标记已放置、下回合行动时结算 */
	private boolean markPending = false;

	private static final String MARK_CELLS = "mark_cells";
	private static final String MARK_PENDING = "mark_pending";

	{
		spriteClass = JusticeMageSprite.class;  //原版玩家法师职业造型

		HP = HT = 70;
		defenseSkill = 9;  //闪避

		skillCooldown = 2;  //初始冷却
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 8 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 16;  //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 1, 5 );  //防御
	}

	//*************************** 远程魔法飞弹（Warlock模式） ***************************

	@Override
	protected boolean canAttack( Char enemy ) {
		return super.canAttack( enemy )
				|| (Dungeon.level.distance( pos, enemy.pos ) <= ZAP_RANGE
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

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( "你被正义小队的法师杀死了……" );
			}
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
		}
	}

	public void onZapComplete() {
		zap();
		next();
	}

	//*************************** 技能：奥术标记（地块标记，非BUFF） ***************************

	@Override
	protected int skillMaxCooldown() {
		return 6;
	}

	@Override
	protected void doSkill() {
		Char markTarget = enemy;
		if (markTarget == null || !markTarget.isAlive()) return;

		//快照目标周围3×3格集合（走位可躲：结算时刻按当前站位判定；后进圈者也受击）
		markCells.clear();
		int width = Dungeon.level.width();
		int cx = markTarget.pos % width;
		int cy = markTarget.pos / width;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				int nx = cx + dx;
				int ny = cy + dy;
				if (nx >= 0 && nx < width && ny >= 0 && ny < Dungeon.level.height()) {
					markCells.add( ny * width + nx );
				}
			}
		}
		markPending = true;

		//地块预警：每格落石碎石警示粒子（与战士英勇之跃落点预告同款地块标记逻辑）
		for (int c : markCells) {
			CellEmitter.center( c ).burst( Speck.factory( Speck.ROCK ), 2 );
		}

		//施放瞬间：圈内敌方单位头顶感叹号
		if (Dungeon.hero.isAlive() && markCells.contains( Dungeon.hero.pos )
				&& Dungeon.hero.sprite != null) {
			Dungeon.hero.sprite.showStatus( CharSprite.WARNING, "!" );
		}
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Alignment.ALLY && m.isAlive() && markCells.contains( m.pos )
					&& m.sprite != null) {
				m.sprite.showStatus( CharSprite.WARNING, "!" );
			}
		}

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "奥术标记" );
			sprite.operate( pos );
		}
		Sample.INSTANCE.play( Assets.Sounds.ALERT );
	}

	/** 结算标记地块：对结算瞬间仍在圈内的敌方单位（hero+ALLY）各10点魔法伤害；释放者（ENEMY）天然免疫 */
	protected boolean detonateMark() {
		markPending = false;

		ArrayList<Char> victims = new ArrayList<>();
		if (Dungeon.hero.isAlive() && markCells.contains( Dungeon.hero.pos )) {
			victims.add( Dungeon.hero );
		}
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Alignment.ALLY && m.isAlive() && markCells.contains( m.pos )) {
				victims.add( m );
			}
		}
		for (Char c : victims) {
			c.damage( MARK_DAMAGE, new Warlock.DarkBolt() );  //魔法伤害源（AntiMagic.RESISTS已收录）
			if (c.sprite != null) {
				c.sprite.centerEmitter().burst( Speck.factory( Speck.DUST ), 4 );
			}
		}

		//地块爆散特效与音效（落石碎石）
		for (int cell : markCells) {
			CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 2 );
		}
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		markCells.clear();

		spend( TICK );
		return true;
	}

	@Override
	public void interruptChargingSkill() {
		//沉默瞬间：作废已放置、尚未结算的奥术标记地块（冷却值保留，不返还）
		markPending = false;
		markCells.clear();
	}

	//技能介入：标记结算最优先（下回合行动必爆）→ 敌人靠近2格先远离 → 无标记则施放新标记
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//沉默（2026-12-01）：奥术标记属于主动技能；沉默期间不施放、已标记的预警地块结算作废
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( JusticeMage.this );
			if (markPending && !markCells.isEmpty() && !silenced) {
				return detonateMark();
			}
			if (enemyInFOV && tryFleeNearEnemy()) {
				return true;
			}
			if (enemyInFOV && enemy != null && !silenced && skillReady()) {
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
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		int[] arr = new int[markCells.size()];
		int i = 0;
		for (int c : markCells) {
			arr[i++] = c;
		}
		bundle.put( MARK_CELLS, arr );
		bundle.put( MARK_PENDING, markPending );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		markCells.clear();
		if (bundle.contains( MARK_CELLS )) {
			for (int c : bundle.getIntArray( MARK_CELLS )) {
				markCells.add( c );
			}
		}
		if (bundle.contains( MARK_PENDING )) {
			markPending = bundle.getBoolean( MARK_PENDING );
		}
	}

	//*************************** 文案 ***************************

	@Override
	protected String storyDescription() {
		return "正义小队的法师，远程法术的行家。"
				+ "他居高临下地俯视着狂热信徒与那个救助天狗的家伙，"
				+ "在他看来这不过是又一场需要清理的闹剧——而他只需吟唱一段咒文，"
				+ "闹剧的参与者就会被奥术之力碾碎。\n\n"
				+ "他擅长_奥术标记_：标记最近敌人周围的3×3区域，"
				+ "圈内者会被头顶的感叹号警告，一回合后标记区域将爆发魔法伤害。"
				+ "看到感叹号时，立刻离开那片区域——但小心，届时仍在圈内的人都逃不掉。";
	}

	@Override
	public String name() {
		return "正义小队·法师";
	}

	//原版玩家法师职业造型 + 暗影魔法飞弹弹道（JusticeHeroSprite 基类）
	//注意：不继承WarlockSprite——其zap内回调cast到Warlock，对子类实例会运行时崩溃；
	//改为继承JusticeHeroSprite并自行触发弹道
	public static class JusticeMageSprite extends com.shatteredpixel.shatteredpixeldungeon.sprites.JusticeHeroSprite {

		public JusticeMageSprite() {
			super( Assets.Sprites.MAGE );
		}

		@Override
		public void zap( int cell ) {
			super.zap( cell );  //CharSprite.zap：转向+播放zap动画，无cast炸弹

			MagicMissile.boltFromChar( parent,
					MagicMissile.SHADOW,
					this,
					cell,
					new Callback() {
						@Override
						public void call() {
							((JusticeMage) ch).onZapComplete();
						}
					} );
			Sample.INSTANCE.play( Assets.Sounds.ZAP );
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
