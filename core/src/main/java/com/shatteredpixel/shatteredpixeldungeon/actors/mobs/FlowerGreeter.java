/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfArcherSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfLeaderSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldVillagerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarriorVillagerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FlowerVisitorSprite;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 繁花世界·第16层友好NPC（精灵/村民）。
 *
 * 触发繁花/战火世界主题时，第16层不再有任何怪物，只刷新3~4个本类NPC：
 *  - 友方阵营、被动不移动、不参与战斗，玩家靠近（4格内且可见）时会头顶飘字打招呼；
 *  - 每个NPC带回合冷却（12~20回合），避免重复打招呼刷屏；
 *  - 不随玩家跨层（intelligentAlly=false），玩家也无法伤害它们；
 *  - 外观按 kind 复用围攻事件的精灵/村民贴图（弓箭手/精灵领袖/村民战士/持盾村民）。
 * 文案库：actors.flowergreeter.greet_1 ~ greet_15（中英双语）。
 */
public class FlowerGreeter extends Mob {

	{
		alignment = Alignment.ALLY; //友方：不与玩家为敌
		intelligentAlly = false;    //不参与盟友指挥/跨层携带
		EXP = 0;
		maxLvl = 0;
		HP = HT = 30;
		state = PASSIVE;            //原地站立，不主动行动
	}


	public FlowerGreeter() {
		this(0);
	}

	private static final int FIRST_VISITOR = 4;
	public static final int VISITOR_COUNT = 3;
	private static final String KIND = "flower_kind", COOLDOWN = "flower_greet_cooldown";
	private int kind;

	public static FlowerGreeter visitor(int index) {
		if (index < 0 || index >= VISITOR_COUNT) throw new IllegalArgumentException("visitor index");
		return new FlowerGreeter(FIRST_VISITOR + index);
	}

	public boolean isVisitor() {
		return kind >= FIRST_VISITOR;
	}

	public FlowerGreeter(int kind) {
		setKind(kind);
	}

	private void setKind(int value) {
		kind = value >= 0 && value < FIRST_VISITOR + VISITOR_COUNT ? value : 0;
		switch (kind) {
			case FIRST_VISITOR: spriteClass = FlowerVisitorSprite.Herbalist.class; break;
			case FIRST_VISITOR + 1: spriteClass = FlowerVisitorSprite.Falconer.class; break;
			case FIRST_VISITOR + 2: spriteClass = FlowerVisitorSprite.Archivist.class; break;
			case 0: default: spriteClass = ElfArcherSprite.class; break;
			case 1: spriteClass = ElfLeaderSprite.class; break;
			case 2: spriteClass = WarriorVillagerSprite.class; break;
			case 3: spriteClass = ShieldVillagerSprite.class; break;
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KIND, kind);
		bundle.put(COOLDOWN, greetCooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		setKind(bundle.getInt(KIND)); // 旧档未保存外观，沿用原默认弓手；从不补掷来客。
		if (bundle.contains(COOLDOWN)) greetCooldown = bundle.getInt(COOLDOWN);
	}

	@Override
	public String name() {
		switch (kind) {
			case FIRST_VISITOR: return Messages.get(FlowerGreeter.class, "herbalist");
			case FIRST_VISITOR + 1: return Messages.get(FlowerGreeter.class, "falconer");
			case FIRST_VISITOR + 2: return Messages.get(FlowerGreeter.class, "archivist");
			default: return super.name();
		}
	}

	@Override
	public String description() {
		switch (kind) {
			case FIRST_VISITOR: return Messages.get(FlowerGreeter.class, "herbalist_desc");
			case FIRST_VISITOR + 1: return Messages.get(FlowerGreeter.class, "falconer_desc");
			case FIRST_VISITOR + 2: return Messages.get(FlowerGreeter.class, "archivist_desc");
			default: return super.description();
		}
	}

	//打招呼冷却（回合）：出场先安静几回合，之后每次打完招呼冷却12~20回合
	private int greetCooldown = Random.IntRange(2, 4);
	private static final int GREET_RANGE = 4;

	@Override
	protected boolean act() {
		if (greetCooldown > 0) {
			greetCooldown--;
		} else if (canGreet()) {
			greet();
			greetCooldown = Random.IntRange(12, 20);
		}
		return super.act();
	}

	/** 遇到玩家：英雄活着、本NPC处于英雄视野内、且距离不超过4格。 */
	private boolean canGreet() {
		return Dungeon.hero != null && Dungeon.hero.isAlive()
				&& pos >= 0 && pos < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[pos]
				&& Dungeon.level.distance(pos, Dungeon.hero.pos) <= GREET_RANGE;
	}

	private void greet() {
		String line = pickGreeting();
		if (sprite instanceof FlowerVisitorSprite) {
			final FlowerVisitorSprite portrait = (FlowerVisitorSprite)sprite;
			Game.runOnRenderThread(() -> {
				if (sprite == portrait && portrait.parent != null && Dungeon.level != null
						&& Dungeon.level.mobs.contains(this) && isAlive() && canGreet()) {
					portrait.greet(Dungeon.hero.pos, line);
				}
			});
		} else {
			CutsceneDirector.floatText(pos, line, 0xAEF0A0);
		}
	}

	/** 从文案库随机取一句打招呼（字面键，便于文本校验器扫描）。 */
	private String pickGreeting() {
		switch (Random.Int(15)) {
			case 0: return Messages.get(FlowerGreeter.class, "greet_1");
			case 1: return Messages.get(FlowerGreeter.class, "greet_2");
			case 2: return Messages.get(FlowerGreeter.class, "greet_3");
			case 3: return Messages.get(FlowerGreeter.class, "greet_4");
			case 4: return Messages.get(FlowerGreeter.class, "greet_5");
			case 5: return Messages.get(FlowerGreeter.class, "greet_6");
			case 6: return Messages.get(FlowerGreeter.class, "greet_7");
			case 7: return Messages.get(FlowerGreeter.class, "greet_8");
			case 8: return Messages.get(FlowerGreeter.class, "greet_9");
			case 9: return Messages.get(FlowerGreeter.class, "greet_10");
			case 10: return Messages.get(FlowerGreeter.class, "greet_11");
			case 11: return Messages.get(FlowerGreeter.class, "greet_12");
			case 12: return Messages.get(FlowerGreeter.class, "greet_13");
			case 13: return Messages.get(FlowerGreeter.class, "greet_14");
			case 14: default: return Messages.get(FlowerGreeter.class, "greet_15");
		}
	}

	/** 友好NPC：玩家无法伤害它们（其余来源正常结算，便于日后扩展）。 */
	@Override
	public void damage(int dmg, Object src) {
		if (src == Dungeon.hero) return;
		super.damage(dmg, src);
	}
}