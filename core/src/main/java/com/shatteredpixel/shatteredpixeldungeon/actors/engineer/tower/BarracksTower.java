/*
 * 虾哥地牢 · 机关师：兵营。
 *
 * 本体不攻击，维持 2/2/3 名发条士兵（随等级）。士兵在自身周围索敌。
 * 新建/升级立即补员；士兵阵亡后按 REVIVE_TURNS 回合逐个复活。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerSoldier;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BarracksTowerSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BarracksTower extends Tower {

	{
		spriteClass = BarracksTowerSprite.class;
	}

	/** 士兵阵亡后每多少回合补 1 名（M5：按兵营等级 12/11/10，兵营强化 +3 再减 2）。 */
	public static final int REVIVE_TURNS = 12;

	/** 已按该等级铺满过士兵的兵营等级；用于区分“新建/升级补员”和“阵亡复活”。 */
	private int spawnedLevel = 0;
	/** 阵亡复活倒计时；>0 时每回合递减，归零时补 1 名。 */
	private int respawnTimer = 0;

	public BarracksTower(){
		initialize( TowerType.BARRACKS, 1, 0 );
	}

	/** 兵营强化 +2：基础等级 +1，作用于士兵数量/生命/伤害。 */
	public int soldierLevel(){
		return level + (EngineerTalentFuncs.barracksTalentLevel() >= 2 ? 1 : 0);
	}

	/** 阵亡复活回合：按兵营等级 12/11/10，兵营强化 +3 再减 2。 */
	private int reviveTurns(){
		return EngineerTalentFuncs.barracksReviveTurns(
				EngineerBalance.soldierReviveTurns( soldierLevel() ) );
	}

	@Override
	public int intervalTurns(){
		return EngineerBalance.intervalTurns( TowerType.BARRACKS, level );
	}

	@Override
	public int rangeCells(){
		return EngineerBalance.rangeCells( TowerType.BARRACKS, level );
	}

	@Override
	protected boolean doAttack( Char target ){
		//兵营本体不攻击
		return false;
	}

	@Override
	protected boolean act(){
		maintainSoldiers();
		spend( TICK );
		return true;
	}

	/** 统计并关联本兵营的士兵；新建/升级立即补员，阵亡按 REVIVE_TURNS 回合逐个复活。 */
	private void maintainSoldiers(){
		int effLevel = soldierLevel();
		int hpBonus = EngineerTalentFuncs.barracksSoldierHpBonus();
		int alive = 0;
		for (Char c : Actor.chars()){
			if (c instanceof TowerSoldier && ((TowerSoldier)c).homePos == pos){
				TowerSoldier soldier = (TowerSoldier)c;
				soldier.home = this;
				if (soldier.level != effLevel){
					int oldHp = EngineerBalance.soldierHP( soldier.level ) + hpBonus;
					int newHp = EngineerBalance.soldierHP( effLevel ) + hpBonus;
					soldier.level = effLevel;
					soldier.HT = newHp;
					soldier.HP = Math.min( newHp, soldier.HP + Math.max( 0, newHp - oldHp ) );
				}
				alive++;
			}
		}

		//兵营强化 +1：额外 1 名士兵
		int desired = EngineerBalance.soldierCount( effLevel )
				+ (EngineerTalentFuncs.barracksTalentLevel() >= 1 ? 1 : 0);

		//新建或升级：立即补齐，不进入复活计时
		if (effLevel > spawnedLevel){
			alive += spawnSoldiers( desired - alive );
			spawnedLevel = effLevel;
			respawnTimer = 0;
			return;
		}

		if (alive >= desired){
			respawnTimer = 0;
			return;
		}

		//阵亡复活：每 reviveTurns() 回合补 1 名
		if (respawnTimer > 0){
			respawnTimer--;
		}
		if (respawnTimer > 0){
			return;
		}

		if (spawnSoldiers( 1 ) > 0){
			alive++;
			respawnTimer = alive < desired ? reviveTurns() : 0;
		}
	}

	/** 士兵阵亡时由 TowerSoldier 回调，启动复活倒计时（多死共用一次计时，逐个补回）。 */
	public void onSoldierDeath(){
		if (respawnTimer <= 0){
			respawnTimer = reviveTurns();
		}
	}

	/** 在兵营周围空格生成最多 count 名士兵，返回实际生成数。 */
	private int spawnSoldiers( int count ){
		if (count <= 0){
			return 0;
		}

		ArrayList<Integer> spots = new ArrayList<>(8);
		int width = Dungeon.level.width();
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				if (dx == 0 && dy == 0) continue;
				int cell = pos + dx + dy * width;
				if (cell < 0 || cell >= Dungeon.level.length()) continue;
				if (!Dungeon.level.adjacent( pos, cell )) continue;
				if (!isFree( cell )) continue;
				spots.add( cell );
			}
		}

		int spawned = 0;
		while (spawned < count && !spots.isEmpty()){
			int cell = spots.remove( Random.Int( spots.size() ) );
			TowerSoldier soldier = new TowerSoldier();
			soldier.initialize( this );
			soldier.pos = cell;
			GameScene.add( soldier, 1f );
			Dungeon.level.occupyCell( soldier );
			spawned++;
		}
		return spawned;
	}

	private boolean isFree( int cell ){
		if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
				|| Dungeon.level.pit[cell] || Dungeon.level.water[cell]){
			return false;
		}
		int terrain = Dungeon.level.map[cell];
		if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.SECRET_DOOR
				|| terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP
				|| terrain == Terrain.EXIT || terrain == Terrain.UNLOCKED_EXIT){
			return false;
		}
		return Actor.findChar( cell ) == null
				&& Dungeon.level.heaps.get( cell ) == null
				&& Dungeon.level.plants.get( cell ) == null
				&& Dungeon.level.traps.get( cell ) == null;
	}

	@Override
	public void die( Object cause ){
		//兵营被拆除/摧毁时带走自己的士兵
		ArrayList<TowerSoldier> soldiers = new ArrayList<>();
		for (Char c : Actor.chars()){
			if (c instanceof TowerSoldier && ((TowerSoldier)c).homePos == pos){
				soldiers.add( (TowerSoldier)c );
			}
		}
		for (TowerSoldier s : soldiers){
			try {
				s.die( null );
			} catch (Throwable t){
				//单个士兵清理异常不应阻止兵营本体被移除
				Actor.remove( s );
			}
		}
		super.die( cause );
	}

	// ==================== 存档 ====================

	private static final String SPAWNED_LEVEL = "eng_barracks_spawned";
	private static final String RESPAWN_TIMER = "eng_barracks_respawn";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( SPAWNED_LEVEL, spawnedLevel );
		bundle.put( RESPAWN_TIMER, respawnTimer );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		//旧档没有该键时按当前等级处理，避免读档免费补满
		spawnedLevel = bundle.contains( SPAWNED_LEVEL ) ? bundle.getInt( SPAWNED_LEVEL ) : level;
		respawnTimer = bundle.getInt( RESPAWN_TIMER );
	}
}
