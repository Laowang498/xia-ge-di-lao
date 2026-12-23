/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 协助请求器：使用后在周围 2 范围空格召唤 3 个友军（持盾战士村民/战士村民/精灵弓箭手）。
 * - 召唤物沿用围攻事件现有属性与 AI（SiegeAllyMob），阵营 ALLY，只在本层协助作战（不跨层跟随）；
 * - 使用消耗物品 1 件 + 1 回合；空位不足时按可用位置尽量召唤并提示。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorVillager;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class AssistCaller extends Item {

	{
		image = ItemSpriteSheet.ASSIST_CALLER;

		stackable = true;

		defaultAction = AC_USE;

		bones = false;
	}

	private static final String AC_USE = "USE";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_USE)) {

			curUser = hero;

			//周围 2 范围空格（复刻召唤范式：寻路距离图 → 排除被占用/深坑格）
			PathFinder.buildDistanceMap( hero.pos, BArray.not( Dungeon.level.solid, null ), 2 );
			ArrayList<Integer> spawnPoints = new ArrayList<>();
			for (int i = 0; i < PathFinder.distance.length; i++){
				if (PathFinder.distance[i] < Integer.MAX_VALUE
						&& Dungeon.level.insideMap(i)
						&& Actor.findChar(i) == null
						&& !Dungeon.level.pit[i]){
					spawnPoints.add(i);
				}
			}

			//召唤顺序：持盾战士村民 → 战士村民 → 精灵弓箭手
			Mob[] summons = new Mob[]{ new ShieldVillager(), new WarriorVillager(), new ElfArcher() };
			int summoned = 0;
			for (Mob mob : summons){
				if (spawnPoints.isEmpty()){
					break;
				}
				//随机取一个空位，保证三个单位落点分散
				int cell = spawnPoints.remove( com.watabou.utils.Random.Int( spawnPoints.size() ) );
				mob.pos = cell;
				GameScene.add( mob );
				Dungeon.level.occupyCell( mob );
				CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 6 );
				summoned++;
			}

			if (summoned > 0){
				Sample.INSTANCE.play( Assets.Sounds.ZAP );
				GLog.p( Messages.get(this, "summoned", summoned) );
			} else {
				GLog.w( Messages.get(this, "no_space") );
			}

			consumeOne( hero );
		}
	}

	/** 消耗 1 件（叠放数量减一，减到 0 则从背包移除）并消耗 1 回合 */
	//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
	//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
	private void consumeOne( Hero hero ){
		if (quantity() > 1){
			quantity( quantity() - 1 );
			updateQuickslot();
		} else {
			detach( hero.belongings.backpack );
		}
		hero.spendAndNext( 1f );
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 1000 * quantity;
	}
}