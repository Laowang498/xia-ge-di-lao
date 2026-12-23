package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DarkMistBlob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StrongBlindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.effects.Hell18Vfx;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.HashMap;
import java.util.Map;

/**
 * 黑暗元素（地狱十八层精英，占位精灵）：
 * - HP 200 / 攻 15~25（魔法）/ 命中 60 / 闪避 20 / 魔抗 40%；
 * - 掉落：30% 紊乱魔药（UnstableBrew，按确认不新建「混沌魔药」）；
 * - 免疫失眠与恐惧，始终飞行；
 * - 被动：在场每 10 回合使玩家强失明 2 回合（不屏蔽灵视）；
 * - 攻击：发射黑雾造成魔法伤害并在目标生成 3×3 黑雾（强失明 3 回合）；
 * - 被动：持续恐怖音效（15 格内按距离衰减+画面污染）；玩家召唤物（除石巨人与腐莓触手）每索敌自身 5 回合恐惧 2 回合；
 * - 深渊恐惧（CD 13）：无视距离需玩家视野，屏幕出现血红眼睛+恐怖音效，玩家恐惧 3 回合。
 */
public class DarkElemental extends Mob {

	public static final int ABYSS_CD = 13;
	public static final int BLIND_PERIOD = 10;
	public static final int SOUND_RADIUS = 15;

	public static class DarkMistDamage {}

	private int blindTimer = BLIND_PERIOD;
	private int abyssCd = 0;
	private int soundTick = 0;
	private final HashMap<Integer, Integer> summonFocusTurns = new HashMap<>();

	{
		spriteClass = Hell18Sprite.Elemental.class;
		HP = HT = 200;
		defenseSkill = 20;
		flying = true;
		EXP = 18;
		maxLvl = 30;
		properties.add(Property.DEMONIC);

		immunities.add(Sleep.class);
		immunities.add(MagicalSleep.class);
		immunities.add(Terror.class);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(15, 25);
	}

	@Override
	public int attackSkill(Char target) {
		return 60;
	}

	@Override
	protected boolean canAttack(Char enemy) {
		return super.canAttack(enemy) || (Dungeon.level != null && Dungeon.level.distance(pos, enemy.pos) <= 5
				&& fieldOfView != null && enemy.pos >= 0 && enemy.pos < fieldOfView.length && fieldOfView[enemy.pos]);
	}

	@Override
	protected boolean act() {
		// 被动 1：每 10 回合使玩家强失明 2 回合
		blindTimer--;
		if (blindTimer <= 0) {
			blindTimer = BLIND_PERIOD;
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Buff.prolong(Dungeon.hero, StrongBlindness.class, 2f);
			}
		}

		if (abyssCd > 0) abyssCd--;

		// 被动 2：15 格内刺耳音效（距离衰减）+ 画面污染
		if (Dungeon.level != null && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			int dist = Dungeon.level.distance(pos, Dungeon.hero.pos);
			if (dist <= SOUND_RADIUS) {
				soundTick++;
				if (soundTick >= 3) {
					soundTick = 0;
					float atten = 1f - (dist / (float) SOUND_RADIUS);
					float vol = Math.max(0.08f, atten * 0.65f);
					Sample.INSTANCE.play(Assets.Sounds.GHOST, vol, 0.55f);
					Hell18Vfx.pulsePollution(atten * 0.35f);
				}
			}
		}

		// 召唤物每索敌自身 5 回合被恐惧 2 回合（排除石巨人与腐莓触手）
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m == null || !m.isAlive() || m == this) continue;
				if (m.alignment != Alignment.ALLY) continue;
				if (isFearExemptSummon(m)) continue;
				if (m.enemy == this) {
					int c = summonFocusTurns.containsKey(m.id()) ? summonFocusTurns.get(m.id()) + 1 : 1;
					if (c >= 5) {
						c = 0;
						Buff.affect(m, Terror.class, 2f).object = this.id();
					}
					summonFocusTurns.put(m.id(), c);
				}
			}
		}

		// 深渊恐惧（CD 13，无视距离，需玩家视野）
		if (abyssCd <= 0 && Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			abyssCd = ABYSS_CD;
			Hell18Sprite.showSpecial(this);
			Hell18Vfx.showAbyssEyes();
			Sample.INSTANCE.play(Assets.Sounds.BADGE, 0.85f, 0.4f);
			Sample.INSTANCE.play(Assets.Sounds.DEGRADE, 0.9f, 0.5f);
			Buff.affect(Dungeon.hero, Terror.class, 3f).object = this.id();
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "abyss_fear"));
			}
			spend(TICK);
			return true;
		}

		return super.act();
	}

	private static boolean isFearExemptSummon(Mob m) {
		return m instanceof WandOfLivingEarth.EarthGuardian
				|| m instanceof Tendril
				|| m instanceof ChessTendril;
	}

	@Override
	protected boolean doAttack(Char enemy) {
		if (enemy == null) return false;
		final int targetPos = enemy.pos;
		if (sprite != null && sprite.visible && Dungeon.level != null && Dungeon.level.heroFOV[targetPos]) {
			sprite.zap(targetPos);
			MagicMissile.boltFromChar(sprite.parent, MagicMissile.SHADOW, sprite, targetPos, new Callback() {
				@Override
				public void call() {
					resolveMistHit(enemy, targetPos);
					next();
				}
			});
			spend(attackDelay());
			return false;
		} else {
			resolveMistHit(enemy, targetPos);
			spend(attackDelay());
			return true;
		}
	}

	private void resolveMistHit(Char target, int targetPos) {
		if (target != null && target.isAlive() && hit(this, target, true)) {
			target.damage(damageRoll(), new DarkMistDamage());
		}
		if (Dungeon.level != null) {
			for (int off : PathFinder.NEIGHBOURS9) {
				int c = targetPos + off;
				if (c >= 0 && c < Dungeon.level.length() && !Dungeon.level.solid[c]) {
					GameScene.add(Blob.seed(c, 5, DarkMistBlob.class));
				}
			}
		}
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg > 0 && Hell18MobHelper.isMagical(src)) {
			dmg = Math.max(1, Math.round(dmg * 0.60f)); // 魔抗 40%
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		if (Dungeon.level != null && Random.Float() < 0.30f) {
			Dungeon.level.drop(new UnstableBrew(), pos).sprite.drop();
		}
	}

	private static final String BLIND_T = "de_blind_timer";
	private static final String ABYSS_CD_K = "de_abyss_cd";
	private static final String FOCUS_KEYS = "de_focus_keys";
	private static final String FOCUS_VALS = "de_focus_vals";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(BLIND_T, blindTimer);
		bundle.put(ABYSS_CD_K, abyssCd);
		int[] keys = new int[summonFocusTurns.size()];
		int[] vals = new int[summonFocusTurns.size()];
		int idx = 0;
		for (Map.Entry<Integer, Integer> e : summonFocusTurns.entrySet()) {
			keys[idx] = e.getKey();
			vals[idx] = e.getValue();
			idx++;
		}
		bundle.put(FOCUS_KEYS, keys);
		bundle.put(FOCUS_VALS, vals);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		blindTimer = bundle.contains(BLIND_T) ? bundle.getInt(BLIND_T) : BLIND_PERIOD;
		abyssCd = bundle.contains(ABYSS_CD_K) ? bundle.getInt(ABYSS_CD_K) : 0;
		summonFocusTurns.clear();
		if (bundle.contains(FOCUS_KEYS) && bundle.contains(FOCUS_VALS)) {
			int[] keys = bundle.getIntArray(FOCUS_KEYS);
			int[] vals = bundle.getIntArray(FOCUS_VALS);
			for (int i = 0; i < Math.min(keys.length, vals.length); i++) {
				summonFocusTurns.put(keys[i], vals[i]);
			}
		}
	}
}
