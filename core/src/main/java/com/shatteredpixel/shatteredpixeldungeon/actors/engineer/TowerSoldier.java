/*
 * 虾哥地牢 · 机关师：兵营召唤的发条士兵。
 *
 * 2026-11-24 用户口径调整：侦测范围 3 格、攻击距离 1 格（近战单体）；
 * 士兵固定站位不移动，侦测到 3 格内敌人但只有相邻（距离 1）时才造成伤害。
 * 阵亡后由兵营按 4 回合复活。
 * 士兵通过 homePos 与兵营绑定，读档后由兵营重新关联，避免引用丢失。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.BarracksTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TowerSoldierSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class TowerSoldier extends NPC {

	/** 所属兵营；读档后可能为 null，由 act() 按 homePos 重新关联。 */
	public transient BarracksTower home;
	public int homePos = -1;
	public int level = 1;

	{
		spriteClass = TowerSoldierSprite.class;

		alignment = Alignment.ALLY;

		state = HUNTING;
		viewDistance = EngineerBalance.soldierRange( 1 );
	}

	public void initialize( BarracksTower home ){
		this.home = home;
		this.homePos = home.pos;
		this.level = home.soldierLevel();
		HT = HP = EngineerBalance.soldierHP( level )
				+ EngineerTalentFuncs.barracksSoldierHpBonus();
		viewDistance = EngineerBalance.soldierRange( level );
	}

	@Override
	public String name(){
		return "发条士兵";
	}

	@Override
	public String description(){
		return "兵营造出的发条傀儡，固定站位守护周围。"
				+ "\n\n侦测范围 _3_ 格、攻击距离 _1_ 格：只对相邻敌人近战攻击，不移动、不对空。"
				+ "\n\n阵亡后由兵营在 _"
				+ EngineerBalance.soldierReviveTurns( level )
				+ "_ 回合内重新组装。";
	}

	@Override
	protected boolean act(){
		if (home == null){
			relinkHome();
		}
		if (home == null || !home.isAlive()){
			spend( TICK );
			return true;
		}

		Char target = findTarget();
		if (target != null && sprite != null){
			sprite.zap( target.pos );
		}
		//2026-11-24 口径：攻击距离 1——只有相邻敌人才结算近战伤害
		if (target != null && Dungeon.level.distance( pos, target.pos ) <= 1){
			target.damage( Random.NormalIntRange(
					EngineerBalance.soldierMinDamage( level ),
					EngineerBalance.soldierMaxDamage( level ) ), this );
			EngineerTalentFuncs.markTarget( target );
		}

		spend( TICK );
		return true;
	}

	private void relinkHome(){
		for (Char c : Actor.chars()){
			if (c instanceof BarracksTower && c.pos == homePos){
				home = (BarracksTower)c;
				level = home.soldierLevel();
				viewDistance = EngineerBalance.soldierRange( level );
				return;
			}
		}
	}

	protected Char findTarget(){
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char c : Actor.chars()){
			if (c == this || !c.isAlive() || c.alignment != Alignment.ENEMY){
				continue;
			}
			//M4 T4.1：步兵不可对空
			if (c.flying){
				continue;
			}
			//2026-11-24 口径：侦测范围 3 格（近战结算在 act() 里按攻击距离 1 过滤）
			int dist = Dungeon.level.distance( pos, c.pos );
			if (dist > EngineerBalance.soldierRange( level )){
				continue;
			}
			if (best == null || dist < bestDist
					|| (dist == bestDist && c.HP < best.HP)){
				best = c;
				bestDist = dist;
			}
		}
		return best;
	}

	@Override
	public void die( Object cause ){
		//通知兵营启动复活倒计时（读档后 home 可能为空，按 homePos 重新关联）
		if (home == null){
			relinkHome();
		}
		if (home != null){
			home.onSoldierDeath();
		}
		super.die( cause );
	}

	@Override
	public int defenseSkill( Char enemy ){
		return 5 + Dungeon.depth + level;
	}

	@Override
	public int drRoll(){
		return Random.NormalIntRange( 0, 1 );
	}

	// ==================== 存档 ====================

	private static final String HOME_POS = "eng_soldier_home";
	private static final String SOLDIER_LEVEL = "eng_soldier_level";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( HOME_POS, homePos );
		bundle.put( SOLDIER_LEVEL, level );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		homePos = bundle.getInt( HOME_POS );
		level = Math.max( 1, bundle.getInt( SOLDIER_LEVEL ) );
	}
}
