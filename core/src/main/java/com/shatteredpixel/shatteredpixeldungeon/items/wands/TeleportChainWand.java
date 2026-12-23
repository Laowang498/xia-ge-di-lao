/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传送锁链法杖（TeleportChainWand，自定义法杖，仅可炼金合成）：
 * - 由一个锁链构成，能把目标拖拽到极远处
 * - 两次选格：先选一个源格 A（上有可拖动单位或物品），再选一个目标格 B（可为悬崖）
 * - 范围：非 BOSS 层无距离限制；BOSS 层限 6 格。A、B 均须为非黑雾（已探索过的地形可）
 * - 释放后从 B 处弹出一条锁链到 A，把 A 上的单位/物品拖拽到 B（不可移动 BOSS/精英/免控/静态单位）
 * - 消耗 1 层充能
 * - 充能（注释级，不显示）：初始 1 层；最大充能 = 1 + 等级/5；充能速度 = 200 - 5×等级 回合/1层
 * - 获得：仅锁链法杖 + 闪现符石 + 消逝之种 炼金合成，不进掉落池
 * - 锁链弹道与动画复用监狱守卫（Guard.chain）的锁链效果（Effects.Type.CHAIN）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class TeleportChainWand extends Wand {

	{
		image = ItemSpriteSheet.WAND_TELEPORT_CHAIN;
	}

	//初始 1 层充能
	@Override
	public int initialCharges() {
		return 1;
	}

	//最大充能 = 1 + ⌊等级/5⌋（每 5 级 +1 层），封顶 10
	@Override
	public void updateLevel() {
		maxCharges = Math.min( 1 + Math.max( 0, level()/5 ), 10 ) + affixChargeCapBonus();
		curCharges = Math.min( curCharges, maxCharges );
	}

	//两次选格：覆写 execute 以使用独立的源格/目标格选择流程
	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_ZAP )) {
			curUser = hero;
			curItem = this;
			if (curCharges <= 0) {
				GLog.w( Messages.get(Wand.class, "fizzles") );
				return;
			}
			//进入两步选格流程（读档/中断续接：已有源格时直接从第二步开始）
			GameScene.selectCell( selectCells );
		}
	}

	@Override
	public void onZap( Ballistica attack ) {
		//锁链不发射魔法飞弹，拖拽逻辑在两次选格流程中完成
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
		//传送锁链法杖内嵌为魔杖时无额外近战效果
	}

	/** 施法范围判定：非 BOSS 层无距离限制；BOSS 层限 6 格。 */
	private boolean inRange( int from, int cell ) {
		if (Dungeon.bossLevel()) {
			return Dungeon.level.distance( from, cell ) <= 6;
		}
		return true;
	}

	/** A 源格（两步选格流程中已选的源地块；-1 = 未选）。持久化以支持读档/中断续接。 */
	private int sourceCell = -1;

	/**
	 * 两步选格流程（参照 ChainWand 的成熟实现）：
	 * 第一步选源格 A（可拖动单位或物品），第二步选目标格 B（可为悬崖）。
	 * 引擎行为：成功选格后 CellSelector.select 会调 GameScene.ready() 立即以 null 回调本监听器
	 * （重置），且本帧内嵌套 selectCell 会被立即清掉——故步骤切换/校验失败重选必须用
	 * rearm() 延迟到下一帧重新挂载本监听器。
	 */
	private final CellSelector.Listener selectCells = new CellSelector.Listener() {

		//成功选格后吞掉引擎自动重置产生的那次 null 回调，不当作用户取消
		boolean stepHandled = false;

		@Override
		public void onSelect( Integer cell ) {
			if (cell != null) {
				Hero hero = Dungeon.hero;
				Level level = Dungeon.level;

				if (sourceCell == -1) {
					//===== 第一步：校验 A 源格 =====
					//与锁链法杖保持一致：只允许英雄当前可见的已探索地块，
					//避免某些特殊楼层 mapped 尚未刷新时整件法杖无法选格。
					if (cell < 0 || cell >= level.length()
							|| !inRange( hero.pos, cell ) || !level.heroFOV[cell]) {
						GLog.w( Messages.get(TeleportChainWand.this, "bad_source") );
						rearm();
						return;
					}

					Char target = Actor.findChar( cell );

					if (target != null) {
						//不可移动 BOSS / 精英 / 免控 / 静态单位
						if (target != hero && (
								Char.hasProp( target, Char.Property.BOSS )
								|| Char.hasProp( target, Char.Property.MINIBOSS )
								|| Char.hasProp( target, Char.Property.IMMOVABLE )
								|| Char.hasProp( target, Char.Property.STATIC ))) {
							GLog.w( Messages.get(TeleportChainWand.this, "not_movable") );
							rearm();
							return;
						}
					} else {
						Heap heap = level.heaps.get( cell );
						if (heap == null || heap.isEmpty()) {
							GLog.w( Messages.get(TeleportChainWand.this, "bad_source") );
							rearm();
							return;
						}
					}

					//记录源格，下一帧进入第二步（目标格选择）
					sourceCell = cell;
					GLog.i( Messages.get(TeleportChainWand.this, "source_marked") );
					rearm();
				} else {
					//===== 第二步：校验 B 目标格 =====
					//超距（仅 BOSS 层限制）、黑雾，或目标格被占据 / 是墙壁
					if (cell < 0 || cell >= level.length()
							|| !inRange( hero.pos, cell ) || !level.heroFOV[cell]
							|| level.solid[cell] || Actor.findChar( cell ) != null) {
						GLog.w( Messages.get(TeleportChainWand.this, "bad_dest") );
						rearm();
						return;
					}

					if (curCharges <= 0) {
						GLog.w( Messages.get(Wand.class, "fizzles") );
						sourceCell = -1;
						return;
					}

					final int a = sourceCell;
					final int b = cell;
					sourceCell = -1;
					stepHandled = true;

					hero.busy();
					playChain( hero, b, a );
				}
			} else {
				//null 回调：吞掉引擎在成功选格后的自动重置
				if (stepHandled) {
					stepHandled = false;
					return;
				}
				//用户主动取消（X/其他界面操作）：清除已选源格
				if (sourceCell != -1) {
					sourceCell = -1;
					GLog.i( Messages.get(TeleportChainWand.this, "cancelled") );
				}
			}
		}

		/**
		 * 重新挂载本监听器。必须延迟到下一帧：本帧结束时 CellSelector.select 会调用
		 * GameScene.ready() 把监听器重置为默认，本帧内嵌套 selectCell 会被立即清掉。
		 */
		private void rearm() {
			stepHandled = true;
			final CellSelector.Listener self = this;
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					if (Dungeon.hero != null && Dungeon.hero.ready) {
						GameScene.selectCell( self );
					}
				}
			});
		}

		@Override
		public String prompt() {
			return Messages.get( TeleportChainWand.this, sourceCell == -1 ? "prompt_source" : "prompt_dest" );
		}
	};

	/** 播放锁链特效（从 B 发往 A），结束后执行拖拽。 */
	private void playChain( final Hero hero, final int bCell, final int aCell ) {
		Sample.INSTANCE.play( Assets.Sounds.CHAINS );
		if (hero.sprite != null && hero.sprite.parent != null) {
			hero.sprite.parent.add( new Chains( bCell, aCell, Effects.Type.CHAIN, new Callback() {
				@Override
				public void call() {
					doPull( bCell, aCell );
				}
			} ) );
		} else {
			doPull( bCell, aCell );
		}
	}

	/** 把 A 处单位/物品拖拽到 B。 */
	private void doPull( int bCell, int aCell ) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		boolean pit = level.pit[bCell];

		Char target = Actor.findChar( aCell );

		if (target != null) {
			if (target == hero) {
				//把英雄拖入深渊 → 坠落
				if (pit) {
					curCharges = Math.max( 0, curCharges - 1 );
					updateQuickslot();
					Chasm.heroFall( bCell );
					return;
				}
				//英雄拖到空地：锁链动画后瞬移（不附加任何 debuff）
				int oldPos = hero.pos;
				placeChar( target, bCell );
				//传奇天赋：大地苏醒（锁链拖拽自身属于位移）
				EarthWakeTracker.onHeroDisplaced( oldPos, bCell );
				wandUsed();
				return;
			}

			//单位（敌人/友军/宠物）：
			if (pit) {
				//拖入深渊 → 坠落死亡
				target.pos = bCell;
				target.sprite.place( bCell );
				if (target instanceof Mob) {
					Chasm.mobFall( (Mob) target );
				} else {
					target.die( Chasm.class );
				}
			} else {
				//拖到空地：滑动动画后落位
				final Char fTarget = target;
				Actor.add( new Pushing( target, target.pos, bCell, new Callback() {
					@Override
					public void call() {
						placeChar( fTarget, bCell );
					}
				} ) );
			}
			wandUsed();
			return;
		}

		//没有单位 → 尝试搬运地面物品堆
		Heap heap = level.heaps.get( aCell );
		if (heap != null && !heap.isEmpty()) {
			//瞬移宝箱：拉入深渊 → 在玩家附近生成敌对黑宝箱怪
			if (pit && heap.type == Heap.Type.PURPLE_CHEST){
				spawnEbonyMimicNearHero( hero );
				heap.destroy();
				wandUsed();
				return;
			}
			if (pit) {
				//物品坠入深渊 → 消失
				for (Item it : new ArrayList<>( heap.items )) {
					Dungeon.dropToChasm( it );
				}
				heap.destroy();
			} else {
				//把整堆物品挪到目标空地块
				level.heaps.remove( aCell );
				heap.pos = bCell;
				if (heap.seen && !level.heroFOV[bCell]) {
					heap.seen = false;
				}
				level.heaps.put( bCell, heap );
				//堆精灵必须跟着挪（同 ChainWand 修复）：否则新格子不显示箱子/物品，但能打开
				if (heap.sprite != null) {
					heap.sprite.link( heap );
				}
			}
			wandUsed();
		}
	}

	/** 瞬移宝箱被拉入深渊：在英雄相邻空位生成一只立即敌对的黑宝箱怪（携带普通 Mimic 战利品）。 */
	private void spawnEbonyMimicNearHero( Hero hero ){
		int cell = nearestFreeCell( hero );
		if (cell == -1) return;
		Mimic m = Mimic.spawnAt( cell, EbonyMimic.class );
		if (m != null){
			m.alignment = Char.Alignment.ENEMY;
			m.state = m.HUNTING;
			GameScene.add( m );
			m.aggro( hero );
			if (m instanceof EbonyMimic) ((EbonyMimic) m).stopHiding();
		}
	}

	/** 英雄相邻 8 格中的可站立空格；无则退回全图离英雄最近的可站立空格；再无可返回 -1。 */
	private int nearestFreeCell( Hero hero ){
		Level level = Dungeon.level;
		for (int off : PathFinder.NEIGHBOURS8){
			int c = hero.pos + off;
			if (c >= 0 && c < level.length() && !level.solid[c] && !level.water[c]
					&& Actor.findChar( c ) == null){
				return c;
			}
		}
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < level.length(); i++){
			if (level.solid[i] || level.water[i] || level.pit[i]) continue;
			if (Actor.findChar( i ) != null) continue;
			int d = level.distance( hero.pos, i );
			if (d < bestD){ bestD = d; best = i; }
		}
		return best;
	}

	/** 将角色落位到指定格子。 */
	private void placeChar( Char ch, int cell ) {
		ch.pos = cell;
		ch.sprite.place( cell );
		Dungeon.level.occupyCell( ch );
		if (ch == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else {
			ch.sprite.visible = Dungeon.level.heroFOV[cell];
		}
	}

	@Override
	public String info() {
		return super.info();
	}

	@Override
	public String statsDesc() {
		return Messages.get( this, "stats_desc", maxCharges );
	}

	//玩家出售所得：固定 100
	@Override
	public int value() {
		return 100;
	}

	/** 挂载自定义平坦充能 ChargeBuff：每回合叠加 1/(200-5×等级) 层。 */
	@Override
	public void charge( Char owner ) {
		if (charger == null) {
			charger = new TeleportChainCharger();
		}
		charger.attachTo( owner );
	}

	/** 平坦充能模型：充能速度 = 200 - 5×等级 回合/1层。 */
	public class TeleportChainCharger extends Charger {
		@Override
		public boolean act() {
			//死亡弹幕：充能禁用期间停止自然回充
			if (chargeGainBlocked(target)){
				spend( TICK );
				return true;
			}
			//每回合重算上限（等级变化即时生效）
			updateLevel();
			if (curCharges < maxCharges && target.buff( MagicImmune.class ) == null) {
				float turns = Math.max( 1f, 200 - 5 * teleportChainLevel() );
				partialCharge += (1f / turns) * RingOfEnergy.wandChargeMultiplier( target );
				for (Recharging bonus : target.buffs( Recharging.class )) {
					if (bonus != null && bonus.remainder() > 0f) {
						partialCharge += 0.25f * bonus.remainder();
					}
				}
			}

			while (partialCharge >= 1 && curCharges < maxCharges) {
				partialCharge--;
				curCharges++;
				updateQuickslot();
			}
			if (curCharges == maxCharges) {
				partialCharge = 0;
			}

			spend( TICK );
			return true;
		}

		private int teleportChainLevel() {
			return Math.max( 0, TeleportChainWand.this.level() );
		}
	}

	private static final String SOURCE_CELL = "source_cell";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SOURCE_CELL, sourceCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		sourceCell = bundle.getInt( SOURCE_CELL );
	}

	/**
	 * 炼金配方：锁链法杖 + 闪现符石 + 消逝之种 → 传送锁链法杖。
	 * 5 能量；合成后继承原锁链法杖的强化等级，无诅咒、始终已鉴定。
	 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 3) {
				return false;
			}
			boolean wand = false;
			boolean blink = false;
			boolean seed = false;
			for (Item i : ingredients) {
				if (i instanceof ChainWand) {
					wand = true;
				} else if (i instanceof StoneOfBlink) {
					blink = true;
				} else if (i instanceof Fadeleaf.Seed) {
					seed = true;
				} else {
					return false;
				}
			}
			return wand && blink && seed;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 5;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = sampleOutput(ingredients);
			for (Item i : ingredients) {
				//消逝之种可堆叠：仅消耗 1 颗
				if (i instanceof Fadeleaf.Seed) {
					i.quantity( Math.max(0, i.quantity() - 1) );
				} else {
					i.quantity(0);
				}
			}
			return result;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			TeleportChainWand out = new TeleportChainWand();
			int lvl = 0;
			for (Item i : ingredients) {
				if (i instanceof ChainWand) {
					lvl = Math.max(0, i.level());
				}
			}
			out.level(lvl);
			out.cursed = false;
			out.cursedKnown = true;
			out.levelKnown = true;
			return out;
		}
	}
}
