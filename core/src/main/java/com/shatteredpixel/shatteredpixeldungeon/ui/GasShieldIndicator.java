/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom trinket UI.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.ProjectileBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * 罡气护符「气体护盾」的独立血条：灰白边框 + 青色填充，
 * 绘制在英雄头顶略高处（与弹射物屏障血条同位置/同规格）。
 * <p>
 * 叠加口径：当英雄同时拥有传奇天赋「弹射物屏障」时，护盾血量已并入屏障，
 * 由 {@link ProjectileBarrierIndicator} 统一显示；此时本血条隐藏，避免出现两条。
 */
public class GasShieldIndicator extends Component {

	private static final int COLOR_BORDER = 0xFFE0E0E0; //灰白边框
	private static final int COLOR_BG     = 0x55000000; //暗底
	private static final int COLOR_FILL   = 0xFF2AD8C8; //青色罡气填充

	private static final int HEIGHT = 4;
	private static final int INSET  = 1;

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

	/** 设置血量比例（0~1）。 */
	public void level(float fraction) {
		this.fillFraction = Math.max(0f, Math.min(1f, fraction));
		layout();
	}

	@Override
	public void update() {
		super.update();

		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive() && hero.sprite != null && hero.sprite.visible) {
			GangQiTalisman.GasShieldTracker shield = hero.buff(GangQiTalisman.GasShieldTracker.class);
			//已叠加到弹射物屏障时隐藏（屏障血条已含气体血量）
			boolean merged = hero.buff(ProjectileBarrierBuff.class) != null;
			//护符不在身上时不显示血条（护盾已挂起，仅为保留状态而记录）
			if (shield != null && shield.shieldHp() > 0 && shield.maxShieldHp() > 0
					&& !merged && GangQiTalisman.installed()) {
				CharSprite sprite = hero.sprite;
				width = sprite.width() * (4 / 6f);
				x = sprite.x + sprite.width() / 6f;
				y = sprite.y - 8; //略高于常规角色血条位置
				level(shield.shieldHp() / (float) shield.maxShieldHp());
				visible = true;
			} else {
				visible = false;
			}
		} else {
			visible = false;
		}
	}
}
