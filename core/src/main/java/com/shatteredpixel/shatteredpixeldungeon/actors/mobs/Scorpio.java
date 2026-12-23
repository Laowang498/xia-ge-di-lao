/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ScorpioSprite;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class Scorpio extends Mob {
	
	{
		spriteClass = ScorpioSprite.class;
		
		HP = HT = 110;
		defenseSkill = 24;
		viewDistance = Light.DISTANCE;
		
		EXP = 14;
		maxLvl = 27;
		
		loot = Generator.Category.POTION;
		lootChance = 0.5f;

		properties.add(Property.DEMONIC);
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 30, 40 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 36;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 16);
	}
	
	/** 地牢之弈射手定位：攻击距离 4 格（装备可额外加长），相邻时转近战。 */
	public static final int CHESS_RANGE = 4;

	@Override
	protected boolean canAttack( Char enemy ) {
		if (chessUnit != null) {
			if (Dungeon.level.adjacent( pos, enemy.pos )) {
				return super.canAttack( enemy );
			}
			return Dungeon.level.distance( pos, enemy.pos ) <= CHESS_RANGE + chessExtraReach()
					&& new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos == enemy.pos;
		}
		return !Dungeon.level.adjacent( pos, enemy.pos )
				&& (super.canAttack(enemy) || new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos);
	}
	
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (this instanceof Acidic && com.shatteredpixel.shatteredpixeldungeon.ChessFields.applies(this)) return damage;
        if (Random.Int( 2 ) == 0) {
			float dur = chessUnit != null
					? (chessUnit.star >= 3 ? 8f : chessUnit.star == 2 ? 5f : 3f)
					: Cripple.DURATION;
			Buff.prolong( enemy, Cripple.class, dur );
		}
		
		return damage;
	}
	
	@Override
	protected boolean getCloser( int target ) {
		//棋局中射手不风筝，走到射程内即开火
		if (state == HUNTING && chessUnit == null) {
			return enemySeen && getFurther( target );
		} else {
			return super.getCloser( target );
		}
	}
	
	@Override
	public void aggro(Char ch) {
		//cannot be aggroed to something it can't see
		//skip this check if FOV isn't initialized
		if (ch == null || fieldOfView == null
				|| fieldOfView.length != Dungeon.level.length() || fieldOfView[ch.pos]) {
			super.aggro(ch);
		}
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public Item createLoot() {
		//家园白名单：先按允许池抽；尽量避开治疗/力量，但若允许池只剩它们也不死循环
		Class<?extends Potion> loot = null;
		for (int i = 0; i < 8; i++){
			loot = (Class<? extends Potion>) Generator.randomClassFiltered( Generator.Category.POTION );
			if (loot != PotionOfHealing.class && loot != PotionOfStrength.class){
				break;
			}
		}
		if (loot == null){
			loot = (Class<? extends Potion>) Generator.randomClassFiltered( Generator.Category.POTION );
		}
		Potion drop = Reflection.newInstance(loot);
		// Filtered loot bypasses Generator.random: initialize the replacement only.
		return drop instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionVariant
				? drop.random() : drop;
	}
	
}
