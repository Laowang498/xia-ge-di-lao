/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 红宝石璀璨之剑：2 阶近战武器（2026-11-01 新增）。
 * 基础伤害 3~12、力量需求 13；每级 +1 最小 / +2 最大；
 * 首次升级 -1 力量需求，此后每 2 次升级再 -1（至少 10）。
 *
 * 特性[宝石分解]：可分解本武器（不消耗回合，分解后武器消失），
 * 为英雄提供 5（每级 +2）点临时最大生命值，持续 5 回合。
 * 特性[棱晶共鸣]：每使用 1 个法术结晶，该武器自动提升 1 级（至多 10 级）。
 *
 * 来源：所有可掉落 2 阶武器的位置；玩家出售价 +50%。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class RubyRadiantSword extends NoAbilityWeapon {

	public static final int BASE_MIN = 3;
	public static final int BASE_MAX = 12;
	public static final int BASE_STR = 13;

	/** 使用法术结晶可提升的等级上限。 */
	public static final int MAX_LEVEL = 10;

	/** 分解提供的临时最大生命值：基础 5，每级 +2。 */
	public static final int DISASSEMBLE_HP_BASE = 5;
	public static final int DISASSEMBLE_HP_PER_LEVEL = 2;
	/** 临时最大生命值持续时间（回合）。 */
	public static final int DISASSEMBLE_TURNS = 5;

	public static final String AC_DISASSEMBLE = "DISASSEMBLE";

	{
		image = ItemSpriteSheet.RUBY_RADIANT_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.0f;

		tier = 2;
	}

	@Override
	public int min( int lvl ) {
		return BASE_MIN + lvl;
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + 2 * lvl;
	}

	//力量需求：13；首次升级 -1，每 2 次升级再 -1（至少 10）
	@Override
	public int STRReq( int lvl ) {
		int req = BASE_STR - (lvl >= 1 ? 1 : 0);
		if (lvl >= 2) req -= lvl / 2;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	/** 分解可获得的临时最大生命值。 */
	public int tempHpBonus( int lvl ) {
		return DISASSEMBLE_HP_BASE + DISASSEMBLE_HP_PER_LEVEL * Math.max(0, lvl);
	}

	/** 当前装备（主手/副手）中的红宝石璀璨之剑；未装备返回 null。 */
	public static RubyRadiantSword equippedRubySword( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		KindOfWeapon wep = hero.belongings.weapon;
		if (wep instanceof RubyRadiantSword) return (RubyRadiantSword) wep;
		wep = hero.belongings.secondWep;
		if (wep instanceof RubyRadiantSword) return (RubyRadiantSword) wep;
		return null;
	}

	/**
	 * 使用法术结晶后的共鸣：装备中的红宝石璀璨之剑自动 +1 级（至多 10 级）。
	 * 由 items/spells/Spell.execute 在成功施放后统一调用。
	 */
	public static void onSpellCrystalUsed( Hero hero ) {
		RubyRadiantSword sword = equippedRubySword(hero);
		if (sword == null) return;
		if (sword.level() >= MAX_LEVEL) return;
		sword.upgrade();
		Item.updateQuickslot();
		GLog.p(Messages.get(RubyRadiantSword.class, "spell_upgrade", sword.level()));
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_DISASSEMBLE);
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute(hero, action);

		if (action.equals(AC_DISASSEMBLE)) {
			confirmDisassemble(hero);
		}
	}

	private void confirmDisassemble( final Hero hero ) {
		GameScene.show(new WndOptions(new ItemSprite(this),
				Messages.titleCase(name()),
				Messages.get(this, "disassemble_confirm"),
				Messages.get(this, "disassemble_yes"),
				Messages.get(this, "disassemble_no")) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) {
					disassemble(hero);
				}
			}

			public void onBackPressed() {}
		});
	}

	/** 分解：不消耗回合；武器消失，获得临时最大生命值。 */
	private void disassemble( Hero hero ) {
		int hp = tempHpBonus(isIdentified() ? level() : 0);

		//装备中：先从装备位摘下（不消耗回合、不入背包），再销毁
		if (hero.belongings.weapon == this || hero.belongings.secondWep == this) {
			detachForLockedThrow(hero);
		}
		//背包 / 收纳袋中：递归移除
		detachAll(hero.belongings.backpack);

		RubyVitalityBuff buff = Buff.affect(hero, RubyVitalityBuff.class);
		if (buff != null) {
			buff.apply(hp);
		}

		GLog.p(Messages.get(this, "disassemble_msg", hp, DISASSEMBLE_TURNS));
		Item.updateQuickslot();
	}

	@Override
	public String statsInfo() {
		int hp = tempHpBonus(isIdentified() ? level() : 0);
		return Messages.get(this, "stats_desc", hp, DISASSEMBLE_TURNS, MAX_LEVEL);
	}

	@Override
	public int value() {
		//宝石武器：价值较高（出售价另由 Shopkeeper.playerSellValue +50%）
		return Pricing.unified( this, tier, 1.5f );
	}

	/**
	 * 宝石分解提供的临时最大生命值。
	 * 走 Hero.updateHT 钩子，保证升级/换装等重算时不会被抹掉；到期 detach 时重算还原。
	 */
	public static class RubyVitalityBuff extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = false;
		}

		public int bonus = 0;
		private float left = 0f;

		private static final String BONUS = "bonus";
		private static final String LEFT  = "left";

		public void apply( int amount ) {
			if (amount <= 0) return;
			bonus += amount;
			left = DISASSEMBLE_TURNS;
			if (target instanceof Hero) {
				((Hero) target).updateHT(true);
			}
			spend(TICK);
		}

		@Override
		public boolean act() {
			left--;
			if (left <= 0) {
				detach();
			} else {
				spend(TICK);
			}
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			if (target instanceof Hero && target.isAlive()) {
				((Hero) target).updateHT(false);
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.HEART;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight(1f, 0.35f, 0.4f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(bonus);
		}

		@Override
		public String toString() {
			return Messages.get(this, "name");
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", bonus, (int) Math.ceil(left));
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle(bundle);
			bundle.put(BONUS, bonus);
			bundle.put(LEFT, left);
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle(bundle);
			bonus = bundle.getInt(BONUS);
			left = bundle.getFloat(LEFT);
		}
	}
}
