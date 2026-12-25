package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LongquanyiDragonScale;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LongquanyiDragonlingSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 龙蛋孵化出的敌对小龙，暂时复用黑蛋精灵。 */
public class LongquanyiDragonling extends Mob {
	private int fireballCooldown = 5;
	private int fireballCharge;
	private int fireballTargetPos = -1;

	// 龙鳞被动（巨龙 50% 效果）
	private int scaleDamage;
	private int scaleStacks = Random.IntRange(2, 4);
	private int scaleLostCount;

	// 绝命头目/词条模式：受控时获得 25% 可叠加韧性，持续 5 回合
	private int tenacityStacks;
	private int tenacityTurns;

	private static final String FIREBALL_CD = "dragonling_fireball_cd";
	private static final String FIREBALL_CHARGE = "dragonling_fireball_charge";
	private static final String FIREBALL_TARGET = "dragonling_fireball_target";
	private static final String SCALE_DAMAGE = "dragonling_scale_damage";
	private static final String SCALE_STACKS = "dragonling_scale_stacks";
	private static final String SCALE_LOST = "dragonling_scale_lost";
	private static final String TENACITY_STACKS = "dragonling_tenacity_stacks";
	private static final String TENACITY_TURNS = "dragonling_tenacity_turns";

	{
		spriteClass = LongquanyiDragonlingSprite.class;
		HP = HT = 1000;
		defenseSkill = 22;
		EXP = 0;
		properties.add(Property.BOSS_MINION);
		immunities.add(Fire.class);
		immunities.add(Burning.class);
		HUNTING = new Hunting() {
			@Override
			public boolean act(boolean enemyInFOV, boolean justAlerted) {
				if (fireballCooldown > 0) fireballCooldown--;
				if (tenacityTurns > 0) {
					tenacityTurns--;
					if (tenacityTurns == 0) tenacityStacks = 0;
				}
				if (fireballCharge > 0) {
					fireballCharge--;
					if (fireballCharge <= 0) {
						castFireball();
						fireballCooldown = 7;
					} else {
						telegraphFireball();
					}
					spend(TICK);
					return true;
				}
				if (enemyInFOV && enemy == Dungeon.hero && fireballCooldown <= 0) {
					fireballCharge = 1;
					fireballTargetPos = enemy.pos;
					telegraphFireball();
					if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(LongquanyiDragon.class, "fireball_charge"));
					spend(TICK);
					return true;
				}
				return super.act(enemyInFOV, justAlerted);
			}
		};
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(12, 26);
	}

	@Override
	public int attackSkill(Char target) {
		return 35;
	}

	@Override
	public int drRoll() {
		float defMul = Math.max(0f, 1f - 0.05f * scaleLostCount);
		return super.drRoll() + Math.round(Math.max(0, scaleStacks) * defMul);
	}

	private float reduction() {
		// 基础 25% + 龙鳞 12.5%（50% 效果）- 每掉1鳞 1%
		float scaleBonus = scaleStacks > 0 ? Math.max(0f, 0.125f - 0.01f * scaleLostCount) : 0f;
		return 0.25f + scaleBonus;
	}

	@Override
	public float resist(Class effect) {
		if (BossAffixFuncs.harderAffixChallenge() && tenacityStacks > 0
				&& (effect == Paralysis.class || effect == Terror.class
				|| effect == Roots.class || effect == Slow.class
				|| effect == Frost.class || effect == Blindness.class
				|| effect == Vertigo.class)) {
			return Math.max(0.25f, 1f - tenacityStacks * 0.25f) * super.resist(effect);
		}
		return super.resist(effect);
	}

	@Override
	public boolean add(Buff buff) {
		boolean added = super.add(buff);
		if (added && buff != null && buff.type == Buff.buffType.NEGATIVE
				&& BossAffixFuncs.harderAffixChallenge()) {
			if (buff instanceof Paralysis || buff instanceof Terror
					|| buff instanceof Roots || buff instanceof Slow
					|| buff instanceof Frost || buff instanceof Blindness
					|| buff instanceof Vertigo) {
				tenacityStacks = Math.min(4, tenacityStacks + 1);
				tenacityTurns = 5;
				if (sprite != null) {
					sprite.showStatus(CharSprite.NEUTRAL,
							Messages.get(LongquanyiDragon.class, "tenacity", tenacityStacks * 25));
				}
			}
		}
		return added;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (src instanceof WandOfBlastWave.Knockback) return;
		if (dmg > 0 && !trueDamageFloat
				&& (com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(src)
				|| BossAffixFuncs.isMagicDamageSrc(src))) {
			int raw = dmg;
			dmg = Math.max(1, Math.round(dmg * (1f - reduction())));
			scaleDamage += raw;
			boolean explosion = src != null && (src instanceof Bomb
					|| src.getClass().getSimpleName().toLowerCase().contains("explosion"));
			if (explosion) dropScale();
			while (scaleDamage >= 100) {
				scaleDamage -= 100;
				dropScale();
			}
		}
		super.damage(dmg, src);
	}

	private void dropScale() {
		if (scaleStacks <= 0 || Dungeon.level == null) return;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.distance(pos, c) <= 2 && Dungeon.level.passable[c]
					&& Actor.findChar(c) == null && Dungeon.level.heaps.get(c) == null) cells.add(c);
		}
		if (!cells.isEmpty()) {
			int cell = Random.element(cells);
			Item scale = new LongquanyiDragonScale();
			Heap heap = Dungeon.level.drop(scale, cell);
			if (heap != null && heap.sprite != null) heap.sprite.drop(pos);
		}
		scaleStacks--;
		scaleLostCount++;
	}

	private void telegraphFireball() {
		if (fireballTargetPos < 0 || Dungeon.level == null) return;
		CellEmitter.get(fireballTargetPos).burst(FlameParticle.FACTORY, 3);
		for (int offset : PathFinder.NEIGHBOURS8) {
			int c = fireballTargetPos + offset;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c]) {
				CellEmitter.get(c).burst(FlameParticle.FACTORY, 1);
			}
		}
	}

	private void castFireball() {
		int center = fireballTargetPos;
		if (center < 0 && Dungeon.hero != null) center = Dungeon.hero.pos;
		if (center < 0 || Dungeon.level == null) return;
		int bonus = BossAffixFuncs.harderAffixChallenge() ? 10 : 0;
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.7f, 1.0f);
		CellEmitter.get(center).burst(FlameParticle.FACTORY, 6);
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || Dungeon.level.distance(center, ch.pos) > 1) continue;
			int phys = Random.NormalIntRange(15 + bonus, 25 + bonus);
			int fire = Random.NormalIntRange(5 + bonus, 12 + bonus);
			if (ch.pos == center) {
				phys = Math.round(phys * 1.35f);
				fire = Math.round(fire * 1.35f);
			}
			ch.damage(phys, this);
			ch.damage(fire, ElementalStoneFuncs.FIRE_DAMAGE);
			Burning burn = Buff.affect(ch, Burning.class);
			if (burn != null) burn.reignite(ch, 4f);
		}
		if (Dungeon.level.flamable[center]) GameScene.add(Blob.seed(center, 6, Fire.class));
		fireballTargetPos = -1;
	}

	@Override
	public void rollToDropLoot() {}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FIREBALL_CD, fireballCooldown);
		bundle.put(FIREBALL_CHARGE, fireballCharge);
		bundle.put(FIREBALL_TARGET, fireballTargetPos);
		bundle.put(SCALE_DAMAGE, scaleDamage);
		bundle.put(SCALE_STACKS, scaleStacks);
		bundle.put(SCALE_LOST, scaleLostCount);
		bundle.put(TENACITY_STACKS, tenacityStacks);
		bundle.put(TENACITY_TURNS, tenacityTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		fireballCooldown = bundle.contains(FIREBALL_CD) ? bundle.getInt(FIREBALL_CD) : 5;
		fireballCharge = bundle.contains(FIREBALL_CHARGE) ? bundle.getInt(FIREBALL_CHARGE) : 0;
		fireballTargetPos = bundle.contains(FIREBALL_TARGET) ? bundle.getInt(FIREBALL_TARGET) : -1;
		scaleDamage = bundle.contains(SCALE_DAMAGE) ? bundle.getInt(SCALE_DAMAGE) : 0;
		scaleStacks = bundle.contains(SCALE_STACKS) ? bundle.getInt(SCALE_STACKS) : 2;
		scaleLostCount = bundle.contains(SCALE_LOST) ? bundle.getInt(SCALE_LOST) : 0;
		tenacityStacks = bundle.contains(TENACITY_STACKS) ? bundle.getInt(TENACITY_STACKS) : 0;
		tenacityTurns = bundle.contains(TENACITY_TURNS) ? bundle.getInt(TENACITY_TURNS) : 0;
	}
}
