/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 臻冰之棒（HailIceRod）——变怪物挑战·雪山大脚怪形态的专属武器（2026-10-19 新增）。
 *
 * 用户口径（CONSENSUS §2.4 / DESIGN §2.10）：
 *  · 5 阶近战武器：基础伤害 12~42、力量需求 10；
 *  · 每级 +1 最小伤害、+5 最大伤害；
 *  · 自带原版「寒霜附魔（Chilling）」，且**不可被其它附魔覆盖**；
 *  · 只作怪物专属武器，**不进任何掉落池/嬗变池/商店/宝箱**（同黑暗之剑：不加入任何 WEP_Tn 池即可）。
 * 描述：千年神冰构筑而成的棒子，据说永远不会融化。其核心接近绝对零度。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class HailIceRod extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.HAIL_ICE_ROD;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.9f;

		tier = 5;

		//自带冰霜附魔（原版 Chilling）：构建即挂载，玩家无法通过任何方式去掉/覆盖
		enchantment = new Chilling();
	}

	/** 最低伤害 = 12 + 等级。 */
	@Override
	public int min( int lvl ){
		return 12 + Math.max( 0, lvl );
	}

	/** 最高伤害 = 42 + 等级×5。 */
	@Override
	public int max( int lvl ){
		return 42 + Math.max( 0, lvl ) * 5;
	}

	/** 力量需求恒为 10（怪物专属武器，不随等级变化）。 */
	@Override
	public int STRReq( int lvl ){
		return 10;
	}

	/**
	 * 附魔入口覆写：**只保留自带的冰霜附魔**。
	 * 任何试图写入非 Chilling 附魔的请求（附魔卷轴 / 随机附魔 / 嬗变等）都会被忽略，
	 * 保证"自带且不可覆盖"。
	 */
	@Override
	public Weapon enchant( Weapon.Enchantment ench ){
		if (ench instanceof Chilling){
			return super.enchant( ench );
		}
		//请求覆盖为其它附魔：忽略本次请求，并把附魔恢复为自带的冰霜附魔
		if (!(enchantment instanceof Chilling)){
			enchantment = new Chilling();
		}
		return this;
	}
}
