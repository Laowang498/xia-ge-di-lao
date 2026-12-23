/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·元素之石的效果函数集合：
 * - Char.attack 命中前/命中后的金、火附着钩子（近战/投掷，由 Char.java 调用）；
 * - 元素施法所需的地块工具（植物统计、火焰生成/扑灭、水地形、击退、落点校验、地块元素判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.elf;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MetalStrikeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NatureBarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneFireImbueBuff;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EarthGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RainbowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ElementalStoneFuncs {

	/**
	 * 元素之石火焰伤害专用源标记：所有火元素直接伤害统一使用它作为伤害源。
	 * - 已注册进 AntiMagic.RESISTS → 走魔法口径（珠光护手暴击 / 法术增幅 / 魔抗 / 回归基本功 / 愤怒 均生效）；
	 * - 已注册进 PrismaticArmor.isFireSource → 被判定为火焰伤害；
	 * - Char.damage 中映射为 FloatingText.BURNING → 显示火焰图标。
	 */
	public static class FireDamage {}

	/** 火焰伤害源单例（避免频繁 new；AntiMagic 按 getClass() 精确匹配，单例安全）。 */
	public static final FireDamage FIRE_DAMAGE = new FireDamage();

	// ------------------------------------------------------------------
	// Char.attack 钩子（金/火附着）
	// ------------------------------------------------------------------

	/** 命中前：金附着的额外物理伤害（近战/投掷；火/电附伤改为命中后的独立魔法伤害，见 onHeroAttackDealt）。 */
	public static int onHeroAttackBonus( Hero hero, int dmg ) {
		if (hero == null || dmg <= 0) return dmg;

		MetalStrikeBuff metal = hero.buff( MetalStrikeBuff.class );
		if (metal != null) {
			dmg += metal.bonus();
		}

		return dmg;
	}

	/** 命中后：金（生成金币、消耗层数）/ 火（灼烧 + 独立魔法火焰附伤）；电附着见 onHeroAttackElectric。 */
	public static void onHeroAttackDealt( Hero hero, Char enemy, int hpLost ) {
		if (hero == null || enemy == null) return;

		MetalStrikeBuff metal = hero.buff( MetalStrikeBuff.class );
		if (metal != null) {
			if (hpLost > 0) {
				Dungeon.level.drop( new Gold( hpLost ), enemy.pos ).sprite.drop( enemy.pos );
			}
			metal.consumeStack();
		}

		StoneFireImbueBuff fire = hero.buff( StoneFireImbueBuff.class );
		if (fire != null) {
			if (enemy.isAlive()) {
				Burning burning = Buff.affect( enemy, Burning.class );
				if (burning != null && burning.target != null) {
					burning.reignite( enemy, fire.burnTurns() );
				}

				//火焰附伤：独立火焰伤害实例（火焰图标；受珠光护手/法术增幅/伤害增幅影响，可触发蒸发）
				int hpBefore = enemy.HP;
				dealFireDamage( enemy, fire.rollBonusDamage(), hero );
				onFireDamageDealt( hero, enemy, Math.max( 0, hpBefore - enemy.HP ) );
			}
			fire.consumeStack();
		}
	}

	/**
	 * 电元素附着：近战/投掷命中附带 2~4 点魔法伤害（独立实例）。
	 * 由 Char.attack 的命中块调用——不含法杖命中（Q12 口径"近战攻击附带"）。
	 */
	public static void onHeroAttackElectric( Hero hero, Char enemy ) {
		if (hero == null || enemy == null || !enemy.isAlive()) return;

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElectricImbueBuff elec =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElectricImbueBuff.class );
		if (elec != null) {
			enemy.damage( elec.damageRoll(), stoneSource( hero ) );
		}
	}

	// ------------------------------------------------------------------
	// 地块工具
	// ------------------------------------------------------------------

	/** 统计指定格 range 范围内（含半径 2）的植物数量。 */
	public static int plantsInRange( int cell, int range ) {
		if (Dungeon.level == null) return 0;
		int count = 0;
		for (Plant p : Dungeon.level.plants.valueList()) {
			if (p != null && Dungeon.level.distance( cell, p.pos ) <= range) {
				count++;
			}
		}
		return count;
	}

	/** 半径内全部格子（含中心）。 */
	public static ArrayList<Integer> cellsAround( int cell, int range ) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null) {
			cells.add( cell );
			return cells;
		}
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.distance( c, cell ) <= range) {
				cells.add( c );
			}
		}
		return cells;
	}

	/** 扑灭半径内的火焰（普通火）。 */
	public static void douseFireAround( int cell, int range ) {
		if (Dungeon.level == null) return;
		Fire fire = (Fire) Dungeon.level.blobs.get( Fire.class );
		if (fire == null || fire.volume <= 0 || fire.cur == null) return;

		for (int c : cellsAround( cell, range )) {
			if (fire.cur[c] > 0) {
				fire.clear( c );
			}
		}
	}

	/** 在半径内的可通行格生成火焰。 */
	public static void createFireAround( int cell, int range ) {
		if (Dungeon.level == null) return;
		for (int c : cellsAround( cell, range )) {
			if (Dungeon.level.passable[c] || Dungeon.level.avoid[c]) {
				GameScene.add( Blob.seed( c, 2, Fire.class ) );
			}
		}
	}

	/** 在半径内的"正常地面"生成水地形（先扑灭该格火焰）。虚空/出入口/门/基座等特殊地形不铺水。 */
	public static void createWaterAround( int cell, int range ) {
		if (Dungeon.level == null) return;
		Fire fire = (Fire) Dungeon.level.blobs.get( Fire.class );

		for (int c : cellsAround( cell, range )) {
			if (!canFlood( c )) continue;

			if (fire != null && fire.volume > 0 && fire.cur != null && fire.cur[c] > 0) {
				fire.clear( c );
			}

			Level.set( c, Terrain.WATER );
			GameScene.updateMap( c );
		}
	}

	/**
	 * 该格能否被水淹没（白名单：仅正常地面）。
	 * 排除虚空(CHASM)/出入口(ENTRANCE、EXIT)/各类门/基座/井/陷阱/祭坛等特殊地形，
	 * 避免铺水后填平深渊或抹掉楼梯导致关卡无法通行/无法过关。
	 */
	private static boolean canFlood( int cell ) {
		if (Dungeon.level.solid[cell]) return false;
		switch (Dungeon.level.map[cell]) {
			case Terrain.EMPTY:
			case Terrain.EMPTY_SP:
			case Terrain.EMPTY_DECO:
			case Terrain.CUSTOM_DECO_EMPTY:
			case Terrain.INACTIVE_TRAP:
			case Terrain.GRASS:
			case Terrain.HIGH_GRASS:
			case Terrain.FURROWED_GRASS:
			case Terrain.EMBERS:
				return true;
			default:
				return false;
		}
	}

	/** 把敌人沿“远离 fromCell”的方向击退 1 格（被束缚/无落点/有占位则不移动；落点是深渊/悬崖则推下去坠亡）。 */
	public static void knockBackAwayFrom( Char enemy, int fromCell ) {
		if (enemy == null || !enemy.isAlive() || enemy.rooted || Dungeon.level == null) return;

		int w = Dungeon.level.width();
		int ex = enemy.pos % w, ey = enemy.pos / w;
		int fx = fromCell % w, fy = fromCell / w;

		int dx = Integer.compare( ex - fx, 0 );
		int dy = Integer.compare( ey - fy, 0 );
		if (dx == 0 && dy == 0) return;

		int dir;
		if (dy == 0) {
			dir = (dx < 0) ? -1 : 1;
		} else if (dx == 0) {
			dir = (dy < 0) ? -w : w;
		} else {
			dir = ((dy < 0) ? -w : w) + ((dx < 0) ? -1 : 1);
		}

		int target = enemy.pos + dir;
		if (target < 0 || target >= Dungeon.level.length()) return;

		//落点判定：普通可走格；或深渊/悬崖（可把敌人推下去坠亡）；飞行单位另可落在 avoid 格
		boolean pit = Dungeon.level.pit[target];
		if (!Dungeon.level.passable[target]
				&& !pit
				&& !(enemy.flying && Dungeon.level.avoid[target])) {
			return;
		}
		if (Actor.findChar( target ) != null) return;

		int from = enemy.pos;
		enemy.pos = target;

		//坠崖：先把精灵挪到悬崖格，再由 occupyCell 走 Chasm.mobFall（即死 + 坠落动画 + 掉落入深渊）
		if (pit && !enemy.flying) {
			if (enemy.sprite != null) enemy.sprite.place( target );
			Dungeon.level.occupyCell( enemy );
			return;
		}

		if (enemy.sprite != null) {
			enemy.sprite.jump( from, target, 0, 0.1f, null );
		}
		Dungeon.level.occupyCell( enemy );
	}

	/** 该格的敌人（存活且敌对）。 */
	public static Char enemyAt( int cell ) {
		Char ch = Actor.findChar( cell );
		return (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) ? ch : null;
	}

	/** 该格是否可放置召唤物（实时地图校验：可通行 + 无单位 + 无物品堆）。 */
	public static boolean canPlaceAt( int cell ) {
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell]
				&& Actor.findChar( cell ) == null
				&& Dungeon.level.heaps.get( cell ) == null;
	}

	/** 落点优先，其次 1 环 8 邻格；找不到返回 -1。 */
	public static int findEmptyCellNear( int cell ) {
		if (canPlaceAt( cell )) return cell;
		if (Dungeon.level == null) return -1;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = cell + i;
			if (canPlaceAt( c )) return c;
		}
		return -1;
	}

	// ------------------------------------------------------------------
	// 地块元素判定（元素切换用）
	// ------------------------------------------------------------------

	/** 该格是否有燃烧火焰。 */
	public static boolean fireAt( int cell ) {
		if (Dungeon.level == null) return false;
		Fire fire = (Fire) Dungeon.level.blobs.get( Fire.class );
		return fire != null && fire.volume > 0 && fire.cur != null && fire.cur[cell] > 0;
	}

	/** 该格是否火焰陷阱（烈焰陷阱 BurningTrap，点燃附近一块区域）。 */
	public static boolean burningTrapAt( int cell ) {
		if (Dungeon.level == null) return false;
		Trap trap = Dungeon.level.traps.get( cell );
		return trap instanceof BurningTrap;
	}

	/** 该格是否爆炎陷阱（BlazingTrap，点燃很大一块区域）。 */
	public static boolean blazingTrapAt( int cell ) {
		if (Dungeon.level == null) return false;
		Trap trap = Dungeon.level.traps.get( cell );
		return trap instanceof BlazingTrap;
	}

	/** 该格是否余烬地面（Terrain.EMBERS：草地烧尽后的焦地，踩上去余烬会复燃）。 */
	public static boolean embersAt( int cell ) {
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.map[cell] == Terrain.EMBERS;
	}

	/**
	 * 该格是否"燃灯墙面"（壁灯）。
	 * 监狱系关卡（PrisonLevel / 其子类 RuinedCityLevel / PrisonBossLevel）会把壁灯
	 * （PrisonLevel.Torch 火焰粒子）渲染在每一个 Terrain.WALL_DECO 上。
	 * 注意：其它关卡类型的 WALL_DECO 并非火焰——洞穴=晶脉(Vein)、城市=烟雾(Smoke)、
	 * 大厅/下水道=各色装饰——因此必须按关卡类型限定，不能只看地块。
	 */
	public static boolean burningLampAt( int cell ) {
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.map[cell] != Terrain.WALL_DECO) return false;
		return Dungeon.level instanceof PrisonLevel || Dungeon.level instanceof PrisonBossLevel;
	}

	/** 该格是否为草/植物。 */
	public static boolean plantAt( int cell ) {
		if (Dungeon.level == null) return false;
		if (Dungeon.level.plants.get( cell ) != null) return true;
		int terrain = Dungeon.level.map[cell];
		return terrain == Terrain.HIGH_GRASS
				|| terrain == Terrain.GRASS
				|| terrain == Terrain.FURROWED_GRASS;
	}

	/** 该格是否有金币、任意宝箱或地上的武器（金元素的切换来源）。 */
	public static boolean treasureAt( int cell ) {
		if (Dungeon.level == null) return false;
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap == null) return false;
		if (heap.type == Heap.Type.CHEST
				|| heap.type == Heap.Type.LOCKED_CHEST
				|| heap.type == Heap.Type.CRYSTAL_CHEST) {
			return true;
		}
		for (Item item : heap.items) {
			if (item instanceof Gold) return true;
			//地上的武器（近战/投掷/法师杖）同样视为金元素来源
			if (item instanceof Weapon) return true;
		}
		return false;
	}

	/**
	 * 按地块类型得出元素（火焰 > 水 > 草/植物 > 金币/宝箱/地上武器 > 电 > 暗 > 土）。
	 * 电/暗需「更多元素」天赋解锁（+1 电：电场/电陷阱；+2 暗：虚空/悬崖）。无法判定返回 null。
	 */
	public static ElementalStone.Element elementFromCell( int cell ) {
		if (Dungeon.level == null) return null;
		if (cell < 0 || cell >= Dungeon.level.length()) return null;

		//燃灯墙面（监狱系关卡的壁灯）：虽是实心墙，但视为火元素
		if (burningLampAt( cell )) return ElementalStone.Element.FIRE;

		if (Dungeon.level.solid[cell]) return null;

		Hero hero = Dungeon.hero;
		int more = hero != null ? hero.pointsInTalent( Talent.EF_MORE_ELEMENTS ) : 0;

		if (fireAt( cell ) || burningTrapAt( cell ) || blazingTrapAt( cell ) || embersAt( cell )) return ElementalStone.Element.FIRE;
		if (Dungeon.level.map[cell] == Terrain.WATER) return ElementalStone.Element.WATER;
		if (plantAt( cell )) return ElementalStone.Element.WOOD;
		if (treasureAt( cell )) return ElementalStone.Element.METAL;
		if (more >= 1 && (electricAt( cell ) || shockingTrapAt( cell ))) return ElementalStone.Element.ELECTRIC;
		if (more >= 2 && chasmAt( cell )) return ElementalStone.Element.DARK;
		//未解锁暗元素时：悬崖（同时 passable/avoid）不判为土
		if (chasmAt( cell )) return null;
		if (Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) return ElementalStone.Element.EARTH;
		return null;
	}

	/** 该格是否有电场（Electricity / ElectricField / 电手雷 ShockerBlob 地块）。 */
	public static boolean electricAt( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.blobs == null) return false;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob blob : Dungeon.level.blobs.values()) {
			boolean electric = blob instanceof Electricity || blob instanceof ElectricField
					|| blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility.ShockerBlob
					|| blob instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.ShockerAbility.ShockerBlob;
			//以当前格强度为准；不依赖全场缓存总量，不读取上一帧的 off 数组。
			if (electric && blob.cur != null && cell < blob.cur.length && blob.cur[cell] > 0) return true;
		}
		return false;
	}

	/** 该格是否电陷阱。 */
	public static boolean shockingTrapAt( int cell ) {
		if (Dungeon.level == null) return false;
		Trap trap = Dungeon.level.traps.get( cell );
		return trap instanceof ShockingTrap;
	}

	/** 该格是否虚空/悬崖。 */
	public static boolean chasmAt( int cell ) {
		return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.map[cell] == Terrain.CHASM;
	}

	/** 火伤害随机值（扔出用）。 */
	public static int fireThrowDamage( int min, int max ) {
		return Random.NormalIntRange( min, max );
	}

	// ==================================================================
	// 木·留地光环（元素之石扔出后留在原地持续释放树肤）
	// ==================================================================

	/** 方形范围内刷新树肤（落地立即生效与光环每回合共用；多来源取最强合并不叠加）。 */
	public static void refreshWoodBarkAround( int cell, int radius, int armor, float turns ){
		if (Dungeon.level == null) return;
		for (int c : cellsAround( cell, radius )) {
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ALLY) {
				NatureBarkBuff bark = Buff.affect( ch, NatureBarkBuff.class );
				if (bark != null && bark.target == ch) {
					bark.setBark( armor, turns, true, true );
				}
			}
		}
	}

	/**
	 * 元素之石（木）留地光环：落点保留 N 回合，每回合为方形范围内的友军刷新树肤。
	 * - 范围：第1回合 3x3，自第2回合起 5x5（"第二回合范围扩大一格"）；
	 * - 离场逐渐消失：不再刷新后，已获得的树肤按自身规则（每回合+1、每3回合-1）衰减至结束；
	 * - 不叠加：树肤多来源取最强合并；同一英雄同时只保留一个光环（再次扔出会替换旧光环）；
	 * - 提示：叶片粒子（不画硬边框）+ 落点显示元素之石本体；离开该层时计时暂停。
	 */
	public static class ElementalStoneAura extends Buff {

		{
			revivePersists = true;
		}

		private int cell = -1;
		private int depth = 0;
		private int armor = 2;
		private float turns = 10f;
		private int age = 0;

		//表现层（不入存档）：石头贴图与场景引用
		private ItemSprite stoneSprite;
		private Object sceneRef;

		public void setup( int cell, int armor, float turns ){
			cleanupSprite();
			this.cell = cell;
			this.depth = Dungeon.depth;
			this.armor = armor;
			this.turns = turns;
			this.age = 0;
			this.sceneRef = null;
		}

		public int armor(){ return armor; }
		public float turnsLeft(){ return turns; }

		/** 光环当前是否生效（在本层且未结束）。 */
		public boolean active(){
			return cell >= 0 && turns > 0f && Dungeon.level != null && Dungeon.depth == depth;
		}

		public int cell(){ return cell; }

		/** 当前范围：第1回合 3×3（半径1），自第2回合起 5×5（半径2）。 */
		public int radius(){ return age >= 1 ? 2 : 1; }

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public boolean act(){

			if (Dungeon.level == null || cell < 0){
				end();
				return true;
			}

			//场景重建（进出楼层/读档）后需要重新挂贴图
			if (sceneRef != Game.scene()){
				sceneRef = Game.scene();
				stoneSprite = null;
			}

			//仅在本层计时与释放；离开该层时暂停（其它楼层尺寸更小也不结束光环）
			if (Dungeon.depth == depth){

				//本层坐标校验（正常恒成立；仅在异常存档时兜底）
				if (cell >= Dungeon.level.length()){
					end();
					return true;
				}

				int radius = age >= 1 ? 2 : 1;

				ensureSprite();

				//叶片粒子提示（不显示硬边框）
				for (int c : cellsAround( cell, radius )){
					if (Dungeon.level.heroFOV[c] && Random.Int( 5 ) == 0){
						CellEmitter.get( c ).burst( LeafParticle.LEVEL_SPECIFIC, 1 );
					}
				}

				//刷新方形范围内的友军树肤
				refreshWoodBarkAround( cell, radius, armor, turns );

				//元素精灵·木灵专精：范围内的腐莓触手狂暴（每回合刷新；离圈后自然结束）
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
					if (m instanceof Tendril && m.isAlive()
							&& Dungeon.level.distance( m.pos, cell ) <= radius){
						Buff.prolong( m, ElfTalentFuncs.TendrilFrenzy.class, 1f );
					}
				}

				turns -= TICK;
				age++;
				if (turns <= 0f){
					end();
					return true;
				}
			}

			spend( TICK );
			return true;
		}

		private void ensureSprite(){
			if (stoneSprite == null && Game.scene() instanceof GameScene){
				//TODO 暂用特异强化石图标占位；待元素之石专属贴图后替换
				stoneSprite = new ItemSprite( ItemSpriteSheet.SPECIAL_STONE );
				stoneSprite.x = (cell % Dungeon.level.width()) * 16;
				stoneSprite.y = (cell / Dungeon.level.width()) * 16;
				((GameScene) Game.scene()).add( stoneSprite );
			}
			if (stoneSprite != null){
				stoneSprite.visible = Dungeon.depth == depth && Dungeon.level.heroFOV[cell];
			}
		}

		private void cleanupSprite(){
			if (stoneSprite != null){
				stoneSprite.killAndErase();
				stoneSprite = null;
			}
		}

		private void end(){
			cleanupSprite();
			detach();
		}

		@Override
		public void detach(){
			cleanupSprite();
			super.detach();
		}

		private static final String CELL = "cell";
		private static final String DEPTH = "depth";
		private static final String ARMOR = "armor";
		private static final String TURNS = "turns";
		private static final String AGE = "age";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( DEPTH, depth );
			bundle.put( ARMOR, armor );
			bundle.put( TURNS, turns );
			bundle.put( AGE, age );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			depth = bundle.getInt( DEPTH );
			armor = bundle.getInt( ARMOR );
			turns = bundle.getFloat( TURNS );
			age = bundle.getInt( AGE );
		}
	}

	/** 指定格是否处于当前英雄的木元素部署范围内（供触手生命强化判定）。 */
	public static boolean inWoodAura( int cell ){
		Hero hero = Dungeon.hero;
		if (hero == null || Dungeon.level == null) return false;
		ElementalStoneAura aura = hero.buff( ElementalStoneAura.class );
		if (aura == null || !aura.active()) return false;
		return Dungeon.level.distance( cell, aura.cell() ) <= aura.radius();
	}

	// ==================================================================
	// 元素专精（元素增幅 / 元素强化 / 元素反应 / 电·暗）
	// ==================================================================

	/** 元素增幅档位：元素专精本体 = 0，元素强化 +1/+2/+3 → 1/2/3；非元素专精 → -1。 */
	public static int elementAmpTier( Hero hero ){
		if (hero == null || hero.subClass != HeroSubClass.ELEMENT_MASTER) return -1;
		return hero.pointsInTalent( Talent.EF_ELEMENT_AMP );
	}

	/** 元素反应档位（0 = 未点出）。 */
	public static int elementReactTier( Hero hero ){
		if (hero == null || hero.subClass != HeroSubClass.ELEMENT_MASTER) return 0;
		return hero.pointsInTalent( Talent.EF_ELEMENT_REACT );
	}

	/** 元素之石伤害源（魔法口径：珠光护手 / 法术增幅 / AntiMagic 均识别）；无石头时回落为英雄（物理口径）。 */
	public static Object stoneSource( Hero hero ){
		if (hero == null) return null;
		ElementalStone stone = hero.belongings != null ? hero.belongings.getItem( ElementalStone.class ) : null;
		return stone != null ? stone : hero;
	}

	/**
	 * 元素之石火焰伤害统一结算入口：以 FireDamage 标记为伤害源
	 * （→ 火焰图标 + 魔法口径：珠光护手 / 法术增幅 / 魔抗 自动生效），
	 * 并补上「坚毅不倒」全局伤害增幅（回归基本功 / 愤怒已由 Char.damage 的钩子自动结算，避免重复）。
	 */
	public static void dealFireDamage( Char victim, int dmg, Hero hero ){
		if (victim == null || dmg <= 0) return;
		float unyielding = com.shatteredpixel.shatteredpixeldungeon.actors.legend.DamageAmpStats
				.unyieldingBonus( hero != null ? hero : Dungeon.hero );
		if (unyielding > 0f) dmg = Math.round( dmg * (1f + unyielding) );
		victim.damage( dmg, FIRE_DAMAGE );
	}

	/** 真实伤害：无视护甲与护盾直接扣血（白色飘字；独立于 Char.damage 防御逻辑）。 */
	public static void dealTrueDamage( Char victim, int dmg, Object src ){
		if (victim == null || !victim.isAlive() || dmg <= 0) return;
		victim.HP -= dmg;
		if (victim.sprite != null){
			victim.sprite.showStatus( CharSprite.DEFAULT, Integer.toString( dmg ) );
		}
		if (victim.HP <= 0){
			victim.HP = 0;
			victim.die( src );
		}
	}

	/** 半径内全部存活敌人。 */
	public static ArrayList<Char> enemiesAround( int cell, int range ){
		ArrayList<Char> list = new ArrayList<>();
		if (Dungeon.level == null) return list;
		for (int c : cellsAround( cell, range )){
			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				list.add( ch );
			}
		}
		return list;
	}

	/** 元素增幅·水：半径内敌人冰冻 N 回合。 */
	public static void freezeAround( int cell, int range, float turns ){
		for (Char ch : enemiesAround( cell, range )){
			Buff.affect( ch, Frost.class, turns );
		}
	}

	/** 元素增幅·木：在落点半径内随机空格种下 N 株随机植物。 */
	public static void growPlantsAround( int cell, int range, int count ){
		if (Dungeon.level == null) return;
		ArrayList<Integer> spots = new ArrayList<>();
		for (int c : cellsAround( cell, range )){
			if (Dungeon.level.passable[c] && Dungeon.level.plants.get( c ) == null
					&& Actor.findChar( c ) == null){
				spots.add( c );
			}
		}
		while (count > 0 && !spots.isEmpty()){
			int c = spots.remove( Random.Int( spots.size() ) );
			Item seed = Generator.random( Generator.Category.SEED );
			if (seed instanceof Plant.Seed){
				Dungeon.level.plant( (Plant.Seed) seed, c );
			}
			count--;
		}
	}

	/**
	 * R8：木元素扔出——按木光环当前半径，召唤 1 只触手，并把半径内全部「植物」转化为触手。
	 * - 只处理 Dungeon.level.plants 中的植物对象，草丛/高草/犁痕草等地形本身不计入；
	 * - 转化后的触手与常规召唤完全一致（属性/存续按楼层结算，沿用 Tendril.spawn）；
	 * - 单层最多保留 8 只，避免连续转化/触发造成卡顿。
	 */
	public static void summonTendrilsOnThrow( Hero hero, int cell, int radius ){
		if (Dungeon.level == null) return;
		if (radius < 0) radius = 0;

		//1) 半径内先随机取一处空位召唤 1 只触手
		ArrayList<Integer> spots = new ArrayList<>();
		for (int c : cellsAround( cell, radius )){
			if (canPlaceAt( c )) spots.add( c );
		}
		if (!spots.isEmpty()){
			Tendril.spawn( hero, spots.get( Random.Int( spots.size() ) ), 20f );
		}

		//2) 半径内全部植物转化为触手（先收集坐标，避免遍历中修改 plants 集合）
		ArrayList<Integer> plantCells = new ArrayList<>();
		for (Plant p : Dungeon.level.plants.valueList()){
			if (p != null && Dungeon.level.distance( cell, p.pos ) <= radius){
				plantCells.add( p.pos );
			}
		}
		for (int pc : plantCells){
			Dungeon.level.uproot( pc );
			//优先在原植物格落位（藤蔓破土而出），该格不可用时退到相邻空位
			int spot = canPlaceAt( pc ) ? pc : findEmptyCellNear( pc );
			if (spot != -1){
				Tendril.spawn( hero, spot, 20f );
			}
		}
	}

	/** 元素增幅·火：沿弹道每格生成火焰（"飞行过程中也产生火焰"）。 */
	public static void createFireAlong( Ballistica bolt ){
		if (Dungeon.level == null || bolt == null) return;
		for (int c : bolt.subPath( 1, Math.max( 0, bolt.dist - 1 ) )){
			if (Dungeon.level.passable[c] || Dungeon.level.avoid[c]){
				GameScene.add( Blob.seed( c, 2, Fire.class ) );
			}
		}
	}

	/** 元素增幅·金：半径内敌人受到真实伤害。 */
	public static void trueDamageAround( int cell, int range, int min, int max ){
		for (Char ch : enemiesAround( cell, range )){
			dealTrueDamage( ch, Random.IntRange( min, max ), Dungeon.hero );
		}
	}

	/** 元素反应·金伐木：摧毁半径内草/植物；若确有草/植物，对范围内敌人追加物理伤害（英雄源）。 */
	public static void lumberjackAround( Hero hero, int cell, int range, int dmgMin, int dmgMax ){
		if (Dungeon.level == null) return;
		boolean found = false;
		for (int c : cellsAround( cell, range )){
			if (Dungeon.level.plants.get( c ) != null){
				Dungeon.level.uproot( c );
				found = true;
			}
			int t = Dungeon.level.map[c];
			if (t == Terrain.HIGH_GRASS || t == Terrain.GRASS){
				Level.set( c, Terrain.FURROWED_GRASS );
				GameScene.updateMap( c );
				found = true;
			}
		}
		if (!found) return;
		for (Char ch : enemiesAround( cell, range )){
			ch.damageFromPhysicalAttack( Random.IntRange( dmgMin, dmgMax ), hero );
		}

		//元素反应已触发：元素精灵 T4「魔法屏障」赋予可叠加护盾
		ElfArmorFuncs.onElementReaction( hero );
	}

	/** 元素反应·水命中灵壤守卫：为半径内守卫恢复 20/40/60 点血量。 */
	public static void healGuardsAround( int cell, int range, int reactTier ){
		if (reactTier < 1 || Dungeon.level == null) return;
		int heal = reactTier >= 3 ? 60 : reactTier == 2 ? 40 : 20;
		boolean reacted = false;
		for (int c : cellsAround( cell, range )){
			Char ch = Actor.findChar( c );
			if (ch instanceof EarthGuard && ch.isAlive()){
				ch.HP = Math.min( ch.HT, ch.HP + heal );
				if (ch.sprite != null){
					ch.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
				reacted = true;
			}
		}
		//元素反应已触发：元素精灵 T4「魔法屏障」赋予可叠加护盾
		if (reacted) ElfArmorFuncs.onElementReaction( Dungeon.hero );
	}

	/** 元素反应·金命中灵壤守卫：守卫的攻击附带「金元素直接使用」效果（下3次）。 */
	public static void metalBlessGuardsAround( int cell, int range, int bonus ){
		if (Dungeon.level == null) return;
		boolean reacted = false;
		for (int c : cellsAround( cell, range )){
			Char ch = Actor.findChar( c );
			if (ch instanceof EarthGuard && ch.isAlive()){
				MetalStrikeBuff metal = Buff.affect( ch, MetalStrikeBuff.class );
				if (metal != null && metal.target == ch){
					metal.setup( bonus, 3 );
					reacted = true;
				}
			}
		}
		//元素反应已触发：元素精灵 T4「魔法屏障」赋予可叠加护盾
		if (reacted) ElfArmorFuncs.onElementReaction( Dungeon.hero );
	}

	/** 元素增幅·土：召唤物出生自带护盾与霸体。 */
	public static void applyGuardAmp( EarthGuard guard, int shield, int turns ){
		if (guard == null) return;
		Barrier barrier = Buff.affect( guard, Barrier.class );
		barrier.setShield( shield );
		GuardSuperArmor armor = Buff.affect( guard, GuardSuperArmor.class );
		armor.setTurns( turns );
	}

	/** 元素增幅·土：召唤物霸体（只免疫控制类负面效果；由 Char.add 拦截，不免疫伤害）。 */
	public static class GuardSuperArmor extends Buff {

		{
			type = buffType.POSITIVE;
		}

		private int left = 2;

		public void setTurns( int turns ){
			left = Math.max( left, turns );
		}

		@Override
		public int icon(){ return BuffIndicator.SEAL_SHIELD; }

		@Override
		public boolean act(){
			left--;
			if (left <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String LEFT = "left";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			left = bundle.getInt( LEFT );
		}
	}

	/** 元素反应·蒸发：火焰伤害命中处于水中/霜冻/冰冻的敌人时，追加魔法伤害。 */
	public static void onFireDamageDealt( Hero hero, Char enemy, int dealt ){
		if (hero == null || enemy == null || !enemy.isAlive() || dealt <= 0) return;
		if (hero.subClass != HeroSubClass.ELEMENT_MASTER) return;

		int react = hero.pointsInTalent( Talent.EF_ELEMENT_REACT );
		if (react <= 0) return;

		boolean vaporize = (Dungeon.level != null && Dungeon.level.water[enemy.pos])
				|| enemy.buff( Frost.class ) != null
				|| enemy.buff( Chill.class ) != null;
		if (!vaporize) return;

		int dmg = react >= 3 ? Random.IntRange( 9, 22 )
				: react == 2 ? Random.IntRange( 8, 15 )
				: Random.IntRange( 6, 8 );
		dealFireDamage( enemy, dmg, hero );

		if (enemy.sprite != null){
			enemy.sprite.showStatus( CharSprite.WARNING, Messages.get( ElementalStoneFuncs.class, "vaporize" ) );
		}
		GLog.p( Messages.get( ElementalStoneFuncs.class, "vaporize" ) );

		//元素反应已触发：元素精灵 T4「魔法屏障」赋予可叠加护盾
		ElfArmorFuncs.onElementReaction( hero );
	}

	/** 电元素·扔出：以闪电法杖同款规则从落点连锁（伤害/连锁/水体全伤与法杖一致；等级映射=元素之石等级）。 */
	public static void castLightning( Hero hero, int cell, int stoneLevel ){

		if (hero == null || hero.sprite == null || Dungeon.level == null) return;

		ArrayList<Char> affected = new ArrayList<>();
		ArrayList<Lightning.Arc> arcs = new ArrayList<>();

		Char first = Actor.findChar( cell );
		if (first != null && first.sprite != null){
			affected.add( first );
			arcs.add( new Lightning.Arc( hero.sprite.center(), first.sprite.center() ) );
			collectArc( first, affected, arcs );
		} else {
			arcs.add( new Lightning.Arc( hero.sprite.center(), DungeonTilemap.raisedTileCenterToWorld( cell ) ) );
			CellEmitter.center( cell ).burst( SparkParticle.FACTORY, 3 );
		}

		if (ElfSuccubusFx.enabled(hero)) {
			for (Lightning.Arc arc : arcs) arc.tint(0x77FFFC);
		}
		hero.sprite.parent.addToFront( new Lightning( arcs, null ) );
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );

		//连锁越多单体伤害越低；目标在水体中则全额（与闪电法杖一致）
		float multiplier = 0.4f + (0.6f / Math.max( 1, affected.size() ));
		if (Dungeon.level.water[cell]) multiplier = 1f;

		boolean more3 = hero.pointsInTalent( Talent.EF_MORE_ELEMENTS ) >= 3;
		int min = 5 + stoneLevel, max = 10 + 5 * stoneLevel;

		for (Char ch : affected){
			if (ch.sprite != null){
				ch.sprite.centerEmitter().burst( SparkParticle.FACTORY, 3 );
				ch.sprite.flash();
			}
			int dmg = Random.NormalIntRange( min, max );
			if (more3) dmg = Math.round( dmg * 1.5f );
			if (ch == hero){
				if (ch.isAlive()) ch.damage( Math.round( dmg * multiplier * 0.5f ), stoneSource( hero ) );
			} else {
				ch.damage( Math.round( dmg * multiplier ), stoneSource( hero ) );
			}
		}
	}

	/** 连锁收集（与闪电法杖 arc 一致；本元素无"闪电充能"加成）。 */
	private static void collectArc( Char from, ArrayList<Char> affected, ArrayList<Lightning.Arc> arcs ){
		int dist = Dungeon.level.water[from.pos] ? 2 : 1;
		PathFinder.buildDistanceMap( from.pos, BArray.not( Dungeon.level.solid, null ), dist );

		ArrayList<Char> hit = new ArrayList<>();
		for (int i = 0; i < PathFinder.distance.length; i++){
			if (PathFinder.distance[i] < Integer.MAX_VALUE){
				Char n = Actor.findChar( i );
				if (n == Dungeon.hero && PathFinder.distance[i] > 1) continue; //英雄只被相邻电弧击中
				else if (n != null && !affected.contains( n )) hit.add( n );
			}
		}
		affected.addAll( hit );
		for (Char c : hit){
			if (c.sprite != null){
				arcs.add( new Lightning.Arc( from.sprite.center(), c.sprite.center() ) );
			}
			collectArc( c, affected, arcs );
		}
	}

	/** 暗元素·扔出：以棱光法杖同款规则发射激光（伤害/致盲/对恶魔亡灵加伤/照明探图一致；等级映射=元素之石等级）。 */
	public static void castPrismatic( Hero hero, int cell, int stoneLevel ){

		if (hero == null || hero.sprite == null || Dungeon.level == null) return;

		Ballistica beam = new Ballistica( hero.pos, cell, Ballistica.WONT_STOP );

		//光束表现
		Beam.LightRay ray = new Beam.LightRay( hero.sprite.center(), DungeonTilemap.raisedTileCenterToWorld( cell ) );
		if (ElfSuccubusFx.enabled(hero)) ray.tint(0xAC66ED, .78f);
		hero.sprite.parent.add( ray );
		Sample.INSTANCE.play( Assets.Sounds.RAY );

		//照明（与棱光法杖一致）
		if (Dungeon.level.viewDistance < 6){
			if (Dungeon.isChallenged( Challenges.DARKNESS )){
				Buff.prolong( hero, Light.class, 2f + stoneLevel );
			} else {
				Buff.prolong( hero, Light.class, 10f + stoneLevel * 5 );
			}
		}

		//沿途照亮与揭露秘门（与棱光法杖一致）
		boolean noticed = false;
		for (int c : beam.subPath( 0, beam.dist )){
			if (!Dungeon.level.insideMap( c )) continue;
			for (int n : PathFinder.NEIGHBOURS9){
				int nc = c + n;
				if (nc < 0 || nc >= Dungeon.level.length()) continue;
				if (Dungeon.level.discoverable[nc]) Dungeon.level.mapped[nc] = true;
				int terr = Dungeon.level.map[nc];
				if ((Terrain.flags[terr] & Terrain.SECRET) != 0){
					Dungeon.level.discover( nc );
					GameScene.discoverTile( nc, terr );
					ScrollOfMagicMapping.discover( nc );
					noticed = true;
				}
			}
			CellEmitter.center( c ).burst( RainbowParticle.BURST, Random.IntRange( 1, 2 ) );
		}
		if (noticed) Sample.INSTANCE.play( Assets.Sounds.SECRET );
		GameScene.updateFog();

		//激光命中目标格单位
		Char ch = Actor.findChar( cell );
		if (ch != null && ch != hero){

			boolean more3 = hero.pointsInTalent( Talent.EF_MORE_ELEMENTS ) >= 3;
			int dmg = Random.NormalIntRange( 1 + stoneLevel, 5 + 3 * stoneLevel );
			if (more3) dmg = Math.round( dmg * 1.5f );

			//三成概率致盲（与棱光法杖一致）
			if (Random.Int( 5 + stoneLevel ) >= 3){
				Buff.prolong( ch, Blindness.class, 2f + stoneLevel * 0.333f );
				if (ch.sprite != null) ch.sprite.emitter().burst( Speck.factory( Speck.LIGHT ), 6 );
			}

			if (ch.properties().contains( Char.Property.DEMONIC ) || ch.properties().contains( Char.Property.UNDEAD )){
				if (ch.sprite != null) ch.sprite.emitter().start( ShadowParticle.UP, 0.05f, 10 + stoneLevel );
				Sample.INSTANCE.play( Assets.Sounds.BURNING );
				ch.damage( Math.round( dmg * 1.333f ), stoneSource( hero ) );
			} else {
				if (ch.sprite != null) ch.sprite.centerEmitter().burst( RainbowParticle.BURST, 10 + stoneLevel );
				ch.damage( dmg, stoneSource( hero ) );
			}
		}
	}

	// ==================================================================
	// 元素之石效果复用（元素之石本体 / 装甲主动技·混沌爆发共用）
	// ==================================================================

	/**
	 * 结算某个元素的「立即使用（释放法术）」效果。
	 * 不含充能/经验/自适应魔法石——由调用方（元素之石本体或混沌爆发）负责。
	 */
	public static void applyReleaseEffect( Hero hero, ElementalStone stone, ElementalStone.Element element ) {

		if (hero == null || stone == null || element == null) return;

		switch (element) {
			case WOOD: {
				int armor = stone.woodArmor();
				int turns = 3 + 2 * plantsInRange( hero.pos, 2 );
				NatureBarkBuff bark = Buff.affect( hero, NatureBarkBuff.class );
				if (bark != null && bark.target == hero) {
					bark.setBark( armor, turns );
				}
				break;
			}
			case METAL: {
				MetalStrikeBuff metal = Buff.affect( hero, MetalStrikeBuff.class );
				if (metal != null && metal.target == hero) {
					metal.setup( stone.metalBonus(), 3 );
				}
				break;
			}
			case FIRE: {
				StoneFireImbueBuff fire = Buff.affect( hero, StoneFireImbueBuff.class );
				if (fire != null && fire.target == hero) {
					fire.setup( stone.fireBonusMin(), stone.fireBonusMax(), stone.fireBurnTurns(), 3 );
				}
				break;
			}
			case WATER: {
				//扑灭自身灼烧效果和1范围的火焰，击退1范围的敌人1格
				Burning burning = hero.buff( Burning.class );
				if (burning != null) burning.detach();

				douseFireAround( hero.pos, 1 );

				for (int i : PathFinder.NEIGHBOURS8) {
					Char ch = enemyAt( hero.pos + i );
					if (ch != null) {
						knockBackAwayFrom( ch, hero.pos );
					}
				}
				break;
			}
			case EARTH: {
				//土·直接使用（2026-10-17 改）：自身获得「地缚根」护甲，等级 = (楼层+5)/2，**移动后立即失效**
				//（描述只显示该实际数值，不显示公式；见 ElementalStone.elementDesc 的 earth_release）
				int armor = stone.earthBarkskinArmor();
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthBarkskinBuff.grant( hero, armor );
				GLog.p( "地缚根：获得 0~" + armor + " 点护甲（移动后失效）" );
				break;
			}
			case ELECTRIC: {
				//电·直接使用：20回合内攻击命中附带 2~4 点魔法伤害
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElectricImbueBuff.class, 20f );
				GLog.p( Messages.get( ElementalStone.class, "electric_on" ) );
				break;
			}
			case DARK: {
				//暗·直接使用：黑暗之盾抵挡 2 次远程/陷阱伤害（复用亡灵法师黑暗之盾）
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff dshield =
						Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff.class );
				if (dshield != null && dshield.target == hero) {
					dshield.armTemp( 2 );
				}
				GLog.p( Messages.get( ElementalStone.class, "dark_shield_on" ) );
				break;
			}
		}
	}

	/**
	 * 结算某个元素的「扔出」效果（元素之石本体与混沌爆发共用）。
	 *
	 * @param ampReady 调用前石头是否处于「元素增幅·首次扔出」待发（电/暗不支持增幅，不消耗待发）
	 * @return 本次是否实际应用了元素增幅（调用方据此决定是否消耗待发）
	 */
	public static boolean applyThrowEffect( Hero hero, ElementalStone stone, ElementalStone.Element element, int cell, boolean ampReady ) {

		if (hero == null || stone == null || element == null) return false;
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;

		//元素专精·元素增幅：切换后首次扔出增幅（档位 0=本体 / 1~3=元素强化）
		//电/暗无元素增幅内容：不消耗增幅待发（留给下一个基础元素的首次扔出）
		int ampTier = elementAmpTier( hero );
		boolean amped = ampReady && ampTier >= 0
				&& element != ElementalStone.Element.ELECTRIC && element != ElementalStone.Element.DARK;
		int reactTier = elementReactTier( hero );

		switch (element) {
			case WOOD: {
				//留地光环：落点保留 N 回合持续释放树肤；第1回合 3x3，第2回合起 5x5
				int armor = stone.woodThrowArmor();
				float turns = 10 + 2 * plantsInRange( cell, 2 );

				//落地立即生效（3x3）+ 粒子提示（不画硬边框）
				refreshWoodBarkAround( cell, 1, armor, turns );
				for (int c : cellsAround( cell, 1 )) {
					if (Dungeon.level.heroFOV[c]) {
						CellEmitter.get( c ).burst( LeafParticle.LEVEL_SPECIFIC, 3 );
					}
				}

				//元素之石留在原地持续释放（同一英雄同时只保留一个光环；效果不叠加）
				ElementalStoneAura aura = Buff.affect( hero, ElementalStoneAura.class );
				if (aura != null && aura.target == hero) {
					aura.setup( cell, armor, turns );
				}

				//R8：按木光环当前半径召唤 1 只触手，并把半径内全部「植物」转化为触手
				//（在元素增幅生成新植物之前结算，只转化扔出时已存在的植物）
				summonTendrilsOnThrow( hero, cell, aura != null ? aura.radius() : 1 );

				//元素增幅/元素强化：落地生成 1~2 / 1~3 / 1~4 / 1~5 个植物
				if (amped) {
					int cnt = ampTier >= 3 ? Random.IntRange( 1, 5 )
							: ampTier == 2 ? Random.IntRange( 1, 4 )
							: ampTier == 1 ? Random.IntRange( 1, 3 )
							: Random.IntRange( 1, 2 );
					growPlantsAround( cell, 1, cnt );
				}
				GLog.p( Messages.get( ElementalStone.class, "wood_rooted" ) );
				break;
			}
			case METAL: {
				//先收集1环形范围内的空格（可通行、无单位、无物品堆），总金币在这些空格上分摊
				ArrayList<Integer> goldCells = new ArrayList<>();
				for (int i : PathFinder.NEIGHBOURS8) {
					int c = cell + i;
					if (c < 0 || c >= Dungeon.level.length()) continue;
					if (!Dungeon.level.passable[c]) continue;
					if (Actor.findChar( c ) != null) continue;
					if (Dungeon.level.heaps.get( c ) != null) continue;
					goldCells.add( c );
				}
				//总金币=20+玩家等级×8+石头等级×10；按空格数均分，余数依次补 1，保证落地总额精确
				if (!goldCells.isEmpty()) {
					int total = stone.metalGold();
					int base = total / goldCells.size();
					int extra = total % goldCells.size();
					for (int idx = 0; idx < goldCells.size(); idx++) {
						int amount = base + (idx < extra ? 1 : 0);
						int c = goldCells.get( idx );
						Dungeon.level.drop( new Gold( amount ), c ).sprite.drop( c );
						ElfSuccubusFx.coin(hero, cell, c);
					}
				}

				//元素增幅/元素强化：范围内敌人受到 8~12 / 9~15 / 10~20 / 10~30 真实伤害
				if (amped) {
					int mn = ampTier >= 2 ? 10 : ampTier == 1 ? 9 : 8;
					int mx = ampTier >= 3 ? 30 : ampTier == 2 ? 20 : ampTier == 1 ? 15 : 12;
					trueDamageAround( cell, 1, mn, mx );
				}

				//元素反应·金伐木：摧毁范围内草/植物，并对范围内敌人追加物理伤害
				if (reactTier >= 1) {
					int mn = reactTier >= 3 ? 11 : reactTier == 2 ? 9 : 7;
					int mx = reactTier >= 3 ? 25 : reactTier == 2 ? 18 : 10;
					lumberjackAround( hero, cell, 1, mn, mx );
					//元素反应·金命中灵壤守卫：守卫的攻击附带「金元素直接使用」效果
					metalBlessGuardsAround( cell, 1, stone.metalBonus() );
				}
				break;
			}
			case FIRE: {
				int rolled = fireThrowDamage( stone.fireThrowMin(), stone.fireThrowMax() );
				Char enemy = enemyAt( cell );
				if (enemy != null) {
					int hpBefore = enemy.HP;
					dealFireDamage( enemy, rolled, hero );
					//元素反应·蒸发：命中处于水中/霜冻/冰冻的敌人时追加火焰伤害
					onFireDamageDealt( hero, enemy, Math.max( 0, hpBefore - enemy.HP ) );
				}

				//元素增幅/元素强化：命中火焰范围+1；飞行途中沿弹道生成火焰；对范围内敌人造成 30/40/50% 火焰伤害
				createFireAround( cell, amped ? 2 : 1 );
				if (amped) {
					createFireAlong( new Ballistica( hero.pos, cell, Ballistica.MAGIC_BOLT ) );
					if (ampTier >= 1) {
						int pct = ampTier >= 3 ? 50 : ampTier == 2 ? 40 : 30;
						for (Char c : enemiesAround( cell, 2 )) {
							if (c == enemy || !c.isAlive()) continue;
							dealFireDamage( c, Math.round( rolled * pct / 100f ), hero );
						}
					}
				}
				break;
			}
			case WATER: {
				Char enemy = enemyAt( cell );
				if (enemy != null) {
					knockBackAwayFrom( enemy, hero.pos );
				}
				createWaterAround( cell, 1 );

				//元素增幅/元素强化：范围内敌人冰冻 1/1/2/2 回合
				if (amped) {
					freezeAround( cell, 1, ampTier >= 2 ? 2f : 1f );
				}
				//元素反应·水命中灵壤守卫：恢复 20/40/60 点血量
				if (reactTier >= 1) {
					healGuardsAround( cell, 1, reactTier );
				}
				break;
			}
			case EARTH: {
				Char enemy = enemyAt( cell );
				if (enemy != null) {
					//物理伤害（英雄源，非魔法口径）；初始命中伤害 2~5
					enemy.damageFromPhysicalAttack( Random.NormalIntRange( 2, 5 ), hero );
				}
				int spot = findEmptyCellNear( cell );
				if (spot != -1) {
					EarthGuard guard = EarthGuard.spawnAt( hero, spot );
					//元素增幅/元素强化：召唤物出生自带 12/18/25/30 护盾与 2/3/4/5 回合霸体
					if (amped) {
						int shield = ampTier >= 3 ? 30 : ampTier == 2 ? 25 : ampTier == 1 ? 18 : 12;
						int armorTurns = ampTier >= 3 ? 5 : ampTier == 2 ? 4 : ampTier == 1 ? 3 : 2;
						applyGuardAmp( guard, shield, armorTurns );
					}
					GLog.p( Messages.get( ElementalStone.class, "guard_summoned" ) );
				}
				//2026-10-17 用户设定：土元素「扔出」的代价——**下次充能时间延长 50 回合**
				stone.delayNextCharge( hero, ElementalStone.EARTH_THROW_CHARGE_PENALTY );
				GLog.i( "土元素：下次充能时间延长 " + ElementalStone.EARTH_THROW_CHARGE_PENALTY + " 回合" );
				break;
			}
			case ELECTRIC: {
				//电·扔出：与闪电法杖同款连锁闪电（等级映射=元素之石等级）
				castLightning( hero, cell, stone.level() );
				break;
			}
			case DARK: {
				//暗·扔出：与棱光法杖同款激光
				castPrismatic( hero, cell, stone.level() );
				break;
			}
		}

		return amped;
	}

	// ==================================================================
	// 武器「元素附电」：带「电击附魔」的近战武器为元素之石附电（切换为电元素）
	// ==================================================================

	/** 武器动作：元素附电（由 MeleeWeapon.actions()/execute() 挂钩；显示前提见 canAttachElectric）。 */
	public static final String AC_ELEM_ATTACH = "ELEM_ATTACH";

	/**
	 * 是否可由该武器执行「元素附电」（决定按钮是否出现）：
	 * ① 元素之石随身携带（装备位/主背包/收纳袋）；
	 * ② 已点「更多元素」天赋（+1 即解锁电元素）；
	 * ③ 武器自身附魔为电击附魔（Shocking）。
	 * 附加与元素之石自身按钮一致的门槛：石头未被诅咒、英雄未处于魔法免疫。
	 */
	public static boolean canAttachElectric( Hero hero, Weapon weapon ) {
		if (hero == null || weapon == null) return false;
		if (!(weapon.enchantment instanceof Shocking)) return false;
		if (hero.pointsInTalent( Talent.EF_MORE_ELEMENTS ) < 1) return false;
		if (hero.buff( MagicImmune.class ) != null) return false;
		ElementalStone stone = stoneOf( hero );
		return stone != null && !stone.cursed;
	}

	/** 随身携带的元素之石（装备位/主背包/收纳袋；受「丢失背包」状态约束，与石头自身按钮口径一致）。 */
	private static ElementalStone stoneOf( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;

		//装备位 + 主背包
		ElementalStone stone = hero.belongings.getItem( ElementalStone.class );
		if (stone != null) return stone;

		//收纳袋内部兜底（当前版本收纳袋不接纳神器，仅为"任意位置"口径保留）
		if (hero.belongings.lostInventory()) return null;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (it instanceof ElementalStone) return (ElementalStone) it;
			}
		}
		return null;
	}

	/**
	 * 执行武器动作「元素附电」：元素之石切换为电元素。
	 * 口径与「元素切换」一致：ampReady 置位（元素增幅·首次扔出待发）、消耗 1 回合；
	 * 无其它消耗（不扣石头充能、不掉武器耐久/附魔）。
	 *
	 * @return true 表示已受理该动作（调用方应直接 return，不再走其它分支）
	 */
	public static boolean handleAttachElectric( Hero hero, Weapon weapon, String action ) {
		if (!AC_ELEM_ATTACH.equals( action )) return false;
		if (hero == null || weapon == null) return true;

		if (!canAttachElectric( hero, weapon )) {
			//防呆分支：按钮理论上不会出现（石头离身/被诅咒、天赋不足、附魔变化）
			GLog.w( Messages.get( ElementalStone.class, "elec_attach_fail" ) );
			return true;
		}

		ElementalStone stone = stoneOf( hero );
		stone.element = ElementalStone.Element.ELECTRIC;
		ElfSuccubusFx.switched(hero, stone.element, -1);
		stone.ampReady = true; //与「元素切换」一致：切换后首次扔出增幅待发
		Item.updateQuickslot();

		//表现：电流火花 + 电气音效（纯表现，不影响结算）
		if (hero.sprite != null) {
			hero.sprite.operate( hero.pos );
			hero.sprite.centerEmitter().burst( SparkParticle.FACTORY, 12 );
		}
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );

		GLog.p( Messages.get( ElementalStone.class, "elec_attach_on", stone.elementName() ) );
		hero.spendAndNext( Actor.TICK );
		return true;
	}
}
