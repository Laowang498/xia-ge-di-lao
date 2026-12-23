/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战彩蛋 1：史莱姆王 + 宠物史莱姆，每 5 回合播放一组《爸爸去哪儿》父子对唱。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;

public class SlimeKingLyrics extends Buff {

	private static final String[][] LINES = {
			{ "我的家里 有个人很酷", "谢谢你光顾 我的小怪物" },
			{ "三头六臂 刀枪不入", "你是我写过 最美的情书" },
			{ "他的手掌有一点粗", "钮扣住一个 家的幸福" },
			{ "牵着我学会了走路", "爱着你呀 风雨无阻" },
			{ "老爸 老爸 我们去哪里呀", "宝贝 宝贝 我是你的大树" }
	};

	public int pairsShown = 0;
	public int turnCounter = 0;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		PetSlime pet = findPetSlime();
		if (hero == null || !hero.isAlive()
				|| MobForm.currentKind( hero ) != MobKind.SUPER_SLIME
				|| pet == null || pet.HP <= 0 || isControlled( hero )) {
			detach();
			return true;
		}

		turnCounter++;
		if (turnCounter >= 5) {
			turnCounter = 0;
			if (pairsShown < LINES.length) {
				showLine( pet, LINES[pairsShown][0] );
				showLine( hero, LINES[pairsShown][1] );
				pairsShown++;
			}
		}
		spend( TICK );
		return true;
	}

	private static void showLine( Char ch, String text ) {
		if (ch == null || ch.sprite == null || Dungeon.level == null) return;
		PointF p = DungeonTilemap.tileCenterToWorld( ch.pos );
		FloatingText.show( p.x, p.y - ch.sprite.height() - 4, text, 0xFFD700 );
	}

	private static PetSlime findPetSlime() {
		if (Dungeon.level == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs) {
			if (m instanceof PetSlime && m.isAlive()) return (PetSlime) m;
		}
		return null;
	}

	private static boolean isControlled( Hero hero ) {
		return hero.paralysed > 0
				|| hero.buff( Frost.class ) != null
				|| hero.buff( MagicalSleep.class ) != null
				|| hero.buff( Terror.class ) != null
				|| hero.buff( Roots.class ) != null
				|| hero.buff( TimeStasis.class ) != null;
	}

	@Override public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	private static final String PAIRS = "slime_lyrics_pairs";
	private static final String TURNS = "slime_lyrics_turns";

	@Override public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PAIRS, pairsShown );
		bundle.put( TURNS, turnCounter );
	}
	@Override public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		pairsShown = bundle.contains( PAIRS ) ? bundle.getInt( PAIRS ) : 0;
		turnCounter = bundle.contains( TURNS ) ? bundle.getInt( TURNS ) : 0;
	}
}
