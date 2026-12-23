/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木偶头顶伤害数字：常驻跟随显示。
 * - 上方大号白色数字＝木偶累计受到的总伤害；
 * - 下方较小数字＝最近一个回合受到的伤害；
 * - 连续 6 回合未受伤后渐隐消失，再次受伤立即重新显示并继续累加。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

public class PuppetDamageIndicator extends Component {

	/** 渐隐速度（每秒透明度变化量）。 */
	private static final float FADE_SPEED = 1.5f;

	private final WoodenPuppet target;

	private RenderedTextBlock big;
	private RenderedTextBlock small;

	private int shownTotal = -1;
	private int shownTurn = -1;
	private float alphaVal = 1f;

	public PuppetDamageIndicator( WoodenPuppet target ) {
		super();
		this.target = target;
		GameScene.add( this );
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		big = PixelScene.renderTextBlock( "0", 12 );
		big.hardlight( 0xFFFFFF );
		big.setHightlighting( false );
		add( big );

		small = PixelScene.renderTextBlock( "0", 7 );
		small.hardlight( 0xFFFFFF );
		small.setHightlighting( false );
		add( small );
	}

	@Override
	public void update() {
		super.update();

		if (target == null || !target.isAlive() || target.sprite == null
				|| Dungeon.level == null || !target.sprite.visible) {
			visible = false;
			return;
		}
		visible = true;

		//内容更新
		if (target.totalDamage != shownTotal) {
			shownTotal = target.totalDamage;
			big.text( Integer.toString( shownTotal ) );
		}
		if (target.lastTurnDamage != shownTurn) {
			shownTurn = target.lastTurnDamage;
			small.text( Integer.toString( shownTurn ) );
		}

		//位置：头顶 1 格，大数字在上、小数字在其正下方
		float cx = target.sprite.x + target.sprite.width() / 2f;
		float headY = target.sprite.y - DungeonTilemap.SIZE;

		float bigX = PixelScene.align( cx - big.width() / 2f );
		float bigY = PixelScene.align( headY - big.height() );
		big.setPos( bigX, bigY );

		float smallX = PixelScene.align( cx - small.width() / 2f );
		float smallY = PixelScene.align( bigY + big.height() );
		small.setPos( smallX, smallY );

		//渐隐：连续未受伤达到阈值后淡出；受伤后立即恢复
		if (target.turnsSinceDamage >= WoodenPuppet.FADE_TURNS) {
			alphaVal -= Game.elapsed * FADE_SPEED;
			if (alphaVal <= 0f) {
				alphaVal = 0f;
				visible = false;
			}
		} else {
			alphaVal = 1f;
		}
		big.alpha( alphaVal );
		small.alpha( alphaVal );
	}
}