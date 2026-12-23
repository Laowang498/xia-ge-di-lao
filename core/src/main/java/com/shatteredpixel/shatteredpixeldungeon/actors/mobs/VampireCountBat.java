/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 吸血鬼伯爵的召唤蝙蝠：复用原版 BatSprite（bat.png）。
 * 规则（玩家口径）：伯爵距离敌人≥2 时召唤 1 只；蝙蝠持续"一次攻击或 20 回合"；
 * 蝙蝠造成的实际伤害回复伯爵。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public class VampireCountBat extends Mob {

	/** 存活回合上限（"一次攻击或 20 回合"） */
	public static final int LIFE = 20;

	private int life = LIFE;
	/** 已发动过攻击 → 下次行动时消散 */
	private boolean spent = false;

	{
		spriteClass = BatSprite.class;

		HP = HT = 22;
		defenseSkill = 18;
		baseSpeed = 2f;

		EXP = 0;

		flying = true;

		state = HUNTING;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 5, 12 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 24;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 3 );
	}

	@Override
	protected boolean act() {
		//"一次攻击或 20 回合"：满足任一条即消散（无掉落、无经验）
		if (spent || --life <= 0) {
			die( null );
			return true;
		}
		return super.act();
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		spent = true;
		//蝙蝠造成的实际伤害回复伯爵
		VampireCount owner = findOwner();
		if (owner != null && owner.isAlive() && damage > 0) {
			int heal = Math.min( damage, owner.HT - owner.HP );
			if (heal > 0) {
				owner.HP += heal;
				if (owner.sprite != null) {
					owner.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}
		return damage;
	}

	@Override
	public void die( Object cause ) {
		flying = false;
		super.die( cause );
	}

	/** 现查召唤者（不持有引用，避免读档后引用失效导致空指针）。 */
	private VampireCount findOwner() {
		if (Dungeon.level == null) return null;
		for (Char ch : Actor.chars()) {
			if (ch instanceof VampireCount && ch.isAlive()) return (VampireCount) ch;
		}
		return null;
	}

	@Override
	public String name() {
		//召唤物无独立图鉴条目（由 Bestiary.classConversions 映射到伯爵）
		return Messages.get( VampireCount.class, "bat_name" );
	}

	@Override
	public String toString() {
		return name();
	}
}
