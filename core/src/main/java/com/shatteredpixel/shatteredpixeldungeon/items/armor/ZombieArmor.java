/*
 * 僵尸之甲（2026-11-03）
 *
 * 2 阶布甲：抵挡 0 ~ 3+1×lvl，力量 12（三角数衰减）。
 * - 战斗开始的前 4 回合额外获得抵挡区间 [1+lvl, 4+2×lvl]（每次受击随机 roll，
 *   走 Hero.drRoll 战斗加成段，不进面板）；
 * - 战斗开始判定（用户口径）：与敌对单位相邻 ∪ 受到攻击伤害 ∪ 造成攻击伤害
 *   （见 ZombieLineTracker；不含完全闪避，与克苏鲁甲口径不同）；
 * - 掉落：仅僵尸层（破败城市 RuinedCityLevel，主题判定不按楼层，
 *   试炼局无此主题不掉）出现在所有会掉落 2 阶护甲的地方；
 *   重装僵尸（HeavyZombie）2 阶槽位同池；6 层商店护甲位 20% 概率替换（ShopRoom）；
 * - 购买价比同阶原版护甲高 15%；出售价与同阶原版一致。
 * 开发注释（不入游戏文案）：每级+1最大抵挡值，+1技能的最小抵挡值，+2技能的最大抵挡值。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ZombieArmor extends Armor {

	/** 技能生效的战斗回合数（战斗开始的前 4 回合）。 */
	public static final int SKILL_TURNS = 4;

	{
		image = ItemSpriteSheet.ZOMBIE_ARMOR;
	}

	public ZombieArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 3 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		int req = Math.max( 1, 12 - (int) ((Math.sqrt( 8 * Math.max( 0, lvl ) + 1 ) - 1) / 2) );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		return Math.max( 1, Math.round( vanillaValue() * 1.15f ) );
	}

	//==================== 技能数值（单一来源：info 与 WndUpgrade 共用） ====================

	/** 前 4 回合额外抵挡下界：1 + lvl。 */
	public static int skillMin( int lvl ) {
		return 1 + Math.max( 0, lvl );
	}

	/** 前 4 回合额外抵挡上界：4 + 2×lvl。 */
	public static int skillMax( int lvl ) {
		return 4 + 2 * Math.max( 0, lvl );
	}

	@Override
	public String info() {
		return super.info() + "\n" + Messages.get( this, "effect",
				SKILL_TURNS, skillMin( 0 ), skillMax( 0 ) );
	}
}
