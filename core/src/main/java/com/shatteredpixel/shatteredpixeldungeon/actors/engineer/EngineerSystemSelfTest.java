/*
 * 虾哥地牢 · 机关师：建造系统无头自测（M5 材料建造）。
 *
 * 覆盖：材料成本/建造回合/冷却、塔数值表、塔实例、存档往返、魔法伤害源登记。
 * 不启动游戏、不创建 Level、不读写真实存档。
 * 运行：gradlew :desktop:engineerSelfTest；全部通过退出码 0，否则 1。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.ArrowTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.BarracksTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.CrystalTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.IceCannonTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.SpearTower;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class EngineerSystemSelfTest {

	private static int passed = 0;
	private static int failed = 0;
	private static final ArrayList<String> failures = new ArrayList<>();

	private static void check( String name, boolean condition ){
		if (condition){
			passed++;
		} else {
			failed++;
			failures.add( name );
		}
	}

	private static void checkEquals( String name, int expected, int actual ){
		check( name + "（期望 " + expected + "，实际 " + actual + "）", expected == actual );
	}

	public static void main( String[] args ){
		testBuildEconomy();
		testBalance();
		testTowers();
		testSerialization();

		System.out.println( "机关师建造自测：通过 " + passed + "，失败 " + failed );
		if (failed > 0){
			for (String f : failures){
				System.out.println( "  失败：" + f );
			}
			System.exit( 1 );
		}
		System.exit( 0 );
	}

	private static void testBuildEconomy(){
		checkEquals( "投矛塔木材", 20, EngineerBalance.woodCost( TowerType.SPEAR ) );
		checkEquals( "兵营木材", 20, EngineerBalance.woodCost( TowerType.BARRACKS ) );
		checkEquals( "水晶塔木材", 20, EngineerBalance.woodCost( TowerType.CRYSTAL ) );
		checkEquals( "冰炮塔木材", 25, EngineerBalance.woodCost( TowerType.ICE ) );
		checkEquals( "冰炮塔石材", 10, EngineerBalance.stoneCost( TowerType.ICE ) );
		checkEquals( "水晶塔炼金能量", 15, EngineerBalance.energyCost( TowerType.CRYSTAL ) );
		checkEquals( "冰炮塔炼金能量", 8, EngineerBalance.energyCost( TowerType.ICE ) );
		checkEquals( "兵营可选食物", 2, EngineerBalance.optionalFoodCost( TowerType.BARRACKS ) );

		checkEquals( "投矛塔建造回合", 1, EngineerBalance.buildTurns( TowerType.SPEAR ) );
		checkEquals( "兵营建造回合", 3, EngineerBalance.buildTurns( TowerType.BARRACKS ) );
		checkEquals( "水晶塔建造回合", 2, EngineerBalance.buildTurns( TowerType.CRYSTAL ) );
		checkEquals( "冰炮塔建造回合", 2, EngineerBalance.buildTurns( TowerType.ICE ) );

		checkEquals( "水晶塔冷却", 70, EngineerBalance.buildCooldown( TowerType.CRYSTAL ) );
		checkEquals( "冰炮塔冷却", 150, EngineerBalance.buildCooldown( TowerType.ICE ) );

		checkEquals( "默认每种上限", 1, EngineerBalance.maxPerType( null, TowerType.SPEAR ) );
		check( "投矛塔初始解锁", EngineerBalance.woodCost( TowerType.SPEAR ) > 0 );
		check( "建造距离为正", EngineerBalance.BUILD_RANGE > 0 );
		check( "每层上限为正", EngineerBalance.MAX_TOWERS_PER_LEVEL > 0 );
	}

	private static void testBalance(){
		for (TowerType type : TowerType.values()){
			for (int lvl = 1; lvl <= EngineerBalance.maxLevel( type ); lvl++){
				check( type.name() + " 射程>=2 L" + lvl, EngineerBalance.rangeCells( type, lvl ) >= 2 );
				check( type.name() + " 冷却>=1 L" + lvl, EngineerBalance.intervalTurns( type, lvl ) >= 1 );
				check( type.name() + " 塔血>0 L" + lvl, EngineerBalance.towerHP( type, lvl ) > 0 );
				if (type != TowerType.BARRACKS && type != TowerType.ARROW && type != TowerType.MAGE){
					check( type.name() + " 伤害区间 L" + lvl,
							EngineerBalance.minDamage( type, lvl ) > 0
									&& EngineerBalance.minDamage( type, lvl )
									<= EngineerBalance.maxDamage( type, lvl ) );
				}
			}
		}

		testSpearDamage();
		checkEquals( "水晶塔 L1 伤害", 40, EngineerBalance.maxDamage( TowerType.CRYSTAL, 1 ) );
		//2026-11-24 口径：冰炮塔物理 15~25 起，随等级递增（L2/L3 为拟定值）
		checkEquals( "冰炮塔 L1 伤害", 25, EngineerBalance.maxDamage( TowerType.ICE, 1 ) );
		checkEquals( "冰炮塔 L2 伤害", 35, EngineerBalance.maxDamage( TowerType.ICE, 2 ) );
		checkEquals( "冰炮塔 L3 伤害", 45, EngineerBalance.maxDamage( TowerType.ICE, 3 ) );
		checkEquals( "冰炮塔 L1 伤害下限", 15, EngineerBalance.minDamage( TowerType.ICE, 1 ) );
		checkEquals( "冰炮塔 L3 伤害下限", 25, EngineerBalance.minDamage( TowerType.ICE, 3 ) );
		checkEquals( "水晶塔 L1 生命", 50, EngineerBalance.towerHP( TowerType.CRYSTAL, 1 ) );
		checkEquals( "冰炮塔 L3 生命", 60, EngineerBalance.towerHP( TowerType.ICE, 3 ) );
		checkEquals( "投矛塔 L1 射程", 7, EngineerBalance.rangeCells( TowerType.SPEAR, 1 ) );

		checkEquals( "士兵数量 L1", 2, EngineerBalance.soldierCount( 1 ) );
		checkEquals( "士兵数量 L3", 3, EngineerBalance.soldierCount( 3 ) );
		check( "士兵生命 L3>L1",
				EngineerBalance.soldierHP( 3 ) > EngineerBalance.soldierHP( 1 ) );
		checkEquals( "士兵复活 L1", 12, EngineerBalance.soldierReviveTurns( 1 ) );
		check( "士兵伤害区间 L3",
				EngineerBalance.soldierMinDamage( 3 ) <= EngineerBalance.soldierMaxDamage( 3 ) );
		check( "兵营伤害文本含士兵",
				EngineerBalance.damageText( TowerType.BARRACKS, 1 ).contains( "士兵" ) );
	}

	private static void testSpearDamage(){
		int savedDepth = Dungeon.depth;
		try {
			int[][] cases = { {1, 1, 4}, {3, 2, 5}, {10, 3, 8}, {20, 5, 11}, {25, 6, 13}, {30, 7, 15} };
			for (int[] row : cases){
				Dungeon.depth = row[0];
				for (int lvl = 1; lvl <= EngineerBalance.maxLevel( TowerType.SPEAR ); lvl++){
					String label = "投矛塔 " + Dungeon.depth + " 层 L" + lvl;
					checkEquals( label + " 下限", row[1], EngineerBalance.minDamage( TowerType.SPEAR, lvl ) );
					checkEquals( label + " 上限", row[2], EngineerBalance.maxDamage( TowerType.SPEAR, lvl ) );
					check( label + " 面板", EngineerBalance.damageText( TowerType.SPEAR, lvl ).equals( row[1] + "~" + row[2] ) );
				}
			}
		} finally {
			Dungeon.depth = savedDepth;
		}
	}

	private static void testTowers(){
		check( "ARROW 旧档实例", TowerType.ARROW.create() instanceof ArrowTower );
		check( "SPEAR 实例", TowerType.SPEAR.create() instanceof SpearTower );
		check( "BARRACKS 实例", TowerType.BARRACKS.create() instanceof BarracksTower );
		check( "CRYSTAL 实例", TowerType.CRYSTAL.create() instanceof CrystalTower );
		check( "ICE 实例", TowerType.ICE.create() instanceof IceCannonTower );

		Tower spear = new SpearTower();
		checkEquals( "投矛塔初始等级", 1, spear.level );
		check( "投矛塔初始生命>0", spear.HP > 0 && spear.HT == spear.HP );
		checkEquals( "投矛塔间隔", 1, spear.intervalTurns() );

		BarracksTower barracks = new BarracksTower();
		check( "兵营生命>0", barracks.HP > 0 && barracks.HT == barracks.HP );
		checkEquals( "士兵复活间隔", 12, BarracksTower.REVIVE_TURNS );

		check( "水晶塔登记为魔法伤害源",
				com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS
						.contains( EngineerTalentFuncs.CrystalLaser.class ) );
		check( "冰炮塔登记为魔法伤害源",
				com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS
						.contains( EngineerTalentFuncs.IceCannonMagic.class ) );
	}

	private static void testSerialization(){
		CrystalTower original = new CrystalTower();
		original.level = 2;
		original.cooldown = 3;
		original.pos = 42;

		Bundle bundle = new Bundle();
		original.storeInBundle( bundle );

		CrystalTower restored = new CrystalTower();
		restored.restoreFromBundle( bundle );

		check( "读档塔类型", restored.type == TowerType.CRYSTAL );
		checkEquals( "读档等级", 2, restored.level );
		checkEquals( "读档冷却", 3, restored.cooldown );
		checkEquals( "读档坐标", 42, restored.pos );
	}
}
