/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·牧师方向B【暗影法球】影球图层（子挂载）。
 *
 * 玩家设定（2026-10-15）：暗影法球在英雄「上、左、右」三个方向悬浮，上限 3 颗。
 * 因此正好 3 个固定挂点：第 1 颗在上方，第 2 颗在左侧，第 3 颗在右侧；
 * 未生成的槽位不绘制。上下轻微浮动（正弦），体现「悬浮」。
 * 每个挂点附带一个黑色粒子发射器（ShadowParticle.UP），体现场景反馈。
 *
 * 绘制方式与 sprites.ElfWings 同款：作为宿主精灵的子图层，在 HeroSprite.draw() 中
 * 于 super.draw() 之前绘制（画在本体背后），不受 16px 帧位限制。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.Emitter;

class ShadowOrbLayer {

	/** 影球贴图单帧边长（素材 16x16，见 Assets.Sprites.SHADOW_ORB） */
	private static final int CELL = 16;

	/**
	 * 影球绘制缩放（玩家反馈体积过大）。
	 * ⚠ 必须先 originToCenter() 再 scale.set()：noosa Visual 的缩放是围绕 origin 做的
	 * （Visual.java:112-121 → (v - origin) * scale + origin），本图层按「中心点 = 挂点」
	 * 定位（p.x = 中心 - CELL/2），因此只有把 origin 设到贴图中心，缩小后中心才不偏移。
	 */
	private static final float ORB_SCALE = 0.65f;

	/** 环绕黑色粒子：发射间隔（秒） */
	private static final float MOTE_INTERVAL = 1.2f;

	/**
	 * 三个挂点（以宿主帧原点为基准，单位像素）：上 / 左 / 右。
	 * 本体 12px 居中占 x=2..13，故上方挂点取 x=8 居中；左右挂点外扩到帧外。
	 */
	private static final float[][] SLOTS = {
			{  8f, -11f },   // 上
			{ -2f,  -8f },   // 左
			{ 18f,  -8f },   // 右
	};

	/** 悬浮浮动幅度（像素）与频率 */
	private static final float BOB_AMP = 1.2f;
	private static final float BOB_FREQ = 2.4f;

	private final Image[] orbs;
	/**
	 * 每个挂点一个黑色粒子发射器。
	 * ⚠ 不能挂成宿主精灵的子成员：CharSprite 的继承链是 MovieClip → Image → Visual（不是 Group），
	 * 没有 add(Gizmo)；因此挂在宿主精灵的父容器（Group）上，坐标每帧随影球更新。
	 */
	private final Emitter[] motes;

	ShadowOrbLayer() {
		orbs = new Image[SLOTS.length];
		motes = new Emitter[SLOTS.length];
		for (int i = 0; i < orbs.length; i++) {
			orbs[i] = new Image( Assets.Sprites.SHADOW_ORB );
			orbs[i].originToCenter();
			orbs[i].scale.set( ORB_SCALE );
			orbs[i].visible = false;

			//autoKill=false：暂停（on=false）时不会因粒子自然死亡而自毁，之后还能复用
			motes[i] = new Emitter();
			motes[i].autoKill = false;
			motes[i].visible = false;
		}
	}

	/**
	 * 跟着宿主精灵摆位，按当前影球数量决定画出几颗（多余的置为不可见）。
	 *
	 * @return 本帧是否该画（数量为 0 时不画）
	 */
	boolean follow( CharSprite host ) {
		if (host == null || !host.visible) {
			return false;
		}
		if (!(host.ch instanceof Hero)) {
			return false;
		}
		int count = ClericStoneFuncs.orbCount( (Hero) host.ch );
		if (count <= 0) {
			for (Image p : orbs) {
				p.visible = false;
			}
			for (Emitter e : motes) {
				e.on = false;
				e.visible = false;
			}
			return false;
		}
		count = Math.min( count, SLOTS.length );

		boolean flip = host.flipHorizontal;
		int frameW = HeroSprite.ELF_FRAME_WIDTH;
		for (int i = 0; i < orbs.length; i++) {
			Image p = orbs[i];
			Emitter e = motes[i];
			p.visible = i < count;
			if (!p.visible) {
				e.on = false;
				e.visible = false;
				continue;
			}
			p.camera = host.camera();
			p.flipHorizontal = flip;
			float ox = flip ? frameW - 1 - SLOTS[i][0] : SLOTS[i][0];
			p.x = host.x + ox - CELL / 2f;
			p.y = host.y + SLOTS[i][1] - CELL / 2f
					+ (float) Math.sin( Game.timeTotal * BOB_FREQ + i * 2.1f ) * BOB_AMP;

			//黑粒子发射器跟随影球中心（挂在宿主父容器上，坐标相对父容器）
			if (host.parent != null) {
				if (e.parent != host.parent) {
					if (e.parent != null) {
						e.parent.remove( e );
					}
					host.parent.add( e );
				}
				e.x = p.x + CELL / 2f;
				e.y = p.y + CELL / 2f;
				e.visible = true;
				if (!e.on) {
					e.pour( ShadowParticle.UP, MOTE_INTERVAL );
				}
			}
		}
		return true;
	}

	void draw() {
		for (Image p : orbs) {
			if (p.visible) {
				p.draw();
			}
		}
	}
}
