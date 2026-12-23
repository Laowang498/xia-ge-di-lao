package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DewRatSprite;
import com.watabou.utils.Random;

/**
 * 拾露小鼠 —— 观察者模式独占怪物·一层优秀（2026-10-10 玩家设定）。
 *
 * 属性与小鼠（Rat）一模一样：血量 8 / 攻击 1~4 / 防御 0~1 / 命中 8 / 闪避 2。
 * 特性「拾露」：每回合检测自己所在格，有露珠（Dewdrop）就吃掉 1 个，
 *   每个给观察者（玩家）回 2 点能量（玩家口径 2026-10-10：原「自身最大生命 +2」已改为回能量）。
 * 只从观察者模式的背包放置，不加入任何刷怪池。
 */
public class DewRat extends Mob {

	/** 基础最大生命值。 */
	private static final int BASE_HT = 8;

	{
		spriteClass = DewRatSprite.class;

		HP = HT = BASE_HT;
		defenseSkill = 2;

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
		return super.drRoll() + Random.NormalIntRange( 0, 1 );
	}

	@Override
	protected boolean act() {
		eatDew();
		return super.act();
	}

	/**
	 * 每回合检查脚下：有露珠就吃掉 1 个，给观察者（玩家）回 2 点能量。
	 */
	private void eatDew() {
		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) {
			return;
		}
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap == null) {
			return;
		}
		Item dew = null;
		for (Item it : heap.items) {
			if (it instanceof Dewdrop) {
				dew = it;
				break;
			}
		}
		if (dew == null) {
			return;
		}
		heap.remove( dew );

		//能量受观察者能量条上限约束（addEnergy 内部卡上限；非观察者模式 inactive 时它直接返回）。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.addEnergy( 2, "拾露小鼠" );
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, "能量+2" );
		}
		com.watabou.utils.DeviceCompat.log( "Spectator", "DEWRAT dew eaten -> energy +2" );
	}
}