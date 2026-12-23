/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏（EinoIchinatsu）：祭坛束缚事件房中被锁链拴住的 NPC。
 *
 * 流程（用户口径）：
 *  1. 出生在祭坛中央，HP=HT=500；玩家不可攻击她；不移动；免疫负面效果；
 *     房间四角各出一条锁链连在她身上（复用 SoulChainFx，外部收回条件 = 不再处于被囚阶段）。
 *  2. 她身旁的「前女友」每回合打她 1 点；玩家把前女友杀掉 →
 *     锁链缩回 → 头顶飘字 + 对话框「谢谢你」→ 间隔 1s →「有缘再见」→ 给予「永野一夏的胖次」。
 *  3. 之后她脱离关卡实体（不阻挡、不被索敌），以纯视觉沿路径走到本层上行楼梯格后消失。
 *  4. 若她先被前女友打死：锁链收回、事件结束、不给道具（彩蛋留待阶段二）。
 *
 * 实现要点：
 *  - 覆写 act() 不写 state（避免 BUG 143 actor 自旋）；
 *  - 离场用「脱离 Actor/level.mobs + 独立走位 Actor」实现"无碰撞体积"（Char 是否阻挡取决于是否还在 Actor 列表）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.SoulChainFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.EinoStrongmanCutscene;
import com.shatteredpixel.shatteredpixeldungeon.items.EinoPanty;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EinoPinkHairSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EinoIchinatsu extends NPC {

	//==================== 阶段 ====================
	private static final int PH_CHAINED  = 0;   //被囚
	private static final int PH_RESCUED  = 1;   //已道谢（等你 1s）
	private static final int PH_FAREWELL = 2;   //已道别、已给道具
	private static final int PH_LEAVING  = 3;   //离场走位中（已脱离关卡实体）
	private static final int PH_GONE     = 4;   //已消失
	private static final int PH_DEAD     = 5;   //被打死
	//大力士专属剧情线（2026-11-27）：剧情演出中 / 剧情结束（坠入深渊消失，无奖励）
	private static final int PH_STORY      = 6;
	private static final int PH_STORY_DONE = 7;

	private int phase = PH_CHAINED;
	private boolean dead = false;
	/** 阶段内计时（单位≈秒，随存档；TICK=1 即每回合约 1 秒）。 */
	private float timer = 0f;

	//房间四角（锁链锚点）
	private int[] corners = null;
	//锁链表现（transient：读档不重绘，与亡灵女王同口径；重新进入被囚阶段会在 act 中重建）
	private transient SoulChainFx chainFx = null;

	{
		spriteClass = EinoPinkHairSprite.class;

		HP = HT = 500;
		EXP = 0;

		state = PASSIVE;
	}

	/** 由事件房在生成时调用：传入房间四角（锁链锚点）。 */
	public void setChainCorners( int[] corners ) {
		this.corners = corners;
	}

	//==================== 核心流程 ====================

	/** 前女友死亡回调（任意死因）。 */
	public void onCaptorKilled() {
		if (phase != PH_CHAINED) return;

		//大力士专属剧情线：拯救后触发悲剧剧情，替换原「道谢→道别→给胖次」流程。
		//play() 返回 false = 极端情况无法启动（刷不出死灵法师/找不到悬崖边落点）→ 退回原剧情。
		if (Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.STRONGMAN
				&& EinoStrongmanCutscene.play( this )) {
			phase = PH_STORY;
			return;
		}

		phase = PH_RESCUED;
		timer = 1f;          //「谢谢你」→ 1s →「有缘再见」

		say( "thanks" );
	}

	/**
	 * 大力士剧情收尾（由编排器在她坠入深渊时调用）：标记剧情结束。
	 * 只改阶段标记，不在此销毁——具体移除统一由 act() 的 STORY_DONE 分支在 Actor 线程执行
	 * （规避渲染线程直接改 Actor 队列/level.mobs 的线程安全隐患）；幂等。
	 */
	public void finishStory() {
		if (phase != PH_STORY && phase != PH_STORY_DONE) return;
		phase = PH_STORY_DONE;
	}

	/** 飘字 + 对话框（对话框用 WndQuest：自动取 NPC 精灵作为头像）。 */
	private void say( String key ) {
		final String text = Messages.get( this, key );
		if (sprite != null) {
			sprite.showStatus( CharSprite.DEFAULT, text );
		}
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndQuest( EinoIchinatsu.this, text ) );
			}
		} );
	}

	/** 给予道具：直接进背包，背包满则掉在脚下。 */
	private void givePanty() {
		EinoPanty panty = new EinoPanty();
		if (!panty.collect()) {
			Dungeon.level.drop( panty, pos ).sprite.drop();
		}
		Catalog.setSeen( EinoPanty.class );
		GLog.p( Messages.get( this, "reward" ) );
	}

	/** 开始离场：算好路径 → 脱离关卡实体（不再阻挡/不被索敌）→ 纯视觉走位到上行楼梯格。 */
	private void beginLeaving() {
		phase = PH_LEAVING;

		int entrance = Dungeon.level.entrance();
		ArrayList<Integer> path = computePath( entrance );

		//脱离关卡实体：不再进 Actor 队列（因此不再阻挡玩家、不被索敌）、不再进 level.mobs
		if (Dungeon.level != null) {
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );

		if (path.isEmpty()) {
			finish();
			return;
		}
		Actor.addDelayed( new ExitWalker( path ), 0f );
	}

	/** 到楼梯格后擦除精灵。 */
	private void finish() {
		phase = PH_GONE;
		if (sprite != null) {
			sprite.killAndErase();
		}
	}

	/**
	 * 用距离图算出一条从自身到目标的逐格路径（NEIGHBOURS8 中取距离更小者）。
	 * 路径不可达时返回空表。
	 */
	private ArrayList<Integer> computePath( int target ) {
		ArrayList<Integer> path = new ArrayList<>();
		if (target < 0 || target >= Dungeon.level.length()) return path;

		PathFinder.buildDistanceMap( target, Dungeon.level.passable );
		int w = Dungeon.level.width();
		int cur = pos;
		int guard = 0;
		while (cur != target && guard++ < 600) {
			int cx = cur % w;
			int bestD = PathFinder.distance[cur];
			int best = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int nc = cur + n;
				if (nc < 0 || nc >= Dungeon.level.length()) continue;
				if (Math.abs( (nc % w) - cx ) > 1) continue;   //防跨行环绕
				if (!Dungeon.level.passable[nc]) continue;
				int d = PathFinder.distance[nc];
				if (d < bestD) {
					bestD = d;
					best = nc;
				}
			}
			if (best < 0) break;
			path.add( best );
			cur = best;
		}
		return path;
	}

	/** 纯视觉走位：逐格移动精灵；到终点后擦除。 */
	private class ExitWalker extends Actor {
		private final ArrayList<Integer> path;
		private int index = 0;

		ExitWalker( ArrayList<Integer> path ) {
			this.path = path;
		}

		@Override
		protected boolean act() {
			if (sprite == null || sprite.parent == null || index >= path.size()) {
				finish();
				Actor.remove( this );
				return true;
			}
			if (sprite.isMoving) {
				spend( 0.05f );
				return true;
			}
			int from = pos;
			int to = path.get( index++ );
			pos = to;
			sprite.move( from, to );
			spend( 0.15f );
			return true;
		}
	}

	//==================== 被囚阶段 ====================

	/** 首次行动时（精灵已入场景）建立四角锁链。 */
	private void ensureChain() {
		if (chainFx != null || corners == null) return;
		if (sprite == null || sprite.parent == null) return;
		chainFx = new SoulChainFx( corners, this, true, new SoulChainFx.RetractCondition() {
			@Override
			public boolean shouldRetract() {
				//不再处于被囚阶段（获救 / 离场 / 死亡）即收回
				return phase != PH_CHAINED;
			}
		} );
		sprite.parent.add( chainFx );
	}

	//==================== act ====================

	@Override
	protected boolean act() {
		if (dead || phase == PH_GONE || phase == PH_LEAVING) {
			spend( TICK );
			return true;
		}

		if (phase == PH_CHAINED) {
			ensureChain();
			if (sprite != null && Dungeon.hero != null && Dungeon.hero.isAlive()) {
				sprite.turnTo( pos, Dungeon.hero.pos );
			}
			spend( TICK );
			return true;
		}

		//大力士专属剧情：演出期间她完全静止（编排器控制全部表现）
		if (phase == PH_STORY) {
			spend( TICK );
			return true;
		}

		//剧情结束（含"剧情中退出游戏→读档跳过重演"的恢复路径）：清除精灵并彻底移除
		if (phase == PH_STORY_DONE) {
			if (sprite != null && sprite.parent != null) {
				sprite.killAndErase();
			}
			destroy();
			return true;
		}

		//获救后：用自身计时推进（随存档，避免用不序列化的延时 Actor 导致读档卡住）
		if (phase == PH_RESCUED) {
			timer -= TICK;
			if (timer <= 0f) {
				phase = PH_FAREWELL;
				timer = 0.3f;
				say( "farewell" );
				givePanty();
			}
			spend( TICK );
			return true;
		}

		if (phase == PH_FAREWELL) {
			timer -= TICK;
			if (timer <= 0f) {
				beginLeaving();
			}
			spend( TICK );
			return true;
		}

		spend( TICK );
		return true;
	}

	//==================== 交互 ====================

	@Override
	public boolean interact( Char c ) {
		if (sprite != null) {
			sprite.turnTo( pos, c.pos );
		}
		if (c != Dungeon.hero) return true;

		if (phase == PH_CHAINED) {
			GLog.i( Messages.get( this, "chained_hint" ) );
		} else if (phase == PH_RESCUED) {
			GLog.i( Messages.get( this, "rescued_hint" ) );
		}
		return true;
	}

	//==================== 数值 / 免疫 ====================

	/** 玩家无法攻击她（防误杀）；其余伤害（前女友攻击）正常生效；剧情演出期间完全免伤。 */
	@Override
	public void damage( int dmg, Object src ) {
		if (!isAlive() || dmg < 0) return;
		if (src instanceof Hero) return;
		if (phase == PH_STORY || phase == PH_STORY_DONE) return;

		super.damage( dmg, src );
		if (dmg > 0 && sprite != null) {
			sprite.flash();   //受击闪红（EinoPinkHairSprite 已覆写为红色）
		}
	}

	/** 免疫负面效果；豁免献祭之火 Marked（避免死亡时被祭坛献祭掉奖励）。 */
	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff instanceof SacrificialFire.Marked) return false;
		if (buff != null && buff.type == Buff.buffType.NEGATIVE) return false;
		return super.add( buff );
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

	@Override
	public boolean reset() {
		return true;
	}

	//==================== 死亡（阶段一：事件结束，不给道具） ====================

	@Override
	public void die( Object cause ) {
		//注意：Char.damage 只在 !isAlive() 时调 die()，不可用 isAlive() 做重入判断（村民范式）
		if (dead) return;
		dead = true;
		phase = PH_DEAD;

		//阶段二彩蛋：仅当"被前女友（魅魔）打死"时触发——把她转为跨层友方宠物。
		//【BUG 修复】旧实现用 `cause instanceof EinoExGirlfriend` 做"伤害源归因"，
		//但本工程伤害链会改写/额外附带来源（词条附伤、火焰 DOT、召唤物、法杖/投掷物等），
		//最后一击的 src 未必仍是前女友本体 → 归因失败 → 彩蛋不触发（用户实测：前女友击杀她时不转随从）。
		//改为"状态归因"：她死亡时，只要绑定了本 NPC 的前女友仍存活，就判定为被前女友击杀。
		//（玩家本体无法攻击她：damage() 里 src instanceof Hero 已直接返回。）
		final EinoExGirlfriend captor = findLivingCaptor();
		if (captor != null) {
			//延后到下一个 actor 时机：此刻她正在自己的攻击动画回调里，直接移除/killAndErase 其精灵有风险
			//（与本类离场走位 Actor 的做法一致）。
			Actor.addDelayed( new Actor() {
				@Override
				protected boolean act() {
					captor.becomeAlly();
					Actor.remove( this );
					return true;
				}
			}, 0f );
		}

		GLog.n( Messages.get( this, "died" ) );

		if (sprite != null) {
			sprite.killAndErase();
		}
		destroy();
	}

	@Override
	public void destroy() {
		HP = 0;
		if (Dungeon.level != null) {
			Dungeon.level.mobs.remove( this );
		}
		Actor.remove( this );
	}

	/**
	 * 反查"绑定了本 NPC 且仍存活"的前女友（状态归因，不依赖伤害 src）。
	 * 前女友一侧保存的是绑定 NPC 的 Actor id（见 {@link EinoExGirlfriend#boundNpcId()}），
	 * 事件房生成时即写入并随存档，因此这里按 id 匹配即可，旧存档同样成立。
	 */
	private EinoExGirlfriend findLivingCaptor() {
		if (Dungeon.level == null) return null;
		int myId = id();
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof EinoExGirlfriend && m.isAlive()
					&& ((EinoExGirlfriend) m).boundNpcId() == myId) {
				return (EinoExGirlfriend) m;
			}
		}
		return null;
	}

	//==================== 存档 ====================

	private static final String PHASE = "eino_phase";
	private static final String DEAD = "eino_dead";
	private static final String CORNERS = "eino_corners";
	private static final String TIMER = "eino_timer";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PHASE, phase );
		bundle.put( DEAD, dead );
		bundle.put( TIMER, timer );
		if (corners != null) {
			bundle.put( CORNERS, corners );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		phase = bundle.contains( PHASE ) ? bundle.getInt( PHASE ) : PH_CHAINED;
		dead = bundle.contains( DEAD ) && bundle.getBoolean( DEAD );
		timer = bundle.contains( TIMER ) ? bundle.getFloat( TIMER ) : 0f;
		if (bundle.contains( CORNERS )) {
			corners = bundle.getIntArray( CORNERS );
		}
		//离场阶段不随存档保留：读档时若仍在"离场"则直接完成（精灵本就不重绘）
		if (phase == PH_LEAVING || phase == PH_GONE) {
			phase = PH_GONE;
		}
		//大力士专属剧情：剧情中断读档一律按"剧情已结束"收尾（跳过重演，act 中自清理）
		if (phase == PH_STORY || phase == PH_STORY_DONE) {
			phase = PH_STORY_DONE;
		}
	}
}