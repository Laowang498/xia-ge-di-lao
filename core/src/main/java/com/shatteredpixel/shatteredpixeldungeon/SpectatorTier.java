package com.shatteredpixel.shatteredpixeldungeon;

/**
 * 观察者模式（惊天大变）怪物 / 陷阱品级（2026-10-10 玩家设定）。
 *
 * 四档：普通(白) / 优秀(绿) / 精品(蓝) / 史诗(紫)；橙色「传说」预留，本次不用。
 *
 * 用途：
 *   ① 配装目录 / 掉落演出 / 图鉴的颜色与文案；
 *   ② 箱子的掉落难度（品级越高越难掉，见 {@link SpectatorDrop}）；
 *   ③ 解锁体系（默认解锁的怪/陷阱都是普通品级；优秀及以上要靠箱子掉落+花园种出解锁）。
 */
public enum SpectatorTier {

	COMMON(   "普通", 0xFFFFFF ),   //白
	UNCOMMON( "优秀", 0x00E000 ),   //绿
	RARE(     "精品", 0x2E9BF0 ),   //蓝
	EPIC(     "史诗", 0xB44CE0 ),   //紫
	LEGENDARY("传说", 0xFF8800 );  //橙（2026-10-10 玩家口径：图鉴五级分类启用；掉落显式数组不含它，行为零变化）

	/** 显示名（中文） */
	public final String label;
	/** 光效 / 名字颜色 */
	public final int color;

	SpectatorTier( String label, int color ) {
		this.label = label;
		this.color = color;
	}

	/** 存档用短名（枚举名即短名，序列化直接用 name()）。 */
	public static SpectatorTier byName( String s ) {
		for (SpectatorTier t : values()) {
			if (t.name().equals( s )) return t;
		}
		return COMMON;
	}
}