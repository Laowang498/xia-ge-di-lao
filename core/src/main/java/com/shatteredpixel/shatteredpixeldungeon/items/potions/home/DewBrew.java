/*
 * 露水魔药（2026-11-23，家园第四期）：替换水爆魔药。
 *
 * 口径（用户确认）：
 *  - 破裂时原地迸发高压水浪，击退半径 1 内所有单位 3 格，但不产生水流；
 *  - 被击退单位若撞墙，受到自身最大生命 5% 的真实伤害；不可击退的单位不受影响；
 *  - 半径 1 的空格落下露珠，最多 9 颗（无物品、无单位才落，不足可少落）；
 *  - 浸湿陷阱使其失效，扑灭火焰；
 *  - 合成方式与水爆魔药相同，但每次合成产出 4 个。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DewBrew extends HomeBrew {

	private static final int OUT_QUANTITY = 4;
	private static final int KNOCKBACK = 3;
	private static final int DEW_COUNT = 9;

	{
		talentChance = 1/(float)OUT_QUANTITY;
	}

	@Override
	protected Class<? extends Potion> homeBase(){
		return AquaBrew.class;
	}

	@Override
	public void shatter( int cell ){
		if (Dungeon.level.heroFOV[cell]){
			if (!isKnown()) identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS, 1f, 0.8f );
			Splash.at( cell, 0x9fe8ff, 120 );
		}

		//半径 1：浸湿陷阱、扑灭火焰、冲掉燃烧/黏液
		ArrayList<Integer> area = new ArrayList<>();
		PathFinder.buildDistanceMap( cell, BArray.not( Dungeon.level.solid, null ), 2 );
		for (int i = 0; i < PathFinder.distance.length; i++){
			if (PathFinder.distance[i] >= 2) continue;   //距离 0/1
			area.add( i );
			splash( i );
			Trap t = Dungeon.level.traps.get( i );
			if (t != null && t.active){
				t.disarm();
			}
		}

		//击退（撞墙 5% 最大生命真实伤害；不可击退者跳过）
		knockBack( cell );

		//露珠：只落无物品、无单位的空格，最多 9 颗（女巫 ×1.5）
		int maxDew = Math.max( 1, Math.round( DEW_COUNT * HomePotionEffects.potionMultiplier() ) );
		int dropped = 0;
		for (int c : area){
			if (dropped >= maxDew) break;
			if (Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (Dungeon.level.heaps.get( c ) != null) continue;
			Heap heap = Dungeon.level.drop( new Dewdrop(), c );
			if (heap.sprite != null) heap.sprite.drop( cell );
			dropped++;
		}
		if (dropped > 0){
			GLog.i( Messages.get( this, "dewdrops", dropped ) );
		}
	}

	private void knockBack( int cell ){
		Char center = Actor.findChar( cell );
		if (center != null){
			int dir = randomFreeNeighbour( cell );
			if (dir != -1){
				knock( center, cell, cell + dir );
			}
		}
		for (int d : PathFinder.NEIGHBOURS8){
			int n = cell + d;
			if (n < 0 || n >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar( n );
			if (ch == null || ch == center){
				continue;
			}
			knock( ch, cell, n );
		}
	}

	private int randomFreeNeighbour( int cell ){
		ArrayList<Integer> dirs = new ArrayList<>();
		for (int d : PathFinder.NEIGHBOURS8){
			int c = cell + d;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.solid[c]) dirs.add( d );
		}
		if (dirs.isEmpty()) return -1;
		return Random.element( dirs );
	}

	private void knock( Char ch, int from, int to ){
		if (ch == null || !ch.isAlive()){
			return;
		}
		//不可击退：定身 / 不可移动
		if (ch.rooted || Char.hasProp( ch, Char.Property.IMMOVABLE )){
			return;
		}

		Ballistica trajectory = new Ballistica( from, to, Ballistica.MAGIC_BOLT );
		//3 格内遇到障碍 -> 判定撞墙
		boolean collided = trajectory.dist < KNOCKBACK;

		WandOfBlastWave.throwChar( ch, trajectory, KNOCKBACK, false, false, this );

		if (collided && ch.isAlive()){
			int dmg = Math.max( 1, Math.round( ch.HT * 0.05f ) );
			ch.trueDamageFloat = true;
			try {
				ch.damage( dmg, this );
			} finally {
				ch.trueDamageFloat = false;
			}
		}
	}

	@Override
	public int value(){
		return (int)(60 * (quantity/(float)OUT_QUANTITY));
	}

	@Override
	public int energyVal(){
		return (int)(12 * (quantity/(float)OUT_QUANTITY));
	}

	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{PotionOfStormClouds.class};
			inQuantity = new int[]{1};

			cost = 8;

			output = DewBrew.class;
			outQuantity = OUT_QUANTITY;
		}
	}
}
