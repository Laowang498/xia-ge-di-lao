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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.NecromancerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Necromancer extends Mob {
	
	{
		spriteClass = NecromancerSprite.class;
		
		HP = HT = 40;
		defenseSkill = 14;
		
		EXP = 7;
		maxLvl = 14;
		
		loot = PotionOfHealing.class;
		lootChance = 0.2f; //see lootChance()
		
		properties.add(Property.UNDEAD);
		
		HUNTING = new Hunting();
	}
	
	public boolean summoning = false;
	public int summoningPos = -1;
	
	protected boolean firstSummon = true;
	
	private NecroSkeleton mySkeleton;
	private int storedSkeletonID = -1;

	@Override
	protected boolean act() {
		if (summoning && (state != HUNTING || chessActiveBlocked())){
			summoning = false;
			if (sprite instanceof NecromancerSprite) ((NecromancerSprite) sprite).cancelSummoning();
		}
		return super.act();
	}

	@Override
	public void aggro(Char ch) {
		super.aggro(ch);
		if (mySkeleton != null && mySkeleton.isAlive()
				&& Dungeon.level.mobs.contains(mySkeleton)
				&& mySkeleton.alignment == alignment){
			mySkeleton.aggro(ch);
		}
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}
	
	@Override
	public float lootChance() {
		return super.lootChance() * ((6f - Dungeon.LimitedDrops.NECRO_HP.count) / 6f);
	}
	
	@Override
	public Item createLoot(){
		Dungeon.LimitedDrops.NECRO_HP.count++;
		return super.createLoot();
	}
	
	@Override
	public void die(Object cause) {
		if (storedSkeletonID != -1){
			Actor ch = Actor.findById(storedSkeletonID);
			storedSkeletonID = -1;
			if (ch instanceof NecroSkeleton){
				mySkeleton = (NecroSkeleton) ch;
			}
		}
		
		if (mySkeleton != null && mySkeleton.isAlive() && mySkeleton.alignment == alignment){
			mySkeleton.die(null);
		}
		
		super.die(cause);
	}

	@Override
	protected boolean canAttack(Char enemy) {
		return chessActiveBlocked() && super.canAttack(enemy);
	}

	private static final String SUMMONING = "summoning";
	private static final String FIRST_SUMMON = "first_summon";
	private static final String SUMMONING_POS = "summoning_pos";
	private static final String MY_SKELETON = "my_skeleton";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( SUMMONING, summoning );
		bundle.put( FIRST_SUMMON, firstSummon );
		if (summoning){
			bundle.put( SUMMONING_POS, summoningPos);
		}
		if (mySkeleton != null){
			bundle.put( MY_SKELETON, mySkeleton.id() );
		} else if (storedSkeletonID != -1){
			bundle.put( MY_SKELETON, storedSkeletonID );
		}
	}
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		summoning = bundle.getBoolean( SUMMONING );
		if (bundle.contains(FIRST_SUMMON)) firstSummon = bundle.getBoolean(FIRST_SUMMON);
		if (summoning){
			summoningPos = bundle.getInt( SUMMONING_POS );
		}
		if (bundle.contains( MY_SKELETON )){
			storedSkeletonID = bundle.getInt( MY_SKELETON );
		}
	}
	
	public void onZapComplete(){
		if (mySkeleton == null || mySkeleton.sprite == null || !mySkeleton.isAlive()){
			return;
		}
		
		//heal skeleton first
		if (mySkeleton.HP < mySkeleton.HT){

			if (sprite.visible || mySkeleton.sprite.visible) {
				sprite.parent.add(new Beam.HealthRay(sprite.center(), mySkeleton.sprite.center()));
				Sample.INSTANCE.play( Assets.Sounds.RAY );
			}
			
			int healAmt = Math.min( mySkeleton.HT / 5, mySkeleton.HT - mySkeleton.HP );
			mySkeleton.HP = Math.min(mySkeleton.HP + mySkeleton.HT/5, mySkeleton.HT);
			if (chessUnit != null) {
				com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, mySkeleton, healAmt);
			} else if (mySkeleton.sprite.visible) {
				mySkeleton.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( mySkeleton.HT/5 ), FloatingText.HEALING );
			}
			if (healAmt > 0) {
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport( this, mySkeleton, healAmt, true );
			}
			
		//otherwise give it adrenaline
		} else if (mySkeleton.buff(Adrenaline.class) == null) {

			if (sprite.visible || mySkeleton.sprite.visible) {
				sprite.parent.add(new Beam.HealthRay(sprite.center(), mySkeleton.sprite.center()));
				Sample.INSTANCE.play( Assets.Sounds.RAY );
			}
			
			Buff.affect(mySkeleton, Adrenaline.class, 3f);
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		}
		
		next();
	}

	public void summonMinion(){
		Char existing = Actor.findChar(summoningPos);
		if ((existing != null && existing != mySkeleton) || !Dungeon.level.passable[summoningPos]) {

			int pushPos = pos;
			for (int c : PathFinder.NEIGHBOURS8) {
				if (Actor.findChar(summoningPos + c) == null
						&& Dungeon.level.passable[summoningPos + c]
						&& (Dungeon.level.openSpace[summoningPos + c] || !hasProp(Actor.findChar(summoningPos), Property.LARGE))
						&& Dungeon.level.trueDistance(pos, summoningPos + c) > Dungeon.level.trueDistance(pos, pushPos)) {
					pushPos = summoningPos + c;
				}
			}

			//push enemy, or wait a turn if there is no valid pushing position
			if (pushPos != pos) {

				Char ch = Actor.findChar(summoningPos);
				//no push if char is immovable, move our skeleton instead
				if (ch == null || Char.hasProp(ch, Property.IMMOVABLE)
						|| (ch instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) ch))) {
					summoningPos = pushPos;
				} else {
					Actor.add(new Pushing(ch, ch.pos, pushPos));

					ch.pos = pushPos;
					Dungeon.level.occupyCell(ch);
				}

			} else {

				//attempt to damage the blocker in addition to waiting
				Char blocker = Actor.findChar(summoningPos);
				if (blocker != null && blocker.alignment != alignment){
					blocker.damage( Random.NormalIntRange(2, 10), new SummoningBlockDamage() );
					if (blocker == Dungeon.hero && !blocker.isAlive()){
						Badges.validateDeathFromEnemyMagic();
						Dungeon.fail(this);
						GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", name())) );
					}
				}

				spend(TICK);
				return;
			}
		}

		summoning = firstSummon = false;

		if (mySkeleton == null || !mySkeleton.isActive()) {
			mySkeleton = new NecroSkeleton();
			mySkeleton.pos = summoningPos;
			//地牢对弈：骷髅继承召唤者阵营，避免按距离并入到最近的敌方棋子
			mySkeleton.inheritChessFrom( this, true );
			//2026-12-10 地牢之奕：棋局召唤时记录召唤者，骷髅任意死因死亡 → 召唤者麻痹 3 回合
			if (mySkeleton.chessUnit != null) {
				mySkeleton.chessOwnerId = id();
			}
			GameScene.add(mySkeleton);
			Dungeon.level.occupyCell(mySkeleton);
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);

			for (Buff b : buffs()){
				if (b.revivePersists) {
					Buff.affect(mySkeleton, b.getClass());
				}
			}
		} else {
			ScrollOfTeleportation.appear(mySkeleton, summoningPos);
		}
		((NecromancerSprite)sprite).finishSummoning();
	}

	public static class SummoningBlockDamage{}
	
	private class Hunting extends Mob.Hunting{
		
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (chessActiveBlocked()) return super.act(enemyInFOV, justAlerted);
			enemySeen = enemyInFOV;

			if (enemySeen){
				target = enemy.pos;
			}
			
			if (storedSkeletonID != -1){
				Actor ch = Actor.findById(storedSkeletonID);
				storedSkeletonID = -1;
				if (ch instanceof NecroSkeleton){
					mySkeleton = (NecroSkeleton) ch;
				}
			}
			
			if (summoning){
				summonMinion();
				return true;
			}
			
			if (mySkeleton != null &&
					(!mySkeleton.isAlive()
					|| !Dungeon.level.mobs.contains(mySkeleton)
					|| mySkeleton.alignment != alignment)){
				mySkeleton = null;
			}
			
			//if enemy is seen, and enemy is within range, and we have no skeleton, summon a skeleton!
			if (enemySeen && Dungeon.level.distance(pos, enemy.pos) <= 4 && mySkeleton == null){
				
				summoningPos = -1;

				//we can summon around blocking terrain, but not through it, except unlocked doors
				boolean[] passable = BArray.not(Dungeon.level.solid, null);
				BArray.or(Dungeon.level.passable, passable, passable);
				PathFinder.buildDistanceMap(pos, passable, Dungeon.level.distance(pos, enemy.pos)+3);

				for (int c : PathFinder.NEIGHBOURS8){
					if (Actor.findChar(enemy.pos+c) == null
							&& PathFinder.distance[enemy.pos+c] != Integer.MAX_VALUE
							&& Dungeon.level.passable[enemy.pos+c]
							&& (!hasProp(Necromancer.this, Property.LARGE) || Dungeon.level.openSpace[enemy.pos+c])
							&& fieldOfView[enemy.pos+c]
							&& Dungeon.level.trueDistance(pos, enemy.pos+c) < Dungeon.level.trueDistance(pos, summoningPos)){
						summoningPos = enemy.pos+c;
					}
				}
				
				if (summoningPos != -1){
					
					summoning = true;
					sprite.zap( summoningPos );

					if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[summoningPos]){
						Dungeon.hero.interrupt();
					}
					
					spend( firstSummon ? TICK : 2*TICK );
				} else {
					//wait for a turn
					spend(TICK);
				}
				
				return true;
			//otherwise, if enemy is seen, and we have a skeleton...
			} else if (enemySeen && mySkeleton != null){
				
				spend(TICK);

				boolean teleporting = false;
				//teleport our skeleton to the enemy if..
				//we can't see it
				if (!fieldOfView[mySkeleton.pos]){
					teleporting = true;

				//it has a relatively long path to reach the hero (e.g. it's blocked in a tunnelway)
				} else if (!mySkeleton.canAttack(enemy)){
					PathFinder.Path skelePath = Dungeon.findPath(mySkeleton, enemy.pos, Dungeon.level.passable, fieldOfView, true);

					if (skelePath == null ||
							(skelePath.size() > 2*Dungeon.level.distance(pos, enemy.pos)
							&& skelePath.size() >= 4)){
						teleporting = true;
					}
				}

				if (teleporting){

					//teleport them to the closest spot next to the enemy that can be seen
					if (!Dungeon.level.adjacent(mySkeleton.pos, enemy.pos)){
						int telePos = -1;
						for (int c : PathFinder.NEIGHBOURS8){
							if (Actor.findChar(enemy.pos+c) == null
									&& Dungeon.level.passable[enemy.pos+c]
									&& fieldOfView[enemy.pos+c]
									&& (Dungeon.level.openSpace[enemy.pos+c] || !Char.hasProp(mySkeleton, Property.LARGE))
									&& Dungeon.level.trueDistance(pos, enemy.pos+c) < Dungeon.level.trueDistance(pos, telePos)){
								telePos = enemy.pos+c;
							}
						}
						
						if (telePos != -1){

							if (sprite != null && sprite.visible) {
								summoning = true;
								summoningPos = telePos;
								sprite.zap(telePos);
								if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[summoningPos]) {
									Dungeon.hero.interrupt();
								}
								spend(TICK); //2 ticks total, it can't be the first summon
							}
						}
					}
					
					return true;
					
				} else {
					
					//zap skeleton
					if (mySkeleton.HP < mySkeleton.HT || mySkeleton.buff(Adrenaline.class) == null) {
						if (sprite != null && sprite.visible){
							sprite.zap(mySkeleton.pos);
							return false;
						} else {
							onZapComplete();
						}
					}
					
				}
				
				return true;
				
			//otherwise, default to regular hunting behaviour
			} else {
				return super.act(enemyInFOV, justAlerted);
			}
		}
	}
	
	public static class NecroSkeleton extends Skeleton {

		/** 2026-12-10 地牢之奕：召唤者 id（仅棋局召唤时写入，-1 = 非棋局/旧行为），骷髅死亡时反噬召唤者。 */
		public static final String CHESS_OWNER_ID = "chess_owner_id";
		public int chessOwnerId = -1;

		{
			state = WANDERING;

			spriteClass = NecroSkeletonSprite.class;

			//no loot or exp
			maxLvl = -5;

			//20/25 health to start
			HP = 20;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CHESS_OWNER_ID, chessOwnerId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			chessOwnerId = bundle.contains(CHESS_OWNER_ID) ? bundle.getInt(CHESS_OWNER_ID) : -1;
		}

		@Override
		public void die(Object cause) {
			//2026-12-10 地牢之奕：召唤的骷髅任意死因死亡 → 存活的召唤者麻痹 3 回合；
			//召唤者已死亡（如亡灵法师死亡反杀骷髅）不触发；非棋局召唤（ownerId=-1）不触发。
			if (chessOwnerId != -1) {
				Actor found = Actor.findById(chessOwnerId);
				if (found instanceof Mob && ((Mob) found).isAlive() && ((Mob) found).chessUnit != null) {
					Mob owner = (Mob) found;
					Buff.prolong(owner, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, 3f);
					if (owner.sprite != null && owner.sprite.visible) {
						owner.sprite.showStatus(CharSprite.NEUTRAL, "麻痹");
					}
				}
				chessOwnerId = -1;
			}
			super.die(cause);
		}

		@Override
		public float spawningWeight() {
			return 0;
		}

		public static class NecroSkeletonSprite extends SkeletonSprite{
			
			public NecroSkeletonSprite(){
				super();
				brightness(0.75f);
			}
			
			@Override
			public void resetColor() {
				super.resetColor();
				brightness(0.75f);
			}
		}
		
	}
}
