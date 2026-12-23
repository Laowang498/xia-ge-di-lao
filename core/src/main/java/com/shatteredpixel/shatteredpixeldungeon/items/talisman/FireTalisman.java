/*
 * Shattered Pixel Dungeon
 *
 * 火符咒：
 *  - 释放：朝目标方向释放锥形烈焰，命中敌人立刻造成 4~8 点火焰伤害并点燃。
 *  - 贴附武器：每次攻击命中额外造成 1~3 点火焰伤害（见 Weapon.proc 的符咒钩子）。
 *  - 贴附防具：消耗符咒，防具被附魔「狱火刻印」（原版 Brimstone 铭文）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class FireTalisman extends Talisman {

	@Override
	public boolean canAffix(){
		return true;
	}

	@Override
	protected void beginRelease(final Hero hero) {
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public String prompt() {
				return Messages.get(FireTalisman.class, "prompt");
			}

			@Override
			public void onSelect(Integer cell) {
				if (cell == null) return;
				if (cell == hero.pos || !Dungeon.level.heroFOV[cell] || Dungeon.level.solid[cell]){
					GLog.w(Messages.get(FireTalisman.class, "bad_cell"));
					return;
				}
				releaseCone(hero, cell);
				consumeRelease(hero);
			}
		});
	}

	/** 贴附防具：消耗符咒，为防具附魔「狱火刻印」（原版 Brimstone）。 */
	@Override
	public void affixToArmor(Armor armor){
		if (armor == null) return;
		if (armor.checkSeal() != null || armor.checkPanty() != null || armor.checkTalisman() != null){
			GLog.w(Messages.get(Talisman.class, "conflict"));
			return;
		}
		detach(Dungeon.hero.belongings.backpack);
		armor.inscribe(new Brimstone());
		armor.identify(false);
		GLog.p(Messages.get(FireTalisman.class, "affix_armor"));
		Dungeon.hero.sprite.operate(Dungeon.hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		Dungeon.hero.spendAndNext(Actor.TICK);
	}

	/**
	 * 锥形烈焰：对目标方向的锥形范围造成 4~8 点火焰伤害并点燃。
	 * 供英雄释放与符文装甲石像释放共用。
	 */
	public static void releaseCone(Char source, int target){
		if (source == null || Dungeon.level == null) return;
		Ballistica bolt = new Ballistica(source.pos, target, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		ConeAOE cone = new ConeAOE(bolt, 6, 50,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID);

		for (int cell : cone.cells){
			if (cell == source.pos) continue;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			GameScene.add(Blob.seed(cell, 1, Fire.class));
			Char ch = Actor.findChar(cell);
			if (ch != null && ch != source && ch.alignment != source.alignment && ch.isAlive()){
				ch.damage(Random.NormalIntRange(4, 8), AffixStats.fireDamageSource());
				if (ch.isAlive()) Buff.affect(ch, Burning.class).reignite(ch);
			}
		}

		if (source.sprite != null) source.sprite.operate(target);
		Sample.INSTANCE.play(Assets.Sounds.BURNING);
	}
}
