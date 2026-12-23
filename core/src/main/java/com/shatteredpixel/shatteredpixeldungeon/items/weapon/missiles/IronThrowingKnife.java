/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 铁飞刀：3 阶投掷武器。
 *   - 基础伤害 5~13（每级 +1 / +3）
 *   - 力量需求固定 13
 *   - 每 10 次使用损坏一件；每级最大耐久 +4
 *   - 升级时数量 <3 则 +1（否则保持）
 *   - 陷阱转变（各 5 次后失效）：
 *       扔在淤泥陷阱 OozeTrap → 「淤腐飞刃」命中施加 Ooze 5 回合（深绿）
 *       扔在毒气陷阱 ToxicTrap → 「毒液飞刃」命中额外 3 点中毒伤害 + 目标格毒气（绿）
 *     用尽后描述/图标回到未附魔，名字显示为灰色
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class IronThrowingKnife extends MissileWeapon {

	/** 陷阱附魔的持续时间/次数上限 */
	public static final int TIP_USES = 5;

	{
		image = ItemSpriteSheet.IRON_THROWING_KNIFE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.2f;

		bones = false;

		tier = 3;
		baseUses = 10;
	}

	// 0=未附魔；1=淤腐（OozeTrap）；2=毒液（ToxicTrap）
	public int tipType = 0;
	// 剩余附魔次数（>0 时变体生效）
	public int tipUses = 0;

	// ==================== 数值 ====================

	@Override
	public int min(int lvl) {
		return 5 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 13 + 3 * lvl;
	}

	// 力量需求固定 13
	@Override
	public int STRReq(int lvl) {
		return 13;
	}

	// 每级最大耐久 +4
	@Override
	public float maxDurability() {
		return MAX_DURABILITY + affixDurability + 4 * level();
	}

	@Override
	public Item upgrade() {
		return upgrade(false);
	}

	@Override
	public Item upgrade(boolean enchant) {
		int before = quantity();
		Item result = super.upgrade(enchant);
		// 升级时数量 <3 则 +1，否则保持满额（3）
		if (before < defaultQuantity()) {
			quantity = before + 1;
		} else {
			quantity = defaultQuantity();
		}
		durability = maxDurability();
		return result;
	}

	// ==================== 陷阱转变 ====================

	/**
	 * 投掷落地（落点无其它单位）时若踩中陷阱，则转变为对应变体飞刃。
	 */
	@Override
	protected void onThrow(int cell) {
		Char enemy = Actor.findChar(cell);
		if (enemy == null || enemy == curUser) {
			Trap trap = Dungeon.level.traps.get(cell);
			if (trap instanceof OozeTrap) {
				tipType = 1;
				tipUses = TIP_USES;
			} else if (trap instanceof ToxicTrap) {
				tipType = 2;
				tipUses = TIP_USES;
			}
		}
		super.onThrow(cell);
	}

	// ==================== 命中效果 ====================

	@Override
	public int proc(Char attacker, Char defender, int damage) {

		int result = super.proc(attacker, defender, damage);

		if (attacker != null && attacker == Dungeon.hero && defender != null) {
			// 投掷自持久栈时，变体状态记录在父栈上（split 会复制字段，但扣减要对父栈生效）
			IronThrowingKnife stack = (parent instanceof IronThrowingKnife)
					? (IronThrowingKnife) parent : this;

			if (stack.tipType != 0 && stack.tipUses > 0) {
				if (stack.tipType == 1) {
					Buff.affect(defender, Ooze.class).set(5f);
				} else if (stack.tipType == 2) {
					if (defender.isAlive()) {
						defender.damage(3, AffixStats.poisonDamageSource());
					}
					GameScene.add(Blob.seed(defender.pos, 6, ToxicGas.class));
				}
				stack.tipUses--;
			}
		}

		return result;
	}

	// ==================== 变体文本 / 图标 / 着色 ====================

	private boolean tipped() {
		return tipType != 0 && tipUses > 0;
	}

	@Override
	public String name() {
		if (tipType == 1 && tipUses > 0) {
			return Messages.get(this, "ooze_name");
		} else if (tipType == 2 && tipUses > 0) {
			return Messages.get(this, "venom_name");
		}
		return super.name();
	}

	@Override
	public String desc() {
		if (tipType == 1 && tipUses > 0) {
			return Messages.get(this, "ooze_desc", tipUses);
		} else if (tipType == 2 && tipUses > 0) {
			return Messages.get(this, "venom_desc", tipUses);
		}
		return super.desc();
	}

	@Override
	public int image() {
		return tipped() ? ItemSpriteSheet.KNIFE_TIPPED : ItemSpriteSheet.IRON_THROWING_KNIFE;
	}

	/**
	 * 标题着色：淤腐=深绿、毒液=绿；附魔用尽后仍保留 tipType 以便显示灰色，
	 * 未附魔过（tipType==0）则返回 -1 走默认取色。
	 */
	@Override
	public int infoTitleColor() {
		if (tipType == 0) {
			return -1;
		}
		if (tipUses <= 0) {
			return 0x888888;
		}
		return tipType == 1 ? 0x2E8B57 : 0x55FF55;
	}

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item)
				&& ((IronThrowingKnife) item).tipType == tipType
				&& ((IronThrowingKnife) item).tipUses == tipUses;
	}

	// ==================== 序列化 ====================

	private static final String TIP_TYPE = "tip_type";
	private static final String TIP_USES_KEY = "tip_uses";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TIP_TYPE, tipType);
		bundle.put(TIP_USES_KEY, tipUses);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		tipType = bundle.getInt(TIP_TYPE);
		tipUses = bundle.getInt(TIP_USES_KEY);
	}
}