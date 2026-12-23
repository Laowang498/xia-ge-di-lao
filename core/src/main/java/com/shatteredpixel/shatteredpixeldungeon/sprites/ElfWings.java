/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·翅膀图层（子挂载）
 *
 * 翅膀原先烤在本体图集的每一帧像素里（方案 A，帧宽 16px），三个毛病：
 *   ① 侧身帧左右各一块翼 —— 前面那只明显穿帮；
 *   ② 每帧翼姿势一样，不会扇动；
 *   ③ 互动/漂浮帧的翼只有 3px 宽、贴着头皮，很生硬。
 * 现在翼从图集里全部拆出来做成独立图层，绕翼根按时间循环扇动；本体换帧时翼位置不动。
 * 由 HeroSprite / MirrorSprite 在自己的 draw() 里、调用 super.draw() 之前绘制 —— 所以画出来在本体背后。
 * 子挂载不受 16px 帧位限制，翼可以自由画到帧外（游戏里不会裁）。
 *
 * 翼形 / 角度 / 挂点全部照抄参考 `_图标审核/元素精灵/scripts/../_wing_preview6.py`
 * 以及它生成的 `图片/精灵修正版/_预览_方案2修正扇动.gif`；侧身合成与该 GIF 逐像素一致。
 *
 * 坐标系以宿主精灵帧原点 (0,0) 为准：本体 12px 居中占 x=2..13。
 * 素材 sprites/elf_wings.png：3 行 × 10 帧扇动 flipbook，单帧 19x19、翼根在单帧内 (9,9)。
 */
package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

class ElfWings {

	/** 翼图层单帧边长；翼根在正中（19 是奇数，水平镜像 x -> 18-x 后翼根原地不动） */
	private static final int CELL = 19, ROOT = 9;
	/** 每行扇动帧数（素材共 10 个角度） */
	private static final int FRAMES = 10;

	/** 翼素材的三行（与 gen_elf_wing_corrected.py 的 ROW_* 一一对应） */
	private static final int ROW_FAR = 0, ROW_NEAR = 1, ROW_NEAR_MIRROR = 2;

	/** 扇动速度（帧/秒）：参考 GIF 是 10 帧 @70ms */
	private static final float FLAP_FPS = 14f;
	/** 死亡收翼淡出速度（每秒衰减比例） */
	private static final float FADE_SPEED = 3f;

	private static TextureFilm film;

	/** 侧身：远翅 + 近翅两片叠着。每项 = {帧内翼根 x, y, 素材行} */
	private static final int[][] SIDE = { {1, 7, ROW_FAR}, {4, 8, ROW_NEAR} };
	/** 正面（互动 16/17、漂浮 18）：左右各一片，右翼走镜像行 */
	private static final int[][] FRONT = { {2, 6, ROW_NEAR}, {13, 6, ROW_NEAR_MIRROR} };

	// 28px base skins are drawn on a 16×16 world footprint; anchors here are in world pixels.
	private static final int[][] BASIC_SIDE = { {2, 8, ROW_FAR}, {5, 9, ROW_NEAR} };
	private static final int[][] BASIC_FRONT = { {3, 8, ROW_NEAR}, {12, 8, ROW_NEAR_MIRROR} };

	static ElfWings basicSide() { return new ElfWings( BASIC_SIDE ); }
	static ElfWings basicFront() { return new ElfWings( BASIC_FRONT ); }

	private final int[][] spec;
	private final Image[] parts;
	private float fade = 1f;

	private ElfWings( int[][] spec ) {
		this.spec = spec;
		parts = new Image[spec.length];
		for (int i = 0; i < spec.length; i++) {
			parts[i] = new Image( Assets.Sprites.ELF_WINGS );
		}
		if (film == null) {
			film = new TextureFilm( parts[0].texture, CELL, CELL );
		}
	}

	/** 侧身那一套（远翅 + 近翅） */
	static ElfWings side() {
		return new ElfWings( SIDE );
	}

	/** 面朝屏幕那一套（左右各一片） */
	static ElfWings front() {
		return new ElfWings( FRONT );
	}

	/**
	 * 跟着宿主精灵摆位、并按时间选当前扇动帧（本体换帧时翼位置不动）。
	 *
	 * @return 本帧是否该画。宿主体死亡时翼收拢淡出，收完返回 false。
	 */
	boolean follow( CharSprite host ) {
		if (host == null || !host.visible) {
			return false;
		}

		if (host.ch != null && !host.ch.isAlive()) {
			// 死亡：本体倒地动画自带位移，翼不跟（会穿帮），直接淡出
			fade = Math.max( 0f, fade - Game.elapsed * FADE_SPEED );
			if (fade <= 0f) {
				return false;
			}
		} else {
			// 复活/换层回来时复位
			fade = 1f;
		}

		int flap = (int)(Game.timeTotal * FLAP_FPS) % FRAMES;
		// 朝左时 CharSprite.turnTo() 会把宿主 Image.flipHorizontal 置 true，那只镜像贴图坐标，不影响子图层。
		// 翼得自己跟：贴图跟着镜像，帧内挂点按帧宽对称翻（16px 帧即 x -> 15-x）。
		// 素材单帧 19x19、翼根正好在正中 (9,9)，镜像 x -> 18-x 后翼根原地不动，所以直接翻贴图就对齐了。
		// 远/近翅的绘制顺序不用动：翻过来后远翅仍在左侧靠后、近翅在右侧盖在上面。
		boolean flip = host.flipHorizontal;
		int frameW = HeroSprite.ELF_FRAME_WIDTH;
		for (int i = 0; i < parts.length; i++) {
			Image p = parts[i];
			// 翼根落在本体帧的 (spec[0], spec[1])：图层左上角 = 本体 + 翼根 - 单帧内的翼根
			p.camera = host.camera();
			p.flipHorizontal = flip;
			p.x = host.x + (flip ? frameW - 1 - spec[i][0] : spec[i][0]) - ROOT;
			p.y = host.y + spec[i][1] - ROOT;
			p.alpha( fade );
			p.frame( film.get( spec[i][2] * FRAMES + flap ) );
		}

		return true;
	}

	void draw() {
		for (Image p : parts) {
			p.draw();
		}
	}
}
