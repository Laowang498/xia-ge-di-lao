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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElementalSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class Elemental extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		rangedCooldown = Math.max(0, rangedCooldown - turns);
	}

	/** 冰霜/火焰元素棋局默认远程攻击距离 4，相邻改为近战。 */
	protected boolean chessElementalRanged() {
		return false;
	}

	protected int chessAttackRange() {
		if (chessUnit == null || !chessElementalRanged()) return 1;
		int extra = chessUnit.kit != null ? chessUnit.kit.stats(chessUnit, this, false).extraReach() : 0;
		return 4 + Math.max(0, extra);
	}

	{
		HP = HT = 60;
		defenseSkill = 20;
		
		EXP = 10;
		maxLvl = 20;
		
		flying = true;
	}

	protected boolean summonedALly;
	
	@Override
	public int damageRoll() {
		if (!summonedALly) {
			return Random.NormalIntRange(20, 25);
		} else {
			int regionScale = Math.max(2, (1 + Dungeon.scalingDepth()/5));
			return Random.NormalIntRange(5*regionScale, 5 + 5*regionScale);
		}
	}
	
	@Override
	public int attackSkill( Char target ) {
		if (!summonedALly) {
			return 25;
		} else {
			int regionScale = Math.max(2, (1 + Dungeon.scalingDepth()/5));
			return 5 + 5*regionScale;
		}
	}

	public void setSummonedALly(){
		summonedALly = true;
		//sewers are prison are equivalent, otherwise scales as normal (2/2/3/4/5)
		int regionScale = Math.max(2, (1 + Dungeon.scalingDepth()/5));
		defenseSkill = 5*regionScale;
		HT = 15*regionScale;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}
	
	protected int rangedCooldown = Random.NormalIntRange( 3, 5 );

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null && com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()) {
			chessRolledCooldown = rangedCooldown;
		}
	}

	public int chessRangedCooldownRemaining() {
		return Math.max(0, rangedCooldown);
	}

	protected int chessStar() {
		return chessUnit == null ? 1 : Math.max(1, Math.min(3, chessUnit.star));
	}
	
	@Override
	protected boolean act() {
		if (state == HUNTING){
			if (chessUnit == null || !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
				rangedCooldown--;
			}
		}
		
		return super.act();
	}

	@Override
	public void die(Object cause) {
		flying = false;
		super.die(cause);
	}
	
	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack(enemy)){
			return true;
		} else {
			if (chessUnit != null && chessElementalRanged() && enemy != null && Dungeon.level != null) {
				int dist = Dungeon.level.distance(pos, enemy.pos);
				if (dist <= chessAttackRange()
						&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos) {
					return true;
				}
			}
			if (chessUnit != null && com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
				return false;
			}
			return rangedCooldown < 0 && new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
		}
	}
	
	protected boolean doAttack( Char enemy ) {
		if (chessUnit != null && chessElementalRanged()) {
			if (Dungeon.level.adjacent( pos, enemy.pos )
					|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
				return super.doAttack( enemy );
			}
			if (sprite != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| rangedCooldown > 0
				|| (chessUnit != null && com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this))
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
			
			return super.doAttack( enemy );
			
		} else {
			
			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}
	
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		meleeProc( enemy, damage );
		
		return damage;
	}
	
	protected void zap() {
		spendRangedAttack(1f);

		Invisibility.dispel(this);
		Char enemy = this.enemy;
		//地牢之弈崩溃防护（2026-12-07）：弹道回调期间目标可能已被清空/死亡，
		//直接 hit() 会对 null 受击方崩溃（与 Shaman/Warlock 同款）。
		if (enemy == null || !enemy.isAlive()) {
			rangedCooldown = chessRepeatCooldown(Random.NormalIntRange( 3, 5 ));
			return;
		}
		if (hit( this, enemy, true )) {
			if (chessUnit != null && chessElementalRanged()) {
				int dmg = chessUnit.kit != null ? chessUnit.kit.attackRoll(this, false) : damageRoll();
				dmg = Math.round(dmg * chessAttackMultiplier());
				int effDmg = Math.max(0, dmg - enemy.drRoll());
				enemy.damage(effDmg, this);
				if (enemy.isAlive() && rangedCooldown <= 0) {
					rangedProc( enemy );
					rangedCooldown = chessRepeatCooldown(Random.NormalIntRange( 3, 5 ));
				}
			} else {
				rangedProc( enemy );
			}
			
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
		}

		if (chessUnit == null || !chessElementalRanged()) {
			rangedCooldown = chessCastCooldown(Random.NormalIntRange( 3, 5 ));
		}
	}
	
	public void onZapComplete() {
		zap();
		next();
	}
	
	@Override
	public boolean add( Buff buff ) {
		if (harmfulBuffs.contains( buff.getClass() )) {
			damage( Random.NormalIntRange( HT/2, HT * 3/5 ), buff );
			return false;
		} else {
			return super.add( buff );
		}
	}
	
	protected abstract void meleeProc( Char enemy, int damage );
	protected abstract void rangedProc( Char enemy );
	
	protected ArrayList<Class<? extends Buff>> harmfulBuffs = new ArrayList<>();
	
	private static final String COOLDOWN = "cooldown";
	private static final String SUMMONED_ALLY = "summoned_ally";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( COOLDOWN, rangedCooldown );
		bundle.put( SUMMONED_ALLY, summonedALly);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( COOLDOWN )){
			rangedCooldown = bundle.getInt( COOLDOWN );
		}
		summonedALly = bundle.getBoolean( SUMMONED_ALLY );
		if (summonedALly){
			setSummonedALly();
		}
	}
	
	public static class FireElemental extends Elemental {
		
		{
			spriteClass = ElementalSprite.Fire.class;
			
			loot = PotionOfLiquidFlame.class;
			lootChance = 1/8f;
			
			properties.add( Property.FIERY );
			
			harmfulBuffs.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class );
			harmfulBuffs.add( Chill.class );
		}

		public static final int CHESS_METEOR_CD = 11;
		private int meteorCd = 0;
		private int meteorCell = -1;
		private int meteorPhase = 0; // 0=无, 1=已标记(下回合扩大), 2=已扩大(下回合坠落)

		@Override
		protected boolean chessElementalRanged() {
			return true;
		}

		@Override
		public void advanceChessOpening(int turns) {
			super.advanceChessOpening(turns);
			meteorCd = Math.max(0, meteorCd - turns);
		}

		@Override
		protected boolean act() {
			if (chessUnit != null && dueling && Dungeon.level != null) {
				if (meteorPhase == 1) {
					meteorPhase = 2;
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.WARNING, "陨石扩大!");
					}
					if (meteorCell >= 0) {
						for (int off : PathFinder.NEIGHBOURS9) {
							int c = meteorCell + off;
							if (Dungeon.level.insideMap(c) && Dungeon.level.heroFOV[c]) {
								CellEmitter.get(c).burst(ElmoParticle.FACTORY, 3);
							}
						}
					}
					spend(TICK);
					return true;
				} else if (meteorPhase == 2) {
					meteorPhase = 0;
					int center = meteorCell;
					meteorCell = -1;
					dropMeteor(center);
					spend(TICK);
					return true;
				}
				if (meteorCd > 0 && !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
					meteorCd--;
				}
				if (meteorCd <= 0 && !chessActiveBlocked() && state == HUNTING && enemy != null && enemy.isAlive()) {
					meteorCell = enemy.pos;
					meteorPhase = 1;
					meteorCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, CHESS_METEOR_CD);
					if (sprite != null && sprite.visible) {
						sprite.showStatus(CharSprite.WARNING, "陨石标记!");
					}
					if (Dungeon.level.heroFOV[meteorCell]) {
						CellEmitter.get(meteorCell).burst(ElmoParticle.FACTORY, 5);
					}
					spend(TICK);
					return true;
				}
			}
			return super.act();
		}

		private void dropMeteor(int center) {
			if (center < 0 || Dungeon.level == null) return;
			int star = chessStar();
			int baseDmg = star >= 3 ? Random.NormalIntRange(40, 50)
					: star == 2 ? Random.NormalIntRange(14, 28)
					: Random.NormalIntRange(10, 20);
			int dmg = chessUnit != null && chessUnit.kit != null
					? chessUnit.kit.amplifySpell(this, baseDmg) : baseDmg;
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			for (int off : PathFinder.NEIGHBOURS9) {
				int c = center + off;
				if (c < 0 || c >= Dungeon.level.length() || !Dungeon.level.insideMap(c)) continue;
				if (Dungeon.level.heroFOV[c]) {
					CellEmitter.get(c).burst(ElmoParticle.FACTORY, 8);
				}
				Char ch = Actor.findChar(c);
				if (ch != null && ch.isAlive() && isChessOpponent(ch)) {
					dealChessSkillDamage(ch, dmg, this, true);
				}
			}
		}

		private static final String METEOR_CD = "fire_elem_meteor_cd";
		private static final String METEOR_CELL = "fire_elem_meteor_cell";
		private static final String METEOR_PHASE = "fire_elem_meteor_phase";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(METEOR_CD, meteorCd);
			bundle.put(METEOR_CELL, meteorCell);
			bundle.put(METEOR_PHASE, meteorPhase);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			meteorCd = bundle.contains(METEOR_CD) ? bundle.getInt(METEOR_CD) : 0;
			meteorCell = bundle.contains(METEOR_CELL) ? bundle.getInt(METEOR_CELL) : -1;
			meteorPhase = bundle.contains(METEOR_PHASE) ? bundle.getInt(METEOR_PHASE) : 0;
		}
		
		@Override
		protected void meleeProc( Char enemy, int damage ) {
			if (chessUnit != null) {
				int star = chessStar();
				float chance = star >= 3 ? 0.85f : star == 2 ? 0.65f : 0.50f;
				float dur = star >= 3 ? 9f : star == 2 ? 6f : 4f;
				if (Random.Float() < chance && !Dungeon.level.water[enemy.pos]) {
					Buff.affect( enemy, Burning.class ).reignite( enemy, dur );
					if (enemy.sprite != null && enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
				}
				return;
			}
			if (Random.Int( 2 ) == 0 && !Dungeon.level.water[enemy.pos]) {
				Buff.affect( enemy, Burning.class ).reignite( enemy );
				if (enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
			}
		}
		
		@Override
		protected void rangedProc( Char enemy ) {
			float dur = chessUnit != null ? (chessStar() >= 3 ? 9f : chessStar() == 2 ? 6f : 4f) : 4f;
			if (!Dungeon.level.water[enemy.pos]) {
				Buff.affect( enemy, Burning.class ).reignite( enemy, dur );
			}
			if (enemy.sprite != null && enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
		}
	}
	
	//used in wandmaker quest, a fire elemental with lower ACC/EVA/DMG, no on-hit fire
	// and a unique 'fireball' style ranged attack, which can be dodged
	public static class NewbornFireElemental extends FireElemental {
		
		{
			spriteClass = ElementalSprite.NewbornFire.class;

			defenseSkill = 12;
			
			properties.add(Property.MINIBOSS);
		}

		private int targetingPos = -1;

		@Override
		protected boolean act() {
			//fire a charged attack instead of any other action, as long as it is possible to do so
			if (targetingPos != -1 && state == HUNTING){
				//account for bolt hitting walls, in case position suddenly changed
				targetingPos = new Ballistica( pos, targetingPos, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ).collisionPos;
				if (sprite != null && (sprite.visible || Dungeon.level.heroFOV[targetingPos])) {
					sprite.zap( targetingPos );
					return false;
				} else {
					zap();
					return true;
				}
			} else {

				if (state != HUNTING){
					targetingPos = -1;
				}

				return super.act();
			}
		}

		@Override
		protected boolean canAttack( Char enemy ) {
			if (super.canAttack(enemy)){
				return true;
			} else {
				return rangedCooldown < 0 && new Ballistica( pos, enemy.pos, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ).collisionPos == enemy.pos;
			}
		}

		protected boolean doAttack( Char enemy ) {

			if (rangedCooldown > 0) {

				return super.doAttack( enemy );

			} else if (new Ballistica( pos, enemy.pos, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ).collisionPos == enemy.pos) {

				//set up an attack for next turn
				ArrayList<Integer> candidates = new ArrayList<>();
				for (int i : PathFinder.NEIGHBOURS8){
					int target = enemy.pos + i;
					if (target != pos && new Ballistica(pos, target, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET).collisionPos == target){
						candidates.add(target);
					}
				}

				if (!candidates.isEmpty()){
					targetingPos = Random.element(candidates);

					float delay = GameMath.gate(attackDelay(), (int)Math.ceil(Dungeon.hero.cooldown()), 3*attackDelay());

					for (int i : PathFinder.NEIGHBOURS9){
						if (!Dungeon.level.solid[targetingPos + i]) {
							GameScene.targetedCell(targetingPos + i, delay);
						}
					}

					GLog.n(Messages.get(this, "charging"));
					spend(delay);
					Dungeon.hero.interrupt();
					return true;
				} else {
					rangedCooldown = 1;
					return super.doAttack(enemy);
				}


			} else {

				if (sprite != null && (sprite.visible || Dungeon.level.heroFOV[targetingPos])) {
					sprite.zap( targetingPos );
					return false;
				} else {
					zap();
					return true;
				}

			}
		}

		@Override
		protected void zap() {
			if (targetingPos != -1) {
				spendRangedAttack(1f);

				Invisibility.dispel(this);

				for (int i : PathFinder.NEIGHBOURS9) {
					if (!Dungeon.level.solid[targetingPos + i]) {
						CellEmitter.get(targetingPos + i).burst(ElmoParticle.FACTORY, 5);
						if (Dungeon.level.water[targetingPos + i]) {
							GameScene.add(Blob.seed(targetingPos + i, 2, Fire.class));
						} else {
							GameScene.add(Blob.seed(targetingPos + i, 8, Fire.class));
						}

						Char target = Actor.findChar(targetingPos + i);
						if (target != null && target != this) {
							Buff.affect(target, Burning.class).reignite(target);
							if (target == Dungeon.hero){
								Statistics.questScores[1] -= 200;
							}
						}
					}
				}
				Sample.INSTANCE.play(Assets.Sounds.BURNING);
			}

			targetingPos = -1;
			rangedCooldown = chessRepeatCooldown(Random.NormalIntRange( 3, 5 ));
		}

		@Override
		public int attackSkill(Char target) {
			if (!summonedALly) {
				return 15;
			} else {
				return super.attackSkill(target);
			}
		}

		@Override
		public int damageRoll() {
			if (!summonedALly) {
				return Random.NormalIntRange(10, 12);
			} else {
				return super.damageRoll();
			}
		}

		@Override
		protected void meleeProc(Char enemy, int damage) {
			//no fiery on-hit unless it is an ally summon
			if (summonedALly) {
				super.meleeProc(enemy, damage);
			}
		}

		@Override
		public void die(Object cause) {
			super.die(cause);
			if (alignment == Alignment.ENEMY) {
				Dungeon.level.drop( new Embers(), pos ).sprite.drop();
				//assign score here as player may choose to keep the embers
				Statistics.questScores[1] += 2000;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.fadeOut(1f, new Callback() {
							@Override
							public void call() {
								if (Dungeon.level != null) {
									Dungeon.level.playLevelMusic();
								}
							}
						});
					}
				});
			}
		}

		@Override
		public boolean reset() {
			return !summonedALly;
		}

		@Override
		public String description() {
			String desc = super.description();

			if (summonedALly){
				desc += " " + Messages.get(this, "desc_ally");
			} else {
				desc += " " + Messages.get(this, "desc_boss");
			}

			return desc;
		}

		private static final String TARGETING_POS = "targeting_pos";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TARGETING_POS, targetingPos);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			targetingPos = bundle.getInt(TARGETING_POS);
		}
	}

	//not a miniboss, no ranged attack, otherwise a newborn elemental
	public static class AllyNewBornElemental extends NewbornFireElemental {

		{
			rangedCooldown = Integer.MAX_VALUE;

			properties.remove(Property.MINIBOSS);
		}

	}
	
	public static class FrostElemental extends Elemental {
		
		{
			spriteClass = ElementalSprite.Frost.class;
			
			loot = PotionOfFrost.class;
			lootChance = 1/8f;
			
			properties.add( Property.ICY );
			
			harmfulBuffs.add( Burning.class );
		}

		public static final int CHESS_FROST_RAY_CD = 6;
		private int frostRayCd = 0;
		private int frostCastCount = 0;

		@Override
		protected boolean chessElementalRanged() {
			return true;
		}

		@Override
		public void advanceChessOpening(int turns) {
			super.advanceChessOpening(turns);
			frostRayCd = Math.max(0, frostRayCd - turns);
		}

		@Override
		protected boolean act() {
			if (chessUnit != null && dueling && Dungeon.level != null) {
				if (frostRayCd > 0 && !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
					frostRayCd--;
				}
				if (frostRayCd <= 0 && !chessActiveBlocked() && state == HUNTING && enemy != null && enemy.isAlive()) {
					int star = chessStar();
					frostRayCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, CHESS_FROST_RAY_CD);
					if (star >= 3 && frostCastCount >= 3) {
						// 三星每释放三次主动技能，下次释放改为爆发寒冷强光，冰冻场上所有敌人 2 回合
						frostCastCount = 0;
						if (sprite != null && sprite.visible) {
							sprite.showStatus(CharSprite.POSITIVE, "寒冷强光!");
						}
						Sample.INSTANCE.play(Assets.Sounds.TELEPORT, 1f, 1.4f);
						for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
							if (m != null && m.isAlive() && isChessOpponent(m)) {
								Buff.prolong(m, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class, 2f);
							}
						}
					} else {
						if (star >= 3) frostCastCount++;
						if (sprite != null && sprite.visible) {
							sprite.showStatus(CharSprite.POSITIVE, "冰冻射线!");
						}
						Char tgt = enemy;
						boolean hadChill = tgt.buff(Chill.class) != null;
						Buff.prolong(tgt, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class, 1f);
						if (hadChill && tgt.isAlive()) {
							int base = star >= 3 ? Random.NormalIntRange(9, 21)
									: star == 2 ? Random.NormalIntRange(7, 18)
									: Random.NormalIntRange(5, 12);
							int dmg = chessUnit.kit != null ? chessUnit.kit.amplifySpell(this, base) : base;
							tgt.trueDamageFloat = true;
							try {
								tgt.damage(dmg, new com.shatteredpixel.shatteredpixeldungeon.ChessKit.ChessMagicDamage(duelTeam));
							} finally {
								tgt.trueDamageFloat = false;
							}
						}
					}
					spend(TICK);
					return true;
				}
			}
			return super.act();
		}

		private static final String FROST_RAY_CD = "frost_elem_ray_cd";
		private static final String FROST_CAST_CNT = "frost_elem_cast_cnt";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(FROST_RAY_CD, frostRayCd);
			bundle.put(FROST_CAST_CNT, frostCastCount);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			frostRayCd = bundle.contains(FROST_RAY_CD) ? bundle.getInt(FROST_RAY_CD) : 0;
			frostCastCount = bundle.contains(FROST_CAST_CNT) ? bundle.getInt(FROST_CAST_CNT) : 0;
		}
		
		@Override
		protected void meleeProc( Char enemy, int damage ) {
			if (chessUnit != null) {
				int star = chessStar();
				float chance = star >= 3 ? 0.70f : star == 2 ? 0.50f : 0.33f;
				if (Random.Float() < chance || Dungeon.level.water[enemy.pos]) {
					Freezing.freeze( enemy.pos );
					if (enemy.isAlive()) {
						Buff.prolong( enemy, Chill.class, star >= 3 ? 8f : star == 2 ? 5f : 3f );
					}
					if (enemy.sprite != null && enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
				}
				return;
			}
			if (Random.Int( 3 ) == 0 || Dungeon.level.water[enemy.pos]) {
				Freezing.freeze( enemy.pos );
				if (enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
			}
		}
		
		@Override
		protected void rangedProc( Char enemy ) {
			Freezing.freeze( enemy.pos );
			if (chessUnit != null && enemy.isAlive()) {
				int star = chessStar();
				Buff.prolong( enemy, Chill.class, star >= 3 ? 8f : star == 2 ? 5f : 3f );
			}
			if (enemy.sprite != null && enemy.sprite.visible) Splash.at( enemy.sprite.center(), sprite.blood(), 5);
		}
	}
	
	public static class ShockElemental extends Elemental {
		
		{
			spriteClass = ElementalSprite.Shock.class;
			
			loot = ScrollOfRecharging.class;
			lootChance = 1/4f;
			
			properties.add( Property.ELECTRIC );
		}
		
		@Override
		protected void meleeProc( Char enemy, int damage ) {
			ArrayList<Char> affected = new ArrayList<>();
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			Shocking.arc( this, enemy, 2, affected, arcs );
			
			if (!Dungeon.level.water[enemy.pos]) {
				affected.remove( enemy );
			}
			
			float ratio = chessUnit != null
					? (chessStar() >= 3 ? 0.70f : chessStar() == 2 ? 0.50f : 0.35f)
					: 0.4f;
			for (Char ch : affected) {
				if (chessUnit != null && !isChessOpponent( ch )) continue;
				dealChessSkillDamage( ch, Math.round( damage * ratio ), new Shocking() );
				if (ch == Dungeon.hero && !ch.isAlive()){
					Badges.validateDeathFromEnemyMagic();
					Dungeon.fail(this);
					GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", name())) );
				}
			}

			boolean visible = sprite.visible || enemy.sprite.visible;
			for (Char ch : affected){
				if (ch.sprite.visible) visible = true;
			}

			if (visible) {
				sprite.parent.addToFront(new Lightning(arcs, null));
				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
			}
		}
		
		@Override
		protected void rangedProc( Char enemy ) {
			float dur = chessUnit != null
					? (chessStar() >= 3 ? 8f : chessStar() == 2 ? 5f : 3f)
					: Blindness.DURATION/2f;
			Buff.affect( enemy, Blindness.class, dur );
			if (enemy == Dungeon.hero) {
				GameScene.flash(0x80FFFFFF);
			}
		}
	}
	
	public static class ChaosElemental extends Elemental {
		
		{
			spriteClass = ElementalSprite.Chaos.class;
			
			loot = ScrollOfTransmutation.class;
			lootChance = 1f;
		}
		
		//==================== 绝命精英「史诗级加强」（2026-11-06 玩家口径） ====================
		//生命 +30 / 免疫元素伤害 / 30% 魔法伤害减免

		@Override
		protected void onEliteBoost(){
			HT += 30;
			HP += 30;
		}

		/** 元素伤害源：火 / 毒 / 电 / 冰（与 BossAffixFuncs.damageType 同桶口径）。 */
		private boolean isElementSource( Object src ){
			return src != null && (src instanceof Burning
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost);
		}

		@Override
		public void damage( int dmg, Object src ){
			if (eliteBoosted && dmg > 0){
				if (isElementSource( src )){
					if (sprite != null) {
						sprite.showStatus( CharSprite.POSITIVE, Messages.get( Char.class, "immune" ) );
					}
					return;
				}
				if (src != null && com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains( src.getClass() )){
					dmg = Math.max( 1, Math.round( dmg * 0.7f ) );
				}
			}
			super.damage( dmg, src );
		}

		@Override
		protected void meleeProc( Char enemy, int damage ) {
			Ballistica aim = new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET);
			//TODO shortcutting the fx seems fine for now but may cause problems with new cursed effects
			//of course, not shortcutting it means actor ordering issues =S
			CursedWand.randomValidEffect(null, this, aim, false).effect(null, this, aim, false);
		}

		@Override
		protected void zap() {
			spendRangedAttack(1f);

			Invisibility.dispel(this);
			Char enemy = this.enemy;
			if (chessUnit != null && com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
					&& (enemy == null || !enemy.isAlive())) {
				rangedCooldown = chessRepeatCooldown(Random.NormalIntRange( 3, 5 ));
				return;
			}
			//skips accuracy check, always hits
			rangedProc( enemy );

			rangedCooldown = chessCastCooldown(Random.NormalIntRange( 3, 5 ));
		}

		@Override
		public void onZapComplete() {
			zap();
			//next(); triggers after wand effect
		}

		@Override
		protected void rangedProc( Char enemy ) {
			CursedWand.cursedZap(null, this, new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET), new Callback() {
				@Override
				public void call() {
					next();
				}
			});
		}
	}
	
	public static Class<? extends Elemental> random(){
		float altChance = 1/50f * RatSkull.exoticChanceMultiplier();
		if (Random.Float() < altChance){
			return ChaosElemental.class;
		}
		
		float roll = Random.Float();
		if (roll < 0.4f){
			return FireElemental.class;
		} else if (roll < 0.8f){
			return FrostElemental.class;
		} else {
			return ShockElemental.class;
		}
	}
}
