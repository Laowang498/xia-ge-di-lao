/*
 * 钻地卷轴（2026-11-23，家园第四期）：替换探地卷轴。
 *
 * 口径（用户确认）：
 *  - 使用后钻入地下，不可选取、不可见（隐身），至多 10 回合（BOSS 战 5 回合），期间完全免疫伤害；
 *  - 期间不能移动 / 攻击 / 使用物品；
 *  - 悬崖上使用：无视飞行直接坠崖（卷轴消耗）；
 *  - 水面或木板上使用：拒绝使用且不消耗。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burrowed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class ScrollOfDigging extends HomeScroll {

	{
		image = ItemSpriteSheet.SCROLL_DIGGING;
	}

	@Override
	public void doRead(){
		Hero hero = curUser;
		int pos = hero.pos;

		//悬崖：无视飞行直接坠崖（卷轴消耗）
		if (Dungeon.level.pit[pos]){
			detach( hero.belongings.backpack );
			identify();
			Sample.INSTANCE.play( Assets.Sounds.READ );
			Buff.detach( hero, Levitation.class );
			GLog.w( Messages.get( this, "chasm" ) );
			Chasm.heroFall( pos );
			return;
		}

		//水面 / 木板：无法钻入，拒绝使用且不消耗
		int terr = Dungeon.level.map[pos];
		if (terr == Terrain.WATER || terr == Terrain.EMPTY_SP){
			GLog.w( Messages.get( this, "no_ground" ) );
			return;
		}

		detach( hero.belongings.backpack );
		identify();
		Sample.INSTANCE.play( Assets.Sounds.READ );

		int turns = Dungeon.bossLevel() ? Burrowed.BOSS_DURATION : Burrowed.DURATION;
		//readAnimation 会 dispel 隐身，必须先播放动画再钻地
		readAnimation();
		Burrowed.burrow( hero, turns );
		GLog.i( Messages.get( this, "burrow", turns ) );
	}

	@Override
	public Class<? extends Scroll> baseClass(){
		return ScrollOfMagicMapping.class;
	}

	@Override
	public int configIcon(){
		return ItemSpriteSheet.SCROLL_DIGGING;
	}

	@Override
	public void reset(){
		super.reset();
		if (!homeDrop) image = ItemSpriteSheet.SCROLL_DIGGING;
	}

	@Override
	public int value(){
		return isKnown() ? 40 * quantity : super.value();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ ScrollOfMagicMapping.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = ScrollOfDigging.class;
			outQuantity = 1;
		}
	}
}
