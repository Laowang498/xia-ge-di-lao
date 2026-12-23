/*
 * Shattered Pixel Dungeon
 *
 * 猪符咒：释放后选择一个地块，朝其发射 2 道激光，造成 6~18 点魔法伤害并点燃该地块。
 * 说明：原文本要求「间隔 0.5s 再发射另一道激光」，当前实现为连续发射两道（视觉间隔为后续优化项）。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class PigTalisman extends Talisman {

	/** 激光伤害来源：注册进反魔法集合，使伤害走既有「魔法伤害」通道。 */
	static {
		AntiMagic.RESISTS.add(LaserDamage.class);
	}

	public static class LaserDamage {}

	@Override
	protected void beginRelease(final Hero hero) {
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public String prompt() {
				return Messages.get(PigTalisman.class, "prompt");
			}

			@Override
			public void onSelect(Integer cell) {
				if (cell == null) return;
				if (cell == hero.pos || !Dungeon.level.heroFOV[cell]){
					GLog.w(Messages.get(PigTalisman.class, "bad_cell"));
					return;
				}
				releaseBeam(hero, cell);
				releaseBeam(hero, cell);
				consumeRelease(hero);
			}
		});
	}

	/**
	 * 单道激光：沿直线命中敌方并造成 6~18 点魔法伤害，末端点燃。
	 * 供英雄释放与符文装甲石像释放共用。
	 */
	public static void releaseBeam(Char source, int target){
		if (source == null || Dungeon.level == null) return;
		Ballistica bolt = new Ballistica(source.pos, target,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		int end = bolt.collisionPos;

		for (int cell : bolt.path){
			if (cell < 0 || cell >= Dungeon.level.length()) break;
			Char ch = Actor.findChar(cell);
			if (ch != null && ch != source && ch.alignment != source.alignment && ch.isAlive()){
				ch.damage(Random.NormalIntRange(6, 18), new LaserDamage());
			}
			if (Dungeon.level.heroFOV[cell]){
				CellEmitter.get(cell).burst(Speck.factory(Speck.LIGHT), 4);
			}
			if (cell == end) break;
		}

		//点燃命中末端地块
		if (end >= 0 && end < Dungeon.level.length() && Dungeon.level.flamable[end]){
			GameScene.add(Blob.seed(end, 1, Fire.class));
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
	}
}
