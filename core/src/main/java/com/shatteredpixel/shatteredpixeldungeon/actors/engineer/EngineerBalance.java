/*
 * 虾哥地牢 · 机关师：全部建造/塔数值集中表。
 *
 * 口径（2026-11-23 M5 材料建造）：
 *   - 建造消耗局内材料：木材 / 石材 / 炼金能量（食物为可选项，暂不强制扣除）。
 *   - 升级不耗资源，只进入该塔种的建造冷却。
 *   - 拆除直接移除，不返还材料。
 *   - 塔数值按 方案.txt M5 设定：投矛塔/兵营/破碎水晶塔/冰炮塔。
 *   - 弓兵塔/魔法塔（M3 遗留）保留类型用于旧档读取，不再出现在建造菜单。
 * 首版 M5 四塔：投矛塔（初始）、兵营（初始）、破碎水晶塔（T3+1）、冰炮塔（T3+1）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;

public final class EngineerBalance {

	private EngineerBalance(){}

	// ==================== 建造规则 ====================

	/** 建造距离（格）：与英雄的曼哈顿距离上限。 */
	public static final int BUILD_RANGE = 2;
	/** 每层塔数量上限。 */
	public static final int MAX_TOWERS_PER_LEVEL = 4;
	/** 每种塔上限（水晶塔受淘金热 T4-2 提升）。 */
	public static final int MAX_PER_TYPE = 1;
	/** 防御塔最高等级。 */
	public static int maxLevel( TowerType type ){
		return 3;
	}

	/** 兵营士兵的基础复活回合（按兵营等级 12/11/10）。 */
	public static final int[] SOLDIER_REVIVE = {12, 11, 10};

	// ==================== 材料成本 ====================

	public static int woodCost( TowerType type ){
		switch (type){
			case SPEAR: return 20;
			case BARRACKS: return 20;
			case CRYSTAL: return 20;
			case ICE: return 25;
			default: return 0;
		}
	}

	public static int stoneCost( TowerType type ){
		return type == TowerType.ICE ? 10 : 0;
	}

	public static int energyCost( TowerType type ){
		switch (type){
			case CRYSTAL: return 15;
			case ICE: return 8;
			default: return 0;
		}
	}

	/** 兵营标注「2食物（可选择）」：仅展示，不强制扣除。 */
	public static int optionalFoodCost( TowerType type ){
		return type == TowerType.BARRACKS ? 2 : 0;
	}

	/** 建造耗时（回合）。 */
	public static int buildTurns( TowerType type ){
		switch (type){
			case BARRACKS: return 3;
			case CRYSTAL:
			case ICE: return 2;
			case SPEAR:
			default: return 1;
		}
	}

	/** 实际建造耗时：淘金热 T4-2 +4 使水晶塔只需 1 回合。 */
	public static int buildTurns( Hero hero, TowerType type ){
		if (type == TowerType.CRYSTAL && hero != null
				&& hero.pointsInTalent( Talent.EN_GOLD_LINK ) >= 4){
			return 1;
		}
		return buildTurns( type );
	}

	/** 建造/升级后该塔种进入的冷却回合。 */
	public static int buildCooldown( TowerType type ){
		switch (type){
			case SPEAR: return 40;
			case CRYSTAL: return 70;
			case BARRACKS: return 125;
			case ICE: return 150;
			default: return 40;
		}
	}

	/** 该塔种本层上限；水晶塔受淘金热 T4-2（联动攻击）提升到 2/3 座。 */
	public static int maxPerType( Hero hero, TowerType type ){
		if (type == TowerType.CRYSTAL && hero != null){
			int link = hero.pointsInTalent( Talent.EN_GOLD_LINK );
			if (link >= 3) return 3;
			if (link >= 1) return 2;
		}
		return MAX_PER_TYPE;
	}

	/** 淘金热 T4-2：水晶塔生命/攻击倍率（-30% / -20% / -20%）。 */
	public static float crystalLinkMultiplier( Hero hero ){
		if (hero == null) return 1f;
		int link = hero.pointsInTalent( Talent.EN_GOLD_LINK );
		if (link <= 0) return 1f;
		return link == 1 ? 0.7f : 0.8f;
	}

	/** 材料成本文案，如「20木材+15炼金能量」。 */
	public static String costText( TowerType type ){
		StringBuilder sb = new StringBuilder();
		if (woodCost( type ) > 0) sb.append( woodCost( type ) ).append( "木材" );
		if (stoneCost( type ) > 0){
			if (sb.length() > 0) sb.append( "+" );
			sb.append( stoneCost( type ) ).append( "石材" );
		}
		if (energyCost( type ) > 0){
			if (sb.length() > 0) sb.append( "+" );
			sb.append( energyCost( type ) ).append( "炼金能量" );
		}
		if (optionalFoodCost( type ) > 0){
			sb.append( "（可选 " ).append( optionalFoodCost( type ) ).append( "食物）" );
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}

	// ==================== 战斗数值（M5 设定） ====================

	public static int minDamage( TowerType type, int level ){
		switch (type){
			case SPEAR:
				return 1 + Math.round( Dungeon.depth * 0.2f );
			case CRYSTAL:
				return level <= 1 ? 40 : (level == 2 ? 60 : 80);
			case ICE:
				//2026-11-24 用户口径：冰炮塔物理伤害 15~25，随等级递增（L2/L3 为拟定值）
				return level <= 1 ? 15 : (level == 2 ? 20 : 25);
			case BARRACKS:
			case MAGE:
			case ARROW:
			default:
				return 0;
		}
	}

	public static int maxDamage( TowerType type, int level ){
		switch (type){
			case SPEAR:
				return 4 + Math.round( Dungeon.depth * 0.36f );
			case CRYSTAL:
				return level <= 1 ? 40 : (level == 2 ? 60 : 80);
			case ICE:
				//2026-11-24 用户口径：冰炮塔物理伤害 15~25，随等级递增（L2/L3 为拟定值）
				return level <= 1 ? 25 : (level == 2 ? 35 : 45);
			default:
				return 0;
		}
	}

	/** 射程（格）：投矛塔 7；水晶塔/冰炮塔 5；兵营 2（本体不攻击）。 */
	public static int rangeCells( TowerType type, int level ){
		switch (type){
			case SPEAR: return 7;
			case CRYSTAL:
			case ICE: return 5;
			case BARRACKS: return 2;
			default: return 4;
		}
	}

	/** 攻击间隔（回合）：水晶塔/冰炮塔先锁定、下回合结算。 */
	public static int intervalTurns( TowerType type, int level ){
		switch (type){
			case CRYSTAL:
			case ICE: return 2;
			default: return 1;
		}
	}

	/** 塔生命（M5 设定，不再随层数微调）。 */
	public static int towerHP( TowerType type, int level ){
		switch (type){
			case SPEAR:
				return level <= 1 ? 60 : (level == 2 ? 75 : 90);
			case BARRACKS:
				return level <= 1 ? 80 : (level == 2 ? 100 : 125);
			case CRYSTAL:
				return level <= 1 ? 50 : (level == 2 ? 60 : 70);
			case ICE:
				return level <= 1 ? 40 : (level == 2 ? 50 : 60);
			case MAGE:
			case ARROW:
			default:
				return level <= 1 ? 25 : (level == 2 ? 35 : 45);
		}
	}

	// ==================== 兵营士兵 ====================

	/** 士兵数量：2 / 2 / 3。 */
	public static int soldierCount( int barracksLevel ){
		return barracksLevel <= 2 ? 2 : 3;
	}

	/** 士兵生命（M5）：30 / 45 / 60。 */
	public static int soldierHP( int barracksLevel ){
		return barracksLevel <= 1 ? 30 : (barracksLevel == 2 ? 45 : 60);
	}

	/** 士兵伤害（M5）：5~12 / 6~15 / 7~18。 */
	public static int soldierMinDamage( int barracksLevel ){
		return barracksLevel <= 1 ? 5 : (barracksLevel == 2 ? 6 : 7);
	}

	public static int soldierMaxDamage( int barracksLevel ){
		return barracksLevel <= 1 ? 12 : (barracksLevel == 2 ? 15 : 18);
	}

	/** 士兵侦测范围（2026-11-24 用户口径：固定 3 格，攻击距离 1 格在 TowerSoldier 内过滤）。 */
	public static int soldierRange( int barracksLevel ){
		return 3;
	}

	/** 士兵复活回合（M5）：12 / 11 / 10。 */
	public static int soldierReviveTurns( int barracksLevel ){
		int idx = barracksLevel <= 1 ? 0 : (barracksLevel == 2 ? 1 : 2);
		return SOLDIER_REVIVE[idx];
	}

	// ==================== 展示 ====================

	/** 选塔面板的一行说明。 */
	public static String shortDesc( TowerType type ){
		switch (type){
			case SPEAR:
				return "单体物理 " + damageText(type, 1) + "（随楼层提升）· 射程 " + rangeCells(type, 1) + " 格 · 可越墙 · 建造 " + buildTurns(type) + " 回合";
			case CRYSTAL:
				return "锁定后下回合激光（5 段魔法伤害）· 射程 " + rangeCells(type, 1) + " 格";
			case ICE:
				return "锁定后下回合冰炮落下 · 1 圈范围物理伤害 " + minDamage(type, 1) + "~" + maxDamage(type, 1) + " · 无视阻挡";
			case BARRACKS:
				return "召唤 " + soldierCount(1) + " 名士兵 · 士兵近战 · 建造 " + buildTurns(type) + " 回合";
			default:
				return "遗留塔种（仅旧档）";
		}
	}

	public static String damageText( TowerType type, int level ){
		if (type == TowerType.BARRACKS){
			return "士兵 " + soldierMinDamage(level) + "~" + soldierMaxDamage(level);
		}
		int min = minDamage(type, level);
		int max = maxDamage(type, level);
		return min == max ? String.valueOf( min ) : min + "~" + max;
	}

	/** 材料 HUD 文本。 */
	public static String materialSummary( Hero hero ){
		return "木 " + EngineerMaterials.count( hero, WoodMaterial.class )
				+ "　石 " + EngineerMaterials.count( hero, StoneMaterial.class )
				+ "　能 " + EngineerMaterials.energy();
	}
}
