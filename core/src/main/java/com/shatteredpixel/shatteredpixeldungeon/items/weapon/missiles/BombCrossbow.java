/*
 * 虾哥地牢：炸弹弩 —— 5 阶特殊投掷武器。
 *
 * 核心规则（2026-11-22 与用户对齐）：
 *   - MissileWeapon 投掷物：可放快捷栏、不可装备主武器槽；无耐久，以充能为唯一限制。
 *   - 基础爆炸伤害 10~23，每级 +3 最小 / +5 最大；力量需求 16（首级 -1，之后每 3 级 -1，最低 10）。
 *   - 充能上限固定 3，40 回合 +1 层（受「充能速度」词条与充能/神器充能 BUFF 增幅）。
 *   - 每次发射消耗 1 层充能；允许空投，落点即爆；无充能不可发射。
 *   - 装填：详情页「装填炸弹」按钮 → 选择背包中的炸弹 → 消耗 1 个、+1 充能、仅下一次发射该炸弹；
 *           满充能禁止装填。支持全部 Bomb 子类。
 *   - 爆炸：落点半径 1 格，主目标 100%、其余单位 50%（含友方/中立/英雄本人）；
 *           吃护甲减免、乘 AffixStats.bombMultiplier()；地形/陷阱/融雪等交给装填炸弹原生 explode。
 *   - 附魔：只允许 多重射击 / 幽灵穿透 / 滑溜诅咒，其余过滤。
 *   - 多重射击：投射物索敌半径 2 格，复制炸弹伤害 30%。
 *
 * 实现要点：本体不进入投掷链 —— cast() 扣充能后 duplicate() 出 projectileMode 副本作为炸弹飞出，
 * 因此本体不掉地、不耗耐久，图标也能显示装填的炸弹。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.GhostPiercing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.MultiShot;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class BombCrossbow extends MissileWeapon {

	/** 充能上限（固定，不随升级成长）。 */
	public static final int MAX_CHARGE = 3;
	/** 每回合恢复的充能（1/40 点 → 每 40 回合 +1）。 */
	private static final float CHARGE_PER_TURN = 1f / 40f;
	/** 爆炸伤害半径（固定 1 格）。 */
	private static final int EXPLOSION_RANGE = 1;

	public int curCharges = MAX_CHARGE;
	public float partialCharge = 0f;
	/** 当前装填的炸弹类型；默认普通炸弹。 */
	public Class<? extends Bomb> loadedBomb = Bomb.class;

	//================ 投射物运行态（会随 duplicate 复制，保证多重射击复制弹仍是炸弹） ================
	/** true 表示这是 cast() 生成的投掷物副本，而非本体。 */
	public boolean projectileMode = false;

	{
		//图标占位：用户中止了 AI 生图候选，本期先用普通炸弹图标，不改 items.png（见 CONSENSUS 2.1）
		image = ItemSpriteSheet.BOMB;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1.1f;

		tier = 5;

		//投掷物设定：不堆叠、不可装备主武器槽
		stackable = false;
		quantity = 1;
	}

	//======================================================================
	// 数值
	//======================================================================

	@Override
	public int min(int lvl) {
		return 10 + 3 * Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 23 + 5 * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		int req = (lvl <= 0) ? 16 : (16 - 1 - lvl / 3);
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 无耐久：以充能为唯一限制。 */
	@Override
	public float durabilityPerUse(int level) {
		return 0;
	}

	/** 非堆叠，升级时不会被重置成 3 个。 */
	@Override
	public int defaultQuantity() {
		return 1;
	}

	/** 基础出售价 350，继续叠加既有倍率（附魔 ×1.5、诅咒 ÷2 等）。 */
	@Override
	public int vanillaValue() {
		int price = 350;
		if (hasGoodEnchant()) {
			price = Math.round(price * 1.5f);
		}
		if (cursedKnown && (cursed || hasCurseEnchant())) {
			price /= 2;
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}

	//======================================================================
	// 显示
	//======================================================================

	@Override
	public int image() {
		if (projectileMode && loadedBomb != null) {
			Bomb b = Reflection.newInstance(loadedBomb);
			if (b != null) {
				return b.image();
			}
		}
		return super.image();
	}

	@Override
	public String status() {
		return curCharges + "/" + MAX_CHARGE;
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc");
	}

	@Override
	public String info() {
		String info = super.info();
		Class<? extends Bomb> shown = loadedBomb != null ? loadedBomb : Bomb.class;
		info += "\n\n" + Messages.get(this, "charge_desc", curCharges, MAX_CHARGE, Messages.get(shown, "name"));
		return info;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (!projectileMode) {
			actions.add(AC_LOAD);
		}
		return actions;
	}

	//======================================================================
	// 附魔兼容：只允许 多重射击 / 幽灵穿透 / 滑溜诅咒
	//======================================================================

	public static final String AC_LOAD = "LOAD";

	public static boolean isAllowedEnchant(Enchantment e) {
		return e == null || e instanceof MultiShot || e instanceof GhostPiercing || e instanceof Slippery;
	}

	@Override
	public Weapon enchant(Enchantment ench) {
		if (!isAllowedEnchant(ench)) {
			//不兼容附魔（卷轴/诅咒注入等）：拒绝并保留原附魔
			return this;
		}
		return super.enchant(ench);
	}

	@Override
	public Weapon enchant() {
		Class<?>[] allowed = new Class<?>[]{MultiShot.class, GhostPiercing.class};
		return enchant((Enchantment) Reflection.newInstance(Random.element(allowed)));
	}

	//======================================================================
	// 装填（详情页按钮）
	//======================================================================

	private final WndBag.ItemSelector loader = new WndBag.ItemSelector() {
		@Override
		public String textPrompt() {
			return Messages.get(BombCrossbow.this, "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item instanceof Bomb;
		}

		@Override
		public void onSelect(Item item) {
			if (!(item instanceof Bomb)) return;
			if (curCharges >= MAX_CHARGE) {
				GLog.w(Messages.get(BombCrossbow.this, "charge_full"));
				return;
			}
			//消耗 1 个炸弹
			if (item.quantity() > 1) {
				item.quantity(item.quantity() - 1);
			} else {
				item.detach(curUser.belongings.backpack);
			}
			loadedBomb = ((Bomb) item).getClass();
			curCharges = Math.min(MAX_CHARGE, curCharges + 1);
			GLog.p(Messages.get(BombCrossbow.this, "loaded", Messages.get(loadedBomb, "name")));
			updateQuickslot();
		}
	};

	@Override
	public void execute(Hero hero, String action) {
		if (AC_LOAD.equals(action)) {
			GameScene.cancel();
			curUser = hero;
			curItem = this;
			if (curCharges >= MAX_CHARGE) {
				GLog.w(Messages.get(this, "charge_full"));
				return;
			}
			GameScene.selectItem(loader);
			return;
		}
		super.execute(hero, action);
	}

	//======================================================================
	// 充能
	//======================================================================

	@Override
	public boolean collect(Bag container) {
		boolean result = super.collect(container);
		if (result && Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, CrossbowCharge.class);
		}
		return result;
	}

	private static void ensureChargeBuff(Hero hero) {
		if (hero != null) {
			Buff.affect(hero, CrossbowCharge.class);
		}
	}

	/** 每回合 +1/40 点充能（受充能速度词条 + 充能 BUFF 增幅）。 */
	public void gainCharge(float base, boolean chargeSpeed) {
		if (curCharges >= MAX_CHARGE) {
			return;
		}
		float gain = base;
		if (chargeSpeed) {
			gain *= AffixStats.chargeMultiplier();
			if (Dungeon.hero != null
					&& (Dungeon.hero.buff(Recharging.class) != null
						|| Dungeon.hero.buff(ArtifactRecharge.class) != null)) {
				gain *= 1.25f;
			}
		}
		partialCharge += gain;
		while (partialCharge >= 1f && curCharges < MAX_CHARGE) {
			curCharges++;
			partialCharge--;
		}
		if (curCharges >= MAX_CHARGE) {
			curCharges = MAX_CHARGE;
			partialCharge = 0f;
		}
		updateQuickslot();
	}

	/** 扫描英雄背包（含嵌套容器）中的炸弹弩。 */
	public static ArrayList<BombCrossbow> ownedCrossbows(Hero hero) {
		ArrayList<BombCrossbow> result = new ArrayList<>();
		if (hero == null || hero.belongings == null) return result;
		collectFromBag(hero.belongings.backpack, result);
		return result;
	}

	private static void collectFromBag(Bag bag, ArrayList<BombCrossbow> out) {
		if (bag == null) return;
		for (Item i : bag.items) {
			if (i instanceof BombCrossbow) {
				out.add((BombCrossbow) i);
			} else if (i instanceof Bag) {
				collectFromBag((Bag) i, out);
			}
		}
	}

	//======================================================================
	// 发射
	//======================================================================

	@Override
	public void cast(Hero user, int dst) {
		if (projectileMode) {
			//投射物副本：走标准投掷链（动画 → onThrow → 爆炸）
			super.cast(user, dst);
			return;
		}

		if (preCastGuards(user, dst)) return;

		if (curCharges <= 0) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}

		ensureChargeBuff(user);

		//发射即消耗 1 层充能
		curCharges--;
		updateQuickslot();

		BombCrossbow proj = (BombCrossbow) duplicate();
		if (proj == null) {
			//理论不会发生：回补充能
			curCharges = Math.min(MAX_CHARGE, curCharges + 1);
			updateQuickslot();
			return;
		}
		proj.projectileMode = true;
		proj.spawnedForEffect = true;
		proj.quantity(1);
		proj.parent = null;
		proj.castNoTurnSpend = castNoTurnSpend;
		proj.cast(user, dst);

		//「仅下一次攻击发射该炸弹」：发射后回到默认普通炸弹
		loadedBomb = Bomb.class;
		updateQuickslot();
	}

	@Override
	protected void onThrow(int cell) {
		if (!projectileMode) {
			//兜底：本体不应进入投掷链
			super.onThrow(cell);
			return;
		}

		boolean hit = false;
		Hero hero = (curUser instanceof Hero) ? (Hero) curUser : null;
		Char enemy = Actor.findChar(cell);
		if (enemy != null && enemy != curUser) {
			if (hero != null) {
				//用投掷物做一次纯命中判定：决定是否触发多重射击，直击不结算普通伤害
				KindOfWeapon prev = hero.belongings.thrownWeapon;
				hero.belongings.thrownWeapon = this;
				try {
					hit = Char.hit(hero, enemy, 1f, false);
				} finally {
					hero.belongings.thrownWeapon = prev;
				}
			} else {
				hit = Char.hit(curUser, enemy, 1f, false);
			}
		}
		//投掷会暴露行踪
		if (hero != null) {
			Invisibility.dispel();
		}

		explodeBomb(cell, hit);
	}

	/** 落点爆炸结算：固定 1 格，主目标 100%、其余 50%（含友方）。 */
	private void explodeBomb(int cell, boolean hit) {
		Hero hero = (curUser instanceof Hero) ? (Hero) curUser : null;
		int base = 0;
		if (curUser != null) {
			int roll = Math.max(1, damageRoll(curUser));
			base = Math.max(1, Math.round(roll * AffixStats.bombMultiplier()));
		}

		if (base > 0 && Dungeon.level != null) {
			boolean[] explodable = new boolean[Dungeon.level.length()];
			BArray.not(Dungeon.level.solid, explodable);
			BArray.or(Dungeon.level.flamable, explodable, explodable);
			PathFinder.buildDistanceMap(cell, explodable, EXPLOSION_RANGE);

			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] > EXPLOSION_RANGE) continue;
				Char ch = Actor.findChar(i);
				if (ch == null || !ch.isAlive()) continue;

				int dmg = (i == cell) ? base : Math.max(1, Math.round(base * 0.5f));
				dmg -= ch.drRoll();
				if (dmg <= 0) continue;

				ch.damage(dmg, this);
				if (ch == Dungeon.hero && !ch.isAlive()) {
					GLog.n(Messages.get(Bomb.class, "ondeath"));
					Dungeon.fail(this);
				}
			}
		}

		//装填炸弹自身附加效果：地形破坏/引爆地面炸弹/触发陷阱/雪原融雪/特殊炸弹效果
		//伤害已由上面按固定 1 格结算，这里 suppressDamage 防止重复结算
		if (loadedBomb != null) {
			Bomb b = Reflection.newInstance(loadedBomb);
			if (b != null) {
				b.suppressDamage = true;
				b.explode(cell);
			}
		}

		//多重射击：命中后对半径内其他敌人发射 30% 复制炸弹
		if (hit && !multiShotCopy && hero != null) {
			MultiShot.tryTrigger(hero, this, cell);
		}
	}

	/** 炸弹弩投射物的多重射击索敌半径：2 格。 */
	@Override
	public int multiShotRadius() {
		return 2;
	}

	//======================================================================
	// 存档
	//======================================================================

	private static final String CUR_CHARGES 	= "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";
	private static final String LOADED_BOMB 	= "loaded_bomb";
	private static final String PROJECTILE_MODE = "projectile_mode";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
		bundle.put(LOADED_BOMB, loadedBomb);
		bundle.put(PROJECTILE_MODE, projectileMode);
	}

	@SuppressWarnings("unchecked")
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		curCharges = bundle.contains(CUR_CHARGES) ? bundle.getInt(CUR_CHARGES) : MAX_CHARGE;
		curCharges = Math.max(0, Math.min(MAX_CHARGE, curCharges));
		partialCharge = bundle.contains(PARTIAL_CHARGE) ? bundle.getFloat(PARTIAL_CHARGE) : 0f;
		partialCharge = Math.max(0f, Math.min(0.999f, partialCharge));

		Class<?> c = bundle.contains(LOADED_BOMB) ? bundle.getClass(LOADED_BOMB) : null;
		if (c != null && Bomb.class.isAssignableFrom(c)) {
			loadedBomb = (Class<? extends Bomb>) c;
		} else {
			loadedBomb = Bomb.class;
		}
		projectileMode = bundle.contains(PROJECTILE_MODE) && bundle.getBoolean(PROJECTILE_MODE);
	}

	//======================================================================
	// 每回合充能追踪器
	//======================================================================

	public static class CrossbowCharge extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			ArrayList<BombCrossbow> crossbows = ownedCrossbows(hero);
			//背包里没有炸弹弩则自动移除
			if (crossbows.isEmpty()) {
				detach();
				return true;
			}
			for (BombCrossbow c : crossbows) {
				c.gainCharge(CHARGE_PER_TURN, true);
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.RECHARGING;
		}
	}
}
