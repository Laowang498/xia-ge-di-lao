/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 土堆：墓碑式互动装饰（Heap.Type.DIRT_MOUND）。
 * - 2026-10-04 改造：土堆不再以 Mob 形式生成——旧版是"占格挡路的中立实体"，
 *   会被飞弹/法术/诅咒命中，而 damage() 吞伤害 + die() 空实现导致"打不死又赖场"，
 *   亡灵法师的黑暗飞弹命中后会卡死（诅咒 buff 每回合反复触发致死分支而状态不变）。
 * - 本类保留为**旧档兼容壳**：旧存档里已生成的土堆 Mob 反序列化需要该类存在；
 *   读档时由 Level.restoreFromBundle 调用 migrateToHeap() 就地转成装饰堆。
 * - 新的装饰逻辑全部为静态方法，供 Level / Heap / Hero / 炸弹 / 探地卷轴 复用：
 *   生成 placeHeap/trySpawn、挖掘 digOpen、炸开 blastOpen、铁铲判定 hasShovel/digTurns、
 *   预掷 ensureRolled、探地卷轴 reveal、掉落概况 lootSummary、旧档迁移 migrateToHeap。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DirtMoundSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;

public class DirtMound extends Mob {

	{
		spriteClass = DirtMoundSprite.class;

		HP = HT = 1;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = 0;
		state = PASSIVE;

		//中立阵营：点击时走"交互"分支（HeroAction.Interact）而非普通攻击
		alignment = Alignment.NEUTRAL;

		properties.add( Property.IMMOVABLE );
	}

	//=========== 旧档兼容字段（旧存档内保存的埋藏/揭示状态；迁移到 Heap 后由堆接管）===========
	/** 已确定的埋藏物品（旧档解析用） */
	private ArrayList<Item> buriedItems = new ArrayList<>();
	/** 已确定的炼金能量（旧档解析用） */
	private int buriedEnergy = 0;
	/** 掉落是否已确定（旧档解析用） */
	private boolean rolled = false;
	/** 是否已被探地卷轴揭示（旧档解析用） */
	private boolean revealed = false;

	//不做事：安静的土丘（正常流程不会生成；读档迁移后即被移除）
	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	//旧档兜底：若迁移遗漏导致该 Mob 仍存在于场上，正常移除而不是空实现——
	//否则"HP 归零但 die() 什么都不做"会重演卡死（诅咒/击杀判定反复触发而状态不变）
	@Override
	public void die( Object cause ) {
		destroy();
	}

	@Override
	public void destroy() {
		HP = 0;
		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 0;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return 0;
	}

	@Override
	public int damageRoll() {
		return 0;
	}

	//中立惰性物件：点击时优先走交互
	@Override
	public boolean heroShouldInteract() {
		return true;
	}

	//点击互动（仅旧档兜底）：就地迁移为装饰堆后立即挖开
	@Override
	public boolean interact( Char c ) {
		if (!(c instanceof Hero)){
			return false;
		}
		Hero hero = (Hero) c;

		if (!hasShovel( hero )){
			GLog.w( Messages.get( this, "need_shovel" ) );
			return true;
		}

		GLog.p( Messages.get( this, "dig_start" ) );
		if (sprite != null){
			Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		}
		hero.spendAndNext( digTurns( hero ) );

		migrateToHeap( Dungeon.level );
		Heap heap = Dungeon.level == null ? null : Dungeon.level.heaps.get( pos );
		if (heap != null && heap.type == Heap.Type.DIRT_MOUND && digOpen( heap )){
			heap.type = Heap.Type.HEAP;
			if (heap.sprite != null){
				heap.sprite.link();
				heap.sprite.drop();
			}
		}
		destroy();
		return true;
	}

	//=================================================================
	//生成：Level.create() 中 createItems() 之后调用（放置 DIRT_MOUND 装饰堆）
	//=================================================================
	/**
	 * 尝试在本层生成一个土堆装饰。仅在标准房间的 EMPTY/GRASS 空地生成。
	 * 校验链与旧版土堆 Mob 完全一致（概率/落点规则不变）。
	 * @return 是否成功放置
	 */
	public static boolean trySpawn( RegularLevel level ){
		for (int attempt = 0; attempt < 80; attempt++){
			int cell = Random.Int( level.length() );
			if (level.map[cell] != Terrain.EMPTY && level.map[cell] != Terrain.GRASS) continue;
			if (!level.passable[cell] || level.solid[cell]) continue;
			if (!level.openSpace[cell]) continue;
			if (level.traps.get(cell) != null || level.plants.get(cell) != null) continue;
			if (level.heaps.get(cell) != null) continue;
			if (level.findMob(cell) != null) continue;
			if (level.isInUnopenedLockedRoom(cell)) continue;
			//仅标准房间（排除钥匙房/入口/出口/商店等特殊房）
			Room room = level.room( cell );
			if (!(room instanceof StandardRoom)) continue;

			placeHeap( level, cell );
			return true;
		}
		return false;
	}

	/** 在指定格放置一枚 DIRT_MOUND 装饰堆（空物品；奖励在探地卷轴揭示/首次挖掘时预掷）。 */
	public static void placeHeap( Level level, int cell ){
		Heap heap = new Heap();
		heap.type = Heap.Type.DIRT_MOUND;
		heap.pos = cell;
		level.heaps.put( cell, heap );
	}

	/** 在指定格放置一枚钻地临时土堆（螃蟹/寄居蟹技能专用，不可挖掘/炸开/震地出奖励）。 */
	public static void placeBurrowHeap( Level level, int cell ){
		Heap heap = new Heap();
		heap.type = Heap.Type.DIRT_MOUND;
		heap.pos = cell;
		heap.dirtMoundBurrow = true;
		heap.dirtMoundRolled = true;
		level.heaps.put( cell, heap );
	}

	//=================================================================
	//装饰版逻辑（Heap / Hero / 炸弹 / 探地卷轴 共用）
	//=================================================================
	/** 铁铲判定：手持铁铲（普通/金铁铲均为 IronShovel，金化走 shovel.golden）；
	 *  机关师工程铲（M5 重制 F1）同样视为可挖掘的铲子。 */
	public static boolean hasShovel( Hero hero ){
		return hero != null && (hero.belongings.weapon instanceof IronShovel
				|| hero.belongings.weapon instanceof EngineeringShovel);
	}

	/** 挖掘耗时：金铁铲 1 回合，普通铁铲 3 回合。 */
	public static float digTurns( Hero hero ){
		IronShovel shovel = null;
		if (hero != null && hero.belongings.weapon instanceof IronShovel){
			shovel = (IronShovel) hero.belongings.weapon;
		}
		return (shovel != null && shovel.golden) ? 1f : 3f;
	}

	/**
	 * 挖开/炸开土堆的结算（不含回合消耗——挖掘由 Hero 消耗回合，炸开不消耗）。
	 * @return true=有奖励（调用方把堆转成普通 HEAP 让物品落地）；false=一无所获（堆已销毁，不留空堆）
	 */
	public static boolean digOpen( Heap heap ){
		if (heap == null || heap.type != Heap.Type.DIRT_MOUND || heap.dirtMoundBurrow) return false;

		//成就「挖坟掘墓」：与土堆互动计次（跨局累计；每堆仅一次，转 HEAP/销毁后不再进入）
		Badges.countDirtMound();

		ensureRolled( heap );

		//炼金能量此刻才真正结算（探地卷轴预览不会提前加进炼金槽）
		if (heap.dirtMoundEnergy > 0){
			Dungeon.energy += heap.dirtMoundEnergy;
			GLog.i( Messages.get( DirtMound.class, "energy_gain", heap.dirtMoundEnergy ) );
			heap.dirtMoundEnergy = 0;
		}

		if (heap.isEmpty()){
			GLog.i( Messages.get( DirtMound.class, "nothing" ) );
			heap.destroy();
			return false;
		}
		GLog.p( Messages.get( DirtMound.class, "loot_done" ) );
		return true;
	}

	/** 炸弹/爆炸炸开土堆：提示 + 结算奖励；有奖励则转成普通堆并掉落贴图（不消耗玩家回合）。 */
	public static void blastOpen( Heap heap ){
		if (heap == null || heap.type != Heap.Type.DIRT_MOUND || heap.dirtMoundBurrow) return;

		GLog.p( Messages.get( DirtMound.class, "blast_open" ) );

		if (digOpen( heap )){
			heap.type = Heap.Type.HEAP;
			if (heap.sprite != null){
				heap.sprite.link();
				heap.sprite.drop();
			}
		}
	}

	/** 探地卷轴：确定埋藏奖励并标记为已揭示（info 显示掉落概况；幂等）。 */
	public static void reveal( Heap heap ){
		if (heap == null || heap.type != Heap.Type.DIRT_MOUND || heap.dirtMoundBurrow) return;

		ensureRolled( heap );
		heap.dirtMoundRevealed = true;
	}

	/** 确定埋藏掉落（幂等：只掷一次；1~2 个奖励，各自独立 roll，直接存进堆内）。 */
	public static void ensureRolled( Heap heap ){
		if (heap == null || heap.type != Heap.Type.DIRT_MOUND || heap.dirtMoundBurrow || heap.dirtMoundRolled) return;

		int rolls = Random.Int( 2 ) + 1;
		//解锁「挖坟掘墓」后：土堆多 roll 一次奖励
		if (MetaProgress.isGraveRobberUnlocked()){
			rolls++;
		}
		for (int i = 0; i < rolls; i++){
			rollReward( heap );
		}
		//拆弹包：每座土堆额外 1% 独立判定（与上面的奖励 roll 互不影响）
		com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit defuseKit =
				com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit.rollDirtMoundDrop();
		if (defuseKit != null){
			heap.items.add( defuseKit );
		}
		//宝石系统：土堆额外 1.5% 独立判定掉落随机宝石
		if (Random.Float() < 0.015f){
			heap.items.add( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem() );
		}
		heap.dirtMoundRolled = true;
	}

	/** 掉落概况（粗略类别，不含具体数量/名称）：金币 / 装备 / 道具 / 炼金能量。 */
	public static String lootSummary( Heap heap ){
		boolean gold = false;
		boolean gear = false;
		boolean item = false;
		for (Item it : heap.items){
			if (it instanceof Gold){
				gold = true;
			} else if (it instanceof Weapon || it instanceof Armor){
				gear = true;
			} else {
				item = true;
			}
		}
		ArrayList<String> parts = new ArrayList<>();
		if (gold)                       parts.add( Messages.get( DirtMound.class, "loot_gold" ) );
		if (gear)                       parts.add( Messages.get( DirtMound.class, "loot_gear" ) );
		if (item)                       parts.add( Messages.get( DirtMound.class, "loot_item" ) );
		if (heap.dirtMoundEnergy > 0)   parts.add( Messages.get( DirtMound.class, "loot_energy" ) );
		if (parts.isEmpty()) {
			return Messages.get( DirtMound.class, "loot_none" );
		}
		StringBuilder sb = new StringBuilder();
		for (String s : parts){
			if (sb.length() > 0) sb.append( "、" );
			sb.append( s );
		}
		return sb.toString();
	}

	//单次奖励 roll（60% 金币+能量 / 20% 药水或1~3阶武器防具 / 10% 卷轴 / 10% 无）——概率与数值与原版完全一致
	private static void rollReward( Heap heap ){
		int roll = Random.Int( 100 );
		if (roll < 60){
			//60%：金币 20~300（基于楼层数，上限 300）+ 0~5 炼金能量
			int gold = Random.Int( 20 + 5 * Dungeon.depth, 100 + 20 * Dungeon.depth );
			gold = Math.min( 300, gold );
			heap.items.add( new Gold( gold ) );

			//炼金能量仅记录，待挖掘/炸开时才真正结算（使探地卷轴可提前预览）
			heap.dirtMoundEnergy += Random.IntRange( 0, 5 );
		} else if (roll < 80){
			//20%：随机药水 / 随机 1~3 阶武器或防具 / 黄金火药（各 1/3）
			int pick = Random.Int( 3 );
			if (pick == 2){
				com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder gunpowder =
						com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.tryCreateForDrop();
				if (gunpowder != null){
					heap.items.add( gunpowder );
					return;
				}
				//达到本局上限：回退为装备
				pick = 1;
			}
			if (pick == 0){
				Item potion = Generator.random( Generator.Category.POTION );
				if (potion != null) heap.items.add( potion );
			} else {
				Item gear;
				if (Random.Int( 2 ) == 0){
					gear = randomTierWeapon();
				} else {
					gear = Generator.random( Generator.Category.ARMOR );
				}
				if (gear != null) heap.items.add(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.maybeReplaceEquipment(gear, 0.06f));
			}
		} else if (roll < 90){
			//10%：随机卷轴
			Item scroll = Generator.random( Generator.Category.SCROLL );
			if (scroll != null) heap.items.add( scroll );
		}
		//其余 10%：无奖励
	}

	//随机 1~3 阶可掉落武器（Generator.random 抽到 0 权重项返回 null，重试）
	private static Item randomTierWeapon(){
		Generator.Category[] tiers = {
				Generator.Category.WEP_T1,
				Generator.Category.WEP_T2,
				Generator.Category.WEP_T3
		};
		for (int i = 0; i < 12; i++){
			Item it = Generator.random( tiers[Random.Int( 3 )] );
			if (it != null) return it;
		}
		return null;
	}

	//=================================================================
	//旧档迁移
	//=================================================================
	/**
	 * 把 Mob 形态的土堆就地转成 DIRT_MOUND 装饰堆（保留预掷/揭示状态与埋藏物）。
	 * 该格已有其他物品堆时只移除 Mob、不覆盖既有堆（避免物品丢失）。
	 */
	public void migrateToHeap( Level level ){
		if (level == null) return;

		if (level.heaps.get( pos ) == null){
			Heap heap = new Heap();
			heap.type = Heap.Type.DIRT_MOUND;
			heap.pos = pos;
			heap.items.addAll( buriedItems );
			heap.dirtMoundEnergy = buriedEnergy;
			heap.dirtMoundRolled = rolled;
			heap.dirtMoundRevealed = revealed;
			level.heaps.put( pos, heap );
		}
	}

	//=========== 持久化（旧档解析用）===========

	private static final String BURIED_ITEMS  = "buried_items";
	private static final String BURIED_ENERGY = "buried_energy";
	private static final String ROLLED        = "rolled";
	private static final String REVEALED      = "revealed";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BURIED_ENERGY, buriedEnergy );
		bundle.put( ROLLED, rolled );
		bundle.put( REVEALED, revealed );
		bundle.put( BURIED_ITEMS, buriedItems );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		buriedEnergy = bundle.getInt( BURIED_ENERGY );
		rolled = bundle.getBoolean( ROLLED );
		revealed = bundle.getBoolean( REVEALED );
		buriedItems.clear();
		//旧存档无该键：跳过（避免 getCollection 对缺失键抛 JSON 异常）
		if (bundle.contains( BURIED_ITEMS )){
			Collection<Bundlable> col = bundle.getCollection( BURIED_ITEMS );
			if (col != null){
				for (Bundlable b : col){
					if (b instanceof Item) buriedItems.add( (Item) b );
				}
			}
		}
	}
}
