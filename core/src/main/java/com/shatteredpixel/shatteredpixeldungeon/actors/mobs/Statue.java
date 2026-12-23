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
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Statue extends Mob {
	
	{
		spriteClass = StatueSprite.class;

		EXP = 0;
		state = PASSIVE;
		
		properties.add(Property.INORGANIC);
	}
	
	protected Weapon weapon;

	//石像鬼板甲（2026-11-18）：活化石像 11.25%（15% × 0.75 权重）额外携带，死亡后掉落
	protected com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor gargoyleArmor = null;
	private static final float GARGOYLE_ARMOR_CHANCE = 0.1125f;

	public boolean levelGenStatue = true;
	
	public Statue() {
		super();
		
		HP = HT = 15 + Dungeon.depth * 5;
		defenseSkill = 4 + Dungeon.depth;
	}

	@SuppressWarnings({"unchecked"})
	public void createWeapon( boolean useDecks ){
		if (useDecks) {
			weapon = (MeleeWeapon) Generator.random(Generator.Category.WEAPON);
		} else {
			weapon = (MeleeWeapon) Generator.randomUsingDefaults(Generator.Category.WEAPON);
		}
		levelGenStatue = useDecks;
		weapon.cursed = false;
		weapon.enchant( Enchantment.randomFor( weapon ) );

		if (Random.Float() < GARGOYLE_ARMOR_CHANCE){
			gargoyleArmor = new com.shatteredpixel.shatteredpixeldungeon.items.armor.GargoylePlateArmor();
			gargoyleArmor.cursed = false;
		}
	}

	public Weapon weapon(){
		return weapon;
	}
	
	//==================== 地牢之奕棋局状态（2026-12-11） ====================
	private boolean chessTransformInit = false;
	private boolean chessTransforming = false;
	private int chessBonusMaxAtk = 0;

	public boolean isChessTransforming() {
		return chessUnit != null && chessTransforming;
	}

	@Override
	public int chessMaxAttackBonus() {
		return chessUnit != null ? chessBonusMaxAtk : 0;
	}

	/** 棋局开战初始化：不行动、免疫控制，获得最大生命值点转化护盾。 */
	public void initChessTransform() {
		if (chessUnit == null || chessTransformInit) return;
		chessTransformInit = true;
		chessTransforming = true;
		chessBonusMaxAtk = 0;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield sh =
				Buff.affect(this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield.class);
		sh.setShield(Math.max(1, HT));
		if (sprite != null && sprite.visible) {
			sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "石化蓄能");
		}
	}

	@Override
	public boolean isImmune(Class effect) {
		if (chessUnit != null && chessTransforming && effect != null) {
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class.isAssignableFrom(effect)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab.class.isAssignableFrom(effect)) {
				return true;
			}
		}
		return super.isImmune(effect);
	}

	@Override
	public int defenseSkill(Char enemy) {
		if (chessUnit != null) {
			return 4 + Math.max(1, chessUnit.tier) * 5;
		}
		return super.defenseSkill(enemy);
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling) {
			if (!chessTransformInit) {
				initChessTransform();
			}
			if (chessTransforming) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield sh =
						buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield.class);
				if (sh == null || sh.shielding() <= 0) {
					chessTransforming = false;
					if (sprite != null && sprite.visible) {
						sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING, "苏醒！");
					}
				} else {
					int step = Math.min(5, sh.shielding());
					sh.decShield(step);
					HT += step;
					HP = Math.min(HT, HP + step);
					chessBonusMaxAtk += 1;
					if (sprite != null && sprite.visible) {
						sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
								"+" + step + "生命 +1攻");
					}
					if (sh.shielding() <= 0) {
						sh.detach();
						chessTransforming = false;
						if (sprite != null && sprite.visible) {
							sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING, "苏醒！");
						}
					}
					spend(TICK);
					return true;
				}
			}
		}
		return super.act();
	}

	private static final String WEAPON	= "weapon";
	private static final String GARGOYLE_ARMOR = "gargoyle_armor";
	private static final String CHESS_TF_INIT = "chess_tf_init";
	private static final String CHESS_TF_ACTIVE = "chess_tf_active";
	private static final String CHESS_BONUS_MAX_ATK = "chess_bonus_max_atk";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( WEAPON, weapon );
		bundle.put( GARGOYLE_ARMOR, gargoyleArmor );
		if (chessUnit != null) {
			bundle.put( CHESS_TF_INIT, chessTransformInit );
			bundle.put( CHESS_TF_ACTIVE, chessTransforming );
			bundle.put( CHESS_BONUS_MAX_ATK, chessBonusMaxAtk );
		}
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		weapon = (Weapon)bundle.get( WEAPON );
		gargoyleArmor = (com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)bundle.get( GARGOYLE_ARMOR );
		if (bundle.contains( CHESS_TF_INIT )) {
			chessTransformInit = bundle.getBoolean( CHESS_TF_INIT );
			chessTransforming = bundle.getBoolean( CHESS_TF_ACTIVE );
			chessBonusMaxAtk = Math.max( 0, bundle.getInt( CHESS_BONUS_MAX_ATK ) );
		}
	}
	
	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax + chessBonusMaxAtk );
		}
		return weapon != null ? weapon.damageRoll(this) : 1;
	}
	
	@Override
	public int attackSkill( Char target ) {
		if (chessUnit != null) {
			return 9 + Math.max( 1, chessUnit.tier ) * 5;
		}
		return weapon != null ? (int)((9 + Dungeon.depth) * weapon.accuracyFactor( this, target )) : 9 + Dungeon.depth;
	}
	
	@Override
	public float attackDelay() {
		if (chessUnit != null || weapon == null) return super.attackDelay();
		return super.attackDelay()*weapon.delayFactor( this );
	}

	@Override
	protected boolean canAttack(Char enemy) {
		if (chessUnit != null || weapon == null) return super.canAttack(enemy);
		return super.canAttack(enemy) || weapon.canReach(this, enemy.pos);
	}

	@Override
	public int drRoll() {
		if (chessUnit != null || weapon == null) return super.drRoll();
		return super.drRoll() + Random.NormalIntRange(0, Dungeon.depth + weapon.defenseFactor(this));
	}
	
	@Override
	public boolean add(Buff buff) {
		if (super.add(buff)) {
			if (state == PASSIVE && buff.type == Buff.buffType.NEGATIVE) {
				state = HUNTING;
			}
			return true;
		}
		return false;
	}

	@Override
	public void damage( int dmg, Object src ) {

		if (chessUnit == null && state == PASSIVE) {
			state = HUNTING;
		}
		
		super.damage( dmg, src );

		// 棋局：敌方攻击打空转化护盾时立即结束石化蓄能并进入战斗
		if (chessUnit != null && chessTransforming) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield sh =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.StatueTransformShield.class);
			if (sh == null || sh.shielding() <= 0) {
				chessTransforming = false;
				if (isAlive() && sprite != null && sprite.visible) {
					sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING, "苏醒！");
				}
			}
		}
	}
	
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (chessUnit != null || weapon == null) return damage;
		damage = weapon.proc( this, enemy, damage );
		if (!enemy.isAlive() && enemy == Dungeon.hero){
			Dungeon.fail(this);
			GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", name())) );
		}
		return damage;
	}
	
	@Override
	public void beckon( int cell ) {
		if (state != PASSIVE){
			super.beckon(cell);
		}
	}
	
	@Override
	public void die( Object cause ) {
		if (chessUnit != null) {
			super.die( cause );
			return;
		}
		//silently duplicated in this case, so don't drop original weapon
		if (buff(Corrupting.CorruptingTracker.class) == null && weapon != null) {
			weapon.identify(false);
			Dungeon.level.drop(weapon, pos).sprite.drop();
			if (gargoyleArmor != null){
				gargoyleArmor.identify( false );
				Dungeon.level.drop( gargoyleArmor, pos ).sprite.drop();
				gargoyleArmor = null;
			}
		}
		super.die( cause );
	}

	@Override
	public Notes.Landmark landmark() {
		return levelGenStatue ? Notes.Landmark.STATUE : null;
	}

	@Override
	public void destroy() {
		if (landmark() != null) {
			Notes.remove( landmark() );
		}
		super.destroy();
	}

	@Override
	public float spawningWeight() {
		return 0f;
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public String description() {
		String desc = Messages.get(this, "desc");
		if (weapon != null){
			desc += "\n\n" + Messages.get(this, "desc_weapon", weapon.name());
		}
		return desc;
	}
	
	{
		resistances.add(Grim.class);
	}

	public static Statue random(){
		return random( true );
	}

	public static Statue random( boolean useDecks ){
		Statue statue;
		float altChance = 1/10f * RatSkull.exoticChanceMultiplier();
		if (altChance > 0.1f) altChance = (altChance+0.1f)/2f; //rat skull is 1/2 as effective here
		if (Random.Float() < altChance){
			statue = new ArmoredStatue();
		} else {
			statue = new Statue();
		}
		statue.createWeapon(useDecks);
		return statue;
	}
	
}
