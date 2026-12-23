/*
 * 虾哥地牢 · 空手专属词条逻辑（79~81，2026-11-20）
 *
 * 三条词条仅在 RingOfForce.fightingUnarmed(hero) 为 true 时触发；
 * 词条数值（1~10）即公式中的“等级”。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GhostStepBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UnarmedAffixTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.FlashPunchAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FlashPunchFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.GhostStepFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.PiercingFistFx;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;

import java.util.ArrayList;

public final class UnarmedAffixFuncs {

	private UnarmedAffixFuncs(){
		//工具类：禁止实例化
	}

	public static int piercingFistLevel(){
		return AffixStats.piercingFistLevel();
	}

	public static int flashPunchLevel(){
		return AffixStats.flashPunchLevel();
	}

	public static int ghostStepLevel(){
		return AffixStats.ghostStepLevel();
	}

	/**
	 * 空手命中：透体之拳计数与触发。返回追加了拳风伤害后的主目标伤害。
	 * 主目标追加伤害随主攻击进入 DR/暴击/攻击力增幅；后方敌人各吃 50%。
	 */
	public static int onUnarmedHit( Hero hero, Char enemy, int damage ){
		if (hero == null || enemy == null || !enemy.isAlive()) return damage;
		if (enemy.alignment != Char.Alignment.ENEMY) return damage;
		if (!RingOfForce.fightingUnarmed(hero)) return damage;

		int level = piercingFistLevel();
		if (level <= 0) return damage;

		UnarmedAffixTracker tracker = Buff.affect(hero, UnarmedAffixTracker.class);
		if (!tracker.punchPrimed){
			tracker.punchHits++;
			if (tracker.punchHits >= 3){
				tracker.punchPrimed = true;
				tracker.punchHits = 0;
			}
			return damage;
		}

		//触发拳风
		int[] range = RingOfForce.unarmedDamageRange(hero);
		int extraMin = 2 + Math.round(range[0] * 0.12f + level * 0.22f);
		int extraMax = 4 + Math.round(range[1] * 0.30f + level * 0.40f);
		if (extraMax < extraMin) extraMax = extraMin;
		int extra = Hero.heroDamageIntRange(extraMin, extraMax);

		ArrayList<Integer> rear = rearCells(hero, enemy);
		for (int cell : rear){
			Char c = Actor.findChar(cell);
			if (c != null && c != hero && c.isAlive() && c.alignment != hero.alignment){
				c.damageFromPhysicalAttack(Math.max(1, Math.round(extra * 0.5f)), hero);
			}
		}
		PiercingFistFx.play(hero, enemy, rear);

		tracker.punchPrimed = false;
		tracker.punchHits = 0;
		return damage + extra;
	}

	/** 透体之拳后方格：从英雄指向目标的方向继续延伸，最多 3 格，遇墙停止。 */
	private static ArrayList<Integer> rearCells( Hero hero, Char target ){
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null) return cells;
		int dx = Integer.signum(target.pos % Dungeon.level.width() - hero.pos % Dungeon.level.width());
		int dy = Integer.signum(target.pos / Dungeon.level.width() - hero.pos / Dungeon.level.width());
		if (dx == 0 && dy == 0) return cells;
		int cell = target.pos;
		for (int i = 0; i < 3; i++){
			cell = cell + dx + dy * Dungeon.level.width();
			if (!Dungeon.level.insideMap(cell)) break;
			if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) break;
			cells.add(cell);
		}
		return cells;
	}

	/** 闪身拳：纯闪避后，若攻击者在 1 格内，调度一次不耗回合的反击。 */
	public static void tryFlashPunch( Hero hero, Char attacker ){
		if (hero == null || attacker == null || !attacker.isAlive()) return;
		if (flashPunchLevel() <= 0) return;
		if (!RingOfForce.fightingUnarmed(hero)) return;
		if (Dungeon.level == null || Dungeon.level.distance(hero.pos, attacker.pos) > 1) return;
		Actor.add(new FlashPunchAction(hero, attacker));
	}

	/** 鬼影步：纯闪避后获得 3 回合移速加成，并播放残影。 */
	public static void onDodgeGhostStep( Hero hero ){
		if (hero == null) return;
		int level = ghostStepLevel();
		if (level <= 0) return;
		if (!RingOfForce.fightingUnarmed(hero)) return;
		Buff.prolong(hero, GhostStepBuff.class, 3f);
		GhostStepFx.onDodge(hero);
	}

	/** 鬼影步移速乘区：未激活/无词条返回 1。 */
	public static float ghostStepSpeedMultiplier( Hero hero ){
		if (hero == null || hero.buff(GhostStepBuff.class) == null) return 1f;
		int level = ghostStepLevel();
		if (level <= 0) return 1f;
		return 1f + 0.50f + 0.02f * level;
	}

	/** 鬼影步期间陷阱免疫（陷阱保留、不显形、不触发）。 */
	public static boolean ghostStepTrapImmune( Hero hero ){
		return hero != null
				&& hero.buff(GhostStepBuff.class) != null
				&& ghostStepLevel() > 0;
	}
}
