/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」精灵（30 层）。
 * 图集 sprites/cthulhu.png：12 列 × 8 行，单帧 112×80，使用 90 帧。
 * 帧序：idle 0–11、attack 12–14、fly 15–20、die 21–31、zap 32–35、
 * roar 36–46、cast 47–51、drawSword 52–54、
 * bloodCharge 55–59、bloodStrike 60–62、
 * slash3Charge 63–67、slash3Strike 68–72、
 * throwCharge 73–84（标记回合，播完停在末帧）、throwRelease 85–89（释放回合）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

public class CthulhuSprite extends MobSprite {

	/** 单帧尺寸（图集制作与 T0 产物一致）。 */
	public static final int FRAME_W = 112;
	public static final int FRAME_H = 80;

	/** 飞行姿态（T4 飞行砸击使用）。 */
	public Animation fly;
	/** 低血怒吼（我是不死的）。 */
	public Animation roar;
	/** 灵魂束缚 / 太过依赖施法。 */
	public Animation cast;
	/** 二阶段首次化剑拿剑。 */
	public Animation drawSword;
	/** 二阶段血色斩蓄力 / 发射。 */
	public Animation bloodCharge;
	public Animation bloodStrike;
	/** 三阶段化剑路径斩起手 / 斩击。 */
	public Animation slash3Charge;
	public Animation slash3Strike;
	/** 地球上投：标记回合 1–12 帧（播完停住）/ 释放回合后续帧。 */
	public Animation throwCharge;
	public Animation throwRelease;

	public CthulhuSprite() {
		super();

		//素材在帧底留了 4px 透明；原版 16px 精灵默认 raise=6px，
		//这里用 2px 让脚底落在与普通怪物相同的接地线上（6 = 4 + 2）。
		perspectiveRaise = 2 / 16f;

		texture( Assets.Sprites.CTHULHU );

		TextureFilm frames = new TextureFilm( texture, FRAME_W, FRAME_H );

		idle = new Animation( 10, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 );

		//原版 CharSprite 需要 run（移动时播放），复用同一套行走帧但节奏更快
		run = new Animation( 8, true );
		run.frames( frames, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 );

		attack = new Animation( 10, false );
		attack.frames( frames, 12, 13, 14 );

		fly = new Animation( 8, true );
		fly.frames( frames, 15, 16, 17, 18, 19, 20 );

		die = new Animation( 10, false );
		die.frames( frames, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31 );

		zap = new Animation( 8, false );
		zap.frames( frames, 32, 33, 34, 35 );

		roar = new Animation( 10, false );
		roar.frames( frames, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46 );

		cast = new Animation( 8, false );
		cast.frames( frames, 47, 48, 49, 50, 51 );

		drawSword = new Animation( 10, false );
		drawSword.frames( frames, 52, 53, 54 );

		bloodCharge = new Animation( 10, false );
		bloodCharge.frames( frames, 55, 56, 57, 58, 59 );

		bloodStrike = new Animation( 10, false );
		bloodStrike.frames( frames, 60, 61, 62 );

		slash3Charge = new Animation( 8, false );
		slash3Charge.frames( frames, 63, 64, 65, 66, 67 );

		slash3Strike = new Animation( 10, false );
		slash3Strike.frames( frames, 68, 69, 70, 71, 72 );

		//地球上投：标记回合播 1–12 帧后停在末帧；释放回合接着播 13–17 帧
		throwCharge = new Animation( 10, false );
		throwCharge.frames( frames, 73, 74, 75, 76, 77, 78, 79, 80, 81, 82, 83, 84 );

		throwRelease = new Animation( 10, false );
		throwRelease.frames( frames, 85, 86, 87, 88, 89 );

		play( idle );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//大体积单位不画地面阴影：112×80 的投影会溢出到相邻格
		renderShadow = false;
	}

	@Override
	public int blood() {
		return 0xFF35A05A;
	}

	// ---------------- 技能演出（T4） ----------------
	//CharSprite 的 attack/zap 是 protected，Cthulhu（非 CharSprite 子类）不能直接访问，
	//因此这里开三个语义化入口。

	/** 普攻 / 砸击。 */
	public void playAttackAnim() {
		play( attack );
	}

	/** 飞空姿态（可循环，直到再次切换）。 */
	public void playFlyAnim() {
		play( fly );
	}

	/** 施法（吸血 / 拉扯 / 落地冲击）。 */
	public void playZapAnim() {
		play( zap );
	}

	/** 低血怒吼（我是不死的）。 */
	public void playRoarAnim() {
		play( roar );
	}

	/** 灵魂束缚 / 太过依赖施法。 */
	public void playCastAnim() {
		play( cast );
	}

	/** 二阶段首次化剑拿剑。 */
	public void playDrawSwordAnim() {
		play( drawSword );
	}

	/** 二阶段血色斩蓄力。 */
	public void playBloodChargeAnim() {
		play( bloodCharge );
	}

	/** 二阶段血色斩斩击。 */
	public void playBloodStrikeAnim() {
		play( bloodStrike );
	}

	/** 三阶段化剑路径斩起手。 */
	public void playSlash3ChargeAnim() {
		play( slash3Charge );
	}

	/** 三阶段化剑路径斩斩击。 */
	public void playSlash3StrikeAnim() {
		play( slash3Strike );
	}

	/** 地球上投·标记回合：播完 1–12 帧后停在末帧等释放。 */
	public void playThrowChargeAnim() {
		play( throwCharge );
	}

	/** 地球上投·释放回合：接续播放 13–17 帧，结束后回 idle。 */
	public void playThrowReleaseAnim() {
		play( throwRelease );
	}

	@Override
	public synchronized void onComplete( com.watabou.noosa.MovieClip.Animation anim ) {
		//标记回合要停在末帧（不能回 idle），只有释放动画结束才收招
		if (anim == throwRelease) {
			idle();
			return;
		}
		super.onComplete( anim );
	}

	// ---------------- 头顶威胁标记（红色镰刀 / 红色骷髅头） ----------------

	/** 0 = 无；1 = 红色镰刀；2 = 红色骷髅头（骷髅覆盖镰刀）。 */
	private int threatLevel = 0;
	private Image scytheMark;
	private Image skullMark;

	public void showThreatMark( int level ) {
		threatLevel = Math.max( 0, level );
	}

	private void syncMarks() {
		if (parent == null) {
			return;
		}
		boolean skull = threatLevel >= 2;
		boolean scythe = threatLevel == 1;

		if (scythe && scytheMark == null) {
			scytheMark = new ItemSprite( ItemSpriteSheet.WAR_SCYTHE, null );
			scytheMark.hardlight( 0xFF5555 );
			parent.add( scytheMark );
		} else if (!scythe && scytheMark != null) {
			scytheMark.killAndErase();
			scytheMark = null;
		}

		if (skull && skullMark == null) {
			skullMark = new Image( "interfaces/cthulhu_skull_mark.png" );
			skullMark.hardlight( 0xFF5555 );
			parent.add( skullMark );
		} else if (!skull && skullMark != null) {
			skullMark.killAndErase();
			skullMark = null;
		}
	}

	@Override
	public void update() {
		super.update();
		syncMarks();

		float top = y - 18f + (float)Math.sin( Game.timeTotal * 4f ) * 1.5f;
		float centerX = x + width() / 2f - 8f;
		if (scytheMark != null) {
			scytheMark.x = centerX;
			scytheMark.y = top;
		}
		if (skullMark != null) {
			skullMark.x = centerX;
			skullMark.y = top - 2f;
		}
	}
}
