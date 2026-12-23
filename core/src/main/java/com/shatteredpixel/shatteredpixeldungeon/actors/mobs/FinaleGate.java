/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·终焉之门
 *
 * 立在第31层BOSS竞技场尽头的可交互建筑：
 *  - 继承 BuildingUnit：中立、IMMOVABLE、免 Buff、不索敌、不可破坏；
 *  - 玩家点击交互 → 进入真结局场景（FinaleEndingScene）；
 *  - 观战模式不触发结局，避免走错结算链路。
 *
 * 美术复用 obsidian_pillar.png 的点燃帧（无新增素材）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.FinaleEndingScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FinaleGateSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

public class FinaleGate extends BuildingUnit {

	/** 防止同一帧内重复点击重复切场景 */
	private boolean opened = false;

	{
		spriteClass = FinaleGateSprite.class;
		HP = HT = 1;
	}

	@Override
	public boolean heroShouldInteract() {
		return true;
	}

	@Override
	public boolean interact(Char c) {
		if (!(c instanceof Hero) || !(Dungeon.level instanceof FinaleLevel)) {
			return true;
		}

		if (SpectatorMode.active) {
			GLog.i(Messages.get(this, "spectator"));
			return true;
		}

		if (opened) {
			return true;
		}
		opened = true;

		GLog.i(Messages.get(this, "open"));
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				Game.switchScene(FinaleEndingScene.class);
			}
		});
		return true;
	}

	@Override
	public void damage(int dmg, Object src) {
		//终局关键建筑：不可被破坏
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return true;
	}
}
