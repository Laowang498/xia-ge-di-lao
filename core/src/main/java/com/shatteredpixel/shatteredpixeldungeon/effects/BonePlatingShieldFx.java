/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 骸骨镀层护盾特效（2026-12-02）：
 * 触发抵挡时在玩家位置浮现一面盾牌，先放大再缩小淡出，总时长 0.5 秒。
 * 复用现有物品图集里的巨型盾牌图标（不新增图片资源），只做纯表现，不参与结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class BonePlatingShieldFx extends Image {

	/** 总时长（秒），用户口径不超过 0.5 秒。 */
	private static final float DURATION = 0.5f;
	/** 放大阶段占比。 */
	private static final float GROW_RATIO = 0.3f;

	private float elapsed = 0f;
	private float centerX;
	private float centerY;

	public BonePlatingShieldFx(float cx, float cy) {
		super(Assets.Sprites.ITEMS);
		frame(ItemSpriteSheet.film.get(ItemSpriteSheet.GIANT_SHIELD));
		//骨白 + 幽蓝：让盾牌与骸骨镀层的冷色调一致
		hardlight(0.78f, 0.88f, 1f);
		centerX = cx;
		centerY = cy;
		alpha(0f);
		scale.set(0.5f);
		x = centerX - width() / 2f;
		y = centerY - height() / 2f;
	}

	/** 在目标当前位置播放一次护盾特效。 */
	public static void show(Char ch) {
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		PointF center = ch.sprite.center();
		BonePlatingShieldFx fx = new BonePlatingShieldFx(center.x, center.y);
		ch.sprite.parent.addToFront(fx);
	}

	@Override
	public void update() {
		super.update();
		elapsed += Game.elapsed;
		float p = Math.min(1f, elapsed / DURATION);
		float s;
		float a;
		if (p < GROW_RATIO) {
			float q = p / GROW_RATIO;
			s = 0.5f + 1.7f * q;       // 0.5 -> 2.2
			a = q;
		} else {
			float q = (p - GROW_RATIO) / (1f - GROW_RATIO);
			s = 2.2f - 2.0f * q;       // 2.2 -> 0.2
			a = 1f - q;
		}
		scale.set(s);
		alpha(a);
		//保持以玩家位置为中心缩放
		x = centerX - width() / 2f;
		y = centerY - height() / 2f;
		if (p >= 1f) {
			killAndErase();
		}
	}
}
