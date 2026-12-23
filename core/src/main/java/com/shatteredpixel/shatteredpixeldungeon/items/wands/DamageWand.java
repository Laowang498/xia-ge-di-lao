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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;

//for wands that directly damage a target
//wands with AOE or circumstantial direct damage count here (e.g. fireblast, transfusion), but wands with indirect damage do not (e.g. corrosion)
public abstract class DamageWand extends Wand{

	public int min(){
		return min(buffedLvl());
	}

	public abstract int min(int lvl);

	public int max(){
		return max(buffedLvl());
	}

	public abstract int max(int lvl);

	public int damageRoll(){
		return damageRoll(buffedLvl());
	}

	public int damageRoll(int lvl){
		return damageRoll(lvl, min(lvl), max(lvl));
	}

	//供伤害区间与 min()/max() 不一致的攻击复用（如黑暗权杖的灌注激光），增伤/强化加成逻辑保持一致
	public int damageRoll(int lvl, int dmgMin, int dmgMax){
		//词条挑战：㊺ 法伤——抬高本杖的伤害区间（本条只出现在 DamageWand 系，故此缝合点即"仅能造成伤害的法杖"）
		dmgMin += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMin(this);
		dmgMax += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMax(this);
		//恶魔法师常驻被动（+2 下限 / +6 上限）与「邪恶碎片」永久上限加成
		if (Dungeon.hero != null && curUser == Dungeon.hero
				&& Dungeon.hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.EVIL_MAGE){
			dmgMin += com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.wandMinBonus( Dungeon.hero );
			dmgMax += com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.wandMaxBonus( Dungeon.hero );
		}
		int dmg = Hero.heroDamageIntRange(dmgMin, dmgMax);
		WandEmpower emp = Dungeon.hero.buff(WandEmpower.class);
		if (emp != null){
			dmg += emp.dmgBoost;
			emp.left--;
			if (emp.left <= 0) {
				emp.detach();
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.75f, 1.2f);
		}
		if (Dungeon.hero != null && curUser == Dungeon.hero){
			dmg += com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects
					.rollAmethystMagicBonus(Dungeon.hero);
			float herbMult = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects
					.consumeHerbMagicMult(Dungeon.hero);
			if (herbMult != 1f){
				dmg = Math.max(1, Math.round(dmg * herbMult));
			}
			if (dmg < 0) dmg = 0;
		}
		return dmg;
	}

	@Override
	public String statsDesc() {
		int[] r = damageRangeForDesc();
		return Messages.get(this, "stats_desc", r[0], r[1]);
	}

	/** 伤害法杖命中（供精灵魔法石·生长魔法词条统一挂载）。 */
	@Override
	protected void wandProc(com.shatteredpixel.shatteredpixeldungeon.actors.Char target, int chargesUsed) {
		super.wandProc(target, chargesUsed);
		if (target != null && curUser instanceof Hero) {
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
					.onDamageWandHit((Hero) curUser, target);
			//阎魔之心：远程命中沿路径点火
			if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
					com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart.class)) {
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.EnmaHeartFire
						.tryRangedFire((Hero) curUser, target);
			}
		}
	}

	@Override
	public String upgradeStat1(int level) {
		return min(level) + "-" + max(level);
	}

	/**
	 * 描述用伤害区间（鉴定后为「实际伤害」）：
	 *  - 鉴定后：基础 min()/max() + 法伤词条，再 × 法术增幅（词条·法术增幅 + 大魔法师之帽），与结算同源；
	 *  - 未鉴定：0 级基础数值 min(0)/max(0)，不泄露等级与词条。
	 * 仅读取既有数值，不消耗随机数、无副作用；只在描述构建（变化事件）时调用，不进逐帧路径。
	 */
	protected int[] damageRangeForDesc(){
		if (!isIdentified()){
			return new int[]{ min(0), max(0) };
		}
		int aMin = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMin( this );
		int aMax = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMax( this );
		float mult = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicMultiplier();

		//恶魔法师被动 / 邪恶碎片加成（与结算同源）
		int evilMin = 0;
		int evilMax = 0;
		if (Dungeon.hero != null
				&& Dungeon.hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.EVIL_MAGE){
			evilMin = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.wandMinBonus( Dungeon.hero );
			evilMax = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.wandMaxBonus( Dungeon.hero );
		}

		int tMin = Math.max(0, Math.round( (min() + evilMin + aMin) * mult ));
		int tMax = Math.max(0, Math.round( (max() + evilMax + aMax) * mult ));
		if (tMax < tMin) tMax = tMin;
		return new int[]{ tMin, tMax };
	}
}
