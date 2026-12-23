/*
 * 骑士天赋集中入口（T1~T4）。
 * 设计原则：游戏本体只加一行静态调用，所有判定/数值集中在本类，便于排错与后续调整。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HexShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class KnightTalentFuncs {

	//==================== 基础 ====================

	public static boolean isKnight(Char ch) {
		//本职业，或经"蜕变秘卷"获得骑士天赋的其他职业（各效果内部再按 hasTalent 判定）
		return ch instanceof Hero && Dungeon.hero == ch && ((Hero) ch).isClassOrMeta(HeroClass.KNIGHT);
	}

	public static int points(Hero hero, Talent t) {
		return hero == null ? 0 : hero.pointsInTalent(t);
	}

	private static int huntingCount(Hero hero) {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Mob)) continue;
			Mob m = (Mob) ch;
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
			if (m.state == m.HUNTING && m.isTargeting(hero)) n++;
		}
		return n;
	}

	private static boolean meleeAttack(Hero hero) {
		KindOfWeapon w = hero.belongings.attackingWeapon();
		return w instanceof MeleeWeapon;
	}

	public static boolean isShieldWeapon(Item item) {
		return item instanceof TrueShield || item instanceof RoundShield
				|| item instanceof CrystalShield || item instanceof SmallWoodenShield
				|| item instanceof GiantShield || item instanceof HexShield;
	}

	public static Weapon equippedShield(Hero hero) {
		if (hero == null) return null;
		KindOfWeapon w = hero.belongings.attackingWeapon();
		if (w instanceof Weapon && isShieldWeapon((Item) w)) return (Weapon) w;
		return null;
	}

	/** 绝望之盾：骑士持盾时力量需求视为 0。 */
	public static int effectiveSTRReq(Hero hero, Weapon weapon) {
		if (hero == null || weapon == null) return 0;
		if (isKnight(hero) && hero.pointsInTalent(Talent.K_DESPERATE_SHIELD) > 0
				&& isShieldWeapon(weapon)) {
			return 0;
		}
		return weapon.STRReq();
	}

	//==================== T1 ====================

	/** 骑士礼仪：进食开始挂记录 Buff（3 回合覆盖进食动作）。 */
	public static void onFoodEaten(Hero hero) {
		if (!isKnight(hero)) return;
		if (!hero.hasTalent(Talent.K_CHIVALRY)) return;
		Buff.affect(hero, KnightMealBuff.class, 3f);
	}

	/** 进食期间受伤标记（含被盾牌/格挡完全吸收的伤害）。 */
	public static void markMealDamage(Char target) {
		if (target instanceof Hero && isKnight(target)) {
			KnightMealBuff b = ((Hero) target).buff(KnightMealBuff.class);
			if (b != null) b.damaged = true;
		}
	}

	/** 无畏：负面状态免疫（按已损失生命提升概率）。 */
	public static boolean tryImmuneNegative(Char target) {
		if (!(target instanceof Hero) || !isKnight(target)) return false;
		Hero hero = (Hero) target;
		int p = points(hero, Talent.K_FEARLESS);
		if (p <= 0) return false;

		float base = p >= 2 ? 0.13f : 0.10f;
		float per = p >= 2 ? 0.06f : 0.05f;
		int missingTenths = (int) Math.floor((1f - hero.HP / (float) hero.HT) * 10f);
		float chance = Math.min(1f, base + per * missingTenths);
		if (Random.Float() < chance) {
			if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(KnightTalentFuncs.class, "immune"));
			return true;
		}
		return false;
	}

	/** 剑类专精：剑类近战武器额外 0~2 / 1~3。 */
	public static int swordMasteryBonus(Hero hero, KindOfWeapon wep) {
		if (!isKnight(hero)) return 0;
		if (!(wep instanceof MeleeWeapon) || !LegendarySwordBag.isSwordWeapon((Item) wep)) return 0;
		int p = points(hero, Talent.K_SWORD_MASTERY);
		if (p <= 0) return 0;
		return Random.NormalIntRange(p >= 2 ? 1 : 0, p >= 2 ? 3 : 2);
	}

	//==================== T2 · 盾牌 ====================

	public static KnightShieldBuff ensureShield(Hero hero) {
		if (!isKnight(hero)) return null;
		if (!hero.hasTalent(Talent.K_SHIELD) && !hero.hasTalent(Talent.K_CHARGE)) return null;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b == null) b = Buff.affect(hero, KnightShieldBuff.class);
		if (hero.hasTalent(Talent.K_SHIELD)) {
			com.shatteredpixel.shatteredpixeldungeon.ui.KnightShieldBar.ensure();
		}
		return b;
	}

	public static int shieldMax(Hero hero) {
		int max = 20 + hero.lvl;
		int mastery = points(hero, Talent.K_SHIELD_MASTERY);
		if (mastery > 0) max = Math.round(max * 1.25f);
		int desperate = points(hero, Talent.K_DESPERATE_SHIELD);
		if (desperate >= 2) max = Math.round(max * (desperate >= 3 ? 1.4f : 1.2f));
		return Math.max(1, max);
	}

	/** 伤害吸收入口（由 Char.damage 调用），返回英雄实际承受的伤害。 */
	public static int onKnightDamaged(Hero hero, int dmg, Object src) {
		if (!isKnight(hero) || dmg <= 0) return dmg;
		KnightShieldBuff b = ensureShield(hero);
		if (b == null) return dmg;
		return b.absorb(hero, dmg, src);
	}

	/**
	 * 近战/远程物理格挡（由 Hero.defenseProc 在护甲 DR 之前调用）。
	 * 与老鼠守卫 ShieldPool 同口径：盾牌承受的是「减防前」的伤害；
	 * 主动格挡期间近战全额扣盾、远程按 50% 扣盾；非格挡状态只走 +1/+2 概率固定值抵挡。
	 */
	public static int onKnightDefense(Hero hero, Char enemy, int damage) {
		if (!isKnight(hero) || damage <= 0 || enemy == null) return damage;
		KnightShieldBuff b = ensureShield(hero);
		if (b == null || b.isBroken() || b.hp <= 0) return damage;

		boolean ranged = Dungeon.level != null && !Dungeon.level.adjacent(hero.pos, enemy.pos);
		if (b.active) {
			int toShield = ranged ? Math.max(1, Math.round(damage * 0.5f)) : damage;
			b.blockDamage(hero, toShield);
			return 0;
		}

		// 非格挡状态：+1/+2 概率额外抵挡固定值（不耗盾血）
		int p = points(hero, Talent.K_SHIELD);
		if (p > 0) {
			float chance = p >= 2 ? 0.5f : 0.3f;
			if (Random.Float() < chance) {
				int flat = p >= 2 ? Random.NormalIntRange(3, 7) : Random.NormalIntRange(2, 5);
				b.showFlatBlock(hero);
				return Math.max(0, damage - flat);
			}
		}
		return damage;
	}

	/** 护甲提升 / 不灭：额外防御（Hero.drRoll 调用）。 */
	public static int drBonus(Hero hero) {
		return drBonus(hero, false);
	}

	/** 与 drBonus 同口径的上限版本（Hero.drMaxValue 调用，不能掷随机数）。 */
	public static int drBonusMax(Hero hero) {
		return drBonus(hero, true);
	}

	private static int drBonus(Hero hero, boolean max) {
		if (!isKnight(hero)) return 0;
		int dr = 0;
		int p = points(hero, Talent.K_ARMOR_BOOST);
		if (p > 0 && hero.belongings.armor() != null) {
			KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
			if (b != null && !b.isBroken()) {
				dr += max ? 2 : Random.NormalIntRange(1, 2);
			}
		}
		dr += undyingDR(hero);
		return dr;
	}

	/** 护甲提升（盾碎）乘区：返回护甲 DR 的倍率。 */
	public static float brokenArmorMultiplier(Hero hero) {
		if (!isKnight(hero)) return 1f;
		int p = points(hero, Talent.K_ARMOR_BOOST);
		if (p <= 0) return 1f;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b == null || !b.isBroken()) return 1f;
		return p >= 2 ? 1.13f : 1.08f;
	}

	/** 因为怕痛：护甲百分比减伤（替代原 DR）。 */
	public static int applyArmorPercentDR(Hero hero, int dmg, Object src) {
		if (!isKnight(hero) || dmg <= 0) return dmg;
		Armor armor = hero.belongings.armor();
		if (armor == null || armor.knightPctMax <= 0f) return dmg;
		//「因为怕痛」只转化物理减伤：魔法/毒/燃烧等非物理来源不享受
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(src)) return dmg;

		float pct = armor.knightPctMin + Random.Float() * (armor.knightPctMax - armor.knightPctMin);
		pct = Math.min(0.95f, Math.max(0f, pct));
		return Math.max(0, Math.round(dmg * (1f - pct)));
	}

	//==================== T2/T3 · 冲锋 / 位移 ====================

	/** 冲锋扫描：新进入视野且索敌英雄的敌人 → 2 回合冲锋。 */
	public static void chargeScan(Hero hero) {
		if (!isKnight(hero) || !hero.hasTalent(Talent.K_CHARGE)) return;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b == null) return;

		boolean granted = false;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Mob)) continue;
			Mob m = (Mob) ch;
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
			if (m.state != m.HUNTING || !m.isTargeting(hero)) continue;
			if (!Dungeon.level.heroFOV[m.pos]) continue;
			//冷却期间也记录为「已见」：否则冷却结束时视野里的旧敌人会集体补触发一次冲锋
			if (!b.seenHunters.add(m.id())) continue;
			if (b.chargeCooldown > 0) continue;
			Buff.affect(hero, KnightChargeBuff.class, 2f);
			b.chargeCooldown = 15;
			granted = true;
		}

		//冲锋不是无感被动：获得/刷新时给明确的文字与音效反馈
		if (granted && hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(KnightTalentFuncs.class, "charge_ready"));
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		}
	}

	/** 攻击距离加成（冲锋 / 巨大化 / 英灵）。 */
	public static int reachBonus(Char owner) {
		if (!(owner instanceof Hero) || !isKnight(owner)) return 0;
		Hero hero = (Hero) owner;
		int bonus = 0;
		KnightChargeBuff cb = hero.buff(KnightChargeBuff.class);
		if (cb != null && !cb.consumed) {
			bonus += points(hero, Talent.K_CHARGE) >= 2 ? 3 : 2;
		}
		KnightGiantBuff gb = hero.buff(KnightGiantBuff.class);
		if (gb != null) bonus += gb.reachBonus();
		KnightSpiritBuff sb = hero.buff(KnightSpiritBuff.class);
		if (sb != null) bonus += 3;
		return bonus;
	}

	/** 攻击开始：冲锋冲刺到目标相邻格并消耗 Buff；任何攻击都会解除当前格挡架势。 */
	public static void onAttackStart(Hero hero, Char enemy) {
		if (!isKnight(hero)) return;

		//任何攻击动作都会解除当前格挡架势
		KnightShieldBuff shieldBuff = hero.buff(KnightShieldBuff.class);
		KnightChargeBuff chargeBuff = hero.buff(KnightChargeBuff.class);
		//先记录起手瞬间是否处于格挡：冲锋的「格挡期间击退」必须在解除格挡前捕获，
		//否则该效果永远无法触发（旧实现即如此）。
		if (chargeBuff != null) {
			chargeBuff.blockAtStart = shieldBuff != null && shieldBuff.active && !shieldBuff.isBroken();
		}
		if (shieldBuff != null && shieldBuff.active){
			shieldBuff.active = false;
			shieldBuff.autoBlocked = false;
			if (hero.sprite != null) hero.sprite.idle();
		}

		//堵门的肌肉监狱守卫（EventMuscleGuard）不是真正的敌人：不还手、免疫伤害。
		//攻击它不算「下一次近战攻击」——不消耗冲锋、不冲刺、不击退（否则会瞬移进锁房/把守卫撞离门口）。
		if (enemy instanceof EventMuscleGuard) return;

		if (!meleeAttack(hero)) return;
		KnightChargeBuff cb = hero.buff(KnightChargeBuff.class);
		if (cb == null || cb.consumed) return;

		cb.consumed = true;
		//位移本身已提前到 Hero.actAttack 的攻击动画**之前**（startChargeDash：跑动帧 + 拖尾 + 落位）。
		//这里不再调用 ScrollOfTeleportation.appear —— 旧写法在这里瞬移会表现成「先挥刀后瞬移」，
		//而且容易和攻击动画/精灵落位打架（2026-10-30 玩家要求改成真正的冲锋）。
		//若还有别的攻击入口没走冲刺分支，就等于原地隔空攻击，不会再有传送。
	}

	/**
	 * 骑士·冲锋（2026-10-30 玩家口径）：在**攻击动画之前**完成整段冲刺演出。
	 * 返回 true 表示本回合已接管：调用方不要再播普通攻击动画，抵达后由 onArrive 继续挥击。
	 *
	 * 与旧实现的区别：旧版在 Char.attack 里（攻击动画播完之后）用 appear() 瞬移，
	 * 玩家看到的是「先砍一刀再瞬移」；这里改成「跑动帧滑行 → 落位扬尘 → 挥击 → 命中闪光」。
	 *
	 * 精灵安全：位移只用 Pushing 做精灵滑行（引擎自带 isMoving 回合锁），
	 * 落位逻辑（pos / occupyCell / FOV）在滑行结束的回调里一次性写入，避免中途出现
	 * "位置已变但精灵还在旧格"或"贴图停在半路"的状态。
	 */
	public static boolean startChargeDash(final Hero hero, final Char enemy, final Callback onArrive) {
		if (hero == null || enemy == null || onArrive == null) return false;
		if (!isKnight(hero) || !hero.hasTalent(Talent.K_CHARGE)) return false;
		if (enemy instanceof EventMuscleGuard) return false;
		if (!meleeAttack(hero)) return false;

		KnightChargeBuff cb = hero.buff(KnightChargeBuff.class);
		if (cb == null || cb.consumed) return false;
		//被定身/缠绕时不能冲刺（否则会“挣脱”控制）——只保留原地隔空攻击
		if (hero.rooted) return false;
		if (Dungeon.level.distance(hero.pos, enemy.pos) <= 1) return false;
		//直线中途有墙/门 → 不冲刺（保留隔空攻击）
		if (!chargePathClear(hero.pos, enemy.pos)) return false;

		final int dest = chargeDestCell(hero.pos, enemy.pos);
		if (dest == -1) return false;

		cb.consumed = true;
		final int from = hero.pos;

		//演出：跑动帧 + 起跑扬尘 + 冲刺音效（视野内才出声，避免黑屏区也响）
		if (hero.sprite != null) {
			if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
				((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).startChargeRun();
			}
			if (!KnightOrielFx.chargeDust(hero.sprite, from)) CellEmitter.get(from).burst(Speck.factory(Speck.DUST), 4);
			if (Dungeon.level.heroFOV[from] || Dungeon.level.heroFOV[dest]) {
				Sample.INSTANCE.play(Assets.Sounds.MISS, 0.6f, 1.4f);
				//拖尾：挂在精灵身上，随滑行一路撒灰
				if (!KnightOrielFx.chargeTrail(hero.sprite)) hero.sprite.emitter().start(Speck.factory(Speck.DUST), 0.03f, 6);
			}
		}

		if (hero.sprite != null && hero.sprite.parent != null) {
			final com.shatteredpixel.shatteredpixeldungeon.levels.Level dashLevel = Dungeon.level;
			//不进 Actor 队列：英雄攻击前引擎正停在英雄身上等回调，队列不推进，排队会卡约 5 秒
			new Pushing(hero, from, dest, new Callback() {
				@Override
				public void call() {
					//换层等极端情况：不再写旧层坐标，直接结束演出
					if (Dungeon.level != dashLevel) {
						onArrive.call();
						return;
					}
					//落位（Pushing 只做精灵滑行，不写 Char.pos）：与 ChainWand.placeChar 同口径
					hero.pos = dest;
					if (hero.sprite != null) hero.sprite.place(dest);
					Dungeon.level.occupyCell(hero);
					Dungeon.observe();
					GameScene.updateFog();
					//落点扬尘 + 轻微震屏（命中闪光在 chargeKnockback 里）
					if (!KnightOrielFx.chargeDust(hero.sprite, dest)) CellEmitter.get(dest).burst(Speck.factory(Speck.DUST), 5);
					PixelScene.shake(0.3f, 0.3f);
					onArrive.call();
				}
			}).startNow();
		} else {
			//没有可演出的精灵时直接落位，保证回合不卡死
			hero.pos = dest;
			Dungeon.level.occupyCell(hero);
			Dungeon.observe();
			GameScene.updateFog();
			onArrive.call();
		}
		return true;
	}

	/** 冲锋落点：目标 8 邻格中可站立、无角色、非 avoid（悬崖等）的空格；没有返回 -1。 */
	private static int chargeDestCell(int from, int enemyPos) {
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = enemyPos + i;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (c == from) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.avoid[c]) continue;
			if (Actor.findChar(c) != null) continue;
			return c;
		}
		return -1;
	}

	/** Bresenham 直线（不含两端点）：中途存在阻挡地块（solid）则返回 false，冲锋不生效。 */
	private static boolean chargePathClear(int from, int to){
		int w = Dungeon.level.width();
		int x0 = from % w, y0 = from / w;
		int x1 = to % w, y1 = to / w;
		int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
		int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
		int err = dx - dy;
		int x = x0, y = y0;
		while (true){
			if (x == x1 && y == y1) break;
			int e2 = 2 * err;
			if (e2 > -dy){ err -= dy; x += sx; }
			if (e2 < dx){ err += dx; y += sy; }
			if (x == x1 && y == y1) break;
			if (Dungeon.level.solid[x + y * w]) return false;
		}
		return true;
	}

	/** 冲锋命中：格挡期间击退，撞墙追加伤害与麻痹。 */
	private static void chargeKnockback(Hero hero, Char enemy) {
		KnightChargeBuff cb = hero.buff(KnightChargeBuff.class);
		if (cb == null || !cb.consumed) return;
		boolean blockedAtStart = cb.blockAtStart;
		//冲锋命中（2026-10-31 玩家口径）：不要光效，只保留撞击音
		Sample.INSTANCE.play(Assets.Sounds.HIT, 0.9f, 0.9f);
		cb.detach();

		if (!blockedAtStart) return;
		if (Dungeon.level.distance(hero.pos, enemy.pos) > 1) return;

		int w = Dungeon.level.width();
		int dx = Integer.signum((enemy.pos % w) - (hero.pos % w));
		int dy = Integer.signum((enemy.pos / w) - (hero.pos / w));
		int dest = enemy.pos + dy * w + dx;
		boolean blocked = dest < 0 || dest >= Dungeon.level.length()
				|| !Dungeon.level.passable[dest] || Actor.findChar(dest) != null;

		if (!blocked) {
			ScrollOfTeleportation.appear(enemy, dest);
		} else {
			int p = points(hero, Talent.K_CHARGE);
			int dmg = Math.max(1, Math.round(enemy.HT * (p >= 2 ? 0.07f : 0.05f)));
			enemy.damageFromPhysicalAttack(dmg, hero);
			Buff.affect(enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, p >= 2 ? 2f : 1f);
			if (enemy.sprite != null) enemy.sprite.showStatus(CharSprite.WARNING, Messages.get(KnightTalentFuncs.class, "crash"));
		}
	}

	//==================== T2/T3 · 命中 ====================

	/** 近战命中统一入口。注意：击杀时 Char.attack 会提前 return，本方法由击杀分支单独调用。 */
	public static void onMeleeHit(Hero hero, Char enemy, int effectiveDamage, boolean attackEffect) {
		if (!isKnight(hero) || !meleeAttack(hero)) return;
		if (enemy == null) return;
		boolean alive = enemy.isAlive();

		if (alive) chargeKnockback(hero, enemy);

		if (!attackEffect) return;

		// 七进七出：低血量命中回血（击杀那一击也应回血）
		sevenHeal(hero);

		// 横斩计数（击杀也计数）
		if (hero.hasTalent(Talent.K_HORIZONTAL_SLASH)) {
			KnightSlashCounterBuff counter = hero.buff(KnightSlashCounterBuff.class);
			if (counter == null) counter = Buff.affect(hero, KnightSlashCounterBuff.class);
			counter.count++;
			//文案：每 3 次近战攻击后，「下一次」攻击触发横斩（第 4 次）
			if (counter.count > 3) {
				counter.count = 0;
				horizontalSlash(hero, enemy, effectiveDamage);
			}
		}

		// 圣光打击（圣光之盾 T4）：真实伤害，目标已死则不结算
		KnightHolyShieldBuff holy = hero.buff(KnightHolyShieldBuff.class);
		if (alive && holy != null && holy.strikeMax > 0) {
			int dmg = Random.NormalIntRange(holy.strikeMin, holy.strikeMax);
			// 按文档：受法术增幅/珠光护手（魔法固定加值 + 魔法倍率）影响
			dmg = Math.max(1, Math.round(
					(dmg + com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.armorMagicFlatBonus())
							* com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.magicMultiplier()));
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.dealTrueDamage(enemy, dmg, hero);
			if (enemy.sprite != null) {
				enemy.sprite.showStatus(CharSprite.POSITIVE,
						Messages.get(KnightTalentFuncs.class, "holy_strike"));
			}
		}

		// 巨大化光波 / 英灵剑刃光波：即使主目标被这一击打死，光波也必须继续沿路径飞出
		if (hero.buff(KnightGiantBuff.class) != null) {
			giantWave(hero, enemy, effectiveDamage);
		}
		if (hero.buff(KnightSpiritBuff.class) != null) {
			spiritWave(hero, enemy, effectiveDamage);
		}
	}

	/** 横斩：主目标额外百分比，左右两格次级伤害。 */
	private static void horizontalSlash(Hero hero, Char enemy, int dmg) {
		int p = points(hero, Talent.K_HORIZONTAL_SLASH);
		float main = p >= 3 ? 0.15f : p >= 2 ? 0.10f : 0.05f;
		float side = p >= 3 ? 0.65f : p >= 2 ? 0.50f : 0.30f;

		int extra = Math.max(1, Math.round(dmg * main));
		enemy.damageFromPhysicalAttack(extra, hero);

		int w = Dungeon.level.width();
		int dx = Integer.signum((enemy.pos % w) - (hero.pos % w));
		int dy = Integer.signum((enemy.pos / w) - (hero.pos / w));
		//垂直于英雄→目标方向的左右两格：列偏移 -dy/dy，行偏移 dx/-dx
		int[] sides = { enemy.pos + dx * w - dy, enemy.pos - dx * w + dy };

		for (int cell : sides) {
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Char sideEnemy = Actor.findChar(cell);
			if (sideEnemy == null || sideEnemy == hero || sideEnemy.alignment == hero.alignment) continue;
			int sideDmg = Math.max(1, Math.round(dmg * side));
			sideEnemy.damageFromPhysicalAttack(sideDmg, hero);
			//次级目标附带 50% 的攻击特效（攻击 proc / 附魔 proc）
			if (Random.Float() < 0.5f) {
				hero.attackProc(sideEnemy, sideDmg);
				KindOfWeapon sideWep = hero.belongings.attackingWeapon();
				if (sideWep instanceof Weapon && ((Weapon) sideWep).enchantment != null) {
					((Weapon) sideWep).enchantment.proc((Weapon) sideWep, hero, sideEnemy, sideDmg);
				}
			}
			//+3：两侧命中触发七进七出回血，但只有 50% 效果
			if (p >= 3) {
				sevenHeal(hero, 0.5f);
			}
		}

		// 横斩特效：白色刀光从左向右掠过（不是 Flare 发光）
		com.shatteredpixel.shatteredpixeldungeon.effects.KnightSlashFx.show(enemy);
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1.2f, 1.1f);
	}

	/** 七进七出：按「本场战斗曾索敌自身」的敌人数提升近战伤害，持续到战斗结束。 */
	public static int sevenDamage(Hero hero, int dmg) {
		int p = points(hero, Talent.K_SEVEN_IN_OUT);
		if (p <= 0) return dmg;
		KnightSevenBuff b = hero.buff(KnightSevenBuff.class);
		if (b == null) b = Buff.affect(hero, KnightSevenBuff.class);
		//首次 act 之前也按当前索敌人数即时生效；战斗结束后 b.stacks 仍保留
		int n = Math.max(b.stacks, huntingCount(hero));
		if (n <= 0) return dmg;
		float per = p >= 3 ? 0.04f : p >= 2 ? 0.03f : 0.02f;
		return Math.round(dmg * (1f + n * per));
	}

	private static void sevenHeal(Hero hero) {
		sevenHeal(hero, 1f);
	}

	/** effectMultiplier：+3 横斩的次级目标只有 50% 回血效果。 */
	private static void sevenHeal(Hero hero, float effectMultiplier) {
		int p = points(hero, Talent.K_SEVEN_IN_OUT);
		if (p <= 0) return;
		float hpPct = hero.HP / (float) hero.HT;
		float threshold = p >= 3 ? 0.60f : 0.50f;
		if (hpPct >= threshold) return;

		int missing = hero.HT - hero.HP;
		int flat = Math.max(1, Math.round(p * effectMultiplier));
		float pct = (p >= 3 ? 0.05f : p >= 2 ? 0.04f : 0.03f) * effectMultiplier;
		int heal = Math.max(1, flat + Math.round(missing * pct));
		heal = Math.min(heal, hero.HT - hero.HP);
		if (heal > 0) {
			hero.HP += heal;
			if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
		}
	}

	/** 盾牌专精：手持盾牌武器时按盾血追加伤害。 */
	public static int shieldSpecialtyBonus(Hero hero, KindOfWeapon wep) {
		if (!isKnight(hero) || !isShieldWeapon((Item) wep)) return 0;
		int p = points(hero, Talent.K_SHIELD_SPECIALTY);
		if (p <= 0) return 0;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		int hp = b == null ? 0 : Math.max(0, b.hp);
		switch (p) {
			case 1:
				return Random.NormalIntRange(1 + Math.round(hp * 0.02f), 3 + Math.round(hp * 0.06f));
			case 2:
				return Random.NormalIntRange(1 + Math.round(hp * 0.03f), 3 + Math.round(hp * 0.07f));
			default:
				return Random.NormalIntRange(2 + Math.round(hp * 0.035f), 5 + Math.round(hp * 0.075f));
		}
	}

	//==================== T2 · 维修匠：物品自带回收按钮 ====================

	/** 是否允许把该物品回收为维修套件（骑士 + 维修匠 + 背包内未装备的近战武器/防具 + 本等级尚未回收）。 */
	public static boolean canRecycle(Item item, Hero hero) {
		if (!isKnight(hero) || item == null) return false;
		if (points(hero, Talent.K_REPAIRMAN) <= 0) return false;
		//只允许近战武器与防具；投掷类武器（MissileWeapon）不可回收
		if (!(item instanceof MeleeWeapon) && !(item instanceof Armor)) return false;
		if (item.isEquipped(hero)) return false;
		//英雄每级只能回收一次：上次回收后要升级才能再次回收
		if (hero.knightRecycleLevel >= hero.lvl) return false;
		return true;
	}

	/** 回收：把背包中的一件近战武器/防具转化为维修套件（2阶1个，每高1阶+1）。 */
	public static void recycleItem(Hero hero, Item item) {
		if (!canRecycle(item, hero)) return;

		int p = points(hero, Talent.K_REPAIRMAN);
		int tier;
		if (item instanceof Armor) {
			tier = ((Armor) item).tier;
		} else {
			tier = ((MeleeWeapon) item).tier;
		}
		int kits = Math.max(1, tier - 1);
		String name = item.name();

		item.detachAll(hero.belongings.backpack);
		Item kit = new com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit().quantity(kits);
		if (!kit.collect()) {
			Dungeon.level.drop(kit, hero.pos).sprite.drop();
		}
		//本等级已用掉回收机会；升到下一级后恢复一次
		hero.knightRecycleLevel = hero.lvl;

		GLog.p(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit.class,
				"recycled", name, kits));
		hero.sprite.operate(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.EVOKE);
		hero.spendAndNext(p >= 2 ? 2f : 3f);
		Item.updateQuickslot();
	}

	/** 多段武器：爪类 / 10 级成长之矛 / 银尖枪（主段承受全额保养加成，多段会放大收益）。 */
	public static boolean isMultiHitWeapon(KindOfWeapon wep) {
		if (wep instanceof ClawWeapon) return true;
		if (wep instanceof SilverSpear) return true;
		return wep instanceof GrowthSpear && ((GrowthSpear) wep).effLvl() >= 10;
	}

	/** 武器保养加成上限：多段武器最多 0~1，其余武器不设限。 */
	public static int maintenanceCap(KindOfWeapon wep) {
		return isMultiHitWeapon(wep) ? 1 : Integer.MAX_VALUE;
	}

	/** 武器保养：永久伤害加成（Hero.damageRoll 调用）。 */
	public static int maintenanceBonus(KindOfWeapon wep) {
		if (!(wep instanceof Weapon)) return 0;
		Weapon w = (Weapon) wep;
		int max = Math.min(w.maintenanceBonusMax, maintenanceCap(w));
		if (max <= 0) return 0;
		return Random.NormalIntRange(Math.min(w.maintenanceBonusMin, max), max);
	}

	//==================== T3 · 无畏骑士 / 不灭 ====================

	/** 无畏骑士被动：每层 +5% 移速；层数由 KnightFearlessBuff 维护并在脱战后衰竭。 */
	public static float fearlessSpeed(Hero hero) {
		if (hero.subClass != HeroSubClass.FEARLESS_KNIGHT) return 1f;
		KnightFearlessBuff b = hero.buff(KnightFearlessBuff.class);
		if (b == null) {
			int layers = (int) Math.floor((1f - hero.HP / (float) hero.HT) * 20f);
			return 1f + 0.05f * Math.max(0, Math.min(20, layers));
		}
		return 1f + 0.05f * Math.max(0, Math.min(20, b.stacks));
	}

	/** 不灭：读取 KnightUndyingBuff 已累积的树肤护甲（持续到战斗结束）。 */
	public static int undyingDR(Hero hero) {
		if (points(hero, Talent.K_UNDYING) <= 0) return 0;
		KnightUndyingBuff b = hero.buff(KnightUndyingBuff.class);
		if (b == null) b = Buff.affect(hero, KnightUndyingBuff.class);
		return Math.max(0, b.armor);
	}

	/** 子职业选择/读档/加点后，确保被动与战斗层数 Buff 已挂载。 */
	public static void ensureCombatBuffs(Hero hero) {
		if (hero == null || !hero.isClassOrMeta(HeroClass.KNIGHT)) return;
		if (hero.subClass == HeroSubClass.FEARLESS_KNIGHT) {
			Buff.affect(hero, KnightFearlessBuff.class);
		} else {
			KnightFearlessBuff b = hero.buff(KnightFearlessBuff.class);
			if (b != null) b.detach();
		}
		if (points(hero, Talent.K_SEVEN_IN_OUT) > 0) {
			Buff.affect(hero, KnightSevenBuff.class);
		} else {
			KnightSevenBuff b = hero.buff(KnightSevenBuff.class);
			if (b != null) b.detach();
		}
		if (points(hero, Talent.K_UNDYING) > 0) {
			Buff.affect(hero, KnightUndyingBuff.class);
		} else {
			KnightUndyingBuff b = hero.buff(KnightUndyingBuff.class);
			if (b != null) b.detach();
		}
	}

	public static void onSubclassChosen(Hero hero) {
		ensureCombatBuffs(hero);
	}

	/** 英雄回合开始：撤销盾牌精通的自动格挡（被控制跳过回合时同样在此时中断）。 */
	public static void onHeroTurnStart(Hero hero) {
		if (!isKnight(hero)) return;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b != null) b.endAutoBlock();
		chargeScan(hero);
	}

	/** 英雄回合结束：盾牌精通自动进入格挡，覆盖接下来的敌人回合。 */
	public static void onHeroTurnEnd(Hero hero) {
		if (!isKnight(hero)) return;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b != null) b.startAutoBlock();
	}

	/** 天赋面板升级「盾牌精通」的瞬间：主动技被替换为钩锁，立即取消当前格挡架势。 */
	public static void onShieldMasteryUpgraded(Hero hero) {
		if (!isKnight(hero)) return;
		KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b != null && b.active) {
			b.active = false;
			b.autoBlocked = false;
			if (hero.sprite != null) hero.sprite.idle();
		}
	}

	//==================== T3 · 主动：掷盾 / 钩锁 ====================

	public static void doShieldThrow(final Hero hero) {
		final Weapon shield = equippedShield(hero);
		final KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (shield == null) {
			GLog.w(Messages.get(KnightTalentFuncs.class, "need_shield"));
			return;
		}
		if (b == null) return;
		if (b.throwCooldown > 0) {
			GLog.w(Messages.get(KnightTalentFuncs.class, "throw_cd", b.throwCooldown));
			return;
		}

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null) return;
				Char enemy = Actor.findChar(cell);
				if (enemy == null || enemy == hero || enemy.alignment == Char.Alignment.ALLY) {
					GLog.w(Messages.get(KnightTalentFuncs.class, "no_target"));
					return;
				}
				if (Dungeon.level.distance(hero.pos, enemy.pos) > 8) {
					GLog.w(Messages.get(KnightTalentFuncs.class, "throw_range"));
					return;
				}
				hero.shoot(enemy, new StoneDirectionFuncs.ThrownShield(shield));
				int p = points(hero, Talent.K_SHIELD_THROW);
				b.throwCooldown = p >= 3 ? 1 : p >= 2 ? 7 : 9;
				hero.spendAndNext(1f);
				//表现层：盾牌飞出去 → 命中后飞回手中（2026-10-30 玩家口径；伤害已在 hero.shoot 结算完）
				playShieldFlight(hero, enemy.pos, shield);
			}

			@Override
			public String prompt() {
				return Messages.get(KnightTalentFuncs.class, "throw_prompt");
			}
		});
	}

	/**
	 * 掷盾飞行表现（2026-10-30 玩家口径）：
	 * 盾牌从英雄手中**飞出去** → 抵达目标格后**原路飞回**英雄手中。
	 *  - 用的是**当前装备的那面盾牌**（{@link #equippedShield} 返回的 Weapon 的图标），
	 *    而不是通用投掷物图标；盾牌本体不会离开装备栏（投掷用的只是 ThrownShield 副本）。
	 *  - 伤害/冷却/回合结算仍由 hero.shoot + spendAndNext 同步完成，这里**只补飞行表现**，
	 *    不参与任何战斗判定，因此不会影响命中、暴击、词条与天赋联动。
	 *  - 用 MissileSprite 复用池（同 Item.cast 的投掷表现），回程用「目标格 → 英雄」而不是
	 *    目标精灵：目标可能已被这一击打死，精灵已销毁。
	 */
	private static void playShieldFlight(final Hero hero, final int targetCell, final Weapon shield) {
		if (hero == null || hero.sprite == null || hero.sprite.parent == null || shield == null) return;
		//掷出动作：英雄朝向目标挥臂（盾牌精灵随即飞出）
		hero.sprite.zap(targetCell);
		Sample.INSTANCE.play(Assets.Sounds.MISS, 0.7f, 1.1f);

		MissileSprite out = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
		out.reset(hero.sprite, targetCell, shield, new Callback() {
			@Override
			public void call() {
				//飞回：目标格 → 英雄（英雄这一瞬可能已被推挤，取实时位置）
				if (hero.sprite == null || hero.sprite.parent == null) return;
				MissileSprite back = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
				back.reset(targetCell, hero.sprite, shield, null);
			}
		});
	}

	/** 钩锁射程（格；2026-10-30 由 4 上调为 6）。 */
	public static final int HOOK_RANGE = 6;

	public static void doHook(final Hero hero) {
		final KnightShieldBuff b = hero.buff(KnightShieldBuff.class);
		if (b == null) return;
		if (b.hookCooldown > 0) {
			GLog.w(Messages.get(KnightTalentFuncs.class, "hook_cd", b.hookCooldown));
			return;
		}

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null) return;
				//钩锁射程（2026-10-30 玩家口径）：4 格 → 6 格
				if (Dungeon.level.distance(hero.pos, cell) > HOOK_RANGE) {
					GLog.w(Messages.get(KnightTalentFuncs.class, "hook_range"));
					return;
				}

				final Char ch = Actor.findChar(cell);
				if (ch != null && ch != hero) {
					// 只拖拽敌对单位；友军/NPC 不参与（避免把队友拖进火坑）
					if (ch.alignment != Char.Alignment.ENEMY) {
						GLog.w(Messages.get(KnightTalentFuncs.class, "hook_immune"));
						return;
					}
					if (ch.properties().contains(Char.Property.BOSS) || ch.properties().contains(Char.Property.MINIBOSS)
							|| ch.properties().contains(Char.Property.IMMOVABLE)) {
						GLog.w(Messages.get(KnightTalentFuncs.class, "hook_immune"));
						return;
					}

					// 参考监狱守卫 Guard.chain：沿弹道找离英雄最近、可容纳该单位的空格，
					// 由 Chains 特效 + Pushing 把目标拖过来，而不是直接瞬移。
					Ballistica chain = new Ballistica(hero.pos, cell, Ballistica.PROJECTILE);
					if (chain.collisionPos != ch.pos || chain.path.size() < 2
							|| Dungeon.level.pit[chain.path.get(1)]) {
						GLog.w(Messages.get(KnightTalentFuncs.class, "hook_no_path"));
						return;
					}

					int dest = -1;
					for (int i : chain.subPath(1, chain.dist)) {
						if (!Dungeon.level.solid[i] && Actor.findChar(i) == null
								&& (Dungeon.level.openSpace[i] || !Char.hasProp(ch, Char.Property.LARGE))) {
							dest = i;
							break;
						}
					}
					if (dest == -1) {
						GLog.w(Messages.get(KnightTalentFuncs.class, "hook_no_space"));
						return;
					}

					final int pullPos = dest;
					b.hookCooldown = points(hero, Talent.K_SHIELD_MASTERY) >= 2 ? 80 : 90;
					hero.spendAndNext(1f);

					// 发射锁链 → 命中后 Pushing 拖拽 → 落到英雄面前
					if (hero.sprite != null && ch.sprite != null && hero.sprite.parent != null) {
						new Item().throwSound();
						Sample.INSTANCE.play(Assets.Sounds.CHAINS);
						hero.sprite.parent.add(new Chains(hero.sprite.center(), ch.sprite.destinationCenter(),
								Effects.Type.CHAIN, new Callback() {
							@Override
							public void call() {
								Actor.add(new Pushing(ch, ch.pos, pullPos, new Callback() {
									@Override
									public void call() {
										pullToHero(ch, pullPos);
									}
								}));
							}
						}));
					} else {
						pullToHero(ch, pullPos);
					}
				} else {
					final Heap heap = Dungeon.level.heaps.get(cell);
					if (heap == null || heap.items.isEmpty()) {
						GLog.w(Messages.get(KnightTalentFuncs.class, "no_target"));
						return;
					}
					b.hookCooldown = points(hero, Talent.K_SHIELD_MASTERY) >= 2 ? 80 : 90;
					hero.spendAndNext(1f);

					// 物品同样用锁链「拉」回来，不再凭空收进背包
					if (hero.sprite != null && hero.sprite.parent != null) {
						new Item().throwSound();
						Sample.INSTANCE.play(Assets.Sounds.CHAINS);
						hero.sprite.parent.add(new Chains(hero.pos, cell, Effects.Type.CHAIN, new Callback() {
							@Override
							public void call() {
								collectHeap(hero, cell);
							}
						}));
					} else {
						collectHeap(hero, cell);
					}
				}
			}

			@Override
			public String prompt() {
				return Messages.get(KnightTalentFuncs.class, "hook_prompt");
			}
		});
	}

	/** 锁链命中后把单位落到英雄面前（沿用监狱守卫 pullEnemy 的落位/视野处理）。 */
	private static void pullToHero(Char ch, int pullPos) {
		if (ch == null || !ch.isAlive()) return;
		ch.pos = pullPos;
		if (ch.sprite != null) {
			ch.sprite.place(pullPos);
			ch.sprite.visible = Dungeon.level.heroFOV[pullPos];
		}
		Dungeon.level.occupyCell(ch);
		// 被拖到面前的敌人立即进入索敌，避免它傻站着
		if (ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY) {
			Mob m = (Mob) ch;
			if (m.state != m.HUNTING) m.state = m.HUNTING;
		}
		Dungeon.observe();
		GameScene.updateFog();
	}

	/** 锁链拉回地面物品。 */
	private static void collectHeap(Hero hero, int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return;
		while (!heap.items.isEmpty()) {
			Item item = heap.items.removeFirst();
			if (!item.collect(hero.belongings.backpack)) {
				Dungeon.level.drop(item, hero.pos);
			}
		}
		heap.destroy();
		Item.updateQuickslot();
	}

	//==================== T4 · 圣光之盾 ====================

	public static int holyShieldAbsorb(Hero hero, int dmg, Object src) {
		KnightHolyShieldBuff b = hero.buff(KnightHolyShieldBuff.class);
		if (b == null || dmg <= 0) return dmg;
		// 饥饿不属于战斗伤害
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger) return dmg;

		boolean poison = isPoisonSource(src);
		boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());

		if (poison) {
			return b.poisonImmune ? 0 : dmg;
		}
		if (magic) {
			return b.magicImmune ? 0 : dmg;
		}
		// 其余持续伤害/元素 Buff 不享受物理免疫
		if (src instanceof Buff) return dmg;
		// 近战/远程/投掷/物理陷阱/坠落
		return 0;
	}

	private static boolean isPoisonSource(Object src) {
		if (src == null) return false;
		Class<?> c = src.getClass();
		String name = c.getSimpleName();
		return name.contains("Poison") || name.contains("Toxic") || name.contains("Corrosion");
	}

	//==================== T4 · 巨大化 ====================

	public static void onHeroMoved(Hero hero, int wasPos, int newPos, boolean travelling) {
		if (!travelling || !isKnight(hero)) return;

		KnightGiantBuff giant = hero.buff(KnightGiantBuff.class);
		if (giant == null) return;

		int p = points(hero, Talent.K_GIANT_CRUSH);
		if (p <= 0) return;

		final int radius = 1 + (giant.sizePct >= 100 ? 1 : 0) + (giant.sizePct >= 200 ? 1 : 0);
		final int base = Math.max(1, giant.sizePct / 50) * p;

		//压扁：脚步落地的同一时刻 → 明显震屏 + 落石音效 + 以自身格为中心扩散的裂地 + 结算伤害
		//旧版 shake(1,0.12f)+低音 step 幅度过小、音色也不是落石，实机几乎无感
		com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.shake(2.5f, 0.3f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.85f, Random.Float(0.92f, 1.05f));
		com.shatteredpixel.shatteredpixeldungeon.effects.GroundCrackFx.show(newPos, radius);

		//伤害与裂纹同时生效：旧实现用 Actor.addDelayed 延后结算，实机反馈完全没有伤害
		for (Char ch : Actor.chars()) {
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.distance(newPos, ch.pos) <= radius) {
				ch.damageFromPhysicalAttack(Random.NormalIntRange(base, base * 2 + 1), hero);
			}
		}
	}

	private static void giantWave(Hero hero, Char enemy, int dmg) {
		KnightGiantBuff giant = hero.buff(KnightGiantBuff.class);
		if (giant == null) return;

		int length = Math.max(1, giant.sizePct / 50);
		Ballistica b = new Ballistica(hero.pos, enemy.pos, Ballistica.PROJECTILE);
		int targetIdx = b.path.indexOf(enemy.pos);
		if (targetIdx < 0) targetIdx = b.path.size() - 1;
		int end = Math.min(b.path.size() - 1, targetIdx + length);

		int waveDmg = Math.max(1, Math.round(dmg * 0.5f));
		// 从英雄身前开始扫描（旧实现从目标格开始，路径中间的敌人吃不到伤害）
		for (int i = 1; i <= end; i++) {
			Char ch = Actor.findChar(b.path.get(i));
			if (ch != null && ch != hero && ch.alignment != hero.alignment) {
				ch.damageFromPhysicalAttack(waveDmg, hero);
			}
		}
		if (hero.sprite != null) {
			KnightSpiritBladeFx.show(hero.sprite,
					new java.util.ArrayList<>(b.path.subList(0, end + 1)), 0xFFFFCC);
		}
	}

	//==================== T4 · 圣骑士之英灵 ====================

	/** 维修匠冷却（历史遗留隐藏 Buff：现改用 Hero.knightRecycleLevel 按等级限制，仅保留类以避免旧存档读档报错）。 */
	public static class KnightRepairCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
		}
	}

	private static void spiritWave(Hero hero, Char enemy, int dmg) {
		int p = points(hero, Talent.K_SPIRIT_LIGHT);
		float pct;
		int tMin = 0, tMax = 0;
		switch (p) {
			case 1: pct = 0.70f; tMin = 1; tMax = 3; break;
			case 2: pct = 0.80f; tMin = 2; tMax = 6; break;
			case 3: pct = 0.90f; tMin = 3; tMax = 8; break;
			case 4: pct = 1.00f; tMin = 4; tMax = 10; break;
			default: pct = 0.50f;
		}

		final int legend = points(hero, Talent.K_SPIRIT_LEGEND);
		int pierce = legend >= 4 ? 100 : legend >= 3 ? 5 : legend >= 2 ? 3 : legend >= 1 ? 1 : 0;
		// 匿名内部类只能捕获 final（或事实 final）变量；switch 赋值不算，复制一份
		final float fPct = pct;
		final int fMin = tMin;
		final int fMax = tMax;

		Ballistica b = new Ballistica(hero.pos, enemy.pos, Ballistica.PROJECTILE);
		int targetIdx = b.path.indexOf(enemy.pos);
		if (targetIdx < 0) targetIdx = b.path.size() - 1;
		int end = Math.min(b.path.size() - 1, targetIdx + pierce);
		final java.util.ArrayList<Integer> path = new java.util.ArrayList<>(b.path.subList(0, end + 1));

		// 光刃伤害在「飞到该格」时才结算（有飞行间隔），不再在攻击瞬间一次性结算整条路径
		final int[] volleyHits = {0};
		KnightSpiritBladeFx.HitListener listener = new KnightSpiritBladeFx.HitListener() {
			@Override
			public void onHit(int cell) {
				volleyHits[0] += applySpiritHit(hero, cell, dmg, fPct, fMin, fMax);
			}
		};

		// 传奇之刃：撞墙反弹路径预计算，按光刃飞行时间依次发射（每段都从墙面格起飞）
		final java.util.ArrayList<java.util.ArrayList<Integer>> bouncePaths = new java.util.ArrayList<>();
		final java.util.ArrayList<Integer> bounceStarts = new java.util.ArrayList<>();
		if (legend > 0){
			int bounces = legend >= 4 ? 3 : legend >= 3 ? 2 : 1;
			int last = b.path.get(b.path.size() - 1);
			int prev = b.path.size() >= 2 ? b.path.get(b.path.size() - 2) : hero.pos;
			int w = Dungeon.level.width();
			if (!Dungeon.level.solid[last]) bounces = 0;

			for (int n = 0; n < bounces; n++){
				if (last == prev) break;
				if (!Dungeon.level.solid[last]) break;
				int dx = Integer.signum((last % w) - (prev % w));
				int dy = Integer.signum((last / w) - (prev / w));
				int rdx = dx, rdy = dy;
				int cx = last + rdx;
				if (rdx != 0 && (cx < 0 || cx >= Dungeon.level.length() || !Dungeon.level.passable[cx])) rdx = -rdx;
				int cy = last + rdy * w;
				if (rdy != 0 && (cy < 0 || cy >= Dungeon.level.length() || !Dungeon.level.passable[cy])) rdy = -rdy;

				int target = last + rdy * w + rdx;
				if (target < 0 || target >= Dungeon.level.length()) break;
				if (!Dungeon.level.passable[target] && !Dungeon.level.avoid[target]) break;

				Ballistica nb = new Ballistica(last, target, Ballistica.PROJECTILE);
				if (nb.path.size() < 2) break;
				bouncePaths.add(new java.util.ArrayList<>(nb.path));
				bounceStarts.add(last);
				prev = nb.path.get(nb.path.size() - 2);
				last = nb.path.get(nb.path.size() - 1);
			}
		}

		// 整轮（首发+反弹）打完后再统一结算回血与传奇之刃的已损生命回复
		Callback finish = new Callback() {
			@Override
			public void call() {
				if (!hero.isAlive()) return;
				if (volleyHits[0] > 0) {
					healSpirit(hero, volleyHits[0]);
					if (legend > 0) {
						int legendHeal = Math.round((hero.HT - hero.HP) * (legend >= 2 ? 0.15f : 0.10f));
						if (legendHeal > 0) {
							hero.HP += legendHeal;
							if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + legendHeal);
						}
					}
				}
			}
		};

		if (hero.sprite == null || hero.sprite.parent == null) {
			// 无精灵兜底（读档/过场等）：仍按路径立即结算，保证伤害不丢失
			for (int cell : path) volleyHits[0] += applySpiritHit(hero, cell, dmg, pct, tMin, tMax);
			for (java.util.ArrayList<Integer> bp : bouncePaths) {
				for (int cell : bp) volleyHits[0] += applySpiritHit(hero, cell, dmg, pct, tMin, tMax);
			}
			finish.call();
		} else if (bouncePaths.isEmpty()) {
			KnightSpiritBladeFx.launchWave(hero.sprite, path, 0xFFE24A, 0f, listener, finish);
		} else {
			KnightSpiritBladeFx.launchWave(hero.sprite, path, 0xFFE24A, 0f, listener, null);
			for (int i = 0; i < bouncePaths.size(); i++) {
				Callback cb = (i == bouncePaths.size() - 1) ? finish : null;
				KnightSpiritBladeFx.launchWave(hero.sprite,
						com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap
								.tileCenterToWorld(bounceStarts.get(i)),
						bouncePaths.get(i), 0xFFE24A, 0.27f * (i + 1), listener, cb);
			}
		}

		// 光斩 +3：延迟 0.5 秒额外 1 次 35% 光刃；+4：再延迟到 0.85 秒追加 55% 光刃。
		// 每道光刃独立飞行、独立播放发射音效，伤害在飞过目标格时生效。
		if (p >= 3) launchExtraSpiritWave(hero, path, dmg, pct, tMin, tMax, 0.35f, 0.5f);
		if (p >= 4) launchExtraSpiritWave(hero, path, dmg, pct, tMin, tMax, 0.55f, 0.85f);
	}

	/** 额外光刃（光斩 +3/+4）：独立飞行、独立音效，命中时逐格结算并回血。 */
	private static void launchExtraSpiritWave(final Hero hero, final java.util.ArrayList<Integer> path,
			final int dmg, final float pct, final int trueMin, final int trueMax,
			final float extraPct, float delay) {
		final int[] hits = {0};
		KnightSpiritBladeFx.HitListener listener = new KnightSpiritBladeFx.HitListener() {
			@Override
			public void onHit(int cell) {
				hits[0] += applySpiritHit(hero, cell, dmg, extraPct, trueMin, trueMax);
			}
		};
		Callback done = new Callback() {
			@Override
			public void call() {
				if (hero.isAlive() && hits[0] > 0) healSpirit(hero, hits[0]);
			}
		};

		if (hero.sprite == null || hero.sprite.parent == null) {
			for (int cell : path) hits[0] += applySpiritHit(hero, cell, dmg, extraPct, trueMin, trueMax);
			done.call();
			return;
		}
		KnightSpiritBladeFx.launchWave(hero.sprite, path, 0xFFE24A, delay, listener, done);
	}

	/** 光刃飞过一格：对该格敌人结算百分比伤害 + 真实伤害，并播放命中音效。返回命中数。 */
	private static int applySpiritHit(Hero hero, int cell, int baseDmg, float pct, int trueMin, int trueMax) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return 0;
		Char ch = Actor.findChar(cell);
		if (ch == null || ch == hero || ch.alignment == hero.alignment) return 0;

		int waveDmg = Math.max(1, Math.round(baseDmg * pct));
		ch.damageFromPhysicalAttack(waveDmg, hero);
		if (trueMax > 0) {
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs
					.dealTrueDamage(ch, Random.NormalIntRange(trueMin, trueMax), hero);
		}
		// 剑光命中未在视野内的单位：揭示其周围 3×3（灵视，5 回合）
		revealAround(hero, ch.pos);
		Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC, 0.6f, 1.2f);
		return 1;
	}

	/** 剑光灵视：命中视野外单位时，以其为中心揭示 3×3 区域（同鹰眼 RevealedArea 口径）。 */
	private static void revealAround(Hero hero, int pos) {
		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) return;
		if (Dungeon.level.heroFOV[pos]) return;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea a
				: hero.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea.class)) {
			if (a.pos == pos && a.depth == Dungeon.depth && a.branch == Dungeon.branch) return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea a = Buff.affect(hero,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea.class, 5f);
		a.depth = Dungeon.depth;
		a.branch = Dungeon.branch;
		a.pos = pos;
		Dungeon.observe();
	}

	private static void healSpirit(Hero hero, int hits) {
		int heal = Math.min(hero.HT - hero.HP, hits * 2);
		if (heal > 0) {
			hero.HP += heal;
			if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
		}
	}
}
