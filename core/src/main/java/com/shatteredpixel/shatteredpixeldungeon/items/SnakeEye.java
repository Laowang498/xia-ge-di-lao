/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 异蛇之眼：蛇王 20% 概率掉落的稀有消耗品。
 * 吃下后获得 12 回合中毒，同时身上装备的全部装备力量需求随机变为 10~20 之间的整数。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SnakeEye extends Item {

	public static final String AC_USE = "USE";
	public static final float TIME_TO_EAT = 1f;

	{
		image = ItemSpriteSheet.SNAKE_EYE;

		stackable = true;

		defaultAction = AC_USE;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_USE )) {

			hero.spend( TIME_TO_EAT );
			hero.busy();
			hero.sprite.operate( hero.pos );

			detach( hero.belongings.backpack );
			Catalog.countUse( getClass() );

			//12回合中毒
			Buff.affect( hero, Poison.class ).set( 12f );
			CellEmitter.center( hero.pos ).burst( PoisonParticle.SPLASH, 8 );

			//身上装备的全部装备力量需求随机10~20
			alterGearSTR( hero );

			GLog.n( Messages.get( this, "effect" ) );

		}
	}

	//随机改变所有带力量需求装备的力量需求为10~20
	private void alterGearSTR( Hero hero ) {
		Belongings b = hero.belongings;

		if (b.weapon != null) {
			randomizeWeaponSTR( b.weapon );
		}
		if (b.thrownWeapon != null) {
			randomizeWeaponSTR( b.thrownWeapon );
		}
		if (b.secondWep != null) {
			randomizeWeaponSTR( b.secondWep );
		}
		if (b.armor != null) {
			b.armor.forcedSTR = Random.IntRange( 10, 20 );
		}
	}

	private void randomizeWeaponSTR( KindOfWeapon w ) {
		if (w instanceof Weapon) {
			((Weapon) w).forcedSTR = Random.IntRange( 10, 20 );
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 75 * quantity;
	}

	@Override
	public String info() {
		return Messages.get( this, "desc" );
	}

}