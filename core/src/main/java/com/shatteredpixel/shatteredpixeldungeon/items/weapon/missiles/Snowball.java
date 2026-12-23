/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪球（Snowball）——雪原「残破的雪人」事件房道具（2026-10-20）。
 *
 * 玩家口径：
 *  - 可堆叠（可堆在一起放背包）；可投掷攻击敌人；
 *  - **命中不造成伤害**，改为对目标施加 3 回合冻伤（Chill），并在命中格播放冰溅射特效（IceSlashFx + SnowParticle）；
 *  - 也是"修补雪人"的任务物品（背包 ≥4 个可与残破的雪人互动完成修复）。
 *
 * 实现要点：
 *  - 用 `proc()` 强制施加 Chill 并 `return 0`——不用"伤害>0"判定命中（免疫单位走 Buff.affect 语义自然不生效）；
 *  - `baseUses = 1000` → `durabilityPerUse()` 返回 0，永不因耐久损坏（也不会打印任何"即将损坏/已损坏"文案）；
 *  - `setID = 0L`（同飞镖 Dart 口径）→ 跳过 merge 时的数量钳制，可无限堆叠。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowEgg;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.IceSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class Snowball extends MissileWeapon {

	{
		image = ItemSpriteSheet.SNOWBALL_SLOT;

		tier = 1;
		baseUses = 1000;	//不会因耐久损坏（durabilityPerUse() 返回 0）
		setID = 0L;			//同飞镖：可无限堆叠（跳过 merge 时的数量上限钳制）

		levelKnown = true;
		cursedKnown = true;
	}

	@Override
	public int min( int lvl ) {
		return 0;
	}

	@Override
	public int max( int lvl ) {
		return 0;
	}

	@Override
	public int defaultQuantity() {
		return 1;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	/** 命中：不造成伤害（返回 0），改为施加 3 回合冻伤；命中雪蛋时 20% 概率驯服。 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		if (defender instanceof SnowEgg) {
			if (Random.Float() < SnowEgg.TAME_CHANCE) {
				((SnowEgg) defender).tryTame();
				GLog.p( Messages.get( SnowEgg.class, "tamed" ) );
			} else {
				GLog.i( Messages.get( SnowEgg.class, "tame_fail" ) );
			}
			return 0;
		}
		Buff.affect( defender, Chill.class, 3f );
		return 0;
	}

	/** 命中表现：目标身上播冰斩特效 + 命中格雪粒溅射。 */
	@Override
	protected void rangedHit( Char enemy, int cell ) {
		super.rangedHit( enemy, cell );
		if (enemy != null) {
			IceSlashFx.show( enemy );
		}
		CellEmitter.get( cell ).burst( SnowParticle.FACTORY, 6 );
	}
}
