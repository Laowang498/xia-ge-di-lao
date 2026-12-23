/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob-form UI.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.ProjectileBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * 变怪物挑战·鼠守卫盾牌生命条：独立实体血条（灰白边框 + 黄绿填充），
 * 位置计算/渲染层级/坐标偏移完全参照 ProjectileBarrierIndicator（弹射物屏障血条）实现：
 *   默认绘制在英雄头顶略高处（sprite.y - 8，与弹射物屏障条同位）；
 *   若弹射物屏障条同时可见，则垂直向下偏移 12px（sprite.y + 4），
 *   两者条高均 4px，垂直净间距恰为 8px，互不重叠。
 * 随英雄 sprite 每帧定位（移动/转向/楼层切换均跟随），坐标系同主相机，分辨率/缩放自适应。
 */
public class MobShieldBarIndicator extends Component {

	private static final int COLOR_BORDER = 0xFFE0E0E0; //灰白边框（同弹射物屏障条）
	private static final int COLOR_BG     = 0x55000000; //暗底
	private static final int COLOR_FILL   = 0xFFCCDD44; //黄绿填充（区别于屏障条蓝色）

	private static final int HEIGHT = 4;
	private static final int INSET  = 1;

	//弹射物屏障条参数（ProjectileBarrierIndicator 同值）：条高4、默认y=sprite.y-8
	private static final float BARRIER_Y_OFFSET = -8f;
	private static final float ROW_GAP          = 8f;  //两并存条的最小垂直净间距

	private ColorBlock border;
	private ColorBlock bg;
	private ColorBlock fill;

	private float fillFraction = 1f;

	@Override
	protected void createChildren() {
		border = new ColorBlock(1, 1, COLOR_BORDER);
		add(border);

		bg = new ColorBlock(1, 1, COLOR_BG);
		add(bg);

		fill = new ColorBlock(1, 1, COLOR_FILL);
		add(fill);

		height = HEIGHT;
		visible = false;
	}

	@Override
	protected void layout() {
		border.x = x;
		border.y = y;
		border.size(width, height);

		bg.x = x + INSET;
		bg.y = y + INSET;
		bg.size(width - 2 * INSET, height - 2 * INSET);

		fill.x = bg.x;
		fill.y = bg.y;
		fill.size(bg.width() * fillFraction, bg.height());
	}

	/** 设置盾池比例（0~1）。 */
	public void level(float fraction) {
		this.fillFraction = Math.max(0f, Math.min(1f, fraction));
		layout();
	}

	@Override
	public void update() {
		super.update();

		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive() && hero.sprite != null && hero.sprite.visible
				&& MobForm.currentKind( hero ) == MobKind.RAT_GUARD) {
			int pool = MobFormTracker.shieldPoolOf( hero );
			int max = MobFormTracker.maxShield( hero );
			//破盾充能期不显示（与弹射物屏障 hp<=0 隐藏的口径一致）；复盾后重新出现
			if (max > 0 && pool > 0 && !MobFormTracker.shieldDown( hero )) {
				CharSprite sprite = hero.sprite;
				width = sprite.width() * (4 / 6f);
				x = sprite.x + sprite.width() / 6f;

				//双条并存避让：弹射物屏障条可见时向下偏移，保持 >=8px 垂直净间距
				//屏障条占 [sprite.y-8, sprite.y-4]，本条顶 = 屏障条底 + 8 = sprite.y + 4
				if (barrierVisible( hero )){
					y = sprite.y + BARRIER_Y_OFFSET + HEIGHT + ROW_GAP; //sprite.y + 4
				} else {
					y = sprite.y + BARRIER_Y_OFFSET;                    //sprite.y - 8（与屏障条同位）
				}

				level( pool / (float) max );
				visible = true;
			} else {
				visible = false;
			}
		} else {
			visible = false;
		}
	}

	/** 弹射物屏障条当前是否可见（复刻 ProjectileBarrierIndicator.update 的显示条件）。 */
	private boolean barrierVisible( Hero hero ){
		ProjectileBarrierBuff barrier = hero.buff( ProjectileBarrierBuff.class );
		return barrier != null && barrier.hp() > 0 && barrier.maxHp() > 0;
	}
}
