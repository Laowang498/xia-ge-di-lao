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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/**
 * 观察者模式：主 AI 头顶的「大概在想什么」小图标（玩家口径 2026-10-31）。
 *   攻击 = 小剑、打伏击 = 小匕首、寻找物资 = 放大镜、想逃跑 = 靴子。
 *
 * 素材全部复用游戏本体的美术（items.png 的物品精灵 + ui 图标），和游戏画风一致，
 * 比自己画像素图精细得多（玩家 2026-10-31：「矢量图太粗糙」）：
 *   · 剑   = ItemSpriteSheet.SWORD（3 阶长剑）
 *   · 匕首 = ItemSpriteSheet.DAGGER
 *   · 放大镜 = Icons.MAGNIFY
 *   · 靴子 = ItemSpriteSheet.ARTIFACT_BOOTS
 *
 * 纯 UI，不改任何决策；只有观察者模式（HeroAI.diagOn）才会创建。
 */
public class HeroThoughtIcon extends EmoIcon {

	public enum Thought { NONE, ATTACK, AMBUSH, LOOT, FLEE }

	private static HeroThoughtIcon current = null;
	private static Thought shown = Thought.NONE;

	private HeroThoughtIcon( CharSprite owner, Thought t ) {
		super( owner );

		copy( sourceFor( t ) );

		//尺寸对齐游戏自带的情绪图标（Sleep 1.2 / Alert 1.3）再收一点 —— 玩家 2026-10-31「图标太大了」。
		maxSize = 1.0f;
		timeScale = 1.1f;
		scale.set( 0.9f );

		//轻着色区分（乘法混合，保留原图细节）：剑=红、匕首=紫、放大镜=黄、靴子=青
		hardlight( t == Thought.ATTACK ? 0xFFFFBBBB
				: t == Thought.AMBUSH ? 0xFFDDBBFF
				: t == Thought.LOOT ? 0xFFFFEEBB
				: 0xFFBBEEFF );

		x = owner.x + owner.width - width / 2;
		y = owner.y - height;
	}

	@Override
	protected PointF centerPoint() {
		return new PointF( width / 2f, 2f + height / 2f );
	}

	@Override
	public void update() {
		//sprite 自己的 emo 槽（睡觉 ZZZ / 警觉！）会被 CharSprite 换掉/杀掉，所以本图标独立于它，
		//但要跟着 sprite 的可见性走，否则英雄离场/隐身时它还挂在半空。
		if (owner != null) visible = owner.visible;
		super.update();
	}

	/** 设置（或清除）英雄头顶的思维图标；同一图标不重建。 */
	public static void show( Hero hero, Thought t ) {
		if (hero == null || hero.sprite == null) return;
		if (current != null && !current.alive) current = null;
		if (t == shown && (current != null || t == Thought.NONE)) return;

		shown = t;
		if (current != null) {
			current.killAndErase();
			current = null;
		}
		if (t == Thought.NONE) return;
		current = new HeroThoughtIcon( hero.sprite, t );
	}

	private static Image sourceFor( Thought t ) {
		switch (t) {
			case ATTACK: return new ItemSprite( ItemSpriteSheet.SWORD );
			case AMBUSH: return new ItemSprite( ItemSpriteSheet.DAGGER );
			case LOOT:   return Icons.get( Icons.MAGNIFY );
			default:     return new ItemSprite( ItemSpriteSheet.ARTIFACT_BOOTS );
		}
	}
}
