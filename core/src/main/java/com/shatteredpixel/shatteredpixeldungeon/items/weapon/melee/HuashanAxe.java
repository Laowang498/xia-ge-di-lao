/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 华山力斧：5 阶近战武器（斧）。
 * 基础伤害 15~50、力量需求 22（首次升级 -1，此后每 3 级 -1，至少 10）；每级 +6 最大伤害 +1 最小伤害。
 * 特性：无视敌人 80% 防御（比例削减 DR）；命中持盾单位时直接摧毁其盾牌。
 * 精准（ACC x1.15）；缓慢（DLY 0.8）。
 * 来源：营地 1200 金币解锁后进入 5 阶掉落池（权重比常规 5 阶低 20%）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class HuashanAxe extends MeleeWeapon {

	public static final float ARMOR_BREAK_PERCENT = 0.80f;

	{
		image = ItemSpriteSheet.HUASHAN_AXE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.9f;

		tier = 5;
		ACC = 1.15f;
		DLY = 0.8f;
	}

	@Override
	public int min( int lvl ) {
		return 15 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		return 50 + 6 * Math.max(0, lvl);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = (lvl <= 0) ? 22 : (22 - 1 - lvl / 3);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	@Override
	public String statsInfo(){
		return Messages.get(this, "stats_desc", Math.round(ARMOR_BREAK_PERCENT * 100f));
	}

	@Override
	public String targetingPrompt(){
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target){
		int dmgBoost = augment.damageFactor(5 + Math.round(1.5f * buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo(){
		int dmgBoost = levelKnown ? 5 + Math.round(1.5f * buffedLvl()) : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.round(1.5f * level);
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}
}