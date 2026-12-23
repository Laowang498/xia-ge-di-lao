/*
 * 「词条限制」（时间领主 · 第二次战斗 / 古神 · 困难词条模式 施加）。
 *
 * 效果：暂时把**玩家手持武器 / 护甲 / 神器位**上的所有词条数值变为 0，持续指定回合数后自动还原。
 *
 * 稳定性设计（玩家口径：必须确保"到点精确还原"，考虑各种情况）：
 *   采用「读时抑制」——不修改任何物品数据、不改任何字段，
 *   仅在词条读取的唯一漏斗 AffixStats.val(Item, Affix) 开头返回 0。
 *   因此 buff 消失即精确还原，天然覆盖：读档、换装（穿戴/卸下）、多件词条叠加、
 *   死亡、换层、法杖内嵌魔杖载体等所有情况，绝无"还原失败"风险。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class AffixSuppress extends Buff {

	/** 默认持续回合数（玩家口径：10 回合）。 */
	public static final int DEFAULT_TURNS = 10;

	private int turns = DEFAULT_TURNS;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 施加 / 刷新：使目标身上的词条限制持续 turns 个回合（重复施加取刷新，不叠加）。 */
	public static void applyTo( Char ch, int turns ) {
		if (ch == null) return;
		AffixSuppress b = Buff.affect( ch, AffixSuppress.class );
		b.turns = Math.max( 1, turns );
	}

	/** 是否正被抑制：英雄身上的该 buff 生效中。供 AffixStats 读取（只对英雄生效）。 */
	public static boolean active() {
		Char hero = Dungeon.hero;
		return hero != null && hero.buff( AffixSuppress.class ) != null;
	}

	@Override
	public boolean act() {
		//目标已死亡/移除：直接消散（不结算，避免野指针）
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}
		turns--;
		if (turns <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.max( 0, turns ) );
	}

	//名称/描述硬编码中文：本 buff 无 messages 词条，避免出现 !!!NO TEXT FOUND!!!（玩家规范）
	@Override
	public String name() {
		return "词条限制";
	}

	@Override
	public String desc() {
		return "你的武器与装备的词条之力被封禁：所有词条数值暂时归零，剩余 "
				+ Math.max( 0, turns ) + " 回合。";
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.contains( TURNS ) ? bundle.getInt( TURNS ) : DEFAULT_TURNS;
	}
}