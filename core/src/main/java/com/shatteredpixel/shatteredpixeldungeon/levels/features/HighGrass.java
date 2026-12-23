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

package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PotatoFound;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeadCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SandalsOfNature;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Berry;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Potato;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class HighGrass {
	
	//prevents items dropped from grass, from trampling that same grass.
	//yes this is a bit ugly, oh well.
	private static boolean freezeTrample = false;

	public static void trample( Level level, int pos ) {
		
		if (freezeTrample) return;
		
		Char ch = Actor.findChar(pos);

		//猎头蟹·女猎手变体：不会踩踏草丛（草保持原样，不压草、不触发踩草附带判定）
		if (ch instanceof HeadCrab && ((HeadCrab) ch).variant() == HeadCrab.Variant.HUNTRESS) {
			return;
		}

		//传奇天赋·根系感知：敌人踩踏草丛时，英雄获得它的视野 10 回合
		if (ch != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onEnemyTrampledGrass( ch );
		}

		//元素精灵·丛林之隐：完全照抄女猎手被动——高草只留下犁痕、犁痕草不再处理（草丛不被摧毁）
		boolean elfJungle = ch instanceof Hero && ((Hero) ch).isClassOrMeta( HeroClass.ELEMENTAL_ELF )
				&& ((Hero) ch).hasTalent(Talent.EF_JUNGLE);

		if (level.map[pos] == Terrain.FURROWED_GRASS){
			if (ch instanceof Hero && ((Hero) ch).heroClass == HeroClass.HUNTRESS){
				//Do nothing
				freezeTrample = true;
			} else if (elfJungle){
				//元素精灵：犁痕草同样不再处理（与女猎手一致），并维持丛林之隐隐身
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ensureJungleStealth( (Hero) ch );
				freezeTrample = true;
			} else {
				Level.set(pos, Terrain.GRASS);
			}
			
		} else {
			if (ch instanceof Hero && ((Hero) ch).heroClass == HeroClass.HUNTRESS){
				if(((Hero) ch).hasTalent(Talent.BARKSKIN)){
					Barkskin.conditionallyAppend(ch, (((Hero) ch).lvl* ((Hero) ch).pointsInTalent(Talent.BARKSKIN))/3, 1 );
				}
				Level.set(pos, Terrain.FURROWED_GRASS);
				freezeTrample = true;
			} else if (elfJungle){
				//元素精灵：高草→犁痕草（不摧毁），并维持丛林之隐隐身
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ensureJungleStealth( (Hero) ch );
				Level.set(pos, Terrain.FURROWED_GRASS);
				freezeTrample = true;
			} else {
				Level.set(pos, Terrain.GRASS);
			}
			
			int naturalismLevel = 0;
				
				if (ch != null) {
					SandalsOfNature.Naturalism naturalism = ch.buff( SandalsOfNature.Naturalism.class );
				if (naturalism != null) {
					if (!naturalism.isCursed()) {
						naturalismLevel = naturalism.itemLevel() + 1;
						naturalism.charge();
					} else {
						naturalismLevel = -1;
					}
				}

				//berries try to drop on floors 2/3/4/6/7/8, to a max of 4/6
				if (ch instanceof Hero && ((Hero) ch).hasTalent(Talent.NATURES_BOUNTY)){
					int berriesAvailable = 2 + 2*((Hero) ch).pointsInTalent(Talent.NATURES_BOUNTY);

					Talent.NatureBerriesDropped dropped = Buff.affect(ch, Talent.NatureBerriesDropped.class);
					berriesAvailable -= dropped.count();

					if (berriesAvailable > 0) {
						int targetFloor = 2 + 2 * ((Hero) ch).pointsInTalent(Talent.NATURES_BOUNTY);
						targetFloor -= berriesAvailable;
						targetFloor += (targetFloor >= 5) ? 3 : 2;

						//If we're behind: 1/10, if we're on page: 1/30, if we're ahead: 1/90
						boolean droppingBerry = false;
						if (Dungeon.depth > targetFloor) droppingBerry = Random.Int(10) == 0;
						else if (Dungeon.depth == targetFloor) droppingBerry = Random.Int(30) == 0;
						else if (Dungeon.depth < targetFloor) droppingBerry = Random.Int(90) == 0;

						if (droppingBerry) {
							dropped.countUp(1);
							level.drop(new Berry(), pos).sprite.drop();
						}
					}

				}

				// 土豆：大力士踩草丛有概率找到土豆，每层至多3/5个（蜕变秘卷：其他职业获得该天赋后同样生效）
				if (ch instanceof Hero && ((Hero) ch).isClassOrMeta( HeroClass.STRONGMAN )
						&& ((Hero) ch).hasTalent(Talent.SM_POTATO)){
					Hero hero = (Hero) ch;
					int potatoesAvailable = 1 + 2*hero.pointsInTalent(Talent.SM_POTATO); //3/5

					PotatoFound found = Buff.affect(hero, PotatoFound.class);
					if (found.count() < potatoesAvailable && Random.Int(10) == 0) {
						found.countUp(1);
						level.drop(new Potato(), pos).sprite.drop();
						GLog.p( Messages.get(Potato.class, "found") );
					}
				}
			}

			//grass gives 1/3 the normal amount of loot in fungi level
			if (Dungeon.level instanceof MiningLevel
					&& Blacksmith.Quest.Type() == Blacksmith.Quest.FUNGI
					&& Random.Int(3) != 0){
				naturalismLevel = -1;
			}
			
			if (naturalismLevel >= 0) {
				//亡灵术士女巫：药水大师（草丛掉落种子概率提升，+1 小幅度 +2 中幅度）
				naturalismLevel += com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.grassSeedBonus(
						ch instanceof Hero ? (Hero) ch : null);

				// Seed, scales from 1/25 to 1/9
				float lootChance = 1/(25f - naturalismLevel*4f);

				//元素精灵·素食之胃 +2：草丛种子掉落概率 +5%
				lootChance *= com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs
						.seedDropMultiplier( ch instanceof Hero ? (Hero) ch : null );


				//传奇天赋·食用种子 / 食人花：种子掉率各 +5%
				if (ch == Dungeon.hero){
					lootChance *= com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
							.seedDropMultiplier();
				}

				//观察者模式（AI模式）：种子掉率 +20%（玩家口径 2026-10-28「新增AI模式种子掉落率+20%」）
				//只加在这一处：草丛踩掉种子是全工程唯一的「掉率」概念，怪身上必掉的种子（蛇/雪地哥布林等
				//loot=SEED）本来就是 100%，乘了也没意义。主模式一个字节都不变。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
					lootChance *= 1.2f;
				}

				// absolute max drop rate is ~1/6.5 with footwear of nature, ~1/18 without
				lootChance *= PetrifiedSeed.grassLootMultiplier();

				//vault level spawns significantly fewer seeds from grass
				if (Dungeon.level instanceof VaultLevel){
					lootChance /= 3;
				}

				if (Random.Float() < lootChance) {
					if (Random.Float() < PetrifiedSeed.stoneInsteadOfSeedChance()) {
						level.drop(Generator.randomUsingDefaults(Generator.Category.STONE), pos).sprite.drop();
					} else {
						//元素精灵·木灵专精：10% 概率改为腐莓触手之种（仅木灵专精可获得）
						Item seed = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs
								.woodSpiritGrassSeed( ch instanceof Hero ? (Hero) ch : null );
						if (seed == null) seed = Generator.random(Generator.Category.SEED);
						level.drop(seed, pos).sprite.drop();
					}
				}
				
				// Dew, scales from 1/6 to 1/4
				lootChance = 1/(6f -naturalismLevel/2f);

				//grassy levels spawn half as much dew
			if (Dungeon.level != null && Dungeon.level.feeling == Level.Feeling.GRASS){
				lootChance /= 2;
			}

			//元素精灵·珍馐蜜露：露水掉落概率提升 15%/30%
			lootChance *= com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.dewDropMultiplier( ch instanceof Hero ? (Hero) ch : null );

			//词条挑战：露水掉落率（仅神器可刷）
			if (ch == Dungeon.hero){
				lootChance *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.dewDropMultiplier();
			}

			//宝可梦模式：露珠掉落率 +15%
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
				lootChance *= 1.15f;
			}

				if (Random.Float() < lootChance) {
					level.drop(new Dewdrop(), pos).sprite.drop();
				}
			}

			//传奇天赋：樱桃炸弹——踩踏草丛有 2% 概率掉落炸弹（仅英雄）
			if (ch == Dungeon.hero
					&& Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.CHERRY_BOMB)
					&& Random.Float() < 0.02f){
				level.drop(new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb(), pos).sprite.drop();
			}

			if (ch != null) {
				Camouflage.activate(ch, ch.glyphLevel(Camouflage.class));
			}
			
		}
		
		freezeTrample = false;
		
		if (ShatteredPixelDungeon.scene() instanceof GameScene) {
			GameScene.updateMap(pos);
			
			CellEmitter.get(pos).burst(LeafParticle.LEVEL_SPECIFIC, 4);
			if (Dungeon.level.heroFOV[pos]) Dungeon.observe();
		}
	}
}
