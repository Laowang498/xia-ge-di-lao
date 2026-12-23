/*
 * 地牢怪物掉落家园资源。
 *
 * 生效模式：主线地牢 / 试炼之地 / 宝可梦模式。
 * 只对「楼层生成时已在场」的初始怪生效：非召唤物、非分裂/后刷、非 BOSS/次级 BOSS。
 * 普通初始怪 1%，图鉴稀有怪 3%；命中后等概率掉木/石/食/铁。
 * 每日上限只在这里通过 HomeData.dropGain 施加，不影响家园内部收益。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SummonTags;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.watabou.utils.Random;

public final class HomeDropHooks {

	private HomeDropHooks(){}

	/** 三个目标模式；观察者/地牢之弈等独立模式不生效。 */
	public static boolean modeEnabled(){
		if (TrialMode.active || PokemonMode.active) return true;
		return !SpectatorMode.active
				
				
				&& !DungeonChessMode.active;
	}

	/** 楼层生成尾段：给初始怪打家园掉落专用标记。 */
	public static void markInitialMobs( Level level ){
		if (level == null || !modeEnabled()) return;
		for (Mob mob : level.mobs.toArray( new Mob[0] )){
			if (mob == null || mob.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( mob, Char.Property.BUILDING )) continue;
			HomeDropMark.apply( mob );
		}
	}

	/** Mob.die 统一挂点。 */
	public static void onMobDied( Mob dead, Object cause ){
		if (dead == null || Dungeon.level == null || Dungeon.hero == null) return;
		if (!modeEnabled()) return;
		if (cause == Chasm.class) return;
		if (dead.alignment != Char.Alignment.ENEMY) return;
		if (!HomeDropMark.isMarked( dead )) return;

		//无论是否命中，先消耗标记：复活/重复死亡不再掉落
		HomeDropMark.consume( dead );

		//召唤物 / 分裂体 / 后刷援军
		if (SummonTags.isSummoned( dead )) return;
		//BOSS 与次级 BOSS 不掉落
		if (Bestiary.BOSSES.entities().contains( dead.getClass() )) return;
		if (Char.hasProp( dead, Char.Property.BOSS )
				|| Char.hasProp( dead, Char.Property.MINIBOSS )) return;

		boolean rare = Bestiary.RARE.entities().contains( dead.getClass() );
		float chance = rare ? 0.03f : 0.01f;
		if (Random.Float() >= chance) return;

		//2026-11-25：先过滤掉「仓库已满」或「今日额度用尽」的资源，再在可用资源中随机
		java.util.ArrayList<String> available = new java.util.ArrayList<>();
		if (!HomeData.isFull( "wood" ) && HomeData.dailyDropRemaining( "wood" ) > 0) available.add( "wood" );
		if (!HomeData.isFull( "stone" ) && HomeData.dailyDropRemaining( "stone" ) > 0) available.add( "stone" );
		if (!HomeData.isFull( "food" ) && HomeData.dailyDropRemaining( "food" ) > 0) available.add( "food" );
		if (!HomeData.isFull( "iron" ) && HomeData.dailyDropRemaining( "iron" ) > 0) available.add( "iron" );
		if (available.isEmpty()) return;

		String key = available.get( Random.Int( available.size() ) );
		int amount;
		switch (key){
			case "wood": amount = Random.IntRange( 5, 30 ); break;
			case "stone": amount = Random.IntRange( 2, 15 ); break;
			case "food": amount = Random.IntRange( 2, 30 ); break;
			default: amount = Random.IntRange( 1, 2 ); break;
		}

		int added = HomeData.dropGain( key, amount );
		if (added <= 0) return;

		if ("wood".equals( key )) Dungeon.homeDropWood += added;
		else if ("stone".equals( key )) Dungeon.homeDropStone += added;
		else if ("food".equals( key )) Dungeon.homeDropFood += added;
		else if ("iron".equals( key )) Dungeon.homeDropIron += added;

		if (dead.sprite != null){
			String name = Messages.get( HomeScene.class, "res_" + key );
			dead.sprite.showStatus( 0xFFD24A, "家园资源 +%d%s", added, name );
		}
		HomeData.saveNow();
	}
}
