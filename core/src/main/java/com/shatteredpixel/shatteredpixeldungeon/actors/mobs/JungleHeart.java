/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JungleHeartSprite;
import com.watabou.utils.Callback;

/**
 * 丛林之心：静谧花园的稀有食人花变种（局外天赋解锁后 20% 替换）。
 * 属性与食人花一致，吞噬机制与大嘴食人花一致；
 * 野生状态脱战后会走回出生点；被驯服后转换为宠物大嘴食人花，走正常宠物跟随逻辑。
 * 侦测范围 4 格：距离大于 1 格时发射豌豆（50% 攻击力的物理投掷伤害），
 * 豌豆经过火焰时命中造成 150% 伤害并附加 2 回合灼烧；相邻时正常近战。
 */
public class JungleHeart extends BigMouthPlant {

	{
		spriteClass = JungleHeartSprite.class;

		viewDistance = 4;
	}

	@Override
	protected boolean canRangedAttack( Char foe ) {
		return foe != null
				&& Dungeon.level.distance( pos, foe.pos ) > 1
				&& Dungeon.level.distance( pos, foe.pos ) <= 4
				&& new Ballistica( pos, foe.pos, Ballistica.PROJECTILE ).collisionPos == foe.pos;
	}

	@Override
	protected boolean doRangedAttack( final Char foe ) {
		if (foe == null || !foe.isAlive()) return false;

		//发射瞬间锁定豌豆是否经过火焰；动画结束后再结算伤害
		final boolean ignited = peaPassesFire( foe.pos );

		Invisibility.dispel( this );

		if (sprite != null && sprite.parent != null
				&& (sprite.visible || (foe.sprite != null && foe.sprite.visible))) {
			sprite.zap( foe.pos, new Callback() {
				@Override
				public void call() {
					resolvePea( foe, ignited );
					spend( attackDelay() );
					next();
				}
			} );
			return false;
		}

		resolvePea( foe, ignited );
		spend( attackDelay() );
		return true;
	}

	/** 弹道是否经过任意火焰格（含目标格）。 */
	private boolean peaPassesFire( int targetPos ) {
		Ballistica path = new Ballistica( pos, targetPos, Ballistica.PROJECTILE );
		for (int i = 1; i < path.path.size(); i++) {
			int cell = path.path.get( i );
			if (Blob.volumeAt( cell, Fire.class ) > 0) {
				return true;
			}
		}
		return false;
	}

	/** 豌豆命中结算：50% 攻击力物理伤害；经过火焰则 150% 伤害并附加 2 回合灼烧。 */
	private void resolvePea( Char foe, boolean ignited ) {
		if (foe == null || !foe.isAlive()) return;

		if (hit( this, foe, true )) {
			int damage = Math.max( 1, Math.round( damageRoll() * 0.5f ) );
			if (ignited) damage = Math.round( damage * 1.5f );
			foe.damageFromPhysicalAttack( damage, new PeaAttack() );
			if (ignited && foe.isAlive()) {
				Buff.affect( foe, Burning.class ).reignite( foe, 2f );
			}
		} else if (foe.sprite != null) {
			foe.sprite.showStatus( CharSprite.NEUTRAL, foe.defenseVerb() );
		}
	}

	/** 豌豆伤害源，供实体盾牌识别为远程物理投掷攻击。 */
	public static final class PeaAttack {}
}
