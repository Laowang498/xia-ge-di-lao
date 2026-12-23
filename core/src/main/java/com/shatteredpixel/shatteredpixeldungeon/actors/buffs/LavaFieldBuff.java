/*
 * 家园药水：6×6 岩浆地块（LavaFieldBuff）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 以落点为中心 6×6，持续 20 回合；
 *  - 每回合对上方非飞行敌人造成 3+[楼层×0.25] 火焰伤害；
 *  - 25% 概率施加 4 回合灼烧。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.LavaFieldFx;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class LavaFieldBuff extends Buff {

	public static final int DURATION = 20;

	private static final HomePotionEffects.HomeFireSource FIRE =
			new HomePotionEffects.HomeFireSource();

	private int center = -1;
	private int turns = DURATION;

	private transient Level level;
	private transient LavaFieldFx fx;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Hero caster, int center ){
		if (caster == null || Dungeon.level == null || !Dungeon.level.insideMap( center )) return;
		LavaFieldBuff old = caster.buff( LavaFieldBuff.class );
		if (old != null) old.detach();

		LavaFieldBuff b = Buff.affect( caster, LavaFieldBuff.class );
		b.center = center;
		b.turns = DURATION;
		b.level = Dungeon.level;
		b.fx = LavaFieldFx.show( center );
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act(){
		if (Dungeon.level == null){
			detach();
			return true;
		}
		//读档时 Dungeon.level 在英雄恢复前被置空，此处首次 tick 采纳当前关卡，避免效果被误判为换层
		if (level == null){
			level = Dungeon.level;
		}
		if (Dungeon.level != level){
			detach();
			return true;
		}
		if (fx == null){
			fx = LavaFieldFx.show( center );
		}

		int dmg = Math.max( 1, 3 + (int)Math.floor( Dungeon.depth * 0.25f ) );
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w;
		int cy = center / w;

		for (int y = cy - 2; y <= cy + 3; y++){
			for (int x = cx - 2; x <= cx + 3; x++){
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int cell = y * w + x;
				if (!Dungeon.level.insideMap( cell )) continue;

				Char ch = Actor.findChar( cell );
				if (ch == null || !ch.isAlive()) continue;
				if (ch.alignment != Char.Alignment.ENEMY || ch.flying) continue;

				ch.damage( dmg, FIRE );
				if (Random.Float() < 0.25f){
					Burning burn = Buff.affect( ch, Burning.class );
					burn.reignite( ch, 4f );
				}
			}
		}

		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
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
		icon.hardlight( 1.4f, 0.6f, 0.3f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, turns ) );
	}

	private static final String CENTER = "center";
	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CENTER, center );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		center = bundle.getInt( CENTER );
		turns = bundle.getInt( TURNS );
		//level 为 transient：读档时 Dungeon.level 尚为 null，交给 act() 首次 tick 绑定
	}
}
