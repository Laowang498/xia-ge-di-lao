/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亚托克斯之剑（2026-11-11）：6 阶传说近战武器（暗裔剑魔主题）。
 *   - 基础伤害 10~30，力量需求 17；每级 +1 最低 / +5 最高伤害，每 2 级 -1 力量需求；
 *   - 描述每局随机二选一（读档保持不变）；
 *   - [赐死剑气] 被动：90 回合冷却，就绪后下次攻击命中附带敌人 10% 最大生命值
 *     的魔法伤害（对 BOSS 为 2%），治疗自身实际伤害值的 20%；普通攻击命中
 *     可减少 2 回合冷却（可被攻击特效多次减少）；
 *   - [黄昏三连斩] 主动：充能上限 3 层，每 40 回合恢复 1 层（受充能增幅影响）；
 *     每段各消耗 1 层充能，3 回合内再次释放进入下一段；每段释放减少被动 20 回合冷却；
 *     1段：选择 3 格处可见通行格，沿玩家→目标点直线（含斜向）劈砍，5~10 物理伤害，
 *          目标点（3 格处）敌人暴击；
 *     2段：选择恰好 2 格外可见通行格，近排 3 格普通、选中格及横向两侧 3 格暴击；
 *          上下左右及斜向同步旋转，7~12 物理伤害；
 *     3段：选择 1 格内可见通行格，选中格暴击，周围 8 格普通（排除玩家自身），8~16 物理伤害；
 *   - 不参与任何掉落和嬗变（噬血剑/大白鲨锯齿匕首同款排除）；
 *   - 12 挑战击杀克苏鲁时从 CthulhuWeaponPool 解锁池随机解锁；解锁后出现于：
 *     祭坛事件 1% / 次级BOSS宝库金箱 1% / 黑暗宝箱 0.05% / 黑暗骑士 1% / 神秘商人 2%。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.AatroxSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.AatroxSlashGeometry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class AatroxSword extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.AATROX_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 6;
	}

	// ==================== 数值常量 ====================

	/** 基础伤害与升级成长 */
	public static final int BASE_MIN = 10;
	public static final int BASE_MAX = 30;
	public static final int MAX_PER_LEVEL = 5;
	public static final int MIN_PER_LEVEL = 1;
	public static final int STR_REQ = 17;
	public static final int STR_PER_2_LEVELS = 1;

	/** 三段技能基础伤害（每级 +3 最低 / +8 最高） */
	public static final int SEG1_MIN = 5,  SEG1_MAX = 10;
	public static final int SEG2_MIN = 7,  SEG2_MAX = 12;
	public static final int SEG3_MIN = 8,  SEG3_MAX = 16;
	public static final int SEG_MIN_PER_LEVEL = 3;
	public static final int SEG_MAX_PER_LEVEL = 8;

	/** 赐死剑气 */
	public static final int CRIPPLING_COOLDOWN = 90;
	public static final int CRIPPLING_REDUCE_ON_HIT = 2;
	public static final int CRIPPLING_REDUCE_PER_SEGMENT = 20;
	public static final float CRIPPLING_PCT = 0.10f;
	public static final float CRIPPLING_BOSS_PCT = 0.02f;
	public static final float CRIPPLING_HEAL_PCT = 0.20f;

	/** 黄昏三连斩充能 */
	public static final int MAX_CHARGES = 3;
	public static final int CHARGE_TURNS = 40;
	/** 连段窗口（回合）：窗口内再次释放进入下一段 */
	public static final int COMBO_WINDOW = 3;

	public static final String AC_DUSK_TRIPLE = "DUSK_TRIPLE";

	// ==================== 运行时状态（全部持久化） ====================

	/** 当前充能层数（0~3，初始满） */
	private int charges = MAX_CHARGES;
	/** 充能进度（攒满 CHARGE_TURNS 折 1 层） */
	private float chargeProgress = 0;
	/** 赐死剑气冷却（0 = 就绪，初始就绪） */
	private int cripplingCooldown = 0;
	/** 连段段位（0=未开启；1/2=下一段为 2/3 段；3 段释放完回到 0） */
	private int duskStage = 0;
	/** 连段窗口剩余回合 */
	private int duskWindow = 0;
	/** 描述变体：每局随机二选一 */
	private boolean descChosen = false;
	private boolean descVariant = false;

	// ==================== 属性成长 ====================

	@Override
	public int min(int lvl) {
		return BASE_MIN + MIN_PER_LEVEL * Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		int req = STR_REQ - Math.max(0, lvl) / 2;
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 第 seg 段（1~3）最低伤害（含等级成长）。 */
	public int segMin(int seg, int lvl) {
		return segBaseMin(seg) + SEG_MIN_PER_LEVEL * Math.max(0, lvl);
	}

	/** 第 seg 段（1~3）最高伤害（含等级成长）。 */
	public int segMax(int seg, int lvl) {
		return segBaseMax(seg) + SEG_MAX_PER_LEVEL * Math.max(0, lvl);
	}

	private static int segBaseMin(int seg) {
		switch (seg) {
			case 1:  return SEG1_MIN;
			case 2:  return SEG2_MIN;
			default: return SEG3_MIN;
		}
	}

	private static int segBaseMax(int seg) {
		switch (seg) {
			case 1:  return SEG1_MAX;
			case 2:  return SEG2_MAX;
			default: return SEG3_MAX;
		}
	}

	@Override
	public String statsInfo() {
		if (!isIdentified()) {
			return Messages.get(this, "typical_stats_desc",
					segMin(1, 0), segMax(1, 0), segMin(2, 0), segMax(2, 0), segMin(3, 0), segMax(3, 0));
		}
		return Messages.get(this, "stats_desc",
				segMin(1, level()), segMax(1, level()),
				segMin(2, level()), segMax(2, level()),
				segMin(3, level()), segMax(3, level()));
	}

	// ==================== 随机描述 ====================

	@Override
	public String desc() {
		if (!descChosen) {
			//每局首次查看时随机定死（随后随存档持久化，读档不再重掷）
			descVariant = Random.Int(2) == 0;
			descChosen = true;
		}
		return Messages.get(this, descVariant ? "desc_1" : "desc_2");
	}

	// ==================== 主动技能 ====================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_DUSK_TRIPLE);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_DUSK_TRIPLE;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_DUSK_TRIPLE.equals(action)) {
			return Messages.upperCase(Messages.get(this, "ability_name"));
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (!AC_DUSK_TRIPLE.equals(action)) {
			return;
		}

		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			updateQuickslot();
			return;
		}
		if (charges < 1) {
			GLog.w(Messages.get(this, "no_charge"));
			updateQuickslot();
			return;
		}

		final int stage = (duskStage == 0) ? 1 : duskStage + 1;

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null) {
					return; //取消选点：不扣充能、不改变连段状态
				}
				Hero hero = Dungeon.hero;
				if (hero == null || !isEquipped(hero) || charges < 1) {
					return;
				}
				if (!castSegment(hero, stage, cell)) {
					return; //目标无效：不扣充能、不改变连段状态
				}
				hero.spendAndNext(hero.attackDelay());
				updateQuickslot();
			}

			@Override
			public String prompt() {
				return Messages.get(AatroxSword.class, "prompt_" + stage);
			}
		});
	}

	/**
	 * 执行一次连段释放（扣 1 层充能 → 结算伤害 → 被动 -20 回合 → 推进连段状态）。
	 * @return true = 释放成功；false = 目标无效。
	 */
	private boolean castSegment(Hero hero, int stage, int cell) {
		int w = Dungeon.level.width();
		int requiredDistance = stage == 1 ? 3 : stage == 2 ? 2 : 1;
		if (!validTarget(hero, cell) || chebyshev(hero.pos, cell) != requiredDistance) {
			GLog.w(Messages.get(this, "invalid_target_" + stage));
			return false;
		}
		AatroxSlashGeometry slash = new AatroxSlashGeometry(stage, hero.pos, cell, w, Dungeon.level.height());

		//结算伤害
		int dmgMin = segMin(stage, level()), dmgMax = segMax(stage, level());
		for (int c : slash.cells) {
			Char ch = Actor.findChar(c);
			if (ch == null || !ch.isAlive() || ch == hero || ch.alignment != Char.Alignment.ENEMY) continue;
			int dmg = Random.NormalIntRange(dmgMin, dmgMax);
			boolean forcedCrit = slash.critCells.contains(c);
			float critChance = LegendTalentFuncs.playerCritChance(this);
			float critMult = AffixStats.critMultiplier(this);
			boolean crit = forcedCrit || (critChance > 0f && Random.Float() < critChance);
			if (crit) {
				dmg = Math.max(1, Math.round(dmg * critMult));
			}
			ch.damageFromPhysicalAttack(dmg, hero);
			if (ch.sprite != null) {
				ch.sprite.flash();
				if (crit) {
					ch.sprite.showStatus(CharSprite.POSITIVE, "暴击!");
				}
			}
		}

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);

		//范围标记、剑尖落点和伤害共用同一个几何结果。
		AatroxSlashFx.show(hero, slash);

		//每段释放减少被动 20 回合冷却（多段可叠加）
		cripplingCooldown = Math.max(0, cripplingCooldown - CRIPPLING_REDUCE_PER_SEGMENT);

		//推进连段状态（3 段释放完回到 1 段起点）
		duskStage = (stage >= 3) ? 0 : stage;
		duskWindow = COMBO_WINDOW;

		//消耗 1 层充能
		charges--;

		GLog.i(Messages.get(this, "cast_seg_" + stage));
		return true;
	}

	/** 目标有效性：在视野内且为通行格。 */
	private boolean validTarget(Hero hero, int cell) {
		return Dungeon.level.insideMap(cell)
				&& Dungeon.level.heroFOV[cell]
				&& Dungeon.level.passable[cell];
	}

	private static int chebyshev(int a, int b) {
		int w = Dungeon.level.width();
		return Math.max(Math.abs(a % w - b % w), Math.abs(a / w - b / w));
	}

	// ==================== 被动：赐死剑气 ====================

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (attacker instanceof Hero && defender != null && defender.isAlive()
				&& defender.alignment != attacker.alignment) {
			if (cripplingCooldown > 0) {
				//命中减冷却（每次 proc 独立结算 → 攻击特效可多次减少）
				cripplingCooldown = Math.max(0, cripplingCooldown - CRIPPLING_REDUCE_ON_HIT);
				updateQuickslot();
			} else {
				//就绪：附加 10%（BOSS 2%）最大生命值魔法伤害，治疗实际伤害的 20%
				float pct = Char.hasProp(defender, Char.Property.BOSS) ? CRIPPLING_BOSS_PCT : CRIPPLING_PCT;
				int magic = Math.max(1, Math.round(defender.HT * pct));
				int hpBefore = defender.HP;
				defender.damage(magic, new CripplingBlowMagic());
				int dealt = Math.max(0, hpBefore - defender.HP);
				int heal = Math.max(1, Math.round(dealt * CRIPPLING_HEAL_PCT));

				Hero hero = (Hero) attacker;
				if (hero.isAlive() && heal > 0) {
					hero.HP = Math.min(hero.HT, hero.HP + heal);
					if (hero.sprite != null) {
						hero.sprite.emitter().burst(Speck.factory(Speck.HEALING), 4);
					}
				}
				if (defender.sprite != null) {
					defender.sprite.centerEmitter().burst(Speck.factory(Speck.FORGE), 8);
				}
				Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC);

				cripplingCooldown = CRIPPLING_COOLDOWN;
				updateQuickslot();
			}
		}
		return damage;
	}

	/** 赐死剑气魔法伤害的伤害源（同 SpiritSpear.PlantInfectionMagic 口径）。 */
	public static class CripplingBlowMagic{}

	// ==================== 充能与连段窗口推进 ====================

	public int chargeCount() {
		return charges;
	}

	/** 由 Tracker 每回合调用：40 回合 ×充能增幅 折 1 层充能；连段窗口递减。 */
	public void tick() {
		if (charges < MAX_CHARGES) {
			chargeProgress += AffixStats.chargeMultiplier(this);
			if (chargeProgress >= CHARGE_TURNS) {
				chargeProgress -= CHARGE_TURNS;
				charges++;
				updateQuickslot();
			}
		}
		if (duskWindow > 0) {
			duskWindow--;
			if (duskWindow == 0) {
				duskStage = 0;
			}
			updateQuickslot();
		}
	}

	@Override
	public String status() {
		if (!isIdentified()) {
			return null;
		}
		return charges + "/" + MAX_CHARGES;
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, AatroxTracker.class);
		}
	}

	@Override
	public boolean collect(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag container) {
		boolean result = super.collect(container);
		if (result && Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, AatroxTracker.class);
		}
		return result;
	}

	/** 装备时逐回合推进充能与连段窗口。 */
	public static class AatroxTracker extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean attachTo(Char target) {
			if (target.buff(AatroxTracker.class) != null && target.buff(AatroxTracker.class) != this) {
				return false;
			}
			return super.attachTo(target);
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			AatroxSword sword = equippedSword(hero);
			if (sword == null) {
				detach();
				return true;
			}
			sword.tick();
			spend(com.watabou.utils.Random.Float(0.95f, 1.05f) * TICK);
			return true;
		}

		private static AatroxSword equippedSword(Hero hero) {
			if (hero.belongings == null) return null;
			if (hero.belongings.weapon instanceof AatroxSword) {
				return (AatroxSword) hero.belongings.weapon;
			}
			if (hero.belongings.secondWep instanceof AatroxSword) {
				return (AatroxSword) hero.belongings.secondWep;
			}
			return null;
		}
	}

	// ==================== 掉落构造（统一：已鉴定、无诅咒、掷词条） ====================

	/** 各掉落渠道统一入口：产出 +0 已鉴定无诅咒本体并掷词条。 */
	public static Item createForDrop() {
		AatroxSword sword = new AatroxSword();
		sword.cursed = false;
		sword.cursedKnown = true;
		sword.levelKnown = true;
		sword.identify(false);
		com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(sword);
		return sword;
	}

	/**
	 * 次级BOSS宝库金箱 5 阶武器槽改写钩子（参照 EnergyCannon.maybeDrop）：
	 * 武器已解锁时 1% 概率改写为亚托克斯之剑，否则原样返回。
	 */
	public static Item maybeDrop(Item rolled) {
		if (rolled == null) return rolled;
		if (!com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isWeaponUnlocked(
				AatroxSword.class.getSimpleName())) {
			return rolled;
		}
		return Random.Float() < 0.01f ? createForDrop() : rolled;
	}

	// ==================== 序列化 ====================

	private static final String CHARGES = "charges";
	private static final String PROGRESS = "charge_progress";
	private static final String CRIPPLING = "crippling_cooldown";
	private static final String DUSK_STAGE = "dusk_stage";
	private static final String DUSK_WINDOW = "dusk_window";
	private static final String DESC_CHOSEN = "desc_chosen";
	private static final String DESC_VARIANT = "desc_variant";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
		bundle.put(PROGRESS, chargeProgress);
		bundle.put(CRIPPLING, cripplingCooldown);
		bundle.put(DUSK_STAGE, duskStage);
		bundle.put(DUSK_WINDOW, duskWindow);
		bundle.put(DESC_CHOSEN, descChosen);
		bundle.put(DESC_VARIANT, descVariant);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.getInt(CHARGES);
		chargeProgress = bundle.getFloat(PROGRESS);
		cripplingCooldown = bundle.getInt(CRIPPLING);
		duskStage = bundle.getInt(DUSK_STAGE);
		duskWindow = bundle.getInt(DUSK_WINDOW);
		descChosen = bundle.getBoolean(DESC_CHOSEN);
		descVariant = bundle.getBoolean(DESC_VARIANT);
		if (charges < 0 || charges > MAX_CHARGES) {
			charges = MAX_CHARGES;
		}
	}
}
