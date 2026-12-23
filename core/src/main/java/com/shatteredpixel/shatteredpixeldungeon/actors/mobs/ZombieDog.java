/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 僵尸狗（ZombieDog）：高攻/高闪/高命中/高移速但极脆的不死犬类。
 * 移速 2（baseSpeed=2f，每回合作战两次，同蝙蝠/螃蟹），
 * 双倍速度由 Char.spend 按 speed() 缩放行动时间自动实现。
 * 帧布局：0-3 待机（龇牙） 4-7 奔跑（高速扑跃） 8-11 撕咬（后坐→前扑→咬合） 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieDogSprite;
import com.watabou.utils.Random;

public class ZombieDog extends NaturalZombie {

	{
		spriteClass = ZombieDogSprite.class;

		HP = HT = 15;
		defenseSkill = 12;

		EXP = 4;
		maxLvl = 9;

		baseSpeed = 2f;

		properties.add(Property.UNDEAD);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 4, 17 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 16;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 3 );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (chessUnit != null && enemy != null) {
			int star = Math.max(1, Math.min(3, chessUnit.star));
			// 对流血敌人具有 10%/20%/30% 吸血效果
			if (enemy.buff(Bleeding.class) != null && damage > 0 && isAlive()) {
				float leech = star >= 3 ? 0.30f : star == 2 ? 0.20f : 0.10f;
				int heal = Math.max(1, Math.round(damage * leech));
				int before = HP;
				HP = Math.min(HT, HP + heal);
				if (HP > before) {
					com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, HP - before);
					if (sprite != null && sprite.visible) {
						sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + (HP - before));
					}
				}
			}
			// 攻击命中有 25%/35%/70% 概率施加流血效果（3 回合，强度 3）
			if (enemy.isAlive()) {
				float chance = star >= 3 ? 0.70f : star == 2 ? 0.35f : 0.25f;
				if (Random.Float() < chance) {
					Bleeding bleed = Buff.affect(enemy, Bleeding.class);
					if (bleed != null) {
						bleed.set(3f, ZombieDog.class);
					}
				}
			}
		}
		return damage;
	}

	/** 僵尸狗：更加疯狂寻找肉食——受到攻击也不终止拾取肉食的行为，且不受与玩家贴脸的限制 */
	@Override
	protected boolean franticMeatSeek() {
		return true;
	}
}