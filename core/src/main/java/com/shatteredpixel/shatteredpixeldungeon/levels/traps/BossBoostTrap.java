package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpectatorBossBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/*
 * 惊天大变（观察者防守）—— 首领强化陷阱（玩家口径 2026-11-01）。
 *
 * 数值：埋下 7 点能量、放置 5 回合、冷却 5 回合。
 * AI 踩中 → 本层 BOSS 最大生命 +5；累计额外生命每满 10 点，最大攻击 +1（见 SpectatorBossBoost）。
 * 本层没有 BOSS（或 BOSS 已死）时踩了白踩 —— 陷阱照样消耗。
 */
public class BossBoostTrap extends Trap {

	{
		//专属图案（2026-11-02，玩家口径）：原来和爆炸陷阱同为「橙色菱形」，摆在一起分不清。
		//改成王冠：key = RED(0) + CROWN*16 = 240（金冠）；失效时 BLACK(8)+240 = 248（黑冠）。
		color = RED;
		shape = CROWN;
	}

	@Override
	public void trigger() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.pos != pos) return;
		super.trigger();
	}

	@Override
	public void activate() {
		if (!SpectatorMode.active || !playerLaid) return;
		Mob boss = currentBoss();
		if (boss == null) {
			GLog.w( "本层没有首领，首领强化陷阱没有生效" );
			return;
		}
		SpectatorBossBoost.step( boss );
		GLog.i( "首领强化：本层 BOSS 最大生命 +" + SpectatorBossBoost.HP_PER_STEP );
	}

	private static Mob currentBoss() {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs) {
			if (m == null || !m.isAlive()) continue;
			if (!Char.hasProp( m, Char.Property.BOSS )) continue;
			if (BossAffixFuncs.isMirror( m )) continue;   //词条挑战的镜像分身不算真 BOSS
			return m;
		}
		return null;
	}
}
