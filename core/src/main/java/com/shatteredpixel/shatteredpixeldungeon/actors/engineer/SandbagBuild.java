/*
 * 虾哥地牢 —— 机关师「沙袋建筑」建造流程（M5 重制 F2）
 *
 * 复用 EngineerBuild 的弱校验口径：可见、非脚下、距离 ≤ BUILD_RANGE、可通行、
 * 非深坑/水/门/楼梯、无角色/物品/植物/陷阱。额外校验木材数量。
 * 建造成功后扣 15 木材、扣 20 饥饿度、结算 2 回合。
 * 不改动 EngineerBuild：本类独立承担沙袋的选格与执行，避免与并行任务冲突。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public final class SandbagBuild {

	private SandbagBuild(){}

	/** 建造消耗木材数量。 */
	public static final int WOOD_COST = 15;
	/** 建造消耗饥饿度。 */
	public static final float HUNGER_COST = 20f;
	/** 建造耗时（回合）。 */
	public static final float BUILD_TURNS = 2f;

	/** 是否已解锁沙袋建筑：「沙袋建筑」天赋等级 ≥ 1。 */
	public static boolean isUnlocked( Hero hero ){
		return talentLevel( hero ) >= 1;
	}

	/** 「沙袋建筑」天赋等级（0~2）。 */
	public static int talentLevel( Hero hero ){
		return hero == null ? 0 : hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_SANDBAG );
	}

	/** 进入选格流程；选格成功后扣木材、结算回合与饥饿度并生成沙袋。 */
	public static void startBuild( final Hero hero ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				StringBuilder reason = new StringBuilder();
				if (!canBuild( hero, cell, reason )){
					GLog.w( reason.toString() );
					return;
				}
				build( hero, cell );
			}

			@Override
			public String prompt(){
				return "选择沙袋建造位置：（消耗 " + WOOD_COST + " 木材）";
			}
		} );
	}

	/** 返回 true 表示可以建造；否则 reason 写入失败原因。 */
	public static boolean canBuild( Hero hero, int cell, StringBuilder reason ){
		Level level = Dungeon.level;
		if (hero == null || level == null){
			reason.append( "无法建造" );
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
		if (!level.passable[cell] || level.solid[cell] || level.pit[cell] || level.water[cell]){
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
		if (woodCount( hero ) < WOOD_COST){
			reason.append( "木材不足（需要 " + WOOD_COST + "）" );
			return false;
		}
		return true;
	}

	private static void build( Hero hero, int cell ){
		if (!consumeWood( hero, WOOD_COST )){
			GLog.w( "木材不足（需要 " + WOOD_COST + "）" );
			return;
		}

		Sandbag sandbag = new Sandbag();
		sandbag.initialize( talentLevel( hero ) );
		sandbag.pos = cell;

		GameScene.add( sandbag, 1f );
		Dungeon.level.occupyCell( sandbag );

		applyBuildHunger( hero );
		if (hero.sprite != null){
			hero.sprite.operate( cell );
		}
		GLog.p( "建造成功：沙袋（消耗 " + WOOD_COST + " 木材）" );
		hero.spendAndNext( EngineerTalentFuncs.actionTime( hero, BUILD_TURNS ) );
	}

	/** 与 F1 砍伐同口径：饥饿度只补到 STARVING 为止，避免溢出触发额外伤害。 */
	private static void applyBuildHunger( Hero hero ){
		Hunger hunger = Buff.affect( hero, Hunger.class );
		float add = Math.min( HUNGER_COST, Math.max( 0f, Hunger.STARVING - hunger.hunger() ) );
		if (add > 0f){
			hunger.affectHunger( -add );
		}
	}

	// ==================== 木材统计/扣除（含绒布袋等子背包） ====================

	public static int woodCount( Hero hero ){
		if (hero == null || hero.belongings == null){
			return 0;
		}
		return woodCountIn( hero.belongings.backpack );
	}

	private static int woodCountIn( Bag bag ){
		int total = 0;
		//Bag.iterator() 会递归展开子背包；只遍历直接子项，避免子背包木材被算两次。
		for (Item item : bag.items){
			if (item instanceof WoodMaterial){
				total += Math.max( 0, item.quantity() );
			} else if (item instanceof Bag){
				total += woodCountIn( (Bag) item );
			}
		}
		return total;
	}

	/** 从背包（含子背包）扣除指定数量木材；数量不足时不扣除并返回 false。 */
	private static boolean consumeWood( Hero hero, int amount ){
		if (hero == null || hero.belongings == null || amount <= 0){
			return amount <= 0;
		}
		ArrayList<WoodMaterial> stacks = new ArrayList<>();
		collectWood( hero.belongings.backpack, stacks );
		if (woodCount( hero ) < amount){
			return false;
		}

		int remaining = amount;
		for (WoodMaterial wood : stacks){
			int take = Math.min( remaining, wood.quantity() );
			if (take <= 0){
				continue;
			}
			int left = wood.quantity() - take;
			if (left <= 0){
				wood.quantity( 0 );
				wood.detachAll( hero.belongings.backpack );
			} else {
				wood.quantity( left );
			}
			remaining -= take;
			if (remaining <= 0){
				break;
			}
		}
		return remaining <= 0;
	}

	private static void collectWood( Bag bag, ArrayList<WoodMaterial> out ){
		//同 woodCountIn：直接子项，避免同一堆叠被扣两次。
		for (Item item : bag.items){
			if (item instanceof WoodMaterial && item.quantity() > 0){
				out.add( (WoodMaterial) item );
			} else if (item instanceof Bag){
				collectWood( (Bag) item, out );
			}
		}
	}
}
