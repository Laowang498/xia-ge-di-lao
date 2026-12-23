/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyLance;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Bolas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Javelin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Kunai;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Trident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.HashMap;

public class MissileSprite extends ItemSprite implements Tweener.Listener {

	private static final float SPEED	= 240f;
	
	private Callback callback;

	//发光粒子拖尾（木灵弹道）
	public boolean trail = false;

	//火焰粒子拖尾（神王之剑·火刃弹道）
	public boolean blazeTrail = false;

	//女猎手传说皮肤：左轮子弹（横向 sprite 按航向旋转 + 长尾痕）
	private boolean revolverBullet = false;
	private boolean revolverRed = false;
	private Image revolverTracer;
	private static TextureFilm revolverTrailFilm;
	
	public void reset( int from, int to, Item item, Callback listener ) {
		reset(Dungeon.level.solid[from] ? DungeonTilemap.raisedTileCenterToWorld(from) : DungeonTilemap.raisedTileCenterToWorld(from),
				Dungeon.level.solid[to] ? DungeonTilemap.raisedTileCenterToWorld(to) : DungeonTilemap.raisedTileCenterToWorld(to),
				item, listener);
	}

	public void reset( Visual from, int to, Item item, Callback listener ) {
		reset(from.center(),
				Dungeon.level.solid[to] ? DungeonTilemap.raisedTileCenterToWorld(to) : DungeonTilemap.raisedTileCenterToWorld(to),
				item, listener );
	}

	public void reset( int from, Visual to, Item item, Callback listener ) {
		reset(Dungeon.level.solid[from] ? DungeonTilemap.raisedTileCenterToWorld(from) : DungeonTilemap.raisedTileCenterToWorld(from),
				to.center(),
				item, listener );
	}

	public void reset( Visual from, Visual to, Item item, Callback listener ) {
		reset(from.center(), to.center(), item, listener );
	}

	public void reset( PointF from, PointF to, Item item, Callback listener) {
		reset(from, to, item, listener, 1f);
	}

	/** 仅元素之石主动投掷调用。仍由唯一的原补间负责落点和回调，不在对象池里保留倍率。 */
	public void resetElementalStone(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero,
	                                int to, ElementalStone stone, Callback listener) {
		float rate = ElfSuccubusFx.enabled(hero) ? ElfSuccubusFx.visualRate() : 1f;
		reset(hero.sprite.center(), DungeonTilemap.raisedTileCenterToWorld(to), stone, listener, rate);
	}

	private void reset(PointF from, PointF to, Item item, Callback listener, float rate) {
		clearRevolverTracer();
		revive();

		if (item == null)   view(0, null);
		else                view( item );

		setup( from, to, item, listener, rate );
	}
	
	private static final int DEFAULT_ANGULAR_SPEED = 720;
	
	private static final HashMap<Class<?extends Item>, Integer> ANGULAR_SPEEDS = new HashMap<>();
	static {
		ANGULAR_SPEEDS.put(Dart.class,          0);
		ANGULAR_SPEEDS.put(ThrowingKnife.class, 0);
		ANGULAR_SPEEDS.put(ThrowingSpike.class, 0);
		ANGULAR_SPEEDS.put(FishingSpear.class,  0);
		ANGULAR_SPEEDS.put(ThrowingSpear.class, 0);
		ANGULAR_SPEEDS.put(Kunai.class,         0);
		ANGULAR_SPEEDS.put(Javelin.class,       0);
		ANGULAR_SPEEDS.put(Trident.class,       0);
		
		ANGULAR_SPEEDS.put(SpiritBow.SpiritArrow.class,       0);
		ANGULAR_SPEEDS.put(ScorpioSprite.ScorpioShot.class,   0);
		ANGULAR_SPEEDS.put(HolyLance.HolyLanceVFX.class,      0);
		
		//720 is default

		ANGULAR_SPEEDS.put(GnollGeomancer.Boulder.class,   90);
		
		ANGULAR_SPEEDS.put(HeavyBoomerang.class,1440);
		ANGULAR_SPEEDS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn.class,1440);
		ANGULAR_SPEEDS.put(Bolas.class,         1440);
		
		ANGULAR_SPEEDS.put(Shuriken.class,                  2160);
		ANGULAR_SPEEDS.put(TenguSprite.TenguShuriken.class, 2160);
		//宗门神器飞镖弹道：天狗手里剑样式高速旋转
			ANGULAR_SPEEDS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.DartProjectile.class, 2160);
			//神王之剑·火刃弹道：火焰弧刃不旋转
			ANGULAR_SPEEDS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword.FireBladeVFX.class, 0);
			//围攻友军·精灵弓箭手的箭矢：是"射出"而非"投掷"，直飞并朝向目标、不旋转
			ANGULAR_SPEEDS.put(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SiegeAllyMob.SiegeArrow.class, 0);
		}

	//TODO it might be nice to have a source and destination angle, to improve thrown weapon visuals
	private void setup( PointF from, PointF to, Item item, Callback listener, float rate ){

		originToCenter();

		//木灵弹道开启发光粒子拖尾
		trail = item instanceof WoodSpirit;

		//女猎手传说皮肤：灵能弓箭矢改为左轮子弹（横向 sprite，按航向旋转）
		revolverBullet = item instanceof SpiritBow.SpiritArrow
				&& Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.HUNTRESS
				&& HeroSkin.huntressLegendEquipped();
		revolverRed = revolverBullet && ((SpiritBow.SpiritArrow) item).artistFourth;

		//adjust points so they work with the center of the missile sprite, not the corner
		from.x -= width()/2;
		to.x -= width()/2;
		from.y -= height()/2;
		to.y -= height()/2;

		this.callback = listener;

		point( from );

		PointF d = PointF.diff( to, from );
		speed.set(d).normalize().scale(SPEED);
		
		angularSpeed = DEFAULT_ANGULAR_SPEED;
		for (Class<?extends Item> cls : ANGULAR_SPEEDS.keySet()){
			if (cls.isAssignableFrom(item.getClass())){
				angularSpeed = ANGULAR_SPEEDS.get(cls);
				break;
			}
		}
		
		if (revolverBullet){
			//子弹贴图横向朝右：直接按航向旋转，不做箭矢的 45° 补偿与翻转
			angle = (float)Math.toDegrees( Math.atan2( d.y, d.x ) );
			flipHorizontal = false;
			updateFrame();
		} else {
			angle = 135 - (float)(Math.atan2( d.x, d.y ) / 3.1415926 * 180);

			if (d.x >= 0){
				flipHorizontal = false;
				updateFrame();

			} else {
				angularSpeed = -angularSpeed;
				angle += 90;
				flipHorizontal = true;
				updateFrame();
			}
		}

		if (item instanceof GnollGeomancer.Boulder){
			angle = 0;
			flipHorizontal = false;
			updateFrame();
		}
		
		float speed = SPEED;
		// A one-tile throw would otherwise take only ~67 ms.
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart) {
			speed = Math.min(speed, Math.max(1f, d.length() / 0.13f));
			this.speed.scale(speed / SPEED);
		}
		if (item instanceof Dart
				&& (Dungeon.hero.belongings.weapon() instanceof Crossbow
				|| Dungeon.hero.belongings.secondWep() instanceof Crossbow)){
			speed *= 3f;
			
		} else if (item instanceof SpiritBow.SpiritArrow
				|| item instanceof ScorpioSprite.ScorpioShot
				|| item instanceof TenguSprite.TenguShuriken){
			speed *= 1.5f;
		}
		
		if (rate != 1f) {
			speed *= rate;
			this.speed.scale(rate);
			angularSpeed *= rate;
		}
		PosTweener tweener = new PosTweener( this, to, d.length() / speed );
		tweener.listener = this;
		parent.add( tweener );

		if (revolverBullet && parent != null){
			if (revolverTrailFilm == null){
				revolverTrailFilm = new TextureFilm(Assets.Effects.REVOLVER_TRAIL, 80, 5);
			}
			revolverTracer = new Image(Assets.Effects.REVOLVER_TRAIL);
			revolverTracer.frame(revolverTrailFilm.get(revolverRed ? 1 : 0));
			revolverTracer.origin.set(revolverTracer.width(), revolverTracer.height()/2f);
			parent.add(revolverTracer);
			updateRevolverTracer();
		}
	}

	@Override
	public void update() {
		super.update();

		updateRevolverTracer();

		//发光粒子拖尾：飞行过程中在当前位置撒发光黄粒子
		if (trail && parent != null && Random.Float() < 0.7f){
			Emitter emitter = GameScene.emitter();
			emitter.pos(x + width()/2, y + height()/2);
			emitter.burst(blazeTrail
					? com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle.FACTORY
					: MagicMissile.WhiteParticle.YELLOW, 1);
		}
	}

	@Override
	public void onComplete( Tweener tweener ) {
		clearRevolverTracer();
		kill();
		if (callback != null) {
			callback.call();
		}
	}

	@Override
	public void kill() {
		clearRevolverTracer();
		super.kill();
	}

	/** 尾痕右端贴在弹头后方，随弹道旋转；只在左轮子弹时存在 */
	private void updateRevolverTracer(){
		if (revolverTracer == null){
			return;
		}
		float cx = x + width()/2f;
		float cy = y + height()/2f;
		//沿弹道方向把尾痕头部放在弹头后方 4px（不能只减 world x，斜射会偏）
		float rad = (float)Math.toRadians( angle );
		float hx = cx - (float)Math.cos( rad ) * 4f;
		float hy = cy - (float)Math.sin( rad ) * 4f;
		revolverTracer.x = hx - revolverTracer.width();
		revolverTracer.y = hy - revolverTracer.height()/2f;
		revolverTracer.angle = angle;
	}

	private void clearRevolverTracer(){
		if (revolverTracer != null){
			revolverTracer.killAndErase();
			revolverTracer = null;
		}
	}
}
