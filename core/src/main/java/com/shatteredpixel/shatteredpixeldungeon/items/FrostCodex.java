/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰霜法典（消耗品）：
 * - 使用（AC_USE）：本局内永久降低英雄主动天赋冷却 10 回合（可叠加，下限由各冷却计算处钳制为 1），
 *   并把当前"正在冷却"的主动技剩余冷却各减少 10 回合（减到 0 立即就绪）；使用后道具消失，消耗 1 回合。
 * - 该削减只随 Hero 存档（talentCooldownReduce），换局自动重置。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class FrostCodex extends Item {

	{
		image = ItemSpriteSheet.FROST_CODEX_SLOT;

		stackable = true;

		defaultAction = AC_USE;

		bones = false;
	}

	public static final String AC_USE = "USE";	//使用

	/** 每次使用永久降低的主动天赋冷却回合数（用户口径：10）。 */
	public static final int COOLDOWN_REDUCE = 10;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_USE )) {

			curUser = hero;

			//本局内永久降低主动天赋冷却（可叠加，下限由各冷却计算处 Math.max(1, ...) 钳制）
			hero.talentCooldownReduce += COOLDOWN_REDUCE;

			//正在冷却中的主动技剩余冷却各减少同样回合数（减到 0 立即就绪）
			LegendTalentFuncs.reduceAllActiveCooldownsBy( hero, COOLDOWN_REDUCE );

			GLog.p( Messages.get( this, "used", COOLDOWN_REDUCE ) );

			//使用后消失（detachAll 才真正从背包移除）
			detachAll( hero.belongings.backpack );
			Item.updateQuickslot();
			hero.spendAndNext( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );

		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 50 * quantity;
	}
}
