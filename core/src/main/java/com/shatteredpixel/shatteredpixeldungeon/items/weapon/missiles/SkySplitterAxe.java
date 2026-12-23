/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 开天双刃巨斧（5阶投掷武器）
 * - 数值：12~30，力量需求19（标准17+2）；每级+1最小/+7最大
 * - 耐久：每件使用15次（baseUses=15）；每级耐久上限+6；升级重置耐久（预填新上限）
 * - 只能堆叠一个（defaultQuantity=1；不同来源的 setID 不同本就不互相合并）
 * - 正常使用无视攻速：castDelay 恒为1回合（模式类零回合分支保留）
 * - 无视盾牌的投掷物削减：先对盾池固定200点，盾存活则本次伤害全额扣盾，
 *   盾碎则落本体（见各持盾怪 tryBlockRanged / ShieldPool）
 * - 无视50%防御 + 生效防御<5必定暴击（见 Char.attack）
 * - 价格：购买价×1.3、出售价×1.15
 */
public class SkySplitterAxe extends MissileWeapon {

	{
		image = ItemSpriteSheet.SKY_SPLITTER_AXE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.8f;

		tier = 5;
		baseUses = 15;
	}

	/** 每级耐久上限成长值 */
	public static final int DURABILITY_CAP_PER_LEVEL = 6;

	/** 对盾牌的固定伤害（无视投掷物削减比例） */
	public static final int FLAT_SHIELD_DAMAGE = 200;

	/** 无视防御比例（50%） */
	public static final float ARMOR_IGNORE_PCT = 0.5f;

	/** 生效防御低于该值时必定暴击 */
	public static final int CRIT_DR_THRESHOLD = 5;

	@Override
	public int min(int lvl) {
		return 12 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 30 + 7 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		//标准5阶投掷（17）+2 → 19
		return super.STRReq(lvl) + 2;
	}

	@Override
	public float maxDurability() {
		return maxDurability( Math.max( 0, trueLevel() ) );
	}

	@Override
	public float maxDurability( int trueLvl ) {
		return MAX_DURABILITY + durabilityAffixBonus() + DURABILITY_CAP_PER_LEVEL * Math.max( 0, trueLvl );
	}

	@Override
	public int defaultQuantity() {
		return 1;
	}

	@Override
	public Item upgrade( boolean enchant ) {
		if (!bundleRestoring) {
			//升级重置耐久：预填到升级后的新上限（等级在 super.upgrade 中+1）
			durability = maxDurability() + DURABILITY_CAP_PER_LEVEL;
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		//thrown weapons don't get curse weakened
		boolean wasCursed = cursed;
		super.upgrade( enchant );
		if (wasCursed && hasCurseEnchant()){
			cursed = wasCursed;
		}
		return this;
	}

	@Override
	public Item upgrade() {
		if (!bundleRestoring) {
			durability = maxDurability() + DURABILITY_CAP_PER_LEVEL;
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		return super.upgrade();
	}

	@Override
	public float castDelay( Char user, int cell ) {
		float f = super.castDelay( user, cell );
		//模式类零回合分支（狙击守卫免费首投/急速转移等）保持原样
		if (f == 0f) return 0f;
		//困惑之眼：按固定1回合为基准重算强制攻速（其余攻速修正一律无视）
		Char aim = Actor.findChar( cell );
		if (aim != null && aim != user){
			return ConfusionEye.forcedDelay( user, 1f );
		}
		//开天双刃巨斧：正常使用无视攻速，固定消耗1回合
		return 1f;
	}

	//购买价（×1.3）与出售价（×1.15）倍率不同，分别在 Shopkeeper.sellPrice / playerSellValue 中处理，
	//value() 保持标准值（5阶投掷物基准）
}
