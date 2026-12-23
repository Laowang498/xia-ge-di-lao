package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

public final class HuYinArena {

	private static final int FENCE_RADIUS = 3;

	private HuYinArena() {}

	private static boolean harderMechanics() {
		return Dungeon.isChallenged(Challenges.STRONGER_BOSSES)
				|| Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE);
	}

	static void markFence(int center) {
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (Dungeon.level.insideMap(cell) && !Dungeon.level.solid[cell]
					&& Dungeon.level.distance(center, cell) == FENCE_RADIUS) {
				GameScene.targetedCell(cell, 1f);
			}
		}
	}

	static void raiseFence(HuYin caster, int center) {
		if (!Dungeon.level.insideMap(center)) return;
		boolean alreadyPresent = Dungeon.level.blobs.containsKey(ChainFence.class);
		ChainFence fence = Blob.seed(center, 1, ChainFence.class);
		if (!alreadyPresent) GameScene.add(fence);
		fence.start(caster.id(), center);
	}

	public static boolean crossesFence(int from, int to) {
		if (Dungeon.level == null || Dungeon.level.blobs == null) return false;
		ChainFence fence = (ChainFence)Dungeon.level.blobs.get(ChainFence.class);
		if (fence == null || fence.turns <= 0
				|| !Dungeon.level.insideMap(from) || !Dungeon.level.insideMap(to)) return false;
		Actor owner = Actor.findById(fence.bossId);
		if (!(owner instanceof HuYin) || !((HuYin)owner).isAlive()) return false;
		return (Dungeon.level.distance(fence.center, from) < FENCE_RADIUS)
				!= (Dungeon.level.distance(fence.center, to) < FENCE_RADIUS);
	}

	public static void onNonTeleportMove(Char mover, int from, int to) {
		if (mover instanceof HuYin || !mover.isAlive() || !crossesFence(from, to)) return;
		ChainFence fence = (ChainFence)Dungeon.level.blobs.get(ChainFence.class);
		Actor owner = Actor.findById(fence.bossId);
		if (!(owner instanceof HuYin)) return;
		boolean hard = harderMechanics();
		Buff.prolong(mover, ChainSlow.class, 2);
		int damage = (int)(mover.HP * (hard ? 0.99 : 0.35));
		if (!hard) damage = Math.max(0, damage - mover.drRoll());
		boolean previous = mover.trueDamageFloat;
		try {
			mover.trueDamageFloat = hard || previous;
			mover.damage(damage, owner);
		} finally {
			mover.trueDamageFloat = previous;
		}
	}

	public static class ChainSlow extends FlavourBuff {
		{
			type = buffType.NEGATIVE;
		}

		/** Integrate one tile's movement cost across the moment the temporary slow wears off. */
		public float effectiveSpeed(float normalSpeed) {
			if (normalSpeed <= 0f || cooldown() <= 0f) return normalSpeed;
			float normalTime = 1f / normalSpeed;
			return 1f / Math.min(normalTime * 100f, normalTime + cooldown() * 0.99f);
		}
	}

	public static class ChainFence extends Blob {
		private int bossId;
		private int center;
		private int turns;

		private void start(int bossId, int center) {
			this.bossId = bossId;
			this.center = center;
			turns = 6;
			postpone(TICK);
		}

		@Override
		protected void evolve() {
			Arrays.fill(off, 0);
			Actor owner = Actor.findById(bossId);
			if (owner instanceof HuYin && ((HuYin)owner).isAlive() && --turns > 0
					&& center >= 0 && center < off.length) {
				off[center] = 1;
				volume = 1;
			} else {
				turns = 0;
			}
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("boss_id", bossId);
			bundle.put("center", center);
			bundle.put("turns", turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bossId = bundle.getInt("boss_id");
			center = bundle.getInt("center");
			turns = bundle.getInt("turns");
		}
	}

	public static class AerialRush extends Buff {
		private int attempt;
		private int[] rows = new int[0];
		private int capturedId = -1;

		void markNextAttempt(Hero hero) {
			attempt++;
			int width = Dungeon.level.width();
			int row = hero.pos / width;
			ArrayList<Integer> nearby = new ArrayList<>();
			if (row > 1) nearby.add(row - 1);
			if (row + 1 < Dungeon.level.height() - 1) nearby.add(row + 1);
			if (nearby.isEmpty()) rows = new int[] {row};
			else if (attempt == 3 && nearby.size() == 2) rows = new int[] {row, nearby.get(0), nearby.get(1)};
			else rows = new int[] {row, Random.element(nearby)};
			for (int y : rows) {
				for (int x = 1; x < width - 1; x++) {
					int cell = y * width + x;
					if (Dungeon.level.insideMap(cell) && !Dungeon.level.solid[cell]) {
						GameScene.targetedCell(cell, 1f);
					}
				}
			}
		}

		boolean airborne() {
			return capturedId < 0 && rows.length != 0;
		}

		void resolve(Hero hero) {
			if (hero == null || !hero.isAlive() || Dungeon.level == null) {
				detach();
				return;
			}
			if (capturedId >= 0) {
				Actor captured = Actor.findById(capturedId);
				if (captured instanceof Char) {
					Char victim = (Char)captured;
					Suspended suspended = victim.buff(Suspended.class);
					if (suspended != null && suspended.bossId == target.id()) {
						//下回合落地：真实抛飞后从屏幕外落回原格，落地瞬间才结算伤害/羽落免疫
						startLanding(victim, suspended);
					} else {
						//异常路径（状态被提前清除）：至少把精灵从屏幕外归位
						restoreVictimNow(victim);
					}
				}
				detach();
				return;
			}
			Char victim = firstVictim();
			if (victim != null) {
				Suspended suspended = new Suspended();
				suspended.bossId = target.id();
				if (suspended.attachTo(victim)) {
					capturedId = victim.id();
					stopBeside(victim);
					//真实"向上投出地图"演出：精灵沿抛物线飞出屏幕上沿
					launchVictim(victim);
				}
			} else if (hero.buff(ZealotTalentFuncs.SuperArmorBuff.class) != null) {
				//霸体免疫上投控制：给玩家明确反馈
				ZealotTalentFuncs.SuperArmorBuff.onBlocked(hero);
			}
			if (capturedId >= 0) {
				rows = new int[0];
			} else if (attempt < (harderMechanics() ? 3 : 2)) {
				markNextAttempt(hero);
			} else {
				detach();
			}
		}

		/** 上投命中后的真实抛飞演出（镜头钉在地面，避免跟随飞天精灵）。 */
		private static void launchVictim(final Char victim) {
			if (victim == null) return;
			Game.runOnRenderThread(() -> {
				if (victim.sprite == null || victim.sprite.parent == null) return;
				if (victim == Dungeon.hero) SpriteAnim.pinCameraNow(victim);
				MobFormSkillFuncs.karateLaunchOutOfScreen(victim);
			});
		}

		/** 落地演出：从屏幕外真实落回所在格，落地后再结算摔落伤害。 */
		private void startLanding(final Char victim, final Suspended suspended) {
			suspended.beginLanding();
			MobFormSkillFuncs.karateDropBackInPlace(victim, 0.5f, () -> {
				if (victim == Dungeon.hero) SpriteAnim.releaseCameraNow(victim);
				Actor.scheduleRealtime(0f, () -> {
					Suspended current = victim.buff(Suspended.class);
					if (current == suspended
							|| (current != null && current.bossId == target.id())) {
						current.detach();
					}
					if (victim.isAlive() && Dungeon.level != null) land(victim);
				});
			});
		}

		/** 异常退出时把精灵立刻归位（不结算摔落伤害）。 */
		private static void restoreVictimNow(final Char victim) {
			if (victim == null) return;
			Game.runOnRenderThread(() -> {
				if (victim.sprite != null) SpriteAnim.snapToCell(victim);
				if (victim == Dungeon.hero) SpriteAnim.releaseCameraNow(victim);
			});
		}

		private void stopBeside(Char victim) {
			int width = Dungeon.level.width();
			int victimRow = victim.pos / width;
			int laneIndex = 0;
			while (laneIndex < rows.length && rows[laneIndex] != victimRow) laneIndex++;
			int flank = (laneIndex & 1) == 0 ? -1 : 1;
			for (int cell : new int[] {victim.pos + flank, victim.pos - flank,
					victim.pos - width, victim.pos + width}) {
				if (!Dungeon.level.insideMap(cell) || !Dungeon.level.adjacent(victim.pos, cell)
						|| !Dungeon.level.passable[cell] || Dungeon.level.pit[cell]
						|| Actor.findChar(cell) != null) continue;
				if (target.sprite != null) {
					target.move(cell, false);
					target.sprite.interruptMotion();
					target.sprite.place(target.pos);
				} else {
					target.pos = cell;
				}
				return;
			}
		}

		private Char firstVictim() {
			int width = Dungeon.level.width();
			for (int index = 0; index < rows.length; index++) {
				for (int step = 1; step < width - 1; step++) {
					int x = (index & 1) == 0 ? step : width - 1 - step;
					int cell = rows[index] * width + x;
					if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell]) continue;
					Char occupant = Actor.findChar(cell);
					if (occupant != null && occupant.isAlive() && occupant != target
							&& occupant.alignment != target.alignment
							&& occupant.alignment != Char.Alignment.NEUTRAL && !occupant.isUntargetable()
							&& !hasSuperArmor(occupant)) {
						return occupant;
					}
				}
			}
			return null;
		}

		/** 霸体：吞噬·霸体（英雄）与元素之石·土的召唤物霸体均免疫上投控制。 */
		private static boolean hasSuperArmor(Char ch) {
			return ch != null && (ch.buff(ZealotTalentFuncs.SuperArmorBuff.class) != null
					|| ch.buff(ElementalStoneFuncs.GuardSuperArmor.class) != null);
		}

		private static void land(Char victim) {
			//摔落免疫（羽落秘药）：只免疫摔落伤害，抛飞与落地演出照常；其余药水（如漂浮）不提供摔落免伤
			ElixirOfFeatherFall.FeatherBuff feather = victim.buff(ElixirOfFeatherFall.FeatherBuff.class);
			if (feather != null) {
				feather.processFall();
				return;
			}
			int low = Math.min(victim.HP / 2, victim.HT / 4);
			int high = Math.max(victim.HP / 2, victim.HT / 4);
			victim.damage(Math.max(victim.HP / 2, Random.NormalIntRange(low, high)), new Chasm());
		}

		@Override
		public void detach() {
			Actor captured = capturedId < 0 ? null : Actor.findById(capturedId);
			if (captured instanceof Char) {
				Suspended suspended = ((Char)captured).buff(Suspended.class);
				//落地中的目标由 startLanding 的落地回调负责解除；此处只处理异常中断
				if (suspended != null && suspended.bossId == target.id()
						&& !suspended.isLanding()) suspended.detach();
			}
			super.detach();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("attempt", attempt);
			bundle.put("rows", rows);
			bundle.put("captured_id", capturedId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			attempt = bundle.getInt("attempt");
			rows = bundle.getIntArray("rows");
			capturedId = bundle.getInt("captured_id");
		}
	}

	public static class Suspended extends Buff {
		private int bossId;
		/** 落地演出中：由 startLanding 的落地回调负责解除，期间保持不可选取。 */
		private boolean landing;

		void beginLanding() {
			landing = true;
		}

		boolean isLanding() {
			return landing;
		}

		@Override
		public boolean attachTo(Char target) {
			if (!super.attachTo(target)) return false;
			target.paralysed++;
			target.invisible++;
			return true;
		}

		@Override
		public boolean act() {
			Actor owner = Actor.findById(bossId);
			if (!landing && (!(owner instanceof HuYin) || !((HuYin)owner).isAlive()
					|| ((HuYin)owner).buff(AerialRush.class) == null)) detach();
			else spend(TICK);
			return true;
		}

		@Override
		public void detach() {
			if (target.buff(Suspended.class) == this) {
				target.paralysed--;
				if (target.invisible > 0) target.invisible--;
			}
			//非正常落地（BOSS死亡/技能中断/读档兜底）：精灵从屏幕外立即归位
			if (!landing) {
				AerialRush.restoreVictimNow(target);
			}
			super.detach();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("boss_id", bossId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bossId = bundle.getInt("boss_id");
		}
	}
}
