/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士【暗影步】传送过场演出（约 0.4~0.8s）：
 *   1) 角色化作黑色粒子消失（原地爆发黑粒 + 角色淡出）
 *   2) 视角平滑挪动到传送落点（相机脱离跟随，panTo 落点）
 *   3) 黑暗粒子从上方降临到地块
 *   4) 角色显型 + 视角恢复（重新跟随英雄），操作恢复
 * 过场期间 blocking() 为真，用于拦截玩家操作（见 GameScene.interfaceBlockingHero）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.PointF;

public class ShadowStepEffect extends Visual {

	private static ShadowStepEffect active;

	//黑暗粒子降临时刻
	private static final float SPAWN_TIME  = 0.18f;
	//角色显型（视角恢复）时刻
	private static final float APPEAR_TIME = 0.44f;
	//整段结束时刻
	private static final float END_TIME    = 0.72f;

	private final Hero hero;
	private final int from;
	private final int to;

	private float elapsed;
	private boolean spawned;
	private boolean littleSkullFx;
	private boolean appeared;

	private ShadowStepEffect( Hero hero, int from, int to ){
		super( 0, 0, 0, 0 );
		this.hero = hero;
		this.from = from;
		this.to = to;
	}

	/** 过场进行中（用于拦截玩家操作）。 */
	public static boolean blocking(){
		return active != null && active.exists && active.alive;
	}

	/**
	 * 播放暗影步传送过场。
	 * @return true 已接管过场；false 当前不在游戏场景（调用方需走瞬时传送兜底）。
	 */
	public static boolean start( Hero hero, int from, int to ){
		if (hero == null || hero.sprite == null) return false;
		if (!(Game.scene() instanceof GameScene) || Camera.main == null) return false;
		if (blocking()) return false;

		ShadowStepEffect effect = new ShadowStepEffect( hero, from, to );
		active = effect;
		GameScene.effect( effect );
		effect.begin();
		return true;
	}

	//纯逻辑控制器，无绘制内容（粒子由 CellEmitter / 精灵 emitter 负责）
	@Override
	public void draw() {
	}

	private void begin(){
		//1、音效 + 角色化作黑色粒子消失
		Sample.INSTANCE.play( Assets.Sounds.SHADOW_STEP );
		littleSkullFx = LittleSkullFx.enabled(hero);
		if (littleSkullFx) LittleSkullFx.teleport(hero, from, to);
		else {
			hero.sprite.emitter().burst( ShadowParticle.CURSE, 8 );
			CellEmitter.center( from ).burst( ShadowParticle.CURSE, 8 );
		}
		hero.sprite.alpha( 0f );

		//2、逻辑传送（不消耗回合由调用方保证）
		hero.pos = to;
		Dungeon.level.occupyCell( hero );
		Dungeon.observe();
		GameScene.updateFog();
		hero.sprite.place( hero.pos );

		//3、视角挪动到落点（place() 会先 panFollow，这里改回手动平移）
		PointF p = DungeonTilemap.tileCenterToWorld( to );
		Camera.main.panTo( p, 5f );
	}

	@Override
	public void update(){
		if (!exists || !alive) return;

		elapsed += Game.elapsed;

		//黑暗粒子从上方降临到地块
		if (!spawned && elapsed >= SPAWN_TIME){
			spawned = true;
			if (!littleSkullFx) {
				CellEmitter.center( to ).burst( ShadowParticle.FALL, 6 );
				CellEmitter.center( to ).start( ShadowParticle.FALL, 0.035f, 10 );
			}
		}

		//角色显型 + 视角恢复（重新跟随英雄）
		if (!appeared && elapsed >= APPEAR_TIME){
			appeared = true;
			hero.sprite.alpha( 0f );
			if (hero.sprite.parent != null){
				hero.sprite.parent.add( new AlphaTweener( hero.sprite, visibleAlpha(), 0.16f ) );
			} else {
				hero.sprite.alpha( visibleAlpha() );
			}
			if (!littleSkullFx) hero.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
			Camera.main.panFollow( hero.sprite, 5f );
		}

		if (elapsed >= END_TIME){
			finish();
		}
	}

	//显型后的目标透明度（虚化状态下保持半透明）
	private float visibleAlpha(){
		return hero != null && hero.invisible == 0 ? 1f : 0.4f;
	}

	private void finish(){
		if (hero != null && hero.sprite != null){
			hero.sprite.alpha( visibleAlpha() );
		}
		if (active == this) active = null;
		killAndErase();
	}

	@Override
	public synchronized void destroy(){
		//兜底：任何情况下都不让英雄保持隐形
		if (hero != null && hero.sprite != null){
			hero.sprite.alpha( hero.invisible == 0 ? 1f : 0.4f );
		}
		if (active == this) active = null;
		super.destroy();
	}
}