/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 海神三叉戟系（不完整的海神三叉戟 / 海神三叉戟）共用工具：
 *   - 投掷后返回自身（三档降级，绝不销毁）：武器槽空 → 立刻装备；否则 → 入背包；背包满 → 落回脚下。
 *     （范式来源：MobTalentFuncs.SpearCircleBack.returnSpear / SectArtifact.returnToOwner）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;

public class TridentFuncs {

	/** 投掷后返回持有者：武器槽空 → 立刻装备；否则 → 入背包；背包满 → 落回脚下（绝不销毁）。 */
	public static void returnToOwner( Hero hero, Item it ){
		if (hero == null || it == null || hero.belongings == null) return;

		//武器槽空 → 立刻装备（与 SpearCircleBack 同口径）
		//⚠ 必须遵守空手道护甲（MartialRobe/跆拳道黑袍）的武器槽锁：
		//锁定期间直接赋值 weapon 会绕过 KindOfWeapon.doEquip 的判定，导致三叉戟扔出后自动装回。
		boolean weaponSlotLocked = hero.belongings.armor()
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MartialRobe;
		if (it instanceof KindOfWeapon && hero.belongings.weapon == null && !weaponSlotLocked){
			hero.belongings.weapon = (KindOfWeapon) it;
			((KindOfWeapon) it).activate( hero );
			hero.updateHT( false );
			Item.updateQuickslot();
			return;
		}
		//入背包
		if (it.collect( hero.belongings.backpack )){
			Item.updateQuickslot();
			return;
		}
		//背包满 → 落回脚下
		if (Dungeon.level != null){
			Dungeon.level.drop( it, hero.pos ).sprite.drop();
		}
	}
}
