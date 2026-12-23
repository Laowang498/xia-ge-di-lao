/*
 * 宝可梦模式·冰霜场（冰霜史莱姆技能）
 *
 * 以施法者为中心 1 格范围，持续 3 回合：
 *   · 每回合对范围内敌人造成 1+等级×0.2 水系魔法伤害；
 *   · 施加 3 回合冻伤（Chill）；
 *   · 敌人已有 ≥2 回合冻伤且站在水上 → 改为冰冻 1 回合（Frost）。
 * 冷却（10 回合）从效果结束时开始计算。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class FrostFieldBuff extends Buff {

	private static final int TURNS = 3;
	private static final int COOLDOWN = 10;

	private int left = TURNS;
	private int level = 1;
	private int slot = 0;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char caster, int level, int slot ){
		if (caster == null) return;
		FrostFieldBuff b = Buff.affect( caster, FrostFieldBuff.class );
		b.left = TURNS;
		b.level = Math.max( 1, level );
		b.slot = slot;
	}

	@Override
	public boolean act(){
		tick();
		left--;
		if (left <= 0){
			finish();
		} else {
			spend( TICK );
		}
		return true;
	}

	private void tick(){
		if (Dungeon.level == null || target == null || !target.isAlive() || target.pos < 0) return;

		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = target.pos % w;
		int cy = target.pos / w;

		int raw = Math.max( 1, Math.round( 1 + level * 0.2f ) );

		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int nx = cx + dx;
				int ny = cy + dy;
				if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
				int cell = ny * w + nx;

				if (Dungeon.level.heroFOV[cell] && !Dungeon.level.solid[cell]){
					CellEmitter.get( cell ).burst( SnowParticle.FACTORY, 2 );
				}

				Char ch = Actor.findChar( cell );
				if (ch == null || ch == target || !ch.isAlive() || ch.alignment == target.alignment) continue;

				int dmg = raw;
				float mul = PetElement.skillDamageMultiplier( PetElement.WATER, PetElement.ofChar( ch ) );
				dmg = Math.max( 1, Math.round( dmg * mul ) );
				dmg = PokemonCombat.skillDamage( target, ch, dmg );
				ch.damage( dmg, target );

				Chill chill = ch.buff( Chill.class );
				if (chill != null && chill.cooldown() >= 2f && Dungeon.level.water[cell]){
					Buff.affect( ch, Frost.class, 1f );
				} else {
					Buff.prolong( ch, Chill.class, 3f );
				}
			}
		}
	}

	private void finish(){
		Char caster = target;
		detach();
		if (caster instanceof TamedMob){
			((TamedMob)caster).setSkillCd( slot, COOLDOWN );
			((TamedMob)caster).syncSkillCooldowns();
		} else if (caster instanceof Mob){
			((Mob)caster).pokeSetCd( slot, COOLDOWN );
		}
	}

	@Override
	public int icon(){
		return BuffIndicator.FROST;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, left ) );
	}

	@Override
	public String desc(){
		return "冰霜场剩余 " + Math.max( 1, left ) + " 回合；每回合对 1 格内敌人造成水系伤害并施加冻伤。";
	}

	private static final String LEFT = "frost_field_left";
	private static final String LEVEL = "frost_field_level";
	private static final String SLOT = "frost_field_slot";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( LEVEL, level );
		bundle.put( SLOT, slot );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
		level = bundle.getInt( LEVEL );
		slot = bundle.getInt( SLOT );
	}
}
