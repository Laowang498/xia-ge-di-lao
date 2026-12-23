/*
 * 震地卷轴（家园配置）：替换探地卷轴。
 *
 * 阅读后引发全图地震：
 *  - 对除英雄外的全图单位造成物理环境伤害（不引发仇恨，但会打醒敌人）；
 *  - 按距离麻痹：相邻 3 回合、2~3 格 2 回合、更远 1 回合；
 *  - 伤害相邻最高、距离 ≥7 格最低；
 *  - 掀开全图土堆与墓碑并结算正常掉落，墓碑不生成鬼魂。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class ScrollOfEarthquake extends HomeScroll {

	{
		//正式图标审核通过前，暂用探地卷轴符文占位
		image = ItemSpriteSheet.SCROLL_KAUNAN + 7;
	}

	@Override
	public void doRead(){
		detach( curUser.belongings.backpack );
		identify();

		quake( curUser );

		Sample.INSTANCE.play( Assets.Sounds.READ );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		readAnimation();
	}

	private void quake( Hero hero ){
		if (Dungeon.level == null) return;

		int depth = Math.max( 1, Dungeon.depth );
		float min = 3f + depth * 0.2f;
		float max = 10f + depth * 0.3f;
		QuakeSource source = new QuakeSource();

		//单位快照：伤害/状态结算可能改变 Actor 列表
		ArrayList<Char> targets = new ArrayList<>();
		for (Actor a : Actor.all()){
			if (a instanceof Char){
				Char ch = (Char) a;
				if (ch == hero || !ch.isAlive() || ch.pos < 0) continue;
				targets.add( ch );
			}
		}

		for (Char ch : targets){
			if (!ch.isAlive()) continue;
			int d = Dungeon.level.distance( hero.pos, ch.pos );
			//相邻取最大伤害，距离 ≥7 格取最小伤害，中间线性
			float t = Math.min( 1f, Math.max( 0f, (d - 1) / 6f ) );
			int dmg = Math.max( 1, Math.round( max - (max - min) * t ) );
			ch.damage( dmg, source );

			if (!ch.isAlive()) continue;
			float turns = d <= 1 ? 3f : d <= 3 ? 2f : 1f;
			Buff.prolong( ch, Paralysis.class, turns );

			if (Dungeon.level.heroFOV[ch.pos]){
				CellEmitter.get( ch.pos ).burst( Speck.factory( Speck.ROCK ), 4 );
			}
		}

		//全图土堆/墓碑：正常掉落，不生成鬼魂、不计成就
		for (Heap heap : new ArrayList<>( Dungeon.level.heaps.valueList() )){
			heap.quakeOpen( hero );
		}

		Camera.main.shake( 6f, 0.5f );
	}

	/** 地震环境伤害标记：非英雄/非法杖/非护甲技能，不触发仇恨。 */
	public static class QuakeSource {}

	@Override
	public Class<? extends Scroll> baseClass(){
		return ScrollOfMagicMapping.class;
	}

	@Override
	public int configIcon(){
		return ItemSpriteSheet.SCROLL_KAUNAN + 7;
	}

	@Override
	public boolean isKnown(){
		return !homeDrop || super.isKnown();
	}

	@Override
	public void reset(){
		super.reset();
		if (!homeDrop) image = ItemSpriteSheet.SCROLL_KAUNAN + 7;
	}

	@Override
	public int value(){
		return isKnown() ? 50 * quantity : super.value();
	}

	@Override
	public int energyVal(){
		return 6 * quantity;
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ ScrollOfMagicMapping.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = ScrollOfEarthquake.class;
			outQuantity = 1;
		}
	}
}
