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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.JianxianCookedShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.DocumentPage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsDialogue;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsItem;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;

public class Heap implements Bundlable {
	
	public enum Type {
		HEAP,
		FOR_SALE,
		CHEST,
		LOCKED_CHEST,
		CRYSTAL_CHEST,
		TOMB,
		SKELETON,
		REMAINS,
		//墓碑式互动装饰：土堆（不占格、不作为 Actor；点它需铁铲挖掘；炸弹可炸开）
		//枚举值必须追加在末尾——type 以枚举名存档，旧档读取不受影响
		DIRT_MOUND,
		//特殊事件：会瞬移的淡紫色宝箱（玩家开箱时瞬移逃走；可用炸弹/冰冻/锁链/遇水破解）
		PURPLE_CHEST,
		//次级BOSS房装饰墓碑（不可互动）：只作贴图与「墓碑砸击」的落点标记，点它没有任何效果。
		//枚举值必须追加在末尾——type 以枚举名存档，旧档读取不受影响
		TOMBSTONE
	}
	public Type type = Type.HEAP;
	
	public int pos = 0;
	
	public ItemSprite sprite;
	public boolean seen = false;
	public boolean haunted = false;
	public boolean enlightenedChest = false; //启迪的宝藏：开箱时守护的石象索敌玩家
	public boolean autoExplored = false; //used to determine if this heap should count for exploration bonus
	public boolean hidden = false; //sets alpha to 15%
	/** 成就奖励·精灵救世主：本商店随机免费用品标记（价格视作 0；随关卡存档持久化） */
	public boolean shopFree = false;
	/** 2026-10-25 魅力·商人讨价还价：该在售商品已打 75 折（随关卡存档持久化） */
	public boolean bargainDiscounted = false;
	
	//=========== 土堆装饰（Type.DIRT_MOUND）专用状态 ===========
	/** 埋藏奖励是否已确定（预掷；探地卷轴揭示 / 首次挖掘 / 炸开时确定，持久化） */
	public boolean dirtMoundRolled = false;
	/** 是否已被探地卷轴揭示（揭示后 info 显示掉落概况，持久化） */
	public boolean dirtMoundRevealed = false;
	/** 已确定的炼金能量（挖掘/炸开时才真正结算进炼金槽） */
	public int dirtMoundEnergy = 0;
	/** 怪物挑战螃蟹/寄居蟹钻地生成的临时土堆：不可被挖掘/炸开/震地获取奖励 */
	public boolean dirtMoundBurrow = false;
	
	//=========== 瞬移宝箱（Type.PURPLE_CHEST）专用状态 ===========
	/** 是否已被冰冻（冰霜药剂）：冰冻后本层永久失去瞬移特性，可直接打开 */
	public boolean purpleFrozen = false;

	//=========== 雪宝箱（雪人事件房/巨冰房，type 仍为 Type.CHEST）===========
	/** 雪宝箱标记：贴图换雪色帧；内容在创建时已固化（额外掉落已并入 items），不参与 Mimic/水晶判定 */
	public boolean snowChest = false;

	//=========== 埋藏雪宝箱（变怪物挑战·长矛哥布林「有备无患」）===========
	/** 是否埋藏：未显型前不渲染、不可点击；搜索或探地卷轴显型 */
	public boolean buried = false;
	/** 是否已被搜索/探地卷轴揭示 */
	public boolean buriedRevealed = false;

	/** 当前是否仍处于「埋藏未显型」状态（渲染/交互可见性统一读这里）。 */
	public boolean buriedHidden(){
		return buried && !buriedRevealed;
	}

	/** 埋入地下：不渲染、不可交互（精灵存在时同步隐藏）。 */
	public void bury(){
		buried = true;
		buriedRevealed = false;
		seen = false;
		if (sprite != null){
			sprite.visible( false );
		}
	}

	/** 搜索/探地卷轴显型：之后按普通宝箱逻辑渲染与交互。 */
	public void revealBuried(){
		if (!buried || buriedRevealed){
			return;
		}
		buriedRevealed = true;
		seen = true;
		if (sprite != null){
			sprite.visible( true );
		}
	}

	//=========== 套娃宝箱（词条 73，神器稀有词条）===========
	/** 本次开箱触发了套娃宝箱：等本堆战利品被取空后，在原格重新生成一个普通宝箱 */
	private boolean matryoshkaPending = false;
	/** 本堆是套娃子宝箱：子宝箱永不再触发套娃效果 */
	private boolean matryoshkaChild = false;
	public boolean isMatryoshkaChild(){ return matryoshkaChild; }

	//=========== 达克摩斯之剑（2026-10-29）===========
	/** 本堆是达克摩斯之剑复制出来的箱子：打开时不再触发复制（随档持久化，键 damocles_clone） */
	public boolean damoclesClone = false;

	//=========== 黑暗宝箱（超级饰品·黑暗护符，2026-10-29）===========
	/** 黑暗宝箱：无金币，20% 概率开出某种怪物的削弱；随档持久化 */
	public boolean darkChest = false;

	//=========== 钻石镰刀「点石成金」（2026-11-03）===========
	/** 无需钥匙的宝箱：Hero 开箱校验跳过金钥匙/水晶钥匙检查 */
	public boolean keylessChest = false;

	//=========== 空手道具·法典：特殊宝箱标记（2026-11-20）===========
	/** 鼠王宝库黄金箱（RatKingPropertyRoom 创建时打标） */
	public boolean ratVaultChest = false;
	/** 次级BOSS房水晶宝箱（VaultGuardRoom 创建时打标） */
	public boolean minibossCrystalChest = false;
	
	public LinkedList<Item> items = new LinkedList<>();

	/**
	 * 震地卷轴：直接掀开土堆/墓碑并结算正常掉落。
	 * 不生成鬼魂、不计「挖坟掘墓」成就次数。
	 * @return true=有物品并已转为普通堆；false=空堆已销毁或类型不匹配
	 */
	public boolean quakeOpen( Hero hero ){
		if (type == Type.DIRT_MOUND){
			if (dirtMoundBurrow) return false;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.ensureRolled( this );
			if (dirtMoundEnergy > 0){
				Dungeon.energy += dirtMoundEnergy;
				dirtMoundEnergy = 0;
			}
			if (isEmpty()){
				destroy();
				return false;
			}
			type = Type.HEAP;
			if (sprite != null){
				sprite.link();
				sprite.drop();
			}
			return true;
		}

		if (type != Type.TOMB) return false;

		//挖坟掘墓解锁：墓碑额外 roll 一次（与原版开墓碑一致）
		if (MetaProgress.isGraveRobberUnlocked()){
			Item extra = Generator.random();
			if (extra != null){
				items.add( extra );
			}
		}
		//幽魂布甲：墓碑 10% 额外掉落
		if (Random.Float() < 0.10f){
			items.add( new com.shatteredpixel.shatteredpixeldungeon.items.armor.GhostClothArmor().random() );
		}
		//不朽斗篷：全局唯一掉落（与原版同一套判定）
		if (Dungeon.depth > 0 && Dungeon.depth < 16 && !Dungeon.bossLevel()
				&& !Dungeon.immortalCloakChecked){
			Dungeon.immortalCloakChecked = true;
			if (Dungeon.immortalCloakSpawned()
					&& !com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
							.carryingImmortalCloak( hero )){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak() );
				Dungeon.immortalCloakDropped = true;
			}
		}
		type = Type.HEAP;
		if (isEmpty()){
			destroy();
			return false;
		}
		if (sprite != null){
			sprite.link();
			sprite.drop();
		}
		return true;
	}

	public void open( Hero hero ) {
		if (peek() instanceof com.shatteredpixel.shatteredpixeldungeon.ChessLoot.ChestToken) return;
		//带锁房间门未打开时，禁止打开宝箱
		if (Dungeon.level.isInUnopenedLockedRoom(pos)) {
			GLog.w(Messages.get(Level.class, "locked_room_open"));
			return;
		}
		//套娃宝箱（73）：只认普通宝箱；子宝箱自身不再触发。
		//必须在 type 被改成 HEAP 之前取快照（下面多处会改 type）。
		boolean matryoshkaEligible = type == Type.CHEST && !matryoshkaChild;
		//达克摩斯之剑：同样在 type 被改之前取开箱前类型快照
		Type damoclesChestType = type;
		boolean pokemonChest = com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.eligibleChest(this);
		//瞬移宝箱：未冰冻时，玩家尝试打开 → 瞬移到别处，不开箱
		if (type == Type.PURPLE_CHEST && !purpleFrozen){
			teleportAway( hero );
			return;
		}

		//空手道具·法典：空手开箱时按宝箱类型极低概率额外追加（每局最多 1 本）
		boolean codexChest = type == Type.CHEST || type == Type.PURPLE_CHEST
				|| ratVaultChest || minibossCrystalChest;
		if (codexChest
				&& !Dungeon.emptinessCodexDropped
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker.hasWeapon(hero)
				&& hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.class) == null){
			float codexChance = 0f;
			if (type == Type.CHEST){
				codexChance = 0.005f;
			} else if (type == Type.PURPLE_CHEST){
				codexChance = 0.015f;
			} else if (ratVaultChest){
				codexChance = 0.015f;
			} else if (minibossCrystalChest){
				codexChance = 0.03f;
			}
			if (codexChance > 0f && Random.Float() < codexChance){
				items.add(new com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex());
				Dungeon.emptinessCodexDropped = true;
				GLog.p("法典：空即是无——你感到一股虚无的气息");
			}
		}
		switch (type) {
		case TOMB:
			//成就「挖坟掘墓」：与墓碑互动计次（跨局累计）
			Badges.countTombstone();
			//解锁「挖坟掘墓」后：坟墓可能包含更好的奖励（额外 roll 一次）
			if (MetaProgress.isGraveRobberUnlocked()){
				Item extra = Generator.random();
				if (extra != null){
					items.add(extra);
				}
			}
			//铁铲/金铁铲挖墓碑：75% / 100% 概率不生成鬼魂
			//工程铲（M5 重制 F1）：装备时与金铁铲同口径——100% 不生成鬼魂
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel shovel = null;
			boolean noWraith = false;
			if (hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringShovel){
				noWraith = true;
			} else {
				if (hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel){
					shovel = (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel) hero.belongings.weapon;
				}
				if (shovel != null && Random.Int( 100 ) < (shovel.golden ? 100 : 75)){
					noWraith = true;
				}
			}
			if (!noWraith){
				Wraith.spawnAround( hero.pos );
			}
			break;
		case REMAINS:
			CellEmitter.center( pos ).start(Speck.factory(Speck.RATTLE), 0.1f, 3);
			//翻开英雄骸骨堆：当前英雄按残骸主人职业说一句台词
			HeroClass remainsOwner = null;
			for (Item heapItem : items){
				if (heapItem instanceof RemainsItem){
					remainsOwner = ((RemainsItem) heapItem).ownerClass();
					break;
				} else if (heapItem instanceof JianxianCookedShrimp){
					//剑仙专属遗物：2 个熟大虾
					remainsOwner = HeroClass.JIANXIAN;
					break;
				}
			}
			if (remainsOwner != null){
				RemainsDialogue.onHeroRemainsOpened(hero, remainsOwner, pos);
			}
			break;
		case SKELETON:
			CellEmitter.center( pos ).start(Speck.factory(Speck.RATTLE), 0.1f, 3);
			break;
		case TOMBSTONE:
			//次级BOSS房装饰墓碑：不可互动，点击不产生任何效果（Hero 侧已在 actOpenChest 拦掉）
			return;
		case DIRT_MOUND:
			//土堆装饰：挖开结算奖励（预掷已在堆内）；挖空则销毁堆，不残留空堆
			//有奖励则继续走下方通用尾部：type 转 HEAP + 贴图落地（物品掉在地上可拾取）
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.digOpen( this )){
				return;
			}
			break;
		default:
		}
		
		if (haunted){
			if (Wraith.spawnAt( pos ) == null) {
				hero.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
				hero.damage( hero.HP / 2, this );
				if (!hero.isAlive()){
					Dungeon.fail(Wraith.class);
					GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", Messages.get(Wraith.class, "name"))));
				}
			}
			Sample.INSTANCE.play( Assets.Sounds.CURSED );
		}

		//破损剑柄/破损刃：骸骨翻出额外15%
		//（没有该武器且没有英雄圣剑时各自独立判定；有英雄圣剑则两者都不出）
		if (type == Type.SKELETON
				&& hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword.class ) == null){
			if (hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt.class ) == null
					&& Random.Float() < 0.15f){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt() );
			}
			if (hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade.class ) == null
					&& Random.Float() < 0.15f){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade() );
			}
		}

		//巨型双刃斧：21~24层宝箱（普通宝箱/黄金宝箱）开启时10%概率额外追加一把（等级随机2~5，不替换原有战利品）
		if ((type == Type.CHEST || type == Type.LOCKED_CHEST)
				&& Dungeon.depth >= 21 && Dungeon.depth <= 24
				&& Random.Float() < 0.10f){
			items.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe()
					.upgrade( Random.NormalIntRange( 2, 5 ) ) );
		}

		//宠物饲料：拥有宠物史莱姆（无论死活）时，普通/金宝箱开启时30%概率额外掉落
		//（每层最多1个、单局最多3个，与地图刷新共用记账；不替换原有战利品）
		if ((type == Type.CHEST || type == Type.LOCKED_CHEST)
				&& com.shatteredpixel.shatteredpixeldungeon.items.PetFood.tryChestDrop()){
			items.add( new com.shatteredpixel.shatteredpixeldungeon.items.PetFood() );
		}

		//火焰沙漠之鹰（2026-11-02）：金宝箱（上锁金箱）开启时 5% 额外追加一把
		//需营地/花园已解锁；不替换原有战利品
		if (type == Type.LOCKED_CHEST
				&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class)
				&& Random.Float() < 0.05f){
			items.add( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.createForDrop() );
		}

		//瞬移宝箱：额外 roll 一份奖励（50% 随机武器 / 50% 随机食物）
		if (type == Type.PURPLE_CHEST){
			rollPurpleExtra();

			//收纳袋（2026-11-20）：紫宝箱开启时饰品袋/戒指袋各 3% 额外追加（不替换原奖励；每局各最多 1 个）
			if (!Dungeon.LimitedDrops.TRINKET_POUCH.dropped()
					&& hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.bags.TrinketPouch.class) == null
					&& Random.Float() < 0.03f){
				items.add(new com.shatteredpixel.shatteredpixeldungeon.items.bags.TrinketPouch());
			}
			if (!Dungeon.LimitedDrops.RING_POUCH.dropped()
					&& hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch.class) == null
					&& Random.Float() < 0.03f){
				items.add(new com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch());
			}
		}

		//幽魂布甲（2026-11-03）：坟墓 / 黑暗宝箱开启时 10% 概率额外追加一件（不替换原有战利品）
		if (type == Type.TOMB || darkChest){
			if (Random.Float() < 0.10f){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.armor.GhostClothArmor().random() );
			}
		}

		//救主之甲（2026-11-03）：紫宝箱开启时 7% 概率额外追加一件（不替换原有战利品）
		if (type == Type.PURPLE_CHEST && Random.Float() < 0.07f){
			items.add( new com.shatteredpixel.shatteredpixeldungeon.items.armor.SaviorArmor().random() );
		}

		//不朽斗篷：全局唯一掉落。仅出现在 16 层之前的非 BOSS 楼层的坟墓/土堆/紫宝箱中，
		//概率 5% 且"本局是否掉落"由种子一次性判定；首次打开符合条件容器时判定一次，命中即掉在该容器。
		if ((type == Type.TOMB || type == Type.DIRT_MOUND || type == Type.PURPLE_CHEST)
				&& Dungeon.depth > 0 && Dungeon.depth < 16 && !Dungeon.bossLevel()
				&& !Dungeon.immortalCloakChecked){
			Dungeon.immortalCloakChecked = true;
			if (Dungeon.immortalCloakSpawned()
					&& !com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
							.carryingImmortalCloak( hero )){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak() );
				Dungeon.immortalCloakDropped = true;
			}
		}

		//达克摩斯之剑（2026-10-29）：持有该剑时开箱，在玩家周围 1 格空格生成同类型未开箱宝箱，
		//需要钥匙的箱子同时补对应钥匙。紫箱（瞬移宝箱）不触发；复制箱不再触发；周围无空格则本次跳过。
		if (!damoclesClone
				&& (damoclesChestType == Type.CHEST
					|| damoclesChestType == Type.LOCKED_CHEST
					|| damoclesChestType == Type.CRYSTAL_CHEST)
				&& com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword.carriedBy( hero ) != null){
			spawnDamoclesClone( hero, damoclesChestType );
		}

		boolean wasChest = type == Type.CHEST || type == Type.LOCKED_CHEST || type == Type.CRYSTAL_CHEST || type == Type.PURPLE_CHEST;
		//黄金火药：普通箱子（不含雪宝箱/金箱/水晶箱/紫箱）开箱额外 10% 独立掉落。
		//必须在 type 改为 HEAP 之前取快照；实际追加放在白银锻炉/黑暗宝箱清空之后，避免被清掉白扣全局上限。
		boolean normalChestForGunpowder = type == Type.CHEST && !snowChest;
		boolean isCrystalChestForGem = type == Type.CRYSTAL_CHEST;
		boolean purpleChestForGem = type == Type.PURPLE_CHEST;
		//观察者防守模式：普通宝箱/上锁金宝箱只出武器防具（玩家口径 2026-10-06）。
		//水晶宝箱、瞬移宝箱不在口径内 —— 所以这里另算一个标志，不能直接复用 wasChest。
		//（标志必须在这儿算：下一行 type 就被改成 HEAP 了。）
		boolean gearOnlyChest = type == Type.CHEST || type == Type.LOCKED_CHEST;
		type = Type.HEAP;
		//超级饰品·黑暗护符：玩家口径 2026-10-31 —— 黑暗宝箱改为真实掉落（1 件随机物品 + 50% 金币），
		//20% 概率记录一条怪物削弱照旧；开完还空就销毁，别在地上留「?」空堆残影。
		if (darkChest){
			darkChest = false;
			items.clear();
			Item loot = Generator.randomForDarkChest();
			if (loot != null) items.add( loot );
			if (Random.Float() < 0.5f) items.add( new Gold().random() );
			//单手镰刀（2026-11-03）：黑暗宝箱 +8% 额外掉落（需已解锁、全局唯一）
			if (Dungeon.LimitedDrops.ONE_HAND_SICKLE.count == 0
					&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle.class )
					&& Random.Float() < 0.08f){
				items.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle().random() );
				Dungeon.LimitedDrops.ONE_HAND_SICKLE.count++;
			}
			//亚托克斯之剑（2026-11-11）：黑暗宝箱 0.05% 额外掉落（需已通过克苏鲁武器解锁池解锁）
			if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isWeaponUnlocked(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class.getSimpleName())
					&& Random.Float() < 0.0005f){
				items.add( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.createForDrop() );
			}
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.fillDarkChest(this);
			if (items.isEmpty()){
				destroy();
				return;
			}
			sprite.link();
			sprite.drop();
			return;
		}
		ArrayList<Item> bonus = RingOfWealth.tryForBonusDrop(hero, 1);
		if (bonus != null && !bonus.isEmpty()) {
			items.addAll(0, bonus);
			RingOfWealth.showFlareForBonusDrop(sprite);
		}
		//传奇天赋：白银锻炉（下次打开的宝箱是空的）
		if (wasChest && LegendTalentFuncs.trySilverForgeEmptyChest(hero, this)){
			//宝箱被锻炉清空后直接销毁整个堆，地上不再残留"空物品"，
			//从源头杜绝玩家拾取空堆导致的卡死（后续 sprite.link/drop 与启示石象无需执行）
			destroy();
			return;
		}

		//黄金火药：普通箱子额外 10% 独立掉落（不替换原战利品；达到本局上限后不再追加）
		if (normalChestForGunpowder
				&& com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.tryNormalChestDrop()){
			items.add( new com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder() );
		}
		//拆弹包：普通箱子 10% 额外掉落；陷阱事件房内的普通箱子再 +5%
		if (normalChestForGunpowder){
			boolean inTrapRoom = Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel
					&& ((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) Dungeon.level).room(pos)
							instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MuscleGuardRoom;
			com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit defuseKit =
					com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit.rollChestDrop(inTrapRoom);
			if (defuseKit != null){
				items.add( defuseKit );
			}
		}
		//传奇天赋：启迪的宝藏（开箱时守护的金宝箱 → 石象索敌玩家）
		if (enlightenedChest){
			enlightenedChest = false;
			for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0])){
				if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryGolem
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryGolem)m).guardsChest(pos)){
					m.aggro(hero);
				}
			}
		}
		//观察者防守模式：AI 装备没凑齐之前，把箱子里**所有**东西换成武器防具（金币/宠物饲料/
		//环之财富加成也不例外）。放这儿是因为这里已经是「这箱东西最终是什么」的唯一出口：
		//宝箱内容的生成点散在 RegularLevel + 十几个房间画笔里，一处一处改既改不完也容易漏。
		//逐件 1:1 替换：件数不变，空箱子（白银锻炉）上面已经 return 了，不受影响。
		//玩家口径 2026-10-07：AI 凑够 2 武器 + 2 防具之后整个切回正常掉落池，一件都不再替换。
		if (gearOnlyChest && com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			int wWeapon = Math.max( 0, 2 - ownedGear( hero, true ) );
			int wArmor  = Math.max( 0, 2 - ownedGear( hero, false ) );
			if (wWeapon > 0 || wArmor > 0) {
				ArrayList<Item> gear = new ArrayList<>();
				for (Item it : items) gear.add( gearOnly( it, wWeapon, wArmor ) );
				items.clear();
				items.addAll( gear );
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.openChest(this, pokemonChest);
		if (purpleChestForGem) {
			Gem purpleGem = Gem.firstPurpleChestBonus();
			if (purpleGem != null) items.add(purpleGem);
		}
		//宝石系统：鼠王宝库宝箱 30%、小BOSS水晶宝箱 20% + 0.05% 至臻水晶、普通水晶宝箱 7%
		if (ratVaultChest){
			if (Random.Float() < 0.30f){
				items.add( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem() );
			}
		} else if (minibossCrystalChest){
			if (Random.Float() < 0.20f){
				items.add( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem() );
			}
			if (Random.Float() < 0.0005f){
				items.add( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.applyDropRoll(
						new com.shatteredpixel.shatteredpixeldungeon.items.gems.HighGems.SupremeCrystalGem() ) );
			}
		} else if (isCrystalChestForGem){
			if (Random.Float() < 0.07f){
				items.add( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem() );
			}
		}
		sprite.link();
		sprite.drop();

		//套娃宝箱（73）：按神器词条值掷概率；命中后等本堆战利品被取空，再在原格重新生成普通宝箱。
		if (matryoshkaEligible){
			float chance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.matryoshkaChance();
			if (chance > 0f && Random.Float() < chance){
				matryoshkaPending = true;
			}
		}
	}

	/**
	 * 堆被取空/烧空时的统一收尾：
	 * - 触发过套娃宝箱 → 本堆在原格重新变回普通宝箱，并生成一份新的普通宝箱战利品（子宝箱不再连锁）；
	 * - 否则按原逻辑销毁。
	 */
	private void onHeapEmptied(){
		if (matryoshkaPending){
			spawnMatryoshkaChild();
		} else {
			destroy();
		}
	}

	/**
	 * 套娃子宝箱：就地复用本堆对象（Level.heaps 每格只能有一个堆），
	 * 变回 Type.CHEST 并重新掷一份普通宝箱战利品（1 件随机物品 + 50% 金币）。
	 */
	private void spawnMatryoshkaChild(){
		matryoshkaPending = false;
		matryoshkaChild = true;
		type = Type.CHEST;
		items.clear();

		Item loot = Generator.random();
		if (loot != null) drop(loot);
		if (Random.Float() < 0.5f) drop(new Gold().random());

		if (sprite != null){
			sprite.link();
			sprite.drop();
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]){
			CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 6);
		}
	}

	/**
	 * 达克摩斯之剑（2026-10-29）：开箱复制。
	 *
	 * 在玩家周围 1 格的空格生成一个「同类型、未开启」的宝箱；上锁金箱 / 水晶箱同时给玩家对应钥匙。
	 * 复制箱打 damoclesClone 标记，打开时不再连锁；周围 1 格没有空格则本次跳过。
	 */
	private void spawnDamoclesClone( Hero hero, Type chestType ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			//必须是可站立的空地，且不能是深渊/深坑（否则 drop 会把箱子掉到下一层）
			if (!Dungeon.level.passable[c] || Dungeon.level.pit[c]) continue;
			if (Dungeon.level.map[c] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM) continue;
			if (Actor.findChar( c ) != null) continue;
			if (Dungeon.level.heaps.get( c ) != null) continue;
			candidates.add( c );
		}
		if (candidates.isEmpty()) {
			return;
		}
		int cell = Random.element( candidates );

		Item loot = Generator.random();
		if (loot == null) {
			return;
		}

		Heap clone = Dungeon.level.drop( loot, cell );
		clone.type = chestType;
		//drop 时精灵已按 HEAP 链接，改类型后必须重链，否则复制出来的宝箱画成一堆物品
		if (clone.sprite != null) clone.sprite.link();
		clone.damoclesClone = true;
		//雪宝箱复制出来仍是雪宝箱（类型同为 CHEST，只有贴图与内容标记不同）
		clone.snowChest = snowChest;

		//钥匙只进 Journal 钥匙栏（Notes 记账），不占背包：本版本钥匙不是实体物品，
		//开箱只认 Notes.remove；原来 collect() 进背包既不计钥匙栏也不能用，玩家看到的就是"没给钥匙"
		if (chestType == Type.LOCKED_CHEST){
			com.shatteredpixel.shatteredpixeldungeon.journal.Notes.add(
					new com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey( Dungeon.depth ) );
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateKeyDisplay();
		} else if (chestType == Type.CRYSTAL_CHEST){
			com.shatteredpixel.shatteredpixeldungeon.journal.Notes.add(
					new com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey( Dungeon.depth ) );
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateKeyDisplay();
		}

		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 6 );
		}
	}


	/**
	 * 观察者防守模式专用：把宝箱里的一件东西换成「近战武器或护甲」。
	 *
	 * 口径（玩家 2026-10-06）：法杖、盾牌、戒指、神器、消耗品、金币统统不算 ——
	 * 只出武器（近战 + 投掷）与护甲。抽的时候也按同一把尺子过滤：近战池里混着法杖和盾牌（它们也是 MeleeWeapon）。
	 * 只在本模式生效，见调用处的 SpectatorMode.active 总闸。
	 *
	 * 玩家口径 2026-10-07：武器权重 = 2−已有武器数、防具权重 = 2−已有防具数，逐件按份数抽 ——
	 * 哪边少哪边出得多。两边都够 2 个的时候调用处压根不会走到这里（整个切回正常掉落池）。
	 */
	private static Item gearOnly( Item it, int wWeapon, int wArmor ) {
		if (isGear( it )) return it;
		int tier = (Dungeon.depth / 5) + 1;
		if (wWeapon <= 0) return Generator.randomArmor( tier );
		if (wArmor  <= 0) return rollWeapon( tier );
		return Random.Int( wWeapon + wArmor ) < wWeapon ? rollWeapon( tier ) : Generator.randomArmor( tier );
	}

	/**
	 * 武器池：近战与投掷各半（玩家口径 2026-10-07：投掷物和武器算同一类，不单独计数）。
	 * 近战池里混着法杖和盾牌，抽到不算数，重抽；十次都没中就直接给护甲（护甲池里没有法杖/盾牌）。
	 */
	private static Item rollWeapon( int tier ) {
		if (Random.Int(2) == 0) return Generator.randomMissile( tier );
		for (int i = 0; i < 10; i++) {
			Item roll = Generator.randomWeapon( tier );
			if (isWeaponGear( roll )) return roll;
		}
		return Generator.randomArmor( tier );
	}

	/**
	 * AI 名下有几个近战武器 / 几件护甲（玩家口径 2026-10-07）。
	 *
	 * 背包 + 身上装备一起数：装上去的那件在 doEquip 里会被 detach 出背包，
	 * 只看 backpack.items 永远数不到 AI 手上正握着的那把。补身上那几件之前查一次重，
	 * 免得同一件既在背包里又是 belongings.weapon 时被数成两件。
	 */
	private static int ownedGear( Hero hero, boolean weapon ) {
		if (hero == null || hero.belongings == null) return 0;
		ArrayList<Item> all = new ArrayList<>( hero.belongings.backpack.items );
		for (Item worn : new Item[]{ hero.belongings.weapon, hero.belongings.secondWep, hero.belongings.armor }) {
			if (worn != null && !all.contains( worn )) all.add( worn );
		}
		int n = 0;
		for (Item it : all) {
			if (weapon
					? isWeaponGear( it )
					: (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)) n++;
		}
		return n;
	}

	/** 算不算「武器」：近战武器（法杖、盾牌摘出去）或投掷武器。 */
	private static boolean isWeaponGear( Item it ) {
		if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon) return true;
		if (!(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)) return false;
		String cls = it.getClass().getSimpleName();
		return !cls.endsWith( "Staff" ) && !cls.endsWith( "Shield" );
	}

	/** 算不算「武器/防具」：护甲即算，其余看 isWeaponGear。 */
	private static boolean isGear( Item it ) {
		return it instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor || isWeaponGear( it );
	}
	
	//================ 瞬移宝箱（Type.PURPLE_CHEST）================
	
	/** 额外 roll 一份奖励：武器 / 食物 / 黄金火药各 1/3；火药达到本局上限时回退为食物。 */
	private void rollPurpleExtra(){
		//沙漠之鹰系（2026-11-02）：紫箱 5% 概率把本次额外奖励改为冰霜/火焰之鹰；
		//两种都已解锁时 50/50；未解锁不参与
		Item eagle = rollPurpleDesertEagle();
		if (eagle != null){
			items.add( eagle );
			return;
		}
		Item extra;
		int roll = Random.Int(3);
		if (roll == 0){
			//随机武器：近战与远程投掷各 50%
			extra = (Random.Int(2) == 0) ? Generator.randomWeapon() : Generator.randomMissile();
		} else if (roll == 1){
			extra = Generator.randomUsingDefaults( Generator.Category.FOOD );
		} else {
			com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder gunpowder =
					com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.tryCreateForDrop();
			if (gunpowder != null){
				items.add( gunpowder );
				return;
			}
			//达到本局上限：回退为食物，保证紫箱额外奖励不落空
			extra = Generator.randomUsingDefaults( Generator.Category.FOOD );
		}
		if (extra != null){
			items.add( extra );
		}
	}

	/** 紫箱沙漠之鹰：5% 概率；只从已解锁的冰霜/火焰中抽一把。 */
	private static Item rollPurpleDesertEagle(){
		boolean frost = com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class);
		boolean flame = com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class);
		if (!frost && !flame){
			return null;
		}
		if (Random.Float() >= 0.05f){
			return null;
		}
		if (frost && flame){
			return Random.Int(2) == 0
					? com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.createForDrop()
					: com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.createForDrop();
		}
		return frost
				? com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.createForDrop()
				: com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.createForDrop();
	}
	
	/** 玩家尝试打开时：宝箱瞬移到地图上另一个非水空位（音效+特效），不打开、不掉落。 */
	private void teleportAway( Hero hero ){
		Level level = Dungeon.level;
		int from = pos;
		int dest = findTeleportCell( level, from );
		if (dest == -1){
			//极端情况：全图无合法落点 → 原地不动并提示，不开箱
			GLog.i( Messages.get(this, "purple_chest_no_escape") );
			return;
		}
		
		//起点特效+音效（在视野内才播放）
		if (level.heroFOV[from]){
			CellEmitter.get( from ).start( Speck.factory( Speck.LIGHT ), 0.05f, 8 );
		}
		Sample.INSTANCE.play( Assets.Sounds.TELEPORT );
		
		//移动堆到新位置
		level.heaps.remove( from );
		pos = dest;
		seen = level.heroFOV[dest];
		level.heaps.put( dest, this );
		if (sprite != null) sprite.link( this );
		
		//终点特效
		if (level.heroFOV[dest]){
			CellEmitter.get( dest ).start( Speck.factory( Speck.LIGHT ), 0.05f, 8 );
			Sample.INSTANCE.play( Assets.Sounds.TELEPORT );
		}
		
		if (hero != null && level.heroFOV[dest]){
			GLog.i( Messages.get(this, "purple_chest_teleport") );
		}
	}
	
	/** 选取一个合法落点：非墙/非深渊/非水、无单位、无其它堆、非原位；BUG 215 补充——
	 *  还必须从宝箱原位走得到（BFS 可达，排除封闭/隔断区域）、不在未开的锁门房间内、
	 *  不在二选一水晶房内（水晶房的门机制会让传进去的宝箱无法打开）。找不到返回 -1。 */
	private int findTeleportCell( Level level, int from ){
		//正交 BFS 标记宝箱原位可达的格子：落点必须走得到
		int w = level.width();
		boolean[] reach = new boolean[level.length()];
		int[] queue = new int[level.length()];
		int head = 0, tail = 0;
		reach[from] = true;
		queue[tail++] = from;
		while (head < tail){
			int cur = queue[head++];
			for (int d : PathFinder.NEIGHBOURS4){
				int n = cur + d;
				if (n < 0 || n >= level.length() || reach[n]) continue;
				if (Math.abs( n % w - cur % w ) > 1) continue;   //横跨行边界跳过
				if (level.passable[n]){
					reach[n] = true;
					queue[tail++] = n;
				}
			}
		}
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < level.length(); i++){
			if (i == from) continue;
			if (level.solid[i] || level.pit[i] || level.water[i]) continue;
			if (level.heaps.get(i) != null) continue;
			if (Actor.findChar(i) != null) continue;
			//BUG 215：未开的锁门房间进不去，传进去等于开不了
			if (level.isInUnopenedLockedRoom( i )) continue;
			//BUG 215：二选一水晶房（一边宝箱一边卷轴药剂）有门选择机制，宝箱传进去无法正常打开
			if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel
					&& ((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) level).room( i )
						instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CrystalChoiceRoom){
				continue;
			}
			//BUG 215：不可达区域（封闭/隔断）不落
			if (!reach[i]) continue;
			cells.add(i);
		}
		if (cells.isEmpty()) return -1;
		return cells.get( Random.Int( cells.size() ) );
	}
	
	/** 宝箱所在格变为水域时：自动打开并掉落（含额外 roll）。 */
	public void onWaterContact(){
		if (type != Type.PURPLE_CHEST) return;
		rollPurpleExtra();
		type = Type.HEAP;
		if (sprite != null){
			sprite.link();
			sprite.drop();
		}
	}
	
	public Heap setHauntedIfCursed(){
		for (Item item : items) {
			if (item.cursed) {
				haunted = true;
				item.cursedKnown = true;
				break;
			}
		}
		return this;
	}
	
	public int size() {
		return items.size();
	}
	
	public Item pickUp() {
		
		if (items.isEmpty()){
			onHeapEmptied();
			return null;
		}
		Item item = items.removeFirst();
		if (items.isEmpty()) {
			//套娃宝箱：取空后在本格重新出现子宝箱；普通堆按原逻辑销毁
			onHeapEmptied();
		} else if (sprite != null) {
			sprite.view(this).place( pos );
		}
		
		return item;
	}
	
	public Item peek() {
		return items.peek();
	}
	
	public void drop( Item item ) {
		hidden = false;
		
		if (item.stackable && type != Type.FOR_SALE) {
			
			for (Item i : items) {
				if (i.isSimilar( item )) {
					item = i.merge( item );
					break;
				}
			}
			items.remove( item );
			
		}

		//certain items always go on the bottom of a heap if possible
		if ((item.dropsDownHeap && type != Type.FOR_SALE)) {
			items.add( item );
		//lost backpack must always be on top of a heap
		} else if (peek() instanceof LostBackpack){
			items.add(1, item);
		} else {
			items.addFirst( item );
		}
		
		if (sprite != null) {
			sprite.view(this).place( pos );
		}

		if (TippedDart.lostDarts > 0){
			Dart d = new Dart();
			d.quantity(TippedDart.lostDarts);
			TippedDart.lostDarts = 0;
			drop(d);
		}
	}
	
	public void replace( Item a, Item b ) {
		hidden = false;
		int index = items.indexOf( a );
		if (index != -1) {
			items.remove( index );
			for (Item i : items) {
				if (i.isSimilar( b )) {
					i.merge( b );
					return;
				}
			}
			items.add( index, b );
		}
	}
	
	public void remove( Item a ){
		hidden = false;
		items.remove(a);
		if (items.isEmpty()){
			onHeapEmptied();
		} else if (sprite != null) {
			sprite.view(this).place( pos );
		}
	}
	
	public void burn() {
		hidden = false;

		if (type != Type.HEAP) {
			return;
		}
		
		boolean burnt = false;
		boolean evaporated = false;
		
		for (Item item : items.toArray( new Item[0] )) {
			if (item instanceof Scroll && !item.unique) {
				items.remove( item );
				burnt = true;
			} else if (item instanceof Dewdrop) {
				items.remove( item );
				evaporated = true;
			} else if (item instanceof MysteryMeat || item instanceof FrozenCarpaccio) {
				replace( item, ChargrilledMeat.cook( item.quantity ) );
				burnt = true;
			} else if (item instanceof RawTurkeyMeat) {
				//新增设定 2026-10-15：生火鸡肉也能被火焰烤熟（与神秘的肉同样的转变事件）
				replace( item, CookedTurkeyMeat.cook( item.quantity ) );
				burnt = true;
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.Cake) {
				//当心蛋糕（2026-11-10）：蛋糕可被火焰烧毁
				items.remove( item );
				burnt = true;
			} else if (item instanceof Bomb) {
				items.remove( item );
				((Bomb) item).explode( pos );
				if (((Bomb) item).explodesDestructively()) {
					//stop processing the burning, it will be replaced by the explosion.
					return;
				} else {
					burnt = true;
				}
			}
		}
		
		if (burnt || evaporated) {
			
			if (Dungeon.level.heroFOV[pos]) {
				if (burnt) {
					burnFX( pos );
				} else {
					evaporateFX( pos );
				}
			}
			
			if (isEmpty()) {
				onHeapEmptied();
			} else if (sprite != null) {
				sprite.view(this).place( pos );
			}
			
		}
	}

	//Note: should not be called to initiate an explosion, but rather by an explosion that is happening.
	public void explode() {
		if (peek() instanceof com.shatteredpixel.shatteredpixeldungeon.ChessLoot.ChestToken) return;
		hidden = false;

		//瞬移宝箱：任何爆炸波及到该格 → 直接爆开并掉落（含额外 roll）
		if (type == Type.PURPLE_CHEST) {
			rollPurpleExtra();
			type = Type.HEAP;
			sprite.link();
			sprite.drop();
			return;
		}

		//breaks open most standard containers, mimics die.
		if (type == Type.CHEST || type == Type.SKELETON) {
			type = Type.HEAP;
			sprite.link();
			sprite.drop();
			return;
		}

		if (type != Type.HEAP) {

			return;

		} else {

			for (Item item : items.toArray( new Item[0] )) {

				//unique items and equipment aren't affect by explosions
				if (item.unique || item.isUpgradable() || item instanceof EquipableItem){
					continue;
				}

				if (item instanceof Potion) {
					items.remove(item);
					((Potion) item).shatter(pos);

				} else if (item instanceof Honeypot.ShatteredPot) {
					items.remove(item);
					((Honeypot.ShatteredPot) item).destroyPot(pos);

				} else if (item instanceof Bomb) {
					items.remove( item );
					((Bomb) item).explode(pos);
					if (((Bomb) item).explodesDestructively()) {
						//stop processing current explosion, it will be replaced by the new one.
						return;
					}

				} else {
					items.remove( item );
				}

			}

			if (isEmpty()){
				onHeapEmptied();
			} else if (sprite != null) {
				sprite.view(this).place( pos );
			}
		}
	}
	
	public void freeze() {

		//瞬移宝箱：被冰冻后本层永久失去瞬移特性（改冰冻贴图）
		if (type == Type.PURPLE_CHEST){
			if (!purpleFrozen){
				purpleFrozen = true;
				if (sprite != null) sprite.link( this );
			}
			return;
		}

		if (type != Type.HEAP) {
			return;
		}
		
		boolean frozen = false;
		for (Item item : items.toArray( new Item[0] )) {
			if (item instanceof MysteryMeat) {
				replace( item, FrozenCarpaccio.cook( (MysteryMeat)item ) );
				frozen = true;
			} else if (item instanceof Potion && !item.unique) {
				items.remove(item);
				((Potion) item).shatter(pos);
				frozen = true;
			} else if (item instanceof Bomb && ((Bomb) item).fuse != null){
				frozen = frozen || ((Bomb) item).fuse.freeze();
			}
		}
		
		if (frozen) {
			if (isEmpty()) {
				onHeapEmptied();
			} else if (sprite != null) {
				sprite.view(this).place( pos );
			}
		}
	}
	
	public static void burnFX( int pos ) {
		CellEmitter.get( pos ).burst( ElmoParticle.FACTORY, 6 );
		Sample.INSTANCE.play( Assets.Sounds.BURNING );
	}
	
	public static void evaporateFX( int pos ) {
		CellEmitter.get( pos ).burst( Speck.factory( Speck.STEAM ), 5 );
	}
	
	public boolean isEmpty() {
		return items == null || items.size() == 0;
	}
	
	public void destroy() {
		Dungeon.level.heaps.remove( this.pos );
		if (sprite != null) {
			sprite.kill();
		}
		items.clear();
	}

	public String title(){
		switch(type){
			case FOR_SALE:
				Item i = peek();
				if (size() == 1) {
					//成就奖励·精灵救世主：免费件价格显示为 0
					return Messages.get(this, "for_sale", Shopkeeper.priceFor(this, i), i.title());
				} else {
					return i.title();
				}
			case CHEST:
				return Messages.get(this, "chest");
			case LOCKED_CHEST:
				return Messages.get(this, "locked_chest");
			case CRYSTAL_CHEST:
				return Messages.get(this, "crystal_chest");
			case PURPLE_CHEST:
				return purpleFrozen ? Messages.get(this, "purple_chest_frozen") : Messages.get(this, "purple_chest");
			case TOMB:
				return Messages.get(this, "tomb");
			case TOMBSTONE:
				return Messages.get(this, "tombstone");
			case DIRT_MOUND:
				return Messages.get(this, "dirt_mound");
			case SKELETON:
				return Messages.get(this, "skeleton");
			case REMAINS:
				return Messages.get(this, "remains");
			default:
				return peek().title();
		}
	}

	public String info(){
		switch(type){
			case CHEST:
				return Messages.get(this, "chest_desc");
			case LOCKED_CHEST:
				return Messages.get(this, "locked_chest_desc");
			case CRYSTAL_CHEST:
				if (peek() instanceof Artifact)
					return Messages.get(this, "crystal_chest_desc", Messages.get(this, "artifact") );
				else if (peek() instanceof Wand)
					return Messages.get(this, "crystal_chest_desc", Messages.get(this, "wand") );
				else
					return Messages.get(this, "crystal_chest_desc", Messages.get(this, "ring") );
			case PURPLE_CHEST:
				return purpleFrozen ? Messages.get(this, "purple_chest_frozen_desc") : Messages.get(this, "purple_chest_desc");
			case TOMB:
				return Messages.get(this, "tomb_desc");
			case TOMBSTONE:
				return Messages.get(this, "tombstone_desc");
			case DIRT_MOUND: {
				//土堆装饰：被探地卷轴揭示后，描述末尾追加埋藏概况（与挖掘结果严格一致）
				String info = Messages.get(this, "dirt_mound_desc");
				if (dirtMoundRevealed){
					info += "\n\n" + Messages.get(
							com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.class,
							"loot_reveal",
							com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.lootSummary( this ));
				}
				return info;
			}
			case SKELETON:
				return Messages.get(this, "skeleton_desc");
			case REMAINS:
				return Messages.get(this, "remains_desc");
			default:
				return peek().info();
		}
	}

	private static final String POS		= "pos";
	private static final String SEEN	= "seen";
	private static final String TYPE	= "type";
	private static final String ITEMS	= "items";
	private static final String HAUNTED	= "haunted";
	private static final String AUTO_EXPLORED	= "auto_explored";
	private static final String HIDDEN	= "hidden";
	private static final String ENLIGHTENED_CHEST	= "enlightened_chest";
	private static final String SHOP_FREE	= "shop_free";
	private static final String BARGAIN_DISCOUNTED	= "bargain_discounted";
	private static final String DIRT_MOUND_ROLLED	= "dirt_mound_rolled";
	private static final String DIRT_MOUND_REVEALED	= "dirt_mound_revealed";
	private static final String DIRT_MOUND_ENERGY	= "dirt_mound_energy";
	private static final String DIRT_MOUND_BURROW	= "dirt_mound_burrow";
	private static final String PURPLE_FROZEN	= "purple_frozen";
	private static final String SNOW_CHEST	= "snow_chest";
	private static final String BURIED	= "buried";
	private static final String BURIED_REVEALED	= "buried_revealed";
	private static final String MATRYOSHKA_PENDING	= "matryoshka_pending";
	private static final String MATRYOSHKA_CHILD	= "matryoshka_child";
	private static final String DAMOCLES_CLONE	= "damocles_clone";
	private static final String DARK_CHEST	= "dark_chest";
	private static final String KEYLESS_CHEST	= "keyless_chest";
	private static final String RAT_VAULT_CHEST	= "rat_vault_chest";
	private static final String MINIBOSS_CRYSTAL_CHEST	= "miniboss_crystal_chest";
	
	@SuppressWarnings("unchecked")
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		seen = bundle.getBoolean( SEEN );
		type = Type.valueOf( bundle.getString( TYPE ) );
		
		items = new LinkedList<>((Collection<Item>) ((Collection<?>) bundle.getCollection(ITEMS)));
		items.removeAll(Collections.singleton(null));
		
		//remove any document pages that either don't exist anymore or that the player already has
		for (Item item : items.toArray(new Item[0])){
			if (item instanceof DocumentPage
					&& ( !((DocumentPage) item).document().pageNames().contains(((DocumentPage) item).page())
					||    ((DocumentPage) item).document().isPageFound(((DocumentPage) item).page()))){
				items.remove(item);
			}
			if (item instanceof Guidebook && Document.ADVENTURERS_GUIDE.isPageRead(0)){
				items.remove(item);
			}
		}
		
		haunted = bundle.getBoolean( HAUNTED );
		autoExplored = bundle.getBoolean( AUTO_EXPLORED );
		hidden = bundle.getBoolean( HIDDEN );
		enlightenedChest = bundle.getBoolean( ENLIGHTENED_CHEST );
		//旧档无此键 → 默认 false（非免费）
		shopFree = bundle.contains( SHOP_FREE ) && bundle.getBoolean( SHOP_FREE );
		//旧档无此键 → 默认未打折
		bargainDiscounted = bundle.contains( BARGAIN_DISCOUNTED ) && bundle.getBoolean( BARGAIN_DISCOUNTED );
		//旧档无这些键 → 土堆装饰状态默认未预掷/未揭示/0能量
		dirtMoundRolled = bundle.contains( DIRT_MOUND_ROLLED ) && bundle.getBoolean( DIRT_MOUND_ROLLED );
		dirtMoundRevealed = bundle.contains( DIRT_MOUND_REVEALED ) && bundle.getBoolean( DIRT_MOUND_REVEALED );
		dirtMoundEnergy = bundle.contains( DIRT_MOUND_ENERGY ) ? bundle.getInt( DIRT_MOUND_ENERGY ) : 0;
		dirtMoundBurrow = bundle.contains( DIRT_MOUND_BURROW ) && bundle.getBoolean( DIRT_MOUND_BURROW );
		//旧档无此键 → 默认未冰冻
		purpleFrozen = bundle.contains( PURPLE_FROZEN ) && bundle.getBoolean( PURPLE_FROZEN );
		//旧档无此键 → 默认非雪宝箱
		snowChest = bundle.contains( SNOW_CHEST ) && bundle.getBoolean( SNOW_CHEST );
		//旧档无这些键 → 默认非埋藏雪宝箱
		buried = bundle.contains( BURIED ) && bundle.getBoolean( BURIED );
		buriedRevealed = bundle.contains( BURIED_REVEALED ) && bundle.getBoolean( BURIED_REVEALED );
		//旧档无这些键 → 默认未触发套娃 / 不是子宝箱
		matryoshkaPending = bundle.contains( MATRYOSHKA_PENDING ) && bundle.getBoolean( MATRYOSHKA_PENDING );
		matryoshkaChild = bundle.contains( MATRYOSHKA_CHILD ) && bundle.getBoolean( MATRYOSHKA_CHILD );
		//旧档无此键 → 默认不是达克摩斯复制箱
		damoclesClone = bundle.contains( DAMOCLES_CLONE ) && bundle.getBoolean( DAMOCLES_CLONE );
		darkChest = bundle.contains( DARK_CHEST ) && bundle.getBoolean( DARK_CHEST );
		keylessChest = bundle.contains( KEYLESS_CHEST ) && bundle.getBoolean( KEYLESS_CHEST );
		//旧档无此键 → 默认非鼠王宝库黄金箱 / 非次级BOSS房水晶箱
		ratVaultChest = bundle.contains( RAT_VAULT_CHEST ) && bundle.getBoolean( RAT_VAULT_CHEST );
		minibossCrystalChest = bundle.contains( MINIBOSS_CRYSTAL_CHEST ) && bundle.getBoolean( MINIBOSS_CRYSTAL_CHEST );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		bundle.put( SEEN, seen );
		bundle.put( TYPE, type );
		bundle.put( ITEMS, items );
		bundle.put( HAUNTED, haunted );
		bundle.put( AUTO_EXPLORED, autoExplored );
		bundle.put( HIDDEN, hidden );
		bundle.put( ENLIGHTENED_CHEST, enlightenedChest );
		bundle.put( SHOP_FREE, shopFree );
		bundle.put( BARGAIN_DISCOUNTED, bargainDiscounted );
		bundle.put( DIRT_MOUND_ROLLED, dirtMoundRolled );
		bundle.put( DIRT_MOUND_REVEALED, dirtMoundRevealed );
		bundle.put( DIRT_MOUND_ENERGY, dirtMoundEnergy );
		bundle.put( DIRT_MOUND_BURROW, dirtMoundBurrow );
		bundle.put( PURPLE_FROZEN, purpleFrozen );
		bundle.put( SNOW_CHEST, snowChest );
		bundle.put( BURIED, buried );
		bundle.put( BURIED_REVEALED, buriedRevealed );
		bundle.put( MATRYOSHKA_PENDING, matryoshkaPending );
		bundle.put( MATRYOSHKA_CHILD, matryoshkaChild );
		bundle.put( DAMOCLES_CLONE, damoclesClone );
		bundle.put( DARK_CHEST, darkChest );
		bundle.put( KEYLESS_CHEST, keylessChest );
		bundle.put( RAT_VAULT_CHEST, ratVaultChest );
		bundle.put( MINIBOSS_CRYSTAL_CHEST, minibossCrystalChest );
	}
	
}
