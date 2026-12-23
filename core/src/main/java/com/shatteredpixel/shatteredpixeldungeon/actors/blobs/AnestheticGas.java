/*
 * 家园药水：麻醉气体。
 *
 * 扩散行为与麻痹气体一致；对没有困倦/麻痹效果的单位施加困倦，困倦结束后进入麻醉。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnestheticDrowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionEffects;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class AnestheticGas extends Blob {

	public static final int DURATION = 6;

	private int life = 0;
	//女巫专精适配：投掷者药水倍率，作用于气体施加的困倦/麻醉时长
	private float durationMult = 1f;

	{
		//与麻痹气体一致：在怪物行动之后再结算
		actPriority = MOB_PRIO - 1;
	}

	public void setDurationMult( float mult ){
		durationMult = Math.max( 1f, mult );
	}

	@Override
	public void markPotionSourced(){
		super.markPotionSourced();
		life = DURATION;
	}

	@Override
	public boolean act(){
		if (volume > 0 && life > 0){
			life--;
			if (life <= 0){
				fullyClear();
				return true;
			}
		}
		return super.act();
	}

	@Override
	protected void evolve(){
		super.evolve();

		Char ch;
		int cell;

		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j * Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar( cell )) != null){
					if (potionSourced() && com.shatteredpixel.shatteredpixeldungeon.PokemonMode.potionWard( ch )) continue;
					if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchGasWard.blocks( ch )) continue;
					if (ch.buff( AnestheticDrowsy.class ) != null
							|| ch.buff( Anesthesia.class ) != null
							|| ch.buff( Paralysis.class ) != null
							|| ch.buff( Drowsy.class ) != null){
						continue;
					}
					if (!ch.isImmune( this.getClass() )){
						AnestheticDrowsy.apply( ch,
								HomePotionEffects.bossHalf( ch, AnestheticDrowsy.DURATION * durationMult ),
								HomePotionEffects.bossHalf( ch, AnestheticDrowsy.ANESTHESIA_DURATION * durationMult ) );
					}
				}
			}
		}
	}

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "life", life );
		bundle.put( "duration_mult", durationMult );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
		super.restoreFromBundle( bundle );
		life = bundle.contains( "life" ) ? bundle.getInt( "life" ) : (volume > 0 ? DURATION : 0);
		if (volume > 0 && life <= 0) life = DURATION;
		durationMult = bundle.contains( "duration_mult" ) ? bundle.getFloat( "duration_mult" ) : 1f;
	}

	@Override
	public void use( BlobEmitter emitter ){
		super.use( emitter );
		emitter.pour( Speck.factory( Speck.PARALYSIS ), 0.4f );
	}

	@Override
	public String tileDesc(){
		return Messages.get( this, "desc" );
	}
}
