package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShaftParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public final class GemBuffs {

	private GemBuffs() {}

	public static boolean isInTornado(Char ch) {
		return ch != null && ch.buff(TornadoFlight.class) != null;
	}

	public static boolean hasSupremeBarrier(Char ch) {
		return ch != null && ch.buff(SupremeBarrier.class) != null;
	}

	public static float windLandingSpeedMult(Char ch) {
		return (ch != null && ch.buff(WindLanding.class) != null) ? 1.25f : 1f;
	}

	public static void notifyCombatActivity(Hero hero) {
		if (hero == null) return;
		OutOfCombatTracker tracker = hero.buff(OutOfCombatTracker.class);
		if (tracker != null) {
			tracker.resetCombat();
		}
	}

	/** 旋风吹飞：脱离战斗、不可选中、飞行定身；落地可选附带加速增益。 */
	public static class TornadoFlight extends Buff {

		{
			type = buffType.NEUTRAL;
			announced = true;
		}

		private float left = 0f;
		private boolean landingBuff = false;
		private boolean wasFlying = false;

		public void set(float duration, boolean grantLanding) {
			this.left = Math.max(this.left, duration);
			this.landingBuff = this.landingBuff || grantLanding;
		}

		@Override
		public boolean attachTo(Char target) {
			if (super.attachTo(target)) {
				wasFlying = target.flying;
				target.flying = true;
				if (target.sprite != null) {
					target.sprite.emitter().burst(Speck.factory(Speck.JET), 8);
				}
				return true;
			}
			return false;
		}

		@Override
		public void detach() {
			Char t = target;
			super.detach();
			if (t != null) {
				if (!wasFlying && t.buff(Levitation.class) == null && t.buff(TornadoFlight.class) == null) {
					t.flying = false;
				}
				if (landingBuff && t.isAlive()) {
					Buff.prolong(t, WindLanding.class, WindLanding.DURATION);
				}
			}
		}

		@Override
		public boolean act() {
			spend(TICK);
			left -= TICK;
			if (left <= 0f) {
				detach();
			}
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.LEVITATION;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.65f, 0.95f, 0.9f);
		}

		@Override
		public String name() {
			return Gem.msg("buff_tornado_name", "旋风滞空");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_tornado_desc", "被旋风卷至半空：脱离战斗、不可选中、处于飞行且无法移动，剩余 %d 回合。", Math.max(1, (int) Math.ceil(left)));
		}

		private static final String LEFT = "left";
		private static final String LANDING = "landing";
		private static final String WAS_FLYING = "was_flying";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LEFT, left);
			bundle.put(LANDING, landingBuff);
			bundle.put(WAS_FLYING, wasFlying);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			left = bundle.getFloat(LEFT);
			landingBuff = bundle.getBoolean(LANDING);
			wasFlying = bundle.getBoolean(WAS_FLYING);
		}
	}

	/** 风宝石三级落地加速效果：2回合内攻击与移动速度 +25%。 */
	public static class WindLanding extends FlavourBuff {

		public static final float DURATION = 2f;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.HASTE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.6f, 1f, 0.9f);
		}

		@Override
		public String name() {
			return Gem.msg("buff_wind_landing_name", "乘风之势");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_wind_landing_desc", "攻击与移动速度提升25%%，剩余 %s 回合。", dispTurns());
		}
	}

	/** 土宝石浮石：在地面时按周期凝聚，最多3枚，可用于格挡或反击远程伤害。 */
	public static class EarthStones extends Buff {

		public static final int MAX_STONES = 3;

		{
			type = buffType.POSITIVE;
		}

		private int stones = 0;
		private int turnTimer = 0;
		private int effectLevel = 1;
		private boolean cursed = false;

		public int stoneCount() {
			return stones;
		}

		public void syncLevel(int lv) {
			effectLevel = Math.max(1, Math.min(3, lv));
		}

		public int interval() {
			return effectLevel == 1 ? 40 : (effectLevel == 2 ? 30 : 20);
		}

		public boolean consumeStone() {
			if (stones <= 0) return false;
			stones--;
			if (stones == 0 && target != null) {
				target.sprite.showStatus(CharSprite.NEUTRAL, Gem.msg("earth_stone_used", "浮石碎裂"));
			}
			return true;
		}

		public int rollCounterDamage() {
			return Random.NormalIntRange(4 + 3 * effectLevel, 10 + 6 * effectLevel);
		}

		public boolean tryCounterOrBlock(Char attacker) {
			if (stones <= 0 || target == null) return false;
			boolean isCursed = (target instanceof Hero)
					? GemEffects.hasCursedEarthGem((Hero) target)
					: cursed;
			stones--;
			if (isCursed) {
				int selfDmg = Math.max(1, Random.NormalIntRange(1 + effectLevel, 2 + 2 * effectLevel));
				target.damage(selfDmg, this);
				if (target.sprite != null) {
					target.sprite.emitter().burst(Speck.factory(Speck.ROCK), 4);
					target.sprite.showStatus(CharSprite.NEGATIVE, Gem.msg("earth_stone_cursed", "浮石反噬"));
				}
				return false;
			}
			if (attacker != null && attacker.isAlive() && attacker != target) {
				int dmg = rollCounterDamage();
				attacker.damage(dmg, this);
				if (attacker.sprite != null) {
					attacker.sprite.emitter().burst(Speck.factory(Speck.ROCK), 6);
				}
			}
			if (stones == 0 && target.sprite != null) {
				target.sprite.showStatus(CharSprite.NEUTRAL, Gem.msg("earth_stone_used", "浮石碎裂"));
			}
			return true;
		}

		public boolean fireOnHeroRangedHit(Char defender) {
			if (stones <= 0 || defender == null || !defender.isAlive() || target == null) return false;
			boolean isCursed = (target instanceof Hero)
					? GemEffects.hasCursedEarthGem((Hero) target)
					: cursed;
			stones--;
			if (isCursed) {
				int selfDmg = Math.max(1, Random.NormalIntRange(1 + effectLevel, 2 + 2 * effectLevel));
				target.damage(selfDmg, this);
				if (target.sprite != null) {
					target.sprite.emitter().burst(Speck.factory(Speck.ROCK), 4);
					target.sprite.showStatus(CharSprite.NEGATIVE, Gem.msg("earth_stone_cursed", "浮石反噬"));
				}
				return false;
			}
			int dmg = rollCounterDamage();
			defender.damage(dmg, this);
			if (defender.sprite != null) {
				defender.sprite.emitter().burst(Speck.factory(Speck.ROCK), 6);
			}
			if (stones == 0 && target.sprite != null) {
				target.sprite.showStatus(CharSprite.NEUTRAL, Gem.msg("earth_stone_used", "浮石碎裂"));
			}
			return true;
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (target instanceof Hero) {
				Hero hero = (Hero) target;
				int lv = GemEffects.earthGemLevel(hero);
				boolean hasCursed = GemEffects.hasCursedEarthGem(hero);
				cursed = hasCursed;
				if (lv <= 0 && !hasCursed) {
					if (stones <= 0) detach();
					return true;
				}
				syncLevel(lv > 0 ? lv : GemEffects.cursedEarthGemLevel(hero));
				if (!hero.flying && stones < MAX_STONES) {
					turnTimer++;
					if (turnTimer >= interval()) {
						turnTimer = 0;
						stones++;
						if (hero.sprite != null) {
							hero.sprite.emitter().burst(Speck.factory(Speck.ROCK), 4);
							hero.sprite.showStatus(CharSprite.POSITIVE, Gem.msg("earth_stone_gain", "凝聚浮石"));
						}
					}
				}
			} else {
				detach();
			}
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.75f, 0.52f, 0.3f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(stones);
		}

		@Override
		public String name() {
			return Gem.msg("buff_earth_stones_name", "磐岩浮石");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_earth_stones_desc", "当前悬浮 %d 枚岩晶浮石，受远程攻击时消耗一枚格挡伤害或反击敌人。", stones);
		}

		private static final String STONES = "stones";
		private static final String TIMER = "timer";
		private static final String LV = "lv";
		private static final String CURSED = "cursed";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STONES, stones);
			bundle.put(TIMER, turnTimer);
			bundle.put(LV, effectLevel);
			bundle.put(CURSED, cursed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			stones = bundle.getInt(STONES);
			turnTimer = bundle.getInt(TIMER);
			effectLevel = Math.max(1, bundle.getInt(LV));
			cursed = bundle.contains(CURSED) && bundle.getBoolean(CURSED);
		}
	}

	/** 翡翠调息：50回合内恢复200点生命（每回合4点），移动立即中断。 */
	public static class JadeRegen extends Buff {

		public static final int TOTAL_TURNS = 50;
		public static final int HEAL_PER_TURN = 4;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		private int turnsLeft = TOTAL_TURNS;
		private int anchorPos = -1;
		private boolean cursed = false;

		public void start(Char target, boolean cursed) {
			this.turnsLeft = TOTAL_TURNS;
			this.anchorPos = target.pos;
			this.cursed = cursed;
			type = cursed ? buffType.NEGATIVE : buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive()) {
				detach();
				return true;
			}
			if (anchorPos != -1 && target.pos != anchorPos) {
				if (target == Dungeon.hero) {
					GLog.w(Gem.msg("jade_interrupted", "你移动了位置，翡翠调息中断了。"));
				}
				detach();
				return true;
			}
			if (cursed) {
				int loss = Math.min(HEAL_PER_TURN, Math.max(0, target.HP - 1));
				if (loss > 0) {
					target.HP -= loss;
					if (target.sprite != null) {
						target.sprite.showStatus(CharSprite.NEGATIVE, "-" + loss);
					}
				}
			} else if (target.HP < target.HT) {
				int heal = HeavyWound.reduceHeal(target, Math.min(HEAL_PER_TURN, target.HT - target.HP));
				if (heal > 0) {
					target.HP += heal;
					if (target.sprite != null) {
						target.sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
						target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
					}
				}
			}
			turnsLeft--;
			if (turnsLeft <= 0) {
				detach();
			} else {
				spend(TICK);
			}
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HERB_HEALING;
		}

		@Override
		public void tintIcon(Image icon) {
			if (cursed) icon.hardlight(0.6f, 0.2f, 0.4f);
			else icon.hardlight(0.15f, 0.85f, 0.65f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(turnsLeft);
		}

		@Override
		public String name() {
			return Gem.msg("buff_jade_name", "翡翠调息");
		}

		@Override
		public String desc() {
			return cursed
					? Gem.msg("buff_jade_cursed_desc", "受诅咒反噬，驻足期间持续流失生命，剩余 %d 回合。", turnsLeft)
					: Gem.msg("buff_jade_desc", "驻足调息中，每回合恢复4点生命，移动立即中断。剩余 %d 回合。", turnsLeft);
		}

		private static final String TURNS = "turns_left";
		private static final String ANCHOR = "anchor_pos";
		private static final String CURSED = "cursed";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
			bundle.put(ANCHOR, anchorPos);
			bundle.put(CURSED, cursed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = bundle.getInt(TURNS);
			anchorPos = bundle.getInt(ANCHOR);
			cursed = bundle.getBoolean(CURSED);
			type = cursed ? buffType.NEGATIVE : buffType.POSITIVE;
		}
	}

	/** 蓄能水晶：武器每造成20点实际伤害或防具每减免10点伤害+1层，满10层触发爆发。 */
	public static class ChargeBuff extends Buff {

		public static final int MAX_CHARGES = 10;

		{
			type = buffType.POSITIVE;
		}

		private int charges = 0;
		private int weaponDmgAcc = 0;
		private int armorBlockAcc = 0;

		public int charges() {
			return charges;
		}

		public void addWeaponDamage(int actualDmg, int lv, boolean cursed, boolean lv3Bonus) {
			if (actualDmg <= 0) return;
			weaponDmgAcc += actualDmg;
			while (weaponDmgAcc >= 20) {
				weaponDmgAcc -= 20;
				addCharge(lv, cursed, lv3Bonus);
			}
		}

		public void addArmorBlocked(int blockedDmg, int lv, boolean cursed, boolean lv3Bonus) {
			if (blockedDmg <= 0) return;
			armorBlockAcc += blockedDmg;
			while (armorBlockAcc >= 10) {
				armorBlockAcc -= 10;
				addCharge(lv, cursed, lv3Bonus);
			}
		}

		private void addCharge(int lv, boolean cursed, boolean lv3Bonus) {
			charges++;
			if (charges >= MAX_CHARGES) {
				charges -= MAX_CHARGES;
				trigger(lv, cursed, lv3Bonus);
			}
		}

		private void trigger(int lv, boolean cursed, boolean lv3Bonus) {
			if (target == null || !target.isAlive()) return;
			int effLv = Math.max(1, Math.min(3, lv));
			if (cursed) {
				Buff.prolong(target, Slow.class, 5f);
				int selfDmg = Math.max(1, Math.round(target.HT * 0.04f));
				target.HP = Math.max(1, target.HP - selfDmg);
				if (target.sprite != null) {
					target.sprite.showStatus(CharSprite.NEGATIVE, Gem.msg("charge_cursed", "蓄能反噬!"));
				}
				return;
			}
			int hasteTurns = effLv == 1 ? 8 : (effLv == 2 ? 9 : 10);
			float healPct = effLv == 1 ? 0.06f : (effLv == 2 ? 0.07f : 0.09f);
			Buff.prolong(target, Haste.class, hasteTurns);
			int missing = Math.max(0, target.HT - target.HP);
			int heal = HeavyWound.reduceHeal(target, Math.round(missing * healPct));
			if (heal > 0) {
				target.HP = Math.min(target.HT, target.HP + heal);
				if (target.sprite != null) {
					target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
			}
			if (target.sprite != null) {
				target.sprite.emitter().burst(SparkParticle.FACTORY, 10);
			}
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

			if (lv3Bonus && Dungeon.level != null) {
				ArrayList<Lightning.Arc> arcs = new ArrayList<>();
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos]) {
						int zapDmg = Random.NormalIntRange(2, 4);
						m.damage(zapDmg, new WandOfLightning());
						if (target.sprite != null && m.sprite != null) {
							arcs.add(new Lightning.Arc(target.sprite.center(), m.sprite.center()));
						}
					}
				}
				if (!arcs.isEmpty() && target.sprite != null && target.sprite.parent != null) {
					target.sprite.parent.addToFront(new Lightning(arcs, null));
				}
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.LIGHT;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0f, 0.85f, 1f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(charges);
		}

		@Override
		public String name() {
			return Gem.msg("buff_charge_name", "水晶蓄能");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_charge_desc", "当前蓄能 %d/10。满层后获得急速并回复已损失生命。", charges);
		}

		private static final String CHARGES = "charges";
		private static final String WEP_ACC = "wep_acc";
		private static final String ARM_ACC = "arm_acc";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CHARGES, charges);
			bundle.put(WEP_ACC, weaponDmgAcc);
			bundle.put(ARM_ACC, armorBlockAcc);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			charges = bundle.getInt(CHARGES);
			weaponDmgAcc = bundle.getInt(WEP_ACC);
			armorBlockAcc = bundle.getInt(ARM_ACC);
		}
	}

	/** 蕴药水晶：饮用药水后3回合内强化下一次魔法伤害或下一个召唤物。 */
	public static class HerbPower extends FlavourBuff {

		public static final float DURATION = 3f;

		{
			type = buffType.POSITIVE;
		}

		private boolean magicReady = false;
		private boolean summonReady = false;
		private float magicBonus = 0f;
		private float summonBonus = 0f;

		public void arm(int lv, boolean cursed) {
			int effLv = Math.max(1, Math.min(3, lv));
			float mag = effLv == 1 ? 0.15f : (effLv == 2 ? 0.20f : 0.25f);
			float sum = effLv == 1 ? 0.10f : (effLv == 2 ? 0.15f : 0.20f);
			if (cursed) {
				magicBonus = -mag * 0.5f;
				summonBonus = -sum * 0.5f;
				type = buffType.NEGATIVE;
			} else {
				magicBonus = mag;
				summonBonus = sum;
				type = buffType.POSITIVE;
			}
			magicReady = true;
			summonReady = true;
			postpone(DURATION);
		}

		public float consumeMagicMult() {
			if (!magicReady) return 1f;
			magicReady = false;
			float mult = Math.max(0.25f, 1f + magicBonus);
			if (!summonReady) detach();
			return mult;
		}

		public float consumeSummonMult() {
			if (!summonReady) return 1f;
			summonReady = false;
			float mult = Math.max(0.25f, 1f + summonBonus);
			if (!magicReady) detach();
			return mult;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEART;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.35f, 0.9f, 0.55f);
		}

		@Override
		public String name() {
			return Gem.msg("buff_herb_name", "蕴药余韵");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_herb_desc", "强化下一次魔法伤害与召唤物强度，剩余 %s 回合。", dispTurns());
		}

		private static final String MAGIC_READY = "magic_ready";
		private static final String SUMMON_READY = "summon_ready";
		private static final String MAGIC_BONUS = "magic_bonus";
		private static final String SUMMON_BONUS = "summon_bonus";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(MAGIC_READY, magicReady);
			bundle.put(SUMMON_READY, summonReady);
			bundle.put(MAGIC_BONUS, magicBonus);
			bundle.put(SUMMON_BONUS, summonBonus);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			magicReady = bundle.getBoolean(MAGIC_READY);
			summonReady = bundle.getBoolean(SUMMON_READY);
			magicBonus = bundle.getFloat(MAGIC_BONUS);
			summonBonus = bundle.getFloat(SUMMON_BONUS);
		}
	}

	/** 金宝石三级：掉落金币后3回合内的下一次近战命中附加50%掉落金币的真实伤害。 */
	public static class GoldBlade extends FlavourBuff {

		public static final float DURATION = 3f;

		{
			type = buffType.POSITIVE;
		}

		private int bonusTrueDmg = 0;

		public void arm(int droppedGold) {
			int add = Math.max(1, droppedGold / 2);
			this.bonusTrueDmg = Math.max(this.bonusTrueDmg, add);
			postpone(DURATION);
		}

		public int consumeBonusDamage() {
			int dmg = bonusTrueDmg;
			bonusTrueDmg = 0;
			detach();
			return dmg;
		}

		@Override
		public int icon() {
			return BuffIndicator.COMBO;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.84f, 0f);
		}

		@Override
		public String name() {
			return Gem.msg("buff_gold_blade_name", "金锋");
		}

		@Override
		public String desc() {
			return Gem.msg("buff_gold_blade_desc", "下一次近战命中附加 %d 点真实伤害，剩余 %s 回合。", bonusTrueDmg, dispTurns());
		}

		private static final String BONUS = "bonus_dmg";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BONUS, bonusTrueDmg);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bonusTrueDmg = bundle.getInt(BONUS);
		}
	}

	/** 至臻晶壁：2回合巨大水晶护盾，反弹一切伤害，结束时驱散周围3格气体。 */
	public static class SupremeBarrier extends Buff {

		public static final int BARRIER_HP = 99999;
		public static final int DURATION = 2;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		private int barrierHp = BARRIER_HP;
		private int turnsLeft = DURATION;
		private boolean cursed = false;

		public void start(boolean cursed) {
			this.cursed = cursed;
			this.barrierHp = cursed ? 1 : BARRIER_HP;
			this.turnsLeft = DURATION;
		}

		public boolean isCursed() {
			return cursed;
		}

		public static boolean blocksDirectAttack(Char attacker) {
			return hasSupremeBarrier(attacker);
		}

		public int reflectAndAbsorb(int dmg, Char attacker) {
			if (dmg <= 0) return 0;
			if (cursed) {
				barrierHp = 0;
				detach();
				return dmg;
			}
			barrierHp = Math.max(0, barrierHp - dmg);
			if (attacker != null && attacker.isAlive() && attacker != target) {
				attacker.damage(dmg, this);
				if (attacker.sprite != null) {
					attacker.sprite.emitter().burst(ShaftParticle.FACTORY, 4);
				}
			}
			if (barrierHp <= 0) {
				detach();
			}
			return 0;
		}

		@Override
		public boolean act() {
			spend(TICK);
			turnsLeft--;
			if (turnsLeft <= 0) {
				detach();
			}
			return true;
		}

		@Override
		public void detach() {
			Char t = target;
			super.detach();
			if (t != null && Dungeon.level != null) {
				dissipateGases(t.pos, 3);
			}
		}

		@SuppressWarnings("unchecked")
		public static void dissipateGases(int center, int radius) {
			if (Dungeon.level == null || Dungeon.level.blobs == null) return;
			Class<? extends Blob>[] gasClasses = new Class[]{
					ToxicGas.class,
					ConfusionGas.class,
					ParalyticGas.class,
					StenchGas.class,
					SmokeScreen.class,
					CorrosiveGas.class,
					Electricity.class,
					Blizzard.class,
					StormCloud.class
			};
			int w = Dungeon.level.width();
			int cx = center % w;
			int cy = center / w;
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				int x = cell % w;
				int y = cell / w;
				int dx = Math.abs(x - cx);
				int dy = Math.abs(y - cy);
				if (Math.max(dx, dy) > radius) continue;
				for (Class<? extends Blob> cls : gasClasses) {
					Blob blob = Dungeon.level.blobs.get(cls);
					if (blob != null) {
						blob.clear(cell);
					}
				}
			}
			CellEmitter.center(center).burst(Speck.factory(Speck.STEAM), 12);
		}

		@Override
		public int icon() {
			return BuffIndicator.IMMUNITY;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.92f, 0.85f, 1f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(turnsLeft);
		}

		@Override
		public String name() {
			return Gem.msg("buff_supreme_name", "至臻晶壁");
		}

		@Override
		public String desc() {
			return cursed
					? Gem.msg("buff_supreme_cursed_desc", "受诅咒侵蚀，晶壁脆弱且无法反弹伤害。")
					: Gem.msg("buff_supreme_desc", "巨大晶壁环绕（耐久 %d），反弹一切伤害，期间无法对外造成直接伤害且投掷药水碎于自身。结束时驱散3格内气体。剩余 %d 回合。", barrierHp, turnsLeft);
		}

		private static final String HP = "barrier_hp";
		private static final String TURNS = "turns_left";
		private static final String CURSED = "cursed";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(HP, barrierHp);
			bundle.put(TURNS, turnsLeft);
			bundle.put(CURSED, cursed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			barrierHp = bundle.getInt(HP);
			turnsLeft = bundle.getInt(TURNS);
			cursed = bundle.getBoolean(CURSED);
		}
	}

	/** 宝石主动技能冷却表。 */
	public static class GemCooldowns extends Buff {

		{
			type = buffType.NEUTRAL;
		}

		private final HashMap<String, Integer> cooldowns = new HashMap<>();

		public boolean isReady(String gemKey) {
			return remaining(gemKey) <= 0;
		}

		public int remaining(String gemKey) {
			Integer v = cooldowns.get(gemKey);
			return v != null ? Math.max(0, v) : 0;
		}

		public void set(String gemKey, int turns) {
			if (gemKey == null) return;
			if (turns <= 0) {
				cooldowns.remove(gemKey);
			} else {
				cooldowns.put(gemKey, turns);
			}
		}

		public void reduce(String gemKey, int amount) {
			if (gemKey == null || amount <= 0) return;
			int rem = remaining(gemKey);
			if (rem > 0) {
				set(gemKey, rem - amount);
			}
		}

		public void reduceAll(int amount) {
			if (amount <= 0) return;
			for (String key : new ArrayList<>(cooldowns.keySet())) {
				reduce(key, amount);
			}
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (!cooldowns.isEmpty()) {
				ArrayList<String> keys = new ArrayList<>(cooldowns.keySet());
				for (String k : keys) {
					int next = cooldowns.get(k) - 1;
					if (next <= 0) cooldowns.remove(k);
					else cooldowns.put(k, next);
				}
			}
			return true;
		}

		private static final String KEYS = "cd_keys";
		private static final String VALS = "cd_vals";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			if (!cooldowns.isEmpty()) {
				String[] keys = new String[cooldowns.size()];
				int[] vals = new int[cooldowns.size()];
				int i = 0;
				for (Map.Entry<String, Integer> e : cooldowns.entrySet()) {
					keys[i] = e.getKey();
					vals[i] = e.getValue();
					i++;
				}
				bundle.put(KEYS, keys);
				bundle.put(VALS, vals);
			}
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			cooldowns.clear();
			if (bundle.contains(KEYS) && bundle.contains(VALS)) {
				String[] keys = bundle.getStringArray(KEYS);
				int[] vals = bundle.getIntArray(VALS);
				int n = Math.min(keys.length, vals.length);
				for (int i = 0; i < n; i++) {
					if (vals[i] > 0) cooldowns.put(keys[i], vals[i]);
				}
			}
		}
	}

	/** 脱战计数：驱动绿宝石三级脱战回血与黄宝石三级脱战护盾。 */
	public static class OutOfCombatTracker extends Buff {

		{
			type = buffType.NEUTRAL;
		}

		private int idleTurns = 0;
		private int emeraldTimer = 0;
		private boolean shieldGranted = false;

		public void resetCombat() {
			idleTurns = 0;
			emeraldTimer = 0;
			shieldGranted = false;
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			boolean inCombat = hero.visibleEnemies() > 0;
			if (inCombat) {
				resetCombat();
				return true;
			}

			idleTurns++;

			if (GemEffects.hasTopazLv3(hero) && !shieldGranted && idleTurns >= 3) {
				int shield = Math.max(1, Math.round(hero.HT * 0.05f));
				Buff.affect(hero, Barrier.class).setShield(shield);
				shieldGranted = true;
			}

			Hunger hunger = hero.buff(Hunger.class);
			boolean starving = hunger != null && hunger.isStarving();
			if (GemEffects.hasEmeraldLv3(hero) && !starving && hero.HP < hero.HT) {
				emeraldTimer++;
				if (emeraldTimer >= 5) {
					emeraldTimer = 0;
					int heal = HeavyWound.reduceHeal(hero, 1);
					if (heal > 0) {
						hero.HP = Math.min(hero.HT, hero.HP + heal);
						if (hero.sprite != null) {
							hero.sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
						}
					}
				}
			} else {
				emeraldTimer = 0;
			}

			return true;
		}

		private static final String IDLE = "idle_turns";
		private static final String EMERALD = "emerald_timer";
		private static final String SHIELDED = "shield_granted";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(IDLE, idleTurns);
			bundle.put(EMERALD, emeraldTimer);
			bundle.put(SHIELDED, shieldGranted);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			idleTurns = bundle.getInt(IDLE);
			emeraldTimer = bundle.getInt(EMERALD);
			shieldGranted = bundle.getBoolean(SHIELDED);
		}
	}

	/** 精卫跟踪器：负责召唤与阵亡后的重新召唤冷却（正常45回合 / 诅咒100回合）。 */
	public static class JingweiTracker extends Buff {

		{
			type = buffType.NEUTRAL;
		}

		private int deathCooldown = 0;

		public void onBirdDied(boolean cursed) {
			deathCooldown = cursed ? 100 : 45;
		}

		public int deathCooldown() {
			return deathCooldown;
		}

		public JingweiBird findActiveBird() {
			if (Dungeon.level == null) return null;
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof JingweiBird && m.isAlive()) {
					return (JingweiBird) m;
				}
			}
			return null;
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (!(target instanceof Hero) || Dungeon.level == null) {
				return true;
			}
			Hero hero = (Hero) target;
			int jingweiState = GemEffects.jingweiState(hero);
			if (jingweiState == 0) {
				return true;
			}
			boolean cursed = jingweiState < 0;
			if (deathCooldown > 0) {
				deathCooldown--;
				return true;
			}
			if (findActiveBird() == null) {
				spawnBird(hero, cursed);
			}
			return true;
		}

		public boolean spawnBird(Hero hero, boolean cursed) {
			if (hero == null || Dungeon.level == null) return false;
			int spawnPos = -1;
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int n : PathFinder.NEIGHBOURS8) {
				int cell = hero.pos + n;
				if (cell >= 0 && cell < Dungeon.level.length()
						&& !Dungeon.level.solid[cell]
						&& Actor.findChar(cell) == null) {
					candidates.add(cell);
				}
			}
			if (!candidates.isEmpty()) {
				spawnPos = Random.element(candidates);
			} else if (Actor.findChar(hero.pos) == null) {
				spawnPos = hero.pos;
			}
			if (spawnPos == -1) return false;

			JingweiBird bird = new JingweiBird();
			bird.setCursedForm(cursed);
			bird.pos = spawnPos;
			GameScene.add(bird);
			if (bird.sprite != null) {
				bird.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 6);
			}
			return true;
		}

		private static final String DEATH_CD = "jingwei_death_cd";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DEATH_CD, deathCooldown);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			deathCooldown = bundle.getInt(DEATH_CD);
		}
	}

	/** 精卫飞鸟：飞行、生命5、照亮周围1格迷雾且不惊醒沉睡敌人。 */
	public static class JingweiBird extends DirectableAlly {

		{
			spriteClass = BatSprite.class;
			HP = HT = 5;
			defenseSkill = 12;
			flying = true;
			viewDistance = 1;
			attacksAutomatically = false;
			crossesFloors = true;
			alignment = Alignment.ALLY;
		}

		private boolean cursedForm = false;

		public void setCursedForm(boolean cursed) {
			this.cursedForm = cursed;
			if (cursed) {
				properties.add(Property.UNDEAD);
			} else {
				properties.remove(Property.UNDEAD);
			}
			if (sprite != null) {
				if (cursed) {
					sprite.hardlight(0.65f, 0.35f, 0.9f);
					sprite.alpha(0.75f);
				} else {
					sprite.hardlight(0.4f, 0.85f, 1f);
					sprite.alpha(1f);
				}
			}
		}

		public boolean isCursedForm() {
			return cursedForm;
		}

		@Override
		public String name() {
			return cursedForm
					? Gem.msg("jingwei_cursed_name", "幽影精卫")
					: Gem.msg("jingwei_bird_name", "精卫小鸟");
		}

		@Override
		public String description() {
			return cursedForm
					? Gem.msg("jingwei_cursed_desc", "受诅咒影响化作幽影的精卫，阵亡后需100回合才能重新召唤。")
					: Gem.msg("jingwei_bird_desc", "由精卫宝石召唤出的灵巧小鸟，飞行且不会惊扰沉睡的怪物，能够驱散周围1格黑雾。");
		}

		@Override
		public int damageRoll() {
			return cursedForm ? Random.NormalIntRange(1, 2) : 0;
		}

		@Override
		public int attackSkill(Char target) {
			return 10;
		}

		@Override
		public boolean act() {
			if (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length()) {
				revealAround(pos);
			}
			if (Dungeon.hero != null && !Dungeon.hero.isAlive()) {
				destroy();
				return true;
			}
			// Never wake sleeping enemies; gently follow hero
			if (Dungeon.hero != null) {
				int oldPos = pos;
				if (Dungeon.level.distance(pos, Dungeon.hero.pos) > 2) {
					if (getCloser(Dungeon.hero.pos)) {
						spend(1f / speed());
						revealAround(pos);
						return moveSprite(oldPos, pos);
					}
				}
			}
			spend(TICK);
			return true;
		}

		private void revealAround(int center) {
			if (Dungeon.level == null) return;
			for (int n : PathFinder.NEIGHBOURS9) {
				int c = center + n;
				if (c >= 0 && c < Dungeon.level.length()) {
					Dungeon.level.mapped[c] = true;
					Dungeon.level.visited[c] = true;
				}
			}
			GameScene.updateFog(center, 1);
		}

		@Override
		public void die(Object cause) {
			super.die(cause);
			if (Dungeon.hero != null) {
				JingweiTracker tracker = Buff.affect(Dungeon.hero, JingweiTracker.class);
				tracker.onBirdDied(cursedForm);
			}
		}

		private static final String CURSED_FORM = "cursed_form";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CURSED_FORM, cursedForm);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			setCursedForm(bundle.getBoolean(CURSED_FORM));
		}
	}

	/** 木宝石楼层加成记录：确保召唤物每层只领取一次生命上限加成（存档安全）。 */
	public static class WoodFloorBonus extends Buff {

		{
			type = buffType.NEUTRAL;
		}

		private int lastFloor = -1;

		public boolean tryApplyForFloor(int depth) {
			if (lastFloor == depth) return false;
			lastFloor = depth;
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String LAST_FLOOR = "wood_last_floor";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LAST_FLOOR, lastFloor);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			lastFloor = bundle.contains(LAST_FLOOR) ? bundle.getInt(LAST_FLOOR) : -1;
		}
	}
}
