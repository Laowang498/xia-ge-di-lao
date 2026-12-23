/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰块精灵：16x16 静态冰块（全部动画共用第 0 帧，即"单帧静止"）。
 *
 * 说明：结构参照 DirtMoundSprite（16x16 单帧 idle）；但冰块受击会真正死亡并走
 * Char.die → CharSprite.die → play(die)（见 actors/Char.java:2440、sprites/CharSprite.java:469），
 * 若 die 动画为 null 会触发空指针，因此这里把 idle/run/attack/die 四个动画都补上，
 * 一律指向同一帧 0（冰块不动、不攻击，run/attack 实际不会被播放）。
 *
 * 需求 N3（2026-10-17）：冰壳半透明 + 能看到里面的物品。
 *  - 冰壳透明度由贴图自身 alpha 决定（assets/sprites/ice_block.png，已调至约 110~150）；
 *  - 内部物品图标用一个**不加入任何 Group 的子 ItemSprite**在 draw() 里手动先画，
 *    再画冰壳本体，从而"物品在冰壳之下、透过冰壳可见"（绘制顺序完全可控）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

public class IceBlockSprite extends MobSprite {

	/**
	 * 内部内容物图标（需求 N3；内容为空时为 null，即"不画"）。
	 *
	 * 关键机制（已核实 noosa 源码）：
	 *  - **不把子精灵加入任何 Group**：只在本精灵 draw() 中手动绘制一次，绘制顺序因而完全可控
	 *    （先内容、后冰壳）。若作为兄弟节点加入场景组，则会参与 GameScene.sortMobSprites() 的
	 *    "按 y+height 排序"（scenes/GameScene.java:1945-1968），同格情况下层级不确定；
	 *  - 手动绘制前必须给它相机：Gizmo.camera() 在 parent==null 时返回 null（SPD-classes noosa/Gizmo.java:63-71），
	 *    而 Image.draw() 会调用 script.camera(camera())（noosa/Image.java:176），null 会崩 → 这里显式赋 this.camera()；
	 *  - ItemSprite.update() 在 heap==null 时把 visible 恒设为 true（sprites/ItemSprite.java:337），
	 *    所以"内容为空"只能靠**不创建/不绘制**来实现，不能用 visible=false 隐藏。
	 */
	private ItemSprite contentSprite = null;

	public IceBlockSprite() {
		super();

		texture( Assets.Sprites.ICE_BLOCK );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, true );
		idle.frames( frames, 0 );

		//冰块不移动、不攻击：仍给出同帧动画，避免任何播放路径取到 null
		run = new Animation( 1, true );
		run.frames( frames, 0 );

		attack = new Animation( 1, false );
		attack.frames( frames, 0 );

		die = new Animation( 1, false );
		die.frames( frames, 0 );

		play( idle );
	}

	/**
	 * 由 CharSprite.link() 调用（sprites/CharSprite.java:159-165——**先**调本方法，再设置 this.ch，
	 * 所以这里只能用入参 ch）。同时它也会被 AttackIndicator 这类"只做预览"的地方调用（ui/AttackIndicator.java:154），
	 * 那种场景下 this.ch 始终为 null，下面 update()/draw() 都据此跳过内容物绘制，避免预览层画错位置。
	 */
	@Override
	public void linkVisuals( Char ch ) {
		disposeContentSprite();
		if (ch instanceof IceBlock) {
			Item content = ((IceBlock) ch).content();
			if (content != null) {
				contentSprite = new ItemSprite( content );
			}
		}
	}

	/** 释放子精灵的 GL 顶点缓冲（noosa/Image.java:192-196），避免泄漏。 */
	private void disposeContentSprite() {
		if (contentSprite != null) {
			contentSprite.destroy();
			contentSprite = null;
		}
	}

	@Override
	public void update() {
		super.update();
		if (contentSprite != null && ch != null && Dungeon.level != null) {
			contentSprite.update();
			contentSprite.place( ch.pos );   //冰块不动，位置恒定（与冰块同格）
		}
	}

	@Override
	public void draw() {
		if (contentSprite != null && ch != null && exists) {
			contentSprite.camera = camera();  //手动绘制必须先给相机（见字段注释）
			//透明度跟随冰壳：冰块被打破时会播 die + AlphaTweener 淡出（sprites/MobSprite.java:44-56），
			//内容物若不跟随，就会出现"冰壳已淡出、物品仍满不透明地悬在原地"的怪异画面。
			//直接继承 am/aa（noosa Visual 的透明度字段），可同时覆盖"淡出(am)"与"受击闪白(aa)"两种路径。
			contentSprite.am = am;
			contentSprite.aa = aa;
			contentSprite.draw();             //1) 先画内部物品（在冰壳之下）
		}
		super.draw();                         //2) 再画半透明冰壳本体（含其阴影）
	}

	/**
	 * 破裂式死亡（玩家需求 2026-10-17）：把原本"die 动画结束后 3 秒 AlphaTweener 淡出"改为
	 * **冰屑迸溅 + 立即不可见**。
	 *
	 * 依据：MobSprite.onComplete（sprites/MobSprite.java:43-56）在 `anim == die` 时挂
	 * `AlphaTweener(this, 0, FADE_TIME=3f)`——这就是玩家看到的"缓慢消失"。
	 * 这里在调用 super 之前先把 `am`（noosa Visual 的透明度）置 0，使淡出过程**不可见**（视觉上是瞬间破裂），
	 * 但**仍然照常走 super 的标准收尾路径**（3 秒后由该 Tweener 统一 killAndErase）——
	 * 避免自行 killAndErase 与后续的 sprite 释放发生重复释放风险。
	 */
	@Override
	public void onComplete( Animation anim ) {
		if (anim == die) {
			Emitter e = emitter();            //CharSprite.emitter()：取场景粒子发射器并定位到本精灵
			if (e != null) {
				e.burst( Speck.factory( Speck.BLUE_LIGHT ), 10 );   //冰屑（冷蓝光点）
				e.burst( Speck.factory( Speck.LIGHT ), 6 );          //碎冰反光（白光点）
			}
			am = 0f;                           //立即不可见 → "破裂"而非渐隐
		}
		super.onComplete( anim );
	}

	@Override
	public void kill() {
		disposeContentSprite();
		super.kill();
	}
	@Override
	public void destroy() {
		disposeContentSprite();
		super.destroy();
	}
}
