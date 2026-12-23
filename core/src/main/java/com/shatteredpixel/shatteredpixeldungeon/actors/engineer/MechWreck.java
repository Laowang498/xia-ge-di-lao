/*
 * 虾哥地牢 —— 机甲驾驶员·超级进化 +2：机器人死亡残骸（2026-11-23）。
 *
 * 原地不动的友方单位；用 3 个维修套件投掷到残骸上直接复活对应机器人（见 RepairKit.onThrow）。
 * 复活后按当前天赋重新计算属性；进化次数保留。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.*;
import com.watabou.utils.Bundle;

public class MechWreck extends Mob {

	private static final Class<? extends CharSprite>[] SPRITES = new Class[]{
			DeathCaveBasicBotSprite.class,
			DeathCaveGiantBotSprite.class,
			DeathCaveMagicBotSprite.class,
			DeathCaveRocketBotSprite.class,
			DeathCaveAntiMagicBotSprite.class,
			DeathCaveHealerBotSprite.class,
			DeathCaveStoneBreakerSprite.class
	};

	private int type;
	private int evolveLevel;

	private static final String TYPE = "wreck_type";
	private static final String EVOLVE = "wreck_evolve";

	{
		HP = HT = 1;
		EXP = 0;
		alignment = Alignment.ALLY;
		state = PASSIVE;

		properties.add(Property.IMMOVABLE);
		properties.add(Property.INORGANIC);
	}

	public void init(int type, int evolveLevel) {
		this.type = Math.max(0, Math.min(6, type));
		this.evolveLevel = evolveLevel;
		spriteClass = SPRITES[this.type];
		HP = HT = 1;
	}

	public int type() {
		return type;
	}

	public int evolveLevel() {
		return evolveLevel;
	}

	@Override
	public String name() {
		return "机器人残骸";
	}

	@Override
	protected boolean act() {
		spend(TICK);
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TYPE, type);
		bundle.put(EVOLVE, evolveLevel);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		type = bundle.getInt(TYPE);
		evolveLevel = bundle.getInt(EVOLVE);
		spriteClass = SPRITES[type];
	}
}
