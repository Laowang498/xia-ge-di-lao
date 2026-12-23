/*
 * 家园系统：人机家园命名。
 *
 * 词库固定映射（与已批准布置图完全一致）：同 index 恒定同名，无随机。
 * 名字 2~8 字，满足 RaidProfile.valid。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid.bot;

public final class BotHomeNames {

	private BotHomeNames(){}

	private static final String[] PREFIX = {
			"铁壁", "夜鸦", "灰烬", "霜狼", "苍岚", "赤鳞", "幽泉", "雷鸣", "沉沙", "孤峰",
			"黑石", "白霜", "血鸦", "流云", "裂谷", "翠风", "寒鸦", "怒涛", "曜日", "暗藤",
			"断崖", "疾风", "熔岩", "荒原", "古木", "惊雷", "落霞", "鸣沙", "叠嶂", "惊涛" };

	private static final String[] SUFFIX = {
			"营地", "要塞", "据点", "庄园", "堡垒", "哨站", "山寨", "工坊", "城寨", "关隘" };

	/** 固定映射：prefix[(i*7+3)%30] + suffix[(i*3+1)%10]。 */
	public static String of( int index ){
		return PREFIX[(index * 7 + 3) % PREFIX.length] + SUFFIX[(index * 3 + 1) % SUFFIX.length];
	}
}
