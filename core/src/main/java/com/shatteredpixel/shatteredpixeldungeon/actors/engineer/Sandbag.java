/*
 * 虾哥地牢 —— 机关师「沙袋建筑」（M5 重制 F2）
 *
 * 口径（docs/新增职业英雄/ALIGNMENT_M5_重制_工程装备与天赋.md 3.3-4）：
 *   - +1：15 木材、2 回合 + 20 饥饿度建造；阻挡单位与弹道伤害，不阻挡飞行单位；
 *         不阻挡玩家自己的投掷物（由 Item.throwPos 的忽略名单实现）。
 *   - +2：血量更高，且对远程物理攻击有 15% 抗性（天赋等级查询留给 F5）。
 *   - 敌人无法绕开时会把沙袋当作 ALLY 目标攻击（沿用 Mob.chooseEnemy 的盟友索敌）。
 *   - 双击沙袋所在格 → 快速消散，不返还材料。
 *
 * 沙袋是固定的友方 NPC（占格、可被攻击、随 Level.mobs 存档），行为完全静态。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SandbagSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.HashSet;

public class Sandbag extends NPC {

	/** +1 基础生命（另按层数微调，口径与塔一致）。 */
	public static final int BASE_HP_1 = 30;
	/** +2 基础生命。 */
	public static final int BASE_HP_2 = 50;
	/** +2 远程物理抗性。 */
	public static final float RANGED_PHYS_RESIST = 0.15f;

	/** 建造时的天赋等级（1/2）；F5 接入真实查询后由 SandbagBuild 传入。 */
	public int talentLevel = 1;

	{
		//占位：暂用训练木偶精灵（木桩靶），沙袋专属图审核通过后再替换
		spriteClass = SandbagSprite.class;

		alignment = Alignment.ALLY;
		properties.add( Property.IMMOVABLE );
		properties.add( Property.INORGANIC );

		state = PASSIVE;
		viewDistance = 4;
	}

	public void initialize( int talentLevel ){
		this.talentLevel = Math.max( 1, talentLevel );
		HT = HP = hp( this.talentLevel, Dungeon.depth );
	}

	/** 沙袋生命：+1 30 / +2 50，再按层数 +2/层（与塔血量口径一致）。 */
	public static int hp( int talentLevel, int depth ){
		int base = talentLevel >= 2 ? BASE_HP_2 : BASE_HP_1;
		return base + Math.max( 0, depth ) * 2;
	}

	/** 远程物理伤害倍率：+2 时承受 85%，其余 100%。供 F5 天赋查询直接读取。 */
	public static float rangedPhysicalDamageMultiplier( int talentLevel ){
		return talentLevel >= 2 ? (1f - RANGED_PHYS_RESIST) : 1f;
	}

	public float rangedPhysicalDamageMultiplier(){
		return rangedPhysicalDamageMultiplier( talentLevel );
	}

	@Override
	public String name(){
		return "沙袋";
	}

	/** 纯静态：不移动、不攻击、不索敌，只推进时间。 */
	@Override
	protected boolean act(){
		tauntBlockedEnemies();
		spend( TICK );
		return true;
	}

	/**
	 * 被堵住的敌人优先打沙袋：
	 * 仅当相邻敌人当前目标是英雄、且它在「把沙袋当作障碍」的寻路下已经无法接近英雄时，
	 * 才把仇恨转给沙袋。能绕开的敌人不会被强行拉仇恨（保持原版绕行行为）。
	 */
	private void tauntBlockedEnemies(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null){
			return;
		}
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = pos + i;
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			Char c = Actor.findChar( cell );
			if (!(c instanceof Mob)){
				continue;
			}
			Mob mob = (Mob) c;
			if (mob.alignment != Alignment.ENEMY || mob.enemyTarget() != Dungeon.hero){
				continue;
			}
			if (mob.fieldOfView == null || !mob.fieldOfView[Dungeon.hero.pos]){
				continue;
			}

			//以「沙袋等角色均阻挡」的口径重新寻路；英雄四周全部不可达 ⇒ 视为无法绕开
			PathFinder.buildDistanceMap( mob.pos,
					Dungeon.findPassable( mob, Dungeon.level.passable, mob.fieldOfView, true ) );
			int best = Integer.MAX_VALUE;
			for (int n : PathFinder.NEIGHBOURS8){
				int heroNeighbour = Dungeon.hero.pos + n;
				if (heroNeighbour >= 0 && heroNeighbour < Dungeon.level.length()){
					best = Math.min( best, PathFinder.distance[heroNeighbour] );
				}
			}
			if (best == Integer.MAX_VALUE){
				mob.aggro( this );
			}
		}
	}

	@Override
	public int defenseSkill( Char enemy ){
		//固定靶子：不做闪避，稳定承伤
		return 0;
	}

	@Override
	public int defenseProc( Char enemy, int damage ){
		damage = super.defenseProc( enemy, damage );
		//+2 抗性：远程（非相邻）物理攻击减伤 15%。魔法不经过 attack()/defenseProc，天然不受影响
		if (talentLevel >= 2 && enemy != null && Dungeon.level != null
				&& Dungeon.level.distance( pos, enemy.pos ) > 1){
			damage = Math.max( 0, Math.round( damage * rangedPhysicalDamageMultiplier() ) );
		}
		return damage;
	}

	@Override
	public void die( Object cause ){
		super.die( cause );
		GLog.i( "沙袋消散" );
	}

	/** 主动消散（双击）：摧毁且不返还材料。 */
	public void destroy(){
		if (isAlive()){
			die( null );
		}
	}

	// ==================== 弹道忽略名单（玩家投掷物可穿透） ====================

	/** 本层全部沙袋的 id：玩家投掷物计算落点时忽略它们（见 Item.throwPos）。 */
	public static HashSet<Integer> ignoredByPlayer(){
		HashSet<Integer> ids = new HashSet<>();
		for (Char c : Actor.chars()){
			if (c instanceof Sandbag){
				ids.add( c.id() );
			}
		}
		return ids;
	}

	// ==================== 双击消散（由 GameScene 默认选格监听调用） ====================

	private static int lastTapCell = -1;
	private static float lastTapTime = -1f;
	private static final float DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 双击任意格：仅对沙袋所在格生效。
	 * 返回 true 表示本次点击已被接管（不要走原有点按逻辑）。
	 */
	public static boolean onGridDoubleTap( Hero hero, int cell ){
		if (hero == null || Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]) return false;

		float now = Game.timeTotal;
		boolean doubleTap = (cell == lastTapCell) && (now - lastTapTime) <= DOUBLE_TAP_INTERVAL;
		lastTapCell = cell;
		lastTapTime = now;

		if (!doubleTap) return false;
		lastTapCell = -1;
		lastTapTime = -1f;

		Char ch = Actor.findChar( cell );
		if (ch instanceof Sandbag && ch.isAlive()){
			((Sandbag) ch).destroy();
			return true;
		}
		return false;
	}

	// ==================== 存档 ====================

	private static final String TALENT_LEVEL = "eng_sandbag_talent";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TALENT_LEVEL, talentLevel );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		talentLevel = bundle.contains( TALENT_LEVEL )
				? Math.max( 1, bundle.getInt( TALENT_LEVEL ) )
				: 1;
	}
}
