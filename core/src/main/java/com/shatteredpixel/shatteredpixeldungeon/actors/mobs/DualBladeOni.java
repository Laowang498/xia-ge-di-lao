package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DemonSlayerBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 双刃鬼武士（地狱十八层精英，占位精灵）：
 * - HP 225 / 防御 3~18 / 攻 12~20 / 命中 60 / 闪避 30；
 * - 掉落：鬼灭之刃（首次 30% / 后续 10%）；武士药水按确认暂跳过；
 * - 被动：每损失 1% HP +2% 攻速和移速（绝命精英 +3%）、+1% 伤害增幅；
 *   受冻伤/冰冻/水爆熄灭后增幅归零，4 回合后每回合恢复 25%；
 * - 烈火斩（CD 9 / 初始 6）：绝命精英首次血量跌破 50% 无视冷却自动释放，无效过量伤害并获 5 回合霸体；
 *   怒吼消耗 1 回合，2 格内敌人虚弱 3 回合 + 减速 50% 3 回合，清除自身负面，刀刃点燃 5 回合。
 */
public class DualBladeOni extends Mob {

	public static final int SKILL_CD = 9;
	public static final int SKILL_INIT_CD = 6;

	private int skillCd = SKILL_INIT_CD;
	private int bladeFireTurns = 0;
	private int suppressTurns = 0;
	private float recoverPct = 1f;
	private int superArmorTurns = 0;
	private boolean eliteTriggered = false;

	{
		spriteClass = Hell18Sprite.Oni.class;
		HP = HT = 225;
		defenseSkill = 30;
		EXP = 18;
		maxLvl = 30;
		properties.add(Property.DEMONIC);
	}

	@Override
	public int attackSkill(Char target) {
		return 60;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(3, 18);
	}

	private int missingPercent() {
		if (HT <= 0) return 0;
		return Math.max(0, Math.min(100, Math.round((HT - HP) * 100f / HT)));
	}

	private float passiveScale() {
		if (suppressTurns > 0) return 0f;
		return Math.max(0f, Math.min(1f, recoverPct));
	}

	@Override
	public float speed() {
		float sp = super.speed();
		float perPct = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 0.03f : 0.02f;
		return sp * (1f + missingPercent() * perPct * passiveScale());
	}

	@Override
	public float attackDelay() {
		float perPct = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 0.03f : 0.02f;
		float mult = 1f + missingPercent() * perPct * passiveScale();
		return super.attackDelay() / Math.max(0.1f, mult);
	}

	@Override
	public int damageRoll() {
		return applyRage(Random.NormalIntRange(12, 20));
	}

	public int applyRage(int base) {
		float amp = 1f + missingPercent() * 0.01f * passiveScale();
		return Math.max(1, Math.round(base * amp));
	}

	@Override
	public boolean isImmune(Class effect) {
		if (superArmorTurns > 0 && effect != null) {
			if (effect == Paralysis.class || effect == Terror.class || effect == Charm.class
					|| effect == Roots.class || effect == Vertigo.class || effect == Sleep.class
					|| effect == Frost.class || effect == Slow.class || effect == Cripple.class) {
				return true;
			}
		}
		return super.isImmune(effect);
	}

	public boolean flaming() { return bladeFireTurns > 0; }

	public void extinguishFlame() {
		bladeFireTurns = 0;
		suppressTurns = 4;
		recoverPct = 0f;
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "extinguished"));
		}
	}

	public int chessCooldownRemaining() { return skillCd; }

	@Override
	protected boolean act() {
		if (chessUnit != null && !dueling) return super.act();
		if (superArmorTurns > 0) superArmorTurns--;
		if (bladeFireTurns > 0) bladeFireTurns--;
		if (suppressTurns > 0) {
			suppressTurns--;
		} else if (recoverPct < 1f) {
			recoverPct = Math.min(1f, recoverPct + 0.25f);
		}
		if (skillCd > 0) skillCd--;

		// 火焰粒子随损血比例增强
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos] && suppressTurns <= 0) {
			int count = Math.min(6, 1 + missingPercent() / 20);
			CellEmitter.get(pos).burst(FlameParticle.FACTORY, count);
		}

		if (skillCd <= 0 && !chessActiveBlocked() && state == HUNTING && enemy != null && enemy.isAlive()
				&& Dungeon.level != null && Dungeon.level.distance(pos, enemy.pos) <= 2) {
			castFlameSlash(false);
			spend(TICK);
			return true;
		}
		return super.act();
	}

	private void castFlameSlash(boolean fromElitePassive) {
		skillCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, SKILL_CD);
		bladeFireTurns = 5;
		Hell18Sprite.showSpecial(this);
		suppressTurns = 0;
		recoverPct = 1f;
		if (fromElitePassive) {
			superArmorTurns = 5;
		}

		// 移除自身负面效果
		for (Buff b : buffs().toArray(new Buff[0])) {
			if (b.type == Buff.buffType.NEGATIVE) {
				b.detach();
			}
		}

		// 怒吼：对 2 范围敌人施加虚弱 3 回合 + 减速 50%（Cripple 3 回合）
		if (Dungeon.level != null) {
			for (Char ch : Actor.chars()) {
				if ((chessUnit == null || isChessOpponent(ch)) && ch != this && ch.isAlive() && ch.alignment != alignment
						&& ch.alignment != Alignment.NEUTRAL
						&& Dungeon.level.distance(pos, ch.pos) <= 2) {
					Buff.affect(ch, Weakness.class, 3f);
					Buff.affect(ch, Cripple.class, 3f);
				}
			}
		}

		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "roar"));
			CellEmitter.get(pos).burst(FlameParticle.FACTORY, 14);
			Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
		}
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (bladeFireTurns > 0 && enemy != null && enemy.isAlive()) {
			boolean wasBurning = enemy.buff(Burning.class) != null;
			int fireDmg = Random.NormalIntRange(4, 7);
			int hpBefore = enemy.HP;
			enemy.damage(fireDmg, new Burning());
			int actualFire = Math.max(0, hpBefore - enemy.HP);
			if (enemy.isAlive()) {
				Buff.affect(enemy, Burning.class).reignite(enemy, 3f);
			}
			if (wasBurning && actualFire > 0) {
				int heal = Math.min(actualFire * 2, HT - HP);
				if (heal > 0) {
					HP += heal;
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
					}
				}
			}
		}
		return damage;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (src instanceof Frost || src instanceof Chill || src instanceof AquaBrew) {
			extinguishFlame();
		}
		// 绝命精英：受击导致血量低于 50% 时无视冷却自动释放烈火斩，无效过量伤害并获 5 回合霸体
		if (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) && !eliteTriggered && isAlive()) {
			int half = Math.max(1, Math.round(HT * 0.5f));
			if (HP >= half && HP - dmg < half) {
				eliteTriggered = true;
				HP = Math.max(1, half - 1);
				castFlameSlash(true);
				return;
			}
		}
		super.damage(dmg, src);
		if (buff(Chill.class) != null || buff(Frost.class) != null) {
			extinguishFlame();
		}
	}

	@Override
	public void die(Object cause) {
		if (chessUnit != null) {
			super.die(cause);
			return;
		}
		super.die(cause);
		if (Dungeon.level != null && !Hell18MobHelper.oniBladeDropped) {
			float bladeChance = Hell18MobHelper.oniKilled ? 0.15f : 0.35f;
			if (Random.Float() < bladeChance) {
				Hell18MobHelper.oniBladeDropped = true;
				Dungeon.level.drop(new DemonSlayerBlade(), pos).sprite.drop();
			}
			// TODO: 武士药水（15%，全局上限 2）——用户确认本轮先跳过该物品
		}
		Hell18MobHelper.oniKilled = true;
	}

	private static final String SKILL = "oni_skill_cd";
	private static final String FIRE = "oni_blade_fire";
	private static final String SUPP = "oni_suppress";
	private static final String REC = "oni_recover";
	private static final String SA = "oni_super_armor";
	private static final String TRIG = "oni_elite_trig";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(SKILL, skillCd);
		bundle.put(FIRE, bladeFireTurns);
		bundle.put(SUPP, suppressTurns);
		bundle.put(REC, recoverPct);
		bundle.put(SA, superArmorTurns);
		bundle.put(TRIG, eliteTriggered);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		skillCd = bundle.contains(SKILL) ? bundle.getInt(SKILL) : SKILL_INIT_CD;
		bladeFireTurns = bundle.contains(FIRE) ? bundle.getInt(FIRE) : 0;
		suppressTurns = bundle.contains(SUPP) ? bundle.getInt(SUPP) : 0;
		recoverPct = bundle.contains(REC) ? bundle.getFloat(REC) : 1f;
		superArmorTurns = bundle.contains(SA) ? bundle.getInt(SA) : 0;
		eliteTriggered = bundle.contains(TRIG) && bundle.getBoolean(TRIG);
	}
}
