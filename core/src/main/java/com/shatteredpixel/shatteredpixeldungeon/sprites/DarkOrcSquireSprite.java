/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗兽人小骑士精灵：自定义 56x32 帧表（11 列 x 5 行），由 Tiny Fantasy 的 EliteGoblin 素材
 * 按"帧原点对齐 + 底对齐"重排而来（原表帧间距 64x32、美术只占左侧约 26px，且攻击帧的挥击拖影
 * 会越出帧边界，无法直接用 TextureFilm 切）。
 *
 * 帧号 = 行序 * 11 + 列序：
 *   0-5   = 待机 IDLE（源表第 1 排 6 帧）
 *   11-18 = 跑动 RUN（源表第 2 排 8 帧）
 *   22-32 = 攻击 ATTACK1（源表第 4 排 11 帧，常规单段攻击）
 *   33-41 = 攻击 ATTACK2（源表第 5 排 9 帧，每第 3 次攻击的双段攻击 / 吸取技能表现）
 *   44-51 = 死亡 DEATH（源表第 7 排 8 帧）
 *
 * 效果：
 * - 均伤 > 35 时常驻头顶红色战镰标记（照亡灵女王 UndeadQueenSprite 的战镰实现）
 * - 吸取成功时飘"攻击力↑"，延迟约 0.5 秒再飘"防御力↑"
 *   （延迟走 update() 计时，不新建 Emitter —— 避免过场/结算期间 GameScene.emitter() 返回 null 导致 NPE）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;

public class DarkOrcSquireSprite extends MobSprite {

	/** 每第 3 次攻击（双段）时由 Mob 在 doAttack 前置 true，用于切换第 5 排动画。 */
	public boolean useSecondAnim = false;

	//头顶红色战镰标记（均伤 > 35 时常驻）
	private ItemSprite scytheMark = null;
	private float markTime = 0f;

	//延迟飘字：delayTime > 0 时倒计时，到点后显示 delayedText
	private String delayedText = null;
	private float delayTime = 0f;

	//第 5 排（双段攻击 / 吸取表现）专用动画
	private Animation attack2;

	//attack2 是否由"攻击流程"触发：true 时动画播完需要走 onAttackComplete 收尾；
	//吸取技能只做表现，不触发攻击结算（否则会额外多打一次）
	private boolean attack2IsAttack = false;

	public DarkOrcSquireSprite() {
		super();

		texture( Assets.Sprites.DARK_ORC_SQUIRE );

		TextureFilm frames = new TextureFilm( texture, 56, 32 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5 );

		run = new Animation( 14, true );
		run.frames( frames, 11, 12, 13, 14, 15, 16, 17, 18 );

		attack = new Animation( 16, false );
		attack.frames( frames, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32 );

		attack2 = new Animation( 16, false );
		attack2.frames( frames, 33, 34, 35, 36, 37, 38, 39, 40, 41 );

		die = new Animation( 12, false );
		die.frames( frames, 44, 45, 46, 47, 48, 49, 50, 51 );

		//帧宽 56px（约 1.6 格）：缩小阴影宽度百分比，让脚下阴影维持约 20px（与常规怪一致）
		shadowWidth = 0.36f;

		play( idle );
	}

	//攻击动画：按 useSecondAnim 选择第 4 排（单段）或第 5 排（双段）
	@Override
	public synchronized void attack( int cell, Callback callback ) {
		animCallback = callback;
		turnTo( ch.pos, cell );
		if (useSecondAnim) {
			attack2IsAttack = true;
			play( attack2 );
		} else {
			attack2IsAttack = false;
			play( attack );
		}
	}

	/** 吸取技能表现：只播第 5 排动画，不走攻击收尾链（避免误触发 onAttackComplete → 额外一次普攻）。 */
	public void playDrain( int cell ) {
		attack2IsAttack = false;
		turnTo( ch.pos, cell );
		play( attack2 );
	}

	//attack2 与 attack 一样需要收尾：idle + 通知角色攻击完成（仅攻击流程触发时）
	@Override
	public void onComplete( Animation anim ) {
		if (anim == attack2) {
			idle();
			if (attack2IsAttack) {
				ch.onAttackComplete();
			}
		}
		super.onComplete( anim );
	}

	/** 头顶红色战镰标记：show=true 时常驻并上下略微漂浮；false 时清除。 */
	public void showScytheMark( boolean show ) {
		if (show) {
			if (scytheMark == null && parent != null) {
				scytheMark = new ItemSprite( ItemSpriteSheet.WAR_SCYTHE, null );
				scytheMark.hardlight( 0xFF5555 );
				parent.add( scytheMark );
				markTime = 0f;
			}
		} else if (scytheMark != null) {
			scytheMark.killAndErase();
			scytheMark = null;
		}
	}

	/** 延迟飘字：delay 秒后在自身位置显示 text（用 update 计时，不新建 Emitter）。 */
	public void showDelayedStatus( String text, float delay ) {
		delayedText = text;
		delayTime = delay;
	}

	@Override
	public void update() {
		super.update();

		//战镰标记：跟随精灵水平居中，并上下略微漂浮；可见性跟随精灵（脱离视野时不显示）
		if (scytheMark != null) {
			scytheMark.visible = visible;
			markTime += Game.elapsed;
			scytheMark.x = x + width() * 0.5f - 8f;
			scytheMark.y = y - 14f + (float)Math.sin( markTime * 4f ) * 1.5f;
		}

		//延迟飘字计时
		if (delayedText != null) {
			delayTime -= Game.elapsed;
			if (delayTime <= 0f) {
				String text = delayedText;
				delayedText = null;
				showStatus( CharSprite.POSITIVE, text );
			}
		}
	}

	@Override
	public void kill() {
		showScytheMark( false );
		delayedText = null;
		super.kill();
	}
}
