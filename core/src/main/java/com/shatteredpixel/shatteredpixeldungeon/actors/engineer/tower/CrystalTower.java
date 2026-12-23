/*
 * 虾哥地牢 · 机关师：破碎水晶塔（M5 T3「水晶塔」）。
 *
 * 攻击方式：每 2 回合一次——本回合锁定敌人，下回合对锁定格发射激光，
 *           1 秒内 5 段魔法伤害，合计为攻击值。
 * +2：单回合受到伤害不超过最大生命的 30%。
 * +3：命中后施加 3 回合冰冻（Frost）。
 * 淘金热 T4-2「联动攻击」：射程内另有水晶塔时，那座塔先对自身目标开火，伤害 +25%/35%/40%。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CrystalLaserFx;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalTowerSprite;
import com.watabou.utils.Bundle;

public class CrystalTower extends Tower {

	{
		spriteClass = CrystalTowerSprite.class;
	}

	/** 1 = 已锁定，下回合激光结算。 */
	private int chargeTurns = 0;
	private int lockedCell = -1;
	/** 联动攻击触发中，防止多座水晶互相连锁。 */
	private static boolean chaining = false;

	public CrystalTower(){
		initialize( TowerType.CRYSTAL, 1, 0 );
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.CRYSTAL, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.CRYSTAL, level );
	}

	@Override
	protected int towerHPFor( int lvl ){
		return Math.max( 1, Math.round( EngineerBalance.towerHP( TowerType.CRYSTAL, lvl )
				* EngineerBalance.crystalLinkMultiplier( Dungeon.hero ) ) );
	}

	@Override
	protected int rollDamage(){
		return Math.max( 1, Math.round( super.rollDamage()
				* EngineerBalance.crystalLinkMultiplier( Dungeon.hero ) ) );
	}

	@Override
	protected boolean doAttack( Char target ){
		fire( target, 1f );
		return true;
	}

	@Override
	protected boolean act(){
		if (chargeTurns > 0){
			chargeTurns = 0;
			Char target = lockedCell >= 0 ? Actor.findChar( lockedCell ) : null;
			if (target != null && target.isAlive() && target.alignment == Alignment.ENEMY){
				fire( target, 1f );
			}
			cooldown = Math.max( 0, intervalTurns() - 1 );
			spend( TICK );
			return true;
		}

		if (cooldown > 0){
			cooldown--;
			spend( TICK );
			return true;
		}

		Char target = findTarget();
		if (target == null){
			tickIdleRegen();
			spend( TICK );
			return true;
		}

		if (!chaining){
			chainOtherCrystals();
		}
		lockedCell = target.pos;
		chargeTurns = 1;
		if (sprite != null){
			sprite.zap( target.pos );
		}
		spend( TICK );
		return true;
	}

	/** 5 段魔法伤害；bonus 用于联动攻击的 +25%/35%/40%。 */
	private void fire( Char target, float bonus ){
		//激光演出：从水晶尖端射向目标（参考精灵保卫战破损水晶塔的激光口径）
		if (sprite != null && target.sprite != null && sprite.parent != null){
			sprite.zap( target.pos );
			if (sprite instanceof CrystalTowerSprite){
				sprite.parent.add( new CrystalLaserFx(
						((CrystalTowerSprite) sprite).laserTip(),
						target.sprite.destinationCenter(), 0.5f ) );
			}
		}

		int total = Math.max( 1, Math.round( rollDamage() * bonus ) );
		int base = total / 5;
		int rem = total - base * 5;
		for (int i = 0; i < 5; i++){
			int dmg = base + (i == 4 ? rem : 0);
			if (dmg > 0){
				target.damage( dmg, new EngineerTalentFuncs.CrystalLaser() );
			}
			if (!target.isAlive()){
				break;
			}
		}
		Hero hero = Dungeon.hero;
		if (target.isAlive() && hero != null
				&& hero.pointsInTalent( Talent.EN_CRYSTAL_TOWER ) >= 3){
			Buff.prolong( target, Frost.class, 3f );
		}
		EngineerTalentFuncs.markTarget( target );
	}

	/** 联动攻击：射程内另一座水晶塔先行开火（只触发最近的一座）。 */
	private void chainOtherCrystals(){
		Hero hero = Dungeon.hero;
		if (hero == null){
			return;
		}
		int link = hero.pointsInTalent( Talent.EN_GOLD_LINK );
		if (link <= 0){
			return;
		}
		float bonus = link >= 3 ? 1.40f : (link == 2 ? 1.35f : 1.25f);

		CrystalTower best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char c : Actor.chars()){
			if (c == this || !(c instanceof CrystalTower) || !c.isAlive()){
				continue;
			}
			int dist = Dungeon.level.distance( pos, c.pos );
			if (dist > rangeCells() || dist >= bestDist){
				continue;
			}
			best = (CrystalTower)c;
			bestDist = dist;
		}
		if (best == null){
			return;
		}
		Char target = best.findTarget();
		if (target != null){
			chaining = true;
			try {
				best.fire( target, bonus );
			} finally {
				chaining = false;
			}
		}
	}

	/** +2：单回合受到伤害不超过最大生命 30%。 */
	@Override
	public void damage( int dmg, Object src ){
		if (dmg > 0 && Dungeon.hero != null
				&& Dungeon.hero.pointsInTalent( Talent.EN_CRYSTAL_TOWER ) >= 2){
			dmg = Math.min( dmg, Math.max( 1, Math.round( HT * 0.3f ) ) );
		}
		super.damage( dmg, src );
	}

	// ==================== 存档 ====================

	private static final String CHARGE = "eng_crystal_charge";
	private static final String LOCKED = "eng_crystal_locked";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CHARGE, chargeTurns );
		bundle.put( LOCKED, lockedCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		chargeTurns = bundle.getInt( CHARGE );
		lockedCell = bundle.getInt( LOCKED );
	}
}
