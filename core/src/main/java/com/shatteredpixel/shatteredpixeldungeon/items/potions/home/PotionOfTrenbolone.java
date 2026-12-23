/*
 * 群勃龙药剂（家园配置）：替换力量药剂。
 *
 * 每次饮用 +3 永久基础力量，可叠加；最后一次饮用后的 550 回合为增益期，
 * 之后每 300 回合按层数扣减力量，最低到 10。
 * 增益期间再次饮用：流失 30% 当前生命、获得 20 回合易伤，但仍会获得力量并重置计时。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrenboloneBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class PotionOfTrenbolone extends HomePotion {

	{
		unique = true;
		talentFactor = 2f;
	}

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfStrength.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();

		//增益期间再次饮用：先结算过量惩罚（真实流失、不致死）
		TrenboloneBuff existing = hero.buff( TrenboloneBuff.class );
		if (existing != null){
			int loss = Math.max( 1, Math.round( hero.HP * 0.30f ) );
			int actual = Math.min( loss, Math.max( 0, hero.HP - 1 ) );
			if (actual > 0){
				hero.HP -= actual;
				if (hero.sprite != null){
					hero.sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( actual ) );
				}
			}
			Buff.prolong( hero, Vulnerable.class, 20f );
			GLog.n( Messages.get( this, "overdose", actual ) );
		}

		hero.STR += 3;
		if (hero.sprite != null){
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "3", FloatingText.STRENGTH );
		}

		if (Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.GREAT_MAGE_HAT ) ){
			GLog.p( "大魔法师之帽：力量已固定为10，溢出力量 +3（当前法术增幅 "
					+ com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.greatMageHatAmpPercent() + "%）" );
		} else {
			GLog.p( Messages.get( this, "msg", hero.STR() ) );
		}

		Badges.validateStrengthAttained();
		Badges.validateDuelistUnlock();
		Badges.validateStrongmanUnlock();

		TrenboloneBuff b = Buff.affect( hero, TrenboloneBuff.class );
		b.addStack();
	}

	@Override
	public int value(){
		return isKnown() ? 62 * quantity : super.value();
	}

	@Override
	public int energyVal(){
		return isKnown() ? 10 * quantity : super.energyVal();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfStrength.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = PotionOfTrenbolone.class;
			outQuantity = 1;
		}
	}
}
