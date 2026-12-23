/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战彩蛋统一入口（每英雄回合调用一次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultSentry;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.PointF;

public class MobFormEasterEggs {

	public static void onHeroTurn( Hero hero ) {
		if (hero == null || Dungeon.level == null) return;

		//彩蛋 1：史莱姆王 + 宠物史莱姆
		if (MobForm.currentKind( hero ) == MobKind.SUPER_SLIME
				&& hasLivingPetSlime() && !isControlled( hero )) {
			Buff.affect( hero, SlimeKingLyrics.class );
		} else {
			Buff.detach( hero, SlimeKingLyrics.class );
		}

		//彩蛋 2：机器人形态首次遭遇机器人怪物
		RobotEggTracker tracker = Buff.affect( hero, RobotEggTracker.class );
		if (tracker.seen) return;
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.PIONEER_ROBOT && kind != MobKind.DM300) return;

		Mob nearest = null;
		int best = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY) continue;
			if (!isRobot( m )) continue;
			if (!Dungeon.level.heroFOV[m.pos]) continue;
			int d = Dungeon.level.distance( hero.pos, m.pos );
			if (d < best) {
				best = d;
				nearest = m;
			}
		}
		if (nearest != null) {
			tracker.seen = true;
			PointF p = DungeonTilemap.tileCenterToWorld( nearest.pos );
			float h = nearest.sprite == null ? 16f : nearest.sprite.height();
			FloatingText.show( p.x, p.y - h - 4,
					"检测到傻子扮演机器人，启动紧急预案", 0xFF4040 );
		}
	}

	private static boolean hasLivingPetSlime() {
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m instanceof PetSlime && m.isAlive()) return true;
		}
		return false;
	}

	private static boolean isRobot( Mob m ) {
		return m instanceof DeathCaveRobot
				|| m instanceof DM100
				|| m instanceof DM300
				|| m instanceof VaultGuardRobot
				|| m instanceof VaultSentry;
	}

	private static boolean isControlled( Hero hero ) {
		return hero.paralysed > 0
				|| hero.buff( Frost.class ) != null
				|| hero.buff( MagicalSleep.class ) != null
				|| hero.buff( Terror.class ) != null
				|| hero.buff( Roots.class ) != null
				|| hero.buff( TimeStasis.class ) != null;
	}
}
