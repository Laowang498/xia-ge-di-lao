package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CockroachSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 蟑螂 —— 观察者模式独占怪物·一层优秀（2026-10-10 玩家设定）。
 *
 * 血量 6 / 攻击 1~4 / 防御 0~2 / 命中 8 / 闪避 3 / 经验 1。
 * 特性「顽强」：受到近战攻击的致命伤害时，格挡该伤害并将血量设置为 1（每只一辈子限一次）。
 *
 * 只从观察者模式的背包放置（{@link com.shatteredpixel.shatteredpixeldungeon.SpectatorSpawn}），
 * 不加入任何刷怪池。
 */
public class Cockroach extends Mob {

	{
		spriteClass = CockroachSprite.class;

		HP = HT = 6;
		defenseSkill = 3;

		EXP = 1;
		maxLvl = 5;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 4 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 8;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 2 );
	}

	/** 「顽强」是否已用掉（一辈子一次）。 */
	private boolean sturdyUsed = false;

	@Override
	public void damage( int dmg, Object src ) {
		if (chessUnit != null && dueling) {
			if (dmg > Math.round(HT * 0.08f) && Mob.isChessPhysicalDamage(src)) {
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, "无效" );
				}
				Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY );
				return;
			}
			super.damage( dmg, src );
			return;
		}
		if (!sturdyUsed && dmg >= HP && isMeleeSource( src )) {
			//顽强：格挡这次致命近战伤害，并把血量设置为 1
			sturdyUsed = true;
			HP = 1;
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING, "顽强" );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY );
			return;   //伤害被格挡：不进 super.damage，血量为 1 活下来
		}
		super.damage( dmg, src );
	}

	/**
	 * 这次伤害是否来自「近战攻击」：
	 * 攻击者是角色、贴身（距离 ≤1），且英雄当前不是在用投掷/远程武器
	 * （Hero.shoot 链路会临时把 attackingWeapon 设成 MissileWeapon）。
	 * 法杖弹 / 陷阱 / 火等一律不算。
	 */
	private boolean isMeleeSource( Object src ) {
		if (!(src instanceof Char)) {
			return false;
		}
		Char c = (Char) src;
		if (Dungeon.level == null || pos < 0 || c.pos < 0) {
			return false;
		}
		if (Dungeon.level.distance( c.pos, pos ) > 1) {
			return false;
		}
		if (c instanceof Hero) {
			Item w = ((Hero) c).belongings.attackingWeapon();
			return !(w instanceof MissileWeapon);
		}
		return true;
	}

	private static final String STURDY_USED = "sturdy_used";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STURDY_USED, sturdyUsed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		sturdyUsed = bundle.getBoolean( STURDY_USED );
	}
}