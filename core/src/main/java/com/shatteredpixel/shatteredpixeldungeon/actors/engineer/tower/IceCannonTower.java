/*
 * 虾哥地牢 · 机关师：冰炮塔（M5 T3「冰炮塔」）。
 *
 * 攻击方式：先锁定敌人（锁定后敌人离开射程也不中止，隐身除外），下回合冰炮落下，
 *           对落点及周围 1 格内所有敌人造成爆炸伤害。抛掷攻击，无视障碍物/单位阻挡。
 *           演出参考精灵保卫战冰炮塔：冰锥升空 → 落点坠落 → 冰爆。
 * 2026-11-24 用户口径：伤害改为物理 15~25 起，随等级递增（L1 15~25 / L2 20~35 / L3 25~45）。
 * +2：爆炸额外施加 5 回合冻伤；已有 5 回合以上冻伤者改为 2 回合冰冻。
 * +3：攻击力 +20%。
 * 淘金热 T4-3「超级炮弹」：+1 冰冻目标承受真实伤害；+2 血量翻倍；
 *            +3 每 3 次攻击命中必定冰冻 1 回合；+4 爆炸范围 +1、溅射伤害 -20%。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.IceCannonFx;
import com.shatteredpixel.shatteredpixeldungeon.sprites.IceCannonTowerSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class IceCannonTower extends Tower {

	{
		spriteClass = IceCannonTowerSprite.class;
	}

	/** 溅射伤害占主目标伤害的比例（T4-3 +4 降为 40%）。 */
	private static final float SPLASH_RATIO = 0.5f;

	/** 1 = 已锁定，下回合落弹。 */
	private int chargeTurns = 0;
	private int lockedCell = -1;
	/** 锁定的目标本体：落弹时追踪其实时位置（参考精灵保卫战口径，避免炮弹落在敌人身后）。 */
	private transient Char lockedEnemy = null;
	/** 超级炮弹 +3：累计攻击次数。 */
	private int attackCount = 0;

	public IceCannonTower(){
		initialize( TowerType.ICE, 1, 0 );
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.ICE, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.ICE, level );
	}

	@Override
	protected boolean ignoresWalls(){
		return true;
	}

	/** 超级炮弹 +2：血量翻倍。 */
	@Override
	protected int towerHPFor( int lvl ){
		int hp = EngineerBalance.towerHP( TowerType.ICE, lvl );
		if (shellLevel() >= 2){
			hp *= 2;
		}
		return hp;
	}

	@Override
	protected boolean doAttack( Char target ){
		explode( target.pos, 1f );
		return true;
	}

	@Override
	protected boolean act(){
		if (chargeTurns > 0){
			chargeTurns = 0;
			Char target = lockedCell >= 0 ? Actor.findChar( lockedCell ) : null;
			//隐身解除锁定；其他情况即使目标死亡/离开也照落点爆炸
			if (target != null && target.invisible > 0){
				lockedEnemy = null;
				cooldown = Math.max( 0, intervalTurns() - 1 );
				spend( TICK );
				return true;
			}
			//2026-11-24 修复落点错误：参考精灵保卫战，标记跟随锁定目标实时位置，
			//炮弹落在目标当前位置（目标已死/丢失时回退到锁定格），不再冻结在锁定瞬间的格子
			if (lockedEnemy != null && lockedEnemy.isAlive() && lockedEnemy.invisible == 0){
				lockedCell = lockedEnemy.pos;
			} else {
				lockedEnemy = null;
			}
			explode( lockedCell, 1f );
			lockedEnemy = null;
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

		lockedCell = target.pos;
		lockedEnemy = target;
		chargeTurns = 1;
		spend( TICK );
		return true;
	}

	private int shellLevel(){
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent( Talent.EN_GOLD_SHELL );
	}

	private int iceTalentLevel(){
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent( Talent.EN_ICE_CANNON );
	}

	/**
	 * 落点爆炸：主目标满伤，范围内其他敌人按比例溅射。
	 * 演出：冰锥升空→坠落→冰爆（参考精灵保卫战），炮弹落地瞬间才结算伤害；
	 * 无 sprite 环境（无头自测）退回即时结算，保证逻辑可测。
	 */
	private void explode( int cell, float ignored ){
		if (cell < 0){
			return;
		}
		if (sprite != null && sprite.parent != null){
			sprite.zap( cell );
			PointF top = sprite.center();
			//height() 已含缩放，不再乘 scale（原双重缩放导致炮口起点几乎在塔中心）
			top.y -= sprite.height() * 0.35f;
			final int landCell = cell;
			sprite.parent.add( new IceCannonFx( top,
					DungeonTilemap.tileCenterToWorld( cell ),
					new Callback(){
						@Override
						public void call(){
							settleExplode( landCell );
						}
					} ) );
		} else {
			settleExplode( cell );
		}
	}

	/** 落点伤害结算：主目标满伤，范围内其他敌人按比例溅射。 */
	private void settleExplode( int cell ){
		if (cell < 0){
			return;
		}
		int shell = shellLevel();
		int radius = 1 + (shell >= 4 ? 1 : 0);
		float splashRatio = shell >= 4 ? SPLASH_RATIO - 0.2f : SPLASH_RATIO;

		int mainDamage = rollDamage();
		if (iceTalentLevel() >= 3){
			mainDamage = Math.max( 1, Math.round( mainDamage * 1.2f ) );
		}

		boolean freezeThisShot = shell >= 3 && ++attackCount % 3 == 0;
		Char primary = Actor.findChar( cell );

		for (Char c : Actor.chars()){
			if (!c.isAlive() || c.alignment != Alignment.ENEMY){
				continue;
			}
			if (Dungeon.level.distance( cell, c.pos ) > radius){
				continue;
			}
			int dmg = c == primary ? mainDamage : Math.max( 1, Math.round( mainDamage * splashRatio ) );
			boolean frozen = c.buff( Frost.class ) != null;
			boolean trueDamage = shell >= 1 && frozen;
			if (trueDamage){
				c.trueDamageFloat = true;
			}
			try {
				//2026-11-24 口径：冰炮伤害为物理伤害（塔本体作为伤害源，吃护甲减免）
				c.damage( dmg, this );
			} finally {
				if (trueDamage){
					c.trueDamageFloat = false;
				}
			}
			if (c.isAlive()){
				applyCold( c, freezeThisShot );
			}
			EngineerTalentFuncs.markTarget( c );
		}
	}

	/** T3 +2 冻伤/冰冻，以及超级炮弹 +3 的必定冰冻 1 回合。 */
	private void applyCold( Char target, boolean freezeThisShot ){
		if (freezeThisShot){
			Buff.prolong( target, Frost.class, 1f );
		}
		if (iceTalentLevel() >= 2){
			Chill chill = target.buff( Chill.class );
			if (chill != null && chill.cooldown() >= 5f){
				Buff.prolong( target, Frost.class, 2f );
			} else {
				Buff.prolong( target, Chill.class, 5f );
			}
		}
	}

	// ==================== 存档 ====================

	private static final String CHARGE = "eng_ice_charge";
	private static final String LOCKED = "eng_ice_locked";
	private static final String ATTACKS = "eng_ice_attacks";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CHARGE, chargeTurns );
		bundle.put( LOCKED, lockedCell );
		bundle.put( ATTACKS, attackCount );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		chargeTurns = bundle.getInt( CHARGE );
		lockedCell = bundle.getInt( LOCKED );
		attackCount = bundle.getInt( ATTACKS );
	}
}
