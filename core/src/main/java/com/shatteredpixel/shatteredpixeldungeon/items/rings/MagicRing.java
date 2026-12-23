/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 魔法戒指：激发佩戴者的魔法知识，使其魔法更纯粹。
 * - 佩戴时魔法伤害提升：基础 +10%，每级 +10%（诅咒为负等级则相应降低，下限 0 倍率）
 * - 法杖联动（佩戴时）：
 *   ① 酸蚀法杖初始伤害 = 2 + 戒指等级（替换法杖等级口径）
 *   ② 注魂法杖回馈护盾 = 5 + 戒指等级（替换）
 *   ③ 再生法杖：释放后草丛中的敌人至少被禁锢 2 回合
 *   ④ 锁链法杖最大储存充能 +1（0级时从 1 变 2，封顶 10 不变）
 *   ⑤ 亡灵灯笼每次成功释放技能后返还 10% 充能
 * - 第 13 种宝石外观"月光石"（moonstone），避免 ItemStatusHandler 标签池耗尽崩溃。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class MagicRing extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_MAGIC;
		buffClass = Magic.class;
	}

	/** wornLevel() 的"未佩戴"返回值 */
	public static final int NO_RING = Integer.MIN_VALUE;

	/**
	 * 佩戴中的魔法戒指字面等级（诅咒为负）。
	 * 用于法杖联动数值"2 + 戒指等级""5 + 戒指等级"等（与描述文本口径一致，非 +1 的戒指加成口径）。
	 * 未佩戴返回 NO_RING。
	 */
	public static int wornLevel(){
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return NO_RING;
		Ring r = Dungeon.hero.belongings.ring();
		if (r instanceof MagicRing) return ((MagicRing) r).level();
		KindofMisc m = Dungeon.hero.belongings.misc();
		if (m instanceof MagicRing) return ((MagicRing) m).level();
		return NO_RING;
	}

	/** 是否佩戴着魔法戒指 */
	public static boolean isWorn(){
		return wornLevel() != NO_RING;
	}

	/**
	 * 魔法伤害倍率：基础 +10%，戒指每级再 +10%（沿用戒指基类加成口径：+0 级即 +10%）。
	 * 诅咒戒指为负加成 → 倍率低于 1（降低魔法伤害）；下限 0。
	 */
	public static float magicMultiplier( Char target ){
		if (target == null) return 1f;
		int bonus = getBuffedBonus( target, Magic.class );
		return Math.max( 0f, 1f + 0.1f * bonus );
	}

	@Override
	public String statsInfo() {
		if (isIdentified()){
			String info = Messages.get(this, "stats", 10 * soloBuffedBonus());
			if (isEquipped(Dungeon.hero) && soloBuffedBonus() != combinedBuffedBonus(Dungeon.hero)){
				info += "\n\n" + Messages.get(this, "combined_stats", 10 * combinedBuffedBonus(Dungeon.hero));
			}
			return info;
		} else {
			return Messages.get(this, "typical_stats", 10);
		}
	}

	public String upgradeStat1(int level){
		if (cursed) level = Math.min(-1, level-3);
		return (10 * (level+1)) + "%";
	}

	@Override
	protected RingBuff buff( ) {
		return new Magic();
	}

	public class Magic extends RingBuff {
	}
}