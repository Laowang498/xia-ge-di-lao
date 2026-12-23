/*
 * 围攻事件友方单位：精灵首领（特殊的精灵弓箭手）。
 * 属性（用户设定，2026-09-27 调整）：血量180、远程攻击3~22/命中25/射程4、近战3~12/命中18、防御0~7、闪避15。
 * 特性：每 3 次攻击后，下次攻击对至多 3 个不同目标各射一箭，每箭造成 50% 的真实伤害
 *      （真实伤害 = 走 trueDamageFloat 通道：无视防御/格挡、飘白字；仍需正常命中判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfLeaderSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Comparator;

public class ElfLeader extends SiegeAllyMob {

	{
		spriteClass = ElfLeaderSprite.class;

		HP = HT = 180;

		meleeDmgMin = 3;  meleeDmgMax = 12;  meleeAcc = 18;
		rangedDmgMin = 3; rangedDmgMax = 22; rangedAcc = 25;
	}

	/** 攻击计数：每 3 次普通攻击后，下一次攻击改为多目标箭 */
	private int attackCounter = 0;

	@Override
	protected int rangedRange() {
		return 4;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 15;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 7 );
	}

	//*************************** 攻击（含多目标箭特性） ***************************

	@Override
	protected boolean doAttack( Char enemy ) {
		//满 3 次且可以远程射击时，下一次攻击改为多目标箭
		if (attackCounter >= 3 && isRanged() && !Dungeon.level.adjacent( pos, enemy.pos )) {
			ArrayList<Char> targets = collectMultiTargets();
			if (!targets.isEmpty()) {
				attackCounter = 0;
				return doMultiShot( targets );
			}
		}
		attackCounter++;
		return super.doAttack( enemy );
	}

	/** 收集多箭目标：射程内、可见、弹道无阻挡的敌人，按距离排序取至多 3 个 */
	private ArrayList<Char> collectMultiTargets() {
		ArrayList<Char> targets = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Alignment.ENEMY && m.isAlive() && m != this
					&& m.invisible <= 0 && fieldOfView[m.pos]
					&& Dungeon.level.distance( pos, m.pos ) <= rangedRange()
					//与 canAttack 同款：仅被墙阻挡，角色不阻挡（弹道穿友军）
					&& new Ballistica( pos, m.pos,
							Ballistica.STOP_TARGET | Ballistica.STOP_SOLID ).collisionPos == m.pos) {
				targets.add( m );
			}
		}
		targets.sort( Comparator.comparingInt( t -> Dungeon.level.distance( pos, t.pos ) ) );
		while (targets.size() > 3) {
			targets.remove( targets.size() - 1 );
		}
		return targets;
	}

	/** 多目标箭：对每个目标发射一支箭，每箭 50% 伤害且为真实伤害 */
	private boolean doMultiShot( final ArrayList<Char> targets ) {
		rangedAttack = true;
		spend( attackDelay() );

		final int[] pending = { 0 };
		for (Char t : targets) {
			if (sprite != null && (sprite.visible || t.sprite.visible)) {
				pending[0]++;
				final Char target = t;
				try {
					((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
							.reset( sprite, target.pos, new SiegeArrow(), new Callback() {
								@Override
								public void call() {
									multiShotResolve( target );
									pending[0]--;
									if (pending[0] <= 0) {
										next();
									}
								}
							} );
				} catch (Throwable e) {
					Game.reportException( e );
					multiShotResolve( target );
					pending[0]--;
				}
			} else {
				multiShotResolve( t );
			}
		}

		if (pending[0] <= 0) {
			//全部目标无可见精灵：同步结算完成
			return true;
		}
		if (sprite != null) {
			sprite.zap( targets.get( 0 ).pos );
		}
		return false;
	}

	private void multiShotResolve( Char target ) {
		if (target == null || !target.isAlive() || !Dungeon.level.mobs.contains( target )) {
			return;
		}
		if (hit( this, target, false )) {
			int dmg = Math.max( 1, Math.round( damageRoll() * 0.5f ) );
			target.trueDamageFloat = true;
			try {
				target.damage( dmg, this );
			} finally {
				target.trueDamageFloat = false;
			}
		} else if (target.sprite != null) {
			target.sprite.showStatus( CharSprite.NEUTRAL, target.defenseVerb() );
		}
	}

	//*************************** 持久化 ***************************

	private static final String ATTACK_COUNTER = "attack_counter";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATTACK_COUNTER, attackCounter );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( ATTACK_COUNTER )) {
			attackCounter = bundle.getInt( ATTACK_COUNTER );
		}
	}
}