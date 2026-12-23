/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 飓风（飓风法杖召唤物）：
 * - 由魔法飞弹落点生成，沿施法者→落点的主轴方向移动，每 0.5 回合移动 1 格（移速 2）
 * - 每 0.5 回合吸取 3×3 内的地面物品/气体、踩平真草丛、摧毁普通木门（非钥匙房），并携带 3×3 内的非 BOSS 单位
 * - 墙体/钥匙门/密门/水晶门一律不破坏（只穿透移动，不改地形）
 * - 每 1 回合结算一次吸取到的气体效果；毒气按法杖等级结算 N 次即时伤害
 * - 每移动 4 格体积 +10%；出界后永久原地旋转
 * - 存续 10 回合后落地：物品落在脚下，携带单位放到周围空格
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HurricanePinned;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.HurricaneWand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HurricaneSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class Hurricane extends Mob {

	/** 存续回合（每 0.5 回合移动 1 格）。 */
	public static final float DURATION = 10f;

	/** 剩余存续回合。 */
	public float life = DURATION;

	/** 主移动方向（-1/0/1，两者只能有一个非 0）。 */
	private int dirX = 0;
	private int dirY = 0;

	/** 已移动格数（每 4 格体积 +10%）。 */
	private int steps = 0;

	/** 撞墙标记：永久生效，原地旋转。 */
	private boolean blocked = false;

	/** 生成时的英雄位置（存档用，便于统计/调试）。 */
	private int originCell = -1;

	/** 吸取到的气体类型键（null=无）。 */
	private String gasType = null;
	/** 该类型累计吸取体积（用于决定主导气体）。 */
	private int gasVolume = 0;
	/** 毒气结算次数（生成时按法杖等级快照）。 */
	private int gasHits = 2;

	/** 距下次气体结算的累计回合（每 1 回合结算 1 次）。 */
	private float gasTimer = 0f;

	/** 携带的物品。 */
	private ArrayList<Item> carried = new ArrayList<>();
	/** 运行时携带单位（存档只存 id）。 */
	private ArrayList<Char> captured = new ArrayList<>();
	/** 存档用 id 列表。 */
	private int[] capturedIds = new int[0];

	/** 气体类型键（与 Bundle 持久化口径一致）。 */
	private static final String GAS_TOXIC      = "toxic";
	private static final String GAS_CORROSIVE   = "corrosive";
	private static final String GAS_CONFUSION  = "confusion";
	private static final String GAS_PARALYTIC  = "paralytic";
	private static final String GAS_BLIZZARD   = "blizzard";
	private static final String GAS_STENCH     = "stench";

	{
		spriteClass = HurricaneSprite.class;

		alignment = Alignment.NEUTRAL;
		state = WANDERING;

		EXP = 0;
		maxLvl = 0;
		HP = HT = 1;
		defenseSkill = 0;

		baseSpeed = 2f;

		//飓风为飞行单位：移动时跳过水/草丛/深渊/陷阱等地形结算，避免进入深渊坠落或踩爆陷阱
		flying = true;

		properties.add( Property.NO_COLLISION );
		properties.add( Property.UNSELECTABLE );
	}

	//==================== 免疫 ====================

	/**
	 * 飓风是自然现象：不吃任何伤害，也不吃任何负面状态。
	 * ★ 必须免疫：HP 只有 1，而气体 Blob 的 act 排在怪物之前，会先把站在毒气里的飓风打死
	 *   → 表现就是「刚放出来就没了、不吸气体、不变形态、不伤害里面的单位」。
	 * ★ 同理必须免疫麻痹/冰冻等 Buff，否则被麻痹的那几回合会跳过 3×3 吸取。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		//no-op
	}

	@Override
	public boolean isImmune( Class effect ) {
		return true;
	}

	//==================== 生成 ====================

	public static Hurricane spawn( int cell, int dirX, int dirY, int wandLevel, int originCell ) {
		Hurricane h = new Hurricane();
		h.pos = cell;
		h.dirX = dirX;
		h.dirY = dirY;
		h.originCell = originCell;
		h.gasHits = HurricaneWand.gasHits( wandLevel );

		GameScene.add( h );
		if ( h.sprite != null ) h.sprite.place( cell );

		//注意：这里由魔法飞弹落地的回调（渲染线程）调用，绝不能在此改写世界
		//（3×3 吸取会改地形/掉物/移动英雄/刷雾）。吸取与拖拽统一放到首次 act()（演员线程）执行。
		return h;
	}

	//==================== 主行为 ====================

	@Override
	protected boolean act() {

		int oldPos = pos;

		//视野/吸取/拖拽/气体结算包一层异常保护：任何单次结算异常都不允许让本 actor
		//"不推进时间却被反复选中"（引擎自旋/停摆 → 右上角转圈、英雄永远拿不到回合）。
		try {
			if ( fieldOfView == null || fieldOfView.length != Dungeon.level.length() ) {
				fieldOfView = new boolean[Dungeon.level.length()];
			}
			Dungeon.level.updateFieldOfView( this, fieldOfView );

			if ( life <= 0f ) {
				finish();
				return true;
			}

			//被定身/冻结：本回合不移动、不吸取，仍消耗存续时间
			if ( paralysed > 0 ) {
				spend( TICK );
				life -= TICK;
				return true;
			}

			//先吸脚下 3×3（站位被推入后也能立即吸到）
			sweep3x3( pos );

			if ( !blocked ) {
				tryMove();
				if ( !blocked ) {
					captureInArea( pos );
				}
				placeCaptured( pos );
			}

			gasTimer += 0.5f;
			if ( gasTimer >= 1f ) {
				gasTimer -= 1f;
				applyGas();
			}
		} catch ( Exception e ) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( e );
		}

		//无论如何都要推进时间（见上）
		life -= 0.5f;
		spend( 0.5f );

		if ( pos != oldPos ) {
			return moveSprite( oldPos, pos );
		}
		return true;
	}

	/**
	 * 前进一格：只受地图边界限制，可穿透墙体/门/深渊等地形（本方法自身不改地形）。
	 * 越界（含横向走到行末回绕）视为到边，原地旋转直至消散。
	 */
	private void tryMove() {
		if ( dirX == 0 && dirY == 0 ) {
			onBlocked();
			return;
		}
		int w = Dungeon.level.width();
		int cx = pos % w;
		int cy = pos / w;
		int nx = cx + dirX;
		int ny = cy + dirY;

		//必须按坐标判边界，不能只用 insideMap（否则横向移动会绕到下一行）
		if ( nx < 0 || nx >= w || ny < 0 || ny >= Dungeon.level.height() ) {
			onBlocked();
			return;
		}

		int next = nx + ny * w;

		//进入墙/深渊等不可通行格：无法继续拖拽，先释放携带单位（避免被强行传送穿墙）
		if ( ( !Dungeon.level.passable[next] || Dungeon.level.solid[next] )
				&& !captured.isEmpty() ) {
			releaseCaptured();
			captured.clear();
		}

		//直接改坐标而不走 Char.move：绕开 occupyCell 的地形结算（深渊坠落/踩爆陷阱/开门等）
		pos = next;
		steps++;

		if ( sprite != null ) {
			sprite.visible = Dungeon.level.heroFOV[next];
		}

		if ( sprite instanceof HurricaneSprite ) {
			((HurricaneSprite) sprite).setVolumeScale( 1f + 0.1f * (steps / 4) );
		}

		sweep3x3( next );
	}

	private void onBlocked() {
		blocked = true;
		//到达地图边界：携带单位全部落地（含英雄解除锁定）
		releaseCaptured();
		captured.clear();
	}

	//==================== 3×3 吸取 ====================

	private void sweep3x3( int center ) {
		String dominantBefore = gasType;
		for ( int cell : cells3x3( center ) ) {
			Level level = Dungeon.level;
			int terrain = level.map[cell];

			//草丛：只对"真草丛/犁痕草"执行踩平。
			//★ 不能对任意格直接调用 HighGrass.trample：该函数对"非犁痕草"的任意地形都会
			//执行 Level.set(pos, Terrain.GRASS)，把墙、门、陷阱一并改成草地（BUG：飓风"摧毁墙壁"）；
			//而且每格每次都重掷种子/露水掉落并刷新地图与迷雾（9 格 × 每 0.5 回合 → 卡顿/卡死）。
			if ( terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS ) {
				HighGrass.trample( level, cell );
			}
			//木门：只摧毁"非钥匙房"的普通木门（Terrain.DOOR）。
			//LOCKED_DOOR（钥匙房/金库守卫房的锁门）、HERO_LKD_DR、CRYSTAL_DOOR、SECRET_DOOR 与墙体一律不动。
			else if ( terrain == Terrain.DOOR ) {
				destroyWoodenDoor( level, cell );
			}

			//地面物品：只吸普通物品堆（宝箱/商店等不吸）
			Heap heap = level.heaps.get( cell );
			if ( heap != null && heap.type == Heap.Type.HEAP && !heap.isEmpty() ) {
				carried.addAll( heap.items );
				heap.destroy();
			}

			//气体：吸走本格全部体积并记录类型
			if ( level.blobs != null ) {
				for ( Blob b : new ArrayList<>( level.blobs.values() ) ) {
					if ( b.cur == null || cell >= b.cur.length ) continue;
					int amt = b.cur[cell];
					if ( amt <= 0 ) continue;
					String key = gasKeyFor( b );
					if ( key == null ) continue;
					//Blob.clear 会同步扣减 volume，这里是安全的本格吸走
					b.clear( cell );
					if ( gasType == null || amt > gasVolume ) {
						gasType = key;
						gasVolume = Math.max( gasVolume, amt );
					}
				}
			}
		}
		//染色只跟随主导气体，避免同一 3×3 内多种气体相互覆盖导致闪烁
		if ( gasType != null && !gasType.equals( dominantBefore ) ) {
			applyGasTint( gasType );
		}
	}

	/** 摧毁普通木门：只把 Terrain.DOOR 改成空地，绝不改动墙体与各类锁门。 */
	private void destroyWoodenDoor( Level level, int cell ) {
		Level.set( cell, Terrain.EMPTY );
		GameScene.updateMap( cell );
		if ( level.heroFOV[cell] ) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER, 0.6f, 0.8f );
			CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 4 );
			Dungeon.observe();
		}
	}

	private static String gasKeyFor( Blob b ) {
		if ( b instanceof ToxicGas ) return GAS_TOXIC;			//含 BossToxicGas / FetidMistGas / FetidSprayGas
		if ( b instanceof CorrosiveGas ) return GAS_CORROSIVE;
		if ( b instanceof ConfusionGas ) return GAS_CONFUSION;
		if ( b instanceof ParalyticGas ) return GAS_PARALYTIC;
		if ( b instanceof Blizzard ) return GAS_BLIZZARD;
		if ( b instanceof StenchGas ) return GAS_STENCH;
		return null;
	}

	private void applyGasTint( String key ) {
		if ( !(sprite instanceof HurricaneSprite) ) return;
		int color;
		switch ( key ) {
			case GAS_TOXIC:     color = 0x7CFF4A; break;
			case GAS_CORROSIVE: color = 0xC9FF3A; break;
			case GAS_CONFUSION: color = 0xC07BFF; break;
			case GAS_PARALYTIC: color = 0xFFE45A; break;
			case GAS_BLIZZARD:  color = 0x9ADCFF; break;
			case GAS_STENCH:    color = 0xB9A87A; break;
			default:            return;
		}
		//形态变化必须一眼看出来：0.45 太淡，玩家会以为「没变色」
		((HurricaneSprite) sprite).setGasTint( color, 0.7f );
	}

	//==================== 携带单位 ====================

	private void captureInArea( int center ) {
		for ( int cell : cells3x3( center ) ) {
			Char ch = Actor.findChar( cell );
			if ( ch == null || !canCapture( ch ) ) continue;
			if ( !captured.contains( ch ) ) {
				captured.add( ch );
				//卷住的那一刻就定身：即使这一回合排不到落点，也不会自己走开
				Buff.prolong( ch, HurricanePinned.class, 1f );
			}
		}
	}

	private boolean canCapture( Char ch ) {
		if ( ch == this || !ch.isAlive() ) return false;
		if ( ch instanceof Hurricane ) return false;
		//只卷敌人与英雄（含宠物/召唤物等敌对阵营）
		if ( ch != Dungeon.hero && ch.alignment != Alignment.ENEMY ) return false;
		if ( Char.hasProp( ch, Property.BOSS ) || Char.hasProp( ch, Property.MINIBOSS ) ) return false;
		if ( Char.hasProp( ch, Property.IMMOVABLE ) || Char.hasProp( ch, Property.STATIC ) ) return false;
		if ( ch instanceof IceBlock ) return false;
		return true;
	}

	private void placeCaptured( int center ) {
		if ( captured.isEmpty() ) return;

		ArrayList<Integer> candidates = new ArrayList<>();
		//英雄优先放到前进方向的前方格
		if ( dirX != 0 || dirY != 0 ) {
			candidates.add( center + dirY * Dungeon.level.width() + dirX );
		}
		for ( int c : cells3x3( center ) ) {
			if ( c != center ) candidates.add( c );
		}

		boolean[] used = new boolean[Dungeon.level.length()];
		for ( Char ch : new ArrayList<>( captured ) ) {
			if ( !ch.isAlive() || !Actor.chars().contains( ch ) ) {
				captured.remove( ch );
				continue;
			}
			int dest = -1;
			for ( int c : candidates ) {
				if ( c < 0 || c >= used.length || used[c] ) continue;
				if ( !Dungeon.level.insideMap( c ) ) continue;
				if ( !Dungeon.level.passable[c] || Dungeon.level.solid[c] ) continue;
				if ( Dungeon.level.map[c] == Terrain.CHASM ) continue;
				Char other = Actor.findChar( c );
				if ( other != null && other != ch ) continue;
				dest = c;
				break;
			}
			if ( dest == -1 ) continue;
			used[dest] = true;

			placeChar( ch, dest );
			//所有被卷单位都锁定移动（不只是英雄）：否则敌人会在两次拖拽之间自行走开
			Buff.prolong( ch, HurricanePinned.class, 1f );
		}
	}

	private void releaseCaptured() {
		boolean[] used = new boolean[Dungeon.level.length()];
		for ( Char ch : new ArrayList<>( captured ) ) {
			if ( ch == null || !ch.isAlive() ) continue;

			//解除所有被卷单位的定身（英雄与敌人一致）
			HurricanePinned pinned = ch.buff( HurricanePinned.class );
			if ( pinned != null ) pinned.detach();

			//放到最近的空格，无空格则原地
			for ( int offset : PathFinder.NEIGHBOURS8 ) {
				int c = ch.pos + offset;
				if ( c < 0 || c >= used.length || used[c] ) continue;
				if ( !Dungeon.level.insideMap( c ) ) continue;
				if ( !Dungeon.level.passable[c] || Dungeon.level.solid[c] ) continue;
				if ( Dungeon.level.map[c] == Terrain.CHASM ) continue;
				if ( Actor.findChar( c ) != null ) continue;
				used[c] = true;
				placeChar( ch, c );
				break;
			}
		}
	}

	/** 静默换位（不触发传送音效/大地苏醒），英雄额外刷新视野。 */
	private void placeChar( Char ch, int cell ) {
		if ( ch.pos == cell ) return;
		if ( ch.sprite != null ) ch.sprite.interruptMotion();
		ch.move( cell, false );
		if ( ch.sprite != null && ch.pos == cell ) {
			ch.sprite.interruptMotion();
			ch.sprite.place( cell );
		}
		if ( ch == Dungeon.hero ) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else if ( ch.sprite != null ) {
			ch.sprite.visible = Dungeon.level.heroFOV[cell];
		}
	}

	//==================== 气体结算 ====================

	private void applyGas() {
		if ( gasType == null ) return;

		for ( int cell : cells3x3( pos ) ) {
			Char ch = Actor.findChar( cell );
			if ( ch == null || ch == this || !ch.isAlive() ) continue;
			if ( ch instanceof Hurricane ) continue;

			switch ( gasType ) {
				case GAS_TOXIC:
					for ( int i = 0; i < gasHits; i++ ) {
						ch.damage( 1 + Dungeon.scalingDepth() / 5, this );
					}
					break;
				case GAS_CORROSIVE:
					//原生腐蚀毒气会带 strength（1~8）；吸走时按标准药水口径 2+层数/5 结算，避免 0 伤害
					Buff.affect( ch, Corrosion.class ).set( 2f, 2 + Dungeon.scalingDepth() / 5, this.getClass() );
					break;
				case GAS_CONFUSION:
					Buff.prolong( ch, Vertigo.class, 2f );
					break;
				case GAS_PARALYTIC:
					Buff.prolong( ch, Paralysis.class, 1f );
					break;
				case GAS_BLIZZARD:
					Buff.affect( ch, Chill.class, 3f );
					break;
				case GAS_STENCH:
					Buff.prolong( ch, Paralysis.class, Paralysis.DURATION / 5f );
					break;
				default:
					break;
			}
		}
	}

	//==================== 结束 ====================

	private void finish() {
		releaseCaptured();
		captured.clear();

		for ( Item item : new ArrayList<>( carried ) ) {
			Heap heap = Dungeon.level.drop( item, pos );
			if ( heap != null && heap.sprite != null ) heap.sprite.drop();
		}
		carried.clear();

		if ( sprite != null && sprite.parent != null ) {
			sprite.emitter().burst( Speck.factory( Speck.STORM ), 6 );
		}

		die( null );
	}

	@Override
	public void die( Object cause ) {
		//兜底：任何死亡路径都释放携带单位与物品
		if ( !captured.isEmpty() ) {
			releaseCaptured();
			captured.clear();
		}
		if ( !carried.isEmpty() ) {
			for ( Item item : new ArrayList<>( carried ) ) {
				Dungeon.level.drop( item, pos );
			}
			carried.clear();
		}
		super.die( cause );
	}

	@Override
	public void rollToDropLoot() {
		//召唤物不掉落
	}

	@Override
	public String name() {
		return "飓风";
	}

	@Override
	public String toString() {
		return name();
	}

	//==================== 工具 ====================

	private ArrayList<Integer> cells3x3( int center ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int cx = center % w;
		int cy = center / w;
		for ( int dy = -1; dy <= 1; dy++ ) {
			for ( int dx = -1; dx <= 1; dx++ ) {
				int x = cx + dx;
				int y = cy + dy;
				if ( x < 0 || y < 0 || x >= w || y >= Dungeon.level.height() ) continue;
				cells.add( y * w + x );
			}
		}
		return cells;
	}

	//==================== 序列化 ====================

	private static final String LIFE         = "life";
	private static final String DIR_X        = "dirX";
	private static final String DIR_Y        = "dirY";
	private static final String STEPS        = "steps";
	private static final String BLOCKED      = "blocked";
	private static final String ORIGIN       = "originCell";
	private static final String GAS_TYPE     = "gasType";
	private static final String GAS_VOLUME   = "gasVolume";
	private static final String GAS_HITS     = "gasHits";
	private static final String GAS_TIMER    = "gasTimer";
	private static final String CARRIED      = "carried";
	private static final String CAPTURED     = "capturedIds";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );

		int[] ids = new int[captured.size()];
		for ( int i = 0; i < ids.length; i++ ) ids[i] = captured.get( i ).id();
		capturedIds = ids;

		bundle.put( LIFE, life );
		bundle.put( DIR_X, dirX );
		bundle.put( DIR_Y, dirY );
		bundle.put( STEPS, steps );
		bundle.put( BLOCKED, blocked );
		bundle.put( ORIGIN, originCell );
		bundle.put( GAS_TYPE, gasType == null ? "" : gasType );
		bundle.put( GAS_VOLUME, gasVolume );
		bundle.put( GAS_HITS, gasHits );
		bundle.put( GAS_TIMER, gasTimer );
		bundle.put( CARRIED, carried );
		bundle.put( CAPTURED, ids );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );

		life = bundle.getFloat( LIFE );
		dirX = bundle.getInt( DIR_X );
		dirY = bundle.getInt( DIR_Y );
		steps = bundle.getInt( STEPS );
		blocked = bundle.getBoolean( BLOCKED );
		originCell = bundle.getInt( ORIGIN );
		gasType = bundle.getString( GAS_TYPE );
		if ( gasType.isEmpty() ) gasType = null;
		gasVolume = bundle.getInt( GAS_VOLUME );
		gasHits = bundle.getInt( GAS_HITS );
		gasTimer = bundle.getFloat( GAS_TIMER );

		carried = new ArrayList<>();
		for ( com.watabou.utils.Bundlable b : bundle.getCollection( CARRIED ) ) {
			if ( b instanceof Item ) carried.add( (Item) b );
		}

		capturedIds = bundle.getIntArray( CAPTURED );
		captured = new ArrayList<>();
		for ( int id : capturedIds ) {
			for ( Char ch : Actor.chars() ) {
				if ( ch.id() == id && ch.isAlive() ) {
					captured.add( ch );
					//走 buff 挂载而非直接置 rooted，避免读档后永久定身（英雄与敌人一致）
					Buff.prolong( ch, HurricanePinned.class, 1f );
					break;
				}
			}
		}

		if ( sprite instanceof HurricaneSprite ) {
			((HurricaneSprite) sprite).setVolumeScale( 1f + 0.1f * (steps / 4) );
			if ( gasType != null ) applyGasTint( gasType );
		}
	}
}
