/*
 * 宝可梦模式·野怪特性结算
 *
 * 与 TamedMob 的特性效果保持同一口径，但只作用于野怪（PokemonMode.active 时）。
 * 由 Char.attack / Char.damage / Mob.speed / Buff.attachTo 集中调用。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public final class WildMonsterTraits {

	private WildMonsterTraits(){}

	/** 野怪是否享用宝可梦特性（TamedMob 走自己的逻辑）。 */
	public static boolean applies( Char ch ){
		return PokemonMode.active
				&& ch instanceof Mob
				&& !(ch instanceof TamedMob)
				&& ch.isAlive();
	}

	public static float attackMultiplier( Mob mob ){
		if (!applies( mob )) return 1f;
		mob.ensurePokeProfile();
		mob.ensureWildTraitTicker();
		float mul = 1f;
		if (mob.hasPokeTrait( PetTrait.STRONG )) mul *= 1.15f;
		WildTraitBuff ticker = mob.buff( WildTraitBuff.class );
		if (ticker != null){
			if (ticker.chargedTurns > 0) mul *= 1.10f;
			if (ticker.fireEmpowerTurns > 0) mul *= 1.10f;
		}
		return mul;
	}

	public static float speedMultiplier( Mob mob ){
		if (!applies( mob )) return 1f;
		mob.ensurePokeProfile();
		float mul = 1f;
		if (mob.hasPokeTrait( PetTrait.SLOW )) mul *= 0.7f;
		WildTraitBuff ticker = mob.buff( WildTraitBuff.class );
		if (ticker != null && ticker.chargedTurns > 0) mul *= 1.3f;
		return mul;
	}

	/**
	 * 2026-11-27 豺狼濒死卡死修复：
	 * blocksBuff 在 Buff.attachTo 内部调用，applies() 会触发 isAlive()；
	 * Brute.isAlive() 带副作用（HP<=0 时触发狂暴→Buff.affect(BruteRage)→attachTo→
	 * blocksBuff→isAlive…）形成无限递归 StackOverflowError。
	 * 这里加同线程重入闸：buff 挂接期间再次进入 blocksBuff 直接放行，斩断递归。
	 */
	private static boolean inBlocksBuff = false;

	public static boolean blocksBuff( Mob mob, Class<? extends Buff> buff ){
		if (inBlocksBuff) return false;
		if (!applies( mob )) return false;
		inBlocksBuff = true;
		try {
			return blocksBuffInner( mob, buff );
		} finally {
			inBlocksBuff = false;
		}
	}

	private static boolean blocksBuffInner( Mob mob, Class<? extends Buff> buff ){
		mob.ensurePokeProfile();
		if (mob.hasPokeTrait( PetTrait.POISON_IMMUNE ) && buff == Poison.class) return true;
		if (mob.hasPokeTrait( PetTrait.SLEEP_IMMUNE ) && buff == Sleep.class) return true;
		if (mob.hasPokeTrait( PetTrait.SLOW )
				&& (buff == Charm.class || buff == Amok.class || buff == Terror.class)) return true;
		if (mob.hasPokeTrait( PetTrait.FIRE_GUARD ) && buff == Burning.class) return true;
		return false;
	}

	/**
	 * 受击前结算：元素减伤、柔软、蓄水护盾、孢子、静电。
	 * 返回值替换原伤害；由 Char.damage 在扣血前调用。
	 */
	public static int onDamage( Mob mob, int dmg, Object src ){
		if (!applies( mob ) || dmg <= 0) return dmg;
		mob.ensurePokeProfile();
		mob.ensureWildTraitTicker();

		PetElement elem = PetDamageTags.elementOf( src );
		int raw = dmg;
		WildTraitBuff ticker = mob.buff( WildTraitBuff.class );

		//元素防御：对应属性伤害 -40%
		if (mob.hasPokeTrait( PetTrait.WATER_GUARD ) && elem == PetElement.WATER){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
		}
		if (mob.hasPokeTrait( PetTrait.CHARGE_GUARD ) && elem == PetElement.ELECTRIC){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
			if (ticker != null) ticker.chargedTurns = 6;
		}
		if (mob.hasPokeTrait( PetTrait.FIRE_GUARD ) && elem == PetElement.FIRE){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
			if (ticker != null) ticker.fireEmpowerTurns = 6;
		}

		//柔软：单次物理伤害 >10 时减免 6
		if (mob.hasPokeTrait( PetTrait.SOFT ) && elem == PetElement.NORMAL && raw > 10){
			dmg = Math.max( 1, dmg - 6 );
		}

		//蓄水护盾吸收
		if (ticker != null && ticker.waterShield > 0 && dmg > 0){
			int absorb = Math.min( ticker.waterShield, dmg );
			ticker.waterShield -= absorb;
			dmg -= absorb;
		}

		//孢子：受伤后 1 格毒雾
		if (mob.hasPokeTrait( PetTrait.SPORE ) && (ticker == null || ticker.sporeCd <= 0)){
			if (ticker != null) ticker.sporeCd = 2;
			seedSpore( mob );
		}

		//静电：25% 概率十字闪电链（2 回合冷却，避免多只静电怪互相无限连锁）
		if (mob.hasPokeTrait( PetTrait.STATIC )
				&& (ticker == null || ticker.staticCd <= 0)
				&& Random.Float() < 0.25f){
			if (ticker != null) ticker.staticCd = 2;
			staticChain( mob );
		}

		return Math.max( 0, dmg );
	}

	private static void seedSpore( Mob mob ){
		if (Dungeon.level == null || mob.pos < 0 || mob.pos >= Dungeon.level.length()) return;
		Blob.seed( mob.pos, 3, ToxicGas.class );
		for (int i : PathFinder.NEIGHBOURS8){
			int c = mob.pos + i;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c]){
				Blob.seed( c, 2, ToxicGas.class );
			}
		}
	}

	private static void staticChain( Mob mob ){
		if (Dungeon.level == null || mob.pos < 0 || mob.pos >= Dungeon.level.length()) return;
		int w = Dungeon.level.width();
		int[] cells = new int[]{ mob.pos, mob.pos - 1, mob.pos + 1, mob.pos - w, mob.pos + w };
		for (int c : cells){
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar( c );
			if (ch != null && ch != mob && ch.isAlive() && ch.alignment != mob.alignment){
				if (mob.sprite != null && mob.sprite.parent != null){
					mob.sprite.parent.add( new Lightning( mob.pos, c, null ) );
				}
				ch.damage( Random.NormalIntRange( 3, 7 ), mob );
			}
		}
	}
}
