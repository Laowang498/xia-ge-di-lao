/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 破绽实时指示（自定义线性光条）：
 * - 一格宽的横向线性光条，贴在敌怪朝破绽的一侧（沿该侧横向延展、按破绽方向旋转）
 * - 相比旧版每回合一次的粒子爆发，本效果随敌怪精灵逐帧实时跟随并持续显示
 * - 带呼吸式明暗；仅当敌怪在英雄视野内时可见；目标死亡自动清理
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.watabou.noosa.Game;
import com.watabou.noosa.PseudoPixel;
import com.watabou.utils.PointF;

public class OpeningGlow extends PseudoPixel {

	//光条长度（约一格16px）与厚度
	private static final float BAR_LENGTH = 15f;
	private static final float BAR_THICKNESS = 2.5f;
	//相对敌怪中心、朝破绽方向的偏移距离（略向外，比旧版14更靠破绽侧）
	private static final float OFFSET = 17f;

	private final Char target;
	private final int direction;

	public OpeningGlow( Char target, int direction ) {
		super();
		this.target = target;
		this.direction = direction;

		//origin 0.5 使旋转/缩放以光条中心为轴
		origin.set( 0.5f );
		size( BAR_LENGTH, BAR_THICKNESS );
		//金色（与破绽图标染色一致）
		hardlight( 1f, 0.85f, 0.15f );
	}

	@Override
	public void update() {
		super.update();

		//目标已死亡或精灵缺失时自我清理
		if (target == null || !target.isAlive() || target.sprite == null){
			killAndErase();
			return;
		}

		//仅当敌怪对英雄可见时显示
		visible = target.sprite.visible
				&& Dungeon.level != null
				&& Dungeon.level.heroFOV[target.pos];
		if (!visible) return;

		//随精灵实时跟随：光条中心朝破绽方向偏移（origin 0.5 使中心落在 x+0.5/y+0.5）
		PointF c = target.sprite.center();
		int[] v = OpeningBuff.DIRV[direction];
		x = c.x + v[0] * OFFSET - 0.5f;
		y = c.y + v[1] * OFFSET - 0.5f;

		//光条沿敌怪该侧横向延展（垂直于破绽方向）：取方向向量的垂直向量求角
		angle = (float)(Math.atan2(v[0], -v[1]) / Math.PI * 180f);

		//呼吸式明暗
		alpha( 0.55f + 0.35f * (float)Math.sin(Game.timeTotal * 5f) );
	}
}
