/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义怪：守卫机器人幻象（宝库守卫机器人·导弹发射技能在房间四角召唤的支援单位）。
 * - 属性：HP/HT=20，攻击 damageRoll 普通 3~5 / 精英 5~8，命中 attackSkill=22，EXP=0，体积/无机。
 * - 行为（重写 act()）：不移动、不追敌，原地矗立。
 *   按照 delay 延时：delay=0 调度到行动的下一回合即朝玩家发射一支矛（命中22），
 *   delay=1 则多等一回合再发射；发射完毕立即消散（无尸体无掉落）。
 *   被玩家提前击杀则正常死亡（不掉落、不给经验）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM300Sprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class VaultGuardPhantom extends Mob {

	//发矛延时：0=调度到行动的下一回合即发射；1=再等一回合发射
	public int delay = 0;

	//精英变体标记（由召唤者传入）：决定长矛伤害档位
	public boolean eliteVariant = false;

	{
		//复用守卫机器人贴图（幻象即守卫的残影复制体，不调用 zap/slam 以免强转崩溃）
		spriteClass = DM300Sprite.class;

		HP = HT = 20;
		EXP = 0;
		defenseSkill = 5;

		properties.add(Property.LARGE);
		properties.add(Property.INORGANIC);
	}

	@Override
	public int damageRoll() {
		return spearDamage();
	}

	//长矛伤害：普通 3~5、精英 5~8
	private int spearDamage() {
		return eliteVariant ? Random.NormalIntRange(5, 8) : Random.NormalIntRange(3, 5);
	}

	@Override
	public int attackSkill(Char target) {
		return 22;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	private static final String DELAY = "delay";
	private static final String ELITE_VARIANT = "elite_variant";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DELAY, delay);
		bundle.put(ELITE_VARIANT, eliteVariant);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		delay = bundle.getInt(DELAY);
		eliteVariant = bundle.contains(ELITE_VARIANT) && bundle.getBoolean(ELITE_VARIANT);
	}

	@Override
	protected boolean act() {

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(this, fieldOfView);
		}

		//延时未到：原地矗立一整回合（不移动、不攻击）
		if (delay > 0) {
			delay--;
			spend(TICK);
			return true;
		}

		//发射时刻：朝玩家发射一支矛，随后消散
		Char hero = Dungeon.hero;
		if (hero != null && hero.isAlive()) {
			throwSpear(hero);
		}

		//攻击后消失：无尸体无掉落
		if (sprite != null) CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
		Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW);
		destroy();
		if (sprite != null) sprite.killAndErase();
		return true;
	}

	//朝目标发射一支矛：弹道视觉 + 音效 + 命中结算（普通 3~5 / 精英 5~8，命中22）
	private void throwSpear(Char target) {
		boolean visible = sprite != null && sprite.parent != null
				&& (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[target.pos]);
		if (visible) {
			MissileSprite m = (MissileSprite) sprite.parent.recycle(MissileSprite.class);
			m.reset(pos, target.pos, new ThrowingSpear(), new Callback() {
				@Override
				public void call() {
					if (Dungeon.level.heroFOV[target.pos]) {
						Sample.INSTANCE.play(Assets.Sounds.HIT);
					}
				}
			});
		}

		if (Char.hit(this, target, 1f, false)) {
			target.damage(spearDamage(), this);
		}
	}
}