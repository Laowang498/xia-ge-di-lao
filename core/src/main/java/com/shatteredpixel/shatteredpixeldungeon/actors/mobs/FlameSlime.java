/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增中立怪物：火焰史莱姆（FlameSlime）
 * —— 看着有点小可爱的火焰史莱姆，不会主动攻击玩家，靠"跳跃"移动并误伤周围单位。
 *
 * 数值：HP70 / 攻击 15~20 / 防御 2~5 / 命中 20 / 闪避 10 / 移速 2 / EXP 0（中立怪不给经验）
 * 阵营：NEUTRAL（不主动攻击玩家；玩家可点击攻击；受击后还手转敌对）
 *
 * 特性：
 *  1) 跳跃移动（替代常规移动）：先烟雾标记目标点 3×3，下一回合抛物线跳过去；
 *     落点 3×3 造成 15~20 火焰伤害（命中判定 20）并点燃地块约 5 回合；
 *     被砸中的怪物会被吸引仇恨（aggro 本怪）。中立时目标点随机游荡；被攻击转敌后锁定玩家。
 *  2) 火焰免疫：免疫火焰伤害（火焰法杖/火元素伤害）与灼烧；火地块/火陷阱无效。
 *  3) 火焰中每回合 +2 HP；水格每回合 −5 HP；平时状态主动避开水格。
 *  4) 视野内搜寻地面上的火焰药水，跳到其所在格拾取，随后 6 回合内累计回复 50 HP。
 *  5) 被 Frost 完全冻结时 → 永久替换为原版普通史莱姆（敌对，原版数值/外观/行为），不可恢复。
 *  6) 掉落：本局首只击杀 50% 掉火焰药水，其后所有击杀 20%。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FlameSlimeSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class FlameSlime extends Mob {

	/** 药水治疗的回合数 / 总回复量 */
	private static final int POTION_HEAL_TURNS = 6;
	private static final int POTION_HEAL_TOTAL = 50;
	/** 点燃地块的火量（约等于持续回合数） */
	private static final int FIRE_VOLUME = 4;
	/** 跳跃选点的距离区间（格） */
	private static final int LEAP_MIN_DIST = 2;
	private static final int LEAP_MAX_DIST = 6;

	{
		spriteClass = FlameSlimeSprite.class;

		HP = HT = 70;
		defenseSkill = 10;

		EXP = 0;
		maxLvl = 24;
		baseSpeed = 0.5f;

		//掉落完全由 rollToDropLoot() 自管（不走默认单件 loot 通道）
		loot = null;
		lootChance = 0f;

		alignment = Alignment.NEUTRAL;
		state = WANDERING;

		immunities.add( Fire.class );     //免疫火地块 / 火陷阱
		immunities.add( Burning.class );  //免疫灼烧
	}

	/** 跳跃目标点（标记后下一回合跳过去）；-1 = 无标记 */
	private int leapTarget = -1;
	/** 药水回血：剩余回合 / 剩余点数 */
	private int healTurns = 0;
	private int healRemaining = 0;

	//*************************** 数值 ***************************

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			int star = Math.max(1, Math.min(3, chessUnit.star));
			if (star >= 3) return Random.NormalIntRange( 25, 30 );
			if (star == 2) return Random.NormalIntRange( 20, 25 );
		}
		return Random.NormalIntRange( 15, 20 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 2, 5 );
	}

	//*************************** 中立交互 ***************************

	/** 中立但可被玩家主动攻击：点击火焰史莱姆 = 攻击。 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	/** 是否为火焰伤害来源（火焰法杖 / 火元素直接伤害 / 灼烧 DOT）。 */
	private boolean isFireDamage( Object src ) {
		return PrismaticArmor.isFireSource( src ) || src instanceof WandOfFireblast;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//火焰免疫：伤害归 0
		if ( isFireDamage( src ) ) {
			if ( sprite != null && sprite.visible ) {
				sprite.showStatus( CharSprite.WARNING, "免疫" );
			}
			return;
		}

		//被攻击 → 还手（转敌对并锁定攻击者；自身环境伤害不触发）
		if ( src != this && alignment == Alignment.NEUTRAL ) {
			becomeHostile( src );
		}

		super.damage( dmg, src );
	}

	/** 中立 -> 敌对（受击后还手）。 */
	private void becomeHostile( Object src ) {
		alignment = Alignment.ENEMY;
		if ( src instanceof Char && ((Char) src).isAlive() ) {
			aggro( (Char) src );
		} else if ( Dungeon.hero != null ) {
			aggro( Dungeon.hero );
		}
		state = HUNTING;
	}

	//*************************** 每回合主逻辑 ***************************

	@Override
	protected boolean act() {

		//被完全冻结 → 永久变普通史莱姆
		if ( buff( Frost.class ) != null ) {
			transformToSlime();
			return true;
		}

		//本方法会跳过框架的视野刷新，需手动刷新
		if ( fieldOfView == null || fieldOfView.length != Dungeon.level.length() ) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		if ( paralysed > 0 ) {
			spend( TICK );
			return true;
		}

		// 每跳跃 8 次休息 2 回合
		if ( restTurns > 0 ) {
			restTurns--;
			leapTarget = -1;
			if ( sprite != null && sprite.visible ) {
				sprite.showStatus( CharSprite.NEUTRAL, "休息" );
			}
			spend( TICK );
			return true;
		}

		//药水回血结算
		if ( healTurns > 0 && isAlive() ) {
			tickPotionHeal();
		}

		//环境结算（火焰回血 / 水中掉血）
		tickEnvironment();
		if ( !isAlive() ) {
			//环境伤害可能致死（super.damage 已处理死亡流程）
			spend( TICK );
			return true;
		}

		//已有标记 → 本回合执行跳跃并结算落点
		if (chessActiveBlocked()) {
			leapTarget = -1;
			return super.act();
		}
		if ( leapTarget != -1 ) {
			doLeap();
			return true;
		}

		//本回合标记目标点
		int target = chooseLeapTarget();
		if ( target == -1 ) {
			spend( TICK );
			return true;
		}
		float rate=chessLeapSpeed();
        if(rate>1f){ leapTarget=target; doLeap(); return true; }
        markLeap(target);
        spend(TICK/rate);
		return true;
	}

	//*************************** 环境（火焰 / 水） ***************************

	private void tickEnvironment() {

		if ( !isAlive() || Dungeon.level == null ) {
			return;
		}

		//火焰中每回合 +2 生命
		Fire fire = (Fire) Dungeon.level.blobs.get( Fire.class );
		if ( fire != null && fire.volume > 0
				&& pos >= 0 && pos < fire.cur.length && fire.cur[pos] > 0 ) {
			if ( HP < HT ) {
				int before = HP;
				HP = Math.min( HT, HP + 2 );
				com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, HP - before);
				if ( sprite != null && sprite.visible ) {
					sprite.showStatus( CharSprite.POSITIVE, "+2" );
				}
			}
		}

		//水上每回合 −5 生命（自身来源，不触发转敌对）
		if ( pos >= 0 && pos < Dungeon.level.water.length && Dungeon.level.water[pos] ) {
			damage( 5, this );
		}
	}

	//*************************** 药水治疗 ***************************

	private void tickPotionHeal() {
		if ( healTurns <= 0 ) {
			return;
		}
		int heal = (int) Math.ceil( healRemaining / (float) healTurns );
		healTurns--;
		healRemaining -= heal;
		if ( heal <= 0 ) {
			return;
		}
		int before = HP;
		HP = Math.min( HT, HP + heal );
		com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, HP - before);
		if ( sprite != null && sprite.visible ) {
			sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
	}

	//*************************** 跳跃选点 / 标记 ***************************

	private int chooseLeapTarget() {

		// 三星火焰史莱姆：每 6 次跃击，下次跃击跳到地图中央并释放全图火场
		if (com.shatteredpixel.shatteredpixeldungeon.ChessFields.applies(this)
				&& chessUnit.star >= 3 && chessJumps >= 6) {
			int center = com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.boardCell(
					com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.BOARD_COLS / 2,
					com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.BOARD_ROWS / 2);
			if (canLandAt(center)) return center;
			int near = leapCellNear(center);
			if (near != -1) return near;
		}

		//敌对（被攻击后）：跳向玩家附近（落点 3×3 覆盖玩家）
		if ( alignment == Alignment.ENEMY && enemy != null && enemy.isAlive() ) {
			int near = leapCellNear( enemy.pos );
			if ( near != -1 ) {
				return near;
			}
		}

		//中立：优先扑向视野内的火焰药水
		if ( alignment == Alignment.NEUTRAL ) {
			int potion = findVisibleFlamePotion();
			if ( potion != -1 && canLandOn( potion ) ) {
				return potion;
			}
		}

		return randomLeapCell();
	}

	/** 随机游荡选点：优先距自身 2~6 格，其次 1 格以上；无可跳格返回 -1。 */
	private int randomLeapCell() {
		ArrayList<Integer> far = new ArrayList<>();
		ArrayList<Integer> near = new ArrayList<>();
		int len = Dungeon.level.length();
		for ( int cell = 0; cell < len; cell++ ) {
			if ( !canLandOn( cell ) ) {
				continue;
			}
			int d = Dungeon.level.distance( pos, cell );
			if ( d >= LEAP_MIN_DIST && d <= LEAP_MAX_DIST ) {
				far.add( cell );
			} else if ( d >= 1 ) {
				near.add( cell );
			}
		}
		if ( !far.isEmpty() ) {
			return Random.element( far );
		}
		if ( !near.isEmpty() ) {
			return Random.element( near );
		}
		return -1;
	}

	/** 目标 3×3 内离自身最近的可站空格（中心被占时取邻格）；无则 -1。 */
	private int leapCellNear( int targetPos ) {
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for ( int cell : areaCells( targetPos, 1 ) ) {
			if ( cell == targetPos || !canLandOn( cell ) ) {
				continue;
			}
			int d = Dungeon.level.distance( pos, cell );
			if ( d < bestD ) {
				bestD = d;
				best = cell;
			}
		}
		return best;
	}

	/** 是否可作为落点：图内、可通行、非固体、非水格（主动避水）、无单位、在视野内。 */
	private boolean canLandOn( int cell ) {
		return cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.insideMap( cell )
				&& !Dungeon.level.solid[cell]
				&& Dungeon.level.passable[cell]
				&& !Dungeon.level.water[cell]
				&& Actor.findChar( cell ) == null
				&& fieldOfView != null && cell < fieldOfView.length && fieldOfView[cell];
	}

	/** 落点是否仍然合法（执行跳跃时用，不再要求视野）。 */
	private boolean canLandAt( int cell ) {
		return cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.insideMap( cell )
				&& !Dungeon.level.solid[cell]
				&& Dungeon.level.passable[cell]
				&& Actor.findChar( cell ) == null;
	}

	/** 视野内地面堆中的火焰药水（取最近的一处）；无则 -1。 */
	private int findVisibleFlamePotion() {
		if ( Dungeon.level == null || fieldOfView == null ) {
			return -1;
		}
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for ( Heap h : Dungeon.level.heaps.valueList() ) {
			if ( h == null || h.items == null ) {
				continue;
			}
			if ( h.pos < 0 || h.pos >= Dungeon.level.length() || !fieldOfView[h.pos] ) {
				continue;
			}
			boolean has = false;
			for ( Item it : h.items ) {
				if ( it instanceof PotionOfLiquidFlame ) {
					has = true;
					break;
				}
			}
			if ( !has ) {
				continue;
			}
			int d = Dungeon.level.distance( pos, h.pos );
			if ( d < bestD ) {
				bestD = d;
				best = h.pos;
			}
		}
		return best;
	}

	/** 烟雾标记落点 3×3（下回合跳过去）。 */
	private void markLeap( int target ) {
		leapTarget = target;
		for ( int cell : areaCells( target, 1 ) ) {
			if ( Dungeon.level.insideMap( cell ) && cell < Dungeon.level.heroFOV.length
					&& Dungeon.level.heroFOV[cell] ) {
				CellEmitter.get( cell ).burst( Speck.factory( Speck.SMOKE ), 3 );
			}
		}
	}

	//*************************** 跳跃 / 落点结算 ***************************

	private int chessJumps;
	/** 每跳跃 8 次后休息 2 回合 */
	private static final int LEAP_REST_INTERVAL = 8;
	private static final int LEAP_REST_TURNS = 2;
	private int leapRestCount = 0;
	private int restTurns = 0;
    public float chessLeapSpeed(){
        if(!com.shatteredpixel.shatteredpixeldungeon.ChessFields.applies(this)) return 1f;
        return Math.max(.1f,speed()/Math.max(.1f,baseSpeed));
    }
    private void doLeap() {

		int target = leapTarget;
		leapTarget = -1;

		//标记期间目标失效（被占 / 地形变化）：取消本次跳跃，原地停留一回合
		if ( !canLandAt( target ) ) {
			spend( TICK );
			return;
		}

		//2026-11-29 统一位移拦截：被缠绕/束地时无法跳跃，原地停留一回合
		if ( com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this ) ) {
			spend( TICK );
			return;
		}

		int from = pos;
		if ( sprite != null && (sprite.visible || Dungeon.level.heroFOV[target]) ) {
			//抛物线跳跃（含起跳动画）
			sprite.jump( from, target, 0.8f, 0.3f/chessLeapSpeed(), null );
		}
		move( target, false );   //瞬移语义：由 jump 动画表现，不额外消耗移动回合

		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		resolveLanding( target );
        if (++leapRestCount >= LEAP_REST_INTERVAL) {
            leapRestCount = 0;
            restTurns = LEAP_REST_TURNS;
        }
        if (com.shatteredpixel.shatteredpixeldungeon.ChessFields.applies(this) && chessUnit.star >= 3) {
            if (chessJumps >= 6) {
                chessJumps = 0;
                com.shatteredpixel.shatteredpixeldungeon.ChessFields.ignite(this, 2);
            } else {
                chessJumps++;
            }
        }
        spend(TICK/chessLeapSpeed());
	}

	/** 落点 3×3：点燃地块约 5 回合 + 命中判定(20)造成 15~20 火焰伤害 + 吸引怪物仇恨。 */
	private void resolveLanding( int center ) {

		//点燃地块（水格不点燃）
		Fire fire = null;
		for ( int cell : areaCells( center, 1 ) ) {
			if ( !Dungeon.level.insideMap( cell ) || Dungeon.level.water[cell] ) {
				continue;
			}
			fire = Blob.seed( cell, FIRE_VOLUME, Fire.class );
		}
		if ( fire != null ) {
			GameScene.add( fire );
		}

		//3×3 火焰伤害
		for ( int cell : areaCells( center, 1 ) ) {
			if ( !Dungeon.level.insideMap( cell ) ) {
				continue;
			}
			Char ch = Actor.findChar( cell );
			if ( ch == null || ch == this || !ch.isAlive() ) {
				continue;
			}
			if ( Char.hit( this, ch, false ) ) {
				int dmg = damageRoll();
                if(com.shatteredpixel.shatteredpixeldungeon.ChessFields.applies(this)) dmg=chessUnit.kit.amplifySpell(this,dmg);
				ch.damage( dmg, ElementalStoneFuncs.FIRE_DAMAGE );
				if ( !ch.isAlive() ) {
					if ( ch == Dungeon.hero ) {
						Dungeon.fail( this );
					}
				} else if ( ch instanceof Mob && ch != this ) {
					//落点被视为"攻击" → 被砸中的怪物仇恨火焰史莱姆
					((Mob) ch).aggro( this );
				}
			} else if ( ch.sprite != null ) {
				ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
			}
		}

		//落点若是火焰药水堆 → 拾取（中立时才寻药/拾取）
		if ( alignment == Alignment.NEUTRAL ) {
			tryPickUpFlamePotion( center );
		}

		CellEmitter.get( center ).burst( Speck.factory( Speck.SMOKE ), 5 );
		Sample.INSTANCE.play( Assets.Sounds.BURNING );
	}

	/** 拾取落点格上的火焰药水，并开启 6 回合累计回复 50 点的治疗。 */
	private void tryPickUpFlamePotion( int cell ) {
		Heap h = Dungeon.level.heaps.get( cell );
		if ( h == null || h.items == null ) {
			return;
		}
		PotionOfLiquidFlame potion = null;
		for ( Item it : h.items ) {
			if ( it instanceof PotionOfLiquidFlame ) {
				potion = (PotionOfLiquidFlame) it;
				break;
			}
		}
		if ( potion == null ) {
			return;
		}
		h.remove( potion );
		healTurns = POTION_HEAL_TURNS;
		healRemaining = POTION_HEAL_TOTAL;
		if ( sprite != null && sprite.visible ) {
			sprite.showStatus( CharSprite.POSITIVE, "拾取火焰药水" );
		}
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	//*************************** 冰冻 → 永久变普通史莱姆 ***************************

	/**
	 * 被完全冻结（Frost）时永久替换为原版普通史莱姆（敌对，原版数值/外观/行为），不可恢复。
	 * 替换手法照 Ratmogrify：先从行动队列与 mobs 列表移除自身，再原地生成新单位。
	 */
	private void transformToSlime() {

		if ( Dungeon.level == null ) {
			return;
		}

		int cell = pos;

		Actor.remove( this );
		if ( sprite != null ) {
			sprite.killAndErase();
		}
		Dungeon.level.mobs.remove( this );

		Slime slime = new Slime();
		slime.pos = cell;
		slime.state = slime.WANDERING;
		GameScene.add( slime );
		Dungeon.level.occupyCell( slime );
		SummonTags.markSummoned( slime );   //召唤物口径：火焰史莱姆死亡分裂出的史莱姆（2026-10-18 补全召唤物名单）

		CellEmitter.get( cell ).burst( Speck.factory( Speck.WOOL ), 4 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	//*************************** 掉落 ***************************

	/**
	 * 掉落：本局首只被击杀的火焰史莱姆 50% 掉火焰药水，其后所有击杀 20%。
	 * 先调 super 保留财富戒指/幸运附魔等原版额外掉落（主掉落因 loot=null/lootChance=0 为空）。
	 */
	@Override
	public void rollToDropLoot() {
		if ( Dungeon.hero.lvl > maxLvl + 2 ) {
			return;
		}

		super.rollToDropLoot();

		boolean first = Dungeon.LimitedDrops.FLAME_SLIME_POTION.count == 0;
		float chance = first ? 0.5f : 0.2f;
		if ( first ) {
			Dungeon.LimitedDrops.FLAME_SLIME_POTION.count = 1;
		}
		if ( Random.Float() < chance ) {
			Dungeon.level.drop( new PotionOfLiquidFlame(), pos ).sprite.drop( pos );
		}
	}

	//*************************** 死亡 ***************************

	/**
	 * Mob.die() 只在 alignment==ENEMY 时才结算 rollToDropLoot()；
	 * 中立状态下死亡（如自身水域伤害溺死）会因此掉不出火焰药水，这里补结算一次。
	 * 敌对死亡（玩家/怪物打死，受击时已转敌）由 super.die() 正常结算，不会重复。
	 */
	@Override
	public void die( Object cause ) {
		boolean neutralDeath = alignment != Alignment.ENEMY;
		super.die( cause );
		if ( neutralDeath && Dungeon.level != null ) {
			rollToDropLoot();
		}
	}

	//*************************** 工具 ***************************

	/** 以 center 为中心的 (2r+1)×(2r+1) 方格内所有图内格。 */
	private static ArrayList<Integer> areaCells( int center, int radius ) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int cx = center % w;
		int cy = center / w;
		for ( int dy = -radius; dy <= radius; dy++ ) {
			for ( int dx = -radius; dx <= radius; dx++ ) {
				int x = cx + dx;
				int y = cy + dy;
				if ( x < 0 || y < 0 || x >= w || y >= Dungeon.level.height() ) {
					continue;
				}
				cells.add( y * w + x );
			}
		}
		return cells;
	}

	//*************************** 持久化 ***************************

	private static final String LEAP_TARGET    = "leap_target";
	private static final String HEAL_TURNS     = "heal_turns";
	private static final String HEAL_REMAINING = "heal_remaining";
	private static final String LEAP_REST_COUNT = "leap_rest_count";
	private static final String REST_TURNS     = "rest_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
        bundle.put("chess_jumps",chessJumps);
		bundle.put( LEAP_TARGET, leapTarget );
		bundle.put( HEAL_TURNS, healTurns );
		bundle.put( HEAL_REMAINING, healRemaining );
		bundle.put( LEAP_REST_COUNT, leapRestCount );
		bundle.put( REST_TURNS, restTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
        chessJumps=bundle.getInt("chess_jumps");
		leapTarget = bundle.getInt( LEAP_TARGET );
		healTurns = bundle.getInt( HEAL_TURNS );
		healRemaining = bundle.getInt( HEAL_REMAINING );
		leapRestCount = bundle.getInt( LEAP_REST_COUNT );
		restTurns = bundle.getInt( REST_TURNS );
	}
}
