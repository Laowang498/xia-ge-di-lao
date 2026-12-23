/*
 * 家园药水：火焰护盾合剂的效果 buff。
 *
 * 口径（2026-11-20 用户确认）：
 *  - 持续 10 回合；
 *  - 免疫火焰伤害与灼烧（Burning）；
 *  - 每回合对半径 1（方形）内敌人造成 1+[楼层×0.1] ~ 3+[楼层×0.3] 火焰伤害，并施加 3 回合灼烧；
 *  - 隐藏设定：每回合点燃半径内地面（炸弹、植物），草地烧成焦土。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.effects.FlameShieldFx;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class FlameShieldBuff extends Buff {

	public static final int DURATION = 10;
	private static final float BURN_DURATION = 3f;

	private static final HomePotionEffects.HomeFireSource FIRE =
			new HomePotionEffects.HomeFireSource();

	private int turns = DURATION;

	private transient FlameShieldFx fx;

	{
		type = buffType.POSITIVE;
		announced = true;
		immunities.add( Burning.class );
		immunities.add( Fire.class );
		immunities.add( HomePotionEffects.HomeFireSource.class );
	}

	public static FlameShieldBuff apply( Char ch ){
		return apply( ch, DURATION );
	}

	/** 女巫专精适配：火焰护盾持续回合由调用方传入（普通药剂保持 DURATION）。 */
	public static FlameShieldBuff apply( Char ch, int turns ){
		if (ch == null) return null;
		FlameShieldBuff b = Buff.affect( ch, FlameShieldBuff.class );
		if (b == null) return null;
		b.turns = Math.max( 1, turns );
		b.ensureFx();
		Buff.detach( ch, Burning.class );
		BuffIndicator.refreshHero();
		return b;
	}

	@Override
	public boolean attachTo( Char target ){
		if (super.attachTo( target )){
			Buff.detach( target, Burning.class );
			return true;
		}
		return false;
	}

	@Override
	public boolean act(){
		if (target == null || !target.isAlive()){
			detach();
			return true;
		}
		ensureFx();

		int depth = Math.max( 1, Dungeon.depth );
		int min = Math.max( 1, 1 + (int)Math.floor( depth * 0.1f ) );
		int max = Math.max( min, 3 + (int)Math.floor( depth * 0.3f ) );
		final int dmg = Random.NormalIntRange( min, max );

		HomePotionEffects.forEachEnemySquare( target.pos, 1, ch -> {
			ch.damage( dmg, FIRE );
			Buff.affect( ch, Burning.class ).reignite( ch, BURN_DURATION );
		} );

		burnGround();

		spend( TICK );
		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		return true;
	}

	/** 半径 1 内点燃地面物品，并把草地烧成焦土（隐藏设定）。 */
	private void burnGround(){
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = target.pos % w;
		int cy = target.pos / w;
		for (int y = cy - 1; y <= cy + 1; y++){
			for (int x = cx - 1; x <= cx + 1; x++){
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int cell = y * w + x;
				if (cell == target.pos) continue;
				Fire.burn( cell, false );
				int terrain = Dungeon.level.map[cell];
				if (terrain == Terrain.GRASS || terrain == Terrain.HIGH_GRASS
						|| terrain == Terrain.FURROWED_GRASS){
					Level.set( cell, Terrain.EMBERS );
					GameScene.updateMap( cell );
				}
			}
		}
		//自身格也烧草，但不点燃自己
		int selfTerrain = Dungeon.level.map[target.pos];
		if (selfTerrain == Terrain.GRASS || selfTerrain == Terrain.HIGH_GRASS
				|| selfTerrain == Terrain.FURROWED_GRASS){
			Level.set( target.pos, Terrain.EMBERS );
			GameScene.updateMap( target.pos );
		}
	}

	private void ensureFx(){
		if (fx == null && target != null && target.sprite != null){
			fx = FlameShieldFx.show( target );
		}
	}

	@Override
	public void fx( boolean on ){
		if (on){
			ensureFx();
		} else if (fx != null){
			fx.close();
			fx = null;
		}
	}

	@Override
	public void detach(){
		if (fx != null){
			fx.close();
			fx = null;
		}
		super.detach();
	}

	@Override
	public int icon(){
		return BuffIndicator.FIRE;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1.4f, 0.65f, 0.25f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, turns ) );
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
