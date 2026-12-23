/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 利爪撕裂者：恶魔撕裂者的变种（恶魔血巢生成时 20% 替换）。
 * 数值：生命 90（+30）/ 攻击 12~20 / 攻速 3 / 移速 2 / 其余（命中 30、闪避 22、护甲、跳跃）继承基础撕裂者。
 * 特性：攻击命中「无防御」敌人（该次攻击护甲减免值 = 0）时施加「爪裂流血」：
 *       4 回合内总计造成该次攻击伤害 50% 的伤害；重复命中时每回合伤害与回合数分别相加。
 * 表现：周身散发红色粒子。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RipperBleed;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RipperAuraSprite;
import com.watabou.utils.Random;

public class ClawRipper extends RipperDemon {

	{
		spriteClass = RipperAuraSprite.Claw.class;

		HP = HT = 90;

		baseSpeed = 2f; // 移速 2
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 12, 20 );
	}

	/** 攻速 3：父类已把攻击间隔压到 0.5（攻速 2），再 ×2/3 ⇒ 基础间隔的 1/3。 */
	@Override
	public float attackDelay() {
		return super.attackDelay() * (2f / 3f);
	}

	/**
	 * 命中「无防御」目标时的爪裂（由 Char.attack 在护甲结算后调用）。
	 * @param dmgDealt 该次攻击实际造成的伤害
	 */
	public void onClawHit( Char victim, int dmgDealt ){
		if (victim == null || !victim.isAlive()) return;
		Buff.affect(victim, RipperBleed.class).add( dmgDealt );
	}

	/** 跳跃命中同样撕开伤口：跃击本身不造成伤害，按本次攻击力掷点的数值计入。 */
	@Override
	protected void applyLeapBleed( Char victim ){
		Buff.affect(victim, RipperBleed.class).add( damageRoll() );
	}
}
