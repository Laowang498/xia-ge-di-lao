/*
 * 虾哥地牢 · 机关师：建造/拆除的校验与执行（M5 材料建造）。
 *
 * 校验口径（弱校验，失败只提示、不扣资源）：
 *   可见、非英雄脚下、距离 ≤ BUILD_RANGE、可通行、非深坑/水、无角色/物品/植物/陷阱、
 *   每层塔上限、每种塔上限、该塔种建造冷却、材料是否足够。
 * 建造成功后按塔种扣木材/石材/炼金能量，并按配置耗时结算回合。
 * 首版不做「唯一通路」连通性校验：塔可随时拆除，作为兜底。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public final class EngineerBuild {

	private EngineerBuild(){}

	/** 该专精是否拥有「建筑」主动：建筑学博士与未选专精时可建，机甲驾驶员不可。 */
	public static boolean canUseBuild( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ENGINEER
				&& hero.subClass != HeroSubClass.ENGINEER_MECHANIC;
	}

	/** 塔种是否已解锁（并按 M5 只保留投矛塔/兵营/水晶塔/冰炮塔）。 */
	public static boolean isUnlocked( Hero hero, TowerType type ){
		if (!canUseBuild( hero ) || type == null){
			return false;
		}
		switch (type){
			case SPEAR:
			case BARRACKS:
				return true;
			case CRYSTAL:
				return hero.pointsInTalent( Talent.EN_CRYSTAL_TOWER ) > 0;
			case ICE:
				return hero.pointsInTalent( Talent.EN_ICE_CANNON ) > 0;
			default:
				return false; //弓兵塔/魔法塔：M3 遗留，不再可建
		}
	}

	/** 进入选格流程；选格成功后扣材料、结算回合并生成塔。 */
	public static void startBuild( final Hero hero, final TowerType type ){
		if (hero == null || type == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				StringBuilder reason = new StringBuilder();
				if (!canBuild( hero, type, cell, reason )){
					GLog.w( reason.toString() );
					return;
				}
				build( hero, type, cell );
			}

			@Override
			public String prompt(){
				return "选择建造位置：" + type.displayName
						+ "（消耗 " + EngineerBalance.costText( type ) + "）";
			}
		} );
	}

	/** 返回 true 表示可以建造；否则 reason 写入失败原因。 */
	public static boolean canBuild( Hero hero, TowerType type, int cell, StringBuilder reason ){
		Level level = Dungeon.level;
		if (hero == null || level == null || type == null){
			reason.append( "无法建造" );
			return false;
		}
		if (!isUnlocked( hero, type )){
			reason.append( type.displayName + " 尚未解锁" );
			return false;
		}
		if (cell < 0 || cell >= level.length()){
			reason.append( "位置无效" );
			return false;
		}
		if (cell == hero.pos){
			reason.append( "不能建在脚下" );
			return false;
		}
		if (level.distance( hero.pos, cell ) > EngineerBalance.BUILD_RANGE){
			reason.append( "距离过远（最多 " + EngineerBalance.BUILD_RANGE + " 格）" );
			return false;
		}
		if (!level.heroFOV[cell]){
			reason.append( "该位置不可见" );
			return false;
		}
		if (!level.passable[cell] || level.solid[cell]
				|| level.pit[cell] || level.water[cell]){
			reason.append( "该位置无法建造" );
			return false;
		}
		int terrain = level.map[cell];
		if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.SECRET_DOOR
				|| terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP
				|| terrain == Terrain.EXIT || terrain == Terrain.UNLOCKED_EXIT){
			reason.append( "不能建在门或楼梯上" );
			return false;
		}
		if (Actor.findChar( cell ) != null
				|| level.heaps.get( cell ) != null
				|| level.plants.get( cell ) != null
				|| level.traps.get( cell ) != null){
			reason.append( "该位置已被占用" );
			return false;
		}
		if (!EngineerMaterials.hasFor( hero, type )){
			reason.append( "材料不足（需要 " + EngineerBalance.costText( type ) + "）" );
			return false;
		}
		if (!EngineerBuildCooldown.ready( hero, type )){
			reason.append( type.displayName + " 建造冷却中（剩余 "
					+ EngineerBuildCooldown.remaining( hero, type ) + " 回合）" );
			return false;
		}

		int total = 0;
		int sameType = 0;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.Char c : Actor.chars()){
			if (c instanceof Tower){
				total++;
				if (((Tower) c).type == type){
					sameType++;
				}
			}
		}
		if (total >= EngineerBalance.MAX_TOWERS_PER_LEVEL){
			reason.append( "本层防御塔已达上限（" + EngineerBalance.MAX_TOWERS_PER_LEVEL + " 座）" );
			return false;
		}
		int cap = EngineerBalance.maxPerType( hero, type );
		if (sameType >= cap){
			reason.append( type.displayName + " 本层最多建造 " + cap + " 座" );
			return false;
		}
		return true;
	}

	private static void build( Hero hero, TowerType type, int cell ){
		if (!EngineerMaterials.consumeFor( hero, type )){
			GLog.w( "材料不足（需要 " + EngineerBalance.costText( type ) + "）" );
			return;
		}
		Tower tower = type.create();
		if (tower == null){
			GLog.w( "无法建造" );
			return;
		}
		tower.pos = cell;

		GameScene.add( tower, 1f );
		Dungeon.level.occupyCell( tower );
		EngineerBuildCooldown.trigger( hero, type );

		GLog.p( "建造成功：" + type.displayName + "（消耗 " + EngineerBalance.costText( type ) + "）" );
		hero.spendAndNext( EngineerTalentFuncs.actionTime( hero, EngineerBalance.buildTurns( hero, type ) ) );
	}
}
