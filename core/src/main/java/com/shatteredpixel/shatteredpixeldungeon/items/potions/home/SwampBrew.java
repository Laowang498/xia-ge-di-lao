/*
 * 家园药水：沼泽合剂（SwampBrew）。
 *
 * 配方：沼泽药水 + 15 炼金能量。
 * 投掷/饮用：在目标格释放 3 范围沼泽 15 回合，并在 3 回合后召唤沼泽巨兽。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampBeastSpawnBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class SwampBrew extends Brew {

	{
		//2026-11-23 第四期：接入已审核专属图标（image 为主图集索引，icon 是 8×8 小图标，不可混用）
		image = ItemSpriteSheet.HOME_POTION_SWAMP_BREW;
		stackable = true;
	}

	@Override
	public void reset(){
		super.reset();
		//Potion.reset 会把未进入药水外观表的物品重置成 POTION_CRIMSON，这里恢复专属图标
		image = ItemSpriteSheet.HOME_POTION_SWAMP_BREW;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_DRINK );
		return actions;
	}

	@Override
	public String defaultAction(){
		return AC_CHOOSE;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		release( hero.pos );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
		release( cell );
	}

	private void release( int cell ){
		Hero caster = curUser != null ? curUser : Dungeon.hero;
		SwampFieldBuff.apply( caster, cell, 0, 3, HomePotionEffects.potionMultiplier() );
		SwampBeastSpawnBuff.apply( caster, cell );
	}

	@Override
	public int value(){
		return quantity * 80;
	}

	@Override
	public int energyVal(){
		return quantity * 15;
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ SwampPotion.class };
			inQuantity = new int[]{ 1 };
			cost = 15;
			output = SwampBrew.class;
			outQuantity = 1;
		}
	}
}
