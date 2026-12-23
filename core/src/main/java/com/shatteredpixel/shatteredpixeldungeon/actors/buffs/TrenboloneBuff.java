/*
 * 群勃龙药剂：先强化肌肉，随后持续流逝力量。
 *
 * 每次饮用 +3 永久基础力量，层数累加；
 * 最后一次饮用后的 550 回合为增益期，之后每 300 回合按层数扣减力量，最低到 10。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class TrenboloneBuff extends Buff {

	public static final int GRACE_TURNS = 550;
	public static final int DECAY_INTERVAL = 300;
	public static final int MIN_STR = 10;

	private int stacks = 0;
	private int grace = GRACE_TURNS;
	private int decay = DECAY_INTERVAL;

	{
		type = buffType.NEUTRAL;
		announced = true;
		//死亡复活不清除，避免用死亡逃避力量衰减
		revivePersists = true;
	}

	public int stacks(){
		return stacks;
	}

	/** 每次饮用：层数 +1，550 增益期与 300 衰减计时全部重置。 */
	public void addStack(){
		stacks++;
		grace = GRACE_TURNS;
		decay = DECAY_INTERVAL;
	}

	@Override
	public boolean act(){
		if (!(target instanceof Hero) || !target.isAlive()){
			detach();
			return true;
		}
		Hero hero = (Hero) target;

		if (grace > 0){
			grace--;
			if (grace == 0){
				GLog.w( Messages.get( this, "fade" ) );
			}
		} else {
			decay--;
			if (decay <= 0){
				decay = DECAY_INTERVAL;
				int lose = Math.min( stacks, Math.max( 0, hero.STR - MIN_STR ) );
				if (lose > 0){
					hero.STR -= lose;
					if (hero.sprite != null){
						hero.sprite.showStatusWithIcon( CharSprite.NEGATIVE,
								Integer.toString( lose ), FloatingText.STRENGTH );
					}
					GLog.n( Messages.get( this, "decay", lose ) );
				}
				if (hero.STR <= MIN_STR){
					GLog.i( Messages.get( this, "end" ) );
					detach();
					return true;
				}
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.UPGRADE;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.45f, 0.35f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, stacks ) );
	}

	@Override
	public String desc(){
		int remainGrace = Math.max( 0, grace );
		int remainDecay = Math.max( 0, decay );
		return Messages.get( this, "desc", stacks, remainGrace, remainDecay );
	}

	private static final String STACKS = "stacks";
	private static final String GRACE = "grace";
	private static final String DECAY = "decay";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
		bundle.put( GRACE, grace );
		bundle.put( DECAY, decay );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
		grace = bundle.contains( GRACE ) ? bundle.getInt( GRACE ) : GRACE_TURNS;
		decay = bundle.contains( DECAY ) ? bundle.getInt( DECAY ) : DECAY_INTERVAL;
	}
}
