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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollTrickster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GhostSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class Ghost extends NPC {

	{
		spriteClass = GhostSprite.class;
		
		flying = true;

		WANDERING = new Wandering();
		state = WANDERING;

		//not actually large of course, but this makes the ghost stick to the exit room
		properties.add(Property.LARGE);
	}

	protected class Wandering extends Mob.Wandering{
		@Override
		protected int randomDestination() {
			int pos = super.randomDestination();
			//cannot wander onto heaps or the level exit
			if (Dungeon.level.heaps.get(pos) != null || pos == Dungeon.level.exit()){
				return -1;
			}
			return pos;
		}
	}

	@Override
	public Notes.Landmark landmark() {
		return Notes.Landmark.GHOST;
	}

	@Override
	protected boolean act() {
		if (Dungeon.hero.buff(AscensionChallenge.class) != null){
			die(null);
			Notes.remove( landmark() );
			return true;
		}
		return super.act();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}
	
	@Override
	public float speed() {
		return 0.5f;
	}
	
	@Override
	protected Char chooseEnemy() {
		return null;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//do nothing
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}
	
	@Override
	public boolean reset() {
		return true;
	}
	
	@Override
	public boolean interact(Char c) {
		sprite.turnTo( pos, c.pos );
		
		Sample.INSTANCE.play( Assets.Sounds.GHOST );

		if (c != Dungeon.hero){
			return super.interact(c);
		}

		//观察者模式（玩家口径 2026-10-31）：AI 自己接任务/领奖，全程不弹窗（弹窗会把自动跑局卡住）。
		boolean spectator = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;

		if (Quest.given) {
			if (Quest.weapon != null) {
				if (Quest.processed) {
					if (spectator) {
						aiTakeReward();
					} else {
						Game.runOnRenderThread(new Callback() {
							@Override
							public void call() {
								GameScene.show(new WndSadGhost(Ghost.this, Quest.type));
							}
						});
					}
				} else if (!spectator) {
					Game.runOnRenderThread(new Callback() {
						@Override
						public void call() {
							switch (Quest.type) {
								case 1:
								default:
									GameScene.show(new WndQuest(Ghost.this, Messages.get(Ghost.this, "rat_2")));
									break;
								case 2:
									GameScene.show(new WndQuest(Ghost.this, Messages.get(Ghost.this, "gnoll_2")));
									break;
								case 3:
									GameScene.show(new WndQuest(Ghost.this, Messages.get(Ghost.this, "crab_2")));
									break;
							}
						}
					});

				}
			}
		} else {
			Mob questBoss;
			String txt_quest;

			switch (Quest.type){
				case 1: default:
					questBoss = new FetidRat();
					txt_quest = Messages.get(this, "rat_1", Messages.titleCase(Dungeon.hero.name())); break;
				case 2:
					questBoss = new GnollTrickster();
					txt_quest = Messages.get(this, "gnoll_1", Messages.titleCase(Dungeon.hero.name())); break;
				case 3:
					questBoss = new GreatCrab();
					txt_quest = Messages.get(this, "crab_1", Messages.titleCase(Dungeon.hero.name())); break;
			}

			questBoss.pos = Dungeon.level.randomRespawnCell( this );

			//观察者模式：任务怪必须刷在英雄走得到的格子上 —— 刷进密门后/封死的小口袋，AI 永远追不到，
			//任务必然失败（玩家 2026-10-31「没有正常做悲伤幽灵的任务」）。重抽几次即可；普通模式不动。
			if (spectator) {
				for (int i = 0; i < 12 && questBoss.pos != -1; i++) {
					com.watabou.utils.PathFinder.buildDistanceMap( Dungeon.hero.pos, Dungeon.level.passable );
					if (com.watabou.utils.PathFinder.distance[questBoss.pos] != Integer.MAX_VALUE) break;
					questBoss.pos = Dungeon.level.randomRespawnCell( this );
				}
			}

			if (questBoss.pos != -1) {
				GameScene.add(questBoss);
				Quest.given = true;
				if (spectator) return true;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndQuest( Ghost.this, txt_quest ){
							@Override
							public void hide() {
								super.hide();
								Music.INSTANCE.fadeOut(1f, new Callback() {
									@Override
									public void call() {
										if (Dungeon.level != null) {
											Dungeon.level.playLevelMusic();
										}
									}
								});
							}
						} );
					}
				});
			} else if (spectator) {
				//刷不出任务怪（整层没有可刷的格子，极端情况）：也得把 given 置真。
				//交互本身**不消耗回合**，AI 下一拍还会再问一次 —— given 一直假就是无限循环、游戏冻住。
				Quest.given = true;
			}

		}

		return true;
	}

	/**
	 * 观察者模式：AI 自动领奖 —— 复刻 WndSadGhost.selectReward 的结算（附魔/鉴定/入包/告别/消失/完成），
	 * 只是不弹窗、不询问（弹窗会把自动跑局卡死）。
	 */
	public void aiTakeReward() {
		Item reward = pickQuestReward();
		if (reward == null) return;

		if (reward instanceof Weapon && Quest.enchant != null) {
			((Weapon) reward).enchant( Quest.enchant );
		} else if (reward instanceof Armor && Quest.glyph != null) {
			((Armor) reward).inscribe( Quest.glyph );
		}

		reward.identify( false );
		if (reward.doPickUp( Dungeon.hero )) {
			GLog.i( Messages.capitalize( Messages.get( Dungeon.hero, "you_now_have", reward.name() ) ) );
		} else {
			Dungeon.level.drop( reward, pos ).sprite.drop();
		}

		yell( Messages.get( WndSadGhost.class, "farewell" ) );
		die( null );
		Quest.complete();
	}

	/**
	 * 观察者模式的领奖口径（玩家 2026-10-31 确认）：
	 *   ① 优先领「力量需求在自己 ±1 之内」的那件（= 现在就能穿）；
	 *   ② 两件都合适 → **武器优先**；
	 *   ③ 两件都不在 ±1 内 → **仍领一件**，挑力量需求离自己最近的那件。
	 */
	private static Item pickQuestReward() {
		Item w = Quest.weapon, a = Quest.armor;
		if (w == null && a == null) return null;
		if (w == null) return a;
		if (a == null) return w;

		int str = Dungeon.hero == null ? 10 : Dungeon.hero.STR();
		int wDiff = Math.abs( ((Weapon) w).STRReq() - str );
		int aDiff = Math.abs( ((Armor) a).STRReq() - str );

		if (wDiff <= 1) return w;
		if (aDiff <= 1) return a;
		return wDiff <= aDiff ? w : a;
	}

	public static class Quest {
		
		private static boolean spawned;

		private static int type;

		private static boolean given;
		private static boolean processed;
		
		private static int depth;
		
		public static Weapon weapon;
		public static Armor armor;
		public static Weapon.Enchantment enchant;
		public static Armor.Glyph glyph;
		
		public static void reset() {
			spawned = false;
			
			weapon = null;
			armor = null;
			enchant = null;
			glyph = null;
		}
		
		private static final String NODE		= "sadGhost";
		
		private static final String SPAWNED		= "spawned";
		private static final String TYPE        = "type";
		private static final String GIVEN		= "given";
		private static final String PROCESSED	= "processed";
		private static final String DEPTH		= "depth";
		private static final String WEAPON		= "weapon";
		private static final String ARMOR		= "armor";
		private static final String ENCHANT		= "enchant";
		private static final String GLYPH		= "glyph";
		
		public static void storeInBundle( Bundle bundle ) {
			
			Bundle node = new Bundle();
			
			node.put( SPAWNED, spawned );
			
			if (spawned) {
				
				node.put( TYPE, type );
				
				node.put( GIVEN, given );
				node.put( DEPTH, depth );
				node.put( PROCESSED, processed );
				
				node.put( WEAPON, weapon );
				node.put( ARMOR, armor );

				if (enchant != null) {
					node.put(ENCHANT, enchant);
					node.put(GLYPH, glyph);
				}
			}
			
			bundle.put( NODE, node );
		}
		
		public static void restoreFromBundle( Bundle bundle ) {
			
			Bundle node = bundle.getBundle( NODE );

			if (!node.isNull() && (spawned = node.getBoolean( SPAWNED ))) {

				type = node.getInt(TYPE);
				given	= node.getBoolean( GIVEN );
				processed = node.getBoolean( PROCESSED );

				depth	= node.getInt( DEPTH );
				
				weapon	= (Weapon)node.get( WEAPON );
				armor	= (Armor)node.get( ARMOR );

				if (node.contains(ENCHANT)) {
					enchant = (Weapon.Enchantment) node.get(ENCHANT);
					glyph   = (Armor.Glyph) node.get(GLYPH);
				}
			} else {
				reset();
			}
		}
		
		@SuppressWarnings({"unchecked"})
		public static void spawn( SewerLevel level, Room room ) {
			//观察者模式（玩家口径 2026-10-31）：悲伤幽灵只出现在**前两层**，且必定出现。
			//两种任务怪各占一半 —— 任务类型在普通模式里由层数决定（depth-1），前两层只可能是
			//腐臭老鼠；随机分流才能让「老鼠打一走一」和「诡术师断视线勾引」两套策略都跑到。
			boolean spectator = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
			if (!spawned && (spectator
					? Dungeon.depth <= 2
					: (Dungeon.depth > 1 && Random.Int( 5 - Dungeon.depth ) == 0))) {
				
				Ghost ghost = new Ghost();
				do {
					ghost.pos = level.pointToCell(room.random());
				} while (ghost.pos == -1 || level.solid[ghost.pos] || !level.openSpace[ghost.pos] || ghost.pos == level.exit());
				level.mobs.add( ghost );
				
				spawned = true;
				//dungeon depth determines type of quest.
				//depth2=fetid rat, 3=gnoll trickster, 4=great crab
				type = spectator ? (Random.Int(2) == 0 ? 1 : 2) : Dungeon.depth-1;
				
				given = false;
				processed = false;
				depth = Dungeon.depth;

				//50%:tier2, 30%:tier3, 15%:tier4, 5%:tier5
				switch (Random.chances(new float[]{0, 0, 10, 6, 3, 1})){
					default:
					case 2: armor = new LeatherArmor(); break;
					case 3: armor = new MailArmor();    break;
					case 4: armor = new ScaleArmor();   break;
					case 5: armor = (Armor) Reflection.newInstance( Generator.pickArmorClass( 4 ) );   break;
				}
				//50%:tier2, 30%:tier3, 15%:tier4, 5%:tier5
				int wepTier = Random.chances(new float[]{0, 0, 10, 6, 3, 1});
				
				//特殊武器分支（50%）：成长之矛 25% / 塞尔达之剑 33%（仅花园解锁后参与） / 天狗魔术剑 其余。
				//2026-10-17 调整：成长之矛份额由 65% 降至 25%；新增塞尔达之剑；未解锁时其 33% 归天狗魔术剑。
				//（分支内随机抽取次数与旧实现一致：仍只掷 1 次，避免扰动下游种子流）
				if (Random.Float() < 0.5f){
					float zeldaChance = com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.class) ? 0.33f : 0f;
					float specialRoll = Random.Float();
					if (specialRoll < 0.25f){
						weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear();
					} else if (specialRoll < 0.25f + zeldaChance){
						weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword();
					//2026-10-27 电磁枪 / 粉色电磁枪：合计 25%，从天狗魔术剑的剩余份额里切出
					} else if (specialRoll >= 0.75f){
						weapon = specialRoll < 0.875f
								? new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun()
								: new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun();
					} else {
						weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword();
					}
				//死亡之刃：幽灵摇到 5 阶奖励时 50% 改写为死亡之刃
				} else if (wepTier == 5 && Random.Float() < 0.5f){
					weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DeathBlade();
				} else {
					weapon = (Weapon) Generator.random(Generator.wepTiers[wepTier - 1]);
				}

				//clear weapon's starting properties
				weapon.level(0);
				weapon.enchant(null);
				weapon.cursed = false;

				//50%:+0, 30%:+1, 15%:+2, 5%:+3
				float itemLevelRoll = Random.Float();
				int itemLevel;
				if (itemLevelRoll < 0.5f){
					itemLevel = 0;
				} else if (itemLevelRoll < 0.8f){
					itemLevel = 1;
				} else if (itemLevelRoll < 0.95f){
					itemLevel = 2;
				} else {
					itemLevel = 3;
				}
				weapon.upgrade(itemLevel);
				armor.upgrade(itemLevel);

				// 20% base chance to be enchanted, stored separately so status isn't revealed early
				//we generate first so that the outcome doesn't affect the number of RNG rolls
				enchant = Weapon.Enchantment.randomFor( weapon );
				glyph = Armor.Glyph.random();

				float enchantRoll = Random.Float();
				if (enchantRoll > 0.2f * ParchmentScrap.enchantChanceMultiplier()){
					enchant = null;
					glyph = null;
				}

				//词条挑战：事件奖励必出词条（escalation=0.4，3 条以上的概率略降；非词条模式静默跳过）
				AffixRoller.tryAffix(weapon, false, 0.4f);
				AffixRoller.tryAffix(armor, false, 0.4f);

			}
		}
		
		public static void process() {
			if (spawned && given && !processed && (depth == Dungeon.depth)) {
				GLog.n( Messages.get(Ghost.class, "find_me") );
				Sample.INSTANCE.play( Assets.Sounds.GHOST );
				processed = true;
				Statistics.questScores[0] += 1000;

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

		public static boolean active(){
			return spawned && given && !processed && depth == Dungeon.depth;
		}

		/** 任务是否已被接下（观察者模式的 AI 领奖/接受任务判据用）。 */
		public static boolean given(){
			return spawned && given;
		}
		
		public static void complete() {
			weapon = null;
			armor = null;
			
			Notes.remove( Notes.Landmark.GHOST );
		}

		public static boolean processed(){
			return spawned && processed;
		}
		
		public static boolean completed(){
			return processed() && weapon == null && armor == null;
		}
	}
}
