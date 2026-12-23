/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·装甲主动技【石巨像】召唤物贴图：
 * 17x19 大体积单位，帧序仿原版魔像（idle 0-1 / run 2-5 / attack 6-8 / die 9-13）。
 * 注意：sprites 类必须是可实例化的具体类（图鉴会 new 出 Mob 取 sprite，抽象类会崩，BUG 083/085）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StoneColossus;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;

public class StoneColossusSprite extends MobSprite {

	//帧位规格（与美术脚本 gen_stone_colossus_sprite.py 严格一致）
	public static final int FRAME_W = 17;
	public static final int FRAME_H = 19;

	private static final String ABYSS = "sprites/skins/elf_abyss/stone_colossus_r3.png";

	public StoneColossusSprite() {
		super();
		loadFilm(Assets.Sprites.STONE_COLOSSUS);
	}

	@Override
	public void linkVisuals(Char ch) {
		super.linkVisuals(ch);
		// The compendium uses the no-arg texture; only the actual linked event
		// summon can opt into the skin. Legendary permanent pets remain stock.
		if (ch instanceof StoneColossus && !((StoneColossus) ch).isPet()
				&& ch.buff(ElementalGuardAlly.class) != null && Game.instance != null
				&& Game.scene() instanceof GameScene && abyssEquipped(Dungeon.hero)
				&& Gdx.files != null && Gdx.files.internal(ABYSS).exists()) {
			try {
				SmartTexture sheet = TextureCache.get(ABYSS);
				if (sheet.width == 14 * FRAME_W && sheet.height == FRAME_H) loadFilm(ABYSS);
			} catch (RuntimeException unavailable) {
				Gdx.app.error("StoneColossusSprite", ABYSS, unavailable);
				loadFilm(Assets.Sprites.STONE_COLOSSUS);
			}
		}
	}

	static boolean abyssEquipped(Hero h) {
		if (h == null || h != Dungeon.hero || h.heroClass != HeroClass.ELEMENTAL_ELF) return false;
		HeroSkin skin = HeroSkin.equippedFor(h.heroClass);
		return skin != null && HeroSkin.ELF_ABYSS.equals(skin.id);
	}

	private void loadFilm(String sheet) {
		texture(sheet);
		TextureFilm frames = new TextureFilm( texture, FRAME_W, FRAME_H );

		idle = new Animation( 4, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 2, 3, 4, 5 );

		attack = new Animation( 10, false );
		attack.frames( frames, 6, 7, 8 );

		die = new Animation( 15, false );
		die.frames( frames, 9, 10, 11, 12, 13 );

		play( idle );
	}

	/** 岩石碎屑色（与伤害/死亡粒子一致）。 */
	@Override
	public int blood() {
		return 0xFF80706c;
	}
}
