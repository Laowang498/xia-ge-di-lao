package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Hell18Vfx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.SoulPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 死神（地狱十八层及其他五阶地图精英，占位精灵）：
 * - HP：24（词条模式 +6，绝命精英 +4）——覆写 applyEliteBoost 防止被 RARE 翻倍；
 * - 攻击：40（词条模式 +5，绝命精英 +8，困难词条挑战 +5）；命中 60 / 闪避 0；
 * - 掉落：10% 死神镰刀，30% 灵魂药水；
 * - 特性：始终飞行（含二阶段）；一阶段始终无实体（受击伤害压为 1），绝命精英下无实体期间霸体免控；
 * - 攻击方式：第 1 回合标记前方 5 格直线（可斜向），第 2 回合快速位移到终点并对沿途敌人造成物理伤害（无实体可穿墙）；
 *   每位移 3 次，下次位移到终点时追加一圈旋转血斩：1 范围 20~40 物理伤害（绝命精英 +6，词条模式 +10），
 *   二阶段时每命中 1 个单位恢复自身 15（绝命精英 25）点血量；
 * - 被动：首次死亡拒绝死亡，失去无实体效果，血量变为 150（保留飞行）。
 */
public class Reaper extends Mob {

	private boolean phase2 = false;
	private boolean intangible = true;
	private int dashCount = 0;
	private int attacks, restRemaining;

	public boolean secondPhase() { return phase2; }

	private void recordAttack() {
		if (++attacks >= 6) {
			attacks = 0;
			restRemaining = 2;
			if (sprite != null && sprite.visible) sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "rest"));
		}
	}

	@Override
	protected boolean doAttack(Char enemy) {
		recordAttack();
		return super.doAttack(enemy);
	}
	private int[] markedPath = null;
	private boolean statsInitialized = false;

	{
		spriteClass = Hell18Sprite.Harvester.class;
		HP = HT = 24;
		defenseSkill = 0;
		flying = true;
		EXP = 20;
		maxLvl = 30;
		properties.add(Property.DEMONIC);
	}

	public Reaper() {
		super();
		initChallengeStats();
	}

	private void initChallengeStats() {
		if (statsInitialized) return;
		statsInitialized = true;
		int hp = 24;
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) hp += 6;
		if (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)) hp += 4;
		HP = HT = hp;
	}

	@Override
	public void applyEliteBoost() {
		if (eliteBoosted) return;
		eliteBoosted = true;
		// 严格按死神规则：绝命精英仅 +4 HP（不走 Bestiary.RARE 翻倍逻辑）
		if (!statsInitialized) {
			initChallengeStats();
		} else if (!phase2 && Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)) {
			HT += 4;
			HP += 4;
		}
		onEliteBoost();
	}

	private int dashAttackDamage() {
		if (chessUnit != null) return chessUnit.kit.attackRoll(this, true);
		int atk = 40;
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) atk += 5;
		if (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)) atk += 8;
		if (SPDSettings.harderAffixChallenge()) atk += 5;
		return atk;
	}

	@Override
	public int damageRoll() {
		return dashAttackDamage();
	}

	@Override
	public int attackSkill(Char target) {
		return 60;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return 0;
	}

	@Override
	public boolean isImmune(Class effect) {
		if (intangible && Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) && effect != null) {
			if (effect == Paralysis.class || effect == Terror.class || effect == Charm.class
					|| effect == Roots.class || effect == Vertigo.class || effect == Sleep.class
					|| effect == Frost.class || effect == Slow.class || effect == Cripple.class) {
				return true;
			}
		}
		return super.isImmune(effect);
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && !dueling) return super.act();
		if (restRemaining > 0) {
			restRemaining--;
			spend(TICK);
			return true;
		}
		// 第 2 回合：若已标记直线，立即快速位移到终点并结算沿途伤害
		if (markedPath != null && markedPath.length > 0 && Dungeon.level != null) {
			int[] path = markedPath;
			markedPath = null;
			executeDash(path);
			recordAttack();
			spend(TICK);
			return true;
		}

		// 第 1 回合：锁定目标方向，标记前方 5 格直线（支持斜向）
		if (state == HUNTING && enemy != null && enemy.isAlive() && Dungeon.level != null) {
			int dist = Dungeon.level.distance(pos, enemy.pos);
			if (dist <= 5) {
				markedPath = buildDashLine(pos, enemy.pos, 5);
				if (markedPath.length > 0) {
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.WARNING, Messages.get(this, "mark"));
					}
					for (int cell : markedPath) {
						if (Dungeon.level.heroFOV[cell]) {
							CellEmitter.get(cell).burst(ShadowParticle.CURSE, 4);
						}
					}
					spend(TICK);
					return true;
				}
			}
		}

		return super.act();
	}

	private int[] buildDashLine(int from, int to, int maxSteps) {
		int w = Dungeon.level.width();
		int fx = from % w, fy = from / w;
		int tx = to % w, ty = to / w;
		int dx = Integer.compare(tx, fx);
		int dy = Integer.compare(ty, fy);
		if (dx == 0 && dy == 0) return new int[0];

		ArrayList<Integer> list = new ArrayList<>();
		int cx = fx, cy = fy;
		for (int i = 0; i < maxSteps; i++) {
			cx += dx;
			cy += dy;
			if (cx < 1 || cx >= w - 1 || cy < 1 || cy >= Dungeon.level.height() - 1) break;
			int cell = cy * w + cx;
			if (!intangible && Dungeon.level.solid[cell]) break;
			list.add(cell);
		}
		int[] arr = new int[list.size()];
		for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
		return arr;
	}

	private void executeDash(int[] path) {
		int finalPos = pos;
		int dmg = dashAttackDamage();
		for (int cell : path) {
			Char victim = Actor.findChar(cell);
			if ((chessUnit == null || isChessOpponent(victim)) && victim != null && victim != this && victim.isAlive()
					&& victim.alignment != alignment && victim.alignment != Alignment.NEUTRAL) {
				victim.damage(Math.max(1, dmg - victim.drRoll()), this);
			}
			// 若终点有单位且不可重叠，则停在前一个空位；否则落到该格
			if (Actor.findChar(cell) == null && (chessUnit == null || (!Dungeon.level.solid[cell] && com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(cell)))) {
				finalPos = cell;
			}
		}
		if (finalPos != pos) {
			int oldPos = pos;
			pos = finalPos;
			if (sprite != null) {
				sprite.move(oldPos, pos);
			}
		}
		dashCount++;
		// 每位移 3 次，下次（第 4 次）位移终点追加一圈旋转血斩
		if (dashCount >= 4) {
			dashCount = 0;
			executeBloodSlash();
		}
	}

	private void executeBloodSlash() {
		Hell18Vfx.reaperSweep(pos, sprite);
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 0.7f);
		int bonus = (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 6 : 0)
				+ (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) ? 10 : 0);
		int hitCount = 0;
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = pos + off;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar(c);
			if ((chessUnit == null || isChessOpponent(ch)) && ch != null && ch != this && ch.isAlive()
					&& ch.alignment != alignment && ch.alignment != Alignment.NEUTRAL) {
				int slashDmg = Random.NormalIntRange(20, 40) + bonus;
				ch.damage(Math.max(1, slashDmg - ch.drRoll()), this);
				// 棋局三星死神：环斩命中处决 15% 血量以下的敌人并掉落 10~20 金币（对 BOSS 减半）
				if (chessUnit != null && chessUnit.star >= 3 && ch.isAlive() && ch.HP * 100L <= ch.HT * 15L) {
					boolean isBoss = ch instanceof Mob && (((Mob) ch).chessBoss || ((Mob) ch).isBossMob());
					int gold = Random.NormalIntRange(10, 20);
					if (isBoss) gold = Math.max(1, gold / 2);
					ch.HP = 0;
					ch.die(this);
					if (chessUnit.side == com.shatteredpixel.shatteredpixeldungeon.ChessUnit.SIDE_RED) {
						com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.awardGold(gold, ch.pos);
					}
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.NEGATIVE, "处决! +" + gold + "金");
					}
				}
				hitCount++;
			}
		}
		if (phase2 && hitCount > 0) {
			int perHit = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 25 : 15;
			int heal = Math.min(hitCount * perHit, HT - HP);
			if (heal > 0) {
				HP += heal;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
			}
		}
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg <= 0) return;
		if (intangible && dmg > 1) {
			dmg = 1;
		}
		if (chessUnit == null && HP - dmg <= 0 && !phase2) {
			phase2 = true;
			intangible = false;
			flying = true; // 二阶段保留飞行
			HT = 150;
			HP = 150;
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "phase2"));
				CellEmitter.get(pos).burst(ShadowParticle.UP, 16);
				Sample.INSTANCE.play(Assets.Sounds.DEATH, 0.9f, 0.6f);
			}
			return;
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		if (chessUnit != null && !phase2) {
			phase2 = true;
			intangible = false;
			flying = true;
			HP = HT = com.shatteredpixel.shatteredpixeldungeon.ChessKit.reaperSecondPhaseBaseHp(chessUnit)
					+ chessUnit.kit.reaperBonus(chessUnit);
			chessUnit.hp = HP;
			Buff.prolong(this, Invisibility.class, 2f);
			if (sprite != null && sprite.visible) sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "phase2"));
			return;
		}
		if (chessUnit != null) {
			super.die(cause);
			return;
		}
		super.die(cause);
		if (Dungeon.level != null) {
			if (!Hell18MobHelper.reaperScytheDropped) {
				float scytheChance = Hell18MobHelper.reaperKilled ? 0.15f : 0.35f;
				if (Random.Float() < scytheChance) {
					Hell18MobHelper.reaperScytheDropped = true;
					Dungeon.level.drop(new ReaperScythe(), pos).sprite.drop();
				}
			}
			if (Random.Float() < 0.30f) {
				Dungeon.level.drop(new SoulPotion(), pos).sprite.drop();
			}
		}
		Hell18MobHelper.reaperKilled = true;
	}

	private static final String P2 = "rp_p2";
	private static final String INTANG = "rp_intang";
	private static final String DASH = "rp_dash";
	private static final String MARK = "rp_mark";
	private static final String INIT = "rp_init";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(P2, phase2);
		bundle.put(INTANG, intangible);
		bundle.put(DASH, dashCount);
		bundle.put("reaper_attacks", attacks);
		bundle.put("reaper_rest", restRemaining);
		bundle.put(INIT, statsInitialized);
		if (markedPath != null) bundle.put(MARK, markedPath);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase2 = bundle.contains(P2) && bundle.getBoolean(P2);
		intangible = !bundle.contains(INTANG) || bundle.getBoolean(INTANG);
		attacks = Math.max(0, Math.min(5, bundle.getInt("reaper_attacks")));
		restRemaining = Math.max(0, Math.min(2, bundle.getInt("reaper_rest")));
		dashCount = bundle.contains(DASH) ? bundle.getInt(DASH) : 0;
		statsInitialized = bundle.contains(INIT) && bundle.getBoolean(INIT);
		markedPath = bundle.contains(MARK) ? bundle.getIntArray(MARK) : null;
		flying = true;
	}
}
