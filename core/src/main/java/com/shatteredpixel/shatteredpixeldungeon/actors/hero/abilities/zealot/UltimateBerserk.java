/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂热信徒装甲主动技【终极狂暴】：无限距离血液飞弹7~14物理，命中后下回合瞬移至目标旁，
 * 进入锁定目标的狂暴直到目标死亡。T4：处决/横斩/永无停止之日。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class UltimateBerserk extends ArmorAbility {

	{
		baseChargeUse = 50f;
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

		Char ch = Actor.findChar(target);
		if (ch == null || ch.alignment != Char.Alignment.ENEMY){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		final int cell = target;

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		hero.sprite.zap(target);
		MagicMissile.boltFromChar(hero.sprite.parent,
				MagicMissile.FORCE,
				hero.sprite,
				target,
				new Callback() {
					@Override
					public void call() {
						Char hit = Actor.findChar(cell);
						if (hit == null || !hit.isAlive() || hit.alignment != Char.Alignment.ENEMY){
							GLog.w(Messages.get(UltimateBerserk.class, "miss"));
							return;
						}
						hit.damageFromPhysicalAttack(Random.IntRange(7, 14), hero);
					if (hit.isAlive()){
						//下回合一进入即瞬移至目标旁并锁定终极狂暴（统一狂暴type=1）
						ZealotTalentFuncs.BerserkBuff b = ZealotTalentFuncs.BerserkBuff.activate(hero, 1);
						b.targetID = hit.id();
						b.teleported = false;
					}
					}
				});
		Sample.INSTANCE.play(Assets.Sounds.ZAP);

		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ZEALOT_BERSERK;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.Z_BERSERK_EXECUTE, Talent.Z_BERSERK_CLEAVE, Talent.Z_BERSERK_ENDLESS, Talent.HEROIC_ENERGY};
	}
}