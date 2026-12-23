/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂热信徒装甲主动技【豪火球之术】：朝前锥形范围标记烟雾，下回合产生火焰造成
 * 10~20 火焰伤害并灼烧 8 回合（对自身无效），烟雾会一直往前重复直到碰到障碍物。
 * 具体实现复用天狗锥形火焰（ConeFire + FireballBlob）。T4：业火/引爆/火焰护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.FireballFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class Fireball extends ArmorAbility {

	{
		baseChargeUse = 42f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos(Char user, int dst) {
		return dst;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		if (!Dungeon.level.insideMap(target) || !Dungeon.level.heroFOV[target]){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}
		if (target == hero.pos){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		//复用天狗锥形火焰的方向判定：朝向玩家点选的目标格
		Ballistica aim = new Ballistica(hero.pos, target, Ballistica.WONT_STOP);
		if (aim.path.size() < 2){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		int direction = -1;
		for (int i = 0; i < PathFinder.CIRCLE8.length; i++){
			if (aim.sourcePos + PathFinder.CIRCLE8[i] == aim.path.get(1)){
				direction = i;
				break;
			}
		}
		if (direction == -1){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		hero.sprite.zap(target);
		Buff.append(hero, FireballFuncs.ConeFire.class).direction = direction;
		hero.sprite.emitter().start(Speck.factory(Speck.STEAM), 0.03f, 10);

		//火焰护盾：施放后自身获得 20 回合火焰免疫（+2以上附带光环伤害）
		if (hero.hasTalent(Talent.Z_FIRE_SHIELD)){
			FireballFuncs.applyShield(hero);
		}

		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ZEALOT_FIREBALL;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.Z_FIRE_KARMA, Talent.Z_FIRE_DETONATE, Talent.Z_FIRE_SHIELD, Talent.HEROIC_ENERGY};
	}
}