/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 爪类武技「兽爪连击」执行器。
 * - 连续攻击 3 次（用 sprite.attack 回调链实现，天然带出攻击动画间隔，约 0.5s）
 * - 3 段均走完整攻击链（附带攻击特效 / proc）
 * - 每次命中施加流血 BloodCutBuff 3 回合
 * - 每段伤害额外 +BONUS_PER_STACK x 该敌人已累积的「爪痕」层数
 * - 中途目标死亡 -> 转而攻击范围内最近的敌人，继续剩余段数
 * - 连击结束：对每个被命中的敌人永久累积 1 层「爪痕」（ClawComboTracker）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ClawComboTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.watabou.utils.Callback;

import java.util.LinkedHashSet;

public class ClawComboFuncs {

	public static final int HITS = 3;
	public static final float BLEED_TURNS = 3f;

	public static int stacksOf(Char enemy){
		if (enemy == null) return 0;
		ClawComboTracker t = enemy.buff(ClawComboTracker.class);
		return t == null ? 0 : t.stacks;
	}

	public static Char nearestTarget(Hero hero){
		if (hero == null || Dungeon.level == null) return null;
		Char best = null;
		float bestDist = Float.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[ch.pos]) continue;
			if (!hero.canAttack(ch)) continue;
			float d = Dungeon.level.trueDistance(hero.pos, ch.pos);
			if (d < bestDist){ bestDist = d; best = ch; }
		}
		return best;
	}

	public static void runClawCombo(final Hero hero, final ClawWeapon weapon, Char firstTarget){
		if (hero == null || weapon == null || firstTarget == null) return;
		final Char[] tgt = { firstTarget };
		final int[] left = { HITS };
		final LinkedHashSet<Char> hitSet = new LinkedHashSet<>();
		strike(hero, weapon, tgt, left, hitSet);
	}

	private static void strike(final Hero hero, final ClawWeapon weapon, final Char[] tgt,
			final int[] left, final LinkedHashSet<Char> hitSet){
		if (hero == null || !hero.isAlive() || Dungeon.level == null){
			finish(hero, weapon, hitSet);
			return;
		}
		if (left[0] <= 0){
			finish(hero, weapon, hitSet);
			return;
		}
		Char enemy = tgt[0];
		if (enemy == null || !enemy.isAlive() || enemy == hero){
			enemy = nearestTarget(hero);
			tgt[0] = enemy;
		}
		if (enemy == null){
			finish(hero, weapon, hitSet);
			return;
		}
		final Char cur = enemy;
		hero.sprite.attack(cur.pos, new Callback(){
			@Override
			public void call(){
				if (!cur.isAlive()){
					strike(hero, weapon, tgt, left, hitSet);
					return;
				}
				AttackIndicator.target(cur);
				int stacks = stacksOf(cur);
				hero.attack(cur, 1f, ClawComboTracker.BONUS_PER_STACK * stacks, Char.INFINITE_ACCURACY);
				hitSet.add(cur);
				if (cur.isAlive()){
					BloodCutBuff b = Buff.affect(cur, BloodCutBuff.class);
					if (b != null) b.setLeft( BLEED_TURNS );
				}
				left[0]--;
				strike(hero, weapon, tgt, left, hitSet);
			}
		});
	}

	private static void finish(Hero hero, ClawWeapon weapon, LinkedHashSet<Char> hitSet){
		for (Char c : hitSet){
			if (c != null && c.isAlive()){
				Buff.affect(c, ClawComboTracker.class).addStack();
			}
		}
		if (hero != null && hero.isAlive() && Dungeon.level != null){
			Invisibility.dispel();
			hero.spendAndNext( Actor.TICK );
			if (weapon != null){
				weapon.finishClawAbility(hero);
			}
		}
	}
}